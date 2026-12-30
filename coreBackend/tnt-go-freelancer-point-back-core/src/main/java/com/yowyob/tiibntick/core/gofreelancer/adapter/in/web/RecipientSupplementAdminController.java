package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RecipientChangeJournalPort;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.CodedStatusException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RecipientChange;
import com.yowyob.tiibntick.core.roles.adapter.in.web.RequirePermission;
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
 * The supplements added to a delivery when its recipient was changed after the pickup (D-315 Q7, D-340): the list of
 * those still due, and the administrator's decision on each ({@code PAID} when the money was collected elsewhere,
 * {@code WAIVED} when it is forgiven). The Kernel escrow is not touched: this is a manual decision on money, with a
 * mandatory reason, written to the administration journal. Permission {@code parcel-supplement:manage}, granted to no
 * role: platform administrator only.
 */
@RestController
@RequestMapping("/api/v1/admin/recipient-change-supplements")
@RequiredArgsConstructor
public class RecipientSupplementAdminController {

    public static final String SETTLE_ACTION = "RECIPIENT_SUPPLEMENT_SETTLED";

    public record SettleRequest(@Size(max = TntInputLimits.MEDIUM_TEXT) String outcome, @Size(max = TntInputLimits.LONG_TEXT) String reason) { }

    private final RecipientChangeJournalPort journal;
    private final IAdminActionRecorder adminJournal;

    @GetMapping
    @RequirePermission(resource = "parcel-supplement", action = "manage")
    public Flux<RecipientChange> due(@RequestParam(defaultValue = "50") int limit,
                                     @RequestParam(defaultValue = "0") long offset) {
        return journal.findDue(Math.max(1, Math.min(limit, 200)), Math.max(0, offset));
    }

    @PostMapping("/{id}/settle")
    @RequirePermission(resource = "parcel-supplement", action = "manage")
    public Mono<Void> settle(@CurrentUser TntUserIdentity admin, @PathVariable UUID id, @Valid @RequestBody SettleRequest body) {
        String why = body == null || body.reason() == null ? "" : body.reason().strip();
        if (why.length() < 3 || why.length() > 500) {
            return Mono.error(new CodedStatusException(HttpStatus.BAD_REQUEST, "REASON_REQUIRED",
                    "A reason of 3 to 500 characters is mandatory"));
        }
        String outcome = body.outcome() == null ? "" : body.outcome().strip().toUpperCase();
        if (!outcome.equals("PAID") && !outcome.equals("WAIVED")) {
            return Mono.error(new CodedStatusException(HttpStatus.BAD_REQUEST, "OUTCOME_INVALID",
                    "The outcome is PAID or WAIVED"));
        }
        return journal.findById(id)
                .switchIfEmpty(Mono.error(new CodedStatusException(HttpStatus.NOT_FOUND, "SUPPLEMENT_NOT_FOUND",
                        "No such supplement")))
                .flatMap(line -> journal.settle(id, outcome).flatMap(done -> {
                    if (!done) {
                        return Mono.<Void>error(new CodedStatusException(HttpStatus.CONFLICT, "SUPPLEMENT_NOT_DUE",
                                "This supplement is already settled"));
                    }
                    Map<String, Object> details = new LinkedHashMap<>();
                    details.put("outcome", outcome);
                    details.put("amount", line.feeAmount());
                    details.put("currency", line.feeCurrency());
                    details.put("deliveryNeedId", line.deliveryNeedId());
                    return adminJournal.record(new IAdminActionRecorder.AdminAction(admin.userId(), SETTLE_ACTION,
                            "RECIPIENT_CHANGE", id.toString(), admin.tenantId(), why, details));
                }));
    }
}
