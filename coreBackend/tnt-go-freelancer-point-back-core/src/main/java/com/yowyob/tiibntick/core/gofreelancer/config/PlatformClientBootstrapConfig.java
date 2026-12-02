package com.yowyob.tiibntick.core.gofreelancer.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Ensures GOFP's own internal platform-client identity exists in
 * {@code tnt_platform_clients}/{@code tnt_api_keys}/{@code tnt_client_permissions}.
 *
 * <p>{@link com.yowyob.tiibntick.core.gofreelancer.application.service.AuthApplicationService}
 * calls this Core's own platform gateway ({@code POST /api/v1/auth/login},
 * {@code /refresh}) to reach the Kernel — and that gateway requires a valid
 * {@code X-Client-Id}/{@code X-Api-Key} pair on every request
 * (see {@code TntPlatformGatewaySecurityConfig}), GOFP's self-calls included. In
 * staging/prod this client is provisioned once via the admin API
 * (docs/auth/platform-client-onboarding-guide.md); this runner exists only so a fresh
 * local dev database is immediately usable, mirroring {@link AdminBootstrapConfig}'s
 * same rationale for the admin user. No ordering dependency on it — disjoint tables.
 *
 * <p>Opt-in only ({@code TNT_GOFP_DEV_PLATFORM_CLIENT_ENABLED=true}): it grants the
 * wildcard scope to credentials whose defaults are public in {@code .env.example}, and
 * the shared online instance runs with the DEV profile, so a profile gate would not be
 * enough to keep it off there.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "tnt.gofp.dev-platform-client.enabled", havingValue = "true")
public class PlatformClientBootstrapConfig implements ApplicationRunner {

    private static final UUID CLIENT_ROW_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID API_KEY_ROW_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a2");
    private static final UUID PERMISSION_ROW_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a3");

    private final DatabaseClient databaseClient;
    private final PasswordEncoder passwordEncoder;

    @Value("${TNT_GO_CLIENT_ID:tnt-go-dev}")
    private String clientId;

    @Value("${TNT_GO_API_KEY:dev-go-api-key-change-in-staging-and-prod}")
    private String rawApiKey;

    public PlatformClientBootstrapConfig(DatabaseClient databaseClient) {
        this.databaseClient = databaseClient;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("Checking/Creating internal platform client for GOFP self-calls: {}", clientId);

        String clientSql = """
            INSERT INTO tnt_platform_clients
                (id, client_id, name, platform_code, environment, status, description, created_by, updated_by)
            VALUES (:id, :clientId, 'GOFP Internal (dev self-call)', 'GO_FREELANCER_POINT', 'DEV', 'ACTIVE',
                    'Auto-provisioned so GOFP can call its own platform gateway (/api/v1/auth/**) locally',
                    'system', 'system')
            ON CONFLICT (client_id) DO UPDATE SET status = 'ACTIVE', updated_at = now()
            """;

        String keyHash = passwordEncoder.encode(rawApiKey);
        String keyPrefix = rawApiKey.substring(0, Math.min(rawApiKey.length(), 12));
        String apiKeySql = """
            INSERT INTO tnt_api_keys (id, platform_client_id, key_prefix, key_hash, status)
            VALUES (:id, :platformClientId, :keyPrefix, :keyHash, 'ACTIVE')
            ON CONFLICT (id) DO UPDATE SET key_hash = :keyHash, key_prefix = :keyPrefix, status = 'ACTIVE'
            """;

        String permissionSql = """
            INSERT INTO tnt_client_permissions (id, platform_client_id, scope, granted_by)
            VALUES (:id, :platformClientId, '*', 'system')
            ON CONFLICT (platform_client_id, scope) DO NOTHING
            """;

        databaseClient.sql(clientSql)
                .bind("id", CLIENT_ROW_ID.toString())
                .bind("clientId", clientId)
                .fetch()
                .rowsUpdated()
                .then(databaseClient.sql(apiKeySql)
                        .bind("id", API_KEY_ROW_ID.toString())
                        .bind("platformClientId", CLIENT_ROW_ID.toString())
                        .bind("keyPrefix", keyPrefix)
                        .bind("keyHash", keyHash)
                        .fetch()
                        .rowsUpdated())
                .then(databaseClient.sql(permissionSql)
                        .bind("id", PERMISSION_ROW_ID.toString())
                        .bind("platformClientId", CLIENT_ROW_ID.toString())
                        .fetch()
                        .rowsUpdated())
                .doOnSuccess(rows -> log.info("Internal platform client ready: {}", clientId))
                .doOnError(error -> log.error("Failed to provision internal platform client: {}", error.getMessage()))
                .subscribe();
    }
}
