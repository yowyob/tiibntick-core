package com.yowyob.tiibntick.core.notify.i18n;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.kernel.i18n.adapter.json.JsonLocalePackAdapter;
import com.yowyob.kernel.i18n.application.service.TranslationService;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The messages of the notification matrix closed by changeset i18n-016: each one exists in French and in English in the
 * database seed, is identical in the five packs shipped as fallback (French for fr_*, English for the others), uses the
 * same parameters in both languages, renders with them and leaves no {{placeholder}} behind.
 */
class NotificationMatrixMessagesTest {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)}}");
    private static final Pattern ROW = Pattern.compile(
            "VALUES \\(gen_random_uuid\\(\\), 'notify', '([^']+)', '(fr|en)', 'DEFAULT', \\$i18n\\$(.*?)\\$i18n\\$",
            Pattern.DOTALL);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static Map<String, String> seed() throws IOException {
        try (InputStream in = NotificationMatrixMessagesTest.class.getResourceAsStream(
                "/db/changelog/changes/i18n-016-seed-notify-matrix.sql")) {
            assertThat(in).as("changeset i18n-016 is on the classpath").isNotNull();
            Matcher m = ROW.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            Map<String, String> rows = new TreeMap<>();
            while (m.find()) {
                rows.put(m.group(1) + "|" + m.group(2), m.group(3));
            }
            return rows;
        }
    }

    private static Map<String, String> pack(String locale) throws IOException {
        try (InputStream in = TranslationService.class.getResourceAsStream("/i18n/messages_" + locale + ".json")) {
            assertThat(in).as("pack %s", locale).isNotNull();
            return MAPPER.readValue(in, new TypeReference<TreeMap<String, String>>() { });
        }
    }

    private static Set<String> placeholders(String text) {
        Set<String> found = new TreeSet<>();
        Matcher m = PLACEHOLDER.matcher(text);
        while (m.find()) {
            found.add(m.group(1));
        }
        return found;
    }

    @Test
    void everyMatrixMessageIsSeededInBothLanguagesWithTheSameParameters() throws IOException {
        Map<String, String> seed = seed();
        Set<String> keys = new TreeSet<>();
        seed.keySet().forEach(k -> keys.add(k.substring(0, k.indexOf('|'))));
        assertThat(keys).as("the matrix messages").hasSizeGreaterThanOrEqualTo(25);
        for (String key : keys) {
            assertThat(seed).as("French text of %s", key).containsKey(key + "|fr");
            assertThat(seed).as("English text of %s", key).containsKey(key + "|en");
            assertThat(placeholders(seed.get(key + "|en"))).as("same parameters in both languages for %s", key)
                    .isEqualTo(placeholders(seed.get(key + "|fr")));
            assertThat(seed.get(key + "|fr")).as("%s is really translated", key).isNotEqualTo(seed.get(key + "|en"));
        }
    }

    @Test
    void thePacksCarryExactlyTheSeededTexts() throws IOException {
        Map<String, String> seed = seed();
        for (String locale : List.of("fr_CM", "fr_FR", "en_CM", "en_NG", "pidgin_CM")) {
            Map<String, String> pack = pack(locale);
            String lang = locale.startsWith("fr") ? "fr" : "en";
            seed.forEach((keyLang, text) -> {
                if (keyLang.endsWith("|" + lang)) {
                    assertThat(pack.get(keyLang.substring(0, keyLang.indexOf('|')))).as("%s in %s", keyLang, locale)
                            .isEqualTo(text);
                }
            });
        }
    }

    @Test
    void everyMatrixMessageRendersWithItsParametersAndNoLeftover() throws IOException {
        Map<String, String> seed = seed();
        TranslationService service = new TranslationService(new JsonLocalePackAdapter(MAPPER, "fr_CM", "en_CM"));
        for (String keyLang : seed.keySet()) {
            String key = keyLang.substring(0, keyLang.indexOf('|'));
            Map<String, Object> params = new HashMap<>();
            placeholders(seed.get(keyLang)).forEach(p -> params.put(p, "<" + p + ">"));
            String rendered = service.translate(key, keyLang.endsWith("|fr") ? "fr_CM" : "en_CM", params).orElseThrow();
            assertThat(rendered).as("rendering of %s", keyLang).doesNotContain("{{");
            params.keySet().forEach(p -> assertThat(rendered).as("%s uses %s", keyLang, p).contains("<" + p + ">"));
        }
    }

    @Test
    void theLinkMessagesAreInThePacksToo() throws IOException {
        // they were seeded in the database (i18n-014) but missing from the packs: TemplateKeyI18nRegressionTest failed
        for (String locale : List.of("fr_CM", "fr_FR", "en_CM", "en_NG", "pidgin_CM")) {
            assertThat(pack(locale)).containsKeys("notify.link.courier_near", "notify.link.courier_arriving",
                    "notify.link.pooling_confirm_deposit", "notify.link.pooling_parcel_waiting",
                    "notify.link.challenge_completed");
        }
    }

    @Test
    void theProfileWelcomeRuleIsSeededInTheRulesCatalogue() throws IOException {
        try (InputStream in = getClass().getResourceAsStream("/db/changelog/changes/006-seed-matrix-rules.sql")) {
            assertThat(in).as("changeset notify-005 is on the classpath").isNotNull();
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertThat(sql).contains("'notify.profile.created.*'", "'INFO'", "'IN_APP,WEBSOCKET,EMAIL'")
                    .contains("ON CONFLICT (event_key) DO NOTHING");
        }
        try (InputStream in = getClass().getResourceAsStream("/db/changelog/tnt-notify-master.yaml")) {
            assertThat(new String(in.readAllBytes(), StandardCharsets.UTF_8)).contains("006-seed-matrix-rules.sql");
        }
    }
}
