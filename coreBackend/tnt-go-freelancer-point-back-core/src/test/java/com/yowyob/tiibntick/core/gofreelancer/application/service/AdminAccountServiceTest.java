package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpClientRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpFreelancerRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpClient;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpFreelancer;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.client.ClientStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.deliveryNeed.DeliveryNeedStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.freelancer.FreelancerStatus;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.enums.user.UserStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminAccountServiceTest {

    private final GofpFreelancerRepository freelancers = mock(GofpFreelancerRepository.class);
    private final GofpClientRepository clients = mock(GofpClientRepository.class);
    private final GofpUserRepository users = mock(GofpUserRepository.class);
    private final DeliveryRepository deliveries = mock(DeliveryRepository.class);
    private final IDeliveryNeedRepository needs = mock(IDeliveryNeedRepository.class);
    private final IAdminActionRecorder journal = mock(IAdminActionRecorder.class);
    private final UUID admin = UUID.randomUUID();
    private final UUID coreUser = UUID.randomUUID();
    private AdminAccountService service;
    private GofpUser user;

    @BeforeEach
    void wire() {
        service = new AdminAccountService(freelancers, clients, users, deliveries, needs);
        service.setJournal(journal);
        when(journal.record(any())).thenReturn(Mono.empty());
        user = GofpUser.builder().id(UUID.randomUUID()).coreUserId(coreUser).firstName("Ada").lastName("Lovelace")
                .email("ada@example.org").phone("+237600000000").cniNumber("CNI1").nui("NUI1")
                .profilePhotoUrl("http://p").status(UserStatus.ACTIVE).isActive(true).build();
        when(users.findByCoreUserId(coreUser)).thenReturn(Mono.just(user));
        when(users.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(freelancers.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(clients.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
    }

    private GofpFreelancer courier() {
        GofpFreelancer f = new GofpFreelancer();
        f.setId(UUID.randomUUID());
        f.setCoreFreelancerId(UUID.randomUUID());
        f.setCoreUserId(coreUser);
        f.setStatus(FreelancerStatus.APPROVED);
        f.setIsActive(true);
        return f;
    }

    private GofpClient client() {
        GofpClient c = new GofpClient();
        c.setId(UUID.randomUUID());
        c.setCoreUserId(coreUser);
        c.setStatus(ClientStatus.ACTIVE);
        return c;
    }

    @Test
    void aCourierWithoutUnfinishedDeliveriesIsDeletedLogicallyAndAnonymised() {
        GofpFreelancer f = courier();
        when(freelancers.findById(f.getId())).thenReturn(Mono.just(f));
        when(deliveries.countUnfinishedByFreelancerIds(any())).thenReturn(Mono.just(0L));

        StepVerifier.create(service.deleteFreelancer(f.getId(), admin, "asked by the person"))
                .assertNext(m -> assertThat(m).containsEntry("status", "REVOKED")).verifyComplete();

        assertThat(f.getStatus()).isEqualTo(FreelancerStatus.REVOKED);
        assertThat(f.getIsActive()).isFalse();
        assertThat(user.getEmail()).isEqualTo("deleted-" + user.getId() + "@deleted.invalid");
        assertThat(user.getFirstName()).isEqualTo("Deleted");
        assertThat(user.getPhone()).isNull();
        assertThat(user.getCniNumber()).isNull();
        assertThat(user.getNui()).isNull();
        assertThat(user.getProfilePhotoUrl()).isNull();
        assertThat(user.getStatus()).isEqualTo(UserStatus.REVOKED);
        verify(freelancers, never()).deleteById(any());
        ArgumentCaptor<IAdminActionRecorder.AdminAction> a = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(journal).record(a.capture());
        assertThat(a.getValue().action()).isEqualTo("FREELANCER_DELETE");
        assertThat(a.getValue().details()).containsEntry("previousStatus", "APPROVED");
    }

    @Test
    void aCourierWithAnUnfinishedDeliveryIsRefusedAndNothingChanges() {
        GofpFreelancer f = courier();
        when(freelancers.findById(f.getId())).thenReturn(Mono.just(f));
        when(deliveries.countUnfinishedByFreelancerIds(any())).thenReturn(Mono.just(2L));

        StepVerifier.create(service.deleteFreelancer(f.getId(), admin, "x"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(409))
                .verify();

        assertThat(f.getStatus()).isEqualTo(FreelancerStatus.APPROVED);
        verify(freelancers, never()).save(any());
        verify(users, never()).save(any());
        verify(journal, never()).record(any());
    }

    @Test
    void aReasonIsMandatoryAndAnUnknownProfileIs404() {
        StepVerifier.create(service.deleteFreelancer(UUID.randomUUID(), admin, " "))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(400))
                .verify();
        UUID id = UUID.randomUUID();
        when(clients.findById(id)).thenReturn(Mono.empty());
        StepVerifier.create(service.deleteClient(id, admin, "x"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(404))
                .verify();
    }

    @Test
    void aClientWithAnOpenNeedIsRefusedButOneWithOnlyFinishedNeedsIsDeleted() {
        GofpClient c = client();
        when(clients.findById(c.getId())).thenReturn(Mono.just(c));
        DeliveryNeed open = new DeliveryNeed();
        open.setStatus(DeliveryNeedStatus.PENDING);
        when(needs.findAllByUserId(coreUser)).thenReturn(Flux.just(open));
        StepVerifier.create(service.deleteClient(c.getId(), admin, "x"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(409))
                .verify();
        assertThat(c.getStatus()).isEqualTo(ClientStatus.ACTIVE);

        DeliveryNeed done = new DeliveryNeed();
        done.setStatus(DeliveryNeedStatus.COMPLETED);
        DeliveryNeed cancelled = new DeliveryNeed();
        cancelled.setStatus(DeliveryNeedStatus.CANCELLED);
        when(needs.findAllByUserId(coreUser)).thenReturn(Flux.just(done, cancelled));
        StepVerifier.create(service.deleteClient(c.getId(), admin, "closing")).expectNextCount(1).verifyComplete();
        assertThat(c.getStatus()).isEqualTo(ClientStatus.REVOKED);
        assertThat(user.getEmail()).endsWith("@deleted.invalid");
    }

    @Test
    void suspendingAndReactivatingAClientReallyChangesItsStatusAndItsUser() {
        GofpClient c = client();
        when(clients.findById(c.getId())).thenReturn(Mono.just(c));

        StepVerifier.create(service.setClientStatus(c.getId(), ClientStatus.SUSPENDED, admin, "fraud check"))
                .expectNextCount(1).verifyComplete();
        assertThat(c.getStatus()).isEqualTo(ClientStatus.SUSPENDED);
        assertThat(user.getStatus()).isEqualTo(UserStatus.SUSPENDED);
        assertThat(user.getIsActive()).isFalse();

        StepVerifier.create(service.setClientStatus(c.getId(), ClientStatus.ACTIVE, admin, null)).expectNextCount(1)
                .verifyComplete();
        assertThat(c.getStatus()).isEqualTo(ClientStatus.ACTIVE);
        assertThat(user.getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(user.getIsActive()).isTrue();
    }
}
