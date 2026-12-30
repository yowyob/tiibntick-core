package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository;

import com.yowyob.tiibntick.core.gofreelancer.domain.model.FreelancerOnboardingDocs;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;
import java.util.UUID;

public interface FreelancerOnboardingDocsRepository extends ReactiveCrudRepository<FreelancerOnboardingDocs, UUID> {
    Mono<FreelancerOnboardingDocs> findByFreelancerId(UUID freelancerId);

    /** The documents row that references a stored file, by the end of its path (audit F2: who owns this file). */
    @org.springframework.data.r2dbc.repository.Query(
            "SELECT * FROM gofreelancer_onboarding_docs WHERE cni_recto_url LIKE :pattern OR cni_verso_url LIKE :pattern"
                    + " OR photo_card_url LIKE :pattern OR commercial_register_url LIKE :pattern"
                    + " OR nui_photo_url LIKE :pattern LIMIT 1")
    Mono<FreelancerOnboardingDocs> findByStoredFile(String pattern);
}
