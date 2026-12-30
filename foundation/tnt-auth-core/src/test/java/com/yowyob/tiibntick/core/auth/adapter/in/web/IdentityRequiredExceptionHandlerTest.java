package com.yowyob.tiibntick.core.auth.adapter.in.web;

import com.yowyob.tiibntick.core.auth.domain.exception.IdentityRequiredException;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityScope;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@DisplayName("IDENTITY_REQUIRED — one shape in every module (D-332)")
class IdentityRequiredExceptionHandlerTest {

    @RestController
    static class Probe {
        @GetMapping("/probe/identity")
        Mono<String> identity() {
            return Mono.error(new IdentityRequiredException(IdentityScope.WITHDRAWAL));
        }

        @GetMapping("/probe/other")
        Mono<String> other() {
            return Mono.error(new ResponseStatusException(HttpStatus.CONFLICT, "something else"));
        }
    }

    /** What several modules do: swallow every ResponseStatusException into a plain body without the code. */
    @RestControllerAdvice
    @Order(100)
    static class ModuleAdvisor {
        @ExceptionHandler(ResponseStatusException.class)
        ResponseEntity<Map<String, Object>> handle(ResponseStatusException e) {
            return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", String.valueOf(e.getReason())));
        }
    }

    private final WebTestClient web = WebTestClient
            .bindToController(new Probe())
            .controllerAdvice(new IdentityRequiredExceptionHandler(), new ModuleAdvisor())
            .build();

    @Test
    void codeAndScopeAreAtTheRootAndStillUnderProperties() {
        web.get().uri("/probe/identity").exchange().expectStatus().isForbidden().expectBody()
                .jsonPath("$.code").isEqualTo("IDENTITY_REQUIRED")
                .jsonPath("$.scope").isEqualTo("WITHDRAWAL")
                .jsonPath("$.properties.code").isEqualTo("IDENTITY_REQUIRED")
                .jsonPath("$.properties.scope").isEqualTo("WITHDRAWAL")
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.error").isEqualTo("Forbidden")
                .jsonPath("$.path").isEqualTo("/probe/identity")
                .jsonPath("$.message").value(m -> org.assertj.core.api.Assertions.assertThat((String) m)
                        .contains("IDENTITY_REQUIRED").contains("WITHDRAWAL"));
    }

    @Test
    void everyScopeIsExposed() {
        for (IdentityScope scope : IdentityScope.values()) {
            Map<String, Object> body = IdentityRequiredExceptionHandler.body(new IdentityRequiredException(scope), "/x");
            org.assertj.core.api.Assertions.assertThat(body).containsEntry("scope", scope.name()).containsEntry("code", "IDENTITY_REQUIRED");
        }
    }

    @Test
    void otherRefusalsStayWithTheModuleAdvisor() {
        web.get().uri("/probe/other").exchange().expectStatus().isEqualTo(HttpStatus.CONFLICT).expectBody()
                .jsonPath("$.message").isEqualTo("something else").jsonPath("$.code").doesNotExist();
    }
}
