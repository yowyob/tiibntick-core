package com.yowyob.tiibntick.core.chat.adapter;

import com.yowyob.tiibntick.common.admin.AdminPage;
import com.yowyob.tiibntick.core.chat.adapter.out.noop.NoOpChatAuthorDirectory;
import com.yowyob.tiibntick.core.chat.adapter.out.noop.NoOpChatContentFilter;
import com.yowyob.tiibntick.core.chat.adapter.out.noop.NoOpChatNotifier;
import com.yowyob.tiibntick.core.chat.adapter.out.noop.NoOpChatProvider;
import com.yowyob.tiibntick.core.chat.adapter.out.persistence.ChatAdminQueryAdapter;
import com.yowyob.tiibntick.core.chat.adapter.out.persistence.ChatR2dbcStore;
import com.yowyob.tiibntick.core.chat.application.port.in.ChatUseCase.AttachmentInput;
import com.yowyob.tiibntick.core.chat.application.port.in.ChatUseCase.NewMessage;
import com.yowyob.tiibntick.core.chat.application.service.ChatHub;
import com.yowyob.tiibntick.core.chat.application.service.ChatMessageView;
import com.yowyob.tiibntick.core.chat.application.service.ChatModerationService;
import com.yowyob.tiibntick.core.chat.application.service.ChatPolicyRegistry;
import com.yowyob.tiibntick.core.chat.application.service.ChatProperties;
import com.yowyob.tiibntick.core.chat.application.service.ChatService;
import com.yowyob.tiibntick.core.chat.application.service.ChatViews;
import com.yowyob.tiibntick.core.chat.domain.model.Message;
import com.yowyob.tiibntick.core.chat.support.NegotiationLikePolicy;
import io.r2dbc.postgresql.PostgresqlConnectionConfiguration;
import io.r2dbc.postgresql.PostgresqlConnectionFactory;
import liquibase.Contexts;
import liquibase.LabelExpression;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.database.jvm.JdbcConnection;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Real Postgres, real module changelog: the whole chat (messages, files, reactions, pins, blocks, archive, reports,
 * moderation, admin lists) runs through the actual SQL of {@link ChatR2dbcStore} and {@link ChatAdminQueryAdapter}.
 */
@Testcontainers
@Tag("integration")
class ChatPostgresIntegrationTest {

    private static final String T = NegotiationLikePolicy.TYPE;

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("tnt_chat_test").withUsername("tnt_test").withPassword("tnt_test_secret");

    static DatabaseClient db;
    static ChatService chat;
    static ChatModerationService moderation;
    static ChatAdminQueryAdapter admin;
    static ChatR2dbcStore store;

    final UUID courierA = UUID.randomUUID();
    final UUID courierB = UUID.randomUUID();
    final NegotiationLikePolicy policy = new NegotiationLikePolicy(courierA, courierB);
    final UUID adminId = UUID.randomUUID();

    @BeforeAll
    static void migrate() throws Exception {
        try (Connection conn = DriverManager.getConnection(
                POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())) {
            Database database = DatabaseFactory.getInstance().findCorrectDatabaseImplementation(new JdbcConnection(conn));
            Liquibase lb = new Liquibase("db/changelog/tnt-chat-master.yaml", new ClassLoaderResourceAccessor(), database);
            lb.update(new Contexts(), new LabelExpression());
            lb.update(new Contexts(), new LabelExpression()); // idempotent re-run
        }
        db = DatabaseClient.create(new PostgresqlConnectionFactory(PostgresqlConnectionConfiguration.builder()
                .host(POSTGRES.getHost()).port(POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT))
                .database(POSTGRES.getDatabaseName()).username(POSTGRES.getUsername())
                .password(POSTGRES.getPassword()).build()));
        store = new ChatR2dbcStore(db);
        admin = new ChatAdminQueryAdapter(db);
    }

    private ChatService chatFor(NegotiationLikePolicy p) {
        ChatViews views = new ChatViews(new NoOpChatAuthorDirectory(), store);
        ChatHub hub = new ChatHub();
        moderation = new ChatModerationService(store, hub, views, new NoOpChatProvider());
        List<com.yowyob.tiibntick.common.audit.IAdminActionRecorder.AdminAction> journal = new ArrayList<>();
        moderation.setJournal(a -> {
            journal.add(a);
            return reactor.core.publisher.Mono.empty();
        });
        return new ChatService(store, new ChatPolicyRegistry(List.of(p)), hub, views, new NoOpChatNotifier(),
                new NoOpChatProvider(), new NoOpChatContentFilter(), new ChatProperties());
    }

    @Test
    @DisplayName("a code message is stored as CODE (migration 002), read back sealed to its participants, masked in the history")
    void codeMessagesSurviveARealDatabase() {
        ChatService c = chatFor(policy);
        UUID owner = policy.owner;

        ChatMessageView code = c.postCode(T, policy.contextId, owner, courierA, "v1:sealed-by-the-product").block();
        c.post(T, policy.contextId, courierA, null, "reçu").block();

        assertThat(code.kind()).isEqualTo("CODE");
        assertThat(c.sealedCode(code.id(), courierA).block().token()).isEqualTo("v1:sealed-by-the-product");
        assertThat(c.sealedCodes(T, policy.contextId, courierA, null).collectList().block()).hasSize(1);
        assertThat(c.list(T, policy.contextId, owner, courierA).map(ChatMessageView::content).collectList().block())
                .containsExactly("[code]", "reçu");
        assertThat(c.threads(T, policy.contextId, owner).filter(t -> t.key().equals(courierA)).collectList().block())
                .singleElement().satisfies(t -> assertThat(t.lastMessage().content()).isEqualTo("reçu"));
    }

    @Test
    @DisplayName("a structured system message (migration 003) keeps its code and params through a real database; a plain one has none")
    void structuredSystemMessagesSurviveARealDatabase() {
        ChatService c = chatFor(policy);

        c.postSystem(T, policy.contextId, courierA, "CODE_SENT", Map.of("kind", "DELIVERY"),
                "Code de livraison transmis par la plateforme.").block();
        c.postSystem(T, policy.contextId, courierA, "Offre acceptée").block();

        List<ChatMessageView> history = c.list(T, policy.contextId, courierA, null).collectList().block();
        assertThat(history).hasSize(2);
        assertThat(history.get(0).content()).isEqualTo("Code de livraison transmis par la plateforme.");
        assertThat(history.get(0).systemCode()).isEqualTo("CODE_SENT");
        assertThat(history.get(0).systemParams()).containsExactly(Map.entry("kind", "DELIVERY"));
        assertThat(history.get(1).systemCode()).isNull();
        assertThat(history.get(1).systemParams()).isEmpty();
    }

    @Test
    @DisplayName("messages, files, replies, reactions, pins, edits, read receipts and removal survive a real database")
    void conversationLifecycle() {
        ChatService c = chatFor(policy);
        UUID owner = policy.owner;
        ChatMessageView hello = c.post(T, policy.contextId, owner, courierA, "Bonjour %_ test").block();
        ChatMessageView withFile = c.post(T, policy.contextId, courierA, null, new NewMessage("voici la photo", hello.id(),
                List.of(new AttachmentInput("minio://chat/colis.jpg", "colis.jpg", "image/jpeg", 2048)))).block();
        assertThat(withFile.replyToId()).isEqualTo(hello.id());
        assertThat(withFile.attachments()).singleElement().satisfies(a -> assertThat(a.fileName()).isEqualTo("colis.jpg"));

        // reactions and pins
        assertThat(c.react(hello.id(), courierA, "👍").block()).isTrue();
        assertThat(c.react(hello.id(), owner, "👍").block()).isTrue();
        assertThat(c.react(hello.id(), owner, "👍").block()).isFalse();
        c.pin(withFile.id(), owner, true).block();
        assertThat(c.pinned(T, policy.contextId, courierA, null).map(ChatMessageView::id).collectList().block())
                .containsExactly(withFile.id());

        // edit
        assertThat(c.edit(hello.id(), owner, "Bonjour tout le monde").block().editedAt()).isNotNull();

        // history, search (wildcards are plain characters), paging
        List<ChatMessageView> all = c.list(T, policy.contextId, owner, courierA).collectList().block();
        assertThat(all).extracting(ChatMessageView::content).containsExactly("Bonjour tout le monde", "voici la photo");
        assertThat(all.get(0).reactions()).containsEntry("👍", 1L);
        assertThat(c.page(T, policy.contextId, owner, courierA, null, 1, null).map(ChatMessageView::content)
                .collectList().block()).containsExactly("voici la photo");
        assertThat(c.page(T, policy.contextId, owner, courierA, null, 10, "PHOTO").count().block()).isEqualTo(1L);
        assertThat(c.page(T, policy.contextId, owner, courierA, null, 10, "%").count().block()).isZero();
        assertThat(c.page(T, policy.contextId, owner, courierA, all.get(1).createdAt(), 10, null).count().block())
                .isEqualTo(1L);

        // read receipts, unread, badge, inbox
        assertThat(c.threads(T, policy.contextId, owner).filter(t -> t.key().equals(courierA)).blockFirst().unread())
                .isEqualTo(1L);
        assertThat(c.totalUnread(owner).block()).isEqualTo(1L);
        assertThat(c.markRead(T, policy.contextId, owner, courierA).block()).isEqualTo(1L);
        assertThat(c.markRead(T, policy.contextId, owner, courierA).block()).isZero();
        assertThat(c.totalUnread(owner).block()).isZero();
        assertThat(c.inbox(owner, null, 0, 10).collectList().block()).singleElement()
                .satisfies(i -> assertThat(i.lastMessage().content()).isEqualTo("voici la photo"));

        // remove own: the row stays, the text goes, files are hidden
        c.deleteOwn(withFile.id(), courierA).block();
        ChatMessageView gone = c.list(T, policy.contextId, owner, courierA).collectList().block().get(1);
        assertThat(gone.removed()).isTrue();
        assertThat(gone.content()).isEqualTo(Message.REMOVED_TEXT);
        assertThat(gone.attachments()).isEmpty();
        assertThat(c.pinned(T, policy.contextId, courierA, null).collectList().block()).isEmpty();
    }

    @Test
    @DisplayName("mute, archive and block are kept per user and honoured by the queries")
    void preferencesAndBlocks() {
        NegotiationLikePolicy p = new NegotiationLikePolicy(courierA, courierB);
        ChatService c = chatFor(p);
        c.post(T, p.contextId, courierA, null, "bonjour").block();
        c.setMuted(T, p.contextId, p.owner, courierA, true).block();
        var conversation = store.find(T, p.contextId, courierA).block();
        assertThat(store.mutedBy(conversation.id()).block()).containsExactly(p.owner);
        c.setArchived(T, p.contextId, p.owner, courierA, true).block();
        assertThat(c.inboxCount(p.owner, false).block()).isZero();
        assertThat(c.inboxCount(p.owner, true).block()).isEqualTo(1L);
        assertThat(c.inboxCount(courierA, false).block()).isEqualTo(1L);

        c.block(p.owner, courierA).block();
        assertThat(c.blocked(p.owner).collectList().block()).containsExactly(courierA);
        assertThat(store.blockedByAny(courierA, List.of(p.owner)).block()).isTrue();
        assertThat(store.blockedByAny(p.owner, List.of(courierA)).block()).isFalse();
        c.unblock(p.owner, courierA).block();
        assertThat(store.blockedByAny(courierA, List.of(p.owner)).block()).isFalse();
    }

    @Test
    @DisplayName("moderation and admin lists run on real data: reports, close/reopen, filters, search, totals, stats")
    void moderationAndAdminLists() {
        NegotiationLikePolicy p = new NegotiationLikePolicy(courierA, courierB);
        ChatService c = chatFor(p);
        ChatMessageView bad = c.post(T, p.contextId, courierA, null, "insulte").block();
        c.post(T, p.contextId, p.owner, courierB, "autre fil").block();
        c.report(bad.id(), p.owner, "injurieux").block();

        AdminPage reports = admin.reports("open", null, "injur", 0, 20).block();
        assertThat(reports.total()).isEqualTo(1L);
        assertThat(reports.items()).singleElement().satisfies(r -> {
            assertThat(r).containsEntry("message_id", bad.id()).containsEntry("reason", "injurieux");
            assertThat(r).containsKey("message_sender_id");
        });
        assertThat(admin.reports(null, null, "no such", 0, 20).block().total()).isZero();

        AdminPage conversations = admin.conversations("OPEN", T, p.contextId, null, null, 0, 20).block();
        assertThat(conversations.total()).isEqualTo(2L);
        assertThat(conversations.items()).allSatisfy(row -> assertThat(row).containsKeys("id", "message_count",
                "open_reports", "last_message_at"));
        assertThat(admin.conversations(null, null, null, courierB, null, 0, 20).block().items()).hasSize(1);
        assertThat(admin.conversations(null, null, null, null, courierA.toString().substring(0, 8), 0, 20).block()
                .total()).isGreaterThanOrEqualTo(1L);

        UUID conversationId = (UUID) conversations.items().stream()
                .filter(r -> Long.valueOf(1L).equals(r.get("open_reports"))).findFirst().orElseThrow().get("id");
        moderation.close(conversationId, adminId, "litige").block();
        assertThat(admin.conversations("CLOSED", null, p.contextId, null, null, 0, 20).block().total()).isEqualTo(1L);
        moderation.reopen(conversationId, adminId, "reprise").block();

        UUID reportId = (UUID) reports.items().get(0).get("id");
        assertThat(moderation.resolveReport(reportId, adminId, "fondé", true).block()).containsEntry("status", "RESOLVED");
        assertThat(store.findMessage(bad.id()).block().content()).isEqualTo(Message.REMOVED_TEXT);
        assertThat(admin.reports("OPEN", null, null, 0, 20).block().items()).isEmpty();

        Map<String, Object> stats = admin.stats().block();
        assertThat(stats).containsKeys("conversations", "messages", "removed_messages", "open_reports");
        assertThat((Long) stats.get("removed_messages")).isGreaterThanOrEqualTo(1L);
    }
}
