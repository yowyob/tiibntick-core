package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpClientRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.PushNotificationPort;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpClient;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.client.ClientStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.freelancer.FreelancerStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminBroadcastServiceTest {

    private final GofpFreelancerRepository freelancers = mock(GofpFreelancerRepository.class);
    private final GofpClientRepository clients = mock(GofpClientRepository.class);
    private final GofpUserRepository users = mock(GofpUserRepository.class);
    private final PushNotificationPort push = mock(PushNotificationPort.class);
    private final IAdminActionRecorder journal = mock(IAdminActionRecorder.class);
    private final UUID admin = UUID.randomUUID();
    private AdminBroadcastService service;

    @BeforeEach
    void wire() {
        service = new AdminBroadcastService(freelancers, clients, users, push);
        service.setJournal(journal);
        when(journal.record(any())).thenReturn(Mono.empty());
        when(push.notifyUser(any(), any(), anyString(), anyString(), any(), any(), any(), any()))
                .thenReturn(Mono.empty());
    }

    private static GofpFreelancer courier(UUID user) {
        GofpFreelancer f = new GofpFreelancer();
        f.setCoreUserId(user);
        return f;
    }

    private static GofpClient customer(UUID user) {
        GofpClient c = new GofpClient();
        c.setCoreUserId(user);
        return c;
    }

    @Test
    void everyApprovedCourierAndActiveClientIsWrittenToOnceEvenWhenInBothGroups() {
        UUID both = UUID.randomUUID();
        UUID courierOnly = UUID.randomUUID();
        UUID clientOnly = UUID.randomUUID();
        when(freelancers.findAllByStatus(FreelancerStatus.APPROVED)).thenReturn(Flux.just(courier(both), courier(courierOnly)));
        when(clients.findAllByStatus(ClientStatus.ACTIVE)).thenReturn(Flux.just(customer(both), customer(clientOnly)));

        StepVerifier.create(service.broadcast("all", null, "info", "Maintenance", "Tonight 22:00", admin))
                .assertNext(m -> assertThat(m).containsEntry("recipients", 3).containsEntry("sent", 3)
                        .containsEntry("failed", 0)).verifyComplete();

        verify(push, times(3)).notifyUser(isNull(), any(), eq("INFO"), eq("notify.admin.broadcast"), any(), isNull(),
                isNull(), isNull());
        verify(users, never()).findByCoreUserId(any()); // no address needed below CRITICAL
        verify(journal).record(any());
    }

    @Test
    void aCriticalMessageCarriesTheAddressesOfTheMirror() {
        UUID u = UUID.randomUUID();
        when(freelancers.findAllByStatus(FreelancerStatus.APPROVED)).thenReturn(Flux.just(courier(u)));
        when(users.findByCoreUserId(u)).thenReturn(Mono.just(
                GofpUser.builder().coreUserId(u).email("a@b.c").phone("+2376").build()));

        StepVerifier.create(service.broadcast("FREELANCERS", null, "CRITICAL", "Alert", "Read this", admin))
                .expectNextCount(1).verifyComplete();

        verify(push).notifyUser(isNull(), eq(u), eq("CRITICAL"), anyString(), any(), eq("a@b.c"), eq("+2376"), isNull());
    }

    @Test
    void oneFailingRecipientIsCountedAndDoesNotStopTheOthers() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        when(push.notifyUser(any(), eq(a), anyString(), anyString(), any(), any(), any(), any()))
                .thenReturn(Mono.error(new IllegalStateException("kernel down")));

        StepVerifier.create(service.broadcast("USERS", List.of(a, b, a), "IMPORTANT", "t", "m", admin))
                .assertNext(m -> assertThat(m).containsEntry("recipients", 2).containsEntry("sent", 1)
                        .containsEntry("failed", 1)).verifyComplete();
    }

    @Test
    void invalidRequestsAreRefusedBeforeAnythingIsSent() {
        for (var call : List.<java.util.function.Supplier<Mono<?>>>of(
                () -> service.broadcast("EVERYONE", null, "INFO", "t", "m", admin),
                () -> service.broadcast("ALL", null, "SECRET", "t", "m", admin),
                () -> service.broadcast("ALL", null, "INFO", " ", "m", admin),
                () -> service.broadcast("ALL", null, "INFO", "t", "x".repeat(1001), admin),
                () -> service.broadcast("USERS", List.of(), "INFO", "t", "m", admin))) {
            StepVerifier.create(call.get())
                    .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(400))
                    .verify();
        }
        verify(push, never()).notifyUser(any(), any(), anyString(), anyString(), any(), any(), any(), any());
    }

    @Test
    void anAudienceAboveTheCapIsRefused() {
        List<UUID> many = new ArrayList<>();
        for (int i = 0; i < AdminBroadcastService.MAX_RECIPIENTS + 1; i++) {
            many.add(UUID.randomUUID());
        }
        StepVerifier.create(service.broadcast("USERS", many, "INFO", "t", "m", admin))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(400))
                .verify();
        verify(push, never()).notifyUser(any(), any(), anyString(), anyString(), any(), any(), any(), any());
    }
}
