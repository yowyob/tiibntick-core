package com.yowyob.tiibntick.core.chat.application;

import com.yowyob.tiibntick.core.chat.application.port.out.ChatAuthorDirectory;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatAuthorDirectory.AuthorName;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatNotifier;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatProviderPort;
import com.yowyob.tiibntick.core.chat.application.service.ChatEvent;
import com.yowyob.tiibntick.core.chat.application.service.ChatHub;
import com.yowyob.tiibntick.core.chat.application.service.ChatMessageView;
import com.yowyob.tiibntick.core.chat.adapter.out.noop.NoOpChatContentFilter;
import com.yowyob.tiibntick.core.chat.application.port.in.ChatUseCase;
import com.yowyob.tiibntick.core.chat.application.port.in.ChatUseCase.AttachmentInput;
import com.yowyob.tiibntick.core.chat.application.port.in.ChatUseCase.NewMessage;
import com.yowyob.tiibntick.core.chat.application.service.ChatPolicyRegistry;
import com.yowyob.tiibntick.core.chat.application.service.ChatProperties;
import com.yowyob.tiibntick.core.chat.application.service.ChatService;
import com.yowyob.tiibntick.core.chat.application.service.ChatViews;
import com.yowyob.tiibntick.core.chat.domain.model.Conversation;
import com.yowyob.tiibntick.core.chat.domain.model.Message;
import com.yowyob.tiibntick.core.chat.support.InMemoryChatStore;
import com.yowyob.tiibntick.core.chat.support.NegotiationLikePolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Chat: conversations of any context, ruled by the product's policy")
class ChatServiceTest {

    private static final String T = NegotiationLikePolicy.TYPE;

    private final UUID courierA = UUID.randomUUID();
    private final UUID courierB = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();
    private final NegotiationLikePolicy policy = new NegotiationLikePolicy(courierA, courierB);
    private final UUID owner = policy.owner;
    private final UUID ctx = policy.contextId;

    private InMemoryChatStore store;
    private ChatHub hub;
    private ChatService chat;
    private final List<ChatNotifier.NewMessage> notices = new ArrayList<>();
    private final List<String> providerCalls = new ArrayList<>();
    private boolean notifierFails;
    private boolean providerFails;
    private ChatProperties props;

    @BeforeEach
    void setUp() {
        store = new InMemoryChatStore();
        hub = new ChatHub();
        ChatAuthorDirectory names = ids -> Mono.just(Map.of(owner, new AuthorName("Awa", "Ndiaye")));
        ChatNotifier notifier = n -> {
            notices.add(n);
            return notifierFails ? Mono.error(new IllegalStateException("push down")) : Mono.empty();
        };
        ChatProviderPort provider = new ChatProviderPort() {
            @Override
            public Mono<Void> conversationOpened(Conversation c, List<com.yowyob.tiibntick.core.chat.domain.model.ParticipantRef> p) {
                providerCalls.add("opened");
                return providerFails ? Mono.error(new IllegalStateException("external down")) : Mono.empty();
            }

            @Override
            public Mono<Void> messagePosted(Conversation c, Message m) {
                providerCalls.add("posted:" + m.content());
                return providerFails ? Mono.error(new IllegalStateException("external down")) : Mono.empty();
            }

            @Override
            public Mono<Void> messageRemoved(Conversation c, Message m) {
                providerCalls.add("removed");
                return Mono.empty();
            }

            @Override
            public Mono<Void> messageEdited(Conversation c, Message m) {
                providerCalls.add("edited");
                return Mono.empty();
            }
        };
        props = new ChatProperties();
        chat = new ChatService(store, new ChatPolicyRegistry(List.of(policy)), hub, new ChatViews(names, store),
                notifier, provider, new NoOpChatContentFilter(), props);
    }

    @Test
    @DisplayName("the owner writes into the thread of the person they name, the author is the caller")
    void ownerWritesToChosenThread() {
        StepVerifier.create(chat.post(T, ctx, owner, courierA, "  Bonjour  ")).assertNext(m -> {
            assertThat(m.content()).isEqualTo("Bonjour");
            assertThat(m.senderId()).isEqualTo(owner);
            assertThat(m.senderRole()).isEqualTo("CLIENT");
            assertThat(m.senderFirstName()).isEqualTo("Awa");
        }).verifyComplete();
        assertThat(store.conversations.values()).singleElement()
                .satisfies(c -> assertThat(c.threadId()).isEqualTo(courierA));
    }

    // ── code messages (D-270) ───────────────────────────────────────────

    private static final String SEALED = "v1:Zm9yLXRlc3Rz-sealed-token";

    @Test
    @DisplayName("a code message is shown masked everywhere: view, list, thread preview, inbox, live event, notification")
    void aCodeMessageIsMaskedEverywhere() {
        List<ChatEvent> events = new ArrayList<>();
        hub.subscribe(T, ctx, courierA).subscribe(events::add);   // the thread id of courier A is courier A

        ChatMessageView posted = chat.postCode(T, ctx, owner, courierA, SEALED).block();

        assertThat(posted.kind()).isEqualTo("CODE");
        assertThat(posted.content()).isEqualTo(Message.CODE_MASK).doesNotContain("sealed");
        assertThat(chat.list(T, ctx, courierA, null).collectList().block()).singleElement()
                .satisfies(m -> assertThat(m.content()).isEqualTo(Message.CODE_MASK));
        assertThat(chat.threads(T, ctx, courierA).collectList().block()).singleElement()
                .satisfies(t -> assertThat(t.lastMessage().content()).isEqualTo(Message.CODE_MASK));
        assertThat(chat.inbox(courierA, null, 0, 10).collectList().block()).singleElement()
                .satisfies(i -> assertThat(i.lastMessage().content()).isEqualTo(Message.CODE_MASK));
        assertThat(notices).singleElement().satisfies(n -> assertThat(n.preview()).isEqualTo(Message.CODE_MASK));
        assertThat(events.toString()).doesNotContain("sealed");
    }

    @Test
    @DisplayName("a code message never goes to the external chat service, not even sealed")
    void aCodeMessageNeverGoesToTheProvider() {
        chat.postCode(T, ctx, owner, courierA, SEALED).block();

        assertThat(providerCalls).containsExactly("opened");
    }

    @Test
    @DisplayName("only a person of the conversation reads the sealed token; the other threads and strangers do not")
    void onlyParticipantsReadTheToken() {
        ChatMessageView posted = chat.postCode(T, ctx, owner, courierA, SEALED).block();

        StepVerifier.create(chat.sealedCode(posted.id(), courierA)).assertNext(c -> {
            assertThat(c.token()).isEqualTo(SEALED);
            assertThat(c.senderId()).isEqualTo(owner);
        }).verifyComplete();
        StepVerifier.create(chat.sealedCode(posted.id(), owner)).expectNextCount(1).verifyComplete();
        StepVerifier.create(chat.sealedCode(posted.id(), courierB)).expectError(AccessDeniedException.class).verify();
        StepVerifier.create(chat.sealedCode(posted.id(), stranger)).expectError(AccessDeniedException.class).verify();
    }

    @Test
    @DisplayName("a text message is not a code: its token cannot be read, and an unknown message is a 404")
    void aTextMessageHasNoToken() {
        ChatMessageView text = chat.post(T, ctx, owner, courierA, "bonjour").block();

        StepVerifier.create(chat.sealedCode(text.id(), courierA)).expectErrorSatisfies(e ->
                assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND)).verify();
        StepVerifier.create(chat.sealedCode(UUID.randomUUID(), courierA)).expectError(ResponseStatusException.class).verify();
    }

    @Test
    @DisplayName("the code messages of a conversation come newest first, for the person who received them")
    void sealedCodesNewestFirst() throws Exception {
        chat.postCode(T, ctx, owner, courierA, "v1:first").block();
        Thread.sleep(5);
        chat.postCode(T, ctx, owner, courierA, "v1:second").block();
        chat.post(T, ctx, owner, courierA, "bonjour").block();

        assertThat(chat.sealedCodes(T, ctx, courierA, null).map(ChatUseCase.SealedCode::token).collectList().block())
                .containsExactly("v1:second", "v1:first");
        StepVerifier.create(chat.sealedCodes(T, ctx, stranger, null)).expectError(AccessDeniedException.class).verify();
    }

    @Test
    @DisplayName("a code message cannot be edited, even by its author; a blank or oversized token is refused")
    void aCodeMessageCannotBeEditedOrBlank() {
        ChatMessageView posted = chat.postCode(T, ctx, owner, courierA, SEALED).block();

        StepVerifier.create(chat.edit(posted.id(), owner, "000000")).expectError(AccessDeniedException.class).verify();
        StepVerifier.create(chat.postCode(T, ctx, owner, courierA, " ")).expectError(IllegalArgumentException.class).verify();
        StepVerifier.create(chat.postCode(T, ctx, owner, courierA, "x".repeat(Message.MAX_LENGTH + 1)))
                .expectError(IllegalArgumentException.class).verify();
    }

    @Test
    @DisplayName("a stranger cannot post a code into a conversation, and nothing is stored")
    void aStrangerCannotPostACode() {
        StepVerifier.create(chat.postCode(T, ctx, stranger, courierA, SEALED)).expectError(AccessDeniedException.class).verify();

        assertThat(store.messages).isEmpty();
    }

    @Test
    @DisplayName("an answerer writes into their own thread, whoever they pretend to talk to")
    void answererWritesToOwnThread() {
        StepVerifier.create(chat.post(T, ctx, courierA, courierB, "mon prix")).assertNext(m ->
                assertThat(m.senderRole()).isEqualTo("FREELANCER")).verifyComplete();
        assertThat(store.conversations.values()).singleElement()
                .satisfies(c -> assertThat(c.threadId()).isEqualTo(courierA));
    }

    @Test
    @DisplayName("an answerer never reads a competitor's thread")
    void competitorsAreIsolated() {
        chat.post(T, ctx, owner, courierB, "pour B seulement").block();
        StepVerifier.create(chat.list(T, ctx, courierA, courierB)).verifyComplete();
        StepVerifier.create(chat.list(T, ctx, courierB, null)).expectNextCount(1).verifyComplete();
    }

    @Test
    @DisplayName("a stranger can neither read nor write, and nothing is stored")
    void strangerIsRefused() {
        StepVerifier.create(chat.post(T, ctx, stranger, null, "hello")).expectError(AccessDeniedException.class).verify();
        StepVerifier.create(chat.list(T, ctx, stranger, null)).expectError(AccessDeniedException.class).verify();
        assertThat(store.messages).isEmpty();
        assertThat(store.conversations).isEmpty();
    }

    @Test
    @DisplayName("a context nobody ruled on is refused, never allowed")
    void unknownContextIsRefused() {
        StepVerifier.create(chat.post("TICKET", ctx, owner, courierA, "x"))
                .expectErrorSatisfies(e -> assertThat(e).isInstanceOf(IllegalArgumentException.class)
                        .hasMessageContaining("Unknown chat context")).verify();
    }

    @Test
    @DisplayName("blank and oversize messages are rejected before any access check or write")
    void invalidContent() {
        StepVerifier.create(chat.post(T, ctx, stranger, null, "   ")).expectError(IllegalArgumentException.class).verify();
        StepVerifier.create(chat.post(T, ctx, owner, courierA, "x".repeat(Message.MAX_LENGTH + 1)))
                .expectError(IllegalArgumentException.class).verify();
        assertThat(store.messages).isEmpty();
    }

    @Test
    @DisplayName("the thread is oldest first, with the author's name when known")
    void listOrderAndNames() throws InterruptedException {
        chat.post(T, ctx, owner, courierA, "un").block();
        Thread.sleep(5);
        chat.post(T, ctx, courierA, null, "deux").block();
        StepVerifier.create(chat.list(T, ctx, owner, courierA)).assertNext(m -> {
            assertThat(m.content()).isEqualTo("un");
            assertThat(m.senderLastName()).isEqualTo("Ndiaye");
        }).assertNext(m -> {
            assertThat(m.content()).isEqualTo("deux");
            assertThat(m.senderFirstName()).isNull();
        }).verifyComplete();
    }

    @Test
    @DisplayName("a stored message is pushed live to its conversation, and only to it")
    void postPublishesLive() {
        List<ChatEvent> a = new ArrayList<>();
        List<ChatEvent> b = new ArrayList<>();
        hub.subscribe(T, ctx, courierA).subscribe(a::add);
        hub.subscribe(T, ctx, courierB).subscribe(b::add);
        chat.post(T, ctx, owner, courierA, "pour A").block();
        assertThat(a).singleElement().satisfies(e -> {
            assertThat(e.type()).isEqualTo("message");
            assertThat(e.message().content()).isEqualTo("pour A");
        });
        assertThat(b).isEmpty();
    }

    @Test
    @DisplayName("the others are notified except the author and the ones who muted; a failure never fails the message")
    void notifications() {
        chat.setMuted(T, ctx, courierA, null, true).block();
        chat.post(T, ctx, owner, courierA, "salut").block();
        assertThat(notices).isEmpty(); // the only other participant muted it

        chat.setMuted(T, ctx, courierA, null, false).block();
        notifierFails = true;
        StepVerifier.create(chat.post(T, ctx, owner, courierA, "encore")).expectNextCount(1).verifyComplete();
        assertThat(notices).singleElement().satisfies(n -> {
            assertThat(n.recipientId()).isEqualTo(courierA);
            assertThat(n.senderId()).isEqualTo(owner);
            assertThat(n.senderName()).isEqualTo("Awa Ndiaye");
            assertThat(n.preview()).isEqualTo("encore");
        });
        assertThat(store.messages).hasSize(2);
    }

    @Test
    @DisplayName("an external provider is told every fact, and its failure never fails the operation")
    void providerSeam() {
        providerFails = true;
        StepVerifier.create(chat.post(T, ctx, owner, courierA, "hello")).expectNextCount(1).verifyComplete();
        assertThat(providerCalls).containsExactly("opened", "posted:hello");
        chat.post(T, ctx, owner, courierA, "again").block();
        assertThat(providerCalls).containsExactly("opened", "posted:hello", "posted:again"); // opened only once
    }

    @Test
    @DisplayName("reading emits a receipt only when something was actually marked read")
    void readReceipts() {
        chat.post(T, ctx, owner, courierA, "lis-moi").block();
        List<ChatEvent> seen = new ArrayList<>();
        hub.subscribe(T, ctx, courierA).subscribe(seen::add);

        StepVerifier.create(chat.markRead(T, ctx, courierA, null)).expectNext(1L).verifyComplete();
        assertThat(seen).singleElement().satisfies(e -> {
            assertThat(e.type()).isEqualTo("read");
            assertThat(e.actorId()).isEqualTo(courierA);
        });
        StepVerifier.create(chat.markRead(T, ctx, courierA, null)).expectNext(0L).verifyComplete();
        assertThat(seen).hasSize(1);
        StepVerifier.create(chat.markRead(T, ctx, owner, UUID.randomUUID())).expectError(AccessDeniedException.class).verify();
    }

    @Test
    @DisplayName("typing is relayed but never stored, and a stranger cannot signal it")
    void typingIsEphemeral() {
        List<ChatEvent> seen = new ArrayList<>();
        hub.subscribe(T, ctx, courierA).subscribe(seen::add);
        StepVerifier.create(chat.typing(T, ctx, courierA, null)).verifyComplete();
        assertThat(seen).singleElement().satisfies(e -> assertThat(e.type()).isEqualTo("typing"));
        assertThat(store.messages).isEmpty();
        StepVerifier.create(chat.typing(T, ctx, stranger, null)).expectError(AccessDeniedException.class).verify();
    }

    @Test
    @DisplayName("the live stream is opened after the access check, and refused to strangers")
    void streamIsGuarded() {
        StepVerifier.create(chat.openStream(T, ctx, stranger, null)).expectError(AccessDeniedException.class).verify();
        StepVerifier.create(chat.openStream(T, ctx, courierA, null).flatMapMany(f -> f.take(1))
                        .mergeWith(Mono.delay(Duration.ofMillis(50)).then(chat.post(T, ctx, owner, courierA, "live"))
                                .then(Mono.empty())))
                .assertNext(e -> assertThat(e.type()).isEqualTo("message")).verifyComplete();
        assertThat(hub.openRooms()).isZero();
    }

    @Test
    @DisplayName("the owner lists one conversation per answerer with unread counts; an answerer only their own")
    void threads() {
        chat.post(T, ctx, courierA, null, "a1").block();
        chat.post(T, ctx, courierA, null, "a2").block();
        StepVerifier.create(chat.threads(T, ctx, owner).collectList()).assertNext(list -> {
            assertThat(list).hasSize(2);
            var a = list.stream().filter(t -> t.key().equals(courierA)).findFirst().orElseThrow();
            var b = list.stream().filter(t -> t.key().equals(courierB)).findFirst().orElseThrow();
            assertThat(a.unread()).isEqualTo(2);
            assertThat(a.lastMessage().content()).isEqualTo("a2");
            assertThat(b.lastMessage()).isNull();
            assertThat(b.unread()).isZero();
        }).verifyComplete();
        StepVerifier.create(chat.threads(T, ctx, courierB).collectList())
                .assertNext(list -> assertThat(list).singleElement()
                        .satisfies(t -> assertThat(t.key()).isEqualTo(courierB))).verifyComplete();
        StepVerifier.create(chat.threads(T, ctx, stranger)).expectError(AccessDeniedException.class).verify();
    }

    @Test
    @DisplayName("the inbox lists every conversation of the caller, any context, with the last message and unread")
    void inbox() {
        chat.post(T, ctx, courierA, null, "bonjour").block();
        StepVerifier.create(chat.inbox(owner, null, 0, 20).collectList()).assertNext(items -> assertThat(items)
                .singleElement().satisfies(i -> {
                    assertThat(i.contextType()).isEqualTo(T);
                    assertThat(i.lastMessage().content()).isEqualTo("bonjour");
                    assertThat(i.unread()).isEqualTo(1);
                })).verifyComplete();
        StepVerifier.create(chat.inbox(stranger, null, 0, 20)).verifyComplete();
        StepVerifier.create(chat.inboxCount(owner, null)).expectNext(1L).verifyComplete();
    }

    @Test
    @DisplayName("nobody can post into a closed conversation")
    void closedConversation() {
        chat.post(T, ctx, owner, courierA, "avant").block();
        Conversation c = store.conversations.values().iterator().next();
        store.setStatus(c.id(), false, java.time.Instant.now()).block();
        StepVerifier.create(chat.post(T, ctx, owner, courierA, "après")).expectErrorSatisfies(e ->
                assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT)).verify();
        StepVerifier.create(chat.list(T, ctx, owner, courierA)).expectNextCount(1).verifyComplete();
    }

    @Test
    @DisplayName("an author removes their own message; nobody else may, and a reported one is kept as evidence")
    void deleteOwn() {
        ChatMessageView mine = chat.post(T, ctx, courierA, null, "oups").block();
        ChatMessageView theirs = chat.post(T, ctx, owner, courierA, "hmm").block();
        StepVerifier.create(chat.deleteOwn(theirs.id(), courierA)).expectError(AccessDeniedException.class).verify();

        chat.report(mine.id(), owner, "insulte").block();
        StepVerifier.create(chat.deleteOwn(mine.id(), courierA)).expectErrorSatisfies(e ->
                assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT)).verify();

        StepVerifier.create(chat.deleteOwn(theirs.id(), owner)).verifyComplete();
        assertThat(store.messages.get(theirs.id()).content()).isEqualTo(Message.REMOVED_TEXT);
        assertThat(providerCalls).contains("removed");
        StepVerifier.create(chat.deleteOwn(theirs.id(), owner)).expectErrorSatisfies(e ->
                assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT)).verify();
    }

    @Test
    @DisplayName("only a participant who is not the author reports a message, once, with a reason")
    void reports() {
        ChatMessageView m = chat.post(T, ctx, courierA, null, "contenu").block();
        StepVerifier.create(chat.report(m.id(), owner, " ")).expectError(IllegalArgumentException.class).verify();
        StepVerifier.create(chat.report(m.id(), courierA, "moi")).expectError(IllegalArgumentException.class).verify();
        StepVerifier.create(chat.report(m.id(), stranger, "vu")).expectError(AccessDeniedException.class).verify();
        StepVerifier.create(chat.report(UUID.randomUUID(), owner, "x")).expectErrorSatisfies(e ->
                assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND)).verify();
        StepVerifier.create(chat.report(m.id(), owner, "abusif")).verifyComplete();
        StepVerifier.create(chat.report(m.id(), owner, "abusif")).expectErrorSatisfies(e ->
                assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT)).verify();
        assertThat(store.reports).hasSize(1);
    }

    // ── the richer features ─────────────────────────────────────────────

    @Test
    @DisplayName("a message carries files by reference; type, size and count are checked")
    void attachments() {
        var photo = new AttachmentInput("minio://chat/a.jpg", "a.jpg", "image/jpeg", 1024);
        StepVerifier.create(chat.post(T, ctx, owner, courierA, new NewMessage("", null, List.of(photo))))
                .assertNext(m -> {
                    assertThat(m.kind()).isEqualTo("ATTACHMENT");
                    assertThat(m.attachments()).singleElement()
                            .satisfies(a -> assertThat(a.fileName()).isEqualTo("a.jpg"));
                }).verifyComplete();
        var exe = new AttachmentInput("x", "run.exe", "application/x-msdownload", 10);
        StepVerifier.create(chat.post(T, ctx, owner, courierA, new NewMessage("t", null, List.of(exe))))
                .expectErrorSatisfies(e -> assertThat(e).hasMessageContaining("not allowed")).verify();
        var huge = new AttachmentInput("x", "v.mp4", "video/mp4", props.getMaxAttachmentBytes() + 1);
        StepVerifier.create(chat.post(T, ctx, owner, courierA, new NewMessage("t", null, List.of(huge))))
                .expectError(IllegalArgumentException.class).verify();
        var many = java.util.Collections.nCopies(props.getMaxAttachments() + 1, photo);
        StepVerifier.create(chat.post(T, ctx, owner, courierA, new NewMessage("t", null, many)))
                .expectError(IllegalArgumentException.class).verify();
        StepVerifier.create(chat.post(T, ctx, owner, courierA, new NewMessage(" ", null, List.of())))
                .expectError(IllegalArgumentException.class).verify();
    }

    @Test
    @DisplayName("a reply must target a message of the same conversation")
    void replies() {
        ChatMessageView first = chat.post(T, ctx, owner, courierA, "question").block();
        ChatMessageView other = chat.post(T, ctx, owner, courierB, "autre fil").block();
        StepVerifier.create(chat.post(T, ctx, courierA, null, new NewMessage("réponse", first.id(), List.of())))
                .assertNext(m -> assertThat(m.replyToId()).isEqualTo(first.id())).verifyComplete();
        StepVerifier.create(chat.post(T, ctx, courierA, null, new NewMessage("hors fil", other.id(), List.of())))
                .expectError(IllegalArgumentException.class).verify();
    }

    @Test
    @DisplayName("the author edits within the window; others, removed or reported messages refuse")
    void edit() {
        ChatMessageView m = chat.post(T, ctx, owner, courierA, "prix 5000").block();
        List<ChatEvent> live = new ArrayList<>();
        hub.subscribe(T, ctx, courierA).subscribe(live::add);
        StepVerifier.create(chat.edit(m.id(), owner, "prix 4500")).assertNext(v -> {
            assertThat(v.content()).isEqualTo("prix 4500");
            assertThat(v.editedAt()).isNotNull();
        }).verifyComplete();
        assertThat(live).extracting(ChatEvent::type).containsExactly("edited");
        assertThat(providerCalls).contains("edited");
        StepVerifier.create(chat.edit(m.id(), courierA, "pirate")).expectError(AccessDeniedException.class).verify();
        StepVerifier.create(chat.edit(m.id(), owner, "  ")).expectError(IllegalArgumentException.class).verify();

        chat.report(m.id(), courierA, "arnaque").block();
        StepVerifier.create(chat.edit(m.id(), owner, "trop tard")).expectErrorSatisfies(e ->
                assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT)).verify();

        props.setEditWindow(Duration.ZERO);
        ChatMessageView late = chat.post(T, ctx, owner, courierA, "ancien").block();
        StepVerifier.create(chat.edit(late.id(), owner, "modif")).expectErrorSatisfies(e ->
                assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT)).verify();
    }

    @Test
    @DisplayName("reactions toggle, are counted per emoji, and are broadcast; strangers cannot react")
    void reactions() {
        ChatMessageView m = chat.post(T, ctx, owner, courierA, "ok ?").block();
        List<ChatEvent> live = new ArrayList<>();
        hub.subscribe(T, ctx, courierA).subscribe(live::add);
        StepVerifier.create(chat.react(m.id(), courierA, "👍")).expectNext(true).verifyComplete();
        StepVerifier.create(chat.react(m.id(), owner, "👍")).expectNext(true).verifyComplete();
        StepVerifier.create(chat.react(m.id(), owner, "❤")).expectNext(true).verifyComplete();
        StepVerifier.create(chat.list(T, ctx, owner, courierA)).assertNext(v ->
                assertThat(v.reactions()).containsEntry("👍", 2L).containsEntry("❤", 1L)).verifyComplete();
        StepVerifier.create(chat.react(m.id(), owner, "❤")).expectNext(false).verifyComplete();
        assertThat(live).extracting(ChatEvent::type).containsOnly("reaction").hasSize(4);
        StepVerifier.create(chat.react(m.id(), stranger, "👍")).expectError(AccessDeniedException.class).verify();
        StepVerifier.create(chat.react(m.id(), owner, " ")).expectError(IllegalArgumentException.class).verify();
    }

    @Test
    @DisplayName("a participant pins a message; pinned ones are listed apart and unpinning removes them")
    void pins() {
        ChatMessageView m = chat.post(T, ctx, owner, courierA, "adresse de retrait").block();
        chat.post(T, ctx, owner, courierA, "bavardage").block();
        StepVerifier.create(chat.pin(m.id(), courierA, true)).verifyComplete();
        StepVerifier.create(chat.pinned(T, ctx, owner, courierA)).assertNext(v -> {
            assertThat(v.content()).isEqualTo("adresse de retrait");
            assertThat(v.pinned()).isTrue();
        }).verifyComplete();
        StepVerifier.create(chat.pin(m.id(), stranger, true)).expectError(AccessDeniedException.class).verify();
        StepVerifier.create(chat.pin(m.id(), courierA, false)).verifyComplete();
        StepVerifier.create(chat.pinned(T, ctx, owner, courierA)).verifyComplete();
    }

    @Test
    @DisplayName("history pages: newest first by `before`, filtered by text, capped by the page size")
    void paging() throws InterruptedException {
        for (int i = 1; i <= 5; i++) {
            chat.post(T, ctx, owner, courierA, "message " + i).block();
            Thread.sleep(3);
        }
        StepVerifier.create(chat.page(T, ctx, owner, courierA, null, 2, null).map(ChatMessageView::content))
                .expectNext("message 4", "message 5").verifyComplete();
        Instant oldest = chat.page(T, ctx, owner, courierA, null, 2, null).blockFirst().createdAt();
        StepVerifier.create(chat.page(T, ctx, owner, courierA, oldest, 2, null).map(ChatMessageView::content))
                .expectNext("message 2", "message 3").verifyComplete();
        StepVerifier.create(chat.page(T, ctx, owner, courierA, null, 10, "MESSAGE 3").map(ChatMessageView::content))
                .expectNext("message 3").verifyComplete();
        StepVerifier.create(chat.page(T, ctx, owner, courierA, null, 5000, null)).expectNextCount(5).verifyComplete();
        StepVerifier.create(chat.page(T, ctx, stranger, null, null, 2, null)).expectError(AccessDeniedException.class).verify();
    }

    @Test
    @DisplayName("a blocked person cannot write to the one who blocked them; unblocking restores it")
    void blocking() {
        chat.post(T, ctx, courierA, null, "bonjour").block();
        StepVerifier.create(chat.block(owner, courierA)).verifyComplete();
        StepVerifier.create(chat.blocked(owner)).expectNext(courierA).verifyComplete();
        StepVerifier.create(chat.post(T, ctx, courierA, null, "tu me lis ?")).expectError(AccessDeniedException.class).verify();
        StepVerifier.create(chat.post(T, ctx, owner, courierA, "moi je peux")).expectNextCount(1).verifyComplete();
        StepVerifier.create(chat.unblock(owner, courierA)).verifyComplete();
        StepVerifier.create(chat.post(T, ctx, courierA, null, "ça remarche")).expectNextCount(1).verifyComplete();
        StepVerifier.create(chat.block(owner, owner)).expectError(IllegalArgumentException.class).verify();
    }

    @Test
    @DisplayName("writing faster than the limit is refused (429)")
    void rateLimit() {
        props.setMaxMessagesPerMinute(3);
        for (int i = 0; i < 3; i++) {
            chat.post(T, ctx, owner, courierA, "m" + i).block();
        }
        StepVerifier.create(chat.post(T, ctx, owner, courierA, "m4")).expectErrorSatisfies(e ->
                assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS)).verify();
        StepVerifier.create(chat.post(T, ctx, courierA, null, "autre auteur")).expectNextCount(1).verifyComplete();
    }

    @Test
    @DisplayName("archiving hides a conversation from the caller's inbox only; the badge counts every unread")
    void archiveAndBadge() {
        chat.post(T, ctx, courierA, null, "un").block();
        chat.post(T, ctx, courierB, null, "deux").block();
        StepVerifier.create(chat.totalUnread(owner)).expectNext(2L).verifyComplete();
        chat.setArchived(T, ctx, owner, courierA, true).block();
        StepVerifier.create(chat.inboxCount(owner, false)).expectNext(1L).verifyComplete();
        StepVerifier.create(chat.inboxCount(owner, true)).expectNext(1L).verifyComplete();
        StepVerifier.create(chat.inboxCount(owner, null)).expectNext(2L).verifyComplete();
        StepVerifier.create(chat.inboxCount(courierA, false)).expectNext(1L).verifyComplete();
        chat.markRead(T, ctx, owner, courierB).block();
        StepVerifier.create(chat.totalUnread(owner)).expectNext(1L).verifyComplete();
    }

    @Test
    @DisplayName("the platform posts system messages with no author, into an open conversation only")
    void systemMessages() {
        List<ChatEvent> live = new ArrayList<>();
        hub.subscribe(T, ctx, courierA).subscribe(live::add);
        StepVerifier.create(chat.postSystem(T, ctx, courierA, "Offre acceptée")).assertNext(m -> {
            assertThat(m.kind()).isEqualTo("SYSTEM");
            assertThat(m.senderRole()).isEqualTo("SYSTEM");
        }).verifyComplete();
        assertThat(live).singleElement().satisfies(e -> assertThat(e.type()).isEqualTo("message"));
        StepVerifier.create(chat.postSystem(T, ctx, courierA, " ")).expectError(IllegalArgumentException.class).verify();
        Conversation c = store.conversations.values().iterator().next();
        store.setStatus(c.id(), false, Instant.now()).block();
        StepVerifier.create(chat.postSystem(T, ctx, courierA, "tard")).expectErrorSatisfies(e ->
                assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(HttpStatus.CONFLICT)).verify();
    }

    @Test
    @DisplayName("a structured system message keeps a stable code and its params next to a readable sentence")
    void structuredSystemMessages() {
        StepVerifier.create(chat.postSystem(T, ctx, courierA, "CODE_SENT", Map.of("kind", "DELIVERY"),
                "Code de livraison transmis par la plateforme.")).assertNext(m -> {
            assertThat(m.kind()).isEqualTo("SYSTEM");
            assertThat(m.content()).isEqualTo("Code de livraison transmis par la plateforme.");
            assertThat(m.systemCode()).isEqualTo("CODE_SENT");
            assertThat(m.systemParams()).containsExactly(Map.entry("kind", "DELIVERY"));
        }).verifyComplete();
        StepVerifier.create(chat.list(T, ctx, courierA, null)).assertNext(m -> {
            assertThat(m.systemCode()).isEqualTo("CODE_SENT");
            assertThat(m.systemParams()).containsEntry("kind", "DELIVERY");
        }).verifyComplete();
        // a plain system message has no code
        StepVerifier.create(chat.postSystem(T, ctx, courierA, "Offre acceptée")).assertNext(m -> {
            assertThat(m.systemCode()).isNull();
            assertThat(m.systemParams()).isEmpty();
        }).verifyComplete();
        // refusals: lower-case code, no text, too many params, null value
        StepVerifier.create(chat.postSystem(T, ctx, courierA, "code_sent", Map.of(), "x")).expectError(IllegalArgumentException.class).verify();
        StepVerifier.create(chat.postSystem(T, ctx, courierA, "CODE_SENT", Map.of(), " ")).expectError(IllegalArgumentException.class).verify();
        Map<String, String> many = new java.util.HashMap<>();
        for (int i = 0; i < 11; i++) many.put("k" + i, "v");
        StepVerifier.create(chat.postSystem(T, ctx, courierA, "CODE_SENT", many, "x")).expectError(IllegalArgumentException.class).verify();
        Map<String, String> withNull = new java.util.HashMap<>();
        withNull.put("k", null);
        StepVerifier.create(chat.postSystem(T, ctx, courierA, "CODE_SENT", withNull, "x")).expectError(IllegalArgumentException.class).verify();
    }

    @Test
    @DisplayName("a content filter can rewrite or refuse a text before it is stored")
    void contentFilter() {
        ChatService filtered = new ChatService(store, new ChatPolicyRegistry(List.of(policy)), hub,
                new ChatViews(ids -> Mono.just(Map.of()), store), n -> Mono.empty(), new ChatProviderPort() { },
                (t, id, sender, text) -> text.contains("0699")
                        ? Mono.error(new IllegalArgumentException("phone numbers are hidden until a deal is made"))
                        : Mono.just(text.replace("gros mot", "***")), props);
        StepVerifier.create(filtered.post(T, ctx, owner, courierA, "pas de gros mot")).assertNext(m -> {
            assertThat(m.content()).isEqualTo("pas de ***");
            assertThat(m.warning()).as("the author is told the text was changed").isEqualTo(ChatService.CONTENT_MASKED);
        }).verifyComplete();
        StepVerifier.create(filtered.post(T, ctx, owner, courierA, "bonjour")).assertNext(m ->
                assertThat(m.warning()).as("no warning when nothing changed").isNull()).verifyComplete();
        assertThat(filtered.list(T, ctx, courierA, owner).collectList().block())
                .as("the others never see the warning").allSatisfy(m -> assertThat(m.warning()).isNull());
        StepVerifier.create(filtered.post(T, ctx, owner, courierA, "appelle le 0699")).expectErrorSatisfies(e ->
                assertThat(e).hasMessageContaining("phone numbers")).verify();
        assertThat(store.messages).hasSize(2);
    }

    @Test
    @DisplayName("an edit that the filter rewrites tells its author too, as a post does")
    void editedTextMaskedWarnsTheAuthor() {
        ChatService filtered = new ChatService(store, new ChatPolicyRegistry(List.of(policy)), hub,
                new ChatViews(ids -> Mono.just(Map.of()), store), n -> Mono.empty(), new ChatProviderPort() { },
                (t, id, sender, text) -> Mono.just(text.replace("gros mot", "***")), props);
        ChatMessageView posted = filtered.post(T, ctx, owner, courierA, "bonjour").block();
        StepVerifier.create(filtered.edit(posted.id(), owner, "toujours pas de gros mot")).assertNext(m -> {
            assertThat(m.content()).isEqualTo("toujours pas de ***");
            assertThat(m.warning()).isEqualTo(ChatService.CONTENT_MASKED);
        }).verifyComplete();
        StepVerifier.create(filtered.edit(posted.id(), owner, "tout va bien")).assertNext(m ->
                assertThat(m.warning()).isNull()).verifyComplete();
    }
}
