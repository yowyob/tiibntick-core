package com.yowyob.tiibntick.core.chat.adapter.out.persistence;

import com.yowyob.tiibntick.core.chat.application.port.out.ChatStore;
import com.yowyob.tiibntick.core.chat.domain.model.Attachment;
import com.yowyob.tiibntick.core.chat.domain.model.Conversation;
import com.yowyob.tiibntick.core.chat.domain.model.ConversationStatus;
import com.yowyob.tiibntick.core.chat.domain.model.Message;
import com.yowyob.tiibntick.core.chat.domain.model.MessageKind;
import com.yowyob.tiibntick.core.chat.domain.model.MessageReport;
import com.yowyob.tiibntick.core.chat.domain.model.ParticipantRef;
import io.r2dbc.spi.Row;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Postgres store of the chat: plain SQL over the module's own {@code tnt_chat_*} tables. No tenant column. */
public class ChatR2dbcStore implements ChatStore {

    private static final String CONVERSATION = "id, context_type, context_id, thread_id, status, created_at, closed_at, "
            + "last_message_at";
    private static final String MESSAGE = "id, conversation_id, sender_id, sender_role, content, created_at, read_at, "
            + "removed_at, kind, reply_to_id, edited_at, pinned_at, system_code, system_params";
    private static final String REPORT = "id, message_id, reporter_id, reason, status, created_at, resolved_at, "
            + "resolved_by, resolution";

    private final DatabaseClient db;

    public ChatR2dbcStore(DatabaseClient db) {
        this.db = db;
    }

    // ── conversations ───────────────────────────────────────────────────

    @Override
    public Mono<Conversation> findOrCreate(String contextType, UUID contextId, UUID threadId,
                                           Collection<ParticipantRef> participants) {
        return db.sql("INSERT INTO tnt_chat_conversations (id, context_type, context_id, thread_id) "
                        + "VALUES (:id, :ct, :cid, :tid) ON CONFLICT (context_type, context_id, thread_id) DO NOTHING")
                .bind("id", UUID.randomUUID()).bind("ct", contextType).bind("cid", contextId).bind("tid", threadId)
                .fetch().rowsUpdated()
                .then(find(contextType, contextId, threadId))
                .flatMap(conversation -> Flux.fromIterable(participants)
                        .concatMap(p -> db.sql("INSERT INTO tnt_chat_participants (conversation_id, user_id, role) "
                                        + "VALUES (:c, :u, :r) ON CONFLICT (conversation_id, user_id) DO NOTHING")
                                .bind("c", conversation.id()).bind("u", p.userId()).bind("r", p.role())
                                .fetch().rowsUpdated())
                        .then(Mono.just(conversation)));
    }

    @Override
    public Mono<Conversation> find(String contextType, UUID contextId, UUID threadId) {
        return db.sql("SELECT " + CONVERSATION + " FROM tnt_chat_conversations "
                        + "WHERE context_type = :ct AND context_id = :cid AND thread_id = :tid")
                .bind("ct", contextType).bind("cid", contextId).bind("tid", threadId)
                .map((row, md) -> conversation(row)).one();
    }

    @Override
    public Mono<Conversation> findById(UUID conversationId) {
        return db.sql("SELECT " + CONVERSATION + " FROM tnt_chat_conversations WHERE id = :id")
                .bind("id", conversationId).map((row, md) -> conversation(row)).one();
    }

    @Override
    public Mono<Boolean> setStatus(UUID conversationId, boolean open, Instant at) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("UPDATE tnt_chat_conversations SET status = :s, closed_at = :c "
                        + "WHERE id = :id").bind("s", open ? "OPEN" : "CLOSED").bind("id", conversationId);
        spec = open ? spec.bindNull("c", Instant.class) : spec.bind("c", at);
        return spec.fetch().rowsUpdated().map(n -> n > 0);
    }

    private static String archivedClause(Boolean archived) {
        return archived == null ? "" : archived ? " AND p.archived" : " AND NOT p.archived";
    }

    @Override
    public Flux<Conversation> inbox(UUID userId, Boolean archived, int page, int size) {
        int limit = Math.max(1, Math.min(size, 100));
        long offset = (long) Math.max(0, page) * limit;
        return db.sql("SELECT " + prefixed("c", CONVERSATION) + " FROM tnt_chat_conversations c "
                        + "JOIN tnt_chat_participants p ON p.conversation_id = c.id WHERE p.user_id = :u"
                        + archivedClause(archived)
                        + " ORDER BY COALESCE(c.last_message_at, c.created_at) DESC, c.id LIMIT " + limit
                        + " OFFSET " + offset)
                .bind("u", userId).map((row, md) -> conversation(row)).all();
    }

    @Override
    public Mono<Long> inboxCount(UUID userId, Boolean archived) {
        return db.sql("SELECT COUNT(*) AS n FROM tnt_chat_participants p WHERE p.user_id = :u"
                        + archivedClause(archived)).bind("u", userId)
                .map((row, md) -> ((Number) row.get("n")).longValue()).one();
    }

    @Override
    public Mono<Long> totalUnread(UUID userId) {
        return db.sql("SELECT COUNT(*) AS n FROM tnt_chat_messages m JOIN tnt_chat_participants p "
                        + "ON p.conversation_id = m.conversation_id AND p.user_id = :u "
                        + "WHERE m.sender_id <> :u AND m.read_at IS NULL AND m.removed_at IS NULL")
                .bind("u", userId).map((row, md) -> ((Number) row.get("n")).longValue()).one();
    }

    // ── messages ────────────────────────────────────────────────────────

    @Override
    public Mono<Message> saveMessage(Message m) {
        DatabaseClient.GenericExecuteSpec insert = db.sql("INSERT INTO tnt_chat_messages (id, conversation_id, "
                        + "sender_id, sender_role, kind, content, reply_to_id, created_at, system_code, system_params) "
                        + "VALUES (:id, :c, :s, :r, :k, :t, :reply, :at, :code, :params)")
                .bind("id", m.id()).bind("c", m.conversationId()).bind("s", m.senderId()).bind("r", m.senderRole())
                .bind("k", m.kind().name()).bind("t", m.content()).bind("at", m.createdAt());
        insert = m.replyToId() == null ? insert.bindNull("reply", UUID.class) : insert.bind("reply", m.replyToId());
        insert = m.systemCode() == null ? insert.bindNull("code", String.class) : insert.bind("code", m.systemCode());
        insert = m.systemParams().isEmpty() ? insert.bindNull("params", String.class)
                : insert.bind("params", paramsToJson(m.systemParams()));
        return insert.fetch().rowsUpdated()
                .then(db.sql("UPDATE tnt_chat_conversations SET last_message_at = :at WHERE id = :c")
                        .bind("at", m.createdAt()).bind("c", m.conversationId()).fetch().rowsUpdated())
                .thenReturn(m);
    }

    @Override
    public Mono<Message> findMessage(UUID messageId) {
        return db.sql("SELECT " + MESSAGE + " FROM tnt_chat_messages WHERE id = :id").bind("id", messageId)
                .map((row, md) -> message(row)).one();
    }

    @Override
    public Flux<Message> messages(UUID conversationId) {
        return db.sql("SELECT " + MESSAGE + " FROM tnt_chat_messages WHERE conversation_id = :c "
                        + "ORDER BY created_at, id")
                .bind("c", conversationId).map((row, md) -> message(row)).all();
    }

    @Override
    public Flux<Message> messagesPage(UUID conversationId, Instant before, int limit, String q) {
        StringBuilder sql = new StringBuilder("SELECT * FROM (SELECT " + MESSAGE
                + " FROM tnt_chat_messages WHERE conversation_id = :c");
        if (before != null) {
            sql.append(" AND created_at < :before");
        }
        boolean search = q != null && !q.isBlank();
        if (search) {
            sql.append(" AND lower(content) LIKE :q ESCAPE '\\'");
        }
        sql.append(" ORDER BY created_at DESC, id DESC LIMIT ").append(Math.max(1, limit))
                .append(") page ORDER BY created_at, id");
        DatabaseClient.GenericExecuteSpec spec = db.sql(sql.toString()).bind("c", conversationId);
        if (before != null) {
            spec = spec.bind("before", before);
        }
        if (search) {
            String escaped = q.strip().toLowerCase(java.util.Locale.ROOT).replace("\\", "\\\\")
                    .replace("%", "\\%").replace("_", "\\_");
            spec = spec.bind("q", "%" + escaped + "%");
        }
        return spec.map((row, md) -> message(row)).all();
    }

    @Override
    public Flux<Message> pinned(UUID conversationId) {
        return db.sql("SELECT " + MESSAGE + " FROM tnt_chat_messages WHERE conversation_id = :c "
                        + "AND pinned_at IS NOT NULL AND removed_at IS NULL ORDER BY pinned_at, id")
                .bind("c", conversationId).map((row, md) -> message(row)).all();
    }

    @Override
    public Mono<Long> countSentSince(UUID conversationId, UUID senderId, Instant since) {
        return db.sql("SELECT COUNT(*) AS n FROM tnt_chat_messages WHERE conversation_id = :c AND sender_id = :s "
                        + "AND created_at >= :since")
                .bind("c", conversationId).bind("s", senderId).bind("since", since)
                .map((row, md) -> ((Number) row.get("n")).longValue()).one();
    }

    @Override
    public Mono<Boolean> edit(UUID messageId, String content, Instant at) {
        return db.sql("UPDATE tnt_chat_messages SET content = :t, edited_at = :at WHERE id = :id "
                        + "AND removed_at IS NULL")
                .bind("t", content).bind("at", at).bind("id", messageId).fetch().rowsUpdated().map(n -> n > 0);
    }

    @Override
    public Mono<Boolean> setPinned(UUID messageId, UUID by, boolean pinned, Instant at) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("UPDATE tnt_chat_messages SET pinned_at = :at, "
                + "pinned_by = :by WHERE id = :id AND removed_at IS NULL").bind("id", messageId);
        spec = pinned ? spec.bind("at", at).bind("by", by)
                : spec.bindNull("at", Instant.class).bindNull("by", UUID.class);
        return spec.fetch().rowsUpdated().map(n -> n > 0);
    }

    // ── attachments, reactions ──────────────────────────────────────────

    @Override
    public Mono<Void> saveAttachments(Collection<Attachment> attachments) {
        return Flux.fromIterable(attachments).concatMap(a -> db.sql("INSERT INTO tnt_chat_attachments "
                                + "(id, message_id, file_ref, file_name, mime_type, size_bytes) "
                                + "VALUES (:id, :m, :ref, :name, :mime, :size)")
                        .bind("id", a.id()).bind("m", a.messageId()).bind("ref", a.fileRef())
                        .bind("name", a.fileName()).bind("mime", a.mimeType()).bind("size", a.sizeBytes())
                        .fetch().rowsUpdated()).then();
    }

    @Override
    public Mono<Map<UUID, List<Attachment>>> attachmentsOf(Collection<UUID> messageIds) {
        if (messageIds.isEmpty()) {
            return Mono.just(Map.of());
        }
        return db.sql("SELECT id, message_id, file_ref, file_name, mime_type, size_bytes FROM tnt_chat_attachments "
                        + "WHERE message_id IN (:ids) ORDER BY file_name, id")
                .bind("ids", messageIds)
                .map((row, md) -> new Attachment(row.get("id", UUID.class), row.get("message_id", UUID.class),
                        row.get("file_ref", String.class), row.get("file_name", String.class),
                        row.get("mime_type", String.class), ((Number) row.get("size_bytes")).longValue()))
                .all().collectList().map(list -> {
                    Map<UUID, List<Attachment>> byMessage = new HashMap<>();
                    list.forEach(a -> byMessage.computeIfAbsent(a.messageId(), k -> new java.util.ArrayList<>()).add(a));
                    return byMessage;
                });
    }

    @Override
    public Mono<Boolean> toggleReaction(UUID messageId, UUID userId, String emoji) {
        return db.sql("DELETE FROM tnt_chat_reactions WHERE message_id = :m AND user_id = :u AND emoji = :e")
                .bind("m", messageId).bind("u", userId).bind("e", emoji).fetch().rowsUpdated()
                .flatMap(deleted -> deleted > 0 ? Mono.just(false)
                        : db.sql("INSERT INTO tnt_chat_reactions (message_id, user_id, emoji) VALUES (:m, :u, :e) "
                                        + "ON CONFLICT DO NOTHING")
                                .bind("m", messageId).bind("u", userId).bind("e", emoji).fetch().rowsUpdated()
                                .thenReturn(true));
    }

    @Override
    public Mono<Map<UUID, Map<String, Long>>> reactionCounts(Collection<UUID> messageIds) {
        if (messageIds.isEmpty()) {
            return Mono.just(Map.of());
        }
        return db.sql("SELECT message_id, emoji, COUNT(*) AS n FROM tnt_chat_reactions WHERE message_id IN (:ids) "
                        + "GROUP BY message_id, emoji ORDER BY emoji")
                .bind("ids", messageIds)
                .map((row, md) -> new Object[]{row.get("message_id", UUID.class), row.get("emoji", String.class),
                        ((Number) row.get("n")).longValue()})
                .all().collectList().map(rows -> {
                    Map<UUID, Map<String, Long>> out = new HashMap<>();
                    rows.forEach(r -> out.computeIfAbsent((UUID) r[0], k -> new LinkedHashMap<>())
                            .put((String) r[1], (Long) r[2]));
                    return out;
                });
    }

    @Override
    public Mono<Message> lastMessage(UUID conversationId) {
        return db.sql("SELECT " + MESSAGE + " FROM tnt_chat_messages WHERE conversation_id = :c "
                        + "ORDER BY created_at DESC, id DESC LIMIT 1")
                .bind("c", conversationId).map((row, md) -> message(row)).one();
    }

    @Override
    public Mono<Long> markRead(UUID conversationId, UUID readerId, Instant at) {
        return db.sql("UPDATE tnt_chat_messages SET read_at = :at WHERE conversation_id = :c AND sender_id <> :r "
                        + "AND read_at IS NULL")
                .bind("at", at).bind("c", conversationId).bind("r", readerId).fetch().rowsUpdated()
                .flatMap(marked -> db.sql("UPDATE tnt_chat_participants SET last_read_at = :at "
                                + "WHERE conversation_id = :c AND user_id = :r")
                        .bind("at", at).bind("c", conversationId).bind("r", readerId).fetch().rowsUpdated()
                        .thenReturn(marked));
    }

    @Override
    public Mono<Long> unread(UUID conversationId, UUID readerId) {
        return db.sql("SELECT COUNT(*) AS n FROM tnt_chat_messages WHERE conversation_id = :c AND sender_id <> :r "
                        + "AND read_at IS NULL")
                .bind("c", conversationId).bind("r", readerId)
                .map((row, md) -> ((Number) row.get("n")).longValue()).one();
    }

    @Override
    public Mono<Boolean> markRemoved(UUID messageId, UUID by, Instant at) {
        return db.sql("UPDATE tnt_chat_messages SET content = :t, removed_at = :at, removed_by = :by "
                        + "WHERE id = :id AND removed_at IS NULL")
                .bind("t", Message.REMOVED_TEXT).bind("at", at).bind("by", by).bind("id", messageId)
                .fetch().rowsUpdated().map(n -> n > 0);
    }

    // ── participants ────────────────────────────────────────────────────

    @Override
    public Mono<Boolean> isParticipant(UUID conversationId, UUID userId) {
        return db.sql("SELECT 1 AS one FROM tnt_chat_participants WHERE conversation_id = :c AND user_id = :u")
                .bind("c", conversationId).bind("u", userId).map((row, md) -> true).one().defaultIfEmpty(false);
    }

    @Override
    public Mono<Void> setMuted(UUID conversationId, UUID userId, boolean muted) {
        return db.sql("UPDATE tnt_chat_participants SET muted = :m WHERE conversation_id = :c AND user_id = :u")
                .bind("m", muted).bind("c", conversationId).bind("u", userId).fetch().rowsUpdated().then();
    }

    @Override
    public Flux<ParticipantRef> participants(UUID conversationId) {
        return db.sql("SELECT user_id, role FROM tnt_chat_participants WHERE conversation_id = :c ORDER BY joined_at, user_id")
                .bind("c", conversationId)
                .map((row, md) -> new ParticipantRef(row.get("user_id", UUID.class), row.get("role", String.class)))
                .all();
    }

    @Override
    public Mono<Void> setArchived(UUID conversationId, UUID userId, boolean archived) {
        return db.sql("UPDATE tnt_chat_participants SET archived = :a WHERE conversation_id = :c AND user_id = :u")
                .bind("a", archived).bind("c", conversationId).bind("u", userId).fetch().rowsUpdated().then();
    }

    @Override
    public Mono<Void> block(UUID blocker, UUID blocked) {
        return db.sql("INSERT INTO tnt_chat_blocks (blocker_id, blocked_id) VALUES (:a, :b) ON CONFLICT DO NOTHING")
                .bind("a", blocker).bind("b", blocked).fetch().rowsUpdated().then();
    }

    @Override
    public Mono<Void> unblock(UUID blocker, UUID blocked) {
        return db.sql("DELETE FROM tnt_chat_blocks WHERE blocker_id = :a AND blocked_id = :b")
                .bind("a", blocker).bind("b", blocked).fetch().rowsUpdated().then();
    }

    @Override
    public Mono<Boolean> blockedByAny(UUID sender, Collection<UUID> others) {
        if (others.isEmpty()) {
            return Mono.just(false);
        }
        return db.sql("SELECT 1 AS one FROM tnt_chat_blocks WHERE blocked_id = :s AND blocker_id IN (:others) LIMIT 1")
                .bind("s", sender).bind("others", others).map((row, md) -> true).one().defaultIfEmpty(false);
    }

    @Override
    public Flux<UUID> blockedBy(UUID blocker) {
        return db.sql("SELECT blocked_id FROM tnt_chat_blocks WHERE blocker_id = :a ORDER BY created_at, blocked_id")
                .bind("a", blocker).map((row, md) -> row.get("blocked_id", UUID.class)).all();
    }

    @Override
    public Mono<Set<UUID>> mutedBy(UUID conversationId) {
        return db.sql("SELECT user_id FROM tnt_chat_participants WHERE conversation_id = :c AND muted")
                .bind("c", conversationId).map((row, md) -> row.get("user_id", UUID.class)).all()
                .collect(java.util.stream.Collectors.toSet());
    }

    // ── reports ─────────────────────────────────────────────────────────

    @Override
    public Mono<MessageReport> saveReport(MessageReport r) {
        return db.sql("INSERT INTO tnt_chat_reports (id, message_id, reporter_id, reason, status, created_at) "
                        + "VALUES (:id, :m, :rep, :reason, :s, :at)")
                .bind("id", r.id()).bind("m", r.messageId()).bind("rep", r.reporterId()).bind("reason", r.reason())
                .bind("s", r.status()).bind("at", r.createdAt()).fetch().rowsUpdated().thenReturn(r);
    }

    @Override
    public Mono<Optional<MessageReport>> findReport(UUID reportId) {
        return db.sql("SELECT " + REPORT + " FROM tnt_chat_reports WHERE id = :id").bind("id", reportId)
                .map((row, md) -> report(row)).one().map(Optional::of).defaultIfEmpty(Optional.empty());
    }

    @Override
    public Mono<Boolean> resolveReport(UUID reportId, String status, UUID by, String resolution, Instant at) {
        return db.sql("UPDATE tnt_chat_reports SET status = :s, resolved_by = :by, resolution = :res, "
                        + "resolved_at = :at WHERE id = :id AND status = 'OPEN'")
                .bind("s", status).bind("by", by).bind("res", resolution).bind("at", at).bind("id", reportId)
                .fetch().rowsUpdated().map(n -> n > 0);
    }

    @Override
    public Mono<List<UUID>> reportedMessages(UUID conversationId) {
        return db.sql("SELECT DISTINCT r.message_id FROM tnt_chat_reports r JOIN tnt_chat_messages m "
                        + "ON m.id = r.message_id WHERE m.conversation_id = :c AND r.status = 'OPEN'")
                .bind("c", conversationId).map((row, md) -> row.get("message_id", UUID.class)).all().collectList();
    }

    // ── mapping ─────────────────────────────────────────────────────────

    private static String prefixed(String alias, String columns) {
        StringBuilder out = new StringBuilder();
        for (String c : columns.split(",\\s*")) {
            out.append(out.isEmpty() ? "" : ", ").append(alias).append('.').append(c.trim());
        }
        return out.toString();
    }

    private static Conversation conversation(Row r) {
        return new Conversation(r.get("id", UUID.class), r.get("context_type", String.class),
                r.get("context_id", UUID.class), r.get("thread_id", UUID.class),
                ConversationStatus.valueOf(r.get("status", String.class)), r.get("created_at", Instant.class),
                r.get("closed_at", Instant.class), r.get("last_message_at", Instant.class));
    }

    private static Message message(Row r) {
        return new Message(r.get("id", UUID.class), r.get("conversation_id", UUID.class),
                r.get("sender_id", UUID.class), r.get("sender_role", String.class), r.get("content", String.class),
                r.get("created_at", Instant.class), r.get("read_at", Instant.class),
                r.get("removed_at", Instant.class), MessageKind.valueOf(r.get("kind", String.class)),
                r.get("reply_to_id", UUID.class), r.get("edited_at", Instant.class),
                r.get("pinned_at", Instant.class), r.get("system_code", String.class),
                paramsFromJson(r.get("system_params", String.class)));
    }

    private static final com.fasterxml.jackson.databind.ObjectMapper JSON = new com.fasterxml.jackson.databind.ObjectMapper();

    private static String paramsToJson(java.util.Map<String, String> params) {
        try {
            return JSON.writeValueAsString(params);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new IllegalStateException("system params cannot be written", e);
        }
    }

    private static java.util.Map<String, String> paramsFromJson(String json) {
        if (json == null || json.isBlank()) {
            return java.util.Map.of();
        }
        try {
            return JSON.readValue(json, new com.fasterxml.jackson.core.type.TypeReference<java.util.Map<String, String>>() { });
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            return java.util.Map.of();
        }
    }

    private static MessageReport report(Row r) {
        return new MessageReport(r.get("id", UUID.class), r.get("message_id", UUID.class),
                r.get("reporter_id", UUID.class), r.get("reason", String.class), r.get("status", String.class),
                r.get("created_at", Instant.class), r.get("resolved_at", Instant.class),
                r.get("resolved_by", UUID.class), r.get("resolution", String.class));
    }
}
