package com.yowyob.tiibntick.core.notify.i18n;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.kernel.i18n.adapter.json.JsonLocalePackAdapter;
import com.yowyob.kernel.i18n.application.service.TranslationService;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * The messages to a person whose standing or identity changed ({@code notify.user.*}, LA-3) exist in French and in
 * English, in the five packs and in the database seed (changeset i18n-017), use the same parameters in both languages
 * and render with the parameters the consumer really sends.
 */
class UserStandingMessagesTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)}}");
    private static final Set<String> KEYS = Set.of(
            "notify.user.standing.restricted", "notify.user.standing.restricted_until",
            "notify.user.standing.suspended", "notify.user.standing.suspended_until",
            "notify.user.standing.banned", "notify.user.standing.lifted",
            "notify.user.identity.verified", "notify.user.identity.rejected");

    private static Map<String, String> pack(String locale) throws IOException {
        try (InputStream in = UserStandingMessagesTest.class.getClassLoader().getResourceAsStream("i18n/messages_" + locale + ".json")) {
            assertThat(in).as("pack " + locale).isNotNull();
            return MAPPER.readValue(in, new TypeReference<TreeMap<String, String>>() { });
        }
    }

    private static Set<String> placeholders(String text) {
        Set<String> out = new TreeSet<>();
        Matcher m = PLACEHOLDER.matcher(text);
        while (m.find()) {
            out.add(m.group(1));
        }
        return out;
    }

    @Test
    void everyMessageIsInTheFivePacksAndRendersInBothLanguagesWithItsParameters() throws IOException {
        for (String locale : new String[] {"fr_CM", "fr_FR", "en_CM", "en_NG", "pidgin_CM"}) {
            assertThat(pack(locale)).as("pack " + locale).containsKeys(KEYS.toArray(String[]::new));
        }
        Map<String, String> fr = pack("fr_CM");
        Map<String, String> en = pack("en_CM");
        TranslationService service = new TranslationService(new JsonLocalePackAdapter(MAPPER, "fr_CM", "en_CM"));
        for (String key : KEYS) {
            Set<String> params = placeholders(fr.get(key));
            assertThat(placeholders(en.get(key))).as("same parameters in both languages for %s", key).isEqualTo(params);
            // the consumer sends reason (every sanction) and until (the *_until variants), nothing else
            assertThat(Set.of("reason", "until")).as("only parameters the consumer sends in %s", key).containsAll(params);
            Map<String, Object> values = new HashMap<>();
            params.forEach(p -> values.put(p, "<" + p + ">"));
            String french = service.translate(key, "fr_CM", values).orElseThrow();
            String english = service.translate(key, "en_CM", values).orElseThrow();
            assertThat(french).doesNotContain("{{");
            assertThat(english).doesNotContain("{{");
            assertThat(french).as("%s is really translated", key).isNotEqualTo(english);
            params.forEach(p -> assertThat(french).contains("<" + p + ">"));
        }
    }

    @Test
    void theCatalogSeedCarriesTheSameTextsAsThePacks() throws IOException {
        String sql;
        try (InputStream in = getClass().getResourceAsStream("/db/changelog/changes/i18n-017-seed-user-standing.sql")) {
            assertThat(in).as("changeset i18n-017 is on the classpath").isNotNull();
            sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        Matcher row = Pattern.compile(
                "VALUES \\(gen_random_uuid\\(\\), 'notify', '([^']+)', '(fr|en)', 'DEFAULT', \\$i18n\\$(.*?)\\$i18n\\$",
                Pattern.DOTALL).matcher(sql);
        Map<String, String> seeded = new TreeMap<>();
        while (row.find()) {
            seeded.put(row.group(1) + "|" + row.group(2), row.group(3));
        }
        assertThat(seeded).hasSize(KEYS.size() * 2);
        Map<String, String> fr = pack("fr_CM");
        Map<String, String> en = pack("en_CM");
        seeded.forEach((keyLang, text) -> {
            String[] parts = keyLang.split("\\|");
            assertThat(KEYS).contains(parts[0]);
            assertThat(("fr".equals(parts[1]) ? fr : en).get(parts[0])).as(keyLang).isEqualTo(text);
        });
    }
}
