package com.yowyob.tiibntick.core.administration.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.yowyob.tiibntick.core.administration.application.service.AccountGateModeService;
import com.yowyob.tiibntick.core.administration.application.service.AdminActionJournal;
import com.yowyob.tiibntick.core.administration.support.PostgisTestDatabase;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.config.TntUserGateProperties;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.roles.adapter.in.web.TntPermissionAspect;
import com.yowyob.tiibntick.core.roles.adapter.in.web.TntRoleExceptionHandler;
import com.yowyob.tiibntick.core.roles.application.port.out.ReactivePermissionResolver;
import com.yowyob.tiibntick.core.roles.application.service.TntPermissionEvaluator;
import com.yowyob.tiibntick.core.roles.application.service.TntRoleDefinitionRegistry;
import java.time.Duration;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.BindingContext;
import org.springframework.web.reactive.result.method.HandlerMethodArgumentResolver;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * The person-gate routes end to end on PostGIS: real controller behind the real {@code @RequirePermission} aspect and
 * permission evaluator, real service and journal on the migrated schema (D-313).
 */
@Tag("integration")
@DisplayName("Account gate — HTTP routes, permission and journal on PostGIS")
class AccountGateControllerHttpIntegrationTest {

    private static final String ROUTE = "/api/v1/admin/account-gate";
    private static final UUID ADMIN = UUID.randomUUID();

    static PostgisTestDatabase db;
    static WebTestClient web;
    static AccountGateModeService service;
    static AdminActionJournal journal;

    @BeforeAll
    static void start() throws Exception {
        db = PostgisTestDatabase.start();
        db.migrate();
        DatabaseClient client = DatabaseClient.create(db.connectionFactory());
        journal = new AdminActionJournal(client);
        TntUserGateProperties properties = new TntUserGateProperties();
        service = new AccountGateModeService(client, journal, properties,
                new StaticListableBeanFactory().getBeanProvider(
                        com.yowyob.tiibntick.core.auth.adapter.in.web.AccountGateWebFilter.class));
        TntPermissionEvaluator evaluator = new TntPermissionEvaluator(mock(ReactivePermissionResolver.class),
                new TntRoleDefinitionRegistry());
        AspectJProxyFactory factory = new AspectJProxyFactory(new AccountGateController(service));
        factory.setProxyTargetClass(true);
        factory.addAspect(new TntPermissionAspect(evaluator));
        web = WebTestClient.bindToController((Object) factory.getProxy())
                .controllerAdvice(new TntRoleExceptionHandler())
                .argumentResolvers(cfg -> cfg.addCustomResolver(new HandlerMethodArgumentResolver() {
                    @Override public boolean supportsParameter(MethodParameter p) {
                        return p.hasParameterAnnotation(CurrentUser.class);
                    }
                    @Override public Mono<Object> resolveArgument(MethodParameter p, BindingContext b, ServerWebExchange e) {
                        return Mono.just(new TntUserIdentity(ADMIN, UUID.randomUUID(), ADMIN, null, null, Set.of(), false));
                    }
                }))
                .webFilter((exchange, chain) -> {
                    String perms = exchange.getRequest().getHeaders().getFirst("X-Test-Perms");
                    if (perms == null) {
                        return chain.filter(exchange);
                    }
                    var auth = new TestingAuthenticationToken("user", "n/a", Arrays.stream(perms.split(","))
                            .filter(p -> !p.isBlank()).map(SimpleGrantedAuthority::new).toList());
                    auth.setAuthenticated(true);
                    return chain.filter(exchange).contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth));
                })
                .build();
    }

    @AfterAll
    static void stop() throws Exception {
        if (db != null) {
            db.close();
        }
    }

    @Test
    void onlyThePlatformAdministratorReadsOrChangesTheMode() {
        for (String role : new String[] {"", "ROLE_ORG_ADMIN", "ROLE_AGENCY_MANAGER", "platform-options:handover-manage"}) {
            web.get().uri(ROUTE).header("X-Test-Perms", role).exchange().expectStatus().isForbidden();
            web.put().uri(ROUTE).header("X-Test-Perms", role).contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{\"mode\":\"ENFORCE\",\"reason\":\"not allowed\"}").exchange().expectStatus().isForbidden();
        }
        web.get().uri(ROUTE).header("X-Test-Perms", "ROLE_TNT_ADMIN").exchange().expectStatus().isOk();
        web.get().uri(ROUTE).header("X-Test-Perms", "platform-options:account-gate-manage").exchange().expectStatus().isOk();
    }

    @Test
    void getShowsTheDeploymentDefaultThenTheChangeThenTheJournalHoldsIt() {
        web.get().uri(ROUTE).header("X-Test-Perms", "ROLE_TNT_ADMIN").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.mode").isEqualTo("OBSERVE")
                .jsonPath("$.deploymentDefault").isEqualTo("OBSERVE")
                .jsonPath("$.chosenByAdministrator").isEqualTo(false);

        web.put().uri(ROUTE).header("X-Test-Perms", "ROLE_TNT_ADMIN").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"mode\":\"ENFORCE\",\"reason\":\"No false positive during two weeks\"}")
                .exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.mode").isEqualTo("ENFORCE")
                .jsonPath("$.chosenByAdministrator").isEqualTo(true)
                .jsonPath("$.updatedBy").isEqualTo(ADMIN.toString());

        web.get().uri(ROUTE).header("X-Test-Perms", "ROLE_TNT_ADMIN").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.mode").isEqualTo("ENFORCE");
        assertThat(service.current()).isEqualTo(TntUserGateProperties.Mode.ENFORCE);
        var rows = journal.search(ADMIN, AccountGateModeService.ACTION, null, "account-gate", null, null, 0, 10)
                .block(Duration.ofSeconds(15));
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0)).containsEntry("reason", "No false positive during two weeks");
    }

    @Test
    void aMissingReasonAnUnknownModeOrAMissingModeIsA400AndChangesNothing() {
        web.put().uri(ROUTE).header("X-Test-Perms", "ROLE_TNT_ADMIN").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"mode\":\"OFF\"}").exchange().expectStatus().isBadRequest();
        web.put().uri(ROUTE).header("X-Test-Perms", "ROLE_TNT_ADMIN").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"mode\":\"OFF\",\"reason\":\"  \"}").exchange().expectStatus().isBadRequest();
        web.put().uri(ROUTE).header("X-Test-Perms", "ROLE_TNT_ADMIN").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"mode\":\"PANIC\",\"reason\":\"Unknown mode\"}").exchange().expectStatus().isBadRequest();
        web.put().uri(ROUTE).header("X-Test-Perms", "ROLE_TNT_ADMIN").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"reason\":\"No mode given\"}").exchange().expectStatus().isBadRequest();
        assertThat(service.current()).isNotEqualTo(TntUserGateProperties.Mode.OFF);
    }
}
