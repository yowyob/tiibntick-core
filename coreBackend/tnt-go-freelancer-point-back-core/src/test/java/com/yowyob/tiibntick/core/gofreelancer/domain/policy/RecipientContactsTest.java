package com.yowyob.tiibntick.core.gofreelancer.domain.policy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Contacts typed for a recipient (D-314)")
class RecipientContactsTest {

    @Test
    void emailIsKeptOnlyWhenItLooksLikeAnAddress() {
        assertThat(RecipientContacts.email("  awa@example.org ")).isEqualTo("awa@example.org");
        assertThat(RecipientContacts.email("awa@example")).isNull();
        assertThat(RecipientContacts.email("not an email")).isNull();
        assertThat(RecipientContacts.email(null)).isNull();
    }

    @Test
    void phoneNeedsEightToFifteenDigitsAndNoLetters() {
        assertThat(RecipientContacts.validPhone("+237 6 99 12 34 56")).isTrue();
        assertThat(RecipientContacts.validPhone("699123456")).isTrue();
        assertThat(RecipientContacts.validPhone("(237) 699-123-456")).isTrue();
        assertThat(RecipientContacts.validPhone("12345")).isFalse();
        assertThat(RecipientContacts.validPhone("call me")).isFalse();
        assertThat(RecipientContacts.validPhone("+2376991234567890123")).isFalse();
        assertThat(RecipientContacts.phone("  699123456 ")).isEqualTo("699123456");
        assertThat(RecipientContacts.phone("abc")).isNull();
    }

    @Test
    void nationalAndInternationalFormsOfOneNumberShareTheirLastNineDigits() {
        assertThat(RecipientContacts.last9("+237 6 99 12 34 56")).isEqualTo("699123456")
                .isEqualTo(RecipientContacts.last9("699123456"))
                .isEqualTo(RecipientContacts.last9("00237699123456"));
        assertThat(RecipientContacts.last9("12")).isNull();
        assertThat(RecipientContacts.last9(null)).isNull();
    }

    @Test
    void searchShowsAShortNameOnly() {
        assertThat(RecipientContacts.shortName("Awa", "Mballa")).isEqualTo("Awa M.");
        assertThat(RecipientContacts.shortName("Awa", null)).isEqualTo("Awa");
        assertThat(RecipientContacts.shortName(null, null)).isEqualTo("TiiBnTick");
    }

    @Test
    void theJournalMasksContacts() {
        assertThat(RecipientContacts.maskEmail("awa@example.org")).isEqualTo("a***@example.org");
        assertThat(RecipientContacts.maskEmail(null)).isEqualTo("-");
        assertThat(RecipientContacts.maskEmail("nonsense")).isEqualTo("***");
        assertThat(RecipientContacts.maskPhone("+237 699 12 34 56")).isEqualTo("***3456");
        assertThat(RecipientContacts.maskPhone("12")).isEqualTo("***");
        assertThat(RecipientContacts.maskPhone(" ")).isEqualTo("-");
    }
}
