package com.yowyob.tiibntick.core.gofreelancer.application.service;

import com.yowyob.tiibntick.core.gofreelancer.adapter.in.web.request.AnnouncementResponseDTO;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.dto.AnnouncementResponseSnapshot;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.dto.AnnouncementSnapshot;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** D-407: a courier sees his own answer (price, state) on the announcements he answered. */
class AnnouncementViewsMyResponseTest {

    private final UUID me = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    private static AnnouncementSnapshot snapshotWith(List<AnnouncementResponseSnapshot> responses) {
        AnnouncementSnapshot s = mock(AnnouncementSnapshot.class);
        when(s.responses()).thenReturn(responses);
        return s;
    }

    private static AnnouncementResponseSnapshot answer(UUID by, String price, String status, long at) {
        return new AnnouncementResponseSnapshot(UUID.randomUUID(), by, new BigDecimal(price), "XAF", status,
                Instant.ofEpochSecond(at));
    }

    @Test
    void theCourierSeesOnlyHisOwnAnswerNotThePriceOfAnotherCourier() {
        AnnouncementSnapshot s = snapshotWith(List.of(answer(other, "1500", "SENT", 10), answer(me, "2500", "SENT", 20)));
        AnnouncementResponseDTO dto = AnnouncementViews.withMyResponse(new AnnouncementResponseDTO(), s, Set.of(me));
        assertThat(dto.getMyResponse()).isNotNull();
        assertThat(dto.getMyResponse().getProposedPrice()).isEqualByComparingTo("2500");
        assertThat(dto.getMyResponse().getStatus()).isEqualTo("SENT");
        assertThat(dto.getMyResponse().getCurrency()).isEqualTo("XAF");
    }

    @Test
    void theLatestAnswerWinsWhenTheCourierAnsweredSeveralTimes() {
        AnnouncementSnapshot s = snapshotWith(List.of(answer(me, "3000", "CANCELLED", 5), answer(me, "2800", "ACCEPTED", 50)));
        AnnouncementResponseDTO dto = AnnouncementViews.withMyResponse(new AnnouncementResponseDTO(), s, Set.of(me));
        assertThat(dto.getMyResponse().getProposedPrice()).isEqualByComparingTo("2800");
        assertThat(dto.getMyResponse().getStatus()).isEqualTo("ACCEPTED");
    }

    @Test
    void nothingIsAddedWhenTheCourierDidNotAnswer() {
        AnnouncementSnapshot s = snapshotWith(List.of(answer(other, "1500", "SENT", 10)));
        assertThat(AnnouncementViews.withMyResponse(new AnnouncementResponseDTO(), s, Set.of(me)).getMyResponse()).isNull();
        assertThat(AnnouncementViews.withMyResponse(new AnnouncementResponseDTO(), snapshotWith(null), Set.of(me))
                .getMyResponse()).isNull();
    }
}
