package com.yowyob.tiibntick.core.marketback.adapter.out.persistence.repository;

import com.yowyob.tiibntick.core.marketback.adapter.out.persistence.entity.MarketListingEntity;
import org.springframework.data.r2dbc.repository.Modifying;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Spring Data R2DBC repository for {@link MarketListingEntity}.
 *
 * <p>Ported from {@code tiibntick-market-backend}'s
 * {@code adapter.outbound.persistence.repository.R2dbcMarketListingRepository}.
 * Must live under {@code adapter.out.persistence.repository} to be picked up
 * by {@code MarketBackR2dbcConfig}'s {@code @EnableR2dbcRepositories}.</p>
 *
 * @author MANFOUO Braun
 */
public interface R2dbcMarketListingRepository extends ReactiveCrudRepository<MarketListingEntity, UUID> {

    Flux<MarketListingEntity> findByTenantId(String tenantId);

    Mono<MarketListingEntity> findByIdAndTenantId(UUID id, String tenantId);

    Mono<MarketListingEntity> findByProviderIdAndTenantId(UUID providerId, String tenantId);

    Flux<MarketListingEntity> findByStatusAndTenantId(String status, String tenantId);

    Flux<MarketListingEntity> findByProviderTypeAndTenantId(String providerType, String tenantId);

    Mono<MarketListingEntity> findBySeoSlugAndTenantId(String seoSlug, String tenantId);

    Mono<MarketListingEntity> findByQrCodeAndTenantId(String qrCode, String tenantId);

    Mono<Boolean> existsByProviderIdAndTenantId(UUID providerId, String tenantId);

    Mono<Long> countByTenantId(String tenantId);

    @Query("SELECT * FROM tnt_market.market_listings WHERE tenant_id = :tenantId AND average_rating >= :minRating")
    Flux<MarketListingEntity> findByMinRating(double minRating, String tenantId);

    /**
     * Listings whose coverage centre is within {@code radiusKm} of the point, nearest first. Audit 2026-12-25 (LMA-014):
     * the distance is computed in a sub-select and filtered outside it, because PostgreSQL does not accept an output alias in
     * a HAVING without GROUP BY; the cosine is clamped to [-1, 1] so that rounding at tiny distances cannot make {@code acos}
     * fail; a listing with no coverage centre has a NULL distance and is left out.
     */
    @Query("SELECT t.* FROM (SELECT l.*, (6371 * acos(LEAST(1.0, GREATEST(-1.0, " +
           "cos(radians(:lat)) * cos(radians(l.coverage_center_lat)) * " +
           "cos(radians(l.coverage_center_lng) - radians(:lng)) + sin(radians(:lat)) * " +
           "sin(radians(l.coverage_center_lat)))))) AS distance FROM tnt_market.market_listings l " +
           "WHERE l.tenant_id = :tenantId AND (CAST(:serviceType AS varchar) IS NULL OR l.id IN " +
           "(SELECT listing_id FROM tnt_market.service_offers WHERE service_type = CAST(:serviceType AS varchar)))) t " +
           "WHERE t.distance < :radiusKm ORDER BY t.distance")
    Flux<MarketListingEntity> findNearby(double lat, double lng, double radiusKm,
                                          String serviceType, String tenantId);

    /** Atomic view counter (LMA-013): no read-modify-write, so a concurrent suspension or approval is never overwritten. */
    @Modifying
    @Query("UPDATE tnt_market.market_listings SET view_count = view_count + 1 WHERE id = :id AND tenant_id = :tenantId")
    Mono<Integer> incrementViewCount(UUID id, String tenantId);
}
