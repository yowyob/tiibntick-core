package com.yowyob.tiibntick.core.chat;

import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatAdminController;
import com.yowyob.tiibntick.core.chat.adapter.in.web.ChatController;
import com.yowyob.tiibntick.core.chat.adapter.out.noop.NoOpChatNotifier;
import com.yowyob.tiibntick.core.chat.application.port.in.ChatUseCase;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatNotifier;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatStore;
import com.yowyob.tiibntick.core.chat.application.service.ChatModerationService;
import com.yowyob.tiibntick.core.chat.application.service.ChatProperties;
import com.yowyob.tiibntick.core.chat.config.ChatCoreConfig;
import com.yowyob.tiibntick.core.chat.support.InMemoryChatStore;
import com.yowyob.tiibntick.core.chat.support.NegotiationLikePolicy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** The module assembles itself from its auto-configuration, and every outbound port can be replaced by a product. */
@DisplayName("Chat core wiring")
class ChatCoreWiringTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ChatCoreConfig.class))
            .withBean(DatabaseClient.class, () -> mock(DatabaseClient.class));

    @Test
    @DisplayName("the auto-configuration is registered and builds the use case, moderation and both controllers")
    void assembles() {
        runner.withBean(NegotiationLikePolicy.class, () -> new NegotiationLikePolicy())
                .run(ctx -> {
                    assertThat(ctx).hasNotFailed();
                    assertThat(ctx).hasSingleBean(ChatUseCase.class);
                    assertThat(ctx).hasSingleBean(ChatModerationService.class);
                    assertThat(ctx).hasSingleBean(ChatController.class);
                    assertThat(ctx).hasSingleBean(ChatAdminController.class);
                    assertThat(ctx.getBean(ChatNotifier.class)).isInstanceOf(NoOpChatNotifier.class);
                });
    }

    @Test
    @DisplayName("a product replaces the store and the notifier by declaring its own beans")
    void productsOverride() {
        ChatNotifier mine = n -> Mono.empty();
        InMemoryChatStore store = new InMemoryChatStore();
        runner.withBean(ChatNotifier.class, () -> mine).withBean(ChatStore.class, () -> store)
                .run(ctx -> {
                    assertThat(ctx).hasNotFailed();
                    assertThat(ctx.getBean(ChatNotifier.class)).isSameAs(mine);
                    assertThat(ctx.getBean(ChatStore.class)).isSameAs(store);
                });
    }

    @Test
    @DisplayName("tnt.chat.* configures the limits; a context nobody ruled on is refused")
    void propertiesAndUnknownContext() {
        runner.withPropertyValues("tnt.chat.max-messages-per-minute=7", "tnt.chat.edit-window=2m",
                        "tnt.chat.max-attachments=2").run(ctx -> {
                    ChatProperties p = ctx.getBean(ChatProperties.class);
                    assertThat(p.getMaxMessagesPerMinute()).isEqualTo(7);
                    assertThat(p.getEditWindow()).isEqualTo(Duration.ofMinutes(2));
                    assertThat(p.getMaxAttachments()).isEqualTo(2);
                    StepVerifier.create(ctx.getBean(ChatUseCase.class)
                                    .post("TICKET", UUID.randomUUID(), UUID.randomUUID(), null, "hello"))
                            .expectErrorSatisfies(e -> assertThat(e).isInstanceOf(IllegalArgumentException.class))
                            .verify();
                });
    }
}
