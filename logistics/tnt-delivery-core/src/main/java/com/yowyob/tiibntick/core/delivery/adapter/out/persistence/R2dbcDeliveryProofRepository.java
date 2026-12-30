package com.yowyob.tiibntick.core.delivery.adapter.out.persistence;

import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryProofRepository;
import com.yowyob.tiibntick.core.delivery.domain.model.entity.DeliveryProofRecord;
import io.r2dbc.spi.Row;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

/** {@link DeliveryProofRepository} over {@code tnt_delivery_proofs}. */
@Repository
public class R2dbcDeliveryProofRepository implements DeliveryProofRepository {

    private static final String COLUMNS = """
            id, tenant_id, delivery_id, parcel_id, photo_url, photo_file_id, photo_hash, signature_url,
            signature_file_id, signature_hash, gps_lat, gps_lng, author_id, source, captured_at, frozen, frozen_at,
            frozen_dispute_id""";

    private final DatabaseClient db;

    public R2dbcDeliveryProofRepository(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<DeliveryProofRecord> saveOnce(DeliveryProofRecord r) {
        var spec = db.sql("""
                INSERT INTO tnt_delivery_proofs (id, tenant_id, delivery_id, parcel_id, photo_url, photo_file_id,
                    photo_hash, signature_url, signature_file_id, signature_hash, gps_lat, gps_lng, author_id, source,
                    captured_at)
                VALUES (:id, :tenant, :delivery, :parcel, :photoUrl, :photoFile, :photoHash, :sigUrl, :sigFile,
                    :sigHash, :lat, :lng, :author, :source, :captured)
                ON CONFLICT (delivery_id) DO NOTHING""")
                .bind("id", r.id()).bind("tenant", r.tenantId()).bind("delivery", r.deliveryId())
                .bind("source", r.source() == null ? "CORE" : r.source())
                .bind("captured", OffsetDateTime.ofInstant(r.capturedAt(), ZoneOffset.UTC));
        spec = bindOrNull(spec, "parcel", r.parcelId(), UUID.class);
        spec = bindOrNull(spec, "photoUrl", r.photoUrl(), String.class);
        spec = bindOrNull(spec, "photoFile", r.photoFileId(), UUID.class);
        spec = bindOrNull(spec, "photoHash", r.photoHash(), String.class);
        spec = bindOrNull(spec, "sigUrl", r.signatureUrl(), String.class);
        spec = bindOrNull(spec, "sigFile", r.signatureFileId(), UUID.class);
        spec = bindOrNull(spec, "sigHash", r.signatureHash(), String.class);
        spec = bindOrNull(spec, "lat", r.gpsLat(), Double.class);
        spec = bindOrNull(spec, "lng", r.gpsLng(), Double.class);
        spec = bindOrNull(spec, "author", r.authorId(), UUID.class);
        return spec.fetch().rowsUpdated().then(findByDeliveryId(r.deliveryId()));
    }

    private static <T> DatabaseClient.GenericExecuteSpec bindOrNull(DatabaseClient.GenericExecuteSpec spec, String name,
                                                                    T value, Class<T> type) {
        return value == null ? spec.bindNull(name, type) : spec.bind(name, value);
    }

    @Override
    public Mono<DeliveryProofRecord> findByDeliveryId(UUID deliveryId) {
        return db.sql("SELECT " + COLUMNS + " FROM tnt_delivery_proofs WHERE delivery_id = :d")
                .bind("d", deliveryId).map((row, meta) -> map(row)).one();
    }

    @Override
    public Mono<Long> freezeByParcel(UUID parcelId, UUID disputeId, Instant at) {
        return db.sql("""
                UPDATE tnt_delivery_proofs SET frozen = TRUE, frozen_at = :at, frozen_dispute_id = :dispute
                WHERE parcel_id = :parcel AND frozen = FALSE""")
                .bind("at", OffsetDateTime.ofInstant(at, ZoneOffset.UTC)).bind("dispute", disputeId)
                .bind("parcel", parcelId).fetch().rowsUpdated();
    }

    @Override
    public Mono<Long> unfreezeByDispute(UUID disputeId) {
        return db.sql("""
                UPDATE tnt_delivery_proofs SET frozen = FALSE, frozen_at = NULL, frozen_dispute_id = NULL
                WHERE frozen_dispute_id = :dispute""")
                .bind("dispute", disputeId).fetch().rowsUpdated();
    }

    @Override
    public Mono<Boolean> isFileHeld(UUID fileId) {
        return db.sql("""
                SELECT 1 AS held FROM tnt_delivery_proofs
                WHERE frozen = TRUE AND (photo_file_id = :f OR signature_file_id = :f) LIMIT 1""")
                .bind("f", fileId).map((row, meta) -> Boolean.TRUE).one().defaultIfEmpty(Boolean.FALSE);
    }

    @Override
    public Mono<Long> deleteCapturedBefore(Instant before) {
        return db.sql("DELETE FROM tnt_delivery_proofs WHERE captured_at < :b AND frozen = FALSE")
                .bind("b", OffsetDateTime.ofInstant(before, ZoneOffset.UTC)).fetch().rowsUpdated();
    }

    private static DeliveryProofRecord map(Row row) {
        OffsetDateTime captured = row.get("captured_at", OffsetDateTime.class);
        OffsetDateTime frozenAt = row.get("frozen_at", OffsetDateTime.class);
        return new DeliveryProofRecord(row.get("id", UUID.class), row.get("tenant_id", UUID.class),
                row.get("delivery_id", UUID.class), row.get("parcel_id", UUID.class),
                row.get("photo_url", String.class), row.get("photo_file_id", UUID.class),
                row.get("photo_hash", String.class), row.get("signature_url", String.class),
                row.get("signature_file_id", UUID.class), row.get("signature_hash", String.class),
                row.get("gps_lat", Double.class), row.get("gps_lng", Double.class),
                row.get("author_id", UUID.class), row.get("source", String.class),
                captured == null ? null : captured.toInstant(), Boolean.TRUE.equals(row.get("frozen", Boolean.class)),
                frozenAt == null ? null : frozenAt.toInstant(), row.get("frozen_dispute_id", UUID.class));
    }
}
