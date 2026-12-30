package com.yowyob.tiibntick.core.marketback.application.security;

import com.yowyob.tiibntick.core.auth.application.port.in.ResolveCurrentUserUseCase;
import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketListingRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketOwnershipRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketOwnershipRepository.Owner;
import com.yowyob.tiibntick.core.roles.domain.exception.TntRoleException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-233: who may act on a Market resource. */
@DisplayName("MarketOwnership — a person acts only on what is theirs")
class MarketOwnershipTest {

    private ResolveCurrentUserUseCase users;
    private MarketAccess access;
    private IMarketOwnershipRepository owners;
    private IMarketListingRepository listings;
    private MarketIdentity identity;
    private MarketOwnership ownership;

    private final UUID alice = UUID.randomUUID();
    private final UUID bob = UUID.randomUUID();
    private final UUID resource = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        users = mock(ResolveCurrentUserUseCase.class);
        access = mock(MarketAccess.class);
        owners = mock(IMarketOwnershipRepository.class);
        listings = mock(IMarketListingRepository.class);
        identity = mock(MarketIdentity.class);
        when(access.isPlatformAdmin()).thenReturn(Mono.just(false));
        when(access.refuse(anyString(), any(), anyString())).thenAnswer(i -> Mono.error(i.<TntRoleException>getArgument(1)));
        when(owners.record(anyString(), any(), any(), any(), any())).thenReturn(Mono.empty());
        when(owners.find(anyString(), any())).thenReturn(Mono.empty());
        when(identity.controls(any(), any())).thenReturn(Mono.just(false));
        when(listings.findByProviderIdAndTenantId(any(), anyString())).thenReturn(Mono.empty());
        ownership = new MarketOwnership(users, access, owners, listings, identity);
    }

    private void caller(UUID user, UUID org) {
        when(users.resolveCurrentContextOrAnonymous()).thenReturn(Mono.just(
                TntSecurityContext.builder().userId(user).organizationId(org).tenantId(UUID.randomUUID()).build()));
    }

    @Test
    @DisplayName("the recorded creator passes; another account is refused with a readable 403")
    void recordedOwner() {
        when(owners.find("LISTING", resource)).thenReturn(Mono.just(new Owner(alice, null)));
        caller(alice, null);
        ownership.requireOwner("LISTING", resource, UUID.randomUUID()).block();
        caller(bob, null);
        assertThatThrownBy(() -> ownership.requireOwner("LISTING", resource, UUID.randomUUID()).block())
                .isInstanceOf(TntRoleException.class).hasMessageContaining("listing").hasMessageContaining("someone else");
    }

    @Test
    @DisplayName("an account of the creator's organization acts for it; an account of another organization does not")
    void sameOrganization() {
        UUID org = UUID.randomUUID();
        when(owners.find("LISTING", resource)).thenReturn(Mono.just(new Owner(alice, org)));
        caller(bob, org);
        ownership.requireOwner("LISTING", resource, null).block();
        caller(bob, UUID.randomUUID());
        assertThatThrownBy(() -> ownership.requireOwner("LISTING", resource, null).block()).isInstanceOf(TntRoleException.class);
    }

    @Test
    @DisplayName("a resource with no record belongs to the party it names, who is then recorded; a stranger is refused and not recorded")
    void legacyResource() {
        UUID provider = UUID.randomUUID();
        when(identity.controls(any(), eq(provider))).thenReturn(Mono.just(true));
        caller(alice, null);
        ownership.requireOwner("LISTING", resource, provider).block();
        verify(owners).record(eq("LISTING"), eq(resource), any(), eq(alice), any());

        when(identity.controls(any(), eq(provider))).thenReturn(Mono.just(false));
        caller(bob, null);
        assertThatThrownBy(() -> ownership.requireOwner("LISTING", resource, provider).block()).isInstanceOf(TntRoleException.class);
        verify(owners, never()).record(eq("LISTING"), eq(resource), any(), eq(bob), any());
    }

    @Test
    @DisplayName("no end user (the backend's own call) and a platform administrator are never refused")
    void exemptions() {
        when(users.resolveCurrentContextOrAnonymous()).thenReturn(Mono.just(TntSecurityContext.anonymous()));
        ownership.requireOwner("LISTING", resource, UUID.randomUUID()).block();
        ownership.requireActor(UUID.randomUUID(), "t").block();

        caller(bob, null);
        when(access.isPlatformAdmin()).thenReturn(Mono.just(true));
        ownership.requireOwner("LISTING", resource, UUID.randomUUID()).block();
        ownership.requireActor(UUID.randomUUID(), "t").block();
    }

    @Test
    @DisplayName("a party check passes for the actor the person is, or for the owner of that actor's listing, and refuses otherwise")
    void partyCheck() {
        UUID provider = UUID.randomUUID();
        caller(alice, null);
        assertThatThrownBy(() -> ownership.requireActor(provider, "t").block()).isInstanceOf(TntRoleException.class);

        when(identity.controls(any(), eq(provider))).thenReturn(Mono.just(true));
        ownership.requireActor(provider, "t").block();

        when(identity.controls(any(), eq(provider))).thenReturn(Mono.just(false));
        var listing = mock(com.yowyob.tiibntick.core.marketback.domain.model.MarketListing.class);
        when(listing.getId()).thenReturn(new com.yowyob.tiibntick.core.marketback.domain.model.MarketListingId(resource));
        when(listings.findByProviderIdAndTenantId(provider, "t")).thenReturn(Mono.just(listing));
        when(owners.find("LISTING", resource)).thenReturn(Mono.just(new Owner(alice, null)));
        ownership.requireActor(provider, "t").block();
    }

    @Test
    @DisplayName("any of the two parties of a contract may act; a third person may not")
    void eitherParty() {
        UUID merchant = UUID.randomUUID(), provider = UUID.randomUUID();
        when(identity.controls(any(), eq(provider))).thenReturn(Mono.just(true));
        caller(alice, null);
        ownership.requireAny("CONTRACT", resource, "t", merchant, provider).block();
        when(identity.controls(any(), eq(provider))).thenReturn(Mono.just(false));
        assertThatThrownBy(() -> ownership.requireAny("CONTRACT", resource, "t", merchant, provider).block())
                .isInstanceOf(TntRoleException.class).hasMessageContaining("contract");
    }

    @Test
    @DisplayName("a creator that cannot be recorded fails the creation instead of leaving a resource without owner (LMA-033)")
    void recordFailureFailsTheCreation() {
        caller(alice, null);
        when(owners.record(anyString(), any(), any(), any(), any())).thenReturn(Mono.error(new IllegalStateException("db down")));
        assertThatThrownBy(() -> ownership.recordOwner("ORDER", resource, "t").block())
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("db down");
    }
}
