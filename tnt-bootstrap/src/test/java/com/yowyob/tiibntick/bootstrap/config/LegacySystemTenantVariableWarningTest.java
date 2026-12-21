package com.yowyob.tiibntick.bootstrap.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LegacySystemTenantVariableWarningTest {

    @Test
    @DisplayName("a leftover TNT_SYSTEM_TENANT_ID is detected, an absent or blank one is not")
    void detectsOnlyARealValue() {
        assertThat(LegacySystemTenantVariableWarning.isPresent(Map.of("TNT_SYSTEM_TENANT_ID", "x")::get)).isTrue();
        assertThat(LegacySystemTenantVariableWarning.isPresent(Map.of("TNT_SYSTEM_TENANT_ID", "  ")::get)).isFalse();
        assertThat(LegacySystemTenantVariableWarning.isPresent(Map.<String, String>of()::get)).isFalse();
    }
}
