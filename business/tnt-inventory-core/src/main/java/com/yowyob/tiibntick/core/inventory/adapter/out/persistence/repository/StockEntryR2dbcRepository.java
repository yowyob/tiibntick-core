package com.yowyob.tiibntick.core.inventory.adapter.out.persistence.repository;
import com.yowyob.tiibntick.core.inventory.adapter.out.persistence.entity.StockEntryEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.util.UUID;
public interface StockEntryR2dbcRepository extends ReactiveCrudRepository<StockEntryEntity, UUID> {
    @Query("SELECT * FROM tnt_stock_entries WHERE tenant_id = :tenantId AND product_id = :productId AND warehouse_id = :warehouseId")
    Mono<StockEntryEntity> findByTenantIdAndProductIdAndWarehouseId(UUID tenantId, UUID productId, UUID warehouseId);
    Flux<StockEntryEntity> findByTenantId(UUID tenantId);
    @Query("SELECT * FROM tnt_stock_entries WHERE tenant_id = :tenantId AND reorder_threshold IS NOT NULL AND (quantity - reserved_quantity) <= reorder_threshold")
    Flux<StockEntryEntity> findNeedingReorder(UUID tenantId);

    @org.springframework.data.r2dbc.repository.Modifying
    @Query("UPDATE tnt_stock_entries SET quantity = quantity + :dq, "
            + "reserved_quantity = GREATEST(0, reserved_quantity + :dr), "
            + "last_movement_at = now(), updated_at = now() "
            + "WHERE id = :id AND tenant_id = :tenantId AND quantity + :dq >= 0 "
            + "AND quantity + :dq - GREATEST(0, reserved_quantity + :dr) >= 0")
    Mono<Integer> applyDelta(UUID id, UUID tenantId, double dq, double dr);

    /** Race-free creation: the loser of two simultaneous first receipts inserts nothing instead of aborting the transaction. */
    @org.springframework.data.r2dbc.repository.Modifying
    @Query("INSERT INTO tnt_stock_entries (id, tenant_id, product_id, warehouse_id, kernel_stock_entry_id, quantity, "
            + "reserved_quantity, unit, reorder_threshold, created_at, updated_at) "
            + "VALUES (:id, :tenantId, :productId, :warehouseId, :kernelId, 0, 0, :unit, :threshold, now(), now()) "
            + "ON CONFLICT (tenant_id, product_id, warehouse_id) DO NOTHING")
    Mono<Integer> insertIfAbsent(UUID id, UUID tenantId, UUID productId, UUID warehouseId, UUID kernelId, String unit,
                                 Double threshold);
}
