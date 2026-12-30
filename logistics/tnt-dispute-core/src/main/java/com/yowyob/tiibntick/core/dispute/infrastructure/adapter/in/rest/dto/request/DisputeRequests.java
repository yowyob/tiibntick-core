package com.yowyob.tiibntick.core.dispute.infrastructure.adapter.in.rest.dto.request;

import com.yowyob.tiibntick.common.validation.TntInputLimits;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public final class DisputeRequests {

    private DisputeRequests() {}

    public record OpenDisputeRequest(
            @Size(max = TntInputLimits.LONG_TEXT) String cause,
            @Size(max = TntInputLimits.SHORT_TEXT) String category,
            @Size(max = TntInputLimits.SHORT_TEXT) String priority,
            @Size(max = TntInputLimits.SHORT_TEXT) String claimantId,
            @Size(max = TntInputLimits.SHORT_TEXT) String claimantType,
            @Size(max = TntInputLimits.SHORT_TEXT) String respondentId,
            @Size(max = TntInputLimits.SHORT_TEXT) String respondentType,
            @Size(max = TntInputLimits.SHORT_TEXT) String missionId,
            @Size(max = TntInputLimits.SHORT_TEXT) String packageId,
            @Size(max = TntInputLimits.SHORT_TEXT) String trackingCode,
            @Size(max = TntInputLimits.LONG_TEXT) String description,
            @Size(max = TntInputLimits.SHORT_TEXT) String respondentOrgId,
            @Size(max = TntInputLimits.SHORT_TEXT) String impliedSubDelivererId,
            Boolean subDelivererInvolved) {}

    public record AssignMediatorRequest(@Size(max = TntInputLimits.SHORT_TEXT) String mediatorId) {}

    public record AddEvidenceRequest(
            @Size(max = TntInputLimits.MEDIUM_TEXT) String submittedBy,
            @Size(max = TntInputLimits.SHORT_TEXT) String submitterType,
            @Size(max = TntInputLimits.SHORT_TEXT) String evidenceType,
            @Size(max = TntInputLimits.MEDIUM_TEXT) String fileKey,
            @Size(max = TntInputLimits.LONG_TEXT) String description,
            @Size(max = TntInputLimits.MEDIUM_TEXT) String evidenceHash) {}

    public record RequestEvidenceRequest(
            @Size(max = TntInputLimits.MEDIUM_TEXT) String requestedFrom,
            @Size(max = TntInputLimits.MEDIUM_TEXT) String deadline,
            @Size(max = TntInputLimits.LONG_TEXT) String reason) {}

    public record RuleDisputeRequest(
            @Size(max = TntInputLimits.SHORT_TEXT) String resolutionType,
            boolean compensationRequired,
            @Size(max = TntInputLimits.SHORT_TEXT) String mediatorId,
            @Size(max = TntInputLimits.LONG_TEXT) String summary,
            BigDecimal compensationAmount,
            @Size(max = TntInputLimits.SHORT_TEXT) String compensationCurrency,
            @Size(max = TntInputLimits.SHORT_TEXT) String compensationMethod,
            @Size(max = TntInputLimits.SHORT_TEXT) String beneficiaryId,
            /** Lot L4: party at fault (SENDER, RECIPIENT, COURIER, PLATFORM, RELAY, AGENCY, NONE), may be null. */
            @Size(max = TntInputLimits.SHORT_TEXT) String responsibleParty) {

        public RuleDisputeRequest(String resolutionType, boolean compensationRequired, String mediatorId,
                                  String summary, BigDecimal compensationAmount, String compensationCurrency,
                                  String compensationMethod, String beneficiaryId) {
            this(resolutionType, compensationRequired, mediatorId, summary, compensationAmount, compensationCurrency,
                    compensationMethod, beneficiaryId, null);
        }
    }

    public record EscalateDisputeRequest(
            @Size(max = TntInputLimits.MEDIUM_TEXT) String escalatedBy,
            @Size(max = TntInputLimits.LONG_TEXT) String reason,
            @Size(max = TntInputLimits.MEDIUM_TEXT) String assignedTo) {}

    public record ProcessCompensationRequest(@Size(max = TntInputLimits.MEDIUM_TEXT) String paymentReference) {}

    public record CloseDisputeRequest(
            @Size(max = TntInputLimits.SHORT_TEXT) String closureType,
            @Size(max = TntInputLimits.LONG_TEXT) String summary,
            @Size(max = TntInputLimits.MEDIUM_TEXT) String closedBy) {}

    public record WithdrawDisputeRequest(@Size(max = TntInputLimits.SHORT_TEXT) String claimantId) {}

    public record AddCommentRequest(
            @Size(max = TntInputLimits.SHORT_TEXT) String authorId,
            @Size(max = TntInputLimits.SHORT_TEXT) String authorType,
            @Size(max = TntInputLimits.LONG_TEXT) String content,
            boolean isInternal) {}

    public record VerifyEvidenceRequest(@Size(max = TntInputLimits.SHORT_TEXT) String mediatorId) {}
}
