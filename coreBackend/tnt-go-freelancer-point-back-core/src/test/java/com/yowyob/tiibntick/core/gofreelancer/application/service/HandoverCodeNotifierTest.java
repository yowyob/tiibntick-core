package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IMailboxPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.PushNotificationPort;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpNotificationTemplates;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HandoverCodeNotifierTest {

    private final PushNotificationPort notifications = mock(PushNotificationPort.class);
    private final IMailboxPort mailbox = mock(IMailboxPort.class);
    private final HandoverCodeNotifier notifier = new HandoverCodeNotifier(notifications, mailbox);
    private final UUID tenant = UUID.randomUUID();
    private final UUID owner = UUID.randomUUID();

    private static final Map<String, Object> PARAMS =
            Map.of("ref", " TNT-1", "pickupCode", "111111", "deliveryCode", "222222");

    @Test
    void sendsTheCodesAsASecretWithTheRecoveryMailboxThePhoneAndANeutralPush() {
        when(mailbox.currentContact()).thenReturn(Mono.just(new String[] {"jo@gmail.com", "+237600000000"}));
        when(notifications.notifyUser(any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());

        StepVerifier.create(notifier.announce(tenant, owner, "TNT-1", "111111", "222222")).verifyComplete();

        verify(notifications).notifyUser(tenant, owner, "SECRET", GofpNotificationTemplates.HANDOVER_CODES, PARAMS,
                "jo@gmail.com", "+237600000000", "notify.gofp.handover.codes_ready");
    }

    @Test
    void withoutAContactTheOtherChannelsStillCarryTheCodes() {
        when(mailbox.currentContact()).thenReturn(Mono.empty());
        when(notifications.notifyUser(any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());

        StepVerifier.create(notifier.announce(tenant, owner, null, "111111", "222222")).verifyComplete();

        verify(notifications).notifyUser(tenant, owner, "SECRET", GofpNotificationTemplates.HANDOVER_CODES,
                Map.of("ref", "", "pickupCode", "111111", "deliveryCode", "222222"), null, null,
                "notify.gofp.handover.codes_ready");
    }

    @Test
    void theRecipientGetsOnlyTheDeliveryCodeByAddress() {
        when(mailbox.currentContact()).thenReturn(Mono.just(new String[] {"jo@gmail.com", null}));
        when(notifications.notifyUser(any(), any(), any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());
        when(notifications.notifyAddress(any(), any(), any(), any(), any(), any())).thenReturn(Mono.empty());

        StepVerifier.create(notifier.announce(tenant, owner, "TNT-1", "111111", "222222", " +237611111111 "))
                .verifyComplete();

        verify(notifications).notifyAddress(tenant, "SECRET", GofpNotificationTemplates.HANDOVER_RECIPIENT_CODE,
                Map.of("ref", " TNT-1", "deliveryCode", "222222"), null, "+237611111111");
    }

    @Test
    void aFailureNeverFailsTheElection() {
        when(mailbox.currentContact()).thenReturn(Mono.just(new String[] {"jo@gmail.com", null}));
        when(notifications.notifyUser(any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(Mono.error(new IllegalStateException("down")));

        StepVerifier.create(notifier.announce(tenant, owner, "TNT-1", "111111", "222222")).verifyComplete();
    }
}
