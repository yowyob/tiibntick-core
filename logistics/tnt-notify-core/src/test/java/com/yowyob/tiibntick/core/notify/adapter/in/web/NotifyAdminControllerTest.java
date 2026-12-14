package com.yowyob.tiibntick.core.notify.adapter.in.web;

import com.yowyob.tiibntick.core.notify.config.NotifyProperties;
import org.junit.jupiter.api.Test;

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
}
