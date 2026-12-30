package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility;
import com.yowyob.tiibntick.core.auth.domain.exception.IdentityRequiredException;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityScope;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointAccessGuard;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayStepCodeService;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.HandoverCodeBlockedException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import java.util.UUID;
import java.util.function.Predicate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

/** The counter reads the deposit and exit codes of a parcel (D-269): who may, with a verified identity, and the 429 of a block. */
@DisplayName("Relay handover codes — web")
class RelayHandoverControllerWebTest {

    private final UUID user = UUID.randomUUID(), tenant = UUID.randomUUID(), relay = UUID.randomUUID(), packet = UUID.randomUUID();
    private final RelayStepCodeService codes = mock(RelayStepCodeService.class);
    private final RelayPointAccessGuard guard = mock(RelayPointAccessGuard.class);
    private final IAccountEligibility eligibility = mock(IAccountEligibility.class);
    private final GofpRelayPoint point = new GofpRelayPoint();

    private WebTestClient web() {
        var controller = new RelayHandoverController(codes, guard);
        controller.setEligibility(eligibility);
        TntSecurityContext ctx = TntSecurityContext.builder().userId(user).tenantId(tenant).build();
        return WebTestClient.bindToController(controller)
                .controllerAdvice(new GlobalExceptionHandler())
                .argumentResolvers(cfg -> cfg.addCustomResolver(new GofpDeliveryControllerOwnershipTest.FixedContextResolver(ctx)))
                .build();
    }

    @SuppressWarnings("unchecked")
    private void guardAllows() {
        point.setId(relay);
        when(guard.requireOnPoint(eq(relay), any(), any(Predicate.class))).thenReturn(Mono.just(point));
        when(eligibility.requireIdentity(user, tenant, IdentityScope.RELAY_OPS)).thenReturn(Mono.empty());
    }

    @Test
    @DisplayName("a member of the relay point reads the codes of the parcel")
    void aMemberReadsTheCodes() {
        guardAllows();
        when(codes.read(point, packet)).thenReturn(Mono.just(new RelayStepCodeService.StepCodes(
                UUID.randomUUID(), "IN_TRANSIT", "482913", null)));

        web().get().uri("/api/relay-handovers/codes?relayPointId={r}&packetId={p}", relay, packet).exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.depositCode").isEqualTo("482913").jsonPath("$.exitCode").isEmpty();
    }

    @Test
    @DisplayName("a person of another relay point, or without the hand-over permission, is refused and no code is issued")
    void aStrangerIsRefused() {
        when(eligibility.requireIdentity(any(), any(), any())).thenReturn(Mono.empty());
        when(guard.requireOnPoint(eq(relay), any(), any())).thenReturn(Mono.error(new AccessDeniedException("no")));

        web().get().uri("/api/relay-handovers/codes?relayPointId={r}&packetId={p}", relay, packet).exchange()
                .expectStatus().isForbidden();

        verify(codes, never()).read(any(), any());
    }

    @Test
    @DisplayName("an operator without a verified identity is refused with IDENTITY_REQUIRED (relay operations switch)")
    void anUnverifiedOperatorIsRefused() {
        when(eligibility.requireIdentity(user, tenant, IdentityScope.RELAY_OPS))
                .thenReturn(Mono.error(new IdentityRequiredException(IdentityScope.RELAY_OPS)));

        web().get().uri("/api/relay-handovers/codes?relayPointId={r}&packetId={p}", relay, packet).exchange()
                .expectStatus().isForbidden()
                .expectBody().jsonPath("$.code").isEqualTo("IDENTITY_REQUIRED")
                .jsonPath("$.scope").isEqualTo("RELAY_OPS");

        verify(codes, never()).read(any(), any());
        verify(guard, never()).requireOnPoint(any(), any(), any());
    }

    @Test
    @DisplayName("a blocked step is a 429 with the stable code HANDOVER_CODE_BLOCKED")
    void aBlockedStepIs429() {
        guardAllows();
        when(codes.read(any(), any())).thenReturn(Mono.error(new HandoverCodeBlockedException(300)));

        web().get().uri("/api/relay-handovers/codes?relayPointId={r}&packetId={p}", relay, packet).exchange()
                .expectStatus().isEqualTo(429)
                .expectHeader().valueEquals("Retry-After", "300")
                .expectBody().jsonPath("$.code").isEqualTo("HANDOVER_CODE_BLOCKED")
                .jsonPath("$.retryAfterSeconds").isEqualTo(300);
    }

    @Test
    @DisplayName("GET keeps its historical compatibility mode by default (issues on first reading) and says so")
    void getIssuesByDefaultAndDeclaresIt() {
        guardAllows();
        when(codes.read(point, packet)).thenReturn(Mono.just(new RelayStepCodeService.StepCodes(
                UUID.randomUUID(), "IN_TRANSIT", "482913", null, true)));

        web().get().uri("/api/relay-handovers/codes?relayPointId={r}&packetId={p}", relay, packet).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.issuedNow").isEqualTo(true);

        verify(codes, never()).peek(any(), any());
    }

    @Test
    @DisplayName("GET with issue=false is a pure reading: it never reaches the issuing path")
    void getWithoutIssueNeverWrites() {
        guardAllows();
        when(codes.peek(point, packet)).thenReturn(Mono.just(new RelayStepCodeService.StepCodes(
                UUID.randomUUID(), "IN_TRANSIT", null, null)));

        web().get().uri("/api/relay-handovers/codes?relayPointId={r}&packetId={p}&issue=false", relay, packet).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.depositCode").isEmpty().jsonPath("$.issuedNow").isEqualTo(false);

        verify(codes, never()).read(any(), any());
    }

    @Test
    @DisplayName("POST is the explicit issuing, with the same guards as the reading")
    void postIssuesExplicitly() {
        guardAllows();
        when(codes.read(point, packet)).thenReturn(Mono.just(new RelayStepCodeService.StepCodes(
                UUID.randomUUID(), "IN_TRANSIT", "482913", null, true)));

        web().post().uri("/api/relay-handovers/codes?relayPointId={r}&packetId={p}", relay, packet).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.depositCode").isEqualTo("482913");
    }

    @Test
    @DisplayName("POST by a stranger is refused and no code is issued")
    void postByAStrangerIsRefused() {
        when(eligibility.requireIdentity(any(), any(), any())).thenReturn(Mono.empty());
        when(guard.requireOnPoint(eq(relay), any(), any())).thenReturn(Mono.error(new AccessDeniedException("no")));

        web().post().uri("/api/relay-handovers/codes?relayPointId={r}&packetId={p}", relay, packet).exchange()
                .expectStatus().isForbidden();

        verify(codes, never()).read(any(), any());
    }
}
