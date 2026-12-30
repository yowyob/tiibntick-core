package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.out.BoardListingRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardAllocation;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListing;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListingKind;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListingStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardOffer;
import io.r2dbc.spi.Row;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BoardListingPersistenceAdapter implements BoardListingRepository {

    private static final String COLUMNS = "id, tenant_id, owner_id, kind, announcement_id, title, description, price_amount, "
            + "currency, allocation, center_latitude, center_longitude, radius_km, storage_days, expires_at, status, "
            + "taker_id, created_at, updated_at";

    private final DatabaseClient db;

    @Override
    public Mono<BoardListing> save(BoardListing l) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("INSERT INTO tnt_link.board_listings (" + COLUMNS + ") VALUES ("
                        + ":id, :tenant, :owner, :kind, :announcement, :title, :description, :price, :currency, :allocation, "
                        + ":lat, :lng, :radius, :days, :expires, :status, :taker, :created, :updated) "
                        + "ON CONFLICT (id) DO UPDATE SET status = EXCLUDED.status, taker_id = EXCLUDED.taker_id, "
                        + "updated_at = EXCLUDED.updated_at")
                .bind("id", l.getId()).bind("tenant", l.getTenantId()).bind("owner", l.getOwnerId())
                .bind("kind", l.getKind().name()).bind("title", l.getTitle())
                .bind("price", l.getPriceAmount()).bind("currency", l.getCurrency())
                .bind("allocation", l.getAllocation().name()).bind("lat", l.getCenter().latitude())
                .bind("lng", l.getCenter().longitude()).bind("radius", l.getRadiusKm())
                .bind("expires", l.getExpiresAt()).bind("status", l.getStatus().name())
                .bind("created", l.getCreatedAt()).bind("updated", l.getUpdatedAt());
        spec = nullable(spec, "announcement", l.getAnnouncementId(), UUID.class);
        spec = nullable(spec, "description", l.getDescription(), String.class);
        spec = nullable(spec, "days", l.getStorageDays(), Integer.class);
        spec = nullable(spec, "taker", l.getTakerId(), UUID.class);
        return spec.then().thenReturn(l);
    }

    private static <T> DatabaseClient.GenericExecuteSpec nullable(DatabaseClient.GenericExecuteSpec spec, String name,
                                                                  T value, Class<T> type) {
        return value == null ? spec.bindNull(name, type) : spec.bind(name, value);
    }

    @Override
    public Mono<BoardListing> findById(UUID tenantId, UUID listingId) {
        return db.sql("SELECT " + COLUMNS + " FROM tnt_link.board_listings WHERE tenant_id = :tenant AND id = :id")
                .bind("tenant", tenantId).bind("id", listingId).map((row, meta) -> toDomain(row)).one();
    }

    @Override
    public Mono<BoardListing> findByAnnouncementId(UUID tenantId, UUID announcementId) {
        return db.sql("SELECT " + COLUMNS + " FROM tnt_link.board_listings WHERE tenant_id = :tenant AND announcement_id = :a")
                .bind("tenant", tenantId).bind("a", announcementId).map((row, meta) -> toDomain(row)).one();
    }

    @Override
    public Flux<BoardListing> findNearby(UUID tenantId, double latitude, double longitude,
                                         Collection<BoardListingKind> kinds, Instant now, int limit) {
        // An entry of a person held out by a sanction (D-320) is masked, not deleted: it comes back when the hold is lifted.
        return db.sql("SELECT " + COLUMNS + " FROM tnt_link.board_listings l WHERE l.tenant_id = :tenant AND l.status = 'OPEN' "
                        + "AND l.expires_at > :now AND l.kind IN (:kinds) "
                        + "AND NOT EXISTS (SELECT 1 FROM tnt_link.person_standing_hold h WHERE h.user_id = l.owner_id) "
                        + "AND ST_DistanceSphere("
                        + "ST_MakePoint(center_longitude, center_latitude), ST_MakePoint(:lng, :lat)) <= radius_km * 1000 "
                        + "ORDER BY ST_DistanceSphere(ST_MakePoint(center_longitude, center_latitude), ST_MakePoint(:lng, :lat)), created_at DESC "
                        + "LIMIT :limit")
                .bind("tenant", tenantId).bind("now", now).bind("kinds", kinds.stream().map(Enum::name).toList())
                .bind("lat", latitude).bind("lng", longitude).bind("limit", limit)
                .map((row, meta) -> toDomain(row)).all();
    }

    @Override
    public Flux<BoardListing> findMine(UUID tenantId, UUID ownerId, int limit) {
        return db.sql("SELECT " + COLUMNS + " FROM tnt_link.board_listings WHERE tenant_id = :tenant AND owner_id = :owner "
                        + "ORDER BY created_at DESC LIMIT :limit")
                .bind("tenant", tenantId).bind("owner", ownerId).bind("limit", limit).map((row, meta) -> toDomain(row)).all();
    }

    @Override
    public Flux<BoardListing> findDueForExpiry(Instant now) {
        return db.sql("SELECT " + COLUMNS + " FROM tnt_link.board_listings WHERE status = 'OPEN' AND expires_at <= :now "
                        + "ORDER BY expires_at LIMIT 200")
                .bind("now", now).map((row, meta) -> toDomain(row)).all();
    }

    @Override
    public Mono<Boolean> claim(UUID tenantId, UUID listingId, UUID takerId, Instant now) {
        return db.sql("UPDATE tnt_link.board_listings SET status = 'ASSIGNED', taker_id = :taker, updated_at = :now "
                        + "WHERE tenant_id = :tenant AND id = :id AND status = 'OPEN' AND expires_at > :now "
                        + "AND NOT EXISTS (SELECT 1 FROM tnt_link.person_standing_hold h WHERE h.user_id = board_listings.owner_id)")
                .bind("taker", takerId).bind("now", now).bind("tenant", tenantId).bind("id", listingId)
                .fetch().rowsUpdated().map(n -> n > 0);
    }

    @Override
    public Mono<BoardOffer> saveOffer(BoardOffer o) {
        DatabaseClient.GenericExecuteSpec spec = db.sql("INSERT INTO tnt_link.board_listing_offers "
                        + "(id, listing_id, tenant_id, offerer_id, amount, note, created_at) "
                        + "VALUES (:id, :listing, :tenant, :offerer, :amount, :note, :created) "
                        + "ON CONFLICT (listing_id, offerer_id) DO UPDATE SET amount = EXCLUDED.amount, note = EXCLUDED.note, "
                        + "created_at = EXCLUDED.created_at")
                .bind("id", o.id()).bind("listing", o.listingId()).bind("tenant", o.tenantId())
                .bind("offerer", o.offererId()).bind("amount", o.amount()).bind("created", o.createdAt());
        spec = nullable(spec, "note", o.note(), String.class);
        return spec.then().thenReturn(o);
    }

    @Override
    public Flux<BoardOffer> findOffers(UUID tenantId, UUID listingId) {
        return db.sql("SELECT id, listing_id, tenant_id, offerer_id, amount, note, created_at FROM tnt_link.board_listing_offers "
                        + "WHERE tenant_id = :tenant AND listing_id = :listing ORDER BY amount, created_at")
                .bind("tenant", tenantId).bind("listing", listingId)
                .map((row, meta) -> new BoardOffer(row.get("id", UUID.class), row.get("listing_id", UUID.class),
                        row.get("tenant_id", UUID.class), row.get("offerer_id", UUID.class),
                        row.get("amount", BigDecimal.class), row.get("note", String.class), row.get("created_at", Instant.class)))
                .all();
    }

    @Override
    public Mono<Long> countOffers(UUID listingId) {
        return db.sql("SELECT COUNT(*) AS n FROM tnt_link.board_listing_offers WHERE listing_id = :id")
                .bind("id", listingId).map((row, meta) -> row.get("n", Long.class)).one().defaultIfEmpty(0L);
    }

    private static BoardListing toDomain(Row row) {
        return BoardListing.builder()
                .id(row.get("id", UUID.class)).tenantId(row.get("tenant_id", UUID.class))
                .ownerId(row.get("owner_id", UUID.class))
                .kind(BoardListingKind.valueOf(row.get("kind", String.class)))
                .announcementId(row.get("announcement_id", UUID.class))
                .title(row.get("title", String.class)).description(row.get("description", String.class))
                .priceAmount(row.get("price_amount", BigDecimal.class)).currency(row.get("currency", String.class))
                .allocation(BoardAllocation.valueOf(row.get("allocation", String.class)))
                .center(GeoPoint.of(row.get("center_latitude", Double.class), row.get("center_longitude", Double.class)))
                .radiusKm(row.get("radius_km", Double.class)).storageDays(row.get("storage_days", Integer.class))
                .expiresAt(row.get("expires_at", Instant.class))
                .status(BoardListingStatus.valueOf(row.get("status", String.class)))
                .takerId(row.get("taker_id", UUID.class)).createdAt(row.get("created_at", Instant.class))
                .updatedAt(row.get("updated_at", Instant.class)).build();
    }
}
