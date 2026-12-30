package com.yowyob.tiibntick.core.agency.billing.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.yowyob.tiibntick.core.agency.billing.adapter.out.persistence.entity.BillingPolicyEntity;
import com.yowyob.tiibntick.core.agency.billing.adapter.out.persistence.entity.InvoiceRecordEntity;
import com.yowyob.tiibntick.core.agency.billing.application.mapper.BillingMapper;
import com.yowyob.tiibntick.core.agency.billing.domain.BillingPolicy;
import com.yowyob.tiibntick.core.agency.billing.domain.InvoiceRecord;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

/** LMA-023 / LMA-024: the billing rules the agency relies on to be paid. */
@DisplayName("Agency billing service")
class BillingServiceTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID AGENCY = UUID.randomUUID();

    private final AgencyBillingPolicyR2dbcRepository policies = mock(AgencyBillingPolicyR2dbcRepository.class);
    private final InvoiceRecordR2dbcRepository invoices = mock(InvoiceRecordR2dbcRepository.class);
    private final BillingPolicyCorePort policyCore = mock(BillingPolicyCorePort.class);
    private final BillingPricingPort pricing = mock(BillingPricingPort.class);
    private final BillingEvaluatorPort evaluator = mock(BillingEvaluatorPort.class);
    private final InvoiceGenerationPort generation = mock(InvoiceGenerationPort.class);
    private final MissionService missions = mock(MissionService.class);
    private BillingService service;

    @BeforeEach
    void setUp() {
        var guard = mock(com.yowyob.tiibntick.core.agency.org.application.service.AgencyAccessGuard.class);
        when(guard.requireMember(any(), any())).thenReturn(Mono.empty());
        service = new BillingService(policies, invoices, policyCore, pricing, evaluator, generation, missions, guard);
        when(policies.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(invoices.save(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(invoices.findByMissionIdAndTenantId(any(), any())).thenReturn(Mono.empty());
    }

    private BillingPolicy policy(UUID corePolicyId) {
        BillingPolicy p = BillingPolicy.create(UUID.randomUUID(), TENANT, AGENCY, "Standard", null, "XAF",
                BigDecimal.valueOf(1000), BigDecimal.valueOf(100), BigDecimal.valueOf(50), BigDecimal.valueOf(1500), Instant.now());
        if (corePolicyId != null) {
            p.linkCorePolicy(corePolicyId, Instant.now());
        }
        return p;
    }

    private void stored(BillingPolicy p) {
        BillingPolicyEntity e = BillingMapper.toEntity(p);
        when(policies.findByIdAndTenantId(p.getId(), TENANT)).thenReturn(Mono.just(e));
    }

    private AgencyMission delivered(MissionStatus status) {
        AgencyMission m = mock(AgencyMission.class);
        when(m.getId()).thenReturn(UUID.randomUUID());
        when(m.getAgencyId()).thenReturn(AGENCY);
        when(m.getStatus()).thenReturn(status);
        when(m.getQuotedAmount()).thenReturn(BigDecimal.valueOf(7500));
        when(m.getQuotedCurrency()).thenReturn("XAF");
        return m;
    }

    @Test
    @DisplayName("an error of the Core on activation is reported and nothing is saved locally")
    void activationFollowsTheCore() {
        UUID core = UUID.randomUUID();
        BillingPolicy p = policy(core);
        stored(p);
        when(policyCore.activatePolicy(core)).thenReturn(Mono.error(new IllegalStateException("core down")));

        StepVerifier.create(service.activatePolicy(TENANT, p.getId())).expectErrorMessage("core down").verify();
        verify(policies, never()).save(any());

        when(policyCore.activatePolicy(core)).thenReturn(Mono.just(new BillingPolicyCorePort.PolicyView(core, "Standard", "ACTIVE")));
        StepVerifier.create(service.activatePolicy(TENANT, p.getId())).assertNext(a -> assertThat(a.getStatus().name()).isEqualTo("ACTIVE")).verifyComplete();
    }

    @Test
    @DisplayName("a policy that has no twin in the Core is activated locally, without calling the Core with a made-up identifier")
    void policyWithoutCoreTwin() {
        BillingPolicy p = policy(null);
        stored(p);
        StepVerifier.create(service.activatePolicy(TENANT, p.getId())).expectNextCount(1).verifyComplete();
        verify(policyCore, never()).activatePolicy(any());
    }

    @Test
    @DisplayName("a policy is validated before anything is sent to the Core")
    void policyValidation() {
        var bad = new BillingService.CreatePolicyInput(TENANT, AGENCY, " ", null, "XAF",
                BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE);
        assertThatThrownBy(() -> service.createPolicy(bad)).isInstanceOf(TntValidationException.class);
        var negative = new BillingService.CreatePolicyInput(TENANT, AGENCY, "n", null, "XAF",
                BigDecimal.valueOf(-1), BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE);
        assertThatThrownBy(() -> service.createPolicy(negative)).isInstanceOf(TntValidationException.class);
        var currency = new BillingService.CreatePolicyInput(TENANT, AGENCY, "n", null, "FRANCS",
                BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE);
        assertThatThrownBy(() -> service.createPolicy(currency)).isInstanceOf(TntValidationException.class);
        verify(policyCore, never()).createPolicy(any());
    }

    @Test
    @DisplayName("an estimate refuses negative or non-finite figures")
    void estimateValidation() {
        StepVerifier.create(service.estimate(TENANT, AGENCY, -1, 2)).expectError(TntValidationException.class).verify();
        StepVerifier.create(service.estimate(TENANT, AGENCY, 3, Double.NaN)).expectError(TntValidationException.class).verify();
    }

    @Test
    @DisplayName("a second call for the same mission returns the invoice already issued and does not ask the engine again")
    void invoiceIsIdempotent() {
        UUID mission = UUID.randomUUID();
        InvoiceRecord existing = InvoiceRecord.generate(UUID.randomUUID(), TENANT, AGENCY, mission, "INV-2026-0001",
                BigDecimal.valueOf(7500), "XAF", UUID.randomUUID(), Instant.now());
        InvoiceRecordEntity entity = BillingMapper.toEntity(existing);
        when(invoices.findByMissionIdAndTenantId(mission, TENANT)).thenReturn(Mono.just(entity));

        StepVerifier.create(service.generateInvoice(TENANT, AGENCY, mission))
                .assertNext(i -> assertThat(i.getReference()).isEqualTo("INV-2026-0001")).verifyComplete();
        verify(generation, never()).generate(any());

        // the invoice of a mission of another agency is not handed to this one
        StepVerifier.create(service.generateInvoice(TENANT, UUID.randomUUID(), mission)).expectError(TntValidationException.class).verify();
    }

    @Test
    @DisplayName("when the billing engine gives no invoice, none is invented")
    void noInventedInvoice() {
        AgencyMission m = delivered(MissionStatus.DELIVERED);
        when(missions.getById(TENANT, m.getId())).thenReturn(Mono.just(m));
        when(policies.findActiveByAgencyIdAndTenantId(AGENCY, TENANT)).thenReturn(Mono.empty());
        when(generation.generate(any())).thenReturn(Mono.empty());

        StepVerifier.create(service.generateInvoice(TENANT, AGENCY, m.getId()))
                .expectErrorSatisfies(e -> assertThat(e).isInstanceOf(ResponseStatusException.class)).verify();
        verify(invoices, never()).save(any());

        when(generation.generate(any())).thenReturn(Mono.just(new InvoiceGenerationPort.GeneratedInvoice(
                UUID.randomUUID().toString(), " ", BigDecimal.valueOf(7500), "XAF", "ISSUED", null)));
        StepVerifier.create(service.generateInvoice(TENANT, AGENCY, m.getId())).expectError(ResponseStatusException.class).verify();
        verify(invoices, never()).save(any());
    }

    @Test
    @DisplayName("an issued invoice keeps the number of the engine; only a delivered mission is invoiced")
    void invoiceFromTheEngine() {
        AgencyMission m = delivered(MissionStatus.DELIVERED);
        when(missions.getById(TENANT, m.getId())).thenReturn(Mono.just(m));
        when(policies.findActiveByAgencyIdAndTenantId(AGENCY, TENANT)).thenReturn(Mono.empty());
        when(generation.generate(any())).thenReturn(Mono.just(new InvoiceGenerationPort.GeneratedInvoice(
                UUID.randomUUID().toString(), "FAC-2026-00042", BigDecimal.valueOf(7500), "XAF", "ISSUED", null)));

        StepVerifier.create(service.generateInvoice(TENANT, AGENCY, m.getId()))
                .assertNext(i -> {
                    assertThat(i.getReference()).isEqualTo("FAC-2026-00042");
                    assertThat(i.getAmount()).isEqualByComparingTo("7500");
                }).verifyComplete();

        AgencyMission pending = delivered(MissionStatus.IN_TRANSIT);
        when(missions.getById(TENANT, pending.getId())).thenReturn(Mono.just(pending));
        StepVerifier.create(service.generateInvoice(TENANT, AGENCY, pending.getId())).expectError(TntValidationException.class).verify();
    }

    @Test
    @DisplayName("two concurrent calls: the unique key keeps one invoice and the loser gets it")
    void concurrentCallsKeepOneInvoice() {
        AgencyMission m = delivered(MissionStatus.DELIVERED);
        when(missions.getById(TENANT, m.getId())).thenReturn(Mono.just(m));
        when(policies.findActiveByAgencyIdAndTenantId(AGENCY, TENANT)).thenReturn(Mono.empty());
        when(generation.generate(any())).thenReturn(Mono.just(new InvoiceGenerationPort.GeneratedInvoice(
                UUID.randomUUID().toString(), "FAC-2026-00043", BigDecimal.valueOf(7500), "XAF", "ISSUED", null)));
        InvoiceRecord winner = InvoiceRecord.generate(UUID.randomUUID(), TENANT, AGENCY, m.getId(), "FAC-2026-00042",
                BigDecimal.valueOf(7500), "XAF", null, Instant.now());
        when(invoices.findByMissionIdAndTenantId(m.getId(), TENANT))
                .thenReturn(Mono.empty(), Mono.just(BillingMapper.toEntity(winner)));
        org.mockito.Mockito.doReturn(Mono.error(new DataIntegrityViolationException("uq_agency_commercial_invoice_mission"))).when(invoices).save(any());

        StepVerifier.create(service.generateInvoice(TENANT, AGENCY, m.getId()))
                .assertNext(i -> assertThat(i.getReference()).isEqualTo("FAC-2026-00042")).verifyComplete();
    }
}
