package com.yowyob.tiibntick.core.actor.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.core.actor.adapter.out.user.ActorCoreAccountDirectory;
import com.yowyob.tiibntick.core.actor.adapter.out.user.GateCacheInvalidationListener;
import com.yowyob.tiibntick.core.actor.adapter.out.user.R2dbcTntUserRepository;
import com.yowyob.tiibntick.core.actor.application.service.SupportMessageService;
import com.yowyob.tiibntick.core.actor.application.service.TntUserService;
import com.yowyob.tiibntick.core.actor.application.service.UserStandingService;
import com.yowyob.tiibntick.core.actor.support.PostgisTestDatabase;
import com.yowyob.tiibntick.core.auth.adapter.in.web.AccountGateWebFilter;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.config.TntUserGateProperties;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.core.MethodParameter;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.BindingContext;
import org.springframework.web.reactive.result.method.HandlerMethodArgumentResolver;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * The whole chain on a real database, in ENFORCE mode: an administrator bans a person over HTTP, the person is refused
 * at once, can still write to the support, and is let back in when reinstated (D-257 Q3b, Q7).
 */
class AccountStandingHttpIntegrationTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID ADMIN = UUID.randomUUID();
    private static PostgisTestDatabase database;
    private static WebTestClient web;

    /** Who calls, taken from a test header, as the security chain would have authenticated them. */
    private static class TestIdentity implements HandlerMethodArgumentResolver {
        @Override public boolean supportsParameter(MethodParameter p) { return p.hasParameterAnnotation(CurrentUser.class); }
        @Override public Mono<Object> resolveArgument(MethodParameter p, BindingContext c, ServerWebExchange e) {
            UUID id = UUID.fromString(e.getRequest().getHeaders().getFirst("X-Test-User"));
            return Mono.just(new TntUserIdentity(id, TENANT, null, null, null, Set.of(), false));
        }
    }

    @BeforeAll
    static void start() throws Exception {
        database = PostgisTestDatabase.start();
        database.migrate();
        var repository = new R2dbcTntUserRepository(DatabaseClient.create(database.connectionFactory()));
        var props = new TntUserGateProperties();
        props.setMode(TntUserGateProperties.Mode.ENFORCE);
        var gate = new AccountGateWebFilter(new ActorCoreAccountDirectory(repository), props);
        var beans = new StaticListableBeanFactory(Map.of("gate", gate));
        var listener = new GateCacheInvalidationListener(beans.getBeanProvider(AccountGateWebFilter.class));
        var standing = new UserStandingService(repository,
                List.<com.yowyob.tiibntick.core.actor.application.port.out.UserStandingListener>of(listener), Clock.systemUTC());
        var support = new SupportMessageService(repository);

        web = WebTestClient
                .bindToController(new UserAdminController(standing, support, repository,
                                new com.yowyob.tiibntick.core.actor.application.service.PersonIdentityService(repository)),
                        new UserController(new TntUserService(repository), support))
                .controllerAdvice(new ActorExceptionHandler())
                .webFilter(
                        // plays the security chain: authenticates the caller from the test header
                        (exchange, chain) -> {
                            String who = exchange.getRequest().getHeaders().getFirst("X-Test-User");
                            var auth = new UsernamePasswordAuthenticationToken(who, "n/a", List.of(
                                    new SimpleGrantedAuthority("TENANT_" + TENANT),
                                    new SimpleGrantedAuthority("ACTOR_" + UUID.nameUUIDFromBytes(who.getBytes()))));
                            return chain.filter(exchange).contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
                        },
                        (WebFilterAdapter) gate::filter)
                .argumentResolvers(r -> r.addCustomResolver(new TestIdentity()))
                .build();
    }

    /** Lets a method reference be passed where several filters are listed. */
    private interface WebFilterAdapter extends org.springframework.web.server.WebFilter { }

    @AfterAll
    static void stop() throws Exception {
        database.close();
    }

    private WebTestClient.RequestHeadersSpec<?> asUser(UUID who, String method, String uri, Object body) {
        var spec = web.method(org.springframework.http.HttpMethod.valueOf(method)).uri(uri).header("X-Test-User", who.toString());
        return body == null ? spec : ((WebTestClient.RequestBodySpec) spec).contentType(org.springframework.http.MediaType.APPLICATION_JSON).bodyValue(body);
    }

    @Test
    void banRefusesAtOnceSupportStaysOpenAndLiftingLetsThePersonBack() {
        UUID person = UUID.randomUUID();
        asUser(person, "GET", "/api/v1/users/me", null).exchange().expectStatus().isOk();

        asUser(ADMIN, "POST", "/api/v1/admin/persons/" + person + "/sanction",
                Map.of("status", "BANNED", "reason", "Parcel stolen twice", "immediate", true))
                .exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("BANNED");

        asUser(person, "GET", "/api/v1/users/me", null).exchange().expectStatus().isForbidden()
                .expectBody().jsonPath("$.code").isEqualTo("ACCOUNT_BANNED")
                .jsonPath("$.reason").isEqualTo("Parcel stolen twice")
                .jsonPath("$.support").isEqualTo("/api/v1/users/me/support-message");

        asUser(person, "POST", "/api/v1/users/me/support-message", Map.of("body", "I did not do this"))
                .exchange().expectStatus().isAccepted();

        asUser(ADMIN, "GET", "/api/v1/admin/persons/support-messages", null).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$[?(@.userId == '" + person + "')].body").isEqualTo("I did not do this");

        asUser(ADMIN, "POST", "/api/v1/admin/persons/" + person + "/lift", Map.of("reason", "Investigation closed"))
                .exchange().expectStatus().isOk();

        asUser(person, "GET", "/api/v1/users/me", null).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.data.status").isEqualTo("ACTIVE");

        asUser(ADMIN, "GET", "/api/v1/admin/persons/" + person, null).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.history.length()").isEqualTo(2);
    }

    @Test
    void aRestrictedPersonReadsButCannotWrite() {
        UUID person = UUID.randomUUID();
        asUser(person, "GET", "/api/v1/users/me", null).exchange().expectStatus().isOk();
        asUser(ADMIN, "POST", "/api/v1/admin/persons/" + person + "/sanction",
                Map.of("status", "RESTRICTED", "reason", "Fraud report under review")).exchange().expectStatus().isOk();

        asUser(person, "GET", "/api/v1/users/me", null).exchange().expectStatus().isOk();
        asUser(person, "POST", "/api/v1/something", Map.of()).exchange().expectStatus().isForbidden()
                .expectBody().jsonPath("$.code").isEqualTo("ACCOUNT_RESTRICTED");
    }

    @Test
    void badRequestsGetClearStatuses() {
        UUID person = UUID.randomUUID();
        asUser(person, "GET", "/api/v1/users/me", null).exchange().expectStatus().isOk();

        asUser(ADMIN, "POST", "/api/v1/admin/persons/" + person + "/sanction", Map.of("status", "BANNED", "reason", ""))
                .exchange().expectStatus().isBadRequest();
        asUser(ADMIN, "POST", "/api/v1/admin/persons/" + person + "/sanction", Map.of("status", "WHATEVER", "reason", "reason"))
                .exchange().expectStatus().isBadRequest();
        asUser(ADMIN, "POST", "/api/v1/admin/persons/" + UUID.randomUUID() + "/sanction", Map.of("status", "BANNED", "reason", "reason"))
                .exchange().expectStatus().isNotFound();
        asUser(ADMIN, "POST", "/api/v1/admin/persons/" + person + "/lift", Map.of("reason", "nothing to lift"))
                .exchange().expectStatus().isEqualTo(409);
        assertThat(true).isTrue();
    }
}
