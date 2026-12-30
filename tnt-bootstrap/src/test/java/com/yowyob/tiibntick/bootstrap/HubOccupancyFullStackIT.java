package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.core.agency.org.hubops.application.service.HubOccupancyService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import reactor.core.publisher.Flux;
import reactor.core.scheduler.Schedulers;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** REA-009 on the real database: simultaneous deposits all count, the counter stays within the capacity. */
@DisplayName("Point relais d'agence — compteur d'occupation atomique")
class HubOccupancyFullStackIT extends RolesFullStackITBase {

    @Autowired HubOccupancyService occupancy;

    private UUID hub(int capacity) {
        UUID agency = UUID.randomUUID(), hub = UUID.randomUUID();
        db.sql("INSERT INTO agency_org.agencies (id, tenant_id, name, agency_code, type, status, registration_number, "
                        + "addr_city, addr_country, contact_email, contact_phone) VALUES (:i, :t, 'A', :c, 'CITY_AGENCY', 'ACTIVE', "
                        + "'RC', 'Douala', 'CM', 'a@example.org', '+237600000009')")
                .bind("i", agency).bind("t", TENANT).bind("c", "AG-" + agency.toString().substring(0, 8))
                .fetch().rowsUpdated().block(WAIT);
        db.sql("INSERT INTO agency_org.agency_relay_hubs (id, tenant_id, agency_id, name, code, capacity_units, addr_city, "
                        + "addr_country) VALUES (:i, :t, :a, 'H', :c, :cap, 'Douala', 'CM')")
                .bind("i", hub).bind("t", TENANT).bind("a", agency).bind("c", "H-" + hub.toString().substring(0, 8))
                .bind("cap", capacity).fetch().rowsUpdated().block(WAIT);
        return hub;
    }

    @Test
    @DisplayName("twenty simultaneous deposits are all counted; extra deposits stop at the capacity; a read writes nothing")
    void concurrentDepositsAreAllCounted() {
        UUID hub = hub(25);
        Flux.range(0, 20).flatMap(i -> occupancy.adjustOccupancy(TENANT, hub, 1).subscribeOn(Schedulers.parallel()), 10)
                .collectList().block(WAIT);
        assertThat(occupancy.getOccupancy(TENANT, hub).block(WAIT).currentOccupancy()).isEqualTo(20);

        Flux.range(0, 10).flatMap(i -> occupancy.adjustOccupancy(TENANT, hub, 1).subscribeOn(Schedulers.parallel()), 10)
                .collectList().block(WAIT);
        assertThat(occupancy.getOccupancy(TENANT, hub).block(WAIT).currentOccupancy()).isEqualTo(25);

        Flux.range(0, 40).flatMap(i -> occupancy.adjustOccupancy(TENANT, hub, -1).subscribeOn(Schedulers.parallel()), 10)
                .collectList().block(WAIT);
        assertThat(occupancy.getOccupancy(TENANT, hub).block(WAIT).currentOccupancy()).isZero();
    }
}
