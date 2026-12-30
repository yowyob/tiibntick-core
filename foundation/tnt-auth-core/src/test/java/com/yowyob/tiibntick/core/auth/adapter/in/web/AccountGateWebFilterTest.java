package com.yowyob.tiibntick.core.auth.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.core.auth.application.port.out.ITntAccountDirectory;
import com.yowyob.tiibntick.core.auth.config.TntUserGateProperties;
import com.yowyob.tiibntick.core.auth.domain.model.AccountSnapshot;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import reactor.core.publisher.Mono;

class AccountGateWebFilterTest {

    private final UUID user = UUID.randomUUID(), tenant = UUID.randomUUID(), actor = UUID.randomUUID();
    private final AtomicInteger touches = new AtomicInteger();
    private final AtomicReference<UUID> seenActor = new AtomicReference<>();
    private AccountStatus status = AccountStatus.ACTIVE;
    private boolean registryDown;

    private final ITntAccountDirectory directory = new ITntAccountDirectory() {
        @Override public Mono<AccountSnapshot> touch(UUID userId, UUID tenantId, UUID kernelActorId, String platform) {
            touches.incrementAndGet();
            seenActor.set(kernelActorId);
            if (registryDown) return Mono.error(new IllegalStateException("db down"));
            return Mono.just(new AccountSnapshot(userId, status, "fraude suspectée", Instant.parse("2027-01-01T00:00:00Z"),
                    "PENDING", kernelActorId, Instant.now()));
        }
        @Override public Mono<UUID> kernelActorIdOf(UUID userId) { return Mono.empty(); }
    };

    private TntUserGateProperties properties(TntUserGateProperties.Mode mode) {
        TntUserGateProperties p = new TntUserGateProperties();
        p.setMode(mode);
        return p;
    }

    /** Runs a request as {@code user}; returns the HTTP status (200 when the chain was reached). */
    private int call(AccountGateWebFilter filter, HttpMethod method, String path) {
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.method(method, path));
        var auth = new UsernamePasswordAuthenticationToken(user.toString(), "n/a", List.of(
                new SimpleGrantedAuthority("TENANT_" + tenant), new SimpleGrantedAuthority("ACTOR_" + actor)));
        AtomicInteger reached = new AtomicInteger();
        filter.filter(exchange, ex -> { reached.incrementAndGet(); return Mono.empty(); })
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth)).block();
        return reached.get() == 1 ? 200 : exchange.getResponse().getStatusCode().value();
    }

    @Test
    void recordsThePersonWithTheKernelActorFromTheToken() {
        var filter = new AccountGateWebFilter(directory, properties(TntUserGateProperties.Mode.OBSERVE));
        assertThat(call(filter, HttpMethod.GET, "/api/v1/anything")).isEqualTo(200);
        assertThat(touches.get()).isEqualTo(1);
        assertThat(seenActor.get()).isEqualTo(actor);
    }

    @Test
    void theRegistryIsReadOncePerCachePeriod() {
        var filter = new AccountGateWebFilter(directory, properties(TntUserGateProperties.Mode.OBSERVE));
        call(filter, HttpMethod.GET, "/a"); call(filter, HttpMethod.GET, "/b"); call(filter, HttpMethod.POST, "/c");
        assertThat(touches.get()).isEqualTo(1);
        filter.invalidate(user);
        call(filter, HttpMethod.GET, "/d");
        assertThat(touches.get()).isEqualTo(2);
    }

    @Test
    void observeNeverRefusesButCountsWhatEnforceWouldRefuse() {
        status = AccountStatus.BANNED;
        var filter = new AccountGateWebFilter(directory, properties(TntUserGateProperties.Mode.OBSERVE));
        assertThat(call(filter, HttpMethod.POST, "/api/v1/deliveries")).isEqualTo(200);
        assertThat(filter.wouldBlockCount()).isEqualTo(1);
        assertThat(filter.blockedCount()).isZero();
    }

    @Test
    void enforceRefusesABannedAndASuspendedPersonEvenToRead() {
        status = AccountStatus.BANNED;
        var banned = new AccountGateWebFilter(directory, properties(TntUserGateProperties.Mode.ENFORCE));
        assertThat(call(banned, HttpMethod.GET, "/api/v1/deliveries")).isEqualTo(HttpStatus.FORBIDDEN.value());
        status = AccountStatus.SUSPENDED;
        var suspended = new AccountGateWebFilter(directory, properties(TntUserGateProperties.Mode.ENFORCE));
        assertThat(call(suspended, HttpMethod.GET, "/api/v1/deliveries")).isEqualTo(403);
    }

    @Test
    void aRestrictedPersonReadsButCannotWrite() {
        status = AccountStatus.RESTRICTED;
        var filter = new AccountGateWebFilter(directory, properties(TntUserGateProperties.Mode.ENFORCE));
        assertThat(call(filter, HttpMethod.GET, "/api/v1/deliveries")).isEqualTo(200);
        assertThat(call(filter, HttpMethod.POST, "/api/v1/deliveries")).isEqualTo(403);
    }

    @Test
    void theSupportMessageIsNeverBlocked() {
        status = AccountStatus.BANNED;
        var filter = new AccountGateWebFilter(directory, properties(TntUserGateProperties.Mode.ENFORCE));
        assertThat(call(filter, HttpMethod.POST, AccountGateWebFilter.SUPPORT_PATH)).isEqualTo(200);
    }

    @Test
    void anUnreadableRegistryLetsTheRequestThrough() {
        registryDown = true;
        var filter = new AccountGateWebFilter(directory, properties(TntUserGateProperties.Mode.ENFORCE));
        assertThat(call(filter, HttpMethod.POST, "/api/v1/deliveries")).isEqualTo(200);
        assertThat(filter.registryFailureCount()).isEqualTo(1);
    }

    @Test
    void offTouchesNothing() {
        var filter = new AccountGateWebFilter(directory, properties(TntUserGateProperties.Mode.OFF));
        assertThat(call(filter, HttpMethod.GET, "/x")).isEqualTo(200);
        assertThat(touches.get()).isZero();
    }

    @Test
    void anAnonymousRequestIsNotRecorded() {
        var filter = new AccountGateWebFilter(directory, properties(TntUserGateProperties.Mode.ENFORCE));
        MockServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/public"));
        AtomicInteger reached = new AtomicInteger();
        filter.filter(exchange, ex -> { reached.incrementAndGet(); return Mono.empty(); }).block();
        assertThat(reached.get()).isEqualTo(1);
        assertThat(touches.get()).isZero();
    }

    @Test
    void theModeChosenByAnAdministratorAtRunTimeReplacesThePropertyWithoutARestart() {
        status = AccountStatus.BANNED;
        var chosen = new AtomicReference<TntUserGateProperties.Mode>(null);
        var filter = new AccountGateWebFilter(directory, properties(TntUserGateProperties.Mode.OBSERVE), chosen::get);

        assertThat(call(filter, HttpMethod.GET, "/api/v1/deliveries")).as("no choice: the property OBSERVE applies").isEqualTo(200);
        chosen.set(TntUserGateProperties.Mode.ENFORCE);
        assertThat(call(filter, HttpMethod.GET, "/api/v1/deliveries")).as("ENFORCE chosen").isEqualTo(403);
        chosen.set(TntUserGateProperties.Mode.OBSERVE);
        assertThat(call(filter, HttpMethod.GET, "/api/v1/deliveries")).as("back to OBSERVE").isEqualTo(200);
        int touchedBeforeOff = touches.get();
        chosen.set(TntUserGateProperties.Mode.OFF);
        assertThat(call(filter, HttpMethod.GET, "/api/v1/deliveries")).as("OFF chosen over an OBSERVE property").isEqualTo(200);
        assertThat(touches.get()).isEqualTo(touchedBeforeOff);
        assertThat(filter.mode()).isEqualTo(TntUserGateProperties.Mode.OFF);
    }
}
