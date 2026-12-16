package com.yowyob.tiibntick.core.chat.application;

import com.yowyob.tiibntick.core.chat.application.service.ChatEvent;
import com.yowyob.tiibntick.core.chat.application.service.ChatHub;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.Disposable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Live hub")
class ChatHubTest {

    private final ChatHub hub = new ChatHub();
    private final UUID ctx = UUID.randomUUID();
    private final UUID thread = UUID.randomUUID();

    @Test
    @DisplayName("an event reaches every subscriber of the conversation, none of another thread or context")
    void fanOut() {
        List<ChatEvent> one = new ArrayList<>();
        List<ChatEvent> two = new ArrayList<>();
        List<ChatEvent> other = new ArrayList<>();
        hub.subscribe("NEGOTIATION", ctx, thread).subscribe(one::add);
        hub.subscribe("NEGOTIATION", ctx, thread).subscribe(two::add);
        hub.subscribe("NEGOTIATION", ctx, UUID.randomUUID()).subscribe(other::add);
        hub.subscribe("TICKET", ctx, thread).subscribe(other::add);

        hub.publish("NEGOTIATION", ctx, thread, ChatEvent.typing(UUID.randomUUID()));

        assertThat(one).hasSize(1);
        assertThat(two).hasSize(1);
        assertThat(other).isEmpty();
    }

    @Test
    @DisplayName("publishing to a conversation nobody has open is a no-op, and a room is freed with its last subscriber")
    void roomsAreFreed() {
        hub.publish("NEGOTIATION", ctx, thread, ChatEvent.typing(UUID.randomUUID()));
        assertThat(hub.openRooms()).isZero();
        Disposable a = hub.subscribe("NEGOTIATION", ctx, thread).subscribe();
        Disposable b = hub.subscribe("NEGOTIATION", ctx, thread).subscribe();
        assertThat(hub.openRooms()).isEqualTo(1);
        a.dispose();
        assertThat(hub.openRooms()).isEqualTo(1);
        b.dispose();
        assertThat(hub.openRooms()).isZero();
    }
}
