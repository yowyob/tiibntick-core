package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.core.inventory.application.service.InventoryApplicationService;
import com.yowyob.tiibntick.core.inventory.application.port.in.ReceiveStockCommand;
import com.yowyob.tiibntick.core.inventory.application.port.in.ReserveStockCommand;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** REA-007 on the real database: simultaneous receipts all count, simultaneous reservations never overspend. */
@DisplayName("Stock — mises à jour atomiques sur PostgreSQL")
class StockConcurrencyFullStackIT extends RolesFullStackITBase {

    @Autowired InventoryApplicationService inventory;

    @Test
    void concurrentReceiptsAddUpAndReservationsNeverOverspend() {
        UUID product = UUID.randomUUID(), warehouse = UUID.randomUUID();
        Flux.range(0, 10).flatMap(i -> inventory.receiveStock(
                        new ReceiveStockCommand(TENANT, product, warehouse, 5.0, "PO-" + i, null, null))
                .subscribeOn(Schedulers.parallel()), 10).collectList().block(WAIT);
        assertThat(inventory.getStockEntry(TENANT, product, warehouse).block(WAIT).quantity()).isEqualTo(50.0);

        // 10 simultaneous reservations of 8 on 50 available: exactly 6 fit (48), the other 4 are refused
        long ok = Flux.range(0, 10).flatMap(i -> inventory.reserveStock(
                        new ReserveStockCommand(TENANT, product, warehouse, 8.0, "O-" + i))
                .thenReturn(true).onErrorReturn(false).subscribeOn(Schedulers.parallel()), 10)
                .filter(Boolean::booleanValue).count().block(WAIT);
        var entry = inventory.getStockEntry(TENANT, product, warehouse).block(WAIT);
        assertThat(ok).isEqualTo(6);
        assertThat(entry.reservedQuantity()).isEqualTo(48.0);
        assertThat(entry.availableQuantity()).isEqualTo(2.0);
    }
}
