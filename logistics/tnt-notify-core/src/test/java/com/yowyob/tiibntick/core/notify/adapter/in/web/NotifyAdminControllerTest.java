package com.yowyob.tiibntick.core.notify.adapter.in.web;

import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import com.yowyob.tiibntick.core.notify.application.port.in.IInAppInboxUseCase;
import com.yowyob.tiibntick.core.notify.application.port.in.ISendNotificationUseCase;
import com.yowyob.tiibntick.core.notify.domain.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.notify.domain.model.Notification;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import java.util.UUID;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SuppressWarnings("unchecked")
class NotifyAdminControllerTest {

    @Test
    void defaultsShowEveryKindAndTheSmsFallbackRule() {
        Map<String, Object> plan = new NotifyAdminController(new NotifyProperties()).channelPlan().block();
        Map<String, Object> kinds = (Map<String, Object>) plan.get("kinds");
        assertThat(kinds.keySet()).containsExactly("LIVE", "INFO", "IMPORTANT", "CRITICAL", "SECRET");
        Map<String, Object> critical = (Map<String, Object>) kinds.get("CRITICAL");
        assertThat((List<String>) critical.get("channels")).contains("EMAIL", "WHATSAPP", "SMS");
        assertThat((List<String>) critical.get("withoutAddress")).doesNotContain("EMAIL", "SMS", "WHATSAPP");
        assertThat(critical).containsEntry("smsOnlyIfWhatsappFailed", true).containsEntry("overridden", false);
        assertThat(((Map<String, Object>) kinds.get("SECRET"))).containsEntry("smsOnlyIfWhatsappFailed", false);
        assertThat(plan).containsEntry("dedupeSeconds", 30L);
    }

    @Test
    void anOverrideIsShownAsSuch() {
        NotifyProperties p = new NotifyProperties();
        p.setChannels(Map.of("INFO", List.of("IN_APP")));
        p.setDedupeSeconds(0);
        Map<String, Object> plan = new NotifyAdminController(p).channelPlan().block();
        Map<String, Object> info = (Map<String, Object>) ((Map<String, Object>) plan.get("kinds")).get("INFO");
        assertThat((List<String>) info.get("channels")).containsExactly("IN_APP");
        assertThat(info).containsEntry("overridden", true);
        assertThat(plan).containsEntry("dedupeSeconds", 0L);
    }

    @Test
    void theProbeReportsTheRealOutcomeOfEachChannelInsteadOfSwallowingIt() {
        ISendNotificationUseCase sender = mock(ISendNotificationUseCase.class);
        IInAppInboxUseCase inbox = mock(IInAppInboxUseCase.class);
        when(inbox.send(any(), any(), any(), any(), any())).thenReturn(Mono.error(new IllegalStateException("inbox down")));
        Notification failed = mock(Notification.class);
        when(failed.getStatus()).thenReturn(DeliveryStatus.FAILED);
        when(failed.getErrorMessage()).thenReturn("403 Forbidden");
        when(sender.send(any(), any(), any(), any(), any(), eq(com.yowyob.tiibntick.core.notify.domain.enums.NotificationChannel.EMAIL)))
                .thenReturn(Mono.just(failed));
        NotifyAdminController controller = new NotifyAdminController(new NotifyProperties());
        controller.setSender(sender);
        controller.setInbox(inbox);

        Map<String, Object> out = controller.probe(new NotifyAdminController.ProbeRequest(UUID.randomUUID(), "me@x.y", null)).block();

        assertThat((Map<String, Object>) out.get("IN_APP")).containsEntry("status", "ERROR").containsEntry("error", "inbox down");
        assertThat((Map<String, Object>) out.get("EMAIL")).containsEntry("status", "FAILED").containsEntry("error", "403 Forbidden");
    }
}
