package com.yowyob.tiibntick.core.agency.commission.application.service;

import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.core.agency.commission.adapter.in.web.dto.CommissionResponse;
import com.yowyob.tiibntick.core.agency.commission.adapter.out.persistence.CommissionRecordR2dbcRepository;
import com.yowyob.tiibntick.core.agency.commission.adapter.out.persistence.entity.CommissionRecordEntity;
import com.yowyob.tiibntick.core.agency.commission.application.mapper.CommissionMapper;
import com.yowyob.tiibntick.core.agency.commission.domain.CommissionRecord;
import com.yowyob.tiibntick.core.agency.commission.domain.vo.CommissionStatus;
import com.yowyob.tiibntick.core.agency.org.adapter.out.persistence.AgencyRegistryR2dbcRepository;
import com.yowyob.tiibntick.core.agency.workforce.adapter.out.persistence.DelivererR2dbcRepository;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyAccessGuard;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Commission lifecycle — payout orchestrated via billing-wallet (platform Core).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CommissionService {

    private final CommissionRecordR2dbcRepository commissionRepo;
    private final AgencyRegistryR2dbcRepository agencyRepo;
    private final DelivererR2dbcRepository delivererRepo;
    private final AgencyAccessGuard agencyAccess;

    public Flux<CommissionResponse> listByAgency(UUID tenantId, UUID agencyId) {
        return agencyAccess.requireMember(tenantId, agencyId)
                .thenMany(Flux.defer(() -> commissionRepo.findByAgencyIdAndTenantId(agencyId, tenantId)
                        .map(CommissionMapper::toDomain)
                        .map(CommissionMapper::toResponse)));
    }

    /**
     * The commissions of a deliverer, restricted to those of the agencies the caller belongs to (D-363): a deliverer can
     * work for several agencies, and one agency must not read what another owes.
     */
    public Flux<CommissionResponse> listByDeliverer(UUID tenantId, UUID delivererId) {
        return commissionRepo.findByDelivererIdAndTenantId(delivererId, tenantId)
                .concatMap(entity -> agencyAccess.requireMember(tenantId, entity.getAgencyId())
                        .then(Mono.just(entity))
                        .onErrorResume(ResponseStatusException.class, forbidden -> Mono.empty()))
                .map(CommissionMapper::toDomain)
                .map(CommissionMapper::toResponse);
    }

    public Mono<CommissionResponse> getById(UUID tenantId, UUID commissionId) {
        return requireCommissionEntity(commissionId, tenantId)
                .flatMap(entity -> agencyAccess.requireMember(tenantId, entity.getAgencyId()).thenReturn(entity))
                .map(CommissionMapper::toDomain)
                .map(CommissionMapper::toResponse);
    }

    /**
     * Records a commission. For a mission, the commission of a deliverer is recorded once: a replayed delivery (a retried
     * call, a replayed event) returns the commission already there instead of adding another one (audit 2026-12-25,
     * LMA-026). How the amount is computed is not decided here.
     */
    @Transactional
    public Mono<CommissionResponse> create(CreateInput input) {
        return requireAgency(input.agencyId(), input.tenantId())
                .then(requireDeliverer(input.delivererId(), input.tenantId()))
                .then(Mono.defer(() -> input.missionId() == null ? Mono.<CommissionRecordEntity>empty()
                        : commissionRepo.findByMissionIdAndDelivererIdAndTenantId(
                                input.missionId(), input.delivererId(), input.tenantId()).next()))
                .switchIfEmpty(Mono.defer(() -> {
                    Instant now = Instant.now();
                    String currency = input.currency() != null ? input.currency() : "XAF";
                    CommissionRecord record = CommissionRecord.create(
                            UUID.randomUUID(), input.tenantId(), input.agencyId(),
                            input.delivererId(), input.missionId(),
                            input.amount(), currency, now);
                    return commissionRepo.save(CommissionMapper.toEntity(record));
                }))
                .map(CommissionMapper::toDomain)
                .map(CommissionMapper::toResponse);
    }

    @Transactional
    public Mono<CommissionResponse> validate(UUID tenantId, UUID commissionId) {
        return mutate(commissionId, tenantId, c -> c.validate(Instant.now()));
    }

    /**
     * Agency commission payout is DISABLED since the Kernel wallet migration.
     *
     * <p>Paying a commission means crediting the deliverer's wallet with nobody present to confirm
     * it; the Kernel only moves money with the owner's one-time code and has no server-to-server
     * credit (Kernel request R1, docs/audits/remediation/kernel-wallet-migration.md). The check
     * runs <em>before</em> any state change so a refused payout never leaves a commission marked
     * PAID. Settle it by hand, then call {@link #confirmWalletPayment}.
     */
    public Mono<CommissionResponse> pay(UUID tenantId, UUID commissionId) {
        return requireCommissionEntity(commissionId, tenantId)
                .flatMap(entity -> agencyAccess.requireMember(tenantId, entity.getAgencyId()))
                .then(Mono.<CommissionResponse>error(new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_IMPLEMENTED,
                        "Agency commission payout is not supported by the Kernel wallet: it cannot credit a "
                                + "deliverer without their confirmation code (Kernel request R1). "
                                + "Settle the commission manually.")));
    }

    @Transactional
    public Mono<CommissionResponse> dispute(UUID tenantId, UUID commissionId, String reason) {
        return mutate(commissionId, tenantId, c -> c.dispute(reason, Instant.now()));
    }

    /**
     * Marks a VALIDATED commission PAID when its wallet payment is confirmed. The wallet confirms every payment of the
     * platform, and only those whose {@code invoiceId} is an agency commission concern this module: an unknown id is
     * therefore not an error (completes empty), so that the Kafka listener does not dead-letter foreign payments.
     */
    @Transactional
    public Mono<Void> confirmWalletPayment(UUID tenantId, UUID commissionId) {
        return commissionRepo.findByIdAndTenantId(commissionId, tenantId)
                .flatMap(entity -> {
                    CommissionRecord record = CommissionMapper.toDomain(entity);
                    if (record.getStatus() == CommissionStatus.PAID) {
                        return Mono.empty();
                    }
                    if (record.getStatus() == CommissionStatus.VALIDATED) {
                        record.pay(Instant.now());
                        return commissionRepo.save(CommissionMapper.toEntity(record)).then();
                    }
                    log.debug("Wallet confirmation ignored commissionId={} status={}",
                            commissionId, record.getStatus());
                    return Mono.empty();
                });
    }

    private Mono<CommissionResponse> mutate(UUID commissionId, UUID tenantId,
                                            java.util.function.Consumer<CommissionRecord> action) {
        return requireCommissionEntity(commissionId, tenantId)
                .flatMap(entity -> agencyAccess.requireMember(tenantId, entity.getAgencyId()).thenReturn(entity))
                .flatMap(entity -> {
                    CommissionRecord record = CommissionMapper.toDomain(entity);
                    action.accept(record);
                    return commissionRepo.save(CommissionMapper.toEntity(record));
                })
                .map(CommissionMapper::toDomain)
                .map(CommissionMapper::toResponse);
    }

    private Mono<CommissionRecord> requireCommission(UUID commissionId, UUID tenantId) {
        return requireCommissionEntity(commissionId, tenantId).map(CommissionMapper::toDomain);
    }

    private Mono<com.yowyob.tiibntick.core.agency.commission.adapter.out.persistence.entity.CommissionRecordEntity>
    requireCommissionEntity(UUID commissionId, UUID tenantId) {
        return commissionRepo.findByIdAndTenantId(commissionId, tenantId)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "COMMISSION_NOT_FOUND", "Commission not found: " + commissionId)));
    }

    private Mono<Void> requireAgency(UUID agencyId, UUID tenantId) {
        return agencyRepo.findByIdAndTenantId(agencyId, tenantId)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "AGENCY_NOT_FOUND", "Agency not found: " + agencyId)))
                .then();
    }

    private Mono<Void> requireDeliverer(UUID delivererId, UUID tenantId) {
        return delivererRepo.findByIdAndTenantId(delivererId, tenantId)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "DELIVERER_NOT_FOUND", "Deliverer not found: " + delivererId)))
                .then();
    }

    public record CreateInput(
            UUID tenantId, UUID agencyId, UUID delivererId, UUID missionId,
            BigDecimal amount, String currency) {}
}
