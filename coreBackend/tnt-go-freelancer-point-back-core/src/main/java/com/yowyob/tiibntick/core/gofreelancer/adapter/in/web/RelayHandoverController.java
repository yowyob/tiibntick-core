package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.application.port.in.IAccountEligibility;
import com.yowyob.tiibntick.core.auth.application.port.in.IdentityGuard;
import com.yowyob.tiibntick.core.auth.domain.model.IdentityScope;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayPointAccessGuard;
import com.yowyob.tiibntick.core.gofreelancer.application.service.RelayStepCodeService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * The deposit and exit codes held by the counter of a relay point (D-269). The courier never reads them: the counter
 * reads one here and says it to the courier, who types it in his app. Reserved to the people of the relay point who
 * hand parcels over ({@code delivery:relay-handoff}) and, like every relay operation, to a verified identity when the
 * administrator asks for it ({@link IdentityScope#RELAY_OPS}).
 */
@RestController
@RequestMapping("/api/relay-handovers")
@RequiredArgsConstructor
public class RelayHandoverController {

    private final RelayStepCodeService codes;
    private final RelayPointAccessGuard guard;

    private IAccountEligibility eligibility;

    @Autowired(required = false)
    public void setEligibility(IAccountEligibility eligibility) {
        this.eligibility = eligibility;
    }

    /**
     * The codes of one parcel for this relay point: {@code depositCode} when the parcel is on its way here,
     * {@code exitCode} when it sits here and is not at its destination; the other one is {@code null}.
     *
     * <p><b>Side effect declared (D-351).</b> For the apps already in the field this route keeps its historical
     * behaviour by default: the first reading <i>creates</i> the code of a step that applies (the response says so with
     * {@code issuedNow: true}) and is deprecated for that reason. {@code issue=false} gives a pure reading, with no
     * write at all: a code that does not exist yet reads {@code null}. The explicit way to create a code is the
     * {@code POST} of the same path.
     */
    @GetMapping("/codes")
    public Mono<RelayStepCodeService.StepCodes> codes(@RequestParam UUID relayPointId, @RequestParam UUID packetId,
                                                      @RequestParam(defaultValue = "true") boolean issue,
                                                      @CurrentUser(required = false) TntSecurityContext ctx) {
        return onPoint(relayPointId, ctx).flatMap(rp -> issue ? codes.read(rp, packetId) : codes.peek(rp, packetId));
    }

    /**
     * Explicit issuing (D-351): creates, once, the code of each step that applies to this parcel at this relay point
     * and returns what the counter reads. Idempotent: a second call returns the same codes ({@code issuedNow: false}).
     */
    @PostMapping("/codes")
    public Mono<RelayStepCodeService.StepCodes> issue(@RequestParam UUID relayPointId, @RequestParam UUID packetId,
                                                      @CurrentUser(required = false) TntSecurityContext ctx) {
        return onPoint(relayPointId, ctx).flatMap(rp -> codes.read(rp, packetId));
    }

    private Mono<com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint> onPoint(UUID relayPointId,
                                                                                              TntSecurityContext ctx) {
        return IdentityGuard.require(eligibility, ctx, IdentityScope.RELAY_OPS)
                .then(Mono.defer(() -> guard.requireOnPoint(relayPointId, ctx,
                        a -> a.hasPermission("delivery", "relay-handoff"))));
    }
}
