package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.linkback.application.port.out.ProximityAlertRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ProximityAlertPersistenceAdapter implements ProximityAlertRepository {

    private final DatabaseClient db;

    @Override
    public Mono<Boolean> markSent(UUID deliveryId, int thresholdMeters, Instant at) {
        return db.sql("INSERT INTO tnt_link.proximity_alerts (delivery_id, threshold_m, sent_at) VALUES (:delivery, :threshold, :at) "
                        + "ON CONFLICT DO NOTHING")
                .bind("delivery", deliveryId).bind("threshold", thresholdMeters).bind("at", at)
                .fetch().rowsUpdated().map(n -> n > 0);
    }
}
