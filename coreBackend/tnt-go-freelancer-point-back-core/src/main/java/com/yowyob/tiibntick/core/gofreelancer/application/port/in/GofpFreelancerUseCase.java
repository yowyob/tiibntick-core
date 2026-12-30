package com.yowyob.tiibntick.core.gofreelancer.application.port.in;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.freelancer.FreelancerStatus;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Inbound port for GofpFreelancer operations.
 */
public interface GofpFreelancerUseCase {

    Mono<GofpFreelancer> createOrUpdate(GofpFreelancer freelancer);

    /**
     * The caller's own courier profile (audit 2026-12-25, F1): the row is found by the caller's account, never by an id
     * of the body; only the identity-neutral fields of the body are copied (names, registers, addresses); counters,
     * quota, activity, rate and subscription are never taken from the body. A {@code coreFreelancerId} already held by
     * another account is refused ({@link org.springframework.security.access.AccessDeniedException}).
     */
    Mono<GofpFreelancer> createOrUpdateOwn(GofpFreelancer body, UUID callerUserId);

    Mono<GofpFreelancer> findById(UUID id);

    Mono<GofpFreelancer> findByCoreFreelancerId(UUID coreFreelancerId);

    Mono<GofpFreelancer> findByCoreUserId(UUID coreUserId);

    Flux<GofpFreelancer> findAll();

    Flux<GofpFreelancer> findByStatus(FreelancerStatus status);

    Flux<GofpFreelancer> findActiveApproved();

    Mono<GofpFreelancer> updateStatus(UUID id, FreelancerStatus status);

    Mono<GofpFreelancer> setActive(UUID id, Boolean active);

    /** Updates GPS position. */
    Mono<GofpFreelancer> updateLocation(UUID coreFreelancerId, Float lat, Float lng);

    /** Records a failed delivery and updates metrics. */
    Mono<GofpFreelancer> recordFailedDelivery(UUID coreFreelancerId);

    /** Records a successful delivery and updates metrics. */
    Mono<GofpFreelancer> recordSuccessfulDelivery(UUID coreFreelancerId);

    Mono<Void> delete(UUID id);
}
