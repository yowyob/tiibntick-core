package com.yowyob.tiibntick.core.inventory.application.service;

import com.yowyob.tiibntick.core.inventory.application.port.in.*;
import com.yowyob.tiibntick.core.inventory.application.port.out.*;
import com.yowyob.tiibntick.core.inventory.domain.event.StockLowEvent;
import com.yowyob.tiibntick.core.inventory.domain.exception.StockEntryNotFoundException;
import com.yowyob.tiibntick.core.inventory.domain.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.yowyob.tiibntick.core.inventory.domain.exception.InsufficientStockException;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Application service for inventory stock management.
 *
 * <p>Coordinates stock operations (receive, reserve, release, consume) with movement
 * recording and automatic alert generation when stock falls below the reorder threshold.</p>
 *
 * <p><b>Kernel integration:</b> When creating a new stock entry, this service optionally
 * queries the Kernel (RT-comops-inventory-core) via {@link KernelInventoryPort} to resolve
 * a matching {@code kernelStockEntryId}. The Kernel link is non-blocking and optional —
 * the TNT stock entry is always created even when no Kernel counterpart exists.</p>
 *
 * @author MANFOUO Braun
 */
@Service("tntInventoryService")
public class InventoryApplicationService implements
        ReserveStockUseCase,
        ReleaseStockUseCase,
        ReceiveStockUseCase,
        ConsumeStockUseCase,
        GetStockEntryUseCase,
        GetLowStockAlertsUseCase {

    private static final Logger log = LoggerFactory.getLogger(InventoryApplicationService.class);

    private final StockEntryRepository stockEntryRepository;
    private final InventoryMovementRepository movementRepository;
    private final InventoryAlertRepository alertRepository;
    private final InventoryEventPublisherPort eventPublisher;

    /**
     * Outbound port to the Yowyob Kernel inventory.
     * Optional — injected with a lenient qualifier to allow null-safe usage.
     */
    private final KernelInventoryPort kernelInventoryPort;

    public InventoryApplicationService(StockEntryRepository stockEntryRepository,
                                        InventoryMovementRepository movementRepository,
                                        InventoryAlertRepository alertRepository,
                                        InventoryEventPublisherPort eventPublisher,
                                        KernelInventoryPort kernelInventoryPort) {
        this.stockEntryRepository = stockEntryRepository;
        this.movementRepository = movementRepository;
        this.alertRepository = alertRepository;
        this.eventPublisher = eventPublisher;
        this.kernelInventoryPort = kernelInventoryPort;
    }

    /**
     * {@inheritDoc}
     *
     * <p>If no stock entry exists yet for the product/warehouse combination, a new one
     * is created. The Kernel is queried asynchronously to attempt linking a
     * {@code kernelStockEntryId} before the first movement is recorded.</p>
     */
    @Transactional
    @Override
    public Mono<Void> receiveStock(ReceiveStockCommand cmd) {
        if (cmd.quantity() <= 0) {
            return Mono.error(new IllegalArgumentException("amount must be positive"));
        }
        return stockEntryRepository.findByProductAndWarehouse(
                        cmd.tenantId(), cmd.productId(), cmd.warehouseId())
                .switchIfEmpty(resolveOrCreateStockEntry(cmd)
                        .flatMap(stockEntryRepository::createIfAbsent))
                .flatMap(entry -> applyAndRecord(entry, cmd.quantity(), 0.0, MovementType.ENTRY_PURCHASE,
                        cmd.reference(), cmd.notes(), cmd.performedBy()))
                .then();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Locks the requested quantity for a future dispatch. Fails if insufficient
     * available stock (total − already reserved).</p>
     */
    @Transactional
    @Override
    public Mono<Void> reserveStock(ReserveStockCommand cmd) {
        return stockEntryRepository.findByProductAndWarehouse(
                        cmd.tenantId(), cmd.productId(), cmd.warehouseId())
                .switchIfEmpty(Mono.error(new StockEntryNotFoundException(
                        cmd.productId(), cmd.warehouseId())))
                .flatMap(entry -> applyAndRecord(entry, 0.0, requirePositive(cmd.quantity()),
                        MovementType.RESERVED, cmd.reference(), null, null))
                .then();
    }

    /** {@inheritDoc} */
    @Transactional
    @Override
    public Mono<Void> releaseStock(UUID tenantId, UUID productId, UUID warehouseId,
                                    double quantity, String reference) {
        return stockEntryRepository.findByProductAndWarehouse(tenantId, productId, warehouseId)
                .switchIfEmpty(Mono.error(new StockEntryNotFoundException(productId, warehouseId)))
                .flatMap(entry -> applyAndRecord(entry, 0.0, -requirePositive(quantity),
                        MovementType.RESERVATION_RELEASED, reference, null, null))
                .then();
    }

    /** {@inheritDoc} */
    @Transactional
    @Override
    public Mono<Void> consumeStock(UUID tenantId, UUID productId, UUID warehouseId,
                                    double quantity, String reference, UUID performedBy) {
        return stockEntryRepository.findByProductAndWarehouse(tenantId, productId, warehouseId)
                .switchIfEmpty(Mono.error(new StockEntryNotFoundException(productId, warehouseId)))
                .flatMap(entry -> applyAndRecord(entry, -requirePositive(quantity), 0.0,
                        MovementType.EXIT_SALE, reference, null, performedBy))
                .flatMap(this::checkAndTriggerAlert)
                .then();
    }

    private static double requirePositive(double amount) {
        if (amount <= 0) throw new IllegalArgumentException("amount must be positive");
        return amount;
    }

    /**
     * Applies the change in one conditional statement, then records the movement and returns the line as stored
     * (audit 2026-12-25, REA-007). A refused change is an {@link InsufficientStockException}.
     */
    private Mono<StockEntry> applyAndRecord(StockEntry entry, double quantityDelta, double reservedDelta,
                                            MovementType type, String reference, String notes, UUID performedBy) {
        double moved = quantityDelta != 0.0 ? Math.abs(quantityDelta) : Math.abs(reservedDelta);
        return stockEntryRepository.applyDelta(entry.tenantId(), entry.id(), quantityDelta, reservedDelta)
                .flatMap(applied -> {
                    if (!applied) {
                        return stockEntryRepository.findById(entry.id())
                                .defaultIfEmpty(entry)
                                .flatMap(now -> Mono.<StockEntry>error(new InsufficientStockException(
                                        entry.productId(), entry.warehouseId(), moved, now.availableQuantity())));
                    }
                    InventoryMovement movement = InventoryMovement.record(
                            entry.tenantId(), entry.id(), entry.productId(), entry.warehouseId(),
                            type, moved, reference, notes, performedBy);
                    return movementRepository.save(movement)
                            .then(stockEntryRepository.findById(entry.id()));
                });
    }

    /** {@inheritDoc} */
    @Override
    public Mono<StockEntry> getStockEntry(UUID tenantId, UUID productId, UUID warehouseId) {
        return stockEntryRepository.findByProductAndWarehouse(tenantId, productId, warehouseId)
                .switchIfEmpty(Mono.error(new StockEntryNotFoundException(productId, warehouseId)));
    }

    /** {@inheritDoc} */
    @Override
    public Flux<InventoryAlert> getLowStockAlerts(UUID tenantId) {
        return alertRepository.findUnacknowledgedByTenant(tenantId);
    }

    // ── Private helpers ──────────────────────────────────────────────────────

    /**
     * Creates a new stock entry for the given product/warehouse combination.
     * Optionally resolves a Kernel stock entry link before persisting.
     *
     * <p>The Kernel lookup is best-effort — any failure returns an unlinked entry.</p>
     *
     * @param cmd the receive stock command carrying tenant, product, and warehouse IDs
     * @return a Mono emitting the newly created (and possibly Kernel-linked) StockEntry
     */
    private Mono<StockEntry> resolveOrCreateStockEntry(ReceiveStockCommand cmd) {
        StockEntry base = StockEntry.create(cmd.tenantId(), cmd.productId(),
                cmd.warehouseId(), "UNIT", null);
        return kernelInventoryPort
                .findByProductAndWarehouse(cmd.productId(), cmd.warehouseId(), cmd.tenantId())
                .map(kernelDto -> {
                    log.debug("Linked TNT stock entry to Kernel stockEntryId={}",
                            kernelDto.kernelStockEntryId());
                    return base.withKernelStockEntryId(kernelDto.kernelStockEntryId());
                })
                .defaultIfEmpty(base); // Kernel link is optional — proceed without it
    }

    /**
     * Checks if stock has dropped below the reorder threshold and triggers
     * a persistent alert and a Kafka event if so.
     *
     * @param entry the updated stock entry after a consume operation
     * @return Mono completing after alert persistence and event publication
     */
    private Mono<Void> checkAndTriggerAlert(StockEntry entry) {
        if (!entry.needsReorder()) return Mono.empty();
        AlertType alertType = entry.isOutOfStock() ? AlertType.OUT_OF_STOCK : AlertType.LOW_STOCK;
        InventoryAlert alert = InventoryAlert.trigger(
                entry.tenantId(), entry.productId(), entry.warehouseId(),
                alertType, entry.availableQuantity(), entry.reorderThreshold());
        return alertRepository.save(alert)
                .then(eventPublisher.publishStockLow(StockLowEvent.of(
                        entry.productId(), entry.warehouseId(), entry.tenantId(),
                        entry.availableQuantity(), entry.reorderThreshold())));
    }
}
