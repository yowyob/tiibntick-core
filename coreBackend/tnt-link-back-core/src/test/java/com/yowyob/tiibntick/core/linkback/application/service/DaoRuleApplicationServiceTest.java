package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.QueryDaoZonesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.DaoProposalRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.DaoRuleRepository;
import com.yowyob.tiibntick.core.linkback.application.port.out.DaoVoteRepository;
import com.yowyob.tiibntick.core.linkback.domain.exception.DaoRuleViolationException;
import com.yowyob.tiibntick.core.linkback.domain.exception.DaoZoneDomainException;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoProposal;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoProposalStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleContext;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleType;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoZone;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoZoneRule;
import com.yowyob.tiibntick.core.linkback.domain.model.RuleEnforcement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("Applying zone rules, and closing votes")
class DaoRuleApplicationServiceTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final GeoPoint POINT = GeoPoint.of(3.85, 11.50);

    private final DaoRuleRepository rules = mock(DaoRuleRepository.class);
    private final QueryDaoZonesUseCase zones = mock(QueryDaoZonesUseCase.class);
    private DaoRuleApplicationService service;
    private DaoZone zone;
    private DaoZoneRule heavyRule;

    @BeforeEach
    void setUp() {
        service = new DaoRuleApplicationService(rules, zones, "Africa/Douala");
        zone = DaoZone.create(TENANT, "Bastos", "d", POINT, 3, UUID.randomUUID());
        heavyRule = new DaoZoneRule(UUID.randomUUID(), TENANT, zone.getId(), UUID.randomUUID(), DaoRuleType.MAX_WEIGHT_KG, "10", true, Instant.now());
        when(zones.findContaining(TENANT, POINT)).thenReturn(Flux.just(zone));
        when(rules.findByZone(TENANT, zone.getId(), true)).thenReturn(Flux.just(heavyRule));
    }

    @Test
    @DisplayName("in warning mode a broken rule is reported but lets the job through")
    void warningFirst() {
        when(rules.enforcementOf(TENANT, zone.getId())).thenReturn(Mono.just(RuleEnforcement.WARN));
        StepVerifier.create(service.enforce(TENANT, POINT, new DaoRuleContext(null, 50.0, null, null)))
                .assertNext(v -> {
                    assertThat(v).hasSize(1);
                    assertThat(v.get(0).blocking()).isFalse();
                }).verifyComplete();
    }

    @Test
    @DisplayName("in enforcing mode a broken rule refuses the job, naming the rules")
    void enforcedRefuses() {
        when(rules.enforcementOf(TENANT, zone.getId())).thenReturn(Mono.just(RuleEnforcement.ENFORCE));
        StepVerifier.create(service.enforce(TENANT, POINT, new DaoRuleContext(null, 50.0, null, null)))
                .expectErrorSatisfies(e -> assertThat(((DaoRuleViolationException) e).violations()).hasSize(1)).verify();
        StepVerifier.create(service.enforce(TENANT, POINT, new DaoRuleContext(null, 5.0, null, null)))
                .expectNext(List.of()).verifyComplete();
    }

    @Test
    @DisplayName("a point outside every zone meets no rule; an unknown zone cannot be set to enforce")
    void outsideAndUnknown() {
        GeoPoint far = GeoPoint.of(4.5, 9.7);
        when(zones.findContaining(TENANT, far)).thenReturn(Flux.empty());
        StepVerifier.create(service.check(TENANT, far, new DaoRuleContext(null, 500.0, null, null))).expectNext(List.of()).verifyComplete();
        UUID unknown = UUID.randomUUID();
        when(rules.setEnforcement(TENANT, unknown, RuleEnforcement.ENFORCE)).thenReturn(Mono.just(false));
        StepVerifier.create(service.setEnforcement(TENANT, unknown, RuleEnforcement.ENFORCE)).expectError(DaoZoneDomainException.class).verify();
    }

    @Test
    @DisplayName("closing a due vote that approves a rule makes the rule govern the zone; a rejected one does not")
    void approvedRuleStartsToGovern() {
        DaoProposalRepository proposals = mock(DaoProposalRepository.class);
        DaoVoteRepository votes = mock(DaoVoteRepository.class);
        List<DaoZoneRule> saved = new ArrayList<>();
        when(rules.save(any())).thenAnswer(inv -> {
            saved.add(inv.getArgument(0));
            return Mono.empty();
        });
        when(proposals.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        var service = new DaoProposalApplicationService(proposals, votes, rules, mock(com.yowyob.tiibntick.core.linkback.application.port.out.DaoZoneRepository.class));
        when(proposals.refreshTally(any())).thenReturn(Mono.empty());

        DaoProposal approved = DaoProposal.propose(zone.getId(), TENANT, "Light only", "d", UUID.randomUUID(),
                Instant.now().plus(Duration.ofMinutes(5)), DaoRuleType.MAX_WEIGHT_KG, "10");
        approved.vote(true);
        DaoProposal rejected = DaoProposal.propose(zone.getId(), TENANT, "No bikes", "d", UUID.randomUUID(),
                Instant.now().plus(Duration.ofMinutes(5)), DaoRuleType.ALLOWED_VEHICLE_TYPES, "CAR");
        rejected.vote(false);
        Instant later = Instant.now().plus(Duration.ofHours(1));
        when(proposals.findDueForClosing(later)).thenReturn(Flux.just(approved, rejected));
        when(proposals.findById(TENANT, approved.getId())).thenReturn(Mono.just(approved));
        when(proposals.findById(TENANT, rejected.getId())).thenReturn(Mono.just(rejected));

        StepVerifier.create(service.closeDueProposals(later)).expectNext(2L).verifyComplete();
        assertThat(approved.getStatus()).isEqualTo(DaoProposalStatus.APPROVED);
        assertThat(rejected.getStatus()).isEqualTo(DaoProposalStatus.REJECTED);
        assertThat(saved).hasSize(1);
        assertThat(saved.get(0).proposalId()).isEqualTo(approved.getId());
        assertThat(saved.get(0).type()).isEqualTo(DaoRuleType.MAX_WEIGHT_KG);
        assertThat(saved.get(0).value()).isEqualTo("10");
        assertThat(saved.get(0).active()).isTrue();
    }
}
