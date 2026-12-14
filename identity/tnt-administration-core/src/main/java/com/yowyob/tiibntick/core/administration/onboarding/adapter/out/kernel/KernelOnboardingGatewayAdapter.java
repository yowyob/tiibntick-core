package com.yowyob.tiibntick.core.administration.onboarding.adapter.out.kernel;

import com.fasterxml.jackson.databind.JsonNode;
import com.yowyob.tiibntick.core.administration.onboarding.application.port.out.IKernelOnboardingGatewayPort;
import com.yowyob.tiibntick.core.administration.onboarding.domain.model.KernelEnvelope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/**
 * Calls the Kernel organization/administration/actor HTTP surface.
 *
 * <p>Auth strategy:
 * <ul>
 *   <li>Non-blank {@code bearerAuthorization} (candidate / end-user JWT) →
 *       {@code kernelWebClient} + that {@code Authorization} header (Phase 1
 *       {@code actors.onboarding}).</li>
 *   <li>Blank / null bearer (admin ERP approve Phase 2) →
 *       {@code kernelServiceAccountWebClient}, which attaches the Core Kernel
 *       service-account token. A TNT_ADMIN JWT must not be used here: Kernel
 *       returns {@code ACCESS_DENIED} on {@code organizations.create}.</li>
 * </ul>
 *
 * <p>Both WebClients are defined in {@code tnt-bootstrap}'s {@code KernelBridgeConfig}.
 * The service-account client is optional at compile-time via {@link ObjectProvider}
 * so this module does not depend on bootstrap.
 */
@Component
public class KernelOnboardingGatewayAdapter implements IKernelOnboardingGatewayPort {

    private static final Logger log = LoggerFactory.getLogger(KernelOnboardingGatewayAdapter.class);

    private final WebClient kernelWebClient;
    private final ObjectProvider<WebClient> kernelServiceAccountWebClient;

    public KernelOnboardingGatewayAdapter(
            @Qualifier("kernelWebClient") WebClient kernelWebClient,
            @Qualifier("kernelServiceAccountWebClient") ObjectProvider<WebClient> kernelServiceAccountWebClient) {
        this.kernelWebClient = kernelWebClient;
        this.kernelServiceAccountWebClient = kernelServiceAccountWebClient;
    }

    @Override
    public Mono<KernelEnvelope> invoke(HttpMethod method, String kernelPath, JsonNode body, String bearerAuthorization) {
        boolean hasUserBearer = bearerAuthorization != null && !bearerAuthorization.isBlank();
        WebClient client;
        String bearerToSend;
        if (hasUserBearer) {
            client = kernelWebClient;
            bearerToSend = bearerAuthorization;
        } else {
            WebClient serviceAccount = kernelServiceAccountWebClient.getIfAvailable();
            if (serviceAccount == null) {
                log.error("kernelServiceAccountWebClient missing — cannot call Kernel {} without user Bearer",
                        kernelPath);
                return Mono.just(new KernelEnvelope(false, null,
                        "Kernel service-account WebClient unavailable. "
                                + "Configure tnt.kernel.service-account.username/password "
                                + "(TNT_KERNEL_SERVICE_ACCOUNT_*).",
                        "KERNEL_SERVICE_ACCOUNT_MISSING", null));
            }
            client = serviceAccount;
            bearerToSend = null; // ExchangeFilterFunction on that client attaches the SA token
            log.debug("Kernel onboarding {} {} via service-account WebClient", method, kernelPath);
        }

        WebClient.RequestBodySpec spec = client.method(method)
                .uri(kernelPath)
                .contentType(MediaType.APPLICATION_JSON);
        if (bearerToSend != null) {
            spec = spec.header(HttpHeaders.AUTHORIZATION, bearerToSend);
        }
        WebClient.RequestHeadersSpec<?> withBody = body != null
                ? spec.body(BodyInserters.fromValue(body))
                : spec;
        return withBody.exchangeToMono(response -> response.bodyToMono(KernelEnvelope.class)
                .defaultIfEmpty(new KernelEnvelope(response.statusCode().is2xxSuccessful(), null, null, null, null))
                .onErrorResume(ex -> Mono.just(new KernelEnvelope(false, null,
                        "Kernel returned a non-JSON or unexpected response body",
                        "KERNEL_HTTP_" + response.statusCode().value(), null))));
    }
}
