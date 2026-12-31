package com.yowyob.tiibntick.core.gofreelancer.adapter.out.chat;

import com.yowyob.tiibntick.core.chat.application.port.out.ChatParticipationPolicy;
import com.yowyob.tiibntick.core.chat.domain.model.ChatAccess;
import com.yowyob.tiibntick.core.chat.domain.model.ParticipantRef;
import com.yowyob.tiibntick.core.chat.domain.model.ThreadRef;
import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryQueryUseCase;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.DeliveryAnnouncement;
import com.yowyob.tiibntick.core.delivery.domain.model.entity.AnnouncementResponse;
import com.yowyob.tiibntick.core.gofreelancer.application.service.TenantContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * Who may use the negotiation conversation of an announcement (chat context {@value #CONTEXT_TYPE}).
 *
 * <p>The context is the announcement; a conversation (thread) is the pair (announcement, delivery person): the client
 * opens one per delivery person who answered, and a delivery person only ever sees their own, never the offers of
 * competitors. The thread id is the delivery person's user id (their actor id). The announcement is looked up by its
 * own id: the Go marketplace is not tenant-scoped, so nothing here depends on the caller's tenant.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NegotiationParticipationPolicy implements ChatParticipationPolicy {

    public static final String CONTEXT_TYPE = "NEGOTIATION";
    public static final String CLIENT = "CLIENT";
    public static final String FREELANCER = "FREELANCER";

    private final DeliveryQueryUseCase deliveryQuery;

    @Override
    public boolean supports(String contextType) {
        return CONTEXT_TYPE.equals(contextType);
    }

    @Override
    public Mono<ChatAccess> authorize(String contextType, UUID announcementId, UUID caller, UUID withDeliveryPerson) {
        return announcement(announcementId).flatMap(found -> {
            if (caller.equals(found.announcement().getClientId())) {
                if (withDeliveryPerson == null) {
                    // The delivery person's screen never names anybody. A caller who is the client of the announcement and
                    // also answered it (one account playing both roles) is on the answering side, not an unknown client.
                    return answeringAccess(found, caller)
                            .onErrorResume(AccessDeniedException.class, notAnswerer -> clientAccess(found, null));
                }
                return clientAccess(found, withDeliveryPerson);
            }
            return answeringAccess(found, caller);
        });
    }

    @Override
    public Flux<ThreadRef> threads(String contextType, UUID announcementId, UUID caller) {
        return announcement(announcementId).flatMapMany(found -> {
            boolean isClient = caller.equals(found.announcement().getClientId());
            return Flux.fromIterable(found.announcement().getResponses())
                    .map(AnnouncementResponse::getDeliveryPersonId)
                    .distinct()
                    .concatMap(person -> actorOf(found.tenantId(), person)
                            .map(actor -> new ThreadRef(person, actor)))
                    .filter(ref -> isClient || ref.threadId().equals(caller))
                    .switchIfEmpty(isClient ? Flux.empty() : Flux.error(new AccessDeniedException(
                            "Only the client and the delivery persons who answered may use this conversation")));
        });
    }

    private record Found(UUID tenantId, DeliveryAnnouncement announcement) {
    }

    private Mono<Found> announcement(UUID announcementId) {
        return Mono.defer(() -> deliveryQuery.findAnnouncementTenantId(announcementId))
                .defaultIfEmpty(TenantContextHolder.marketTenant())
                .flatMap(tenantId -> deliveryQuery.findAnnouncementById(tenantId, announcementId)
                        .switchIfEmpty(Mono.error(new IllegalArgumentException(
                                "Announcement not found: " + announcementId)))
                        .map(a -> new Found(tenantId, a)));
    }

    private Mono<ChatAccess> clientAccess(Found found, UUID withDeliveryPerson) {
        if (withDeliveryPerson == null) {
            return Mono.error(new IllegalArgumentException("deliveryPersonId is required to open a conversation"));
        }
        boolean answered = found.announcement().getResponses().stream()
                .map(AnnouncementResponse::getDeliveryPersonId).anyMatch(withDeliveryPerson::equals);
        if (!answered) {
            return Mono.error(new AccessDeniedException("This delivery person has not answered the announcement"));
        }
        UUID client = found.announcement().getClientId();
        return actorOf(found.tenantId(), withDeliveryPerson).map(actor -> new ChatAccess(CLIENT, actor,
                List.of(new ParticipantRef(client, CLIENT), new ParticipantRef(actor, FREELANCER))));
    }

    private Mono<ChatAccess> answeringAccess(Found found, UUID caller) {
        return Flux.fromIterable(found.announcement().getResponses())
                .map(AnnouncementResponse::getDeliveryPersonId)
                .concatMap(person -> actorOf(found.tenantId(), person).map(caller::equals))
                .any(Boolean::booleanValue)
                .flatMap(answering -> answering
                        ? Mono.just(new ChatAccess(FREELANCER, caller, List.of(
                                new ParticipantRef(found.announcement().getClientId(), CLIENT),
                                new ParticipantRef(caller, FREELANCER))))
                        : Mono.<ChatAccess>error(new AccessDeniedException(
                                "Only the client and the delivery persons who answered may use this conversation")));
    }

    /** User id behind a delivery person id; an id that cannot be resolved is its own (never matches a caller). */
    private Mono<UUID> actorOf(UUID tenantId, UUID deliveryPersonId) {
        return deliveryQuery.resolveActorIdForDeliveryPerson(tenantId, deliveryPersonId)
                .onErrorResume(e -> {
                    log.warn("Cannot resolve the actor of delivery person {}: {}", deliveryPersonId, e.getMessage());
                    return Mono.just(deliveryPersonId);
                });
    }
}
