package com.yowyob.tiibntick.core.chat.application.service;

import com.yowyob.tiibntick.core.chat.application.port.out.ChatAuthorDirectory;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatAuthorDirectory.AuthorName;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatStore;
import com.yowyob.tiibntick.core.chat.domain.model.Attachment;
import com.yowyob.tiibntick.core.chat.domain.model.Conversation;
import com.yowyob.tiibntick.core.chat.domain.model.Message;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Builds the API view of messages: one lookup of names, files and reactions for the whole batch. */
public class ChatViews {

    private final ChatAuthorDirectory authors;
    private final ChatStore store;

    public ChatViews(ChatAuthorDirectory authors, ChatStore store) {
        this.authors = authors;
        this.store = store;
    }

    public Mono<List<ChatMessageView>> of(Conversation conversation, Collection<Message> messages) {
        if (messages.isEmpty()) {
            return Mono.just(List.of());
        }
        List<UUID> senders = messages.stream().map(Message::senderId).distinct().toList();
        List<UUID> ids = messages.stream().map(Message::id).toList();
        return Mono.zip(
                        authors.names(senders).defaultIfEmpty(Map.of()).onErrorReturn(Map.of()),
                        store.attachmentsOf(ids).defaultIfEmpty(Map.of()),
                        store.reactionCounts(ids).defaultIfEmpty(Map.of()))
                .map(t -> messages.stream().map(m -> view(conversation, m, t.getT1().get(m.senderId()),
                        t.getT2().getOrDefault(m.id(), List.of()), t.getT3().getOrDefault(m.id(), Map.of()))).toList());
    }

    public Mono<ChatMessageView> of(Conversation conversation, Message message) {
        return of(conversation, List.of(message)).map(l -> l.get(0));
    }

    private static ChatMessageView view(Conversation c, Message m, AuthorName name, List<Attachment> files,
                                        Map<String, Long> reactions) {
        return new ChatMessageView(m.id(), c.contextType(), c.contextId(), c.id(), m.senderId(), m.senderRole(),
                name == null ? null : name.firstName(), name == null ? null : name.lastName(), m.kind() == com.yowyob.tiibntick.core.chat.domain.model.MessageKind.CODE
                        ? com.yowyob.tiibntick.core.chat.domain.model.Message.CODE_MASK : m.content(),
                m.createdAt(), m.readAt(), m.isRemoved(), m.kind().name(), m.replyToId(), m.editedAt(), m.isPinned(),
                m.isRemoved() ? List.of() : files, reactions, m.isRemoved() ? null : m.systemCode(),
                m.isRemoved() ? Map.of() : m.systemParams());
    }
}
