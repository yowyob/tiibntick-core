package com.yowyob.tiibntick.core.hrm.adapter.out.kernel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

/** Audit 2026-12-25, SEC-019 / BOOT-011: the path sent to the Kernel is checked, and the caller's own token is mandatory. */
@DisplayName("SEC-019 — proxy HRM : chemin et jeton")
class KernelHrmGatewayAdapterTest {

    private static final String BEARER = "Bearer abc";

    @Test
    void anOrdinaryPathPasses() {
        StepVerifier.create(KernelHrmGatewayAdapter.requireSafeCall("/api/v1/hrm/medical/certificates/"
                + "5b6dd00a-8f1c-4a8e-bb73-0d6e0d2a9a11", BEARER)).verifyComplete();
    }

    @Test
    void traversalEncodedSeparatorsAndTemplatesAreRefused() {
        for (String bad : new String[]{"/api/employees/../admin", "/api/employees/a%2Fb", "/api/employees/a?x=1",
                "/api/employees/a#b", "/api/employees/{id}", "/api/employees/a\\b", "/api//employees", "api/employees",
                "/api/employees/a b", null}) {
            StepVerifier.create(KernelHrmGatewayAdapter.requireSafeCall(bad, BEARER))
                    .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(400))
                    .verify();
        }
    }

    @Test
    void withoutTheCallersTokenNothingIsSent() {
        for (String missing : new String[]{null, "", "   "}) {
            StepVerifier.create(KernelHrmGatewayAdapter.requireSafeCall("/api/employees/1", missing))
                    .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(401))
                    .verify();
        }
    }
}
