package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.core.sync.application.port.out.IOfflineOperationRepository;
import com.yowyob.tiibntick.core.sync.domain.model.OfflineOpId;
import com.yowyob.tiibntick.core.sync.domain.model.OfflineOperation;
import com.yowyob.tiibntick.core.sync.domain.model.enums.OfflineOpType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The offline queue table against the real schema (Liquibase-applied). Guards against the enum and the check
 * constraint drifting apart again: {@code MARKET_COMMAND} existed in the code but not in the constraint, so any
 * offline Market operation failed to be stored (HTTP 500 on {@code /api/v1/sync/push}).
 */
@DisplayName("Offline queue — every operation type can be stored")
class OfflineQueueSchemaFullStackIT extends RolesFullStackITBase {

    @Autowired IOfflineOperationRepository queue;

    @Test
    @DisplayName("each OfflineOpType, MARKET_COMMAND included, is accepted by the table")
    void everyTypeIsStored() {
        String user = UUID.randomUUID().toString();
        for (OfflineOpType type : OfflineOpType.values()) {
            OfflineOperation op = new OfflineOperation(OfflineOpId.generate(), user, TENANT.toString(), "it-device",
                    type, "AGGREGATE", UUID.randomUUID().toString(), "{}", LocalDateTime.now(), 1);
            queue.save(op).block(WAIT);
        }
        Long stored = db.sql("SELECT count(*) FROM tnt_offline_operation WHERE user_id = :u")
                .bind("u", user).map(r -> r.get(0, Long.class)).one().block(WAIT);
        assertThat(stored).isEqualTo(OfflineOpType.values().length);
    }
}
