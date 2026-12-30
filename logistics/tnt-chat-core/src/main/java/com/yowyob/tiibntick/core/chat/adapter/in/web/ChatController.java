package com.yowyob.tiibntick.core.chat.adapter.in.web;

import jakarta.validation.Valid;
import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatDtos.CountResponse;
import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatDtos.EditRequest;
import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatDtos.EventResponse;
import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatDtos.FlagRequest;
import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatDtos.InboxResponse;
import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatDtos.MessageResponse;
import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatDtos.PostMessageRequest;
import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatDtos.ReactionRequest;
import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatDtos.ReactionResponse;
import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatDtos.ReadResponse;
import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatDtos.ReportRequest;
import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatDtos.ThreadResponse;
import com.yowyob.tiibntick.core.chat.application.port.in.ChatUseCase;
import com.yowyob.tiibntick.core.chat.application.port.in.ChatUseCase.AttachmentInput;
import com.yowyob.tiibntick.core.chat.application.port.in.ChatUseCase.NewMessage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * The chat for any product: conversations attached to a context ({@code contextType} + {@code contextId}). Who may
 * use a conversation is the product's policy for that context type; the author is always the authenticated caller.
 * {@code with} names the other side when a context has several conversations (a client picks one of the people who
 * answered); it is ignored for someone who has only one.
 */
@RestController
@RequestMapping("/api/v1/chat")
@Tag(name = "Chat", description = "Conversations attached to a business context")
public class ChatController {

    static final Duration HEARTBEAT = Duration.ofSeconds(25);

    private final ChatUseCase chat;

    public ChatController(ChatUseCase chat) {
        this.chat = chat;
    }

    private static UUID caller(TntSecurityContext ctx) {
        if (ctx == null || ctx.userId() == null) {
            throw new AccessDeniedException("Authentication required");
        }
        return ctx.userId();
    }

    private static String type(String contextType) {
        return contextType.trim().toUpperCase(Locale.ROOT);
    }

    // ── a conversation ──────────────────────────────────────────────────

    @Operation(summary = "Messages of a conversation, oldest first",
            description = "Without paging parameters the whole conversation. With limit (max 200), before (ISO instant: "
                    + "older history) or q (text search) a page: the newest `limit` messages matching, oldest first.")
    @GetMapping("/{contextType}/{contextId}/messages")
    public Flux<MessageResponse> list(@PathVariable String contextType, @PathVariable UUID contextId,
                                      @RequestParam(required = false) UUID with,
                                      @RequestParam(required = false) Integer limit,
                                      @RequestParam(required = false) Instant before,
                                      @RequestParam(required = false) String q,
                                      @CurrentUser(required = false) TntSecurityContext ctx) {
        return Flux.defer(() -> (limit == null && before == null && (q == null || q.isBlank())
                ? chat.list(type(contextType), contextId, caller(ctx), with)
                : chat.page(type(contextType), contextId, caller(ctx), with, before, limit, q)))
                .map(MessageResponse::of);
    }

    @Operation(summary = "Post a message",
            description = "Text, files (already uploaded: reference only) and/or the id of the message answered. "
                    + "400 when empty, over 2000 characters or a file is refused; 403 when blocked; 409 when closed; "
                    + "429 when writing too fast.")
    @PostMapping("/{contextType}/{contextId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<MessageResponse> post(@PathVariable String contextType, @PathVariable UUID contextId,
                                      @RequestParam(required = false) UUID with,
                                      @Valid @RequestBody PostMessageRequest request,
                                      @CurrentUser(required = false) TntSecurityContext ctx) {
        return Mono.defer(() -> {
            List<AttachmentInput> files = request.attachments() == null ? List.of() : request.attachments().stream()
                    .map(a -> new AttachmentInput(a.fileRef(), a.fileName(), a.mimeType(), a.sizeBytes())).toList();
            return chat.post(type(contextType), contextId, caller(ctx), with,
                    new NewMessage(request.content(), request.replyTo(), files));
        }).map(MessageResponse::of);
    }

    @Operation(summary = "Pinned messages of a conversation")
    @GetMapping("/{contextType}/{contextId}/pinned")
    public Flux<MessageResponse> pinned(@PathVariable String contextType, @PathVariable UUID contextId,
                                        @RequestParam(required = false) UUID with,
                                        @CurrentUser(required = false) TntSecurityContext ctx) {
        return Flux.defer(() -> chat.pinned(type(contextType), contextId, caller(ctx), with))
                .map(MessageResponse::of);
    }

    @Operation(summary = "The caller has seen the other parties' messages (read receipt)")
    @PostMapping("/{contextType}/{contextId}/read")
    public Mono<ReadResponse> read(@PathVariable String contextType, @PathVariable UUID contextId,
                                   @RequestParam(required = false) UUID with,
                                   @CurrentUser(required = false) TntSecurityContext ctx) {
        return Mono.defer(() -> chat.markRead(type(contextType), contextId, caller(ctx), with))
                .map(ReadResponse::new);
    }

    @Operation(summary = "Ephemeral typing signal (never stored)")
    @PostMapping("/{contextType}/{contextId}/typing")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> typing(@PathVariable String contextType, @PathVariable UUID contextId,
                             @RequestParam(required = false) UUID with,
                             @CurrentUser(required = false) TntSecurityContext ctx) {
        return Mono.defer(() -> chat.typing(type(contextType), contextId, caller(ctx), with));
    }

    @Operation(summary = "Conversations of a context the caller takes part in",
            description = "With the last message and the unread count of each.")
    @GetMapping("/{contextType}/{contextId}/threads")
    public Flux<ThreadResponse> threads(@PathVariable String contextType, @PathVariable UUID contextId,
                                        @CurrentUser(required = false) TntSecurityContext ctx) {
        return Flux.defer(() -> chat.threads(type(contextType), contextId, caller(ctx))).map(ThreadResponse::of);
    }

    @Operation(summary = "Live events of a conversation (SSE)",
            description = "message | read | typing | edited | removed | reaction | pinned | closed | reopened. The "
                    + "access check runs before the stream opens: a stranger gets 403. A comment every 25 s keeps "
                    + "proxies from closing it.")
    @GetMapping(value = "/{contextType}/{contextId}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Mono<ResponseEntity<Flux<ServerSentEvent<EventResponse>>>> stream(
            @PathVariable String contextType, @PathVariable UUID contextId,
            @RequestParam(required = false) UUID with, @CurrentUser(required = false) TntSecurityContext ctx) {
        return Mono.defer(() -> chat.openStream(type(contextType), contextId, caller(ctx), with)).map(live -> {
            Flux<ServerSentEvent<EventResponse>> events = live.map(e -> ServerSentEvent
                    .<EventResponse>builder(EventResponse.of(e)).event(e.type()).build());
            Flux<ServerSentEvent<EventResponse>> heartbeat = Flux.interval(HEARTBEAT)
                    .map(i -> ServerSentEvent.<EventResponse>builder().comment("keep-alive").build());
            return ResponseEntity.ok().contentType(MediaType.TEXT_EVENT_STREAM).body(
                    Flux.merge(Flux.just(ServerSentEvent.<EventResponse>builder().comment("connected").build()),
                            events, heartbeat));
        });
    }

    @Operation(summary = "Mute or unmute a conversation", description = "A muted conversation sends no notification.")
    @PutMapping("/{contextType}/{contextId}/mute")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> mute(@PathVariable String contextType, @PathVariable UUID contextId,
                           @RequestParam(required = false) UUID with, @Valid @RequestBody FlagRequest request,
                           @CurrentUser(required = false) TntSecurityContext ctx) {
        return Mono.defer(() -> chat.setMuted(type(contextType), contextId, caller(ctx), with, request.value()));
    }

    @Operation(summary = "Archive or unarchive a conversation for the caller only")
    @PutMapping("/{contextType}/{contextId}/archive")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> archive(@PathVariable String contextType, @PathVariable UUID contextId,
                              @RequestParam(required = false) UUID with, @Valid @RequestBody FlagRequest request,
                              @CurrentUser(required = false) TntSecurityContext ctx) {
        return Mono.defer(() -> chat.setArchived(type(contextType), contextId, caller(ctx), with, request.value()));
    }

    // ── the caller's own view ───────────────────────────────────────────

    @Operation(summary = "Every conversation of the caller, any context, most recently active first",
            description = "archived=true|false filters on the caller's archive; header X-Total-Count carries the total.")
    @GetMapping("/inbox")
    public Mono<ResponseEntity<List<InboxResponse>>> inbox(
            @RequestParam(required = false) Boolean archived, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size, @CurrentUser(required = false) TntSecurityContext ctx) {
        return Mono.defer(() -> {
            UUID me = caller(ctx);
            return Mono.zip(chat.inbox(me, archived, page, size).map(InboxResponse::of).collectList(),
                            chat.inboxCount(me, archived))
                    .map(t -> ResponseEntity.ok().header("X-Total-Count", String.valueOf(t.getT2())).body(t.getT1()));
        });
    }

    @Operation(summary = "Unread messages over every conversation of the caller (the badge)")
    @GetMapping("/unread-count")
    public Mono<CountResponse> unreadCount(@CurrentUser(required = false) TntSecurityContext ctx) {
        return Mono.defer(() -> chat.totalUnread(caller(ctx))).map(CountResponse::new);
    }

    @Operation(summary = "People the caller blocked")
    @GetMapping("/blocks")
    public Flux<UUID> blocks(@CurrentUser(required = false) TntSecurityContext ctx) {
        return Flux.defer(() -> chat.blocked(caller(ctx)));
    }

    @Operation(summary = "Block someone", description = "They can no longer write in any conversation the caller takes part in.")
    @PutMapping("/blocks/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> block(@PathVariable UUID userId, @CurrentUser(required = false) TntSecurityContext ctx) {
        return Mono.defer(() -> chat.block(caller(ctx), userId));
    }

    @Operation(summary = "Unblock someone")
    @DeleteMapping("/blocks/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> unblock(@PathVariable UUID userId, @CurrentUser(required = false) TntSecurityContext ctx) {
        return Mono.defer(() -> chat.unblock(caller(ctx), userId));
    }

    // ── acting on a message ─────────────────────────────────────────────

    @Operation(summary = "Edit a message the caller wrote",
            description = "Within the edit window (15 min by default); not once removed or reported.")
    @PatchMapping("/messages/{messageId}")
    public Mono<MessageResponse> edit(@PathVariable UUID messageId, @Valid @RequestBody EditRequest request,
                                      @CurrentUser(required = false) TntSecurityContext ctx) {
        return Mono.defer(() -> chat.edit(messageId, caller(ctx), request.content())).map(MessageResponse::of);
    }

    @Operation(summary = "React to a message (toggle)", description = "The same emoji twice removes the reaction.")
    @PutMapping("/messages/{messageId}/reaction")
    public Mono<ReactionResponse> react(@PathVariable UUID messageId, @Valid @RequestBody ReactionRequest request,
                                        @CurrentUser(required = false) TntSecurityContext ctx) {
        return Mono.defer(() -> chat.react(messageId, caller(ctx), request.emoji())).map(ReactionResponse::new);
    }

    @Operation(summary = "Pin or unpin a message for the whole conversation")
    @PutMapping("/messages/{messageId}/pin")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> pin(@PathVariable UUID messageId, @Valid @RequestBody FlagRequest request,
                          @CurrentUser(required = false) TntSecurityContext ctx) {
        return Mono.defer(() -> chat.pin(messageId, caller(ctx), request.value()));
    }

    @Operation(summary = "Remove a message the caller wrote",
            description = "The row stays, its text is replaced. 409 when the message has an open report.")
    @DeleteMapping("/messages/{messageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteOwn(@PathVariable UUID messageId, @CurrentUser(required = false) TntSecurityContext ctx) {
        return Mono.defer(() -> chat.deleteOwn(messageId, caller(ctx)));
    }

    @Operation(summary = "Report a message to the administrators",
            description = "A participant, not the author. One report per message and reporter (409 after).")
    @PostMapping("/messages/{messageId}/report")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<Void> report(@PathVariable UUID messageId, @Valid @RequestBody ReportRequest request,
                             @CurrentUser(required = false) TntSecurityContext ctx) {
        return Mono.defer(() -> chat.report(messageId, caller(ctx), request.reason()));
    }
}
