package com.yowyob.tiibntick.core.inventory.application.port.out;
import com.yowyob.tiibntick.core.inventory.domain.model.HubPackageEntry;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.util.UUID;
public interface HubPackageEntryRepository {
    Mono<HubPackageEntry> save(HubPackageEntry entry);
    Mono<HubPackageEntry> findById(UUID id);
    Mono<HubPackageEntry> findByTrackingCode(String trackingCode);
    Flux<HubPackageEntry> findActiveByHub(UUID hubId);
    Flux<HubPackageEntry> findAllByHub(UUID hubId);

    /** Every entry (active or picked up) whose owner is the given actor. */
    Flux<HubPackageEntry> findAllByOwner(UUID ownerActorId);

    /**
     * D-189 — removes the entry only while it was never picked up, in one conditional statement.
     *
     * @return true when the entry was removed, false when nothing matched (unknown or already picked up)
     */
    Mono<Boolean> deleteIfNotPickedUp(UUID id);
}
