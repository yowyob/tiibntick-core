package com.yowyob.tiibntick.bootstrap.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.function.UnaryOperator;

/**
 * There is no system tenant any more (decision D-211): {@code TNT_SYSTEM_TENANT_ID} is not read by anything. A
 * deployment that still carries it is not refused, only told once at start-up that the variable can go and that
 * {@code TNT_PLATFORM_TENANT_ID} / {@code TNT_FIRST_ADMIN_USER_IDS} replace it.
 *
 * @author MANFOUO Braun
 */
@Component
public class LegacySystemTenantVariableWarning {

    static final String LEGACY_VARIABLE = "TNT_SYSTEM_TENANT_ID";

    private static final Logger log = LoggerFactory.getLogger(LegacySystemTenantVariableWarning.class);

    @PostConstruct
    void warn() {
        if (isPresent(System::getenv)) {
            log.warn("{} is set but ignored: TiiBnTick has no system tenant any more. Remove it from the environment; "
                    + "TNT_PLATFORM_TENANT_ID is the unique tenant and TNT_FIRST_ADMIN_USER_IDS the first administrators.",
                    LEGACY_VARIABLE);
        }
    }

    static boolean isPresent(UnaryOperator<String> environment) {
        String raw = environment.apply(LEGACY_VARIABLE);
        return raw != null && !raw.isBlank();
    }
}
