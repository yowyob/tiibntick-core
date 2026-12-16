package com.yowyob.tiibntick.core.chat.application.port.out;

import com.yowyob.tiibntick.core.chat.domain.model.Attachment;
import com.yowyob.tiibntick.core.chat.domain.model.Conversation;
import com.yowyob.tiibntick.core.chat.domain.model.Message;
import com.yowyob.tiibntick.core.chat.domain.model.MessageReport;
import com.yowyob.tiibntick.core.chat.domain.model.ParticipantRef;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Persistence of the chat. The default store is Postgres; an external service may replace it behind this port. */
public interface ChatStore {

    // ── conversations ───────────────────────────────────────────────────

    /** The conversation of this (context, thread), created with its participants on first use. */
    Mono<Conversation> findOrCreate(String contextType, UUID contextId, UUID threadId,
                                    Collection<ParticipantRef> participants);

    Mono<Conversation> find(String contextType, UUID contextId, UUID threadId);

    Mono<Conversation> findById(UUID conversationId);

    Mono<Boolean> setStatus(UUID conversationId, boolean open, Instant at);

    /** The conversations a user takes part in, most recently active first; {@code archived} null = both. */
    Flux<Conversation> inbox(UUID userId, Boolean archived, int page, int size);

    Mono<Long> inboxCount(UUID userId, Boolean archived);

    /** Messages written by others that the user has not read yet, over every conversation. */
    Mono<Long> totalUnread(UUID userId);

    // ── messages ────────────────────────────────────────────────────────

    Mono<Message> saveMessage(Message message);

    Mono<Message> findMessage(UUID messageId);

    /** Oldest first. */
    Flux<Message> messages(UUID conversationId);

    /**
     * The newest {@code limit} messages created before {@code before} (null = now) whose text contains {@code q}
     * (null = any), returned oldest first.
     */
    Flux<Message> messagesPage(UUID conversationId, Instant before, int limit, String q);

    Flux<Message> pinned(UUID conversationId);

    Mono<Message> lastMessage(UUID conversationId);

    /** How many messages the sender wrote in the conversation since {@code since} (anti-spam). */
    Mono<Long> countSentSince(UUID conversationId, UUID senderId, Instant since);

    /**
     * The reader has seen the conversation: the other parties' unread messages get a read time, and the reader's own
     * read mark moves. Returns how many messages were marked.
     */
    Mono<Long> markRead(UUID conversationId, UUID readerId, Instant at);

    /** Messages written by the others that the reader has not read yet. */
    Mono<Long> unread(UUID conversationId, UUID readerId);

    Mono<Boolean> edit(UUID messageId, String content, Instant at);

    /** Replaces the text of a message by {@link Message#REMOVED_TEXT} and stamps who removed it. */
    Mono<Boolean> markRemoved(UUID messageId, UUID by, Instant at);

    Mono<Boolean> setPinned(UUID messageId, UUID by, boolean pinned, Instant at);

    // ── attachments, reactions ──────────────────────────────────────────

    Mono<Void> saveAttachments(Collection<Attachment> attachments);

    Mono<Map<UUID, List<Attachment>>> attachmentsOf(Collection<UUID> messageIds);

    /** Adds the reaction, or removes it when the user already made it. Returns true when it is now present. */
    Mono<Boolean> toggleReaction(UUID messageId, UUID userId, String emoji);

    /** message id -> emoji -> how many people reacted. */
    Mono<Map<UUID, Map<String, Long>>> reactionCounts(Collection<UUID> messageIds);

    // ── participants, blocks ────────────────────────────────────────────

    Mono<Boolean> isParticipant(UUID conversationId, UUID userId);

    Mono<Void> setMuted(UUID conversationId, UUID userId, boolean muted);

    Mono<Void> setArchived(UUID conversationId, UUID userId, boolean archived);

    /** Everybody who takes part in the conversation. */
    Flux<ParticipantRef> participants(UUID conversationId);

    /** The participants of the conversation who muted it. */
    Mono<Set<UUID>> mutedBy(UUID conversationId);

    Mono<Void> block(UUID blocker, UUID blocked);

    Mono<Void> unblock(UUID blocker, UUID blocked);

    /** Whether any of {@code others} has blocked {@code sender}. */
    Mono<Boolean> blockedByAny(UUID sender, Collection<UUID> others);

    Flux<UUID> blockedBy(UUID blocker);

    // ── reports ─────────────────────────────────────────────────────────

    Mono<MessageReport> saveReport(MessageReport report);

    Mono<Optional<MessageReport>> findReport(UUID reportId);

    Mono<Boolean> resolveReport(UUID reportId, String status, UUID by, String resolution, Instant at);

    /** Messages of the conversation that have at least one open report. */
    Mono<List<UUID>> reportedMessages(UUID conversationId);
}
