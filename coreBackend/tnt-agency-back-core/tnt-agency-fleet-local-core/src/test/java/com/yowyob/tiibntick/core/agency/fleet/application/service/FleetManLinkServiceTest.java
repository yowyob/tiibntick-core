package com.yowyob.tiibntick.core.agency.fleet.application.service;

import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.common.exception.TntValidationException;
import com.yowyob.tiibntick.core.agency.fleet.adapter.out.persistence.FleetManLinkR2dbcRepository;
import com.yowyob.tiibntick.core.agency.fleet.adapter.out.persistence.entity.FleetManLinkEntity;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyAccessGuard;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FleetManLinkServiceTest {

    private final FleetManLinkR2dbcRepository links = mock(FleetManLinkR2dbcRepository.class);
    private final AgencyAccessGuard access = mock(AgencyAccessGuard.class);
    private final FleetManLinkService service = new FleetManLinkService(links, access);
    private final UUID tenant = UUID.randomUUID(), agency = UUID.randomUUID();

    @Test
    void theLinkHoldsARefreshTokenSoANonMemberReadsAndChangesNothing() {
        when(access.requireMember(tenant, agency)).thenReturn(Mono.error(new ResponseStatusException(HttpStatus.FORBIDDEN, "no")));
        StepVerifier.create(service.get(tenant, agency)).expectError(ResponseStatusException.class).verify();
        StepVerifier.create(service.findOptional(tenant, agency)).expectError(ResponseStatusException.class).verify();
        StepVerifier.create(service.upsert(tenant, agency, new FleetManLinkService.UpsertInput("u", "f", "a@b.c", "tok", null)))
                .expectError(ResponseStatusException.class).verify();
        verify(links, never()).findByAgencyIdAndTenantId(any(), any());
        verify(links, never()).save(any());
    }

    @Test
    void aMemberWithoutALinkGetsANotFound() {
        when(access.requireMember(tenant, agency)).thenReturn(Mono.empty());
        when(links.findByAgencyIdAndTenantId(agency, tenant)).thenReturn(Mono.empty());
        StepVerifier.create(service.get(tenant, agency)).expectError(TntNotFoundException.class).verify();
    }

    @Test
    void upsertNeedsAFleetAndAnEmail() {
        StepVerifier.create(service.upsert(tenant, agency, new FleetManLinkService.UpsertInput("u", " ", "a@b.c", null, null)))
                .expectError(TntValidationException.class).verify();
        StepVerifier.create(service.upsert(tenant, agency, new FleetManLinkService.UpsertInput("u", "f", "", null, null)))
                .expectError(TntValidationException.class).verify();
    }

    @Test
    void aFirstUpsertCreatesAnActiveLinkAndASecondOneKeepsTheStoredTokenWhenNoneIsSent() {
        when(access.requireMember(tenant, agency)).thenReturn(Mono.empty());
        when(links.findByAgencyIdAndTenantId(agency, tenant)).thenReturn(Mono.empty());
        when(links.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        StepVerifier.create(service.upsert(tenant, agency, new FleetManLinkService.UpsertInput("u", "f1", "a@b.c", "enc", null)))
                .assertNext(l -> {
                    assertThat(l.status()).isEqualTo("ACTIVE");
                    assertThat(l.fleetmanFleetId()).isEqualTo("f1");
                }).verifyComplete();

        FleetManLinkEntity existing = new FleetManLinkEntity();
        existing.setAgencyId(agency);
        existing.setTenantId(tenant);
        existing.setRefreshTokenEnc("stored");
        existing.setStatus("ACTIVE");
        when(links.findByAgencyIdAndTenantId(agency, tenant)).thenReturn(Mono.just(existing));
        StepVerifier.create(service.upsert(tenant, agency, new FleetManLinkService.UpsertInput("u2", "f2", "n@b.c", null, "SUSPENDED")))
                .assertNext(l -> {
                    assertThat(l.refreshTokenEnc()).isEqualTo("stored");
                    assertThat(l.status()).isEqualTo("SUSPENDED");
                    assertThat(l.fleetmanFleetId()).isEqualTo("f2");
                }).verifyComplete();
    }
}
