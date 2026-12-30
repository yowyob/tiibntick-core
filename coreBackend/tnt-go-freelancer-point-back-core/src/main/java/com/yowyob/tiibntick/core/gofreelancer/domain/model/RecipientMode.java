package com.yowyob.tiibntick.core.gofreelancer.domain.model;

/**
 * How the sender designates the person who receives the parcel (D-314, D-315). One mode per delivery need.
 *
 * <p>The mode decides who holds the delivery code and who is told what (see
 * {@code docs/architecture/chantiers/destinataire-scenarios.md}). A need without a mode (created before the modes,
 * or born from a direct announcement) is read as {@link #EXTERNAL} when a contact was typed, else {@link #NO_CONTACT}.
 */
public enum RecipientMode {

    /** The sender receives it himself, at another address: he holds everything. */
    SELF,
    /** A TiiBnTick account chosen by the sender: only that person holds the delivery code. */
    ACCOUNT,
    /** A person without an account, reached by e-mail and/or phone: the code goes in the message to them. */
    EXTERNAL,
    /** A surprise: told nothing until the courier arrives (or a chosen date); the sender holds the code. */
    SURPRISE_DISCREET,
    /** A surprise: never told by the platform; the courier calls the sender. */
    SURPRISE_SILENT,
    /** No known contact: the sender holds the code and hands it over himself. */
    NO_CONTACT;

    /** The sender, not the recipient, holds the delivery code. */
    public boolean senderHoldsDeliveryCode() {
        return this == SELF || this == SURPRISE_DISCREET || this == SURPRISE_SILENT || this == NO_CONTACT;
    }

    public boolean isSurprise() {
        return this == SURPRISE_DISCREET || this == SURPRISE_SILENT;
    }

    /** The mode a need created without one is read as. */
    public static RecipientMode derived(String email, String phone) {
        boolean contact = (email != null && !email.isBlank()) || (phone != null && !phone.isBlank());
        return contact ? EXTERNAL : NO_CONTACT;
    }
}
