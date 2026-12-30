package com.yowyob.tiibntick.core.agency.intake.adapter.in.web.dto;

import com.yowyob.tiibntick.core.agency.intake.domain.ClientIntakeRequest;

import java.time.Instant;
import java.util.UUID;

public record IntakeStatusResponse(
        UUID id, String referenceCode, String status, String source,
        String senderName, String recipientName,
        String deliveryAddress, String deliveryMode,
        String trackingCode, UUID missionId,
        String agencyName, String branchName,
        String rejectionReason, Instant reviewedAt, Instant createdAt) {

    public static IntakeStatusResponse from(
            ClientIntakeRequest r, String agencyName, String branchName) {
        return new IntakeStatusResponse(
                r.getId(), r.getReferenceCode(), r.getStatus().name(), r.getSource().name(),
                r.getSenderName(), r.getRecipientName(),
                r.getDeliveryAddress(), r.getDeliveryMode().name(),
                r.getTrackingCode(), r.getMissionId(),
                agencyName, branchName,
                r.getRejectionReason(), r.getReviewedAt(), r.getCreatedAt());
    }

    /**
     * What anybody holding the reference may read (the lookup by reference needs no sign-in): the progress of the
     * request, not the people or the place. Names are cut to initials and the address and mission are left out.
     * Audit 2026-12-25, LMA-025.
     */
    public IntakeStatusResponse publicView() {
        return new IntakeStatusResponse(
                null, referenceCode, status, source,
                initials(senderName), initials(recipientName),
                null, deliveryMode,
                trackingCode, null,
                agencyName, branchName,
                rejectionReason, reviewedAt, createdAt);
    }

    static String initials(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        StringBuilder out = new StringBuilder();
        for (String part : name.trim().split("\\s+")) {
            out.append(Character.toUpperCase(part.charAt(0))).append(". ");
        }
        return out.toString().trim();
    }
}
