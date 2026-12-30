package com.yowyob.tiibntick.core.chat.application.service;

import com.yowyob.tiibntick.core.chat.application.port.in.ChatUseCase;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatContentFilter;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatNotifier;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatProviderPort;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatStore;
import com.yowyob.tiibntick.core.chat.domain.model.Attachment;
import com.yowyob.tiibntick.core.chat.domain.model.ChatAccess;
import com.yowyob.tiibntick.core.chat.domain.model.Conversation;
import com.yowyob.tiibntick.core.chat.domain.model.Message;
import com.yowyob.tiibntick.core.chat.domain.model.MessageKind;
import com.yowyob.tiibntick.core.chat.domain.model.MessageReport;
import com.yowyob.tiibntick.core.chat.domain.model.ParticipantRef;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The chat. Product-neutral: who may take part is the {@code ChatParticipationPolicy} of the context, everything else
 * (store, names, notifications, content rules, an external service) is an outbound port. The author of a message is
 * always the authenticated caller, and a context nobody ruled on is refused.
 */
public class ChatService implements ChatUseCase {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final ChatStore store;
    private final ChatPolicyRegistry policies;
    private final ChatHub hub;
    private final ChatViews views;
    private final ChatNotifier notifier;
    private final ChatProviderPort provider;
    private final ChatContentFilter filter;
    private final ChatProperties props;

    public ChatService(ChatStore store, ChatPolicyRegistry policies, ChatHub hub, ChatViews views,
                       ChatNotifier notifier, ChatProviderPort provider, ChatContentFilter filter,
                       ChatProperties props) {
        this.store = store;
        this.policies = policies;
        this.hub = hub;
        this.views = views;
        this.notifier = notifier;
        this.provider = provider;
        this.filter = filter;
        this.props = props;
    }

    Mono<ChatAccess> access(String contextType, UUID contextId, UUID caller, UUID with) {
        return policies.forContext(contextType).flatMap(p -> p.authorize(contextType, contextId, caller, with));
    }

    // ── reading ─────────────────────────────────────────────────────────

    @Override
    public Flux<ChatMessageView> list(String contextType, UUID contextId, UUID caller, UUID with) {
        return access(contextType, contextId, caller, with)
                .flatMapMany(access -> store.find(contextType, contextId, access.threadId())
                        .flatMapMany(conversation -> store.messages(conversation.id()).collectList()
                                .flatMap(messages -> views.of(conversation, messages))
                                .flatMapIterable(l -> l)));
    }

    @Override
    public Flux<ChatMessageView> page(String contextType, UUID contextId, UUID caller, UUID with, Instant before,
                                      Integer limit, String q) {
        int size = limit == null ? props.getDefaultPageSize() : Math.max(1, Math.min(limit, props.getMaxPageSize()));
        return access(contextType, contextId, caller, with)
                .flatMapMany(access -> store.find(contextType, contextId, access.threadId())
                        .flatMapMany(conversation -> store.messagesPage(conversation.id(), before, size, q)
                                .collectList().flatMap(messages -> views.of(conversation, messages))
                                .flatMapIterable(l -> l)));
    }

    @Override
    public Flux<ChatMessageView> pinned(String contextType, UUID contextId, UUID caller, UUID with) {
        return access(contextType, contextId, caller, with)
                .flatMapMany(access -> store.find(contextType, contextId, access.threadId())
                        .flatMapMany(conversation -> store.pinned(conversation.id()).collectList()
                                .flatMap(messages -> views.of(conversation, messages))
                                .flatMapIterable(l -> l)));
    }

    // ── writing ─────────────────────────────────────────────────────────

    @Override
    public Mono<ChatMessageView> post(String contextType, UUID contextId, UUID caller, UUID with, NewMessage input) {
        String text = input.content() == null ? "" : input.content().strip();
        List<AttachmentInput> files = input.attachments() == null ? List.of() : input.attachments();
        if (text.isEmpty() && files.isEmpty()) {
            return Mono.error(new IllegalArgumentException("content must not be blank"));
        }
        if (text.length() > Message.MAX_LENGTH) {
            return Mono.error(new IllegalArgumentException(
                    "content must not exceed " + Message.MAX_LENGTH + " characters"));
        }
        String invalidFile = invalidAttachment(files);
        if (invalidFile != null) {
            return Mono.error(new IllegalArgumentException(invalidFile));
        }
        MessageKind kind = files.isEmpty() ? MessageKind.TEXT : MessageKind.ATTACHMENT;
        return access(contextType, contextId, caller, with).flatMap(access ->
                existingOrNew(contextType, contextId, access)
                        .flatMap(conversation -> guard(conversation, access, caller)
                                .then(replyTarget(conversation, input.replyTo()))
                                .then(text.isEmpty() ? Mono.just("")
                                        : filter.screen(contextType, contextId, caller, text))
                                .flatMap(screened -> {
                                    UUID id = UUID.randomUUID();
                                    Message message = new Message(id, conversation.id(), caller, access.role(),
                                            screened, Instant.now(), null, null, kind, input.replyTo(), null, null);
                                    List<Attachment> attachments = files.stream().map(f -> new Attachment(
                                            UUID.randomUUID(), id, f.fileRef().strip(), f.fileName().strip(),
                                            f.mimeType().strip().toLowerCase(Locale.ROOT), f.sizeBytes())).toList();
                                    return store.saveMessage(message)
                                            .then(attachments.isEmpty() ? Mono.<Void>empty()
                                                    : store.saveAttachments(attachments))
                                            .thenReturn(message);
                                })
                                .flatMap(saved -> publish(conversation, access.participants(), saved, caller)
                                        .map(view -> text.isEmpty() || text.equals(saved.content()) ? view
                                                : view.withWarning(CONTENT_MASKED)))));
    }

    @Override
    public Mono<ChatMessageView> postCode(String contextType, UUID contextId, UUID caller, UUID with, String sealedToken) {
        if (sealedToken == null || sealedToken.isBlank() || sealedToken.length() > Message.MAX_LENGTH) {
            return Mono.error(new IllegalArgumentException("a sealed token of 1.." + Message.MAX_LENGTH + " characters is required"));
        }
        return access(contextType, contextId, caller, with).flatMap(access ->
                existingOrNew(contextType, contextId, access)
                        .flatMap(conversation -> guard(conversation, access, caller).then(Mono.defer(() -> {
                            Message message = new Message(UUID.randomUUID(), conversation.id(), caller, access.role(),
                                    sealedToken, Instant.now(), null, null, MessageKind.CODE, null, null, null);
                            return store.saveMessage(message).thenReturn(message);
                        })).flatMap(saved -> publish(conversation, access.participants(), saved, caller))));
    }

    @Override
    public Mono<SealedCode> sealedCode(UUID messageId, UUID caller) {
        return messageOrNotFound(messageId).filter(m -> m.kind() == MessageKind.CODE && !m.isRemoved())
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "No code message " + messageId)))
                .flatMap(message -> store.findById(message.conversationId()).flatMap(conversation ->
                        store.participants(conversation.id()).map(ParticipantRef::userId).collectList().flatMap(ids -> ids.contains(caller)
                                ? Mono.just(new SealedCode(message.id(), message.senderId(), conversation.contextType(),
                                        conversation.contextId(), conversation.threadId(), message.content(), message.createdAt()))
                                : Mono.<SealedCode>error(new AccessDeniedException("You do not take part in this conversation")))));
    }

    @Override
    public Flux<SealedCode> sealedCodes(String contextType, UUID contextId, UUID caller, UUID with) {
        return access(contextType, contextId, caller, with)
                .flatMapMany(access -> store.find(contextType, contextId, access.threadId())
                        .flatMapMany(conversation -> store.messages(conversation.id())
                                .filter(m -> m.kind() == MessageKind.CODE && !m.isRemoved())
                                .sort(java.util.Comparator.comparing(Message::createdAt).reversed())
                                .map(m -> new SealedCode(m.id(), m.senderId(), conversation.contextType(),
                                        conversation.contextId(), conversation.threadId(), m.content(), m.createdAt()))));
    }

    /**
     * The conversation of this (context, thread). A new one is announced to the external provider; an existing one has
     * its participants completed (idempotent), so conversations migrated from a product's former store, which only
     * knew the people who had written, gain the missing side as soon as it takes part.
     */
    private Mono<Conversation> existingOrNew(String contextType, UUID contextId, ChatAccess access) {
        return store.find(contextType, contextId, access.threadId())
                .map(Optional::of).defaultIfEmpty(Optional.empty())
                .flatMap(existing -> store.findOrCreate(contextType, contextId, access.threadId(),
                                access.participants())
                        .flatMap(conversation -> existing.isPresent() ? Mono.just(conversation)
                                : tell(provider.conversationOpened(conversation, access.participants()),
                                        "conversationOpened").thenReturn(conversation)));
    }

    /** The conversation must be open, nobody in it may have blocked the author, and the author must not flood it. */
    private Mono<Void> guard(Conversation conversation, ChatAccess access, UUID caller) {
        if (!conversation.isOpen()) {
            return Mono.error(new ResponseStatusException(HttpStatus.CONFLICT, "This conversation is closed"));
        }
        List<UUID> others = access.others(caller).stream().map(ParticipantRef::userId).toList();
        return store.blockedByAny(caller, others).flatMap(blocked -> {
            if (blocked) {
                return Mono.<Void>error(new AccessDeniedException("You cannot write to this person"));
            }
            return store.countSentSince(conversation.id(), caller, Instant.now().minus(Duration.ofMinutes(1)))
                    .flatMap(sent -> sent >= props.getMaxMessagesPerMinute()
                            ? Mono.<Void>error(new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                                    "Too many messages, slow down"))
                            : Mono.<Void>empty());
        });
    }

    private Mono<Void> replyTarget(Conversation conversation, UUID replyTo) {
        if (replyTo == null) {
            return Mono.empty();
        }
        return store.findMessage(replyTo)
                .filter(m -> m.conversationId().equals(conversation.id()))
                .switchIfEmpty(Mono.error(new IllegalArgumentException(
                        "The message you answer is not in this conversation")))
                .then();
    }

    private String invalidAttachment(List<AttachmentInput> files) {
        if (files.size() > props.getMaxAttachments()) {
            return "at most " + props.getMaxAttachments() + " files per message";
        }
        for (AttachmentInput f : files) {
            if (f.fileRef() == null || f.fileRef().isBlank() || f.fileName() == null || f.fileName().isBlank()
                    || f.mimeType() == null || f.mimeType().isBlank()) {
                return "each file needs fileRef, fileName and mimeType";
            }
            if (f.sizeBytes() < 0 || f.sizeBytes() > props.getMaxAttachmentBytes()) {
                return "a file must not exceed " + props.getMaxAttachmentBytes() + " bytes";
            }
            String mime = f.mimeType().strip().toLowerCase(Locale.ROOT);
            if (props.getAllowedMimePrefixes().stream().noneMatch(mime::startsWith)) {
                return "file type not allowed: " + f.mimeType();
            }
        }
        return null;
    }

    /** Live event, external service, notifications — in that order; none of them can fail the stored message. */
    private Mono<ChatMessageView> publish(Conversation conversation, List<ParticipantRef> participants, Message saved,
                                          UUID caller) {
        return views.of(conversation, saved).flatMap(view -> {
            hub.publish(conversation.contextType(), conversation.contextId(), conversation.threadId(),
                    ChatEvent.message(view));
            // a code never leaves the platform: not even the sealed token goes to an external chat service (D-270)
            Mono<Void> external = saved.kind() == MessageKind.CODE ? Mono.empty()
                    : tell(provider.messagePosted(conversation, saved), "messagePosted");
            return external
                    .then(notifyParticipants(conversation, participants, caller, view))
                    .thenReturn(view);
        });
    }

    @Override
    public Mono<ChatMessageView> postSystem(String contextType, UUID contextId, UUID threadId, String content) {
        return postSystem(contextType, contextId, threadId, null, Map.of(), content);
    }

    /** Warning given to the author when the content filter changed the text they typed (D-343). */
    public static final String CONTENT_MASKED = "CONTENT_MASKED";
    private static final java.util.regex.Pattern SYSTEM_CODE = java.util.regex.Pattern.compile("[A-Z][A-Z0-9_]{1,59}");
    private static final int MAX_SYSTEM_PARAMS = 10;
    private static final int MAX_SYSTEM_PARAM_LENGTH = 200;

    @Override
    public Mono<ChatMessageView> postSystem(String contextType, UUID contextId, UUID threadId, String code,
                                            Map<String, String> params, String fallbackText) {
        String text = fallbackText == null ? "" : fallbackText.strip();
        if (text.isEmpty() || text.length() > Message.MAX_LENGTH) {
            return Mono.error(new IllegalArgumentException("content must be 1.." + Message.MAX_LENGTH + " characters"));
        }
        if (code != null && !SYSTEM_CODE.matcher(code).matches()) {
            return Mono.error(new IllegalArgumentException("system code must be upper case letters, digits and _ (2..60)"));
        }
        Map<String, String> values = params == null ? Map.of() : params;
        if (values.size() > MAX_SYSTEM_PARAMS || values.entrySet().stream().anyMatch(e -> e.getKey() == null
                || e.getValue() == null || e.getKey().length() > 40 || e.getValue().length() > MAX_SYSTEM_PARAM_LENGTH)) {
            return Mono.error(new IllegalArgumentException("system params: at most " + MAX_SYSTEM_PARAMS
                    + " non-null entries, key up to 40 and value up to " + MAX_SYSTEM_PARAM_LENGTH + " characters"));
        }
        return store.findOrCreate(contextType, contextId, threadId, List.of()).flatMap(conversation -> {
            if (!conversation.isOpen()) {
                return Mono.<ChatMessageView>error(new ResponseStatusException(HttpStatus.CONFLICT,
                        "This conversation is closed"));
            }
            Message message = new Message(UUID.randomUUID(), conversation.id(), Message.SYSTEM_SENDER,
                    Message.SYSTEM_ROLE, text, Instant.now(), null, null, MessageKind.SYSTEM, null, null, null,
                    code, code == null ? Map.of() : values);
            return store.saveMessage(message).then(store.participants(conversation.id()).collectList())
                    .flatMap(participants -> publish(conversation, participants, message, Message.SYSTEM_SENDER));
        });
    }

    /** A notification is a courtesy: its failure never fails the message that was stored. */
    private Mono<Void> notifyParticipants(Conversation conversation, List<ParticipantRef> participants, UUID caller,
                                          ChatMessageView view) {
        return store.mutedBy(conversation.id()).defaultIfEmpty(Set.of()).flatMapMany(muted ->
                        Flux.fromIterable(participants).filter(p -> !p.userId().equals(caller)
                                && !muted.contains(p.userId())))
                .concatMap(p -> tell(notifier.newMessage(new ChatNotifier.NewMessage(conversation.contextType(),
                        conversation.contextId(), conversation.id(), p.userId(), caller, fullName(view),
                        preview(view))), "notify"))
                .then();
    }

    private static String fullName(ChatMessageView v) {
        return ((v.senderFirstName() != null ? v.senderFirstName() : "") + " "
                + (v.senderLastName() != null ? v.senderLastName() : "")).strip();
    }

    private static String preview(ChatMessageView v) {
        String text = v.content().isBlank() && !v.attachments().isEmpty() ? "📎 " + v.attachments().get(0).fileName()
                : v.content();
        return text.length() > 80 ? text.substring(0, 80) + "…" : text;
    }

    /** Runs a side effect whose failure is logged and swallowed. */
    private Mono<Void> tell(Mono<Void> effect, String what) {
        return Mono.defer(() -> effect == null ? Mono.<Void>empty() : effect).onErrorResume(e -> {
            log.warn("Chat {} failed: {}", what, e.toString());
            return Mono.empty();
        });
    }

    // ── acting on a message ─────────────────────────────────────────────

    private Mono<Message> messageOrNotFound(UUID messageId) {
        return store.findMessage(messageId)
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "No message " + messageId)));
    }

    @Override
    public Mono<ChatMessageView> edit(UUID messageId, UUID caller, String content) {
        String text = content == null ? "" : content.strip();
        if (text.length() > Message.MAX_LENGTH) {
            return Mono.error(new IllegalArgumentException(
                    "content must not exceed " + Message.MAX_LENGTH + " characters"));
        }
        return messageOrNotFound(messageId).flatMap(message -> {
            if (!caller.equals(message.senderId()) || message.kind() == MessageKind.SYSTEM
                    || message.kind() == MessageKind.CODE) {
                return Mono.<ChatMessageView>error(new AccessDeniedException("Only the author may edit a message"));
            }
            if (text.isEmpty() && message.kind() == MessageKind.TEXT) {
                return Mono.<ChatMessageView>error(new IllegalArgumentException("content must not be blank"));
            }
            if (message.isRemoved()) {
                return Mono.<ChatMessageView>error(new ResponseStatusException(HttpStatus.CONFLICT,
                        "A removed message cannot be edited"));
            }
            if (message.createdAt().plus(props.getEditWindow()).isBefore(Instant.now())) {
                return Mono.<ChatMessageView>error(new ResponseStatusException(HttpStatus.CONFLICT,
                        "A message can only be edited for " + props.getEditWindow().toMinutes() + " minutes"));
            }
            return store.findById(message.conversationId()).flatMap(conversation ->
                    store.reportedMessages(conversation.id()).flatMap(reported -> {
                        if (reported.contains(messageId)) {
                            return Mono.<ChatMessageView>error(new ResponseStatusException(HttpStatus.CONFLICT,
                                    "A reported message is kept as evidence until an administrator rules"));
                        }
                        return (text.isEmpty() ? Mono.just("")
                                : filter.screen(conversation.contextType(), conversation.contextId(), caller, text))
                                .flatMap(screened -> {
                                    Instant now = Instant.now();
                                    Message edited = message.withContent(screened, now);
                                    return store.edit(messageId, screened, now)
                                            .then(views.of(conversation, edited))
                                            .flatMap(view -> {
                                                hub.publish(conversation.contextType(), conversation.contextId(),
                                                        conversation.threadId(), ChatEvent.edited(view));
                                                return tell(provider.messageEdited(conversation, edited),
                                                        "messageEdited")
                                                        .thenReturn(text.isEmpty() || text.equals(screened) ? view
                                                                : view.withWarning(CONTENT_MASKED));
                                            });
                                });
                    }));
        });
    }

    @Override
    public Mono<Boolean> react(UUID messageId, UUID caller, String emoji) {
        String e = emoji == null ? "" : emoji.strip();
        if (e.isEmpty() || e.length() > props.getMaxEmojiLength()) {
            return Mono.error(new IllegalArgumentException(
                    "emoji must be 1.." + props.getMaxEmojiLength() + " characters"));
        }
        return participantMessage(messageId, caller).flatMap(pair -> {
            if (pair.message().isRemoved()) {
                return Mono.<Boolean>error(new ResponseStatusException(HttpStatus.CONFLICT,
                        "A removed message cannot be reacted to"));
            }
            return store.toggleReaction(messageId, caller, e).flatMap(present ->
                    views.of(pair.conversation(), pair.message()).doOnNext(v -> hub.publish(
                                    pair.conversation().contextType(), pair.conversation().contextId(),
                                    pair.conversation().threadId(), ChatEvent.reaction(v, caller)))
                            .thenReturn(present));
        });
    }

    @Override
    public Mono<Void> pin(UUID messageId, UUID caller, boolean pinned) {
        return participantMessage(messageId, caller).flatMap(pair -> {
            if (pair.message().isRemoved()) {
                return Mono.<Void>error(new ResponseStatusException(HttpStatus.CONFLICT,
                        "A removed message cannot be pinned"));
            }
            Instant now = Instant.now();
            return store.setPinned(messageId, caller, pinned, now).then(Mono.defer(() -> {
                Message updated = pair.message().withPinnedAt(pinned ? now : null);
                return views.of(pair.conversation(), updated).doOnNext(v -> hub.publish(
                        pair.conversation().contextType(), pair.conversation().contextId(),
                        pair.conversation().threadId(), ChatEvent.pinned(v, caller))).then();
            }));
        });
    }

    private record Located(Message message, Conversation conversation) {
    }

    /** A message of a conversation the caller takes part in. */
    private Mono<Located> participantMessage(UUID messageId, UUID caller) {
        return messageOrNotFound(messageId).flatMap(message ->
                store.isParticipant(message.conversationId(), caller).flatMap(participant -> participant
                        ? store.findById(message.conversationId()).map(c -> new Located(message, c))
                        : Mono.<Located>error(new AccessDeniedException(
                                "Only a participant may act on a message of this conversation"))));
    }

    @Override
    public Mono<Void> deleteOwn(UUID messageId, UUID caller) {
        return messageOrNotFound(messageId).flatMap(message -> {
            if (!caller.equals(message.senderId())) {
                return Mono.<Void>error(new AccessDeniedException("Only the author may remove a message"));
            }
            if (message.isRemoved()) {
                return Mono.<Void>error(new ResponseStatusException(HttpStatus.CONFLICT, "Message already removed"));
            }
            return store.findById(message.conversationId()).flatMap(conversation ->
                    store.reportedMessages(conversation.id()).flatMap(reported -> {
                        if (reported.contains(messageId)) {
                            return Mono.<Void>error(new ResponseStatusException(HttpStatus.CONFLICT,
                                    "A reported message is kept as evidence until an administrator rules"));
                        }
                        Instant now = Instant.now();
                        return store.markRemoved(messageId, caller, now).flatMap(done -> {
                            Message gone = message.removed(now);
                            return views.of(conversation, gone).doOnNext(v -> hub.publish(
                                            conversation.contextType(), conversation.contextId(),
                                            conversation.threadId(), ChatEvent.removed(v)))
                                    .then(tell(provider.messageRemoved(conversation, gone), "messageRemoved"));
                        });
                    }));
        });
    }

    @Override
    public Mono<Void> report(UUID messageId, UUID caller, String reason) {
        if (reason == null || reason.isBlank()) {
            return Mono.error(new IllegalArgumentException("A reason is mandatory"));
        }
        return messageOrNotFound(messageId).flatMap(message -> {
            if (caller.equals(message.senderId())) {
                return Mono.<Void>error(new IllegalArgumentException("You cannot report your own message"));
            }
            return store.isParticipant(message.conversationId(), caller).flatMap(participant -> {
                if (!participant) {
                    return Mono.<Void>error(new AccessDeniedException(
                            "Only a participant may report a message of this conversation"));
                }
                return store.saveReport(new MessageReport(UUID.randomUUID(), messageId, caller, reason.strip(),
                                MessageReport.OPEN, Instant.now(), null, null, null))
                        .onErrorMap(DataIntegrityViolationException.class, e ->
                                new ResponseStatusException(HttpStatus.CONFLICT, "You already reported this message"))
                        .then();
            });
        });
    }

    // ── presence in the conversation ────────────────────────────────────

    @Override
    public Mono<Long> markRead(String contextType, UUID contextId, UUID caller, UUID with) {
        return access(contextType, contextId, caller, with).flatMap(access ->
                store.find(contextType, contextId, access.threadId())
                        .flatMap(found -> store.findOrCreate(contextType, contextId, access.threadId(),
                                access.participants()))
                        .flatMap(conversation -> {
                            Instant now = Instant.now();
                            return store.markRead(conversation.id(), caller, now).doOnNext(n -> {
                                if (n > 0) {
                                    hub.publish(contextType, contextId, access.threadId(), ChatEvent.read(caller, now));
                                }
                            });
                        })
                        .defaultIfEmpty(0L));
    }

    @Override
    public Mono<Void> typing(String contextType, UUID contextId, UUID caller, UUID with) {
        return access(contextType, contextId, caller, with)
                .doOnNext(access -> hub.publish(contextType, contextId, access.threadId(), ChatEvent.typing(caller)))
                .then();
    }

    @Override
    public Mono<Flux<ChatEvent>> openStream(String contextType, UUID contextId, UUID caller, UUID with) {
        return access(contextType, contextId, caller, with)
                .map(access -> hub.subscribe(contextType, contextId, access.threadId()));
    }

    // ── the caller's own view ───────────────────────────────────────────

    @Override
    public Flux<ChatThreadView> threads(String contextType, UUID contextId, UUID caller) {
        return policies.forContext(contextType)
                .flatMapMany(p -> p.threads(contextType, contextId, caller))
                .concatMap(ref -> store.find(contextType, contextId, ref.threadId())
                        .flatMap(conversation -> Mono.zip(
                                        store.lastMessage(conversation.id()).flatMap(m -> views.of(conversation, m))
                                                .map(Optional::of).defaultIfEmpty(Optional.empty()),
                                        store.unread(conversation.id(), caller).defaultIfEmpty(0L))
                                .map(t -> new ChatThreadView(ref.key(), ref.threadId(), t.getT1().orElse(null),
                                        t.getT2())))
                        .defaultIfEmpty(new ChatThreadView(ref.key(), ref.threadId(), null, 0L)));
    }

    @Override
    public Flux<InboxItem> inbox(UUID caller, Boolean archived, int page, int size) {
        return store.inbox(caller, archived, page, size).concatMap(conversation -> Mono.zip(
                        store.lastMessage(conversation.id()).flatMap(m -> views.of(conversation, m))
                                .map(Optional::of).defaultIfEmpty(Optional.empty()),
                        store.unread(conversation.id(), caller).defaultIfEmpty(0L))
                .map(t -> new InboxItem(conversation.id(), conversation.contextType(), conversation.contextId(),
                        conversation.threadId(), conversation.status().name(), conversation.lastMessageAt(),
                        t.getT1().orElse(null), t.getT2())));
    }

    @Override
    public Mono<Long> inboxCount(UUID caller, Boolean archived) {
        return store.inboxCount(caller, archived);
    }

    @Override
    public Mono<Long> totalUnread(UUID caller) {
        return store.totalUnread(caller);
    }

    @Override
    public Mono<Void> setMuted(String contextType, UUID contextId, UUID caller, UUID with, boolean muted) {
        return access(contextType, contextId, caller, with)
                .flatMap(access -> store.findOrCreate(contextType, contextId, access.threadId(), access.participants()))
                .flatMap(conversation -> store.setMuted(conversation.id(), caller, muted));
    }

    @Override
    public Mono<Void> setArchived(String contextType, UUID contextId, UUID caller, UUID with, boolean archived) {
        return access(contextType, contextId, caller, with)
                .flatMap(access -> store.findOrCreate(contextType, contextId, access.threadId(), access.participants()))
                .flatMap(conversation -> store.setArchived(conversation.id(), caller, archived));
    }

    @Override
    public Mono<Void> block(UUID caller, UUID blocked) {
        if (blocked == null || blocked.equals(caller)) {
            return Mono.error(new IllegalArgumentException("You cannot block yourself"));
        }
        return store.block(caller, blocked);
    }

    @Override
    public Mono<Void> unblock(UUID caller, UUID blocked) {
        return store.unblock(caller, blocked);
    }

    @Override
    public Flux<UUID> blocked(UUID caller) {
        return store.blockedBy(caller);
    }
}
