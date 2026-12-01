package com.yowyob.tiibntick.core.inventory.application;

import com.yowyob.tiibntick.core.inventory.application.port.out.HubPackageEntryRepository;
import com.yowyob.tiibntick.core.inventory.application.service.HubInventoryApplicationService;
import com.yowyob.tiibntick.core.inventory.domain.exception.HubPackageNotFoundException;
import com.yowyob.tiibntick.core.inventory.domain.model.HubPackageEntry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-189 — the inventory entry of a deposit that never happened is removed, only while never picked up. */
@DisplayName("D-189 — cancel a hub deposit never picked up")
class CancelHubDepositTest {

    private final HubPackageEntryRepository repository = mock(HubPackageEntryRepository.class);
    private final HubInventoryApplicationService service = new HubInventoryApplicationService(repository);
    private final UUID entryId = UUID.randomUUID();

    @Test
    void neverPickedUp_isRemoved() {
        when(repository.deleteIfNotPickedUp(entryId)).thenReturn(Mono.just(true));
        StepVerifier.create(service.cancelDeposit(entryId)).verifyComplete();
        verify(repository).deleteIfNotPickedUp(entryId);
    }

    @Test
    void alreadyPickedUp_isRefusedAndKept() {
        HubPackageEntry picked = HubPackageEntry.deposit(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "TRK-1", null, null, null).markPickedUp(UUID.randomUUID());
        when(repository.deleteIfNotPickedUp(entryId)).thenReturn(Mono.just(false));
        when(repository.findById(entryId)).thenReturn(Mono.just(picked));
        StepVerifier.create(service.cancelDeposit(entryId)).expectError(IllegalStateException.class).verify();
    }

    @Test
    void unknown_isNotFound() {
        when(repository.deleteIfNotPickedUp(entryId)).thenReturn(Mono.just(false));
        when(repository.findById(entryId)).thenReturn(Mono.empty());
        StepVerifier.create(service.cancelDeposit(entryId)).expectError(HubPackageNotFoundException.class).verify();
    }
}
