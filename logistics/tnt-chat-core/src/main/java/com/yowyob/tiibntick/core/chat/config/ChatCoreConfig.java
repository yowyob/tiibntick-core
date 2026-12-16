package com.yowyob.tiibntick.core.chat.config;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.chat.adapter.out.noop.NoOpChatAuthorDirectory;
import com.yowyob.tiibntick.core.chat.adapter.out.noop.NoOpChatContentFilter;
import com.yowyob.tiibntick.core.chat.adapter.out.noop.NoOpChatNotifier;
import com.yowyob.tiibntick.core.chat.adapter.out.noop.NoOpChatProvider;
import com.yowyob.tiibntick.core.chat.adapter.out.persistence.ChatAdminQueryAdapter;
import com.yowyob.tiibntick.core.chat.adapter.out.persistence.ChatR2dbcStore;
import com.yowyob.tiibntick.core.chat.application.port.in.ChatUseCase;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatAdminQueryPort;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatAuthorDirectory;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatContentFilter;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatNotifier;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatParticipationPolicy;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatProviderPort;
import com.yowyob.tiibntick.core.chat.application.port.out.ChatStore;
import com.yowyob.tiibntick.core.chat.application.service.ChatHub;
import com.yowyob.tiibntick.core.chat.application.service.ChatModerationService;
import com.yowyob.tiibntick.core.chat.application.service.ChatPolicyRegistry;
import com.yowyob.tiibntick.core.chat.application.service.ChatProperties;
import com.yowyob.tiibntick.core.chat.application.service.ChatService;
import com.yowyob.tiibntick.core.chat.application.service.ChatViews;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.r2dbc.core.DatabaseClient;

/**
 * Wiring of {@code tnt-chat-core}. Every outbound port has a default that a product module overrides by declaring its
 * own bean: the store (Postgres), the author directory, the notifier and the external-service seam
 * ({@link ChatProviderPort}). The one thing a product must supply is a {@link ChatParticipationPolicy} for each kind
 * of context it opens conversations for — without one the context is refused.
 */
@Configuration
@EnableConfigurationProperties
@ComponentScan(basePackages = "com.yowyob.tiibntick.core.chat.adapter.in.web")
public class ChatCoreConfig {

    @Bean
    @ConditionalOnMissingBean(ChatStore.class)
    public ChatStore chatStore(DatabaseClient db) {
        return new ChatR2dbcStore(db);
    }

    @Bean
    @ConditionalOnMissingBean(ChatAdminQueryPort.class)
    public ChatAdminQueryPort chatAdminQueryPort(DatabaseClient db) {
        return new ChatAdminQueryAdapter(db);
    }

    @Bean
    @ConditionalOnMissingBean(ChatAuthorDirectory.class)
    public ChatAuthorDirectory chatAuthorDirectory() {
        return new NoOpChatAuthorDirectory();
    }

    @Bean
    @ConditionalOnMissingBean(ChatNotifier.class)
    public ChatNotifier chatNotifier() {
        return new NoOpChatNotifier();
    }

    @Bean
    @ConditionalOnMissingBean(ChatProviderPort.class)
    public ChatProviderPort chatProviderPort() {
        return new NoOpChatProvider();
    }

    @Bean
    @ConditionalOnMissingBean(ChatContentFilter.class)
    public ChatContentFilter chatContentFilter() {
        return new NoOpChatContentFilter();
    }

    /** {@code tnt.chat.*}: attachment limits, edit window, anti-spam rate, page sizes. */
    @Bean
    @ConfigurationProperties(prefix = "tnt.chat")
    @ConditionalOnMissingBean(ChatProperties.class)
    public ChatProperties chatProperties() {
        return new ChatProperties();
    }

    @Bean
    @ConditionalOnMissingBean(ChatHub.class)
    public ChatHub chatHub() {
        return new ChatHub();
    }

    @Bean
    @ConditionalOnMissingBean(ChatPolicyRegistry.class)
    public ChatPolicyRegistry chatPolicyRegistry(ObjectProvider<ChatParticipationPolicy> policies) {
        return new ChatPolicyRegistry(policies.orderedStream().toList());
    }

    @Bean
    @ConditionalOnMissingBean(ChatViews.class)
    public ChatViews chatViews(ChatAuthorDirectory authors, ChatStore store) {
        return new ChatViews(authors, store);
    }

    @Bean
    @ConditionalOnMissingBean(ChatUseCase.class)
    public ChatService chatService(ChatStore store, ChatPolicyRegistry policies, ChatHub hub, ChatViews views,
                                   ChatNotifier notifier, ChatProviderPort provider, ChatContentFilter filter,
                                   ChatProperties props) {
        return new ChatService(store, policies, hub, views, notifier, provider, filter, props);
    }

    @Bean
    @ConditionalOnMissingBean(ChatModerationService.class)
    public ChatModerationService chatModerationService(ChatStore store, ChatHub hub, ChatViews views,
                                                       ChatProviderPort provider,
                                                       ObjectProvider<IAdminActionRecorder> journal) {
        ChatModerationService service = new ChatModerationService(store, hub, views, provider);
        service.setJournal(journal.getIfAvailable());
        return service;
    }
}
