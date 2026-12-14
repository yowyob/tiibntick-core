package com.yowyob.tiibntick.core.dispute.infrastructure.adapter.out.notification;

import com.yowyob.tiibntick.core.dispute.application.port.outbound.IDisputeNotificationPort;
import com.yowyob.tiibntick.core.dispute.domain.enums.RespondentType;
import com.yowyob.tiibntick.core.dispute.domain.model.Dispute;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Contact;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Tells the people of a dispute what happens to it, through the multi-channel notifier. Lean on purpose: a party is
 * told only of what concerns them (the respondent of a new dispute, both parties of a ruling, the claimant of a
 * payment), the person who just did the action is not echoed, and a respondent that is an organisation, a network or
 * the platform (no personal account) is skipped rather than looked up in vain. Without a notifier the events are
 * only logged.
 */
@Component
public class DisputeNotificationAdapter implements IDisputeNotificationPort {

    private static final Logger log = LoggerFactory.getLogger(DisputeNotificationAdapter.class);

    static final String OPENED = "notify.dispute.opened";
    static final String MEDIATOR_ASSIGNED = "notify.dispute.mediator_assigned";
    static final String MEDIATOR_ASSIGNED_PARTY = "notify.dispute.mediator_assigned_party";
    static final String RULING = "notify.dispute.ruling";
    static final String COMPENSATION = "notify.dispute.compensation";
    static final String COMPENSATION_PARTY = "notify.dispute.compensation_party";
    static final String CLOSED = "notify.dispute.closed";
    static final String SLA_BREACHED = "notify.dispute.sla_breached";

    /** Respondents that are people with an account. */
    private static final Set<RespondentType> PERSON_RESPONDENTS =
            EnumSet.of(RespondentType.FREELANCER, RespondentType.PERMANENT_DELIVERER, RespondentType.HUB_OPERATOR);

    private final ObjectProvider<INotifyUserUseCase> notifier;

    public DisputeNotificationAdapter(ObjectProvider<INotifyUserUseCase> notifier) {
        this.notifier = notifier;
    }

    @Override
    public Mono<Void> notifyDisputeOpened(Dispute d) {
        log.info("[NOTIFY] Dispute opened: ref={} claimant={} priority={}", ref(d), d.getClaimantId(), d.getPriority());
        return Mono.when(respondent(d, Kind.CRITICAL, OPENED, Map.of("ref", ref(d))));
    }

    @Override
    public Mono<Void> notifyMediatorAssigned(Dispute d) {
        log.info("[NOTIFY] Mediator assigned: ref={} mediator={}", ref(d), d.getAssignedMediatorId());
        Map<String, Object> p = Map.of("ref", ref(d));
        return Mono.when(to(d, d.getAssignedMediatorId(), Kind.IMPORTANT, MEDIATOR_ASSIGNED, p),
                to(d, d.getClaimantId(), Kind.INFO, MEDIATOR_ASSIGNED_PARTY, p));
    }

    @Override
    public Mono<Void> notifyRulingIssued(Dispute d) {
        String resolution = d.getResolution() != null && d.getResolution().getType() != null
                ? d.getResolution().getType().name() : "";
        log.info("[NOTIFY] Ruling issued: ref={} resolution={}", ref(d), resolution);
        Map<String, Object> p = Map.of("ref", ref(d), "resolution", resolution);
        return Mono.when(to(d, d.getClaimantId(), Kind.CRITICAL, RULING, p), respondent(d, Kind.CRITICAL, RULING, p));
    }

    @Override
    public Mono<Void> notifyCompensationPaid(Dispute d) {
        String amount = d.getCompensation() != null ? d.getCompensation().formattedAmount() : "";
        log.info("[NOTIFY] Compensation paid: ref={} amount={}", ref(d), amount);
        Map<String, Object> p = Map.of("ref", ref(d), "amount", amount);
        return Mono.when(to(d, d.getClaimantId(), Kind.CRITICAL, COMPENSATION, p),
                respondent(d, Kind.INFO, COMPENSATION_PARTY, p));
    }

    @Override
    public Mono<Void> notifyDisputeClosed(Dispute d) {
        log.info("[NOTIFY] Dispute closed: ref={}", ref(d));
        Map<String, Object> p = Map.of("ref", ref(d));
        return Mono.when(to(d, d.getClaimantId(), Kind.INFO, CLOSED, p), respondent(d, Kind.INFO, CLOSED, p));
    }

    @Override
    public Mono<Void> notifySlaBreached(Dispute d, String breachType) {
        log.warn("[NOTIFY] SLA breached: ref={} breachType={}", ref(d), breachType);
        return to(d, d.getAssignedMediatorId(), Kind.CRITICAL, SLA_BREACHED,
                Map.of("ref", ref(d), "breach", breachType == null ? "" : breachType));
    }

    private Mono<Void> respondent(Dispute d, Kind kind, String key, Map<String, Object> params) {
        return d.getRespondentType() != null && PERSON_RESPONDENTS.contains(d.getRespondentType())
                ? to(d, d.getRespondentId(), kind, key, params) : Mono.empty();
    }

    private Mono<Void> to(Dispute d, String person, Kind kind, String key, Map<String, Object> params) {
        INotifyUserUseCase use = notifier.getIfAvailable();
        UUID user = uuid(person);
        if (use == null || user == null) {
            return Mono.empty();
        }
        return use.notifyUser(new UserNotification(d.getTenantId(), null, user, "tiibntick-dispute", key, params, kind,
                        Contact.NONE, null))
                .onErrorResume(e -> {
                    log.warn("Dispute notification {} to {} failed: {}", key, person, e.toString());
                    return Mono.empty();
                })
                .then();
    }

    private static String ref(Dispute d) {
        return d.getReference().getValue();
    }

    private static UUID uuid(String s) {
        try {
            return s == null ? null : UUID.fromString(s);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
