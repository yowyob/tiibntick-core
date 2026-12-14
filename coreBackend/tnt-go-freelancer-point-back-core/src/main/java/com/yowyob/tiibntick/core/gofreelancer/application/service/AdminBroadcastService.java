package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpClientRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.PushNotificationPort;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpNotificationTemplates;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.client.ClientStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.freelancer.FreelancerStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One message from the platform administrators to a group of people (spec 7.4 L8): the approved couriers, the active
 * clients, both, or an explicit list of users. Sent through the multi-channel layer, in each person's language, and
 * only to accounts that can still use the platform. Sobriety rules: at most {@value #MAX_RECIPIENTS} people per call,
 * only {@code INFO}, {@code IMPORTANT} or {@code CRITICAL}, a few sends at a time, and a person who appears in two
 * groups is written to once.
 */
@Service
public class AdminBroadcastService {

    public static final int MAX_RECIPIENTS = 2000;
    static final int CONCURRENCY = 8;
    static final Set<String> KINDS = Set.of("INFO", "IMPORTANT", "CRITICAL");
    static final Set<String> AUDIENCES = Set.of("FREELANCERS", "CLIENTS", "ALL", "USERS");

    private final GofpFreelancerRepository freelancers;
    private final GofpClientRepository clients;
    private final GofpUserRepository users;
    private final PushNotificationPort push;
    private IAdminActionRecorder journal;

    public AdminBroadcastService(GofpFreelancerRepository freelancers, GofpClientRepository clients,
                                 GofpUserRepository users, PushNotificationPort push) {
        this.freelancers = freelancers;
        this.clients = clients;
        this.users = users;
        this.push = push;
    }

    @Autowired(required = false)
    public void setJournal(IAdminActionRecorder journal) {
        this.journal = journal;
    }

    public Mono<Map<String, Object>> broadcast(String audience, List<UUID> userIds, String kind, String title,
                                               String message, UUID adminUserId) {
        String aud = audience == null ? "" : audience.trim().toUpperCase(Locale.ROOT);
        String k = kind == null || kind.isBlank() ? "INFO" : kind.trim().toUpperCase(Locale.ROOT);
        if (!AUDIENCES.contains(aud)) {
            return bad("audience must be one of " + AUDIENCES);
        }
        if (!KINDS.contains(k)) {
            return bad("kind must be one of " + KINDS);
        }
        if (title == null || title.isBlank() || message == null || message.isBlank()) {
            return bad("title and message are mandatory");
        }
        if (title.length() > 120 || message.length() > 1000) {
            return bad("title is limited to 120 characters and message to 1000");
        }
        if (aud.equals("USERS") && (userIds == null || userIds.isEmpty())) {
            return bad("userIds is mandatory for the USERS audience");
        }
        return recipients(aud, userIds).collectList().flatMap(all -> {
            if (all.size() > MAX_RECIPIENTS) {
                return bad("This audience has " + all.size() + " people, more than the " + MAX_RECIPIENTS
                        + " allowed per broadcast: narrow it");
            }
            Map<String, Object> params = Map.of("title", title.trim(), "message", message.trim());
            boolean needsAddress = k.equals("CRITICAL");
            return Flux.fromIterable(all)
                    .flatMap(userId -> send(userId, k, params, needsAddress), CONCURRENCY)
                    .reduce(new int[2], (acc, ok) -> {
                        acc[ok ? 0 : 1]++;
                        return acc;
                    })
                    .defaultIfEmpty(new int[2])
                    .flatMap(counts -> {
                        Map<String, Object> out = new LinkedHashMap<>();
                        out.put("audience", aud);
                        out.put("kind", k);
                        out.put("recipients", all.size());
                        out.put("sent", counts[0]);
                        out.put("failed", counts[1]);
                        return record(adminUserId, aud, k, title, out).thenReturn(out);
                    });
        });
    }

    private Mono<Boolean> send(UUID userId, String kind, Map<String, Object> params, boolean needsAddress) {
        Mono<String[]> address = needsAddress
                ? users.findByCoreUserId(userId).map(u -> new String[]{u.getEmail(), u.getPhone()})
                        .defaultIfEmpty(new String[]{null, null}).onErrorReturn(new String[]{null, null})
                : Mono.just(new String[]{null, null});
        return address.flatMap(a -> push.notifyUser(null, userId, kind, GofpNotificationTemplates.ADMIN_BROADCAST,
                        params, a[0], a[1], null))
                .thenReturn(true)
                .onErrorReturn(false);
    }

    private Flux<UUID> recipients(String audience, List<UUID> userIds) {
        Flux<UUID> source = switch (audience) {
            case "FREELANCERS" -> couriers();
            case "CLIENTS" -> customers();
            case "ALL" -> Flux.concat(couriers(), customers());
            default -> Flux.fromIterable(userIds);
        };
        return source.collect(LinkedHashSet<UUID>::new, Set::add).flatMapMany(Flux::fromIterable);
    }

    private Flux<UUID> couriers() {
        return freelancers.findAllByStatus(FreelancerStatus.APPROVED)
                .filter(f -> f.getCoreUserId() != null).map(f -> f.getCoreUserId());
    }

    private Flux<UUID> customers() {
        return clients.findAllByStatus(ClientStatus.ACTIVE)
                .filter(c -> c.getCoreUserId() != null).map(c -> c.getCoreUserId());
    }

    private Mono<Void> record(UUID admin, String audience, String kind, String title, Map<String, Object> out) {
        if (journal == null || admin == null) {
            return Mono.empty();
        }
        return journal.record(new IAdminActionRecorder.AdminAction(admin, "BROADCAST", "BROADCAST",
                UUID.randomUUID().toString(), null, title.trim(),
                Map.of("audience", audience, "kind", kind, "recipients", out.get("recipients"),
                        "sent", out.get("sent"), "failed", out.get("failed"))));
    }

    private static <T> Mono<T> bad(String message) {
        return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, message));
    }
}
