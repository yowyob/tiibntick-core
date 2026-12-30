package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Reactive R2DBC repository for GofpFreelancer entity.
 */
public interface GofpFreelancerR2dbcRepository extends ReactiveCrudRepository<GofpFreelancer, UUID> {

    Mono<GofpFreelancer> findByCoreFreelancerId(UUID coreFreelancerId);

    Mono<GofpFreelancer> findByCoreUserId(UUID coreUserId);


    Flux<GofpFreelancer> findAllByIsActive(Boolean isActive);


    /** Every row in a fixed order (newest first, then the identifier): a window of it never overlaps the next. */
    @org.springframework.data.r2dbc.repository.Query("SELECT * FROM gofp_freelancers ORDER BY created_at DESC NULLS LAST, id")
    Flux<GofpFreelancer> findAllOrdered();
}
