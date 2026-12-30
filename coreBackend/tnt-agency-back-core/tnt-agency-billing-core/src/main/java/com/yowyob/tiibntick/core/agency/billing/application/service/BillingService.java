package com.yowyob.tiibntick.core.agency.billing.application.service;

import com.yowyob.tiibntick.common.exception.TntNotFoundException;
import com.yowyob.tiibntick.common.exception.TntValidationException;
import com.yowyob.tiibntick.core.agency.assignment.application.service.MissionService;
import com.yowyob.tiibntick.core.agency.assignment.domain.AgencyMission;
import com.yowyob.tiibntick.core.agency.assignment.domain.vo.MissionStatus;
import com.yowyob.tiibntick.core.agency.billing.adapter.out.clients.BillingEvaluatorPort;
import com.yowyob.tiibntick.core.agency.billing.adapter.out.clients.BillingPolicyCorePort;
import com.yowyob.tiibntick.core.agency.billing.adapter.out.clients.BillingPricingPort;
import com.yowyob.tiibntick.core.agency.billing.adapter.out.clients.InvoiceGenerationPort;
import com.yowyob.tiibntick.core.agency.billing.adapter.out.persistence.AgencyBillingPolicyR2dbcRepository;
import com.yowyob.tiibntick.core.agency.billing.adapter.out.persistence.InvoiceRecordR2dbcRepository;
import com.yowyob.tiibntick.core.agency.billing.application.mapper.BillingMapper;
import com.yowyob.tiibntick.core.agency.billing.domain.BillingPolicy;
import com.yowyob.tiibntick.core.agency.billing.domain.InvoiceRecord;
import com.yowyob.tiibntick.core.agency.org.application.service.AgencyAccessGuard;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BillingService {

    private final AgencyBillingPolicyR2dbcRepository billingPolicyRepo;
    private final InvoiceRecordR2dbcRepository invoiceRepo;
    private final BillingPolicyCorePort billingPolicyCore;
    private final BillingPricingPort billingPricing;
    private final BillingEvaluatorPort billingEvaluator;
    private final InvoiceGenerationPort invoiceGeneration;
    private final MissionService missionService;
    private final AgencyAccessGuard agencyAccess;

    @Transactional
    public Mono<BillingPolicy> createPolicy(CreatePolicyInput input) {
        validate(input);
        return agencyAccess.requireMember(input.tenantId(), input.agencyId())
                .then(Mono.defer(() -> doCreatePolicy(input)));
    }

    private Mono<BillingPolicy> doCreatePolicy(CreatePolicyInput input) {
        Instant now = Instant.now();
        BillingPolicy policy = BillingPolicy.create(
                UUID.randomUUID(), input.tenantId(), input.agencyId(), input.name(),
                input.description(), input.currency(), input.basePrice(),
                input.pricePerKm(), input.pricePerKg(), input.minPrice(), now
        );
        return billingPolicyCore.createPolicy(new BillingPolicyCorePort.CreatePolicyRequest(
                        input.tenantId(), input.agencyId(), input.name(), input.description(),
                        input.currency(), input.basePrice(), input.pricePerKm(),
                        input.pricePerKg(), input.minPrice()
                ))
                .defaultIfEmpty(new BillingPolicyCorePort.PolicyView(null, input.name(), "DRAFT"))
                .map(view -> {
                    if (view.id() != null) {
                        policy.linkCorePolicy(view.id(), now);
                    }
                    return policy;
                })
                .flatMap(p -> billingPolicyRepo.save(BillingMapper.toEntity(p)))
                .map(BillingMapper::toDomain);
    }

    @Transactional
    public Mono<BillingPolicy> activatePolicy(UUID tenantId, UUID policyId) {
        return requireMemberPolicy(tenantId, policyId)
                .flatMap(policy -> {
                    policy.activate(Instant.now());
                    // audit 2026-12-25 (LMA-023): the local state follows the Core. An error of the Core is no longer
                    // swallowed (it used to leave a policy active here and not there); nothing is saved then.
                    Mono<?> core = policy.getCorePolicyId() == null
                            ? Mono.empty() // a policy without a twin in the Core (created while it did not answer)
                            : billingPolicyCore.activatePolicy(policy.getCorePolicyId());
                    return core.then(Mono.defer(() -> billingPolicyRepo.save(BillingMapper.toEntity(policy))))
                            .map(BillingMapper::toDomain);
                });
    }

    @Transactional
    public Mono<BillingPolicy> archivePolicy(UUID tenantId, UUID policyId) {
        return requireMemberPolicy(tenantId, policyId)
                .flatMap(policy -> {
                    policy.archive(Instant.now());
                    // audit 2026-12-25 (LMA-023): the local state follows the Core. An error of the Core is no longer
                    // swallowed (it used to leave a policy active here and not there); nothing is saved then.
                    Mono<?> core = policy.getCorePolicyId() == null
                            ? Mono.empty() // a policy without a twin in the Core (created while it did not answer)
                            : billingPolicyCore.archivePolicy(policy.getCorePolicyId());
                    return core.then(Mono.defer(() -> billingPolicyRepo.save(BillingMapper.toEntity(policy))))
                            .map(BillingMapper::toDomain);
                });
    }

    public Flux<BillingPolicy> listByAgency(UUID tenantId, UUID agencyId) {
        return agencyAccess.requireMember(tenantId, agencyId)
                .thenMany(Flux.defer(() -> billingPolicyRepo.findByAgencyIdAndTenantId(agencyId, tenantId)
                        .map(BillingMapper::toDomain)));
    }

    public Mono<BillingPolicy> getPolicy(UUID tenantId, UUID policyId) {
        return requireMemberPolicy(tenantId, policyId);
    }

    public Mono<BillingPolicy> findActiveByAgency(UUID tenantId, UUID agencyId) {
        return billingPolicyRepo.findActiveByAgencyIdAndTenantId(agencyId, tenantId)
                .map(BillingMapper::toDomain)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "BILLING_POLICY_NOT_FOUND",
                        "Aucune politique tarifaire active pour cette agence"
                )));
    }

    public Mono<EstimateResult> estimate(UUID tenantId, UUID agencyId, double distanceKm, double weightKg) {
        if (agencyId == null) {
            return Mono.error(new TntValidationException("agencyId is required"));
        }
        if (!Double.isFinite(distanceKm) || distanceKm < 0 || !Double.isFinite(weightKg) || weightKg < 0) {
            return Mono.error(new TntValidationException("distanceKm and weightKg must be zero or positive numbers"));
        }
        return agencyAccess.requireMember(tenantId, agencyId)
                .then(Mono.defer(() -> doEstimate(tenantId, agencyId, distanceKm, weightKg)));
    }

    private Mono<EstimateResult> doEstimate(UUID tenantId, UUID agencyId, double distanceKm, double weightKg) {
        return findActiveByAgency(tenantId, agencyId)
                .flatMap(policy -> billingPricing.evaluate(new BillingPricingPort.PricingRequest(
                                tenantId, agencyId, resolveCorePolicyId(policy), null, distanceKm, weightKg
                        ))
                        .map(pricing -> new EstimateResult(pricing.amount(), pricing.currency(), policy.getName()))
                        .switchIfEmpty(
                                billingEvaluator.evaluate(new BillingEvaluatorPort.BillingEvaluationRequest(
                                                tenantId, agencyId, resolveCorePolicyId(policy),
                                                distanceKm, weightKg, 0.0, null
                                        ))
                                        .map(result -> {
                                            BigDecimal amount = result.amount().compareTo(BigDecimal.ZERO) > 0
                                                    ? result.amount()
                                                    : policy.estimate(distanceKm, weightKg);
                                            String currency = result.currency() != null
                                                    ? result.currency()
                                                    : policy.getCurrency();
                                            return new EstimateResult(amount, currency, policy.getName());
                                        })
                        ));
    }

    /**
     * Invoices a delivered mission once. A second call returns the invoice already issued instead of asking the
     * billing engine for another one; when the engine does not answer, the call fails (no invoice number is invented
     * here, it used to be derived from the mission id and could collide).
     */
    public Mono<InvoiceRecord> generateInvoice(UUID tenantId, UUID agencyId, UUID missionId) {
        if (agencyId == null) {
            return Mono.error(new TntValidationException("agencyId is required"));
        }
        return agencyAccess.requireMember(tenantId, agencyId)
                .then(Mono.defer(() ->
                        invoiceRepo.findByMissionIdAndTenantId(missionId, tenantId)
                    .map(BillingMapper::toDomain)
                    .flatMap(existing -> agencyId.equals(existing.getAgencyId())
                            ? Mono.just(existing)
                            : Mono.<InvoiceRecord>error(new TntValidationException("Mission does not belong to requested agency")))
                    .switchIfEmpty(Mono.defer(() -> issueInvoice(tenantId, agencyId, missionId)))));
    }

    private Mono<InvoiceRecord> issueInvoice(UUID tenantId, UUID agencyId, UUID missionId) {
        Instant now = Instant.now();
        return missionService.getById(tenantId, missionId)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "MISSION_NOT_FOUND", "Mission introuvable: " + missionId)))
                .flatMap(mission -> {
                    if (MissionStatus.DELIVERED != mission.getStatus()) {
                        return Mono.error(new TntValidationException(
                                "Only a DELIVERED mission can be invoiced"
                        ));
                    }
                    if (!agencyId.equals(mission.getAgencyId())) {
                        return Mono.error(new TntValidationException(
                                "Mission does not belong to requested agency"
                        ));
                    }
                    return findActiveByAgency(tenantId, agencyId)
                            .map(java.util.Optional::of)
                            .onErrorResume(TntNotFoundException.class, e -> Mono.just(java.util.Optional.<BillingPolicy>empty()))
                            .flatMap(optionalPolicy -> {
                                BillingPolicy policy = optionalPolicy.orElse(null);
                                return resolveAmount(tenantId, agencyId, mission, policy)
                                        .flatMap(amount -> {
                                            String currency = policy != null
                                                    ? policy.getCurrency()
                                                    : (mission.getQuotedCurrency() != null ? mission.getQuotedCurrency() : "XAF");
                                            return invoiceGeneration.generate(new InvoiceGenerationPort.InvoiceGenerationRequest(
                                                            tenantId, agencyId, missionId.toString(), null,
                                                            amount, currency, "Facture mission " + missionId
                                                    ))
                                                    .switchIfEmpty(Mono.error(new ResponseStatusException(
                                                            HttpStatus.SERVICE_UNAVAILABLE,
                                                            "The billing engine returned no invoice for mission " + missionId)))
                                                    .flatMap(core -> {
                                                        if (core.invoiceNumber() == null || core.invoiceNumber().isBlank()) {
                                                            return Mono.<InvoiceRecord>error(new ResponseStatusException(
                                                                    HttpStatus.BAD_GATEWAY,
                                                                    "The billing engine returned an invoice without a number"));
                                                        }
                                                        InvoiceRecord invoice = InvoiceRecord.generate(
                                                                UUID.randomUUID(), tenantId, agencyId, missionId,
                                                                core.invoiceNumber(),
                                                                core.amount() != null ? core.amount() : amount,
                                                                core.currency() != null ? core.currency() : currency,
                                                                parseCoreInvoiceId(core.coreInvoiceId()), now
                                                        );
                                                        return invoiceRepo.save(BillingMapper.toEntity(invoice))
                                                                .map(BillingMapper::toDomain)
                                                                // two calls at the same time: the unique key of the table
                                                                // keeps one invoice per mission, the loser gets that one
                                                                .onErrorResume(DataIntegrityViolationException.class, e ->
                                                                        invoiceRepo.findByMissionIdAndTenantId(missionId, tenantId)
                                                                                .map(BillingMapper::toDomain)
                                                                                .switchIfEmpty(Mono.error(e)));
                                                    });
                                        });
                            });
                });
    }

    public Flux<InvoiceRecord> listInvoices(UUID tenantId, UUID agencyId) {
        return agencyAccess.requireMember(tenantId, agencyId)
                .thenMany(Flux.defer(() -> invoiceRepo.findByAgencyIdAndTenantId(agencyId, tenantId)
                        .map(BillingMapper::toDomain)));
    }

    /** An invoice is read by the members of the agency that issued it (D-363). */
    public Mono<InvoiceRecord> getInvoice(UUID tenantId, UUID invoiceId) {
        return invoiceRepo.findByIdAndTenantId(invoiceId, tenantId)
                .map(BillingMapper::toDomain)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "INVOICE_NOT_FOUND", "Facture introuvable: " + invoiceId
                )))
                .flatMap(invoice -> agencyAccess.requireMember(tenantId, invoice.getAgencyId()).thenReturn(invoice));
    }

    public Mono<InvoiceDownloadResult> downloadInvoice(UUID tenantId, UUID invoiceId) {
        return getInvoice(tenantId, invoiceId)
                .flatMap(invoice -> {
                    if (invoice.getCoreInvoiceId() == null) {
                        return Mono.error(new TntValidationException(
                                "PDF indisponible : cette facture n'est pas liée au moteur de facturation Core. "
                                        + "Régénérez la facture une fois le billing Core joignable."
                        ));
                    }
                    return invoiceGeneration.getPdfUrl(tenantId, invoice.getCoreInvoiceId().toString())
                            .switchIfEmpty(Mono.error(new TntNotFoundException(
                                    "PDF_UNAVAILABLE",
                                    "Le PDF de cette facture est temporairement indisponible côté facturation. Réessayez dans un instant."
                            )))
                            .map(url -> new InvoiceDownloadResult(invoice.getId(), url));
                });
    }

    private static void validate(CreatePolicyInput in) {
        if (in.agencyId() == null) {
            throw new TntValidationException("agencyId is required");
        }
        if (in.name() == null || in.name().isBlank()) {
            throw new TntValidationException("A billing policy needs a name");
        }
        if (in.currency() == null || !in.currency().matches("[A-Za-z]{3}")) {
            throw new TntValidationException("currency must be a three-letter code");
        }
        for (BigDecimal amount : new BigDecimal[]{in.basePrice(), in.pricePerKm(), in.pricePerKg(), in.minPrice()}) {
            if (amount == null || amount.signum() < 0) {
                throw new TntValidationException("Prices must be zero or positive amounts");
            }
        }
    }

    /** A policy is read and changed by the members of the agency it belongs to (D-363). */
    private Mono<BillingPolicy> requireMemberPolicy(UUID tenantId, UUID policyId) {
        return requirePolicy(tenantId, policyId)
                .flatMap(policy -> agencyAccess.requireMember(tenantId, policy.getAgencyId()).thenReturn(policy));
    }

    private Mono<BillingPolicy> requirePolicy(UUID tenantId, UUID policyId) {
        return billingPolicyRepo.findByIdAndTenantId(policyId, tenantId)
                .map(BillingMapper::toDomain)
                .switchIfEmpty(Mono.error(new TntNotFoundException(
                        "BILLING_POLICY_NOT_FOUND",
                        "Politique tarifaire introuvable: " + policyId
                )));
    }

    private Mono<BigDecimal> resolveAmount(
            UUID tenantId,
            UUID agencyId,
            AgencyMission mission,
            BillingPolicy policy) {
        if (mission.getQuotedAmount() != null && mission.getQuotedAmount().compareTo(BigDecimal.ZERO) > 0) {
            return Mono.just(mission.getQuotedAmount());
        }
        if (policy == null) {
            return Mono.error(new TntValidationException(
                    "Impossible de facturer : ni montant devisé ni politique tarifaire active."
            ));
        }
        double weightKg = mission.getWeightKg() != null && mission.getWeightKg() > 0 ? mission.getWeightKg() : 1.0;
        if (mission.getDistanceKm() == null || mission.getDistanceKm() <= 0) {
            return Mono.error(new TntValidationException(
                    "Distance de livraison manquante pour calculer le montant. "
                            + "Renseignez la distance sur la mission ou un montant devisé."
            ));
        }
        double distanceKm = mission.getDistanceKm();
        UUID corePolicyId = resolveCorePolicyId(policy);
        return billingPricing.evaluate(new BillingPricingPort.PricingRequest(
                        tenantId, agencyId, corePolicyId, mission.getId(), distanceKm, weightKg
                ))
                .map(BillingPricingPort.PricingResult::amount)
                .switchIfEmpty(
                        billingEvaluator.evaluate(new BillingEvaluatorPort.BillingEvaluationRequest(
                                        tenantId, agencyId, corePolicyId, distanceKm, weightKg, 0.0, null
                                ))
                                .map(result -> result.amount().compareTo(BigDecimal.ZERO) > 0
                                        ? result.amount()
                                        : policy.estimate(distanceKm, weightKg))
                );
    }

    private UUID resolveCorePolicyId(BillingPolicy policy) {
        return policy.getCorePolicyId() != null ? policy.getCorePolicyId() : policy.getId();
    }

    private static UUID parseCoreInvoiceId(String coreInvoiceId) {
        if (coreInvoiceId == null || coreInvoiceId.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(coreInvoiceId);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public record CreatePolicyInput(
            UUID tenantId,
            UUID agencyId,
            String name,
            String description,
            String currency,
            BigDecimal basePrice,
            BigDecimal pricePerKm,
            BigDecimal pricePerKg,
            BigDecimal minPrice
    ) {}

    public record EstimateResult(BigDecimal amount, String currency, String policyName) {}

    public record InvoiceDownloadResult(UUID invoiceId, String pdfUrl) {}
}
