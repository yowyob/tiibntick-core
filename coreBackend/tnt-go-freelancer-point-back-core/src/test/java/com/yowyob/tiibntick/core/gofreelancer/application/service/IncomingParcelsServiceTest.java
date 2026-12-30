package com.yowyob.tiibntick.core.gofreelancer.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.geo.application.port.in.IManageAddressUseCase;
import com.yowyob.tiibntick.core.geo.domain.exception.GeoNotFoundException;
import com.yowyob.tiibntick.core.geo.domain.model.Address;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.IncomingParcelsUseCase;
import com.yowyob.tiibntick.core.gofreelancer.application.port.in.IncomingParcelsUseCase.IncomingPage;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpRelayPointRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.GofpUserRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort.CoreDeliveryState;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IncomingParcelQueryPort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IncomingParcelQueryPort.Row;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpUser;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@DisplayName("Parcels sent to me — the recipient finds their parcels (LA-1ter, D-310)")
class IncomingParcelsServiceTest {

    private final UUID me = UUID.randomUUID(), owner = UUID.randomUUID(), tenant = UUID.randomUUID(),
            otherTenant = UUID.randomUUID(), relayId = UUID.randomUUID(), relayHub = UUID.randomUUID(),
            addressId = UUID.randomUUID();

    private final GofpUserRepository users = mock(GofpUserRepository.class);
    private final IDeliveryLifecyclePort core = mock(IDeliveryLifecyclePort.class);
    private final IManageAddressUseCase addresses = mock(IManageAddressUseCase.class);
    private final GofpRelayPointRepository relayPoints = mock(GofpRelayPointRepository.class);

    /** What the SQL does: same e-mail without case nor spaces, newest first, limit and offset. */
    private final List<StoredNeed> stored = new ArrayList<>();
    private final List<String> asked = new ArrayList<>();
    private final List<long[]> window = new ArrayList<>();
    private final IncomingParcelQueryPort query = (caller, email, phone, limit, offset) -> {
        asked.add(email);
        window.add(new long[] {limit, offset});
        return Flux.fromIterable(stored)
                .filter(n -> email != null && n.recipientEmail().strip().equalsIgnoreCase(email.strip()))
                .map(StoredNeed::row).skip(offset).take(limit);
    };

    private final IncomingParcelsService service =
            new IncomingParcelsService(users, query, core, addresses, relayPoints);

    private record StoredNeed(String recipientEmail, Row row) { }

    private Row need(UUID delivery, UUID target, UUID address, String title) {
        return new Row(UUID.randomUUID(), delivery, owner, title, address, target, "Paul", "Typed", Instant.now());
    }

    private void account(String email) {
        when(users.findByCoreUserId(me)).thenReturn(Mono.just(GofpUser.builder().coreUserId(me).email(email)
                .firstName("Marie").lastName("Dupont").build()));
        when(users.findByCoreUserId(owner)).thenReturn(Mono.just(GofpUser.builder().coreUserId(owner).email("owner@x.org")
                .phone("+237600000000").firstName("Awa").lastName("Mballa").build()));
    }

    private void state(UUID tenantId, UUID delivery, DeliveryStatus status) {
        when(core.findState(tenantId, delivery)).thenReturn(Mono.just(new CoreDeliveryState(delivery, status.name(),
                "TNT-" + delivery.toString().substring(0, 4), UUID.randomUUID(), null, null)));
    }

    private void noStateIn(UUID tenantId, UUID delivery) {
        when(core.findState(tenantId, delivery)).thenReturn(Mono.empty());
    }

    private void address(UUID id, String landmark, String district, String city) {
        when(addresses.findById(tenant, id)).thenReturn(Mono.just(
                Address.create(id, tenant, null, landmark, district, city, "Centre", "CM", null, 3.86, 11.52)));
    }

    // ── what the recipient sees ───────────────────────────────────────

    @Test
    @DisplayName("several parcels come newest first, each with its state, arrival, owner name and code flag")
    void listsSeveralParcels() {
        account("marie@example.org");
        UUID d1 = UUID.randomUUID(), d2 = UUID.randomUUID(), d3 = UUID.randomUUID();
        stored.add(new StoredNeed("marie@example.org", need(d1, relayId, null, "Livres")));
        stored.add(new StoredNeed("marie@example.org", need(d2, null, addressId, "Sac")));
        stored.add(new StoredNeed("marie@example.org", need(d3, null, null, "Colis fini")));
        state(tenant, d1, DeliveryStatus.AT_RELAY_HUB);
        state(tenant, d2, DeliveryStatus.IN_TRANSIT);
        state(tenant, d3, DeliveryStatus.DELIVERED);
        when(relayPoints.findById(relayId)).thenReturn(Mono.just(
                GofpRelayPoint.builder().id(relayId).coreRelayPointId(relayHub).name("Chez Awa").build()));
        address(addressId, "Carrefour Total", "Bastos", "Yaoundé");

        IncomingPage page = service.incoming(me, tenant, 0, 20).block();

        assertThat(page.items()).extracting(IncomingParcelsUseCase.IncomingParcel::deliveryId).containsExactly(d1, d2, d3);
        var first = page.items().get(0);
        assertThat(first.state()).isEqualTo("AT_RELAY");
        assertThat(first.arrival().type()).isEqualTo("RELAY_POINT");
        assertThat(first.arrival().relayPointId()).isEqualTo(relayId);
        assertThat(first.arrival().label()).isEqualTo("Chez Awa");
        assertThat(first.ownerName()).isEqualTo("Awa Mballa");
        assertThat(first.deliveryCode()).isEqualTo("TO_EXPECT");
        assertThat(first.title()).isEqualTo("Livres");
        var second = page.items().get(1);
        assertThat(second.state()).isEqualTo("ON_THE_WAY");
        assertThat(second.arrival().type()).isEqualTo("ADDRESS");
        assertThat(second.arrival().label()).isEqualTo("Carrefour Total, Bastos, Yaoundé");
        assertThat(page.items().get(2).state()).isEqualTo("DELIVERED");
        assertThat(page.items().get(2).deliveryCode()).isEqualTo("USED");
        assertThat(page.hasMore()).isFalse();
    }

    @Test
    @DisplayName("the e-mail is found whatever its case or surrounding spaces, on either side")
    void emailCaseAndSpacesDoNotMatter() {
        account("  Marie@Example.ORG ");
        UUID d = UUID.randomUUID();
        stored.add(new StoredNeed(" marie@example.org", need(d, null, null, "Colis")));
        state(tenant, d, DeliveryStatus.ASSIGNED);

        IncomingPage page = service.incoming(me, tenant, 0, 20).block();

        assertThat(page.items()).hasSize(1);
        assertThat(page.items().get(0).state()).isEqualTo("PREPARING");
        assertThat(asked).containsExactly("Marie@Example.ORG");   // stripped; the case is left to the comparison
        assertThat(page.items().get(0).arrival().label()).isEmpty();
    }

    @Test
    @DisplayName("a parcel sent to someone else's e-mail is never listed")
    void otherPeoplesParcelsAreNotListed() {
        account("marie@example.org");
        UUID mine = UUID.randomUUID(), theirs = UUID.randomUUID();
        stored.add(new StoredNeed("marie@example.org", need(mine, null, null, "A moi")));
        stored.add(new StoredNeed("marie.dupont@example.org", need(theirs, null, null, "Pas à moi")));
        state(tenant, mine, DeliveryStatus.CREATED);

        assertThat(service.incoming(me, tenant, 0, 20).block().items())
                .extracting(IncomingParcelsUseCase.IncomingParcel::deliveryId).containsExactly(mine);
    }

    @Test
    @DisplayName("a delivery the core does not hold in the caller's space is dropped: no leak across spaces")
    void otherTenantIsNotListed() {
        account("marie@example.org");
        UUID inMine = UUID.randomUUID(), inOther = UUID.randomUUID();
        stored.add(new StoredNeed("marie@example.org", need(inMine, null, null, "Chez moi")));
        stored.add(new StoredNeed("marie@example.org", need(inOther, null, null, "Ailleurs")));
        state(tenant, inMine, DeliveryStatus.IN_TRANSIT);
        noStateIn(tenant, inOther);
        state(otherTenant, inOther, DeliveryStatus.IN_TRANSIT);

        IncomingPage page = service.incoming(me, tenant, 0, 20).block();

        assertThat(page.items()).extracting(IncomingParcelsUseCase.IncomingParcel::deliveryId).containsExactly(inMine);
        verify(core, never()).findState(eq(otherTenant), any());
    }

    @Test
    @DisplayName("the caller's own space is the one asked; without one, the platform space")
    void withoutATenantThePlatformSpaceIsUsed() {
        account("marie@example.org");
        UUID d = UUID.randomUUID();
        stored.add(new StoredNeed("marie@example.org", need(d, null, null, "Colis")));
        state(TenantContextHolder.PLATFORM_TENANT, d, DeliveryStatus.CREATED);

        assertThat(service.incoming(me, null, 0, 20).block().items()).hasSize(1);
    }

    // ── nothing to show ───────────────────────────────────────────────

    @Test
    @DisplayName("an account with no parcel gets an empty page, not an error")
    void noParcelIsAnEmptyPage() {
        account("marie@example.org");

        IncomingPage page = service.incoming(me, tenant, 0, 20).block();

        assertThat(page.items()).isEmpty();
        assertThat(page.hasMore()).isFalse();
    }

    @Test
    @DisplayName("a caller without an account row, or without an e-mail, gets an empty page and no e-mail is searched")
    void noAccountNoSearch() {
        when(users.findByCoreUserId(me)).thenReturn(Mono.empty());
        assertThat(service.incoming(me, tenant, 0, 20).block().items()).isEmpty();

        when(users.findByCoreUserId(me)).thenReturn(Mono.just(GofpUser.builder().coreUserId(me).email("  ").build()));
        assertThat(service.incoming(me, tenant, 0, 20).block().items()).isEmpty();

        assertThat(service.incoming(null, tenant, 0, 20).block().items()).isEmpty();
        // D-314: an account is still looked up by its id (a chosen recipient), but never by a blank e-mail
        assertThat(asked).containsOnly((String) null);
    }

    // ── pagination ────────────────────────────────────────────────────

    @Test
    @DisplayName("a page is bounded, asks one row more to know whether another page follows, and moves by page × size")
    void pagination() {
        account("marie@example.org");
        for (int i = 0; i < 5; i++) {
            UUID d = UUID.randomUUID();
            stored.add(new StoredNeed("marie@example.org", need(d, null, null, "Colis " + i)));
            state(tenant, d, DeliveryStatus.CREATED);
        }

        IncomingPage first = service.incoming(me, tenant, 0, 2).block();
        IncomingPage last = service.incoming(me, tenant, 2, 2).block();

        assertThat(first.items()).extracting(IncomingParcelsUseCase.IncomingParcel::title).containsExactly("Colis 0", "Colis 1");
        assertThat(first.hasMore()).isTrue();
        assertThat(last.items()).extracting(IncomingParcelsUseCase.IncomingParcel::title).containsExactly("Colis 4");
        assertThat(last.hasMore()).isFalse();
        assertThat(window.get(0)).containsExactly(3, 0);
        assertThat(window.get(1)).containsExactly(3, 4);
    }

    @Test
    @DisplayName("silly page numbers and sizes are brought back to the bounds")
    void boundsAreEnforced() {
        account("marie@example.org");

        IncomingPage huge = service.incoming(me, tenant, -3, 10_000).block();
        IncomingPage none = service.incoming(me, tenant, 0, 0).block();
        IncomingPage far = service.incoming(me, tenant, Integer.MAX_VALUE, 50).block();

        assertThat(huge.page()).isZero();
        assertThat(huge.size()).isEqualTo(50);
        assertThat(none.size()).isEqualTo(20);
        assertThat(far.page()).isEqualTo(IncomingParcelsService.MAX_PAGE);
        assertThat(window.get(0)).containsExactly(51, 0);
        assertThat(window.get(2)[1]).isEqualTo(500_000L);
    }

    @Test
    @DisplayName("a parcel the core cannot read is skipped and the others are still shown")
    void aFailingParcelDoesNotHideTheOthers() {
        account("marie@example.org");
        UUID bad = UUID.randomUUID(), good = UUID.randomUUID();
        stored.add(new StoredNeed("marie@example.org", need(bad, null, null, "Cassé")));
        stored.add(new StoredNeed("marie@example.org", need(good, null, null, "Bon")));
        when(core.findState(tenant, bad)).thenReturn(Mono.error(new IllegalStateException("core down")));
        state(tenant, good, DeliveryStatus.CREATED);

        assertThat(service.incoming(me, tenant, 0, 20).block().items())
                .extracting(IncomingParcelsUseCase.IncomingParcel::deliveryId).containsExactly(good);
    }

    @Test
    @DisplayName("an address the book no longer holds gives an empty label, and the owner falls back on the typed sender name")
    void missingAddressAndOwner() {
        when(users.findByCoreUserId(me)).thenReturn(Mono.just(GofpUser.builder().coreUserId(me).email("marie@example.org").build()));
        when(users.findByCoreUserId(owner)).thenReturn(Mono.empty());
        UUID d = UUID.randomUUID();
        stored.add(new StoredNeed("marie@example.org", need(d, null, addressId, "Colis")));
        state(tenant, d, DeliveryStatus.CREATED);
        when(addresses.findById(tenant, addressId)).thenReturn(Mono.error(new GeoNotFoundException("Address", addressId.toString())));

        var item = service.incoming(me, tenant, 0, 20).block().items().get(0);

        assertThat(item.arrival().label()).isEmpty();
        assertThat(item.ownerName()).isEqualTo("Paul Typed");
    }

    // ── no secret in the answer ───────────────────────────────────────

    @Test
    @DisplayName("the answer holds no code, phone number nor e-mail address: only the whitelisted fields")
    void noSecretInTheAnswer() throws Exception {
        account("marie@example.org");
        UUID d = UUID.randomUUID();
        stored.add(new StoredNeed("marie@example.org", need(d, relayId, null, "Colis")));
        state(tenant, d, DeliveryStatus.OUT_FOR_DELIVERY);
        when(relayPoints.findById(relayId)).thenReturn(Mono.just(GofpRelayPoint.builder().id(relayId).name("Chez Awa")
                .ownerEmail("relay-owner@x.org").ownerPhone("+237611111111").build()));

        IncomingPage page = service.incoming(me, tenant, 0, 20).block();
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        JsonNode json = mapper.readTree(mapper.writeValueAsString(page));

        assertThat(fieldNames(json.get("items").get(0)))
                .containsExactlyInAnyOrder("deliveryId", "needId", "state", "title", "trackingCode", "arrival", "expectedAt",
                        "ownerName", "deliveryCode");
        assertThat(fieldNames(json.get("items").get(0).get("arrival"))).containsExactlyInAnyOrder("type", "relayPointId", "label");
        String text = json.toString().toLowerCase(Locale.ROOT);
        assertThat(text).doesNotContain("@").doesNotContain("+237").doesNotContain("phone").doesNotContain("email");
        assertThat(json.get("items").get(0).get("deliveryCode").asText()).isIn("TO_EXPECT", "USED", "NOT_NEEDED");
    }

    @Test
    @DisplayName("the service cannot read a code: it depends on neither the OTP service nor the code cipher")
    void theServiceHasNoWayToReadACode() {
        for (var c : IncomingParcelsService.class.getDeclaredConstructors()) {
            for (Class<?> type : c.getParameterTypes()) {
                assertThat(type).isNotIn(DeliveryOtpService.class, HandoverCodeCipher.class, HandoverCodeService.class,
                        RelayStepCodeService.class, ParcelCodeService.class);
            }
        }
    }

    @ParameterizedTest
    @EnumSource(DeliveryStatus.class)
    @DisplayName("every core status maps to one of the seven simplified states and to a code flag")
    void everyStatusIsMapped(DeliveryStatus status) {
        assertThat(IncomingParcelsUseCase.STATES).contains(IncomingParcelsService.simplified(status, null));
        assertThat(Set.of("TO_EXPECT", "USED", "NOT_NEEDED")).contains(IncomingParcelsService.codeState(status));
    }

    private static Set<String> fieldNames(JsonNode node) {
        Set<String> names = new java.util.HashSet<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }
}
