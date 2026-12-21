package com.yowyob.tiibntick.core.agency.org.adapter.out.clients;

import com.fasterxml.jackson.databind.JsonNode;
import com.yowyob.tiibntick.common.exception.TntUnauthorizedException;
import com.yowyob.tiibntick.common.exception.TntValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Reads the agencies of a Kernel organization with the caller's Bearer ({@code kernelUserWebClient} relays the JWT of
 * the security context): {@code GET /api/organizations/{organizationId}/agencies}.
 */
@Component
public class KernelAgencyClient implements KernelAgencyPort {

    private static final Logger log = LoggerFactory.getLogger(KernelAgencyClient.class);

    private final WebClient kernelUserWebClient;
    private final boolean devAuthEnabled;

    public KernelAgencyClient(
            @Qualifier("kernelUserWebClient") WebClient kernelUserWebClient,
            @Value("${tnt.security.dev-auth:false}") boolean devAuthEnabled) {
        this.kernelUserWebClient = kernelUserWebClient;
        this.devAuthEnabled = devAuthEnabled;
    }

    @Override
    public Flux<KernelAgencyInfo> listOrganizationAgencies(UUID organizationId) {
        return kernelUserWebClient.get()
                .uri("/api/organizations/{id}/agencies", organizationId)
                .retrieve()
                .bodyToMono(JsonNode.class)
                .flatMapMany(body -> Flux.fromIterable(parse(body)))
                .onErrorMap(WebClientResponseException.class, KernelAgencyClient::mapError);
    }

    @Override
    public Mono<KernelAgencyInfo> requireActiveAgencyOfOrganization(UUID organizationId, UUID kernelAgencyId) {
        if (devAuthEnabled) {
            // Local development without a real Kernel session: nothing to read.
            return Mono.just(new KernelAgencyInfo(kernelAgencyId, null, null, true));
        }
        return listOrganizationAgencies(organizationId)
                .filter(agency -> kernelAgencyId.equals(agency.id()))
                .next()
                .switchIfEmpty(Mono.error(new TntValidationException(
                        "KERNEL_AGENCY_NOT_FOUND",
                        "Cette agence Kernel n'appartient pas à l'organisation de l'entreprise : " + kernelAgencyId,
                        null)))
                .flatMap(agency -> agency.active()
                        ? Mono.just(agency)
                        : Mono.error(new TntValidationException(
                                "KERNEL_AGENCY_INACTIVE",
                                "L'agence Kernel « " + agency.name() + " » est fermée ou inactive.",
                                null)));
    }

    private static List<KernelAgencyInfo> parse(JsonNode body) {
        JsonNode data = body != null && body.has("data") ? body.get("data") : body;
        List<KernelAgencyInfo> agencies = new ArrayList<>();
        if (data == null || !data.isArray()) {
            return agencies;
        }
        for (JsonNode node : data) {
            String id = node.path("id").asText("");
            if (id.isBlank() || (node.hasNonNull("deletedAt"))) {
                continue;
            }
            try {
                agencies.add(new KernelAgencyInfo(
                        UUID.fromString(id),
                        node.path("code").asText(null),
                        node.path("name").asText(node.path("shortName").asText(null)),
                        node.path("active").asBoolean(true)));
            } catch (IllegalArgumentException ex) {
                log.warn("[KernelAgency] ignoring agency with a malformed id: {}", id);
            }
        }
        return agencies;
    }

    private static Throwable mapError(WebClientResponseException e) {
        int status = e.getStatusCode().value();
        if (status == 401 || status == 403) {
            return new TntUnauthorizedException(
                    "KERNEL_ORGANIZATION_FORBIDDEN",
                    "Votre compte ne peut pas lister les agences de cette organisation Kernel : "
                            + "seul le propriétaire (ou un administrateur) de l'organisation peut le faire.");
        }
        if (status == 404) {
            return new TntValidationException(
                    "KERNEL_ORGANIZATION_NOT_FOUND", "Organisation Kernel introuvable.", null);
        }
        return new IllegalStateException("Le Kernel n'a pas pu lister les agences (HTTP " + status + ").", e);
    }
}
