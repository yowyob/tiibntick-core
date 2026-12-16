package com.yowyob.tiibntick.core.chat.domain.model;

import java.util.UUID;

/** A user taking part in a conversation, with the role they play in it (a label of the product, e.g. CLIENT). */
public record ParticipantRef(UUID userId, String role) {
}
