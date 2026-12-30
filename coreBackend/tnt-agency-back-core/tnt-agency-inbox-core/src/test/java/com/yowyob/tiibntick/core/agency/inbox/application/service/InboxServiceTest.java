package com.yowyob.tiibntick.core.agency.inbox.application.service;

import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.core.agency.inbox.adapter.out.persistence.AgencyNotificationR2dbcRepository;
import com.yowyob.tiibntick.core.agency.inbox.adapter.out.persistence.entity.NotificationEntity;
import com.yowyob.tiibntick.core.agency.inbox.domain.AgencyNotification;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyAccessGuard;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class InboxServiceTest {

    private final AgencyNotificationR2dbcRepository repo = mock(AgencyNotificationR2dbcRepository.class);
    private final AgencyAccessGuard access = mock(AgencyAccessGuard.class);
    private final InboxService service = new InboxService(repo, access);
    private final UUID tenant = UUID.randomUUID(), agency = UUID.randomUUID();

    private static ResponseStatusException forbidden() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "not a member");
    }

    private NotificationEntity row(UUID id, boolean read) {
        NotificationEntity e = new NotificationEntity();
        e.setId(id);
        e.setTenantId(tenant);
        e.setAgencyId(agency);
        e.setType("info");
        e.setEventType("MISSION_ASSIGNED");
        e.setTitle("t");
        e.setBody("b");
        e.setRead(read);
        e.setCreatedAt(Instant.now());
        return e;
    }

    @Test
    void aMemberCreatesAnUnreadNotificationWithTheUiTypeOfItsEvent() {
        when(access.requireMember(tenant, agency)).thenReturn(Mono.empty());
        when(repo.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        StepVerifier.create(service.create(new InboxService.CreateInput(tenant, agency, "HUB_ALERT", "Hub plein", "corps", null)))
                .assertNext(n -> {
                    assertThat(n.read()).isFalse();
                    assertThat(n.type()).isEqualTo("warning");
                    assertThat(n.eventType()).isEqualTo("HUB_ALERT");
                }).verifyComplete();
    }

    @Test
    void aCallerOutsideTheAgencyCannotCreateListNorMarkAllRead() {
        when(access.requireMember(tenant, agency)).thenReturn(Mono.error(forbidden()));
        StepVerifier.create(service.create(new InboxService.CreateInput(tenant, agency, "HUB_ALERT", "x", "y", null)))
                .expectError(ResponseStatusException.class).verify();
        StepVerifier.create(service.listByAgency(tenant, agency, 10)).expectError(ResponseStatusException.class).verify();
        StepVerifier.create(service.markAllRead(tenant, agency)).expectError(ResponseStatusException.class).verify();
        verify(repo, never()).save(any());
        verify(repo, never()).findByAgency(any(), any(), anyInt());
        verify(repo, never()).markAllRead(any(), any());
    }

    @Test
    void theListIsCappedBetweenOneAndAHundred() {
        when(access.requireMember(tenant, agency)).thenReturn(Mono.empty());
        when(repo.findByAgency(any(), any(), anyInt())).thenReturn(Flux.empty());
        StepVerifier.create(service.listByAgency(tenant, agency, 10_000)).verifyComplete();
        StepVerifier.create(service.listByAgency(tenant, agency, -5)).verifyComplete();
        verify(repo).findByAgency(agency, tenant, 100);
        verify(repo).findByAgency(agency, tenant, 1);
    }

    @Test
    void markReadChecksMembershipOfTheNotificationsAgencyNotOfAnythingTheCallerSends() {
        UUID id = UUID.randomUUID();
        when(repo.findByIdAndTenantId(id, tenant)).thenReturn(Mono.just(row(id, false)));
        when(access.requireMember(tenant, agency)).thenReturn(Mono.error(forbidden()));
        StepVerifier.create(service.markRead(tenant, id)).expectError(ResponseStatusException.class).verify();
        verify(repo, never()).save(any());
    }

    @Test
    void aMemberMarksItRead() {
        UUID id = UUID.randomUUID();
        when(repo.findByIdAndTenantId(id, tenant)).thenReturn(Mono.just(row(id, false)));
        when(access.requireMember(tenant, agency)).thenReturn(Mono.empty());
        when(repo.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        StepVerifier.create(service.markRead(tenant, id)).assertNext(n -> assertThat(n.read()).isTrue()).verifyComplete();
    }

    @Test
    void anUnknownNotificationIsANotFound() {
        UUID id = UUID.randomUUID();
        when(repo.findByIdAndTenantId(id, tenant)).thenReturn(Mono.empty());
        StepVerifier.create(service.markRead(tenant, id)).expectError(TntNotFoundException.class).verify();
    }

    @Test
    void eventTypesMapToTheirUiType() {
        assertThat(AgencyNotification.mapUiType("DELIVERY_CONFIRMED")).isEqualTo("success");
        assertThat(AgencyNotification.mapUiType("PARCEL_EXPIRED")).isEqualTo("warning");
        assertThat(AgencyNotification.mapUiType("SOMETHING_ELSE")).isEqualTo("info");
    }
}
