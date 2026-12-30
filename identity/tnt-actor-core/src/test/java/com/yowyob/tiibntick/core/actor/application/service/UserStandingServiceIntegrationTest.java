package com.yowyob.tiibntick.core.actor.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yowyob.tiibntick.core.actor.adapter.out.user.R2dbcTntUserRepository;
import com.yowyob.tiibntick.core.actor.application.port.out.UserStandingListener;
import com.yowyob.tiibntick.core.actor.domain.exception.AccountStandingException;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.actor.support.PostgisTestDatabase;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Sanctions on the real registry: validation, history, concurrency, expiry and support messages (D-257 to D-263). */
class UserStandingServiceIntegrationTest {

    private static final Duration WAIT = Duration.ofSeconds(15);
    private static PostgisTestDatabase database;
    private static DatabaseClient client;
    private static R2dbcTntUserRepository repository;

    private final List<String> heard = new CopyOnWriteArrayList<>();
    private final UserStandingListener listener = (before, after, previous, immediate) -> {
        heard.add(previous + "->" + after.status() + (immediate ? " immediate" : ""));
        return Mono.empty();
    };
    private final UserStandingService standing = new UserStandingService(repository(), List.of(listener), Clock.systemUTC());
    private final UUID admin = UUID.randomUUID();

    private static R2dbcTntUserRepository repository() {
        return repository;
    }

    @BeforeAll
    static void start() throws Exception {
        database = PostgisTestDatabase.start();
        database.migrate();
        client = DatabaseClient.create(database.connectionFactory());
        repository = new R2dbcTntUserRepository(client);
    }

    @AfterAll
    static void stop() throws Exception {
        database.close();
    }

    private UUID person() {
        UUID id = UUID.randomUUID();
        repository.touch(id, UUID.randomUUID(), UUID.randomUUID(), "GO").block(WAIT);
        return id;
    }

    @Test
    void banRecordsStatusReasonAdminAndAHistoryLine() {
        UUID user = person();

        TntUser banned = standing.sanction(user, AccountStatus.BANNED, "Repeated fraud", null, false, admin).block(WAIT);

        assertThat(banned.status()).isEqualTo(AccountStatus.BANNED);
        assertThat(banned.statusReason()).isEqualTo("Repeated fraud");
        assertThat(banned.statusDecidedBy()).isEqualTo(admin);
        assertThat(banned.version()).isEqualTo(1L);
        var history = repository.history(user, 10).collectList().block(WAIT);
        assertThat(history).singleElement().satisfies(h -> {
            assertThat(h.kind()).isEqualTo("STATUS");
            assertThat(h.fromValue()).isEqualTo("ACTIVE");
            assertThat(h.toValue()).isEqualTo("BANNED");
            assertThat(h.decidedBy()).isEqualTo(admin);
        });
        assertThat(heard).containsExactly("ACTIVE->BANNED");
    }

    @Test
    void liftingPutsThePersonBackAndKeepsBothLines() {
        UUID user = person();
        standing.sanction(user, AccountStatus.RESTRICTED, "Under investigation", null, false, admin).block(WAIT);

        TntUser lifted = standing.lift(user, "Investigation closed", admin).block(WAIT);

        assertThat(lifted.status()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(repository.history(user, 10).collectList().block(WAIT)).hasSize(2)
                .extracting(h -> h.fromValue() + ">" + h.toValue())
                .containsExactlyInAnyOrder("ACTIVE>RESTRICTED", "RESTRICTED>ACTIVE");
    }

    @Test
    void theImmediateFlagReachesTheListeners() {
        standing.sanction(person(), AccountStatus.BANNED, "Stolen parcel", null, true, admin).block(WAIT);

        assertThat(heard).containsExactly("ACTIVE->BANNED immediate");
    }

    @Test
    void validationRefusesBadRequestsAndWritesNothing() {
        UUID user = person();
        Instant past = Instant.now().minusSeconds(60);

        assertRefused(standing.sanction(user, AccountStatus.BANNED, "  ", null, false, admin), AccountStandingException.Kind.INVALID);
        assertRefused(standing.sanction(user, AccountStatus.ACTIVE, "reason", null, false, admin), AccountStandingException.Kind.INVALID);
        assertRefused(standing.sanction(user, AccountStatus.SUSPENDED, "reason", null, false, admin), AccountStandingException.Kind.INVALID);
        assertRefused(standing.sanction(user, AccountStatus.SUSPENDED, "reason", past, false, admin), AccountStandingException.Kind.INVALID);
        assertRefused(standing.sanction(user, AccountStatus.BANNED, "reason", Instant.now().plusSeconds(3600), false, admin), AccountStandingException.Kind.INVALID);
        assertRefused(standing.sanction(user, AccountStatus.BANNED, "reason", null, false, user), AccountStandingException.Kind.INVALID);
        assertRefused(standing.sanction(UUID.randomUUID(), AccountStatus.BANNED, "reason", null, false, admin), AccountStandingException.Kind.NOT_FOUND);
        assertRefused(standing.lift(user, "reason", admin), AccountStandingException.Kind.CONFLICT);
        assertThat(repository.history(user, 10).collectList().block(WAIT)).isEmpty();
        assertThat(heard).isEmpty();
    }

    @Test
    void twoAdministratorsActingTogetherOnlyOneWins() {
        UUID user = person();

        List<Object> outcomes = Flux.range(0, 8)
                .flatMap(i -> standing.sanction(user, AccountStatus.RESTRICTED, "Reason " + i, null, false, admin)
                        .map(u -> (Object) "ok").onErrorResume(e -> Mono.just((Object) e)), 8)
                .collectList().block(WAIT);

        assertThat(outcomes.stream().filter("ok"::equals)).hasSize(1);
        assertThat(outcomes.stream().filter(o -> o instanceof AccountStandingException)).hasSize(7);
        assertThat(repository.history(user, 20).collectList().block(WAIT)).hasSize(1);
    }

    @Test
    void anElapsedSuspensionIsRecordedAsLiftedByTheJob() {
        UUID user = person();
        Clock past = Clock.fixed(Instant.now().minus(Duration.ofDays(2)), ZoneOffset.UTC);
        var earlier = new UserStandingService(repository, List.of(), past);
        earlier.sanction(user, AccountStatus.SUSPENDED, "Rude to a customer", past.instant().plus(Duration.ofDays(1)), false, admin).block(WAIT);

        TntUser before = repository.findById(user).block(WAIT);
        assertThat(before.status()).isEqualTo(AccountStatus.SUSPENDED);
        assertThat(before.effectiveStatus(Instant.now())).isEqualTo(AccountStatus.ACTIVE);

        Long lifted = standing.liftElapsedSuspensions(100).block(WAIT);

        assertThat(lifted).isGreaterThanOrEqualTo(1L);
        assertThat(repository.findById(user).block(WAIT).status()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(repository.history(user, 10).collectList().block(WAIT)).extracting(h -> h.toValue())
                .containsExactlyInAnyOrder("SUSPENDED", "ACTIVE");
    }

    @Test
    void searchFiltersByStatus() {
        UUID banned = person(), fine = person();
        standing.sanction(banned, AccountStatus.BANNED, "Fraud", null, false, admin).block(WAIT);

        var found = repository.search(new com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository.Search(
                AccountStatus.BANNED, null, null, 500, 0)).collectList().block(WAIT);

        assertThat(found).extracting(TntUser::userId).contains(banned).doesNotContain(fine);
    }

    @Test
    void supportMessagesAreLimitedAndCanBeHandled() {
        UUID user = person();
        var support = new SupportMessageService(repository);
        for (int i = 0; i < SupportMessageService.MAX_PER_HOUR; i++) {
            support.send(user, "message " + i).block(WAIT);
        }

        assertRefused(support.send(user, "one too many"), AccountStandingException.Kind.CONFLICT);
        assertRefused(support.send(person(), "   "), AccountStandingException.Kind.INVALID);

        var open = support.list(true, 100, 0).filter(m -> m.userId().equals(user)).collectList().block(WAIT);
        assertThat(open).hasSize(SupportMessageService.MAX_PER_HOUR);
        var handled = support.markHandled(open.get(0).id(), admin).block(WAIT);
        assertThat(handled.handledBy()).isEqualTo(admin);
        assertRefused(support.markHandled(open.get(0).id(), admin), AccountStandingException.Kind.NOT_FOUND);
        assertThat(support.list(true, 100, 0).filter(m -> m.userId().equals(user)).collectList().block(WAIT))
                .hasSize(SupportMessageService.MAX_PER_HOUR - 1);
    }

    private static void assertRefused(Mono<?> call, AccountStandingException.Kind kind) {
        assertThatThrownBy(() -> call.block(WAIT)).isInstanceOfSatisfying(AccountStandingException.class,
                e -> assertThat(e.kind()).isEqualTo(kind));
    }
}
