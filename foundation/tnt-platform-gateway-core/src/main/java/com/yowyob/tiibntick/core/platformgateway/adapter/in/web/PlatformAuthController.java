package com.yowyob.tiibntick.core.platformgateway.adapter.in.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.yowyob.tiibntick.common.api.ApiResponse;
import com.yowyob.tiibntick.core.platformgateway.application.port.in.ProxyKernelAuthUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Single entry point for platform backends (Agency, Go, Link, Market, Point Relais, ...)
 * to authenticate and manage user sessions — talks to TiiBnTick Core only, never to the
 * Kernel directly (see root {@code CLAUDE.md} and {@code docs/kernel-api/}).
 *
 * <p>Every method here mirrors exactly one Kernel {@code auth-controller} endpoint
 * (path, request body, response payload) and delegates the actual business — captcha,
 * OTP, MFA, password reset, sign-up, login, context selection — to the Kernel via
 * {@link ProxyKernelAuthUseCase}. TiiBnTick Core performs NO cryptography, NO password
 * checking, and NO credential storage of its own: it only routes and re-wraps the
 * response in the Core's standard {@link ApiResponse} envelope.
 *
 * <p>Request/response bodies are forwarded as opaque JSON rather than re-declared as
 * ~25 one-off DTOs — see {@code KernelApiEnvelope}'s javadoc for why. Platform backends
 * can keep sending the exact same JSON shapes they already send to the Kernel today —
 * only the base URL changes.
 *
 * <p>Requires a valid platform {@code X-Client-Id}/{@code X-Api-Key} pair with the
 * {@code AUTH} scope (see {@code TntPlatformGatewaySecurityConfig}) — no TiiBnTick JWT
 * is required here, since these ARE the bootstrap endpoints platforms call before they
 * hold one. The caller's own {@code Authorization} header (if any — relevant for
 * {@code mfa/disable}, {@code users/{userId}/reset-password}) is forwarded to the Kernel
 * unchanged; the Kernel remains the sole authority on whether it's valid/sufficient.
 *
 * @author MANFOUO Braun
 */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Platform Auth Gateway", description = "Kernel auth-controller proxy for platform backends (Agency, Go, ...)")
@SecurityRequirement(name = "ClientIdAuth")
@SecurityRequirement(name = "ApiKeyAuth")
public class PlatformAuthController {

    private final ProxyKernelAuthUseCase useCase;

    public PlatformAuthController(ProxyKernelAuthUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/captcha")
    @Operation(summary = "Issue a captcha challenge")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> captcha(
            @RequestBody(required = false) JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/captcha", body, authorization, tenantHeader);
    }

    @PostMapping("/captcha/verify")
    @Operation(summary = "Verify a captcha challenge response")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> captchaVerify(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/captcha/verify", body, authorization, tenantHeader);
    }

    @PostMapping("/discover-contexts")
    @Operation(summary = "Discover the login contexts (tenants/organizations) available to a principal")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> discoverContexts(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/discover-contexts", body, authorization, tenantHeader);
    }

    @PostMapping("/discover-sign-up-contexts")
    @Operation(summary = "Discover the sign-up contexts available for a new account")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> discoverSignUpContexts(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/discover-sign-up-contexts", body, authorization, tenantHeader);
    }

    @PostMapping("/email-verification/confirm")
    @Operation(summary = "Confirm an email verification challenge")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> confirmEmailVerification(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/email-verification/confirm", body, authorization, tenantHeader);
    }

    @PostMapping("/email-verification/request")
    @Operation(summary = "Request an email verification challenge for the current user")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> requestEmailVerification(
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/email-verification/request", null, authorization, tenantHeader);
    }

    @PostMapping("/email-verification/resend")
    @Operation(summary = "Resend a previously issued email verification challenge")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> resendEmailVerification(
            @RequestBody(required = false) JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/email-verification/resend", body, authorization, tenantHeader);
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Start the forgot-password flow for a principal")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> forgotPassword(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/forgot-password", body, authorization, tenantHeader);
    }

    @PostMapping("/identify")
    @Operation(summary = "Identify an account by principal (email/phone/username) before login")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> identify(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/identify", body, authorization, tenantHeader);
    }

    @PostMapping("/login")
    @Operation(summary = "Log in with principal + password")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> login(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/login", body, authorization, tenantHeader);
    }

    @PostMapping("/login/mfa/confirm")
    @Operation(summary = "Confirm the MFA challenge issued during login")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> confirmLoginMfa(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/login/mfa/confirm", body, authorization, tenantHeader);
    }

    @PostMapping("/logout")
    @Operation(summary = "Log out the current session (revokes the Kernel session; optional refresh token in the body)")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> logout(
            @RequestBody(required = false) JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/logout", body, authorization, tenantHeader);
    }

    @PostMapping("/mfa/confirm")
    @Operation(summary = "Confirm an MFA enrollment/verification challenge")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> confirmMfa(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/mfa/confirm", body, authorization, tenantHeader);
    }

    @PostMapping("/mfa/disable")
    @Operation(summary = "Disable MFA for the current user (requires the user's own Bearer token)")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> disableMfa(
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/mfa/disable", null, authorization, tenantHeader);
    }

    @PostMapping("/mfa/enable")
    @Operation(summary = "Enable MFA for the current user (requires the user's own Bearer token)")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> enableMfa(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/mfa/enable", body, authorization, tenantHeader);
    }

    @PostMapping("/otp")
    @Operation(summary = "Issue an OTP challenge")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> issueOtp(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/otp", body, authorization, tenantHeader);
    }

    @PostMapping("/otp/verify")
    @Operation(summary = "Verify an OTP challenge response")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> verifyOtp(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/otp/verify", body, authorization, tenantHeader);
    }

    @PostMapping("/password-reset/issue")
    @Operation(summary = "Issue a password-reset challenge")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> issuePasswordReset(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/password-reset/issue", body, authorization, tenantHeader);
    }

    @PostMapping("/phone-verification/confirm")
    @Operation(summary = "Confirm a phone verification challenge")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> confirmPhoneVerification(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/phone-verification/confirm", body, authorization, tenantHeader);
    }

    @PostMapping("/phone-verification/request")
    @Operation(summary = "Request a phone verification challenge")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> requestPhoneVerification(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/phone-verification/request", body, authorization, tenantHeader);
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new user account")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> register(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/register", body, authorization, tenantHeader);
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Complete a password reset using an issued challenge token")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> resetPassword(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/reset-password", body, authorization, tenantHeader);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Refresh an access token using a refresh token")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> refresh(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/refresh", body, authorization, tenantHeader);
    }

    @PostMapping("/select-context")
    @Operation(summary = "Select a discovered login context and obtain an access token")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> selectContext(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/select-context", body, authorization, tenantHeader);
    }

    @PostMapping("/sign-up")
    @Operation(summary = "Public self-service sign-up")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> signUp(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/sign-up", body, authorization, tenantHeader);
    }

    @PostMapping("/users/{userId}/reset-password")
    @Operation(summary = "Admin-initiated password reset for a given user (requires the caller's own Bearer token)")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> adminResetPassword(
            @PathVariable UUID userId,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/users/" + userId + "/reset-password", null, authorization, tenantHeader);
    }

    // ── Account self-service, spaces and identity migration (complete the auth-controller mirror) ──

    @PostMapping("/change-password")
    @Operation(summary = "Change the password of the current user (requires the user's own Bearer token)")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> changePassword(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/change-password", body, authorization, tenantHeader);
    }

    @PostMapping("/identity-migration/challenge")
    @Operation(summary = "Start the migration of the account's username (recovery e-mail + password)")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> identityMigrationChallenge(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/identity-migration/challenge", body, authorization, tenantHeader);
    }

    @PostMapping("/identity-migration/confirm")
    @Operation(summary = "Confirm the username migration with the code that was sent")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> identityMigrationConfirm(
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/identity-migration/confirm", body, authorization, tenantHeader);
    }

    @GetMapping("/me/memberships")
    @Operation(summary = "The spaces (tenants) the current user belongs to (requires the user's own Bearer token)")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> myMemberships(
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy(HttpMethod.GET, "/api/auth/me/memberships", null, authorization, tenantHeader);
    }

    @GetMapping("/me/workspaces")
    @Operation(summary = "The workspaces of the current user, optionally for one service code (requires the user's own Bearer token)")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> myWorkspaces(
            @RequestParam(name = "serviceCode", required = false) String serviceCode,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        if (serviceCode != null && !SERVICE_CODE.matcher(serviceCode).matches()) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "serviceCode is not valid"));
        }
        String path = serviceCode == null || serviceCode.isEmpty()
                ? "/api/auth/me/workspaces" : "/api/auth/me/workspaces?serviceCode=" + serviceCode;
        return proxy(HttpMethod.GET, path, null, authorization, tenantHeader);
    }

    @PostMapping("/me/spaces")
    @Operation(summary = "Create a space owned by the current user (requires the user's own Bearer token)")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> createMySpace(
            @RequestBody(required = false) JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/me/spaces", body, authorization, tenantHeader);
    }

    @PostMapping("/me/spaces/{tenantId}/deletion-challenge")
    @Operation(summary = "Ask for the confirmation code needed to delete an owned space (requires the user's own Bearer token)")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> mySpaceDeletionChallenge(
            @PathVariable UUID tenantId,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/me/spaces/" + tenantId + "/deletion-challenge", null, authorization, tenantHeader);
    }

    @DeleteMapping("/me/spaces/{tenantId}")
    @Operation(summary = "Delete a space owned by the current user, with the confirmation code (requires the user's own Bearer token)")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> deleteMySpace(
            @PathVariable UUID tenantId,
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy(HttpMethod.DELETE, "/api/auth/me/spaces/" + tenantId, body, authorization, tenantHeader);
    }

    @PostMapping("/mfa/disable/challenge")
    @Operation(summary = "Ask for the confirmation code needed to disable MFA (requires the user's own Bearer token)")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> mfaDisableChallenge(
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/mfa/disable/challenge", null, authorization, tenantHeader);
    }

    @PostMapping("/users/{userId}/mfa-exemption")
    @Operation(summary = "Grant or lift an MFA exemption for a user (administrator's own Bearer token)")
    public Mono<ResponseEntity<ApiResponse<JsonNode>>> mfaExemption(
            @PathVariable UUID userId,
            @RequestBody JsonNode body,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(hidden = true) @RequestHeader(value = TENANT_HEADER, required = false) String tenantHeader) {
        return proxy("/api/auth/users/" + userId + "/mfa-exemption", body, authorization, tenantHeader);
    }

    // ── Shared proxy helper ─────────────────────────────────────────────────

    /** A service code is a short identifier: nothing that could add or change a query parameter. */
    private static final java.util.regex.Pattern SERVICE_CODE = java.util.regex.Pattern.compile("^[A-Za-z0-9_.-]{1,64}$");

    /**
     * The tenant the platform backend is acting for. The Kernel needs it on its public auth routes (OTP, login, sign-up,
     * ...): without it the Kernel refuses to send an OTP (503) and answers {@code TENANT_REQUIRED} on login. Relayed as
     * received; the adapter drops it if it is not a UUID. When it is absent nothing is invented: the Kernel decides.
     */
    static final String TENANT_HEADER = "X-Tenant-Id";

    private Mono<ResponseEntity<ApiResponse<JsonNode>>> proxy(String kernelPath, JsonNode body, String authorization, String tenantHeader) {
        return proxy(HttpMethod.POST, kernelPath, body, authorization, tenantHeader);
    }

    private Mono<ResponseEntity<ApiResponse<JsonNode>>> proxy(HttpMethod method, String kernelPath, JsonNode body,
                                                              String authorization, String tenantHeader) {
        return useCase.callAuth(method, kernelPath, body, authorization, tenantHeader)
                .map(result -> ResponseEntity.status(result.httpStatus()).body(result.envelope().toApiResponse()));
    }
}
