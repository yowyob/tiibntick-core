package com.yowyob.tiibntick.core.chat.application.port.in;

import com.yowyob.tiibntick.core.chat.application.service.ChatEvent;
import com.yowyob.tiibntick.core.chat.application.service.ChatMessageView;
import com.yowyob.tiibntick.core.chat.application.service.ChatThreadView;
import com.yowyob.tiibntick.core.chat.application.service.InboxItem;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * The chat as the coreBackends and the controllers use it. Every call names a context ({@code contextType} +
 * {@code contextId}) and the caller; {@code with} is the other side when the context has several conversations. The
 * access decision is the product's policy; the author of a message is always {@code caller}.
 */
public interface ChatUseCase {

    /** A file the caller already uploaded; the chat keeps only the reference. */
    record AttachmentInput(String fileRef, String fileName, String mimeType, long sizeBytes) {
    }

    /** What the caller writes: text, files, and the message it answers. Text or at least one file is required. */
    record NewMessage(String content, UUID replyTo, List<AttachmentInput> attachments) {
        public static NewMessage text(String content) {
            return new NewMessage(content, null, List.of());
        }
    }

    // ── reading ─────────────────────────────────────────────────────────

    /** The whole conversation, oldest first. */
    Flux<ChatMessageView> list(String contextType, UUID contextId, UUID caller, UUID with);

    /**
     * A page of the conversation: the newest {@code limit} messages before {@code before} (null = latest) that contain
     * {@code q} (null = all), oldest first. To load older history, pass the {@code createdAt} of the oldest message
     * received as {@code before}.
     */
    Flux<ChatMessageView> page(String contextType, UUID contextId, UUID caller, UUID with, Instant before, Integer limit,
                               String q);

    Flux<ChatMessageView> pinned(String contextType, UUID contextId, UUID caller, UUID with);

    // ── writing ─────────────────────────────────────────────────────────

    default Mono<ChatMessageView> post(String contextType, UUID contextId, UUID caller, UUID with, String content) {
        return post(contextType, contextId, caller, with, NewMessage.text(content));
    }

    Mono<ChatMessageView> post(String contextType, UUID contextId, UUID caller, UUID with, NewMessage message);

    /**
     * A code message (D-270): {@code sealedToken} is opaque to the chat (the product sealed the code itself); the author is
     * {@code caller}, the access decision is the product's policy, and every view shows a mask instead of the token.
     * Never sent to the external provider.
     */
    Mono<ChatMessageView> postCode(String contextType, UUID contextId, UUID caller, UUID with, String sealedToken);

    /** The sealed token of a code message, given to a person who takes part in its conversation only. */
    record SealedCode(UUID messageId, UUID senderId, String contextType, UUID contextId, UUID threadId, String token,
                      Instant createdAt) {
    }

    Mono<SealedCode> sealedCode(UUID messageId, UUID caller);

    /** The code messages of the caller's conversation with {@code with}, newest first (to forward a code received). */
    Flux<SealedCode> sealedCodes(String contextType, UUID contextId, UUID caller, UUID with);

    /**
     * A message from the platform itself (« offer accepted », « delivery started »…), for the coreBackends. No caller,
     * no policy: the product decides when to say it. Refused on a closed conversation.
     */
    Mono<ChatMessageView> postSystem(String contextType, UUID contextId, UUID threadId, String content);

    /**
     * A structured message from the platform: {@code code} is a stable upper-case identifier (e.g. {@code CODE_SENT}) and
     * {@code params} its values, which the apps translate into the reader's language; {@code fallbackText} is the readable
     * sentence kept in {@code content} for the clients that do not translate. Same rules as the plain overload.
     */
    Mono<ChatMessageView> postSystem(String contextType, UUID contextId, UUID threadId, String code,
                                     java.util.Map<String, String> params, String fallbackText);

    /** The author changes the text of a message within the edit window. */
    Mono<ChatMessageView> edit(UUID messageId, UUID caller, String content);

    /** Adds or removes the caller's reaction; returns whether it is now present. */
    Mono<Boolean> react(UUID messageId, UUID caller, String emoji);

    /** Pins or unpins a message of a conversation the caller takes part in. */
    Mono<Void> pin(UUID messageId, UUID caller, boolean pinned);

    /** The caller removes a message they wrote (refused when it has been reported: it is evidence). */
    Mono<Void> deleteOwn(UUID messageId, UUID caller);

    /** The caller reports a message of a conversation they take part in. */
    Mono<Void> report(UUID messageId, UUID caller, String reason);

    // ── presence in the conversation ────────────────────────────────────

    /** Marks the others' messages as read and tells the conversation; returns how many were marked. */
    Mono<Long> markRead(String contextType, UUID contextId, UUID caller, UUID with);

    /** Ephemeral "is typing" signal: never stored. */
    Mono<Void> typing(String contextType, UUID contextId, UUID caller, UUID with);

    /** The live events of one conversation; the access check is the Mono itself, so a stranger is refused up front. */
    Mono<Flux<ChatEvent>> openStream(String contextType, UUID contextId, UUID caller, UUID with);

    // ── the caller's own view ───────────────────────────────────────────

    /** The conversations of a context the caller takes part in, with the last message and the unread count. */
    Flux<ChatThreadView> threads(String contextType, UUID contextId, UUID caller);

    /** Every conversation the caller takes part in, any context, most recently active first ({@code archived} null = all). */
    Flux<InboxItem> inbox(UUID caller, Boolean archived, int page, int size);

    Mono<Long> inboxCount(UUID caller, Boolean archived);

    /** Unread messages over every conversation: the badge. */
    Mono<Long> totalUnread(UUID caller);

    Mono<Void> setMuted(String contextType, UUID contextId, UUID caller, UUID with, boolean muted);

    Mono<Void> setArchived(String contextType, UUID contextId, UUID caller, UUID with, boolean archived);

    /** From now on, {@code blocked} cannot write into any conversation the caller takes part in. */
    Mono<Void> block(UUID caller, UUID blocked);

    Mono<Void> unblock(UUID caller, UUID blocked);

    Flux<UUID> blocked(UUID caller);
}
