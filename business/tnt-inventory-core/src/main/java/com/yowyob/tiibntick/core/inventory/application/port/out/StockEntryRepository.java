package com.yowyob.tiibntick.core.inventory.application.port.out;
import com.yowyob.tiibntick.core.inventory.domain.model.StockEntry;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.util.UUID;
public interface StockEntryRepository {
    Mono<StockEntry> save(StockEntry entry);
    Mono<StockEntry> findByProductAndWarehouse(UUID tenantId, UUID productId, UUID warehouseId);
    Mono<StockEntry> findById(UUID id);
    Flux<StockEntry> findByTenantId(UUID tenantId);
    Flux<StockEntry> findNeedingReorder(UUID tenantId);

    /**
     * Applies a signed change to the quantities of one line in a single conditional statement (audit 2026-12-25,
     * REA-007): the database adds the deltas, never lets the reservation go below 0 and refuses the change when the
     * result would leave less than the reserved stock. Two simultaneous operations therefore both count and never
     * overspend. Emits {@code true} when the change was applied, {@code false} when the guard refused it.
     */
    Mono<Boolean> applyDelta(UUID tenantId, UUID entryId, double quantityDelta, double reservedDelta);

    /** Inserts the empty line of a product/warehouse pair if nobody did yet; returns the stored line either way. */
    Mono<StockEntry> createIfAbsent(StockEntry empty);
}
