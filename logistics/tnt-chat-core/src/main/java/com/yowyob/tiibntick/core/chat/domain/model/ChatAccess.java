package com.yowyob.tiibntick.core.chat.domain.model;

import java.util.List;
import java.util.UUID;

/**
 * What a {@code ChatParticipationPolicy} grants a caller on one conversation: the role they play, the thread they are
 * looking at, and everybody who takes part in it (the caller included). The author of a message is always the
 * authenticated caller, never a body field.
 */
public record ChatAccess(String role, UUID threadId, List<ParticipantRef> participants) {

    public ChatAccess {
        participants = participants == null ? List.of() : List.copyOf(participants);
    }

    /** Everybody except the caller: who is told about a new message. */
    public List<ParticipantRef> others(UUID caller) {
        return participants.stream().filter(p -> !p.userId().equals(caller)).toList();
    }
}
