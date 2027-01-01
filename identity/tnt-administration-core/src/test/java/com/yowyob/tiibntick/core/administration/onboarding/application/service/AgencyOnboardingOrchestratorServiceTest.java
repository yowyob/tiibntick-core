package com.yowyob.tiibntick.core.administration.onboarding.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.tiibntick.core.administration.onboarding.application.port.out.IKernelOnboardingGatewayPort;
import com.yowyob.tiibntick.core.administration.onboarding.domain.model.KernelEnvelope;
import com.yowyob.tiibntick.core.administration.onboarding.domain.model.ProvisionAgencyOrganizationRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

class AgencyOnboardingOrchestratorServiceTest {

    private final ObjectMapper json = new ObjectMapper();
    private final List<String> calls = new ArrayList<>();
    private final UUID organizationId = UUID.randomUUID();

    private final IKernelOnboardingGatewayPort kernel = (method, path, body, bearer) -> {
        calls.add(body.has("serviceCode") ? body.get("serviceCode").asText()
                : path.replace(organizationId.toString(), "{id}"));
        return Mono.just(new KernelEnvelope(true, json.createObjectNode().put("id", organizationId.toString()),
                null, null, null));
    };

    private void provision(boolean invoicing, List<String> services) {
        new AgencyOnboardingOrchestratorService(kernel, json, null, null).provisionOrganization(
                new ProvisionAgencyOrganizationRequest(UUID.randomUUID(), UUID.randomUUID(), "AG", "LOGISTICS", "Ag",
                        "Agency", null, null, invoicing, services, "ok"), null).block();
    }

    @Test
    void invoicingServicesComeFirstAndEachServiceIsSubscribedOnce() {
        provision(true, List.of("ACCOUNTING", "PRODUCT"));

        assertThat(calls).containsExactly("/api/organizations", "/api/organizations/{id}/approve",
                "COMMERCIAL", "PRODUCT", "SALES", "BILLING", "ACCOUNTING");
    }

    @Test
    void nothingIsSubscribedWhenNothingIsRequested() {
        provision(false, null);

        assertThat(calls).containsExactly("/api/organizations", "/api/organizations/{id}/approve");
    }
}
