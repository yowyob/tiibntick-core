package com.yowyob.tiibntick.core.billing.wallet.adapter.out.dispute;

import com.yowyob.tiibntick.common.tenant.PlatformTenant;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.ICompensationUseCase;
import com.yowyob.tiibntick.core.billing.wallet.application.port.in.command.PayCompensationCommand;
import com.yowyob.tiibntick.core.billing.wallet.domain.exception.WalletSettlementException;
import com.yowyob.tiibntick.core.dispute.application.port.outbound.IDisputeCompensationPort;
import com.yowyob.tiibntick.core.dispute.domain.exception.DisputeCompensationException;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * The dispute module's compensation port (declared in dispute-core, spec §4.3), paid by the Kernel compensation fund
 * (lot L5). Wallet failures become {@link DisputeCompensationException} with the same code and status, so the dispute
 * stays PENDING_COMPENSATION and the caller sees 409/503.
 */
@Component
public class KernelDisputeCompensationAdapter implements IDisputeCompensationPort {

    public static final String BENEFICIARY_INVALID = "COMPENSATION_BENEFICIARY_INVALID";

    private final ICompensationUseCase compensations;
    private com.yowyob.tiibntick.core.delivery.application.port.in.ParcelUseCase parcels;

    public KernelDisputeCompensationAdapter(ICompensationUseCase compensations) {
        this.compensations = compensations;
    }

    /** D-368: the declared value of the parcel under the dispute caps the indemnity. Optional (setter). */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setParcels(com.yowyob.tiibntick.core.delivery.application.port.in.ParcelUseCase parcels) {
        this.parcels = parcels;
    }

    /** The declared value of the parcel under this dispute; empty when there is none, or it cannot be read. */
    private Mono<BigDecimal> declaredValueOf(String disputeId) {
        UUID dispute = uuid(disputeId);
        if (parcels == null || dispute == null) {
            return Mono.empty();
        }
        return parcels.findParcelByOpenDispute(dispute)
                .mapNotNull(p -> p.getSpecification() != null ? p.getSpecification().declaredValue() : null)
                .onErrorResume(e -> Mono.empty());
    }

    @Override
    public Mono<String> pay(String tenantId, String disputeId, String beneficiaryActorId, BigDecimal amount,
                            String currency) {
        UUID beneficiary = uuid(beneficiaryActorId);
        if (beneficiary == null) {
            return Mono.error(new DisputeCompensationException(BENEFICIARY_INVALID, 409,
                    "The compensation beneficiary " + beneficiaryActorId + " is not a Core actor id"));
        }
        UUID tenant = uuid(tenantId);
        return declaredValueOf(disputeId).map(java.util.Optional::of).defaultIfEmpty(java.util.Optional.empty())
                .flatMap(declared -> compensations.payDisputeCompensation(new PayCompensationCommand(
                        tenant != null ? tenant : PlatformTenant.id(), disputeId, beneficiary, amount, currency,
                        declared.orElse(null))))
                .map(paid -> paid.kernelCompensationId().toString())
                .onErrorMap(WalletSettlementException.class,
                        e -> new DisputeCompensationException(e.getCode(), e.getHttpStatus(), e.getMessage()));
    }

    private static UUID uuid(String value) {
        try {
            return value == null ? null : UUID.fromString(value);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
