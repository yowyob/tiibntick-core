package com.yowyob.tiibntick.core.roles.application.service;

import com.yowyob.tiibntick.core.roles.application.port.in.ManagePlatformAdminsUseCase.Caller;
import com.yowyob.tiibntick.core.roles.application.port.out.IPermissionChangeNotifier;
import com.yowyob.tiibntick.core.roles.application.port.out.IPlatformAdminAlertPort;
import com.yowyob.tiibntick.core.roles.domain.model.PlatformGrantKind;
import com.yowyob.tiibntick.core.roles.domain.model.PlatformRoleGrant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.reactive.TransactionalOperator;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Rules of the TNT_ADMIN registry: decisions D-159 to D-175, and D-211/D-215 (no system tenant: the first
 * administrators come from a deployment allow-list, {@code TNT_FIRST_ADMIN_USER_IDS}).
 */
class PlatformAdminServiceTest {

    static final UUID UNIQUE = UUID.fromString("11111111-1111-1111-1111-111111111111");
    static final UUID OTHER_TENANT = UUID.fromString("22222222-2222-2222-2222-222222222222");
    static final UUID FIRST = UUID.fromString("0000000a-0000-0000-0000-000000000001");
    static final UUID SECOND = UUID.fromString("0000000a-0000-0000-0000-000000000005");
    static final UUID ALICE = UUID.fromString("0000000a-0000-0000-0000-000000000002");
    static final UUID BOB = UUID.fromString("0000000a-0000-0000-0000-000000000003");
    static final UUID STRANGER = UUID.fromString("0000000a-0000-0000-0000-000000000004");

    InMemoryPlatformRoleGrants repo;
    PlatformAdminCache cache;
    IPermissionChangeNotifier notifier;
    List<String> alerts;
    List<IPlatformAdminAlertPort.Context> contexts;
    AtomicReference<Instant> now;
    PlatformAdminService service;

    @BeforeEach
    void setUp() {
        repo = new InMemoryPlatformRoleGrants();
        cache = new PlatformAdminCache(60);
        notifier = mock(IPermissionChangeNotifier.class);
        alerts = new ArrayList<>();
        contexts = new ArrayList<>();
        now = new AtomicReference<>(Instant.parse("2026-12-20T10:00:00Z"));
        service = service(Set.of(FIRST, SECOND));
    }

    PlatformAdminService service(Set<UUID> firstAdmins) {
        TransactionalOperator tx = mock(TransactionalOperator.class);
        when(tx.transactional(any(Mono.class))).thenAnswer(i -> i.getArgument(0));
        IPlatformAdminAlertPort recorder = new IPlatformAdminAlertPort() {
            @Override public Mono<Void> granted(PlatformRoleGrant g, Collection<UUID> first) {
                return Mono.fromRunnable(() -> alerts.add("GRANTED " + g.userId() + " first=" + sorted(first)));
            }
            @Override public Mono<Void> revoked(PlatformRoleGrant g, Collection<UUID> first) {
                return Mono.fromRunnable(() -> alerts.add("REVOKED " + g.userId() + " first=" + sorted(first)));
            }
            @Override public Mono<Void> granted(PlatformRoleGrant g, Collection<UUID> first, Context c) {
                contexts.add(c);
                return granted(g, first);
            }
            @Override public Mono<Void> revoked(PlatformRoleGrant g, Collection<UUID> first, Context c) {
                contexts.add(c);
                return revoked(g, first);
            }
        };
        IPlatformAdminAlertPort broken = new IPlatformAdminAlertPort() {
            @Override public Mono<Void> granted(PlatformRoleGrant g, Collection<UUID> o) { return Mono.error(new IllegalStateException("smtp down")); }
            @Override public Mono<Void> revoked(PlatformRoleGrant g, Collection<UUID> o) { return Mono.error(new IllegalStateException("smtp down")); }
        };
        Clock clock = new Clock() {
            @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
            @Override public Clock withZone(java.time.ZoneId zone) { return this; }
            @Override public Instant instant() { return now.get(); }
        };
        return new PlatformAdminService(repo, cache, notifier, tx, List.of(broken, recorder), UNIQUE, firstAdmins, clock);
    }

    static List<UUID> sorted(Collection<UUID> ids) {
        return ids.stream().sorted().toList();
    }

    static Caller firstAdminToken() { return new Caller(FIRST, UNIQUE, true); }
    static Caller as(UUID user, UUID tenant) { return new Caller(user, tenant, false); }

    static int status(Throwable e) {
        return ((ResponseStatusException) e).getStatusCode().value();
    }

    @Nested
    @DisplayName("first administrators: the deployment allow-list (D-215)")
    class FirstAdmins {

        @Test
        void theGrantIsRecordedOnceProtectedAndFirstAdminKind() {
            PlatformRoleGrant first = service.ensureFirstAdmin(FIRST).block();
            PlatformRoleGrant again = service.ensureFirstAdmin(FIRST).block();
            assertThat(again.id()).isEqualTo(first.id());
            assertThat(first.kind()).isEqualTo(PlatformGrantKind.FIRST_ADMIN);
            assertThat(first.userId()).isEqualTo(FIRST);
            assertThat(first.isProtected(Set.of(FIRST, SECOND))).isTrue();
            assertThat(repo.rows).hasSize(1);
            assertThat(alerts).hasSize(1).first().asString().contains("GRANTED " + FIRST);
        }

        @Test
        void afterTheFirstLoginTheAccountIsAnAdministratorFromAnyTenant() {
            service.ensureFirstAdmin(FIRST).block();
            StepVerifier.create(service.isPlatformAdmin(FIRST)).expectNext(true).verifyComplete();
            // a later login in another tenant still finds it in the registry
            PlatformAdminService fresh = service(Set.of(FIRST, SECOND));
            StepVerifier.create(fresh.isPlatformAdmin(FIRST)).expectNext(true).verifyComplete();
        }

        @Test
        void anAccountOutsideTheListCannotBeRecorded() {
            StepVerifier.create(service.ensureFirstAdmin(STRANGER))
                    .expectErrorMatches(e -> status(e) == 403).verify();
            assertThat(repo.rows).isEmpty();
        }

        @Test
        void anEmptyListMakesNobodyAFirstAdministrator() {
            PlatformAdminService none = service(Set.of());
            assertThat(none.isFirstAdminAccount(FIRST)).isFalse();
            StepVerifier.create(none.ensureFirstAdmin(FIRST)).expectErrorMatches(e -> status(e) == 403).verify();
        }

        @Test
        void aFirstAdministratorActsEvenBeforeItsGrantIsRecorded() {
            assertThat(repo.rows).isEmpty();
            PlatformRoleGrant g = service.grant(firstAdminToken(), ALICE).block();
            assertThat(g.kind()).isEqualTo(PlatformGrantKind.ASSIGNED);
            assertThat(g.grantedBy()).isEqualTo(FIRST);
        }

        @Test
        void anAssignedGrantOfTheAccountIsSupersededByTheProtectedOne() {
            PlatformRoleGrant assigned = service.grant(firstAdminToken(), FIRST).block();
            assertThat(assigned.kind()).isEqualTo(PlatformGrantKind.ASSIGNED);
            PlatformRoleGrant first = service.ensureFirstAdmin(FIRST).block();
            assertThat(first.kind()).isEqualTo(PlatformGrantKind.FIRST_ADMIN);
            assertThat(repo.rows.get(assigned.id()).active()).isFalse();
            assertThat(repo.rows.get(assigned.id()).revokeReason()).isEqualTo(PlatformAdminService.SUPERSEDED_BY_FIRST_ADMIN);
            assertThat(repo.rows.values().stream().filter(PlatformRoleGrant::active)).hasSize(1);
        }

        @Test
        void nobodyRevokesAFirstAdministratorNotEvenItself() {
            PlatformRoleGrant first = service.ensureFirstAdmin(FIRST).block();
            service.ensureFirstAdmin(SECOND).block();
            StepVerifier.create(service.revoke(as(SECOND, UNIQUE), first.id(), "x"))
                    .expectErrorMatches(e -> status(e) == 409).verify();
            StepVerifier.create(service.revoke(as(FIRST, UNIQUE), first.id(), "x"))
                    .expectErrorMatches(e -> status(e) == 409).verify();
            assertThat(repo.rows.get(first.id()).active()).isTrue();
        }

        @Test
        void removedFromTheListTheGrantBecomesAnOrdinaryRevocableOne() {
            PlatformRoleGrant first = service.ensureFirstAdmin(FIRST).block();
            service.grant(firstAdminToken(), ALICE).block();
            // the deployment drops FIRST from TNT_FIRST_ADMIN_USER_IDS; SECOND stays
            PlatformAdminService after = service(Set.of(SECOND));
            assertThat(first.isProtected(Set.of(SECOND))).isFalse();
            PlatformRoleGrant revoked = after.revoke(as(ALICE, UNIQUE), first.id(), "left the company").block();
            assertThat(revoked.active()).isFalse();
        }

        @Test
        void everyFirstAdministratorReceivesTheAlertsOfTheOthers() {
            service.ensureFirstAdmin(FIRST).block();
            alerts.clear();
            service.grant(firstAdminToken(), ALICE).block();
            assertThat(alerts).containsExactly("GRANTED " + ALICE + " first=" + sorted(Set.of(FIRST, SECOND)));
        }
    }

    @Nested
    @DisplayName("grant and revoke (D-164, D-166)")
    class GrantRevoke {

        @Test
        void aGrantRecordsWhoGrantedAndTheGrantersTenantEvenForAFirstAdministratorLoggedElsewhere() {
            service.ensureFirstAdmin(FIRST).block();
            PlatformRoleGrant g = service.grant(as(FIRST, OTHER_TENANT), ALICE).block();
            assertThat(g.kind()).isEqualTo(PlatformGrantKind.ASSIGNED);
            assertThat(g.grantedBy()).isEqualTo(FIRST);
            assertThat(g.sourceTenantId()).isEqualTo(OTHER_TENANT);
            assertThat(alerts).contains("GRANTED " + ALICE + " first=" + sorted(Set.of(FIRST, SECOND)));
            verify(notifier).notifyChanged(UNIQUE, ALICE);
        }

        @Test
        void withoutATenantInTheTokenTheUniqueTenantIsRecorded() {
            service.ensureFirstAdmin(FIRST).block();
            PlatformRoleGrant g = service.grant(new Caller(FIRST, null, true), ALICE).block();
            assertThat(g.sourceTenantId()).isEqualTo(UNIQUE);
        }

        @Test
        void theBeneficiaryNeedsNoMembershipAndTheGrantIsIdempotent() {
            service.ensureFirstAdmin(FIRST).block();
            PlatformRoleGrant a = service.grant(firstAdminToken(), STRANGER).block();
            PlatformRoleGrant b = service.grant(firstAdminToken(), STRANGER).block();
            assertThat(b.id()).isEqualTo(a.id());
            StepVerifier.create(service.isPlatformAdmin(STRANGER)).expectNext(true).verifyComplete();
        }

        @Test
        void aNonAdministratorCannotGrant() {
            StepVerifier.create(service.grant(as(STRANGER, OTHER_TENANT), ALICE))
                    .expectErrorMatches(e -> status(e) == 403).verify();
            assertThat(repo.rows).isEmpty();
        }

        @Test
        void anyAdministratorRevokesAnAssignedGrantAndTheHistoryStays() {
            service.ensureFirstAdmin(FIRST).block();
            PlatformRoleGrant alice = service.grant(firstAdminToken(), ALICE).block();
            service.grant(firstAdminToken(), BOB).block();
            PlatformRoleGrant revoked = service.revoke(as(BOB, OTHER_TENANT), alice.id(), "left the team").block();
            assertThat(revoked.revokedBy()).isEqualTo(BOB);
            assertThat(revoked.revokeReason()).isEqualTo("left the team");
            assertThat(repo.rows).containsKey(alice.id());
            StepVerifier.create(service.isPlatformAdmin(ALICE)).expectNext(false).verifyComplete();
            assertThat(service.list(true).collectList().block()).hasSize(3);
            assertThat(service.list(false).collectList().block()).hasSize(2);
            assertThat(alerts).contains("REVOKED " + ALICE + " first=" + sorted(Set.of(FIRST, SECOND)));
        }

        @Test
        void aRevokedAdministratorCanNoLongerAct() {
            service.ensureFirstAdmin(FIRST).block();
            PlatformRoleGrant alice = service.grant(firstAdminToken(), ALICE).block();
            service.revoke(firstAdminToken(), alice.id(), null).block();
            StepVerifier.create(service.grant(as(ALICE, UNIQUE), BOB))
                    .expectErrorMatches(e -> status(e) == 403).verify();
        }

        @Test
        void aFailingAlertNeverUndoesTheGrant() {
            service.ensureFirstAdmin(FIRST).block();
            StepVerifier.create(service.grant(firstAdminToken(), ALICE)).expectNextCount(1).verifyComplete();
            assertThat(repo.findActive(PlatformRoleGrant.TNT_ADMIN, ALICE).block()).isNotNull();
        }

        @Test
        void unknownGrant404() {
            service.ensureFirstAdmin(FIRST).block();
            StepVerifier.create(service.revoke(firstAdminToken(), UUID.randomUUID(), null))
                    .expectErrorMatches(e -> status(e) == 404).verify();
        }
    }

    @Nested
    @DisplayName("What the alert may know about the recipients (2026-12-13)")
    class AlertContext {

        @Test
        void theAddressTypedForTheBeneficiaryAndTheCallerReachTheAlertButAreNeverStored() {
            PlatformRoleGrant g = service.grant(firstAdminToken(), ALICE, "  alice@example.com ").block();

            assertThat(contexts).contains(new IPlatformAdminAlertPort.Context(FIRST, "alice@example.com"));
            assertThat(g.toString()).doesNotContain("alice@example.com");
            assertThat(repo.rows.toString()).doesNotContain("alice@example.com");
        }

        @Test
        void withoutAnAddressTheAlertIsStillSentWithTheCaller() {
            service.grant(firstAdminToken(), ALICE).block();
            service.grant(firstAdminToken(), BOB, "   ").block();

            assertThat(contexts).contains(new IPlatformAdminAlertPort.Context(FIRST, null));
            assertThat(contexts).noneMatch(c -> c.beneficiaryEmail() != null);
        }

        @Test
        void anObviousTypoIsRefusedBeforeAnythingIsRecorded() {
            StepVerifier.create(service.grant(firstAdminToken(), ALICE, "not-an-address"))
                    .expectErrorSatisfies(e -> assertThat(status(e)).isEqualTo(400))
                    .verify();
            assertThat(repo.rows).isEmpty();
            assertThat(alerts).isEmpty();
        }

        @Test
        void aRevocationAlertCarriesTheCaller() {
            PlatformRoleGrant g = service.grant(firstAdminToken(), ALICE).block();
            contexts.clear();
            service.revoke(firstAdminToken(), g.id(), "left the team").block();

            assertThat(contexts).containsExactly(IPlatformAdminAlertPort.Context.of(FIRST));
        }
    }
}
