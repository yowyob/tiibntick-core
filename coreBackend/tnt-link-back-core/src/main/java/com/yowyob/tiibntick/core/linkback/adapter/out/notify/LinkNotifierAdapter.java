package com.yowyob.tiibntick.core.linkback.adapter.out.notify;

import com.yowyob.tiibntick.core.linkback.application.port.out.ILinkNotifier;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Contact;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

/** Link's messages go through the notification module, in the recipient's own language (templates in the i18n kernel). */
@Slf4j
@Component
public class LinkNotifierAdapter implements ILinkNotifier {

    private final ObjectProvider<INotifyUserUseCase> notifier;

    public LinkNotifierAdapter(ObjectProvider<INotifyUserUseCase> notifier) {
        this.notifier = notifier;
    }

    @Override
    public Mono<Void> notify(UUID tenantId, UUID recipientId, String templateKey, Map<String, Object> params, boolean actionable) {
        INotifyUserUseCase use = notifier.getIfAvailable();
        if (use == null || recipientId == null) {
            return Mono.empty();
        }
        return use.notifyUser(new UserNotification(tenantId.toString(), null, recipientId, "tiibntick-link", templateKey,
                        params, actionable ? Kind.IMPORTANT : Kind.INFO, Contact.NONE, null))
                .onErrorResume(e -> {
                    log.warn("Link notification {} to {} failed: {}", templateKey, recipientId, e.toString());
                    return Mono.empty();
                })
                .then();
    }
}
