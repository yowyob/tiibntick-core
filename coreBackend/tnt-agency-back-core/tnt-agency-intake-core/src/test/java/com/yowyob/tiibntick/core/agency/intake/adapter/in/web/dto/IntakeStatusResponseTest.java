package com.yowyob.tiibntick.core.agency.intake.adapter.in.web.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.yowyob.tiibntick.core.agency.intake.domain.ClientIntakeRequest;
import com.yowyob.tiibntick.core.agency.intake.domain.ClientIntakeRequest.DeliveryMode;
import com.yowyob.tiibntick.core.agency.intake.domain.ClientIntakeRequest.Source;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Public view of an intake request (LMA-025)")
class IntakeStatusResponseTest {

    @Test
    @DisplayName("whoever holds the reference reads the progress, not the people, the address or the mission")
    void publicViewHidesPersonalData() {
        ClientIntakeRequest request = ClientIntakeRequest.submit(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), "REF-20261225-ABCDEFGHJK", Source.MOBILE, "Paul Dupont", "670000001",
                "Aïcha Ngo Bell", "670000002", "1 rue A", "12 rue des Fleurs, Bonapriso", 2.0, 1, DeliveryMode.DIRECT, null,
                "fragile", Instant.now());

        IntakeStatusResponse full = IntakeStatusResponse.from(request, "Agence Sud", "Antenne Akwa");
        IntakeStatusResponse view = full.publicView();

        assertThat(view.referenceCode()).isEqualTo("REF-20261225-ABCDEFGHJK");
        assertThat(view.status()).isEqualTo("SUBMITTED");
        assertThat(view.agencyName()).isEqualTo("Agence Sud");
        assertThat(view.senderName()).isEqualTo("P. D.");
        assertThat(view.recipientName()).isEqualTo("A. N. B.");
        assertThat(view.deliveryAddress()).isNull();
        assertThat(view.missionId()).isNull();
        assertThat(view.id()).isNull();
        // the staff view is unchanged
        assertThat(full.senderName()).isEqualTo("Paul Dupont");
        assertThat(full.deliveryAddress()).contains("Fleurs");
    }
}
