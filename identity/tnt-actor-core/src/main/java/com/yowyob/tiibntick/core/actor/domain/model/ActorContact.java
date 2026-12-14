package com.yowyob.tiibntick.core.actor.domain.model;

/** Where the person making the current request can be reached: the mailbox they read and their phone. Either may be {@code null}. */
public record ActorContact(String mailbox, String phone) {
}
