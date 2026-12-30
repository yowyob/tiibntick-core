package com.yowyob.tiibntick.core.notify.infrastructure.adapter.profile;

import com.yowyob.tiibntick.core.actor.application.port.out.IProfileWelcomePort;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.Contact;
import com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase.UserNotification;
import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * Second of the two welcome messages (D-262 Q6): the one specific to the profile that has just been created. It goes
 * through the automatic sending system as one {@code INFO} message {@code notify.profile.created.<kind>}: the inbox
 * and the live channel keep it, and — through the rule {@code notify.profile.created.*} seeded by the notify module —
 * the e-mail goes too when the address is known. One request, so the engine owns the retries: a failed e-mail no
 * longer prevents the on-screen notice, and nothing is lost if the Kernel is down. The first, generic message is
 * {@link com.yowyob.tiibntick.core.notify.infrastructure.adapter.account.AccountWelcomeNotificationAdapter}.
 */
@Component
public class ProfileWelcomeNotificationAdapter implements IProfileWelcomePort {

    private static final Logger log = LoggerFactory.getLogger(ProfileWelcomeNotificationAdapter.class);

    /** Label of the inbox application the welcome belongs to (the Go / POINT bell). */
    public static final String APPLICATION = "tiibntick-go";
    public static final String TEMPLATE_PREFIX = "notify.profile.created.";

    private final INotifyUserUseCase notifier;
    private final NotifyProperties properties;

    public ProfileWelcomeNotificationAdapter(INotifyUserUseCase notifier, NotifyProperties properties) {
        this.notifier = notifier;
        this.properties = properties;
    }

    @Override
    public Mono<Void> welcome(Welcome welcome) {
        String tenant = welcome.tenantId() != null
                ? welcome.tenantId().toString() : properties.getKernel().getDefaultTenantId();
        String organization = properties.getKernel().getDefaultOrganizationId();
        // "name" is mandatory in the texts; a person without a known name is greeted without one.
        Map<String, Object> params = Map.of("name", welcome.displayName() != null ? welcome.displayName() : "");
        String key = TEMPLATE_PREFIX + welcome.kind().key();
        Contact contact = new Contact(welcome.email() == null || welcome.email().isBlank() ? null : welcome.email(), null);
        return notifier.notifyUser(new UserNotification(tenant, organization, welcome.actorId(), APPLICATION, key, params,
                        INotifyUserUseCase.Kind.INFO, contact, Map.of("type", key)))
                .then()
                .onErrorResume(e -> {
                    log.warn("Profile welcome failed for actor {}: {}", welcome.actorId(), e.getMessage());
                    return Mono.empty();
                });
    }
}
