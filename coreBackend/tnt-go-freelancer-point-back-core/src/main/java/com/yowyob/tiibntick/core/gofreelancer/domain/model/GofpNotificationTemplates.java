package com.yowyob.tiibntick.core.gofreelancer.domain.model;

/**
 * i18n template keys for Go-Freelancer-Point notifications routed via tnt-notify-core.
 */
public final class GofpNotificationTemplates {

    private GofpNotificationTemplates() {
    }

    public static final String MESSAGE = "notify.gofp.message";
    public static final String REGISTRATION_RECEIVED = "notify.gofp.registration_received";
    public static final String ACCOUNT_APPROVED = "notify.gofp.account_approved";
    public static final String ACCOUNT_REJECTED = "notify.gofp.account_rejected";
    public static final String ACCOUNT_SUSPENDED = "notify.gofp.account_suspended";
    public static final String ACCOUNT_REVOKED = "notify.gofp.account_revoked";
    public static final String DELIVERY_ASSIGNED = "notify.gofp.delivery_assigned";
    public static final String NEW_ANNOUNCEMENT = "notify.gofp.new_announcement";
    public static final String EVALUATION_REQUEST = "notify.gofp.evaluation_request";

    // ── Messages written once per language, with parameters (catalog seed i18n-005) ──
    public static final String DELIVERY_PICKED_UP = "notify.gofp.delivery.picked_up";
    public static final String DELIVERY_IN_TRANSIT = "notify.gofp.delivery.in_transit";
    public static final String DELIVERY_AT_RELAY_HUB = "notify.gofp.delivery.at_relay_hub";
    public static final String DELIVERY_DELIVERED = "notify.gofp.delivery.delivered";
    public static final String DELIVERY_FAILED = "notify.gofp.delivery.failed";
    public static final String DELIVERY_CANCELLED = "notify.gofp.delivery.cancelled";
    public static final String DELIVERY_PAUSED = "notify.gofp.delivery.paused";
    public static final String DELIVERY_LATE = "notify.gofp.delivery.late";
    public static final String RELAY_PARCEL_DEPOSITED = "notify.gofp.relay.parcel_deposited";
    public static final String RELAY_PARCEL_ARRIVED = "notify.gofp.relay.parcel_arrived";
    public static final String RELAY_DELIVERY_EXPECTED = "notify.gofp.relay.delivery_expected";
    public static final String RELAY_STATUS_APPROVED = "notify.gofp.relay_status.approved";
    public static final String RELAY_STATUS_REJECTED = "notify.gofp.relay_status.rejected";
    public static final String RELAY_STATUS_REJECTED_REASON = "notify.gofp.relay_status.rejected_reason";
    public static final String RELAY_STATUS_SUSPENDED = "notify.gofp.relay_status.suspended";
    public static final String RELAY_STATUS_REVOKED = "notify.gofp.relay_status.revoked";
    /** Revocation with the administrator's reason (D-129), parameter {@code reason}. */
    public static final String RELAY_STATUS_REVOKED_REASON = "notify.gofp.relay_status.revoked_reason";
    public static final String RELAY_STATUS_REACTIVATED = "notify.gofp.relay_status.reactivated";
    public static final String CHAT_NEW_MESSAGE = "notify.gofp.chat.new_message";
    public static final String CHAT_NEW_MESSAGE_FROM = "notify.gofp.chat.new_message_from";
    public static final String ROUTE_UPDATED = "notify.gofp.route.updated";
    public static final String ROUTE_IMPROVED = "notify.gofp.route.improved";
    public static final String ANNOUNCEMENT_NEW_CANDIDATES = "notify.gofp.announcement.new_candidates";
    public static final String ANNOUNCEMENT_NEW_CANDIDATES_FILTERED = "notify.gofp.announcement.new_candidates_filtered";
    public static final String ANNOUNCEMENT_AVAILABLE = "notify.gofp.announcement.available";
    public static final String EVALUATION_CLIENT_PICKUP = "notify.gofp.evaluation.client_pickup";
    public static final String EVALUATION_RELAY_HANDOVER = "notify.gofp.evaluation.relay_handover";
    /** The pickup and delivery codes, sent to the owner of the request at the election; params ref, pickupCode, deliveryCode. */
    public static final String HANDOVER_CODES = "notify.gofp.handover.codes";
    /** Neutral push text announcing that the handover codes exist; it never carries them. */
    public static final String HANDOVER_CODES_READY = "notify.gofp.handover.codes_ready";
    /** The delivery code alone, for the recipient of a parcel (WhatsApp / SMS); params ref, deliveryCode. */
    public static final String HANDOVER_RECIPIENT_CODE = "notify.gofp.handover.recipient_code";
    /** The pickup code alone, to the owner when the recipient alone holds the delivery code; params ref, pickupCode. */
    public static final String HANDOVER_PICKUP_CODE = "notify.gofp.handover.pickup_code";
    /** A parcel is coming for an account (D-314); params ref, sender. Never carries the code (it is in the parcel chat). */
    public static final String PARCEL_INCOMING = "notify.parcel.recipient.incoming";
    /** Same to a person without an account, with the delivery code and the tracking link; params ref, sender, deliveryCode, trackUrl. */
    public static final String PARCEL_EXTERNAL = "notify.parcel.recipient.external";
    /** Same without a tracking link (none configured); params ref, sender, deliveryCode. */
    public static final String PARCEL_EXTERNAL_NOLINK = "notify.parcel.recipient.external_nolink";
    /** The courier is on the last leg (no gift message); params ref, giftMessage (empty). */
    public static final String PARCEL_ARRIVING = "notify.parcel.recipient.arriving";
    /** The courier is on the last leg, with the gift message; params ref, giftMessage. */
    public static final String PARCEL_ARRIVING_GIFT = "notify.parcel.recipient.arriving_gift";
    /** To the sender: the delivery code went to the recipient; params ref, recipient, channels. */
    public static final String PARCEL_CODE_SENT = "notify.parcel.sender.code_sent";
    /** To the sender: the recipient could not be reached at all; params ref, recipient. */
    public static final String PARCEL_RECIPIENT_UNREACHED = "notify.parcel.sender.recipient_unreached";
    /** The recipient was changed; to the previous recipient, params ref. */
    public static final String PARCEL_RECIPIENT_REPLACED = "notify.parcel.recipient.replaced";
    /** A failed delivery attempt; to the sender and the recipient, params ref, attempt, max. */
    public static final String PARCEL_ATTEMPT_FAILED = "notify.parcel.attempt_failed";
    /** The parcel waits at a relay point; params ref, relay, until. */
    public static final String PARCEL_HELD_AT_RELAY = "notify.parcel.held_at_relay";
    /** Reminder before the end of the storage; params ref, relay, until. */
    public static final String PARCEL_STORAGE_REMINDER = "notify.parcel.storage_reminder";
    /** Discreet surprise: the date chosen by the sender has come, the recipient may be told (with the gift message). */
    public static final String PARCEL_REVEAL = "notify.parcel.recipient.reveal";
    /** The parcel goes back to the sender; params ref. */
    public static final String PARCEL_RETURNED = "notify.parcel.returned";
    /** The parcel goes to another place (D-342), to the sender and the recipient. */
    public static final String PARCEL_PLACE_CHANGED = "notify.parcel.place_changed";
    /** To the elected courier: the sender asks to send the parcel elsewhere; to answer before a time. */
    public static final String DESTINATION_CHANGE_REQUESTED = "notify.destination.change.requested";
    /** To the sender: the courier accepted, refused, did not answer in time; to the courier: the sender cancelled. */
    public static final String DESTINATION_CHANGE_ACCEPTED = "notify.destination.change.accepted";
    public static final String DESTINATION_CHANGE_REFUSED = "notify.destination.change.refused";
    public static final String DESTINATION_CHANGE_EXPIRED = "notify.destination.change.expired";
    public static final String DESTINATION_CHANGE_CANCELLED = "notify.destination.change.cancelled";
    // platform administrators: params title, message
    public static final String ADMIN_BROADCAST = "notify.admin.broadcast";
    // money: params amount, currency
    public static final String PAYMENT_HELD = "notify.gofp.payment.held";
    public static final String PAYMENT_RELEASED = "notify.gofp.payment.released";
    public static final String PAYMENT_RELEASED_PAYER = "notify.gofp.payment.released_payer";
    public static final String PAYMENT_REFUNDED = "notify.gofp.payment.refunded";
    public static final String PAYMENT_REFUNDED_COURIER = "notify.gofp.payment.refunded_courier";
    public static final String PAYMENT_FROZEN = "notify.gofp.payment.frozen";
    public static final String PASSWORD_RESET = "notify.gofp.password_reset";
}
