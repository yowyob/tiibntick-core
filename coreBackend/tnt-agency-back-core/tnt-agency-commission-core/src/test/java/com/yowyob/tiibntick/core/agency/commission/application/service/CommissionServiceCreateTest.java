package com.yowyob.tiibntick.core.agency.commission.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.agency.commission.adapter.out.persistence.CommissionRecordR2dbcRepository;
import com.yowyob.tiibntick.core.agency.commission.adapter.out.persistence.entity.CommissionRecordEntity;
import com.yowyob.tiibntick.core.agency.commission.application.mapper.CommissionMapper;
import com.yowyob.tiibntick.core.agency.commission.domain.CommissionRecord;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRegistryR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.entity.AgencyRegistryEntity;
import com.yowyob.tiibntick.core.agency.workforce.adapter.out.persistence.DelivererR2dbcRepository;
import com.yowyob.tiibntick.core.agency.workforce.adapter.out.persistence.entity.DelivererEntity;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@DisplayName("Commission creation (LMA-026)")
class CommissionServiceCreateTest {

    private static final UUID TENANT = UUID.randomUUID(), AGENCY = UUID.randomUUID(), DELIVERER = UUID.randomUUID(), MISSION = UUID.randomUUID();

    private final CommissionRecordR2dbcRepository commissions = mock(CommissionRecordR2dbcRepository.class);
    private CommissionService service;

    @BeforeEach
    void setUp() {
        AgencyRegistryR2dbcRepository agencies = mock(AgencyRegistryR2dbcRepository.class);
        DelivererR2dbcRepository deliverers = mock(DelivererR2dbcRepository.class);
        when(agencies.findByIdAndTenantId(AGENCY, TENANT)).thenReturn(Mono.just(mock(AgencyRegistryEntity.class)));
        when(deliverers.findByIdAndTenantId(DELIVERER, TENANT)).thenReturn(Mono.just(mock(DelivererEntity.class)));
        when(commissions.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        var guard = mock(com.yowyob.tiibntick.core.agency.org.application.service.AgencyAccessGuard.class);
        when(guard.requireMember(any(), any())).thenReturn(Mono.empty());
        service = new CommissionService(commissions, agencies, deliverers, guard);
    }

    private CommissionService.CreateInput input(UUID mission) {
        return new CommissionService.CreateInput(TENANT, AGENCY, DELIVERER, mission, BigDecimal.valueOf(5000), "XAF");
    }

    @Test
    @DisplayName("a mission is paid one commission per deliverer: the second call returns the first and saves nothing")
    void secondCallReturnsTheFirst() {
        when(commissions.findByMissionIdAndDelivererIdAndTenantId(MISSION, DELIVERER, TENANT)).thenReturn(Flux.empty());
        var first = service.create(input(MISSION)).block();
        assertThat(first).isNotNull();
        verify(commissions, times(1)).save(any());

        CommissionRecord existing = CommissionRecord.create(first.id(), TENANT, AGENCY, DELIVERER, MISSION, BigDecimal.valueOf(5000), "XAF", Instant.now());
        CommissionRecordEntity entity = CommissionMapper.toEntity(existing);
        when(commissions.findByMissionIdAndDelivererIdAndTenantId(MISSION, DELIVERER, TENANT)).thenReturn(Flux.just(entity));

        StepVerifier.create(service.create(input(MISSION))).assertNext(again -> assertThat(again.id()).isEqualTo(first.id())).verifyComplete();
        verify(commissions, times(1)).save(any());
    }

    @Test
    @DisplayName("a commission without a mission is still created (manual commission)")
    void commissionWithoutMission() {
        StepVerifier.create(service.create(input(null))).expectNextCount(1).verifyComplete();
        verify(commissions, never()).findByMissionIdAndDelivererIdAndTenantId(any(), any(), any());
    }
}
