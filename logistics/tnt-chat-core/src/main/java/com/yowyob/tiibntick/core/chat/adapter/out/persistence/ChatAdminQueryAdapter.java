package com.yowyob.tiibntick.core.chat.adapter.out.persistence;

import com.yowyob.tiibntick.common.admin.AdminListQuery;
import com.yowyob.tiibntick.common.admin.AdminPage;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatAdminQueryPort;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/** The administrators' lists of the chat: every context, filters, free-text search, total behind the filters. */
public class ChatAdminQueryAdapter implements ChatAdminQueryPort {

    private final DatabaseClient db;

    public ChatAdminQueryAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<AdminPage> conversations(String status, String contextType, UUID contextId, UUID userId, String q,
                                         int page, int size) {
        return AdminListQuery.of("c.id, c.context_type, c.context_id, c.thread_id, c.status, c.created_at, "
                                + "c.last_message_at, "
                                + "(SELECT COUNT(*) FROM tnt_chat_messages m WHERE m.conversation_id = c.id) "
                                + "AS message_count, "
                                + "(SELECT COUNT(*) FROM tnt_chat_reports r JOIN tnt_chat_messages m "
                                + "ON m.id = r.message_id WHERE m.conversation_id = c.id AND r.status = 'OPEN') "
                                + "AS open_reports",
                        "tnt_chat_conversations c",
                        List.of("id", "context_type", "context_id", "thread_id", "status", "created_at",
                                "last_message_at", "message_count", "open_reports"),
                        "COALESCE(c.last_message_at, c.created_at) DESC, c.id")
                .eq("c.status", "status", upper(status)).eq("c.context_type", "context_type", upper(contextType))
                .eq("c.context_id", "context_id", contextId)
                .raw("EXISTS (SELECT 1 FROM tnt_chat_participants p WHERE p.conversation_id = c.id "
                        + "AND p.user_id = :user_id)", "user_id", userId)
                .search(q, "c.context_id::text", "c.thread_id::text", "c.context_type",
                        "COALESCE((SELECT string_agg(p.user_id::text, ' ') FROM tnt_chat_participants p "
                                + "WHERE p.conversation_id = c.id), '')")
                .execute(db, page, size);
    }

    @Override
    public Mono<AdminPage> reports(String status, UUID reporterId, String q, int page, int size) {
        return AdminListQuery.of("r.id, r.message_id, m.conversation_id, m.sender_id AS message_sender_id, "
                                + "r.reporter_id, r.reason, r.status, r.created_at, r.resolved_at, r.resolved_by, "
                                + "r.resolution",
                        "tnt_chat_reports r JOIN tnt_chat_messages m ON m.id = r.message_id",
                        List.of("id", "message_id", "conversation_id", "message_sender_id", "reporter_id", "reason",
                                "status", "created_at", "resolved_at", "resolved_by", "resolution"),
                        "(r.status <> 'OPEN'), r.created_at DESC, r.id")
                .eq("r.status", "status", upper(status)).eq("r.reporter_id", "reporter_id", reporterId)
                .search(q, "r.reason", "r.message_id::text")
                .execute(db, page, size);
    }

    @Override
    public Mono<java.util.Map<String, Object>> stats() {
        return db.sql("SELECT "
                        + "(SELECT COUNT(*) FROM tnt_chat_conversations) AS conversations, "
                        + "(SELECT COUNT(*) FROM tnt_chat_conversations WHERE status = 'OPEN') AS open_conversations, "
                        + "(SELECT COUNT(*) FROM tnt_chat_conversations WHERE status = 'CLOSED') AS closed_conversations, "
                        + "(SELECT COUNT(*) FROM tnt_chat_messages) AS messages, "
                        + "(SELECT COUNT(*) FROM tnt_chat_messages WHERE created_at >= now() - interval '24 hours') "
                        + "AS messages_last_24h, "
                        + "(SELECT COUNT(*) FROM tnt_chat_messages WHERE removed_at IS NOT NULL) AS removed_messages, "
                        + "(SELECT COUNT(*) FROM tnt_chat_reports WHERE status = 'OPEN') AS open_reports")
                .map((row, md) -> {
                    java.util.Map<String, Object> out = new java.util.LinkedHashMap<>();
                    for (String k : List.of("conversations", "open_conversations", "closed_conversations", "messages",
                            "messages_last_24h", "removed_messages", "open_reports")) {
                        out.put(k, ((Number) row.get(k)).longValue());
                    }
                    return out;
                }).one();
    }

    private static String upper(String s) {
        return s == null || s.isBlank() ? null : s.trim().toUpperCase(Locale.ROOT);
    }
}
