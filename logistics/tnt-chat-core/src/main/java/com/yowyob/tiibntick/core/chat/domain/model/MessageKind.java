package com.yowyob.tiibntick.core.chat.domain.model;

/** TEXT is written by a participant; ATTACHMENT carries files (caption optional); SYSTEM is posted by the platform; CODE carries a handover code
 * of a parcel (D-270): its content is an opaque sealed token the product reads back, never the code, and every view shows
 * {@link Message#CODE_MASK} instead. */
public enum MessageKind {
    TEXT, ATTACHMENT, SYSTEM, CODE
}
