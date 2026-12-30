package com.yowyob.tiibntick.core.chat.adapter;

import com.yowyob.tiibntick.core.auth.adapter.in.web.CurrentUser;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatAdminController;
import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatController;
import com.yowyob.tiibntick.core.chat.application.port.in.ChatUseCase;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatAdminQueryPort;
import com.yowyob.tiibntick.core.chat.application.service.ChatEvent;
import com.yowyob.tiibntick.core.chat.application.service.ChatMessageView;
import com.yowyob.tiibntick.core.chat.application.service.ChatModerationService;
import com.yowyob.tiibntick.core.chat.application.service.InboxItem;
import com.yowyob.tiibntick.core.chat.domain.model.Attachment;
import com.yowyob.tiibntick.common.admin.AdminPage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.reactive.BindingContext;
import org.springframework.web.reactive.result.method.HandlerMethodArgumentResolver;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The generic chat API through a real WebFlux dispatcher: JSON shapes, caller binding, headers, SSE, refusals. */
@DisplayName("Chat REST + SSE")
class ChatControllerTest {

    private static final String T = "NEGOTIATION";
    private final UUID ctx = UUID.randomUUID();
    private final UUID caller = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private final ChatUseCase chat = mock(ChatUseCase.class);
    private final ChatAdminQueryPort adminQuery = mock(ChatAdminQueryPort.class);
    private final ChatModerationService moderation = mock(ChatModerationService.class);

    @RestControllerAdvice
    public static class Advice {
        @ExceptionHandler(AccessDeniedException.class)
        public ResponseEntity<Void> denied() {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<Void> bad() {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }
    }

    private WebTestClient client() {
        HandlerMethodArgumentResolver resolver = new HandlerMethodArgumentResolver() {
            @Override public boolean supportsParameter(MethodParameter p) {
                return p.hasParameterAnnotation(CurrentUser.class) && TntSecurityContext.class.equals(p.getParameterType());
            }
            @Override public Mono<Object> resolveArgument(MethodParameter p, BindingContext b, ServerWebExchange ex) {
                String id = ex.getRequest().getHeaders().getFirst("X-Test-User");
                return id == null ? Mono.just(TntSecurityContext.anonymous())
                        : Mono.just(TntSecurityContext.builder().userId(UUID.fromString(id)).authenticated(true).build());
            }
        };
        return WebTestClient.bindToController(new ChatController(chat), new ChatAdminController(moderation, adminQuery))
                .argumentResolvers(c -> c.addCustomResolver(resolver)).controllerAdvice(new Advice()).build();
    }

    private ChatMessageView message(String text) {
        return new ChatMessageView(UUID.randomUUID(), T, ctx, UUID.randomUUID(), caller, "CLIENT", "Awa", "Ndiaye", text,
                Instant.parse("2030-01-01T10:00:00Z"), null, false, "ATTACHMENT", null, null, true,
                List.of(new Attachment(UUID.randomUUID(), UUID.randomUUID(), "minio://a.jpg", "a.jpg", "image/jpeg", 12)),
                Map.of("👍", 2L));
    }

    @Test
    @DisplayName("the context type is case-insensitive and messages carry files, reactions, pin and sender")
    void list() {
        when(chat.list(T, ctx, caller, other)).thenReturn(Flux.just(message("Bonjour")));
        client().get().uri("/api/v1/chat/negotiation/{c}/messages?with={w}", ctx, other)
                .header("X-Test-User", caller.toString()).exchange().expectStatus().isOk().expectBody()
                .jsonPath("$[0].content").isEqualTo("Bonjour").jsonPath("$[0].kind").isEqualTo("ATTACHMENT")
                .jsonPath("$[0].pinned").isEqualTo(true).jsonPath("$[0].attachments[0].fileName").isEqualTo("a.jpg")
                .jsonPath("$[0].reactions['👍']").isEqualTo(2).jsonPath("$[0].sender.firstName").isEqualTo("Awa")
                .jsonPath("$[0].readAt").doesNotExist();
    }

    @Test
    @DisplayName("a structured system message exposes systemCode and systemParams next to its readable content")
    void systemCodeOnTheWire() {
        ChatMessageView sys = new ChatMessageView(UUID.randomUUID(), T, ctx, UUID.randomUUID(), new UUID(0, 0), "SYSTEM",
                null, null, "Code de livraison transmis par la plateforme.", Instant.parse("2030-01-01T10:00:00Z"), null,
                false, "SYSTEM", null, null, false, List.of(), Map.of(), "CODE_SENT", Map.of("kind", "DELIVERY"));
        when(chat.list(T, ctx, caller, other)).thenReturn(Flux.just(sys, message("Bonjour")));
        client().get().uri("/api/v1/chat/negotiation/{c}/messages?with={w}", ctx, other)
                .header("X-Test-User", caller.toString()).exchange().expectStatus().isOk().expectBody()
                .jsonPath("$[0].content").isEqualTo("Code de livraison transmis par la plateforme.")
                .jsonPath("$[0].systemCode").isEqualTo("CODE_SENT").jsonPath("$[0].systemParams.kind").isEqualTo("DELIVERY")
                .jsonPath("$[1].systemCode").doesNotExist();
    }

    @Test
    @DisplayName("paging parameters switch to the paged read")
    void paged() {
        Instant before = Instant.parse("2030-01-01T09:00:00Z");
        when(chat.page(T, ctx, caller, null, before, 20, "prix")).thenReturn(Flux.just(message("prix 5000")));
        client().get().uri("/api/v1/chat/NEGOTIATION/{c}/messages?limit=20&before=2030-01-01T09:00:00Z&q=prix", ctx)
                .header("X-Test-User", caller.toString()).exchange().expectStatus().isOk().expectBody()
                .jsonPath("$[0].content").isEqualTo("prix 5000");
    }

    @Test
    @DisplayName("POST reads text, reply and files from the body, never the author")
    void post() {
        UUID reply = UUID.randomUUID();
        when(chat.post(eq(T), eq(ctx), eq(caller), eq(other), any(ChatUseCase.NewMessage.class)))
                .thenReturn(Mono.just(message("voici")));
        client().post().uri("/api/v1/chat/NEGOTIATION/{c}/messages?with={w}", ctx, other)
                .header("X-Test-User", caller.toString()).contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"content\":\"voici\",\"replyTo\":\"" + reply + "\",\"senderId\":\"" + UUID.randomUUID()
                        + "\",\"attachments\":[{\"fileRef\":\"minio://a.jpg\",\"fileName\":\"a.jpg\","
                        + "\"mimeType\":\"image/jpeg\",\"sizeBytes\":12}]}")
                .exchange().expectStatus().isCreated();
        ArgumentCaptor<ChatUseCase.NewMessage> sent = ArgumentCaptor.forClass(ChatUseCase.NewMessage.class);
        verify(chat).post(eq(T), eq(ctx), eq(caller), eq(other), sent.capture());
        assertThat(sent.getValue().content()).isEqualTo("voici");
        assertThat(sent.getValue().replyTo()).isEqualTo(reply);
        assertThat(sent.getValue().attachments()).singleElement()
                .satisfies(a -> assertThat(a.fileName()).isEqualTo("a.jpg"));
    }

    @Test
    @DisplayName("the inbox carries X-Total-Count; the unread badge is a number")
    void inbox() {
        InboxItem item = new InboxItem(UUID.randomUUID(), T, ctx, other, "OPEN", Instant.now(), message("dernier"), 3);
        when(chat.inbox(caller, null, 0, 20)).thenReturn(Flux.just(item));
        when(chat.inboxCount(caller, null)).thenReturn(Mono.just(42L));
        when(chat.totalUnread(caller)).thenReturn(Mono.just(7L));
        client().get().uri("/api/v1/chat/inbox").header("X-Test-User", caller.toString()).exchange()
                .expectStatus().isOk().expectHeader().valueEquals("X-Total-Count", "42").expectBody()
                .jsonPath("$[0].unread").isEqualTo(3).jsonPath("$[0].lastMessage.content").isEqualTo("dernier");
        client().get().uri("/api/v1/chat/unread-count").header("X-Test-User", caller.toString()).exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.count").isEqualTo(7);
    }

    @Test
    @DisplayName("message actions are wired: edit, react, pin, block, report, delete")
    void messageActions() {
        UUID id = UUID.randomUUID();
        when(chat.edit(id, caller, "corrigé")).thenReturn(Mono.just(message("corrigé")));
        when(chat.react(id, caller, "👍")).thenReturn(Mono.just(true));
        when(chat.pin(id, caller, true)).thenReturn(Mono.empty());
        when(chat.block(caller, other)).thenReturn(Mono.empty());
        when(chat.report(id, caller, "abusif")).thenReturn(Mono.empty());
        when(chat.deleteOwn(id, caller)).thenReturn(Mono.empty());
        WebTestClient c = client();
        c.patch().uri("/api/v1/chat/messages/{id}", id).header("X-Test-User", caller.toString())
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{\"content\":\"corrigé\"}").exchange()
                .expectStatus().isOk();
        c.put().uri("/api/v1/chat/messages/{id}/reaction", id).header("X-Test-User", caller.toString())
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{\"emoji\":\"👍\"}").exchange()
                .expectStatus().isOk().expectBody().jsonPath("$.present").isEqualTo(true);
        c.put().uri("/api/v1/chat/messages/{id}/pin", id).header("X-Test-User", caller.toString())
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{\"value\":true}").exchange()
                .expectStatus().isNoContent();
        c.put().uri("/api/v1/chat/blocks/{u}", other).header("X-Test-User", caller.toString()).exchange()
                .expectStatus().isNoContent();
        c.post().uri("/api/v1/chat/messages/{id}/report", id).header("X-Test-User", caller.toString())
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{\"reason\":\"abusif\"}").exchange()
                .expectStatus().isCreated();
        c.delete().uri("/api/v1/chat/messages/{id}", id).header("X-Test-User", caller.toString()).exchange()
                .expectStatus().isNoContent();
    }

    @Test
    @DisplayName("anonymous and refused callers get 403, invalid input 400")
    void refusals() {
        client().get().uri("/api/v1/chat/NEGOTIATION/{c}/messages", ctx).exchange().expectStatus().isForbidden();
        client().get().uri("/api/v1/chat/inbox").exchange().expectStatus().isForbidden();
        when(chat.list(any(), any(), any(), any())).thenReturn(Flux.error(new AccessDeniedException("no")));
        client().get().uri("/api/v1/chat/NEGOTIATION/{c}/messages", ctx).header("X-Test-User", caller.toString())
                .exchange().expectStatus().isForbidden();
        when(chat.openStream(any(), any(), any(), any())).thenReturn(Mono.error(new AccessDeniedException("no")));
        client().get().uri("/api/v1/chat/NEGOTIATION/{c}/stream", ctx).accept(MediaType.TEXT_EVENT_STREAM)
                .header("X-Test-User", caller.toString()).exchange().expectStatus().isForbidden();
        when(chat.post(any(), any(), any(), any(), any(ChatUseCase.NewMessage.class)))
                .thenReturn(Mono.error(new IllegalArgumentException("blank")));
        client().post().uri("/api/v1/chat/NEGOTIATION/{c}/messages", ctx).header("X-Test-User", caller.toString())
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{\"content\":\" \"}").exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("the stream is text/event-stream with named events")
    void stream() {
        when(chat.openStream(T, ctx, caller, null)).thenReturn(Mono.just(Flux.just(ChatEvent.typing(other))));
        var result = client().get().uri("/api/v1/chat/NEGOTIATION/{c}/stream", ctx).accept(MediaType.TEXT_EVENT_STREAM)
                .header("X-Test-User", caller.toString()).exchange().expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM)
                .returnResult(new org.springframework.core.ParameterizedTypeReference<
                        org.springframework.http.codec.ServerSentEvent<String>>() {});
        var events = result.getResponseBody().filter(e -> e.event() != null).take(1).collectList().block();
        assertThat(events).singleElement().satisfies(e -> {
            assertThat(e.event()).isEqualTo("typing");
            assertThat(e.data()).contains("\"actorId\":\"" + other + "\"");
        });
    }

    @Test
    @DisplayName("admin lists carry X-Total-Count and the reason travels to the journaled calls")
    void admin() {
        when(adminQuery.conversations("OPEN", T, null, null, "x", 0, 20))
                .thenReturn(Mono.just(new AdminPage(List.of(Map.of("id", "c1")), 5)));
        when(adminQuery.stats()).thenReturn(Mono.just(Map.of("open_reports", 2L)));
        UUID cid = UUID.randomUUID();
        when(moderation.close(eq(cid), eq(caller), eq("litige"))).thenReturn(Mono.just(Map.of("status", "CLOSED")));
        WebTestClient c = client();
        c.get().uri("/api/v1/admin/chat/conversations?status=OPEN&contextType=NEGOTIATION&q=x")
                .header("X-Test-User", caller.toString()).exchange().expectStatus().isOk()
                .expectHeader().valueEquals("X-Total-Count", "5").expectBody().jsonPath("$[0].id").isEqualTo("c1");
        c.get().uri("/api/v1/admin/chat/stats").exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.open_reports").isEqualTo(2);
        c.post().uri("/api/v1/admin/chat/conversations/{id}/close?reason=litige", cid)
                .header("X-Test-User", caller.toString()).exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.status").isEqualTo("CLOSED");
    }
}
