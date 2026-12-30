package com.yowyob.tiibntick.core.actor.adapter.in.web;

import com.yowyob.tiibntick.common.api.ApiResponse;
import com.yowyob.tiibntick.core.actor.application.service.TntUserService;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/** What the platform knows about the signed-in person: standing, identity verification, terms (D-257). */
@RestController("tntUserController")
@RequestMapping("/api/v1/users")
@Tag(name = "Person registry", description = "Standing and identity verification of the authenticated person")
public class UserController {

    /** The person's own view. It carries no name, e-mail or phone: those stay in the Kernel. */
    public record MyAccountResponse(UUID userId, String status, String statusReason, Instant statusUntil,
                                    boolean identityVerified, String identityStatus, Instant identityVerifiedAt,
                                    String identityRejection, String termsVersion, Instant termsAcceptedAt,
                                    Instant firstSeenAt, Instant lastSeenAt) { }

    public record SupportMessageRequest(String body) { }

    private final TntUserService users;
    private final com.yowyob.tiibntick.core.actor.application.service.SupportMessageService support;
    private final Clock clock = Clock.systemUTC();

    public UserController(TntUserService users,
                          com.yowyob.tiibntick.core.actor.application.service.SupportMessageService support) {
        this.users = users;
        this.support = support;
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "My standing and identity verification",
            description = "200 with the person's own view, creating the registry entry at the first call if the gate had not "
                    + "(gate OFF). 404 with code PERSON_NOT_REGISTERED only when the token carries no tenant, so the person "
                    + "cannot be placed in the registry: it is not a sanction, the person is not blocked.")
    public Mono<ResponseEntity<ApiResponse<MyAccountResponse>>> me(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser) {
        return users.meOrRegister(currentUser)
                .map(u -> ResponseEntity.ok(ApiResponse.success(view(u))))
                .defaultIfEmpty(ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.<MyAccountResponse>error(
                        "PERSON_NOT_REGISTERED", "The token carries no tenant: the person cannot be registered", null)));
    }

    /** Never blocked by the gate, even for a banned person (D-257 Q7). */
    @org.springframework.web.bind.annotation.PostMapping("/me/support-message")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Write to the support (open to sanctioned persons)")
    public Mono<ResponseEntity<Void>> supportMessage(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @org.springframework.web.bind.annotation.RequestBody SupportMessageRequest request) {
        return support.send(currentUser.userId(), request == null ? null : request.body())
                .thenReturn(ResponseEntity.status(HttpStatus.ACCEPTED).<Void>build());
    }

    public record AcceptTermsRequest(String version) { }

    /** Append-only: the version accepted and the date, with a TERMS history line (audit 2026-12-25, MET-011). */
    @org.springframework.web.bind.annotation.PostMapping("/me/terms")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Accept the terms of a version",
            description = "Records which version of the terms the person accepted and when. 400 for a version that is "
                    + "empty, longer than 16 characters or contains spaces; 404 when the person is not in the registry.")
    public Mono<ResponseEntity<ApiResponse<MyAccountResponse>>> acceptTerms(
            @Parameter(hidden = true) @CurrentUser TntUserIdentity currentUser,
            @org.springframework.web.bind.annotation.RequestBody AcceptTermsRequest request) {
        return users.meOrRegister(currentUser)
                .flatMap(u -> users.acceptTerms(u.userId(), request == null ? null : request.version()))
                .map(u -> ResponseEntity.ok(ApiResponse.success(view(u))))
                .onErrorResume(IllegalArgumentException.class, e -> Mono.just(ResponseEntity.badRequest()
                        .body(ApiResponse.<MyAccountResponse>error("INVALID_TERMS_VERSION", e.getMessage(), null))))
                .defaultIfEmpty(ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.<MyAccountResponse>error(
                        "PERSON_NOT_REGISTERED", "The token carries no tenant: the person cannot be registered", null)));
    }

    private MyAccountResponse view(TntUser u) {
        var status = u.effectiveStatus(clock.instant());
        boolean sanctioned = status != com.yowyob.tiibntick.core.auth.domain.model.AccountStatus.ACTIVE;
        return new MyAccountResponse(u.userId(), status.name(), sanctioned ? u.statusReason() : null,
                sanctioned ? u.statusUntil() : null, u.identityVerified(), u.identityKycStatus(),
                u.identityVerifiedAt(), u.identityRejection(), u.termsVersion(), u.termsAcceptedAt(),
                u.firstSeenAt(), u.lastSeenAt());
    }
}
