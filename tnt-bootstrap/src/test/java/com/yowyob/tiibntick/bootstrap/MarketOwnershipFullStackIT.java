package com.yowyob.tiibntick.bootstrap;

import com.yowyob.tiibntick.core.actor.application.port.out.IKernelActorPort;
import com.yowyob.tiibntick.core.marketback.application.port.in.IManageMarketListingUseCase;
import com.yowyob.tiibntick.core.marketback.application.port.in.command.CreateMarketListingCommand;
import com.yowyob.tiibntick.core.marketback.application.port.out.IMarketSearchIndexPort;
import com.yowyob.tiibntick.core.marketback.domain.model.ProviderType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import reactor.core.publisher.Mono;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * D-233 on the real application (default mode, no property set): a provider acts only on their own resources, an
 * existing provider is enrolled without an administrator, a stranger is refused, a platform administrator passes.
 */
@DisplayName("Market — ownership of resources and enrollment of existing providers")
class MarketOwnershipFullStackIT extends MarketPlatformITBase {

    @MockitoBean IKernelActorPort actorPort;
    /** The suite has no Elasticsearch: an allowed unpublish must not depend on the search index being reachable. */
    @MockitoBean IMarketSearchIndexPort searchIndex;

    @BeforeEach
    void searchIndexAnswers() {
        // Unstubbed, the mock returns null: a person with no Kernel business actor is simply "unknown" there.
        when(actorPort.findCurrent()).thenReturn(Mono.empty());
        when(searchIndex.indexListing(any())).thenReturn(Mono.empty());
        when(searchIndex.removeListing(any())).thenReturn(Mono.empty());
    }
    @Autowired IManageMarketListingUseCase listings;

    private UUID publishedListing(UUID provider) {
        UUID id = UUID.randomUUID();
        db.sql("INSERT INTO tnt_market.market_listings (id, tenant_id, provider_id, provider_type, status, visibility, "
                        + "display_name, contact_email, created_at, updated_at) VALUES (:i, :t, :p, 'RELAY_POINT', 'PUBLISHED', "
                        + "'PUBLIC', 'IT listing', 'it@example.org', now(), now())")
                .bind("i", id).bind("t", TENANT.toString()).bind("p", provider).fetch().rowsUpdated().block(WAIT);
        return id;
    }

    private void ownerRow(UUID listing, UUID user, UUID org) {
        var spec = db.sql("INSERT INTO tnt_market.market_resource_owners (resource_type, resource_id, tenant_id, owner_user_id, "
                        + "owner_organization_id) VALUES ('LISTING', :i, :t, :u, :o)")
                .bind("i", listing).bind("t", TENANT.toString()).bind("u", user);
        (org == null ? spec.bindNull("o", UUID.class) : spec.bind("o", org)).fetch().rowsUpdated().block(WAIT);
    }

    private long roleRows(UUID user, String role) {
        return db.sql("SELECT count(*) AS n FROM tnt_user_role_assignments a JOIN tnt_roles r ON r.id = a.role_id "
                        + "WHERE a.user_id = :u AND r.code = :c").bind("u", user).bind("c", role)
                .fetch().one().map(m -> ((Number) m.get("n")).longValue()).block(WAIT);
    }

    private String ownerOf(UUID listing) {
        return db.sql("SELECT owner_user_id AS o FROM tnt_market.market_resource_owners WHERE resource_type = 'LISTING' AND resource_id = :i")
                .bind("i", listing).fetch().one().map(m -> String.valueOf(m.get("o"))).block(WAIT);
    }

    @Test
    @DisplayName("only the creator, or an account of the same organization, or an administrator acts on a listing")
    void recordedOwner() {
        UUID alice = UUID.randomUUID(), bob = UUID.randomUUID(), colleague = UUID.randomUUID(), org = UUID.randomUUID();
        UUID listing = publishedListing(UUID.randomUUID());
        ownerRow(listing, alice, org);

        // Bob holds the provider permission but the listing is not his
        unpublish(listing, tokenWith(bob, "market-listing:write"), apiKey).expectStatus().isForbidden();
        // a colleague of Alice's organization acts for it
        unpublish(listing, tokenWith(colleague, org, "market-listing:write"), apiKey).expectStatus().isOk();
        // Alice, the creator, republishes then unpublishes again
        db.sql("UPDATE tnt_market.market_listings SET status = 'PUBLISHED' WHERE id = :i").bind("i", listing).fetch().rowsUpdated().block(WAIT);
        unpublish(listing, tokenWith(alice, "market-listing:write"), apiKey).expectStatus().isOk();
        // a platform administrator may act on anyone's listing
        db.sql("UPDATE tnt_market.market_listings SET status = 'PUBLISHED' WHERE id = :i").bind("i", listing).fetch().rowsUpdated().block(WAIT);
        unpublish(listing, tokenWith(ADMIN, "announcement:create"), apiKey).expectStatus().isOk();
    }

    @Test
    @DisplayName("a listing created before ownership was recorded belongs to the party it names, who is recorded on first use")
    void legacyListing() {
        UUID dave = UUID.randomUUID(), erin = UUID.randomUUID();
        UUID listing = publishedListing(dave);   // provider id = the account of Dave (the Core actor is the account)
        unpublish(listing, tokenWith(erin, "market-listing:write"), apiKey).expectStatus().isForbidden();
        assertThat(ownerOf(listing)).as("a refused stranger is not recorded").isNull();
        unpublish(listing, tokenWith(dave, "market-listing:write"), apiKey).expectStatus().isOk();
        assertThat(ownerOf(listing)).isEqualTo(dave.toString());
    }

    @Test
    @DisplayName("an existing provider with no role is enrolled as MARKET_PROVIDER at first use; a stranger without a listing is refused")
    void existingProviderIsEnrolled() {
        UUID frank = UUID.randomUUID(), stranger = UUID.randomUUID();
        UUID listing = publishedListing(frank);
        assertThat(roleRows(frank, "MARKET_PROVIDER")).isZero();
        unpublish(listing, tokenWith(frank, "announcement:create"), apiKey).expectStatus().isOk();
        assertThat(roleRows(frank, "MARKET_PROVIDER")).as("role granted").isEqualTo(1);

        unpublish(listing, tokenWith(stranger, "announcement:create"), apiKey).expectStatus().isForbidden();
        assertThat(roleRows(stranger, "MARKET_PROVIDER")).isZero();
    }

    @Test
    @DisplayName("the refusal body is readable: 403 with the ROLE_FORBIDDEN code and a message naming what is missing")
    void refusalIsReadable() {
        UUID person = UUID.randomUUID();
        unpublish(publishedListing(UUID.randomUUID()), tokenWith(person, "announcement:create"), apiKey)
                .expectStatus().isForbidden().expectBody()
                .jsonPath("$.error.code").isEqualTo("ROLE_FORBIDDEN")
                .jsonPath("$.error.message").value(m -> assertThat(String.valueOf(m)).contains("market-listing:write"));
        UUID bob = UUID.randomUUID();
        unpublish(publishedListing(UUID.randomUUID()), tokenWith(bob, "market-listing:write"), apiKey)
                .expectStatus().isForbidden().expectBody()
                .jsonPath("$.error.message").value(m -> assertThat(String.valueOf(m)).contains("belongs to someone else"));
    }

    @Test
    @DisplayName("creating a listing records its creator, grants MARKET_PROVIDER, and the creator can then act on it")
    void creationRecordsTheOwner() {
        UUID gina = UUID.randomUUID(), provider = gina;   // the provider id is the account of the caller (D-233)
        when(actorPort.exists(any())).thenReturn(Mono.just(true));
        when(actorPort.findCurrent()).thenReturn(Mono.empty());
        var auth = new TestingAuthenticationToken(gina.toString(), "n/a", "TENANT_" + TENANT);
        auth.setAuthenticated(true);
        // audit 2026-12-25 (LMA-012): a listing cannot be created in the name of another provider
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> listings.createListing(new CreateMarketListingCommand(
                        TENANT.toString(), UUID.randomUUID(), ProviderType.RELAY_POINT, null, "Not mine", "tag", "desc",
                        "x@example.org", "+237600000001", null, null, null, null, null, null, null, null))
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth)).block(WAIT))
                .hasMessageContaining("belongs to someone else");
        var created = listings.createListing(new CreateMarketListingCommand(TENANT.toString(), provider,
                        ProviderType.RELAY_POINT, null, "Gina relay", "tag", "A relay point", "g@example.org", "+237600000000",
                        null, null, null, null, null, null, null, null))
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(auth)).block(WAIT);
        assertThat(created).isNotNull();
        UUID id = created.id();
        assertThat(ownerOf(id)).isEqualTo(gina.toString());
        assertThat(roleRows(gina, "MARKET_PROVIDER")).isEqualTo(1);

        db.sql("UPDATE tnt_market.market_listings SET status = 'PUBLISHED' WHERE id = :i").bind("i", id).fetch().rowsUpdated().block(WAIT);
        unpublish(id, tokenWith(gina, "announcement:create"), apiKey).expectStatus().isOk();
        db.sql("UPDATE tnt_market.market_listings SET status = 'PUBLISHED' WHERE id = :i").bind("i", id).fetch().rowsUpdated().block(WAIT);
        unpublish(id, tokenWith(UUID.randomUUID(), "market-listing:write"), apiKey).expectStatus().isForbidden();
    }

    private org.springframework.test.web.reactive.server.WebTestClient.ResponseSpec push(UUID user, String bearer, UUID listing) {
        String op = "{\"id\":\"" + UUID.randomUUID() + "\",\"type\":\"MARKET_COMMAND\",\"aggregateType\":\"MARKET_LISTING\","
                + "\"aggregateId\":\"" + listing + "\",\"localTimestampMs\":" + System.currentTimeMillis() + ",\"sequenceNumber\":1,"
                + "\"payload\":\"{\\\"commandName\\\":\\\"UNPUBLISH_LISTING\\\",\\\"command\\\":{\\\"id\\\":\\\"" + listing
                + "\\\",\\\"tenantId\\\":\\\"" + TENANT + "\\\"}}\"}";
        return web.post().uri("/api/v1/sync/push").header("X-Client-Id", clientId).header("X-Api-Key", apiKey)
                .header("X-User-Id", user.toString()).headers(h -> h.setBearerAuth(bearer))
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .bodyValue("{\"lastSyncToken\":null,\"operations\":[" + op + "]}").exchange();
    }

    @Test
    @DisplayName("an offline operation the Market refuses is reported as rejected, not as applied")
    void refusedOfflineOperationIsReported() {
        UUID alice = UUID.randomUUID(), mallory = UUID.randomUUID();
        UUID listing = publishedListing(UUID.randomUUID());
        ownerRow(listing, alice, null);

        // Mallory holds the permission but the listing is Alice's: the push succeeds, the operation is reported refused
        push(mallory, tokenWith(mallory, "market-listing:write"), listing).expectStatus().isOk().expectBody()
                .jsonPath("$.rejected.length()").isEqualTo(1)
                .jsonPath("$.rejected[0].code").isEqualTo("ROLE_FORBIDDEN")
                .jsonPath("$.rejected[0].aggregateType").isEqualTo("MARKET_LISTING")
                .jsonPath("$.rejected[0].aggregateId").isEqualTo(listing.toString())
                .jsonPath("$.rejected[0].reason").value(r -> assertThat(r.toString()).contains("belongs to someone else"))
                .jsonPath("$.operationsApplied").isEqualTo(0);
        assertThat(db.sql("SELECT status FROM tnt_market.market_listings WHERE id = :i").bind("i", listing).fetch().one()
                .map(m -> String.valueOf(m.get("status"))).block(WAIT)).as("the refused change did not happen").isEqualTo("PUBLISHED");

        // Alice, the owner, is applied and nothing is rejected
        push(alice, tokenWith(alice, "market-listing:write"), listing).expectStatus().isOk().expectBody()
                .jsonPath("$.rejected.length()").isEqualTo(0)
                .jsonPath("$.operationsApplied").isEqualTo(1);
    }

    @Test
    @DisplayName("the caller can ask what the Market accepts from them")
    void accessEndpoint() {
        UUID erin = UUID.randomUUID();
        String bearer = tokenWith(erin, "market-order:create");
        web.get().uri("/api/v1/platform/market/me/access").header("X-Client-Id", clientId).header("X-Api-Key", apiKey)
                .headers(h -> h.setBearerAuth(bearer)).exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.permissions").value(p -> assertThat(p.toString()).contains("market-order:create").doesNotContain("market-commerce-admin"))
                .jsonPath("$.admin").isEqualTo(false);
        web.get().uri("/api/v1/platform/market/me/access").header("X-Client-Id", clientId).header("X-Api-Key", apiKey)
                .headers(h -> h.setBearerAuth(tokenWith(ADMIN, "announcement:create"))).exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.admin").isEqualTo(true);
    }
}
