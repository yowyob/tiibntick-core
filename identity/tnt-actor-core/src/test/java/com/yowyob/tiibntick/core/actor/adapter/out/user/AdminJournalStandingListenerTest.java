package com.yowyob.tiibntick.core.actor.adapter.out.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.actor.domain.model.TntUser;
import com.yowyob.tiibntick.core.auth.domain.model.AccountStatus;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import reactor.core.publisher.Mono;

class AdminJournalStandingListenerTest {

    private final IAdminActionRecorder recorder = mock(IAdminActionRecorder.class);
    private final AdminJournalStandingListener listener = new AdminJournalStandingListener(
            new StaticListableBeanFactory(Map.of("r", recorder)).getBeanProvider(IAdminActionRecorder.class));
    private final UUID user = UUID.randomUUID(), admin = UUID.randomUUID();

    private TntUser row(AccountStatus status, UUID by) {
        Instant now = Instant.now();
        return new TntUser(user, now, UUID.randomUUID(), null, now, null, status, "Reason given", now, null, by, "PENDING",
                null, null, null, null, null, 1);
    }

    @Test
    void aSanctionByAnAdministratorIsJournaledBeforeTheChangeWithItsReason() {
        when(recorder.recordRequired(any())).thenReturn(Mono.empty());

        listener.beforeStandingChange(row(AccountStatus.ACTIVE, null), AccountStatus.ACTIVE, AccountStatus.BANNED,
                "Reason given", null, true, admin).block();

        var captor = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(recorder).recordRequired(captor.capture());
        assertThat(captor.getValue().action()).isEqualTo("USER_SANCTION");
        assertThat(captor.getValue().actorUserId()).isEqualTo(admin);
        assertThat(captor.getValue().objectId()).isEqualTo(user.toString());
        assertThat(captor.getValue().reason()).isEqualTo("Reason given");
    }

    @Test
    void aLiftingIsJournaledAsALift() {
        when(recorder.recordRequired(any())).thenReturn(Mono.empty());

        listener.beforeStandingChange(row(AccountStatus.BANNED, admin), AccountStatus.BANNED, AccountStatus.ACTIVE,
                "Reason given", null, false, admin).block();

        var captor = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(recorder).recordRequired(captor.capture());
        assertThat(captor.getValue().action()).isEqualTo("USER_LIFT");
    }

    @Test
    void theAutomaticEndOfASuspensionHasNoAdministratorAndIsNotJournaled() {
        listener.beforeStandingChange(row(AccountStatus.SUSPENDED, admin), AccountStatus.SUSPENDED, AccountStatus.ACTIVE,
                "Suspension ended", null, false, null).block();

        verify(recorder, never()).recordRequired(any());
        verify(recorder, never()).record(any());
    }

    /** D-378: the journal cannot be written, so the hook fails and the sanction (which waits for it) does not happen. */
    @Test
    void aJournalThatCannotBeWrittenRefusesTheSanction() {
        when(recorder.recordRequired(any())).thenReturn(Mono.error(
                new IAdminActionRecorder.JournalUnavailableException(new IllegalStateException("db down"))));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> listener.beforeStandingChange(
                        row(AccountStatus.ACTIVE, null), AccountStatus.ACTIVE, AccountStatus.BANNED, "Reason given", null,
                        true, admin).block())
                .isInstanceOf(IAdminActionRecorder.JournalUnavailableException.class);
    }
}
