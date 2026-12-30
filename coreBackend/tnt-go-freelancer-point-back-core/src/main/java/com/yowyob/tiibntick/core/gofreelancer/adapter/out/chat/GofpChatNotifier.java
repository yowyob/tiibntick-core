package com.yowyob.tiibntick.core.gofreelancer.adapter.out.chat;

import com.yowyob.tiibntick.core.chat.application.port.out.ChatNotifier;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.PushNotificationPort;
import com.yowyob.tiibntick.core.gofreelancer.application.service.TenantContextHolder;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpNotificationTemplates;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Tells the other party of a negotiation that a message arrived: a chat message is real time, not a record, so the
 * live channel, plus a push only when the person is away. Other chat contexts, if any, are not Go's to notify.
 */
@Component
@RequiredArgsConstructor
public class GofpChatNotifier implements ChatNotifier {

    private final PushNotificationPort push;

    @Override
    public Mono<Void> newMessage(NewMessage notice) {
        if (!NegotiationParticipationPolicy.CONTEXT_TYPE.equals(notice.contextType())
                && !ParcelParticipationPolicy.CONTEXT_TYPE.equals(notice.contextType())) {
            return Mono.empty();
        }
        String who = notice.senderName() == null ? "" : notice.senderName();
        return push.notifyUser(TenantContextHolder.marketTenant(), notice.recipientId(), "LIVE",
                who.isEmpty() ? GofpNotificationTemplates.CHAT_NEW_MESSAGE
                        : GofpNotificationTemplates.CHAT_NEW_MESSAGE_FROM,
                who.isEmpty() ? Map.of("preview", notice.preview())
                        : Map.of("sender", who, "preview", notice.preview()),
                null, null, null);
    }
}
