package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IHandoverAttemptJournal;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IHandoverAttemptStore;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.HandoverStep;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Handover supervision for the administrator (D-269): the deliveries whose codes were mistyped too often (the alert
 * threshold of {@code /api/v1/admin/handover-code-rules}), and the manual unblocking of a step. Counts only: a code is
 * never stored. Also reads the immutable journal of every attempt (D-318, who/when/step/outcome, never the code).
 * Permission {@code handover:supervise}, granted to no role: platform administrator only.
 */
@RestController
@RequestMapping("/api/v1/admin/handover-alerts")
@RequiredArgsConstructor
public class HandoverAdminController {

    public static final String UNBLOCK_ACTION = "HANDOVER_UNBLOCK";

    public record UnblockRequest(@Size(max = TntInputLimits.LONG_TEXT) String reason) { }

    private final IHandoverAttemptStore attempts;
    private final IAdminActionRecorder journal;
    private final IHandoverAttemptJournal attemptJournal;

    @GetMapping
    @RequirePermission(resource = "handover", action = "supervise")
    public Flux<IHandoverAttemptStore.Attempt> alerted(@RequestParam(defaultValue = "50") int limit) {
        return attempts.alerted(limit);
    }

    /**
     * The journal of every code check (D-318), the latest first. Filters: delivery, step, outcome, person who typed,
     * period ({@code from} inclusive, {@code to} exclusive, ISO-8601). Never carries a code.
     */
    @GetMapping("/journal")
    @RequirePermission(resource = "handover", action = "supervise")
    public Flux<IHandoverAttemptJournal.Entry> attempts(@RequestParam(required = false) UUID deliveryId,
                                                        @RequestParam(required = false) HandoverStep step,
                                                        @RequestParam(required = false) IHandoverAttemptJournal.Outcome outcome,
                                                        @RequestParam(required = false) UUID actorUserId,
                                                        @RequestParam(required = false) Instant from,
                                                        @RequestParam(required = false) Instant to,
                                                        @RequestParam(defaultValue = "50") int limit,
                                                        @RequestParam(defaultValue = "0") int offset) {
        return attemptJournal.find(new IHandoverAttemptJournal.Query(deliveryId, step, outcome, actorUserId, from, to,
                limit, offset));
    }

    /** Lifts the block of one step of one delivery; the reason is mandatory and the action is journaled. */
    @PostMapping("/{deliveryId}/{step}/unblock")
    @RequirePermission(resource = "handover", action = "supervise")
    public Mono<Void> unblock(@CurrentUser TntUserIdentity admin, @PathVariable UUID deliveryId, @PathVariable HandoverStep step,
                              @Valid @RequestBody UnblockRequest body) {
        String why = body == null || body.reason() == null ? "" : body.reason().strip();
        if (why.length() < 3 || why.length() > 500) {
            return Mono.error(new CodedStatusException(HttpStatus.BAD_REQUEST, "REASON_REQUIRED",
                    "A reason of 3 to 500 characters is mandatory"));
        }
        return attempts.unblock(deliveryId, step).flatMap(found -> {
            if (!found) {
                return Mono.<Void>error(new CodedStatusException(HttpStatus.NOT_FOUND, "HANDOVER_STEP_NOT_FOUND",
                        "No failed attempt is recorded for this step of this delivery"));
            }
            Map<String, Object> details = new LinkedHashMap<>();
            details.put("step", step.name());
            return journal.record(new IAdminActionRecorder.AdminAction(admin.userId(), UNBLOCK_ACTION, "DELIVERY",
                    deliveryId.toString(), admin.tenantId(), why, details));
        });
    }
}
