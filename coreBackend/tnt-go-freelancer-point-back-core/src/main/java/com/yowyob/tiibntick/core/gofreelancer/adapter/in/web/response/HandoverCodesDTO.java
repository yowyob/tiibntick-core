package com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.response;

/**
 * The two handover codes of a delivery, as the owner of its need may read them. {@code pickupCode} is {@code null}
 * once the parcel was picked up; {@code deliveryCode} is {@code null} once the delivery is delivered, cancelled or
 * failed, and also when the recipient alone holds it (D-312 B, D-314 Q2): then {@code deliveryCodeHolder} is
 * {@code RECIPIENT} and the owner can only have it sent again ({@code POST /api/v1/parcel-codes/{id}/resend-delivery}).
 * {@code recipientMode} is the mode of the need (SELF, ACCOUNT, EXTERNAL, SURPRISE_DISCREET, SURPRISE_SILENT, NO_CONTACT).
 */
public record HandoverCodesDTO(String pickupCode, String deliveryCode, String deliveryStatus,
                               String deliveryCodeHolder, String recipientMode) {

    public static final String OWNER = "OWNER";
    public static final String RECIPIENT = "RECIPIENT";

    /** The holder is the owner (the codes of an older need). */
    public HandoverCodesDTO(String pickupCode, String deliveryCode, String deliveryStatus) {
        this(pickupCode, deliveryCode, deliveryStatus, OWNER, null);
    }
}
