package com.yowyob.tiibntick.core.marketback.application.security;

import com.yowyob.tiibntick.core.auth.domain.model.TntSecurityContext;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketListingRepository;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketOwnershipRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** D-233: existing Market users take their role without an administrator; strangers do not. */
@DisplayName("MarketEnrollment — existing providers and buyers are enrolled")
class MarketEnrollmentTest {

    private MarketProviderRoleGrants grants;
    private IMarketOwnershipRepository owners;
    private IMarketListingRepository listings;
    private MarketIdentity identity;
    private final UUID tenant = UUID.randomUUID();
    private final UUID user = UUID.randomUUID();
    private TntSecurityContext ctx;

    @BeforeEach
    void setUp() {
        grants = mock(MarketProviderRoleGrants.class);
        owners = mock(IMarketOwnershipRepository.class);
        listings = mock(IMarketListingRepository.class);
        identity = mock(MarketIdentity.class);
        when(grants.grant(any(), any(), anyString())).thenReturn(Mono.just(true));
        when(owners.ownsAny(anyString(), any())).thenReturn(Mono.just(false));
        when(identity.all(any())).thenReturn(Mono.just(Set.of(user)));
        when(listings.existsByProviderIdAndTenantId(any(), anyString())).thenReturn(Mono.just(false));
        ctx = TntSecurityContext.builder().userId(user).tenantId(tenant).build();
    }

    private MarketEnrollment enrollment(boolean buyers) {
        return new MarketEnrollment(grants, owners, listings, identity, buyers);
    }

    @Test
    @DisplayName("a person who created a listing is enrolled as MARKET_PROVIDER")
    void creatorIsEnrolled() {
        when(owners.ownsAny("LISTING", user)).thenReturn(Mono.just(true));
        assertThat(enrollment(true).enroll("market-offer", "write", ctx).block()).isTrue();
        verify(grants).grant(tenant, user, "MARKET_PROVIDER");
    }

    @Test
    @DisplayName("a person a listing names as its provider is enrolled (listing created before ownership was recorded)")
    void namedProviderIsEnrolled() {
        when(listings.existsByProviderIdAndTenantId(user, tenant.toString())).thenReturn(Mono.just(true));
        assertThat(enrollment(true).enroll("market-order", "manage", ctx).block()).isTrue();
        verify(grants).grant(tenant, user, "MARKET_PROVIDER");
    }

    @Test
    @DisplayName("a stranger with no listing is not enrolled as a provider")
    void strangerIsNotEnrolled() {
        assertThat(enrollment(true).enroll("market-listing", "write", ctx).block()).isFalse();
        verify(grants, never()).grant(any(), any(), eq("MARKET_PROVIDER"));
    }

    @Test
    @DisplayName("buyers are enrolled as CLIENT unless disabled; a provider permission is never given to a buyer")
    void buyers() {
        assertThat(enrollment(true).enroll("market-order", "create", ctx).block()).isTrue();
        verify(grants).grant(tenant, user, "CLIENT");
        assertThat(enrollment(false).enroll("market-quote", "create", ctx).block()).isFalse();
        assertThat(enrollment(true).enroll("market-moderation-admin", "manage", ctx).block()).isFalse();
    }

    @Test
    @DisplayName("when the role cannot be granted, the person is not let through")
    void grantFailure() {
        when(owners.ownsAny("LISTING", user)).thenReturn(Mono.just(true));
        when(grants.grant(any(), any(), anyString())).thenReturn(Mono.just(false));
        assertThat(enrollment(true).enroll("market-offer", "write", ctx).block()).isFalse();
    }
}
