package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.common.audit.IAdminActionRecorder;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.repository.NegotiationMessageRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.NegotiationMessage;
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

class AdminChatModerationServiceTest {

    private final NegotiationMessageRepository messages = mock(NegotiationMessageRepository.class);
    private final IAdminActionRecorder journal = mock(IAdminActionRecorder.class);
    private final UUID admin = UUID.randomUUID();
    private AdminChatModerationService service;

    @BeforeEach
    void wire() {
        service = new AdminChatModerationService(messages);
        service.setJournal(journal);
        when(journal.record(any())).thenReturn(Mono.empty());
    }

    private static NegotiationMessage message(String content) {
        NegotiationMessage m = new NegotiationMessage();
        m.setId(UUID.randomUUID());
        m.setSenderUserId(UUID.randomUUID());
        m.setContent(content);
        return m;
    }

    @Test
    void readingAThreadNeedsAReasonAndIsJournaled() {
        UUID a = UUID.randomUUID();
        UUID t = UUID.randomUUID();
        when(messages.findByAnnouncementIdAndThreadUserIdOrderByCreatedAtAsc(a, t))
                .thenReturn(Flux.just(message("hello"), message("bye")));

        StepVerifier.create(service.readThread(a, t, admin, "abuse report #12"))
                .assertNext(l -> assertThat(l).hasSize(2)).verifyComplete();

        ArgumentCaptor<IAdminActionRecorder.AdminAction> c = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(journal).record(c.capture());
        assertThat(c.getValue().action()).isEqualTo("CHAT_READ");
        assertThat(c.getValue().reason()).isEqualTo("abuse report #12");

        StepVerifier.create(service.readThread(a, t, admin, "")).expectError(ResponseStatusException.class).verify();
    }

    @Test
    void aRemovedMessageKeepsItsRowAndItsOriginalTextGoesToTheJournal() {
        NegotiationMessage m = message("you idiot");
        when(messages.findById(m.getId())).thenReturn(Mono.just(m));
        when(messages.replaceContent(m.getId(), AdminChatModerationService.REMOVED_TEXT)).thenReturn(Mono.just(1L));

        StepVerifier.create(service.removeMessage(m.getId(), admin, "insult")).expectNextCount(1).verifyComplete();

        ArgumentCaptor<IAdminActionRecorder.AdminAction> c = ArgumentCaptor.forClass(IAdminActionRecorder.AdminAction.class);
        verify(journal).record(c.capture());
        assertThat(c.getValue().action()).isEqualTo("CHAT_MESSAGE_REMOVE");
        assertThat(c.getValue().details()).containsEntry("originalContent", "you idiot");
        verify(messages, never()).deleteById(any(UUID.class));
    }

    @Test
    void anAlreadyRemovedOrUnknownMessageIsRefused() {
        NegotiationMessage gone = message(AdminChatModerationService.REMOVED_TEXT);
        when(messages.findById(gone.getId())).thenReturn(Mono.just(gone));
        StepVerifier.create(service.removeMessage(gone.getId(), admin, "x"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(409))
                .verify();
        UUID unknown = UUID.randomUUID();
        when(messages.findById(unknown)).thenReturn(Mono.empty());
        StepVerifier.create(service.removeMessage(unknown, admin, "x"))
                .expectErrorSatisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode().value()).isEqualTo(404))
                .verify();
        verify(messages, never()).replaceContent(any(), any());
    }
}
