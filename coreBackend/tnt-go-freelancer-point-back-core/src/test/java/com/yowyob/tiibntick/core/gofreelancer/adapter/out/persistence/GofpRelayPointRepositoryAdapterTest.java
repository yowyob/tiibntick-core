package com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence;

import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.GofpRelayPointR2dbcRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("relay points of an owner: a missing owner id matches nothing")
class GofpRelayPointRepositoryAdapterTest {

    private final GofpRelayPointR2dbcRepository r2dbc = mock(GofpRelayPointR2dbcRepository.class);
    private final GofpRelayPointRepositoryAdapter adapter = new GofpRelayPointRepositoryAdapter(r2dbc);

    @Test
    @DisplayName("null owner id: no query at all, so no point without an owner leaks into someone's list")
    void nullOwnerMatchesNothing() {
        StepVerifier.create(adapter.findAllByCoreFreelancerId(null)).verifyComplete();
        verifyNoInteractions(r2dbc);
    }

    @Test
    @DisplayName("a real owner id is looked up as before")
    void realOwnerIsQueried() {
        UUID owner = UUID.randomUUID();
        GofpRelayPoint point = new GofpRelayPoint();
        when(r2dbc.findAllByCoreFreelancerId(owner)).thenReturn(Flux.just(point));
        StepVerifier.create(adapter.findAllByCoreFreelancerId(owner)).expectNext(point).verifyComplete();
    }
}
