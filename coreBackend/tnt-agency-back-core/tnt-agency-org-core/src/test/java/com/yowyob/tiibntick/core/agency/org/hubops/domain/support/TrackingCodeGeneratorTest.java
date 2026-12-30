package com.yowyob.tiibntick.core.agency.org.hubops.domain.support;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TrackingCodeGeneratorTest {

    @Test
    void codesHaveTheExpectedShapeAndDoNotCollide() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 20_000; i++) {
            String code = TrackingCodeGenerator.generate();
            assertThat(code).matches("TRK-\\d{8}-[23456789ABCDEFGHJKMNPQRSTUVWXYZ]{8}");
            seen.add(code);
        }
        assertThat(seen).as("20 000 codes of one day, no collision").hasSize(20_000);
    }
}
