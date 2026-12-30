package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import java.util.UUID;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Reactive R2DBC repository for DeliveryNeed entity.
 */
public interface DeliveryNeedRepository extends ReactiveCrudRepository<DeliveryNeed, UUID> {

    Flux<DeliveryNeed> findAllByUserId(UUID userId);

    Flux<DeliveryNeed> findAllByTargetRelayPointIdIn(java.util.Collection<UUID> targetRelayPointIds);

    Mono<DeliveryNeed> findFirstByAnnouncementId(UUID announcementId);

    @org.springframework.data.r2dbc.repository.Query("""
            SELECT * FROM delivery_needs
            WHERE recipient_mode = 'SURPRISE_DISCREET' AND reveal_at IS NOT NULL AND reveal_at <= :now
              AND recipient_informed_at IS NULL
            ORDER BY reveal_at LIMIT :limit""")
    Flux<DeliveryNeed> findRevealDue(@org.springframework.data.repository.query.Param("now") java.time.OffsetDateTime now,
                                    @org.springframework.data.repository.query.Param("limit") int limit);

    /** Every row in a fixed order (newest first, then the identifier): a window of it never overlaps the next. */
    @org.springframework.data.r2dbc.repository.Query("SELECT * FROM delivery_needs ORDER BY created_at DESC NULLS LAST, id")
    Flux<DeliveryNeed> findAllOrdered();
}
