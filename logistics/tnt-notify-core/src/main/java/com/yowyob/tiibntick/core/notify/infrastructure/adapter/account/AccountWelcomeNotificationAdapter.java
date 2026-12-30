package com.yowyob.tiibntick.core.notify.infrastructure.adapter.account;

import com.yowyob.tiibntick.core.actor.application.port.out.IAccountWelcomePort;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Contact;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Kind;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * First of the two welcome messages (D-262 Q6): a very short generic one, in the person's language, sent once when the
 * platform sees the person for the first time. One {@code INFO} message (inbox + live), no e-mail: the profile welcome
 * that follows already carries one, and two e-mails for one sign-up would be noise.
 */
@Component
public class AccountWelcomeNotificationAdapter implements IAccountWelcomePort {

    private static final Logger log = LoggerFactory.getLogger(AccountWelcomeNotificationAdapter.class);

    public static final String TEMPLATE = "notify.user.welcome";
    /** Label of the inbox application the welcome belongs to (the Go / POINT bell). */
    public static final String APPLICATION = "tiibntick-go";

    private final INotifyUserUseCase notifier;
    private final NotifyProperties properties;

    public AccountWelcomeNotificationAdapter(INotifyUserUseCase notifier, NotifyProperties properties) {
        this.notifier = notifier;
        this.properties = properties;
    }

    @Override
    public Mono<Void> welcome(Registered registered) {
        String tenant = registered.tenantId() != null
                ? registered.tenantId().toString() : properties.getKernel().getDefaultTenantId();
        return notifier.notifyUser(new UserNotification(tenant, properties.getKernel().getDefaultOrganizationId(),
                        registered.userId(), APPLICATION, TEMPLATE, Map.of(), Kind.INFO, Contact.NONE,
                        Map.of("type", TEMPLATE)))
                .then()
                .onErrorResume(e -> {
                    log.warn("Account welcome failed for {}: {}", registered.userId(), e.getMessage());
                    return Mono.empty();
                });
    }
}
