package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.actor.application.port.out.IKernelUserAccountPort;
import com.yowyob.tiibntick.core.actor.domain.model.KernelUserAccount;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GofpUserProvisioningKernelTest {

    private final GofpUserRepository users = mock(GofpUserRepository.class);
    private final IKernelUserAccountPort kernel = mock(IKernelUserAccountPort.class);
    private final GofpUserProvisioningService service = new GofpUserProvisioningService(users, kernel);
    private final UUID id = UUID.randomUUID();

    private static KernelUserAccount account(String username, String first, String last, String email, String recovery, String phone) {
        return new KernelUserAccount(UUID.randomUUID(), UUID.randomUUID(), username, first, last, email, recovery, phone, null);
    }

    @BeforeEach
    void saves() {
        when(users.save(any(GofpUser.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
    }

    @Test
    void aNewRowTakesTheMailboxTheNamesAndThePhoneOfTheKernelAccount() {
        when(users.findByCoreUserId(id)).thenReturn(Mono.empty());
        when(kernel.findCurrent()).thenReturn(Mono.just(account("yow_npk", "Braun", "Manfouo", "yow_npk@yowyob.com", "braun@gmail.com", "+237600000000")));
        StepVerifier.create(service.provisionIfAbsent(id)).assertNext(u -> {
            assertThat(u.getEmail()).isEqualTo("braun@gmail.com"); // the mailbox read by the person, not the login alias
            assertThat(u.getFirstName()).isEqualTo("Braun");
            assertThat(u.getLastName()).isEqualTo("Manfouo");
            assertThat(u.getPhone()).isEqualTo("+237600000000");
        }).verifyComplete();
    }

    @Test
    void withoutARecoveryAddressTheAccountAddressIsUsedAndTheUsernameStandsInForAMissingName() {
        when(users.findByCoreUserId(id)).thenReturn(Mono.empty());
        when(kernel.findCurrent()).thenReturn(Mono.just(account("jdoe", null, null, "jdoe@yowyob.com", null, null)));
        StepVerifier.create(service.provisionIfAbsent(id)).assertNext(u -> {
            assertThat(u.getEmail()).isEqualTo("jdoe@yowyob.com");
            assertThat(u.getFirstName()).isEqualTo("jdoe");
        }).verifyComplete();
    }

    @Test
    void whenTheKernelDoesNotAnswerTheRowFallsBackToThePlaceholder() {
        when(users.findByCoreUserId(id)).thenReturn(Mono.empty());
        when(kernel.findCurrent()).thenReturn(Mono.error(new IllegalStateException("401")));
        StepVerifier.create(service.provisionIfAbsent(id)).assertNext(u -> {
            assertThat(GofpUserProvisioningService.isPlaceholder(u.getEmail())).isTrue();
            assertThat(u.getFirstName()).isEmpty();
        }).verifyComplete();
    }

    @Test
    void aMailboxAlreadyUsedByAnotherRowKeepsThePlaceholderButStillTakesTheNames() {
        when(users.findByCoreUserId(id)).thenReturn(Mono.empty());
        when(kernel.findCurrent()).thenReturn(Mono.just(account("jdoe", "Jane", "Doe", "x@yowyob.com", "shared@gmail.com", null)));
        when(users.save(any(GofpUser.class)))
                .thenReturn(Mono.error(new IllegalStateException("duplicate key email")))
                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        StepVerifier.create(service.provisionIfAbsent(id)).assertNext(u -> {
            assertThat(GofpUserProvisioningService.isPlaceholder(u.getEmail())).isTrue();
            assertThat(u.getFirstName()).isEqualTo("Jane");
        }).verifyComplete();
    }

    @Test
    void anOldPlaceholderRowIsCompletedOnALaterCall() {
        GofpUser old = GofpUser.builder().id(id).coreUserId(id).firstName("").lastName("")
                .email(GofpUserProvisioningService.placeholderEmail(id)).build();
        when(users.findByCoreUserId(id)).thenReturn(Mono.just(old));
        when(kernel.findCurrent()).thenReturn(Mono.just(account("jdoe", "Jane", "Doe", "jdoe@yowyob.com", "jane@gmail.com", null)));
        StepVerifier.create(service.provisionIfAbsent(id)).assertNext(u -> {
            assertThat(u.getEmail()).isEqualTo("jane@gmail.com");
            assertThat(u.getLastName()).isEqualTo("Doe");
            assertThat(u.isNew()).isFalse();
        }).verifyComplete();
        verify(users).save(old);
    }

    @Test
    void aRowWithARealAddressAndNamesIsNeverTouchedNorDoesItCallTheKernel() {
        GofpUser full = GofpUser.builder().id(id).coreUserId(id).firstName("Alice").lastName("Martin").email("alice@example.com").build();
        when(users.findByCoreUserId(id)).thenReturn(Mono.just(full));
        StepVerifier.create(service.provisionIfAbsent(id)).expectNext(full).verifyComplete();
        verify(users, never()).save(any());
        verify(kernel, never()).findCurrent();
    }
}
