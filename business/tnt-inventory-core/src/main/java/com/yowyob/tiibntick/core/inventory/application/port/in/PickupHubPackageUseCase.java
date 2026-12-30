package com.yowyob.tiibntick.core.inventory.application.port.in;
import reactor.core.publisher.Mono;
import java.util.UUID;
public interface PickupHubPackageUseCase {
    Mono<Void> pickupPackage(String trackingCode, UUID pickedUpByActorId);

    /**
     * Same, from a request of a tenant: an entry of another tenant is as good as unknown (audit 2026-12-25, SEC-008).
     * The default keeps implementations written before this overload working.
     */
    default Mono<Void> pickupPackage(UUID tenantId, String trackingCode, UUID pickedUpByActorId) {
        return pickupPackage(trackingCode, pickedUpByActorId);
    }
}
