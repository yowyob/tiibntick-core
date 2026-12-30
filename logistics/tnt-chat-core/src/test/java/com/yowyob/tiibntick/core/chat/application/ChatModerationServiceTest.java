package com.yowyob.tiibntick.core.chat.application;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.chat.adapter.out.noop.NoOpChatAuthorDirectory;
import com.yowyob.tiibntick.core.chat.adapter.out.noop.NoOpChatNotifier;
import com.yowyob.tiibntick.core.chat.adapter.out.noop.NoOpChatProvider;
import com.yowyob.tiibntick.core.chat.application.service.ChatEvent;
import com.yowyob.tiibntick.core.chat.application.service.ChatHub;
import com.yowyob.tiibntick.core.chat.application.service.ChatMessageView;
import com.yowyob.tiibntick.core.chat.application.service.ChatModerationService;
import com.yowyob.tiibntick.core.chat.application.service.ChatPolicyRegistry;
import com.yowyob.tiibntick.core.chat.application.service.ChatService;
import com.yowyob.tiibntick.core.chat.application.service.ChatViews;
import com.yowyob.tiibntick.core.chat.domain.model.Conversation;
import com.yowyob.tiibntick.core.chat.domain.model.Message;
import com.yowyob.tiibntick.core.chat.domain.model.MessageReport;
import com.yowyob.tiibntick.core.chat.support.InMemoryChatStore;
import com.yowyob.tiibntick.core.chat.support.NegotiationLikePolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Chat moderation: reasoned, journaled, evidence kept in the journal")
class ChatModerationServiceTest {

    private static final String T = NegotiationLikePolicy.TYPE;

    private final UUID courier = UUID.randomUUID();
    private final NegotiationLikePolicy policy = new NegotiationLikePolicy(courier);
    private final UUID admin = UUID.randomUUID();
    private final List<IAdminActionRecorder.AdminAction> journal = new ArrayList<>();

    private InMemoryChatStore store;
    private ChatHub hub;
    private ChatService chat;
    private ChatModerationService moderation;

    @BeforeEach
    void setUp() {
        store = new InMemoryChatStore();
        hub = new ChatHub();
        ChatViews views = new ChatViews(new NoOpChatAuthorDirectory(), store);
        chat = new ChatService(store, new ChatPolicyRegistry(List.of(policy)), hub, views, new NoOpChatNotifier(),
                new NoOpChatProvider(), new com.yowyob.tiibntick.core.chat.adapter.out.noop.NoOpChatContentFilter(),
                new com.yowyob.tiibntick.core.chat.application.service.ChatProperties());
        moderation = new ChatModerationService(store, hub, views, new NoOpChatProvider());
        moderation.setJournal(a -> {
            journal.add(a);
            return Mono.empty();
        });
    }

    private static void status(Throwable e, HttpStatus expected) {
        assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(expected);
    }

    @Test
    @DisplayName("reading a thread needs a reason and is journaled with the number of messages seen")
    void readThread() {
        chat.post(T, policy.contextId, courier, null, "premier").block();
        chat.post(T, policy.contextId, policy.owner, courier, "second").block();

        StepVerifier.create(moderation.readThread(T, policy.contextId, courier, admin, " "))
                .expectErrorSatisfies(e -> status(e, HttpStatus.BAD_REQUEST)).verify();
        assertThat(journal).isEmpty();

        StepVerifier.create(moderation.readThread(T, policy.contextId, courier, admin, "plainte n°12"))
                .assertNext(rows -> {
                    assertThat(rows).hasSize(2);
                    assertThat(rows.get(0)).containsKeys("id", "senderUserId", "senderRole", "content", "createdAt",
                            "readAt");
                }).verifyComplete();
        assertThat(journal).singleElement().satisfies(a -> {
            assertThat(a.action()).isEqualTo("CHAT_READ");
            assertThat(a.objectType()).isEqualTo("CHAT");
            assertThat(a.objectId()).isEqualTo(policy.contextId + ":" + courier);
            assertThat(a.details()).containsEntry("messages", 2);
            assertThat(a.actorUserId()).isEqualTo(admin);
        });
    }

    @Test
    @DisplayName("a thread nobody started reads as empty, and the read is still journaled")
    void emptyThread() {
        StepVerifier.create(moderation.readThread(T, policy.contextId, courier, admin, "vérification"))
                .assertNext(rows -> assertThat(rows).isEmpty()).verifyComplete();
        assertThat(journal).hasSize(1);
    }

    @Test
    @DisplayName("an administrator never sees a code message: reading shows a mask, removal journals the mask, not the sealed token")
    void codeMessagesStayMaskedForAdministrators() {
        ChatMessageView code = chat.postCode(T, policy.contextId, policy.owner, courier, "v1:sealed-token-of-a-code").block();

        StepVerifier.create(moderation.readThread(T, policy.contextId, courier, admin, "plainte n°13"))
                .assertNext(rows -> assertThat(rows).singleElement().satisfies(r -> {
                    assertThat(r).containsEntry("kind", "CODE").containsEntry("content", Message.CODE_MASK);
                    assertThat(r.toString()).doesNotContain("sealed-token");
                })).verifyComplete();
        StepVerifier.create(moderation.removeMessage(code.id(), admin, "abus")).expectNextCount(1).verifyComplete();

        assertThat(journal).last().satisfies(a -> assertThat(a.details().toString()).doesNotContain("sealed-token")
                .contains(Message.CODE_MASK));
    }

    @Test
    @DisplayName("removing a message keeps the row, replaces the text, and journals the original as evidence")
    void removeMessage() {
        ChatMessageView m = chat.post(T, policy.contextId, courier, null, "insulte grave").block();
        List<ChatEvent> live = new ArrayList<>();
        hub.subscribe(T, policy.contextId, courier).subscribe(live::add);

        StepVerifier.create(moderation.removeMessage(m.id(), admin, "")).expectErrorSatisfies(e ->
                status(e, HttpStatus.BAD_REQUEST)).verify();
        StepVerifier.create(moderation.removeMessage(m.id(), admin, "injure")).assertNext(r ->
                assertThat(r).containsEntry("removed", true)).verifyComplete();

        Message after = store.messages.get(m.id());
        assertThat(after.content()).isEqualTo(Message.REMOVED_TEXT);
        assertThat(after.senderId()).isEqualTo(courier);
        assertThat(journal).singleElement().satisfies(a -> {
            assertThat(a.action()).isEqualTo("CHAT_MESSAGE_REMOVE");
            assertThat(a.details()).containsEntry("originalContent", "insulte grave");
        });
        assertThat(live).singleElement().satisfies(e -> {
            assertThat(e.type()).isEqualTo("removed");
            assertThat(e.message().removed()).isTrue();
        });
        StepVerifier.create(moderation.removeMessage(m.id(), admin, "encore")).expectErrorSatisfies(e ->
                status(e, HttpStatus.CONFLICT)).verify();
        StepVerifier.create(moderation.removeMessage(UUID.randomUUID(), admin, "x")).expectErrorSatisfies(e ->
                status(e, HttpStatus.NOT_FOUND)).verify();
    }

    @Test
    @DisplayName("closing stops new messages and tells the conversation; reopening restores them")
    void closeAndReopen() {
        chat.post(T, policy.contextId, courier, null, "avant").block();
        Conversation c = store.conversations.values().iterator().next();
        List<ChatEvent> live = new ArrayList<>();
        hub.subscribe(T, policy.contextId, courier).subscribe(live::add);

        StepVerifier.create(moderation.close(c.id(), admin, "litige clos")).assertNext(r ->
                assertThat(r).containsEntry("status", "CLOSED")).verifyComplete();
        StepVerifier.create(chat.post(T, policy.contextId, courier, null, "après")).expectErrorSatisfies(e ->
                status(e, HttpStatus.CONFLICT)).verify();
        StepVerifier.create(moderation.close(c.id(), admin, "deux fois")).expectErrorSatisfies(e ->
                status(e, HttpStatus.CONFLICT)).verify();

        StepVerifier.create(moderation.reopen(c.id(), admin, "reprise")).assertNext(r ->
                assertThat(r).containsEntry("status", "OPEN")).verifyComplete();
        StepVerifier.create(chat.post(T, policy.contextId, courier, null, "après")).expectNextCount(1).verifyComplete();
        assertThat(live).extracting(ChatEvent::type).containsExactly("closed", "reopened", "message");
        assertThat(journal).extracting(IAdminActionRecorder.AdminAction::action)
                .containsExactly("CHAT_CLOSE", "CHAT_REOPEN");
    }

    @Test
    @DisplayName("ruling on a report: removal marks it RESOLVED, dismissal DISMISSED; it can be ruled on once")
    void resolveReport() {
        ChatMessageView bad = chat.post(T, policy.contextId, courier, null, "abusif").block();
        ChatMessageView fine = chat.post(T, policy.contextId, courier, null, "correct").block();
        chat.report(bad.id(), policy.owner, "abusif").block();
        chat.report(fine.id(), policy.owner, "pas content").block();
        UUID badReport = reportOf(bad.id());
        UUID fineReport = reportOf(fine.id());

        StepVerifier.create(moderation.resolveReport(badReport, admin, "fondé", true)).assertNext(r ->
                assertThat(r).containsEntry("status", MessageReport.RESOLVED)).verifyComplete();
        assertThat(store.messages.get(bad.id()).content()).isEqualTo(Message.REMOVED_TEXT);

        StepVerifier.create(moderation.resolveReport(fineReport, admin, "infondé", false)).assertNext(r ->
                assertThat(r).containsEntry("status", MessageReport.DISMISSED)).verifyComplete();
        assertThat(store.messages.get(fine.id()).content()).isEqualTo("correct");

        StepVerifier.create(moderation.resolveReport(badReport, admin, "encore", true)).expectErrorSatisfies(e ->
                status(e, HttpStatus.CONFLICT)).verify();
        assertThat(journal).extracting(IAdminActionRecorder.AdminAction::action)
                .contains("CHAT_MESSAGE_REMOVE", "CHAT_REPORT_RESOLVE");
    }

    private UUID reportOf(UUID messageId) {
        return store.reports.values().stream().filter(r -> r.messageId().equals(messageId)).findFirst().orElseThrow()
                .id();
    }
}
