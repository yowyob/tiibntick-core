package com.yowyob.tiibntick.core.chat.domain.model;

/** A closed conversation stays readable; nobody can post into it until an administrator reopens it. */
public enum ConversationStatus {
    OPEN, CLOSED
}
