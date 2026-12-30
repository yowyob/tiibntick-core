package com.yowyob.tiibntick.core.delivery.adapter.out.media;

import com.yowyob.tiibntick.core.delivery.application.port.out.DeliveryProofRepository;
import com.yowyob.tiibntick.core.media.port.outbound.IMediaRetentionHold;
import java.util.UUID;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** The media purge keeps the photo and the signature of a proof of delivery frozen by an open dispute (D-371, LOG-M-003). */
@Component
public class DeliveryProofMediaHold implements IMediaRetentionHold {

    private final DeliveryProofRepository proofs;

    public DeliveryProofMediaHold(DeliveryProofRepository proofs) {
        this.proofs = proofs;
    }

    @Override
    public Mono<Boolean> isHeld(UUID fileId) {
        return proofs.isFileHeld(fileId);
    }
}
