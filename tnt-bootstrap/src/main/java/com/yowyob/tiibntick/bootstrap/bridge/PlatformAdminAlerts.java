package com.yowyob.tiibntick.bootstrap.bridge;

import com.yowyob.tiibntick.common.tenant.PlatformTenant;
import com.yowyob.tiibntick.core.actor.application.port.in.IResolveActorIdentityUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.IInAppInboxUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.ISendNotificationUseCase;
import com.yowyob.tiibntick.core.notify.domain.enums.NotificationChannel;
import com.yowyob.tiibntick.core.notify.domain.vo.NotificationModel;
import com.yowyob.tiibntick.core.roles.application.port.out.IPlatformAdminAlertPort;
import com.yowyob.tiibntick.core.roles.domain.model.PlatformRoleGrant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Alerts on every TNT_ADMIN grant or revocation, so that a suspicious grant is seen at once. Bridges tnt-roles-core
 * (L1) and tnt-notify-core (L3) here, in the assembly module, since neither may depend on the other for this.
 *
 * <ul>
 *   <li>Decision D-172: an <b>e-mail</b> to the beneficiary and to the first administrators.</li>
 *   <li>Maintainer directive of 2026-11-27 (decision log, section 1): the owner also gets an automatic <b>in-app message</b> (Kernel
 *       inbox, D-157), and both are written in the owner's <b>own language</b>.</li>
 *   <li>Maintainer directive of 2026-12-13: the beneficiary gets the in-app message too, and an e-mail is only sent to an
 *       address the Core really has (see below).</li>
 * </ul>
 *
 * <p><b>Why an address is needed.</b> The Kernel refuses an e-mail addressed by account id alone ("Email delivery
 * requires a recipientAddress", proved on kernel-core-dev on 2026-12-12: contract check K20 is negative), and it offers
 * no way to read another person's address (no by-id actor read, contacts refused to the application key, the account
 * only through {@code /api/users/me}). The Core keeps none. So an e-mail is sent only to:
 * <ul>
 *   <li>the <b>beneficiary</b>, at the address the granting administrator typed in the request (never stored);</li>
 *   <li>the <b>owner</b>, when the owner is the one making the request: the address is read from the owner's own
 *       account with the caller's bearer (recovery address first, because that is the mailbox in use).</li>
 * </ul>
 * A person with no address gets the in-app message only, and the missing address is logged: an alert is never lost
 * silently. The in-app message needs no address (Kernel inbox, by account id).
 *
 * <p>Language: never chosen here. Both channels resolve each recipient's per-account preference
 * ({@code i18n.user_language_preference}, the same rule as every notification); the platform default applies only
 * when the account has none. The beneficiary and the owner may therefore read the same event in two languages.
 *
 * <p>Best-effort: a failure is logged and never undoes the grant.
 *
 * @author MANFOUO Braun
 */
@Slf4j
@Component
public class PlatformAdminAlerts implements IPlatformAdminAlertPort {

    static final String GRANTED = "notify.roles.platform_admin.granted";
    static final String REVOKED = "notify.roles.platform_admin.revoked";
    /** Inbox tag of the platform's own messages (not a product's). */
    static final String INBOX_APPLICATION = "tiibntick-admin";

    private final ObjectProvider<ISendNotificationUseCase> notifications;
    private final ObjectProvider<IInAppInboxUseCase> inbox;
    private final ObjectProvider<IResolveActorIdentityUseCase> identity;

    public PlatformAdminAlerts(ObjectProvider<ISendNotificationUseCase> notifications,
                               ObjectProvider<IInAppInboxUseCase> inbox,
                               ObjectProvider<IResolveActorIdentityUseCase> identity) {
        this.notifications = notifications;
        this.inbox = inbox;
        this.identity = identity;
    }

    /** The multi-channel notifier; with it the alert is one critical message per person (inbox, live, push, e-mail). */
    private com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase notifier;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    void setNotifier(com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase notifier) {
        this.notifier = notifier;
    }

    @Override
    public Mono<Void> granted(PlatformRoleGrant grant, Collection<UUID> firstAdminUserIds) {
        return alert(GRANTED, grant, firstAdminUserIds, Context.none());
    }

    @Override
    public Mono<Void> revoked(PlatformRoleGrant grant, Collection<UUID> firstAdminUserIds) {
        return alert(REVOKED, grant, firstAdminUserIds, Context.none());
    }

    @Override
    public Mono<Void> granted(PlatformRoleGrant grant, Collection<UUID> firstAdminUserIds, Context context) {
        return alert(GRANTED, grant, firstAdminUserIds, context);
    }

    @Override
    public Mono<Void> revoked(PlatformRoleGrant grant, Collection<UUID> firstAdminUserIds, Context context) {
        return alert(REVOKED, grant, firstAdminUserIds, context);
    }

    private Mono<Void> alert(String templateKey, PlatformRoleGrant g, Collection<UUID> owners, Context context) {
        Context ctx = context == null ? Context.none() : context;
        if (notifier != null) {
            return addresses(g, owners, ctx).flatMap(addresses -> critical(templateKey, g, owners, addresses));
        }
        return addresses(g, owners, ctx)
                .flatMap(addresses -> emails(templateKey, g, owners, addresses))
                .then(inboxMessages(templateKey, g, owners));
    }

    /**
     * A grant of platform power is critical: the inbox, the live channel and a push always (never skipped for
     * presence), the e-mail when an address is known. No WhatsApp or SMS: the Kernel gives no one's phone but the
     * caller's own, and a number typed in the request is not collected for this.
     */
    private Mono<Void> critical(String templateKey, PlatformRoleGrant g, Collection<UUID> owners, Map<UUID, String> addresses) {
        Set<UUID> recipients = new LinkedHashSet<>();
        if (owners != null && !owners.isEmpty()) {
            recipients.addAll(owners);
        } else {
            log.warn("TNT_ADMIN alert {} for {}: no first administrator configured, no message for them",
                    templateKey, g.userId());
        }
        recipients.add(g.userId());
        String tenant = PlatformTenant.id().toString();
        Map<String, String> metadata = Map.of("grantId", g.id().toString(), "event", templateKey);
        return Flux.fromIterable(recipients)
                .concatMap(r -> notifier.notifyUser(new com.yowyob.tiibntick.core.notify.application.port.in
                                .INotifyUserUseCase.UserNotification(tenant, null, r, INBOX_APPLICATION, templateKey,
                                params(g), com.yowyob.tiibntick.core.notify.application.port.in.INotifyUserUseCase
                                .Kind.CRITICAL, new com.yowyob.tiibntick.core.notify.application.port.in
                                .INotifyUserUseCase.Contact(addresses.get(r), null), metadata))
                        .doOnError(e -> log.warn("TNT_ADMIN alert {} to {} not sent: {}", templateKey, r, e.getMessage()))
                        .onErrorResume(e -> Mono.empty())
                        .then())
                .then();
    }

    /**
     * The addresses the Core really has, by account id. Never fails: an address that cannot be read is simply absent.
     * The address typed for the beneficiary wins over anything read from an account.
     */
    private Mono<Map<UUID, String>> addresses(PlatformRoleGrant g, Collection<UUID> owners, Context ctx) {
        Map<UUID, String> known = new LinkedHashMap<>();
        if (ctx.beneficiaryEmail() != null && !ctx.beneficiaryEmail().isBlank()) {
            known.put(g.userId(), ctx.beneficiaryEmail().trim());
        }
        IResolveActorIdentityUseCase resolver = identity.getIfAvailable();
        UUID owner = ctx.callerUserId();
        boolean ownerMakesTheRequest = owner != null && owners != null && owners.contains(owner);
        if (!ownerMakesTheRequest || known.containsKey(owner) || resolver == null) {
            return Mono.just(known);
        }
        // the caller's bearer is in the Reactor context of the request: it reads the caller's own account
        return resolver.resolveCurrentMailbox()
                .doOnNext(mail -> known.put(owner, mail))
                .onErrorResume(e -> {
                    log.warn("TNT_ADMIN alert: the owner's own address could not be read ({}), in-app message only",
                            e.getMessage());
                    return Mono.empty();
                })
                .then(Mono.fromSupplier(() -> known));
    }

    private Mono<Void> emails(String templateKey, PlatformRoleGrant g, Collection<UUID> owners, Map<UUID, String> addresses) {
        Set<UUID> recipients = new LinkedHashSet<>();
        recipients.add(g.userId());
        if (owners != null) {
            recipients.addAll(owners);
        }
        ISendNotificationUseCase sender = notifications.getIfAvailable();
        if (sender == null) {
            return Mono.empty();
        }
        // no language hint: notify resolves each recipient's account language (default only when none is stored)
        NotificationModel model = NotificationModel.of(templateKey, null, params(g));
        String tenant = PlatformTenant.id().toString();
        return Flux.fromIterable(recipients)
                .concatMap(r -> {
                    String address = addresses.get(r);
                    if (address == null) {
                        log.warn("TNT_ADMIN alert {} for account {}: no e-mail address known, in-app message only "
                                + "(the Kernel cannot send an e-mail from an account id)", templateKey, r);
                        return Mono.<Void>empty();
                    }
                    return sender.send(tenant, null, r.toString(), address, model, NotificationChannel.EMAIL)
                            .doOnError(e -> log.warn("TNT_ADMIN e-mail {} to {} not sent: {}", templateKey, r, e.getMessage()))
                            .onErrorResume(e -> Mono.empty())
                            .then();
                })
                .then();
    }

    /** The in-app message goes to the first administrators and to the beneficiary; it needs no address (Kernel inbox, by account id). */
    private Mono<Void> inboxMessages(String templateKey, PlatformRoleGrant g, Collection<UUID> owners) {
        IInAppInboxUseCase messages = inbox.getIfAvailable();
        if (owners == null || owners.isEmpty()) {
            log.warn("TNT_ADMIN alert {} for {}: no first administrator configured, no in-app message for them",
                    templateKey, g.userId());
        }
        if (messages == null) {
            return Mono.empty();
        }
        Set<UUID> recipients = new LinkedHashSet<>();
        if (owners != null) {
            recipients.addAll(owners);
        }
        recipients.add(g.userId());
        Map<String, String> metadata = Map.of("grantId", g.id().toString(), "event", templateKey);
        return Flux.fromIterable(recipients)
                .concatMap(r -> messages.sendLocalized(r, INBOX_APPLICATION, templateKey, params(g), null, metadata)
                        .doOnError(e -> log.warn("TNT_ADMIN in-app message {} to {} not sent: {}",
                                templateKey, r, e.getMessage()))
                        .onErrorResume(e -> Mono.empty())
                        .then())
                .then();
    }

    static Map<String, Object> params(PlatformRoleGrant g) {
        Map<String, Object> p = new LinkedHashMap<>();
        p.put("userId", g.userId().toString());
        p.put("grantKind", g.kind().name());
        p.put("grantedBy", g.grantedBy().toString());
        p.put("sourceTenantId", g.sourceTenantId().toString());
        p.put("revokedBy", g.revokedBy() == null ? "-" : g.revokedBy().toString());
        p.put("reason", g.revokeReason() == null ? "-" : g.revokeReason());
        return p;
    }
}
