package com.yowyob.tiibntick.bootstrap.bridge;

import com.yowyob.tiibntick.core.organization.application.port.out.KernelOrganizationPort;
import com.yowyob.tiibntick.core.organization.domain.model.KernelOrganizationDto;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import io.github.resilience4j.reactor.retry.RetryOperator;
import io.github.resilience4j.timelimiter.TimeLimiter;
import io.github.resilience4j.timelimiter.TimeLimiterRegistry;
import io.github.resilience4j.reactor.timelimiter.TimeLimiterOperator;
import io.netty.channel.ChannelOption;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.UUID;

/**
 * Single KernelBridge configuration — the ONLY place in the project where WebClient
 * beans targeting the Yowyob Kernel (RT-comops) are defined.
 *
 * <p>All kernel adapters ({@code KernelRoleProvisioningAdapter}, {@code KernelOrganizationAdapter},
 * {@code KernelThirdPartyAdapter}, {@code KernelPermissionAdapter}, {@code KernelPaymentGatewayAdapter},
 * etc.) must use one of the beans defined here. Module-level {@code @ConditionalOnMissingBean}
 * fallbacks in {@code tnt-common-core}, {@code tnt-administration-core}, {@code tnt-product-core},
 * {@code tnt-billing-wallet} are superseded by these definitions and are effectively dead code.
 *
 * <p>Imported by {@link com.yowyob.tiibntick.bootstrap.TiiBnTickApplication} via {@code @Import}.
 *
 * <p>Properties (override via env vars or application-prod.yml):
 * <pre>
 * tnt.kernel.base-url             = TNT_KERNEL_BASE_URL    (default: https://kernel-core.yowyob.com/kernel-api)
 * tnt.kernel.api-key              = TNT_KERNEL_API_KEY
 * tnt.kernel.client-id            = TNT_KERNEL_CLIENT_ID   (default: tibntick-backend)
 * tnt.kernel.connect-timeout-ms   = TNT_KERNEL_CONNECT_TIMEOUT_MS  (default: 2000)
 * tnt.kernel.response-timeout-ms  = TNT_KERNEL_RESPONSE_TIMEOUT_MS (default: 5000)
 * </pre>
 *
 * <h3>Resilience (Chantier D · Audit n°6 · S4)</h3>
 * <p>Every bean built here (auth, roles, organization, third-party/notifications — every
 * caller ultimately shares one of these three WebClients, see the class Javadoc above)
 * is guarded by a connect/response timeout on the underlying {@code reactor-netty}
 * {@link HttpClient}, plus a per-bean Resilience4j circuit breaker + time limiter + retry
 * triplet, following the same pattern as {@code tnt-trust-core}'s
 * {@code TrustEventRestClientAdapter} (§15.3 of {@code TNT_CORE_Connexion_Trust_Module.md}).
 * Unlike trust's adapter — where the triplet is applied via method-level annotations on a
 * Spring-managed bean — these WebClients are built once at context-refresh time inside a
 * {@code @Bean} factory method, so annotations (evaluated per-invocation via AOP) cannot
 * apply here; the equivalent behavior is instead composed directly into an
 * {@link ExchangeFilterFunction} using the resilience4j-reactor operators
 * ({@link CircuitBreakerOperator}, {@link TimeLimiterOperator}, {@link RetryOperator}),
 * so every call made through the WebClient — regardless of which module's adapter issues
 * it — is covered without having to touch each of the ~20 Kernel adapter classes
 * individually. Retry only re-attempts on transport-level failures (connection
 * refused/reset, timeout) — never on an already-open circuit ({@code CallNotPermittedException}
 * is explicitly ignored) — so a slow/down Kernel degrades to a fast, explicit error instead of
 * amplifying load with retries on genuine 4xx/5xx application responses.
 * Named instances: {@code kernelWebClient}, {@code kernelOrganizationWebClient},
 * {@code kernelTpWebClient}, {@code kernelUserWebClient}, {@code kernelFileWebClient},
 * {@code kernelPaymentWebClient} (see {@code resilience4j.*} in {@code application.yml}). An instance with no
 * entry there silently gets Resilience4j's library defaults (1 s time limit, 3 attempts): every named
 * instance MUST be declared, which {@code KernelResilienceConfigTest} enforces.
 *
 * @author MANFOUO Braun
 */
@Slf4j
@Configuration
public class KernelBridgeConfig {

    @Value("${tnt.kernel.base-url:https://kernel-core.yowyob.com/kernel-api}")
    private String kernelBaseUrl;

    @Value("${tnt.kernel.api-key:changeme-kernel-api-key}")
    private String kernelApiKey;

    @Value("${tnt.kernel.client-id:tibntick-backend}")
    private String kernelClientId;

    /**
     * Compte de service aupres du noyau. Sans lui, les appels qui exigent un contexte UTILISATEUR
     * (declaration des roles de la solution) repondent 403 : la porte du noyau refuse une cle d'API
     * nue. Vide par defaut, la synchronisation des roles est alors simplement inactive.
     */
    @Value("${tnt.kernel.service-account.username:}")
    private String serviceAccountUsername;

    @Value("${tnt.kernel.service-account.password:}")
    private String serviceAccountPassword;

    /**
     * Locataire que le compte de service envoie en {@code X-Tenant-Id} pour ouvrir sa session.
     *
     * <p>Cette propriete lisait {@code tnt.roles.system-tenant-id}, et confondre les deux coute un
     * 401 tres difficile a lire. Ce sont deux choses distinctes :</p>
     * <ul>
     *   <li>{@code tnt.roles.system-tenant-id} : l'espace dans lequel le role-sync DECLARE les
     *       roles de la solution ;</li>
     *   <li>cette propriete : le locataire dans lequel le NOYAU a cree le compte machine
     *       {@code tnt-service}. Le noyau n'accepte la connexion que pour ce locataire, et le
     *       jeton qu'il emet ne vaut que pour lui.</li>
     * </ul>
     *
     * <p>Le symptome quand elles divergent : {@code POST /api/auth/login} repond
     * <strong>401, pas 403</strong>. Cela ressemble a une cle d'API invalide ou a un mot de passe
     * faux, alors qu'aucun des deux n'est en cause — seul l'en-tete de locataire l'est. C'est
     * arrive en production le 07/12/2026 : les onze roles du domaine sont restes {@code DEAD} dans
     * l'outbox pendant deux jours, le temps de trouver.</p>
     *
     * <p>Le defaut reprend le locataire que le noyau utilise pour creer ce compte (voir
     * {@code TntServiceAccountBootstrapProperties} cote noyau), afin qu'un changement de l'espace
     * des roles ne casse plus la connexion du compte machine.</p>
     */
    @Value("${tnt.kernel.service-account.tenant-id:00000000-0000-0000-0000-000000000001}")
    private UUID serviceAccountTenantId;

    @Value("${tnt.kernel.connect-timeout-ms:2000}")
    private int kernelConnectTimeoutMs;

    @Value("${tnt.kernel.response-timeout-ms:5000}")
    private int kernelResponseTimeoutMs;

    /** Response timeout of file transfers (upload scans and types the file before answering). */
    @Value("${tnt.kernel.file-response-timeout-ms:30000}")
    private int kernelFileResponseTimeoutMs;

    /**
     * Primary Kernel WebClient — used by the majority of adapters.
     * Qualified as "kernelWebClient"; all module-level fallback beans defer to this.
     */
    @Bean("kernelWebClient")
    public WebClient kernelWebClient(
            WebClient.Builder builder,
            CircuitBreakerRegistry circuitBreakerRegistry,
            TimeLimiterRegistry timeLimiterRegistry,
            RetryRegistry retryRegistry) {
        log.info("KernelBridge → {} (client-id: {})", kernelBaseUrl, kernelClientId);
        return builder.clone()
                .baseUrl(kernelBaseUrl)
                .defaultHeader("X-Api-Key", kernelApiKey)
                .defaultHeader("X-Client-Id", kernelClientId)
                .defaultHeader("X-Solution-Code", "TNT")
                .clientConnector(timeoutConnector())
                .filter(resilience("kernelWebClient", circuitBreakerRegistry, timeLimiterRegistry, retryRegistry))
                .filter(logRequest())
                .filter(logResponse())
                .build();
    }

    /**
     * Fournisseur du jeton du compte de service. Il se connecte avec le WebClient primaire (clé
     * d'API seule), ce qui suffit pour {@code /api/auth/login}.
     */
    @Bean
    public KernelServiceAccountTokenProvider kernelServiceAccountTokenProvider(
            @org.springframework.beans.factory.annotation.Qualifier("kernelWebClient") WebClient kernelWebClient) {
        KernelServiceAccountTokenProvider provider = new KernelServiceAccountTokenProvider(
                kernelWebClient, serviceAccountUsername, serviceAccountPassword, serviceAccountTenantId);
        if (!provider.estConfigure()) {
            log.warn("Aucun compte de service noyau configure (tnt.kernel.service-account.*) : la "
                    + "declaration des roles de la solution restera en 403 cote noyau.");
        }
        return provider;
    }

    /**
     * WebClient DÉDIÉ aux appels qui exigent un contexte utilisateur côté noyau — aujourd'hui la
     * seule déclaration des rôles de la solution.
     *
     * <p>Pourquoi un bean à part plutôt qu'un filtre sur {@code kernelWebClient} : celui-ci est
     * partagé par une vingtaine d'adaptateurs, dont des appels faits <b>pour le compte d'un
     * utilisateur réel</b>. Y poser le jeton du compte de service changerait l'identité de
     * l'appelant sur tous ces flux — exactement le genre de confusion de droits qu'on cherche à
     * éviter.</p>
     */
    @Bean("kernelServiceAccountWebClient")
    public WebClient kernelServiceAccountWebClient(
            WebClient.Builder builder,
            CircuitBreakerRegistry circuitBreakerRegistry,
            TimeLimiterRegistry timeLimiterRegistry,
            RetryRegistry retryRegistry,
            KernelServiceAccountTokenProvider tokenProvider) {
        return builder.clone()
                .baseUrl(kernelBaseUrl)
                .defaultHeader("X-Api-Key", kernelApiKey)
                .defaultHeader("X-Client-Id", kernelClientId)
                .defaultHeader("X-Solution-Code", "TNT")
                .clientConnector(timeoutConnector())
                .filter(resilience("kernelServiceAccountWebClient", circuitBreakerRegistry, timeLimiterRegistry,
                        retryRegistry))
                .filter(propagateServiceAccountToken(tokenProvider))
                .filter(logRequest())
                .filter(logResponse())
                .build();
    }

    /**
     * Kernel WebClient for the <b>platform money operations</b> of {@code tnt-billing-wallet} (lot L5, spec §4):
     * escrow release/refund/freeze/unfreeze, compensation fund, cash collections. Same service-account identity as
     * {@code kernelServiceAccountWebClient}, but its own Resilience4j instances with <b>no transport retry</b>: a
     * timed-out POST may already have moved money in the Kernel.
     */
    @Bean("kernelSettlementWebClient")
    public WebClient kernelSettlementWebClient(
            WebClient.Builder builder,
            CircuitBreakerRegistry circuitBreakerRegistry,
            TimeLimiterRegistry timeLimiterRegistry,
            RetryRegistry retryRegistry,
            KernelServiceAccountTokenProvider tokenProvider) {
        return builder.clone()
                .baseUrl(kernelBaseUrl)
                .defaultHeader("X-Api-Key", kernelApiKey)
                .defaultHeader("X-Client-Id", kernelClientId)
                .defaultHeader("X-Solution-Code", "TNT")
                .clientConnector(timeoutConnector())
                .filter(resilience("kernelSettlementWebClient", circuitBreakerRegistry, timeLimiterRegistry,
                        retryRegistry))
                .filter(propagateServiceAccountToken(tokenProvider))
                .filter(logRequest())
                .filter(logResponse())
                .build();
    }

    /**
     * Ajoute le jeton du compte de service. S'il n'y en a pas, la requête part sans en-tête
     * d'autorisation : le noyau répondra 403 et le worker réessaiera, ce qui est préférable à une
     * exception qui ferait tomber l'appelant.
     */
    private ExchangeFilterFunction propagateServiceAccountToken(KernelServiceAccountTokenProvider tokenProvider) {
        return (request, next) -> tokenProvider.accessToken()
                .map(token -> ClientRequest.from(request)
                        .header("Authorization", "Bearer " + token)
                        .build())
                .defaultIfEmpty(request)
                .flatMap(next::exchange);
    }

    /**
     * Kernel WebClient for Organization calls ({@code tnt-organization-core}).
     * Same base credentials as {@code kernelWebClient}, plus the platform service-account
     * Bearer — {@code GET /api/organizations/{id}} rejects API-key-only callers (401/403),
     * which {@code KernelOrganizationAdapter} used to collapse into “org not found” and
     * block Approuver {@code syncPlatformCore}.
     * Overrides {@code OrganizationCoreAutoConfiguration#kernelOrganizationWebClient()}.
     */
    @Bean("kernelOrganizationWebClient")
    public WebClient kernelOrganizationWebClient(
            WebClient.Builder builder,
            CircuitBreakerRegistry circuitBreakerRegistry,
            TimeLimiterRegistry timeLimiterRegistry,
            RetryRegistry retryRegistry,
            KernelServiceAccountTokenProvider tokenProvider) {
        return builder.clone()
                .baseUrl(kernelBaseUrl)
                .defaultHeader("X-Api-Key", kernelApiKey)
                .defaultHeader("X-Client-Id", kernelClientId)
                .defaultHeader("X-Solution-Code", "TNT")
                .clientConnector(timeoutConnector())
                .filter(resilience("kernelOrganizationWebClient", circuitBreakerRegistry, timeLimiterRegistry, retryRegistry))
                .filter(propagateServiceAccountToken(tokenProvider))
                .filter(logRequest())
                .filter(logResponse())
                .build();
    }

    /**
     * Kernel WebClient for ThirdParty calls ({@code tnt-tp-core}).
     * Propagates the caller's Bearer JWT so the Kernel can apply user-scoped access control
     * on endpoints like GET /api/third-parties/{id} that require user context.
     * Overrides {@code TntTpCoreAutoConfiguration#kernelTpWebClient()}.
     */
    @Bean("kernelTpWebClient")
    public WebClient kernelTpWebClient(
            WebClient.Builder builder,
            CircuitBreakerRegistry circuitBreakerRegistry,
            TimeLimiterRegistry timeLimiterRegistry,
            RetryRegistry retryRegistry) {
        return builder.clone()
                .baseUrl(kernelBaseUrl)
                .defaultHeader("X-Api-Key", kernelApiKey)
                .defaultHeader("X-Client-Id", kernelClientId)
                .defaultHeader("X-Solution-Code", "TNT")
                .clientConnector(timeoutConnector())
                .filter(propagateBearerToken())
                .filter(resilience("kernelTpWebClient", circuitBreakerRegistry, timeLimiterRegistry, retryRegistry))
                .filter(logRequest())
                .filter(logResponse())
                .build();
    }

    /**
     * Kernel WebClient for calls made <b>on behalf of the authenticated end user</b>
     * ({@code GET /api/actors/me}, {@code PUT /api/actors/me/identity}, ...): same credentials
     * as {@link #kernelWebClient}, plus the caller's Bearer JWT propagated from the reactive
     * security context so the Kernel resolves "me" to the right actor.
     * Used by {@code tnt-actor-core}'s {@code KernelActorAdapter}.
     */
    @Bean("kernelUserWebClient")
    public WebClient kernelUserWebClient(
            WebClient.Builder builder,
            CircuitBreakerRegistry circuitBreakerRegistry,
            TimeLimiterRegistry timeLimiterRegistry,
            RetryRegistry retryRegistry) {
        return builder.clone()
                .baseUrl(kernelBaseUrl)
                .defaultHeader("X-Api-Key", kernelApiKey)
                .defaultHeader("X-Client-Id", kernelClientId)
                .defaultHeader("X-Solution-Code", "TNT")
                .clientConnector(timeoutConnector())
                .filter(propagateBearerToken())
                .filter(resilience("kernelUserWebClient", circuitBreakerRegistry, timeLimiterRegistry, retryRegistry))
                .filter(logRequest())
                .filter(logResponse())
                .build();
    }

    /**
     * Kernel WebClient for <b>file transfers</b> on behalf of the signed-in user ({@code POST /api/files},
     * profile photo): like {@link #kernelUserWebClient} but with a transfer-sized response timeout and no
     * transport retry. A multipart body is streamed from the incoming request and cannot be replayed, and the
     * Kernel scans the file before answering, which routinely takes longer than the 5 s of ordinary calls.
     */
    @Bean("kernelFileWebClient")
    public WebClient kernelFileWebClient(
            WebClient.Builder builder,
            CircuitBreakerRegistry circuitBreakerRegistry,
            TimeLimiterRegistry timeLimiterRegistry,
            RetryRegistry retryRegistry) {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, kernelConnectTimeoutMs)
                .responseTimeout(Duration.ofMillis(kernelFileResponseTimeoutMs));
        return builder.clone()
                .baseUrl(kernelBaseUrl)
                .defaultHeader("X-Api-Key", kernelApiKey)
                .defaultHeader("X-Client-Id", kernelClientId)
                .defaultHeader("X-Solution-Code", "TNT")
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .filter(propagateBearerToken())
                .filter(resilience("kernelFileWebClient", circuitBreakerRegistry, timeLimiterRegistry, retryRegistry))
                .filter(logRequest())
                .filter(logResponse())
                .build();
    }

    /**
     * Kernel WebClient for Payment/Wallet calls ({@code tnt-billing-wallet}).
     * Points to the same Kernel base URL with the same credentials — no new network
     * configuration, per the payment/wallet delegation workstream (see
     * {@code docs/audits/remediation/workstream-payment-billing-kernel-delegation.md}).
     * Used by {@code KernelPaymentGatewayAdapter} to call the Kernel's
     * {@code payment-controller} ({@code /api/payments/wallets/**}).
     * Covered by the same connect/response timeout + circuit breaker/retry triplet as
     * every other Kernel WebClient (Chantier D · Audit n°6 · S4).
     */
    @Bean("kernelPaymentWebClient")
    public WebClient kernelPaymentWebClient(
            WebClient.Builder builder,
            CircuitBreakerRegistry circuitBreakerRegistry,
            TimeLimiterRegistry timeLimiterRegistry,
            RetryRegistry retryRegistry) {
        return builder.clone()
                .baseUrl(kernelBaseUrl)
                .defaultHeader("X-Api-Key", kernelApiKey)
                .defaultHeader("X-Client-Id", kernelClientId)
                .defaultHeader("X-Solution-Code", "TNT")
                .clientConnector(timeoutConnector())
                // The Kernel wallet is bound to the END USER (wallets/mine, transfers, withdrawals…):
                // forward the caller's bearer token when the call runs inside a request. Scheduler /
                // Kafka-driven calls (order polling) have no JWT in context and keep API-key auth only.
                .filter(propagateBearerToken())
                .filter(resilience("kernelPaymentWebClient", circuitBreakerRegistry, timeLimiterRegistry, retryRegistry))
                .filter(logRequest())
                .filter(logResponse())
                .build();
    }

    /**
     * Reactor-netty connector enforcing connect + response timeouts on every Kernel call.
     * Defaults: connect 2s / response 5s (see {@code tnt.kernel.*-timeout-ms}).
     */
    private ReactorClientHttpConnector timeoutConnector() {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, kernelConnectTimeoutMs)
                .responseTimeout(Duration.ofMillis(kernelResponseTimeoutMs));
        return new ReactorClientHttpConnector(httpClient);
    }

    /**
     * Composes the circuit breaker / time limiter / retry triplet for the named Kernel
     * WebClient instance, applied around every request made through it.
     *
     * <p>Order (innermost to outermost): {@link TimeLimiterOperator} bounds a single attempt,
     * {@link CircuitBreakerOperator} records the outcome and short-circuits when open,
     * {@link RetryOperator} re-subscribes (triggering a fresh HTTP call) on transport
     * failures only — this is the same ordering Resilience4j recommends
     * (Retry ⊃ CircuitBreaker ⊃ TimeLimiter ⊃ call).
     */
    private ExchangeFilterFunction resilience(
            String instanceName,
            CircuitBreakerRegistry circuitBreakerRegistry,
            TimeLimiterRegistry timeLimiterRegistry,
            RetryRegistry retryRegistry) {
        CircuitBreaker circuitBreaker = circuitBreakerRegistry.circuitBreaker(instanceName);
        TimeLimiter timeLimiter = timeLimiterRegistry.timeLimiter(instanceName);
        Retry retry = retryRegistry.retry(instanceName);

        return (request, next) -> Mono.defer(() -> callWithBreaker(circuitBreaker, next.exchange(request)
                        .transformDeferred(TimeLimiterOperator.of(timeLimiter))))
                .transformDeferred(RetryOperator.of(retry))
                .doOnError(ex -> log.warn("Kernel call via {} failed: {} → {}: {}",
                        instanceName, request.method(), request.url(), ex.toString()));
    }

    /**
     * Circuit-breaker accounting for one exchange. Unlike {@code CircuitBreakerOperator}, which
     * only sees reactive error signals, this also records an HTTP <strong>5xx response</strong> as
     * a failure: {@code exchange()} completes normally with a 5xx {@code ClientResponse}, so a
     * Kernel answering 500 on every call would otherwise never open the breaker. The response
     * itself is passed through untouched, so callers keep seeing exactly what they saw before
     * (including passthrough proxies that relay the Kernel's error body).
     */
    private static Mono<org.springframework.web.reactive.function.client.ClientResponse> callWithBreaker(
            CircuitBreaker circuitBreaker, Mono<org.springframework.web.reactive.function.client.ClientResponse> call) {
        if (!circuitBreaker.tryAcquirePermission()) {
            return Mono.error(io.github.resilience4j.circuitbreaker.CallNotPermittedException
                    .createCallNotPermittedException(circuitBreaker));
        }
        final long start = System.nanoTime();
        return call
                .doOnNext(response -> {
                    long elapsed = System.nanoTime() - start;
                    if (response.statusCode().is5xxServerError()) {
                        circuitBreaker.onError(elapsed, java.util.concurrent.TimeUnit.NANOSECONDS,
                                new IllegalStateException("Kernel responded HTTP " + response.statusCode().value()));
                    } else {
                        circuitBreaker.onSuccess(elapsed, java.util.concurrent.TimeUnit.NANOSECONDS);
                    }
                })
                .doOnError(error -> circuitBreaker.onError(
                        System.nanoTime() - start, java.util.concurrent.TimeUnit.NANOSECONDS, error))
                .doOnCancel(circuitBreaker::releasePermission);
    }

    /**
     * Dev-mode no-op: when anonymous context is enabled (no real Kernel available),
     * bypass the Kernel organization validation by always returning active=true.
     * The real {@link KernelOrganizationPort} bean in OrganizationCoreAutoConfiguration
     * is @ConditionalOnMissingBean and will be skipped when this bean is registered.
     */
    @Bean
    @ConditionalOnProperty(name = "tnt.auth.allow-anonymous-context", havingValue = "true")
    public KernelOrganizationPort noOpKernelOrganizationPort() {
        log.warn("KernelOrganizationPort → NO-OP (allow-anonymous-context=true). All org checks return active=true.");
        return new KernelOrganizationPort() {
            @Override
            public Mono<KernelOrganizationDto> findById(UUID organizationId) {
                return Mono.just(KernelOrganizationDto.minimal(organizationId, "dev-mode-org"));
            }

            @Override
            public Mono<Boolean> existsAndActive(UUID organizationId) {
                return Mono.just(true);
            }
        };
    }

    // ── Request/Response logging filters ──────────────────────────────────────

    /**
     * Reads the current user's JWT from the reactive security context and forwards it
     * as an {@code Authorization: Bearer} header on outbound Kernel requests.
     * Falls back silently (no auth header added) when no JWT is present in context.
     */
    private ExchangeFilterFunction propagateBearerToken() {
        return (request, next) -> Mono.deferContextual(reactorCtx -> {
            // Explicit token (login-time hooks): the login request itself carries no JWT, so the
            // listener hands the freshly issued access token over through the Reactor context.
            String override = reactorCtx.getOrDefault(
                    com.yowyob.tiibntick.common.session.AuthenticatedSessionListener.BEARER_OVERRIDE_CONTEXT_KEY, null);
            if (override != null && !override.isBlank()) {
                return next.exchange(ClientRequest.from(request)
                        .headers(h -> h.set("Authorization", "Bearer " + override))
                        .build());
            }
            return relaySecurityContextBearer(request, next);
        });
    }

    private Mono<org.springframework.web.reactive.function.client.ClientResponse> relaySecurityContextBearer(
            ClientRequest request,
            org.springframework.web.reactive.function.client.ExchangeFunction next) {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication())
                .filter(auth -> auth instanceof JwtAuthenticationToken)
                .cast(JwtAuthenticationToken.class)
                .map(auth -> auth.getToken().getTokenValue())
                .map(token -> ClientRequest.from(request)
                        .header("Authorization", "Bearer " + token)
                        .build())
                .defaultIfEmpty(request)
                .flatMap(next::exchange);
    }

    private ExchangeFilterFunction logRequest() {
        return ExchangeFilterFunction.ofRequestProcessor(request -> {
            log.debug("Kernel → {} {}", request.method(), request.url());
            return Mono.just(request);
        });
    }

    private ExchangeFilterFunction logResponse() {
        return ExchangeFilterFunction.ofResponseProcessor(response -> {
            log.debug("Kernel ← {}", response.statusCode());
            return Mono.just(response);
        });
    }
}
