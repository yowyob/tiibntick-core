package com.yowyob.tiibntick.core.actor.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.yowyob.tiibntick.core.actor.adapter.out.user.R2dbcTntUserRepository;
import com.yowyob.tiibntick.core.actor.domain.exception.AccountStandingException;
import com.yowyob.tiibntick.core.actor.support.PostgisTestDatabase;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;

/** One verification serves every profile; a profile rejection never un-verifies a person (D-262 Q19). */
class PersonIdentityServiceIntegrationTest {

    private static final Duration WAIT = Duration.ofSeconds(15);
    private static PostgisTestDatabase database;
    private static R2dbcTntUserRepository repository;
    private static PersonIdentityService identity;
    private final UUID officer = UUID.randomUUID();

    @BeforeAll
    static void start() throws Exception {
        database = PostgisTestDatabase.start();
        database.migrate();
        repository = new R2dbcTntUserRepository(DatabaseClient.create(database.connectionFactory()));
        identity = new PersonIdentityService(repository);
    }

    @AfterAll
    static void stop() throws Exception {
        database.close();
    }

    private UUID person() {
        UUID id = UUID.randomUUID();
        repository.touch(id, UUID.randomUUID(), null, "GO").block(WAIT);
        return id;
    }

    private String status(UUID id) {
        return repository.findById(id).block(WAIT).identityKycStatus();
    }

    @Test
    void submitThenApproveVerifiesThePersonOnceForAllProfiles() {
        UUID p = person();
        identity.onSubmitted(p).block(WAIT);
        assertThat(status(p)).isEqualTo("UNDER_REVIEW");

        identity.onProfileDecided(p, "VERIFIED", officer, null).block(WAIT);

        var row = repository.findById(p).block(WAIT);
        assertThat(row.identityVerified()).isTrue();
        assertThat(row.identityVerifiedAt()).isNotNull();
        assertThat(row.identityReviewedBy()).isEqualTo(officer);
        assertThat(repository.history(p, 10).collectList().block(WAIT)).extracting(h -> h.fromValue() + ">" + h.toValue())
                .containsExactlyInAnyOrder("PENDING>UNDER_REVIEW", "UNDER_REVIEW>VERIFIED");
    }

    @Test
    void aVerifiedPersonStaysVerifiedWhenAnotherProfileIsRejectedOrResubmitted() {
        UUID p = person();
        identity.onProfileDecided(p, "VERIFIED", officer, null).block(WAIT);

        identity.onProfileDecided(p, "REJECTED", officer, "blurred photo").block(WAIT);
        identity.onSubmitted(p).block(WAIT);

        assertThat(status(p)).isEqualTo("VERIFIED");
    }

    @Test
    void aRejectionKeepsItsReasonAndAResubmissionReopensTheReview() {
        UUID p = person();
        identity.onSubmitted(p).block(WAIT);
        identity.onProfileDecided(p, "REJECTED", officer, "ID card expired").block(WAIT);
        assertThat(repository.findById(p).block(WAIT).identityRejection()).isEqualTo("ID card expired");

        identity.onSubmitted(p).block(WAIT);

        assertThat(status(p)).isEqualTo("UNDER_REVIEW");
    }

    @Test
    void anUnknownPersonIsIgnoredAndNeverFailsTheProfileFlow() {
        identity.onSubmitted(UUID.randomUUID()).block(WAIT);
        identity.onProfileDecided(UUID.randomUUID(), "VERIFIED", officer, null).block(WAIT);
    }

    @Test
    void theAdministratorCanVerifyRejectAndWithdraw() {
        UUID p = person();

        assertThat(identity.decide(p, "VERIFIED", null, officer).block(WAIT).identityVerified()).isTrue();
        assertThat(identity.decide(p, "pending", "Document withdrawn by the issuer", officer).block(WAIT).identityKycStatus()).isEqualTo("PENDING");
        assertThat(repository.findById(p).block(WAIT).identityVerifiedAt()).isNull();
        assertThat(identity.decide(p, "REJECTED", "Photo does not match", officer).block(WAIT).identityRejection()).isEqualTo("Photo does not match");
    }

    @Test
    void decisionsAreValidated() {
        UUID p = person();
        assertRefused(identity.decide(p, "MAYBE", "x", officer), AccountStandingException.Kind.INVALID);
        assertRefused(identity.decide(p, "REJECTED", " ", officer), AccountStandingException.Kind.INVALID);
        assertRefused(identity.decide(UUID.randomUUID(), "VERIFIED", null, officer), AccountStandingException.Kind.NOT_FOUND);
        identity.decide(p, "VERIFIED", null, officer).block(WAIT);
        assertRefused(identity.decide(p, "VERIFIED", null, officer), AccountStandingException.Kind.CONFLICT);
    }

    private static void assertRefused(reactor.core.publisher.Mono<?> call, AccountStandingException.Kind kind) {
        assertThatThrownBy(() -> call.block(WAIT)).isInstanceOfSatisfying(AccountStandingException.class,
                e -> assertThat(e.kind()).isEqualTo(kind));
    }
}
