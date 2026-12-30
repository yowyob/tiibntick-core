package com.yowyob.tiibntick.core.actor.adapter.in.web;

import com.yowyob.tiibntick.core.actor.adapter.out.user.ActorCoreAccountDirectory;
import com.yowyob.tiibntick.core.actor.adapter.out.user.R2dbcTntUserRepository;
import com.yowyob.tiibntick.core.actor.application.service.SupportMessageService;
import com.yowyob.tiibntick.core.actor.application.service.TntUserService;
import com.yowyob.tiibntick.core.actor.support.PostgisTestDatabase;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.BindingContext;
import org.springframework.web.reactive.result.method.HandlerMethodArgumentResolver;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/** GET /api/v1/users/me with the gate OFF (nobody recorded before the route) on a real PostGIS (D-313, D-333). */
@DisplayName("GET /users/me — never a 404 for a person who can be registered")
class UserMeRegistrationIntegrationTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static PostgisTestDatabase database;
    private static WebTestClient web;
    private static DatabaseClient client;

    /** Caller from headers; the tenant is left out when X-No-Tenant is present (a token without tid). */
    private static class TestIdentity implements HandlerMethodArgumentResolver {
        @Override public boolean supportsParameter(MethodParameter p) { return p.hasParameterAnnotation(CurrentUser.class); }
        @Override public Mono<Object> resolveArgument(MethodParameter p, BindingContext c, ServerWebExchange e) {
            UUID id = UUID.fromString(e.getRequest().getHeaders().getFirst("X-Test-User"));
            UUID tenant = e.getRequest().getHeaders().getFirst("X-No-Tenant") != null ? null : TENANT;
            return Mono.just(new TntUserIdentity(id, tenant, UUID.nameUUIDFromBytes(id.toString().getBytes()), null, null, Set.of(), false));
        }
    }

    @BeforeAll
    static void start() throws Exception {
        database = PostgisTestDatabase.start();
        database.migrate();
        client = DatabaseClient.create(database.connectionFactory());
        var repository = new R2dbcTntUserRepository(client);
        // no AccountGateWebFilter in the chain: the gate is OFF
        web = WebTestClient.bindToController(
                        new UserController(new TntUserService(repository, new ActorCoreAccountDirectory(repository)),
                                new SupportMessageService(repository)))
                .argumentResolvers(r -> r.addCustomResolver(new TestIdentity()))
                .build();
    }

    @AfterAll
    static void stop() throws Exception {
        database.close();
    }

    @Test
    void aFirstCallWithTheGateOffRegistersThePersonAndAnswers200() {
        UUID person = UUID.randomUUID();

        web.get().uri("/api/v1/users/me").header("X-Test-User", person.toString()).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.data.userId").isEqualTo(person.toString())
                .jsonPath("$.data.status").isEqualTo("ACTIVE").jsonPath("$.data.identityVerified").isEqualTo(false);

        Long rows = client.sql("SELECT count(*) AS n FROM tnt_actor.tnt_user WHERE user_id = :u").bind("u", person)
                .map((r, m) -> r.get("n", Long.class)).one().block();
        org.assertj.core.api.Assertions.assertThat(rows).isEqualTo(1L);
        web.get().uri("/api/v1/users/me").header("X-Test-User", person.toString()).exchange().expectStatus().isOk();
    }

    @Test
    void aTokenWithoutATenantIs404WithAnExplicitCodeNotAnEmptyBody() {
        UUID person = UUID.randomUUID();

        web.get().uri("/api/v1/users/me").header("X-Test-User", person.toString()).header("X-No-Tenant", "1").exchange()
                .expectStatus().isNotFound().expectBody().jsonPath("$.error.code").isEqualTo("PERSON_NOT_REGISTERED");
    }
}
