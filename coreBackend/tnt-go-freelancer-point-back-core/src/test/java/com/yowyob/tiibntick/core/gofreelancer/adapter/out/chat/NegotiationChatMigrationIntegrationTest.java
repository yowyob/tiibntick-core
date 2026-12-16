package com.yowyob.tiibntick.core.gofreelancer.adapter.out.chat;

import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Real Postgres: the legacy negotiation messages are copied into the chat tables with their ids, roles, read marks and
 * removal, participants included, and running the migration again changes nothing.
 */
@Testcontainers
@Tag("integration")
class NegotiationChatMigrationIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("tnt_chat_migration").withUsername("tnt_test").withPassword("tnt_test_secret");

    private static String resource(String path) throws Exception {
        try (var in = NegotiationChatMigrationIntegrationTest.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static long count(Connection c, String sql) throws Exception {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getLong(1);
        }
    }

    private static void legacy(Connection c, UUID id, UUID announcement, UUID thread, UUID sender, String role,
                               String content, String createdAt, String readAt) throws Exception {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO gofp_negotiation_messages (id, announcement_id, "
                + "thread_user_id, sender_user_id, sender_role, content, created_at, read_at) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?::timestamp, ?::timestamp)")) {
            ps.setObject(1, id);
            ps.setObject(2, announcement);
            ps.setObject(3, thread);
            ps.setObject(4, sender);
            ps.setString(5, role);
            ps.setString(6, content);
            ps.setString(7, createdAt);
            ps.setString(8, readAt);
            ps.executeUpdate();
        }
    }

    @Test
    @DisplayName("legacy messages are copied once, with their ids, and a second run copies nothing")
    void migrates() throws Exception {
        UUID announcement = UUID.randomUUID();
        UUID client = UUID.randomUUID();
        UUID courierA = UUID.randomUUID();
        UUID courierB = UUID.randomUUID();
        UUID m1 = UUID.randomUUID();
        UUID m2 = UUID.randomUUID();
        UUID m3 = UUID.randomUUID();
        UUID m4 = UUID.randomUUID();
        try (Connection conn = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(),
                POSTGRES.getPassword())) {
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(conn));
            new Liquibase("db/changelog/tnt-chat-master.yaml", new ClassLoaderResourceAccessor(), database)
                    .update(new Contexts(), new LabelExpression());
            conn.setAutoCommit(true);
            try (Statement st = conn.createStatement()) {
                st.execute(resource("db/changelog/20261112_create_negotiation_messages.sql"));
            }
            legacy(conn, m1, announcement, courierA, client, "CLIENT", "Bonjour", "2026-11-20 10:00:00", "2026-11-20 10:05:00");
            legacy(conn, m2, announcement, courierA, courierA, "FREELANCER", "Je passe à 15h", "2026-11-20 10:06:00", null);
            legacy(conn, m3, announcement, courierA, courierA, "FREELANCER", "[message removed by moderation]",
                    "2026-11-20 10:07:00", null);
            legacy(conn, m4, announcement, courierB, courierB, "FREELANCER", "Moi à 16h", "2026-11-20 11:00:00", null);

            String migration = resource("db/changelog/20261216_migrate_negotiation_messages_to_chat.sql");
            try (Statement st = conn.createStatement()) {
                st.execute(migration);
                st.execute(migration); // idempotent
            }

            assertThat(count(conn, "SELECT COUNT(*) FROM tnt_chat_conversations WHERE context_type = 'NEGOTIATION'"))
                    .isEqualTo(2L);
            assertThat(count(conn, "SELECT COUNT(*) FROM tnt_chat_messages")).isEqualTo(4L);
            // same ids, role, text; timestamps kept as UTC instants
            assertThat(count(conn, "SELECT COUNT(*) FROM tnt_chat_messages WHERE id = '" + m1 + "' AND content = 'Bonjour' "
                    + "AND sender_role = 'CLIENT' AND created_at = '2026-11-20T10:00:00Z' "
                    + "AND read_at = '2026-11-20T10:05:00Z'")).isEqualTo(1L);
            assertThat(count(conn, "SELECT COUNT(*) FROM tnt_chat_messages WHERE id = '" + m2 + "' AND read_at IS NULL"))
                    .isEqualTo(1L);
            // the moderated message stays removed
            assertThat(count(conn, "SELECT COUNT(*) FROM tnt_chat_messages WHERE id = '" + m3 + "' AND removed_at IS NOT NULL"))
                    .isEqualTo(1L);
            assertThat(count(conn, "SELECT COUNT(*) FROM tnt_chat_messages WHERE removed_at IS NOT NULL")).isEqualTo(1L);
            // thread of courier A: client + courier; thread of B: courier only (the client never wrote there)
            assertThat(count(conn, "SELECT COUNT(*) FROM tnt_chat_participants p JOIN tnt_chat_conversations c "
                    + "ON c.id = p.conversation_id WHERE c.thread_id = '" + courierA + "'")).isEqualTo(2L);
            assertThat(count(conn, "SELECT COUNT(*) FROM tnt_chat_participants p JOIN tnt_chat_conversations c "
                    + "ON c.id = p.conversation_id WHERE c.thread_id = '" + courierB + "'")).isEqualTo(1L);
            assertThat(count(conn, "SELECT COUNT(*) FROM tnt_chat_conversations WHERE thread_id = '" + courierA
                    + "' AND last_message_at = '2026-11-20T10:07:00Z'")).isEqualTo(1L);

            // a message written in the legacy table after the first run is picked up by the next run, once
            legacy(conn, UUID.randomUUID(), announcement, courierB, client, "CLIENT", "OK pour 16h", "2026-11-20 11:05:00", null);
            try (Statement st = conn.createStatement()) {
                st.execute(migration);
            }
            assertThat(count(conn, "SELECT COUNT(*) FROM tnt_chat_messages")).isEqualTo(5L);
            assertThat(count(conn, "SELECT COUNT(*) FROM tnt_chat_participants")).isEqualTo(4L);
            assertThat(count(conn, "SELECT COUNT(*) FROM gofp_negotiation_messages")).isEqualTo(5L); // legacy kept
        }
    }
}
