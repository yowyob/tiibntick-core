package com.yowyob.tiibntick.core.agency.intake.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Intake reference codes (LMA-025)")
class IntakeReferenceGeneratorTest {

    @Test
    @DisplayName("a reference has a date and ten characters of a readable alphabet, and fits the column")
    void shape() {
        String reference = IntakeReferenceGenerator.generate();
        assertThat(reference).matches("REF-\\d{8}-[23456789ABCDEFGHJKMNPQRSTVWXYZ]{10}");
        assertThat(reference.length()).isLessThanOrEqualTo(32);
    }

    @Test
    @DisplayName("fifty thousand references in a row never collide (the old four-digit suffix collided within a few hundred)")
    void noCollision() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 50_000; i++) {
            assertThat(seen.add(IntakeReferenceGenerator.generate())).isTrue();
        }
    }
}
