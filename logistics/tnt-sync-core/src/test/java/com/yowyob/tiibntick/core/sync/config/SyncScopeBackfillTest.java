package com.yowyob.tiibntick.core.sync.config;

import com.yowyob.tiibntick.core.sync.application.port.out.IEntityVersionRepository;
import com.yowyob.tiibntick.core.sync.domain.model.EntityVersionRecord;
import com.yowyob.tiibntick.core.sync.domain.model.enums.DeltaOperation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Rows indexed before D-362 get their scope keys; the job ends even when a payload gives nothing. */
class SyncScopeBackfillTest {

    private final IEntityVersionRepository repository = mock(IEntityVersionRepository.class);
    private final SyncScopeBackfill backfill = new SyncScopeBackfill(repository);

    private static EntityVersionRecord row(String id, String payload) {
        return new EntityVersionRecord("t", "DELIVERY", id, 1L, DeltaOperation.CREATED, payload,
                LocalDateTime.now(), "system");
    }

    @Test
    @DisplayName("each row without keys gets the keys of its payload; one with nothing readable gets an empty set")
    void rowsGetTheirKeys() {
        UUID sender = UUID.randomUUID();
        when(repository.findWithoutScope(anyInt())).thenReturn(Flux.just(
                row("a", "{\"payload\":{\"senderId\":\"" + sender + "\"}}"),
                row("b", "garbage")));
        when(repository.updateScope(any(), any(), any(), any())).thenReturn(Mono.empty());

        StepVerifier.create(backfill.drain(0)).expectNext(2L).verifyComplete();

        verify(repository).updateScope("t", "DELIVERY", "a", List.of("u:" + sender));
        verify(repository).updateScope(eq("t"), eq("DELIVERY"), eq("b"), eq(List.of()));
    }

    @Test
    @DisplayName("nothing to do costs one probe")
    void nothingToDo() {
        when(repository.findWithoutScope(anyInt())).thenReturn(Flux.empty());
        StepVerifier.create(backfill.drain(0)).expectNext(0L).verifyComplete();
    }
}
