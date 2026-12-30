package com.yowyob.tiibntick.core.actor.adapter.in.web;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.actor.application.port.out.ITntUserRepository;
import com.yowyob.tiibntick.core.actor.application.service.PersonIdentityService;
import com.yowyob.tiibntick.core.actor.application.service.SupportMessageService;
import com.yowyob.tiibntick.core.actor.application.service.UserStandingService;
import com.yowyob.tiibntick.core.auth.domain.model.TntUserIdentity;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-376: opening a person's file or the support inbox leaves a line in the administration journal. */
class UserAdminReadJournalTest {

    private final ITntUserRepository users = mock(ITntUserRepository.class);
    private final SupportMessageService support = mock(SupportMessageService.class);
    private final IAdminActionRecorder journal = mock(IAdminActionRecorder.class);
    private final UserAdminController controller =
            new UserAdminController(mock(UserStandingService.class), support, users, mock(PersonIdentityService.class));
    private final TntUserIdentity admin =
            new TntUserIdentity(UUID.randomUUID(), UUID.randomUUID(), null, null, null, Set.of(), false);

    UserAdminReadJournalTest() {
        when(journal.record(any())).thenReturn(Mono.empty());
        controller.setJournal(journal);
    }

    @Test
    void openingAPersonsFileIsJournalled() {
        UUID person = UUID.randomUUID();
        when(users.findById(person)).thenReturn(Mono.empty());
        when(users.history(person, 100)).thenReturn(Flux.empty());
        StepVerifier.create(controller.file(person, admin)).expectError().verify(); // unknown person: still a read attempt
        var captor = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(journal).record(captor.capture());
        assertThat(captor.getValue().action()).isEqualTo("READ_PERSON_FILE");
        assertThat(captor.getValue().objectId()).isEqualTo(person.toString());
        assertThat(captor.getValue().actorUserId()).isEqualTo(admin.userId());
    }

    @Test
    void readingTheSupportInboxIsJournalled() {
        when(support.list(true, 50, 0)).thenReturn(Flux.empty());
        StepVerifier.create(controller.supportMessages(true, 50, 0, admin)).verifyComplete();
        var captor = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(journal).record(captor.capture());
        assertThat(captor.getValue().action()).isEqualTo("READ_SUPPORT_MESSAGES");
    }

    @Test
    void aJournalFailureNeverBlocksTheRead() {
        when(journal.record(any())).thenReturn(Mono.error(new IllegalStateException("db down")));
        when(support.list(true, 50, 0)).thenReturn(Flux.empty());
        StepVerifier.create(controller.supportMessages(true, 50, 0, admin)).verifyComplete();
    }
}
