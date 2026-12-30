package com.yowyob.tiibntick.core.linkback.application.service;

import com.yowyob.tiibntick.core.delivery.application.port.in.DeliveryAnnouncementUseCase;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.CreateDeliveryAnnouncementCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.RespondToAnnouncementCommand;
import com.yowyob.tiibntick.core.delivery.application.port.in.command.SelectAnnouncementResponseCommand;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.DeliveryAnnouncement;
import com.yowyob.tiibntick.core.delivery.domain.model.entity.AnnouncementResponse;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryUrgency;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.DeliveryAddress;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.GeoCoordinates;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.PackageSpecification;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.RecipientInfo;
import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageBoardListingsUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.in.ManageDaoRulesUseCase;
import com.yowyob.tiibntick.core.linkback.application.port.out.BoardListingRepository;
import com.yowyob.tiibntick.core.linkback.domain.exception.BoardListingException;
import com.yowyob.tiibntick.core.linkback.domain.exception.DaoRuleViolationException;
import com.yowyob.tiibntick.core.linkback.domain.exception.LinkAccessDeniedException;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardAllocation;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListing;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListingKind;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListingStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardOffer;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleContext;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleType;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleViolation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Board entries: publication, bids, first come, offers, expiry")
class BoardListingServiceTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID OWNER = UUID.randomUUID();
    private static final UUID CARRIER = UUID.randomUUID();
    private static final GeoPoint PLACE = GeoPoint.of(3.85, 11.50);

    /** An in-memory board; claim is atomic, like the SQL one. */
    private static final class Board implements BoardListingRepository {
        final Map<UUID, BoardListing> byId = new LinkedHashMap<>();
        final List<BoardOffer> offers = new ArrayList<>();

        public synchronized Mono<BoardListing> save(BoardListing l) { byId.put(l.getId(), l); return Mono.just(l); }
        public Mono<BoardListing> findById(UUID t, UUID id) { return Mono.justOrEmpty(byId.get(id)); }
        public Mono<BoardListing> findByAnnouncementId(UUID t, UUID a) {
            return Flux.fromIterable(byId.values()).filter(l -> a.equals(l.getAnnouncementId())).next();
        }
        public Flux<BoardListing> findNearby(UUID t, double la, double lo, Collection<BoardListingKind> k, Instant now, int n) {
            return Flux.fromIterable(byId.values()).filter(l -> k.contains(l.getKind()) && l.isOpenAt(now)
                    && l.isVisibleFrom(GeoPoint.of(la, lo))).take(n);
        }
        public Flux<BoardListing> findMine(UUID t, UUID o, int n) { return Flux.fromIterable(byId.values()).filter(l -> l.isOwnedBy(o)); }
        public Flux<BoardListing> findDueForExpiry(Instant now) {
            return Flux.fromIterable(new ArrayList<>(byId.values())).filter(l -> l.getStatus() == BoardListingStatus.OPEN && !now.isBefore(l.getExpiresAt()));
        }
        public synchronized Mono<Boolean> claim(UUID t, UUID id, UUID taker, Instant now) {
            BoardListing l = byId.get(id);
            if (l == null || !l.isOpenAt(now)) return Mono.just(false);
            l.assignTo(taker, now);
            return Mono.just(true);
        }
        public Mono<BoardOffer> saveOffer(BoardOffer o) {
            offers.removeIf(x -> x.listingId().equals(o.listingId()) && x.offererId().equals(o.offererId()));
            offers.add(o);
            return Mono.just(o);
        }
        public Flux<BoardOffer> findOffers(UUID t, UUID l) { return Flux.fromIterable(offers).filter(o -> o.listingId().equals(l)); }
        public Mono<Long> countOffers(UUID l) { return Mono.just(offers.stream().filter(o -> o.listingId().equals(l)).count()); }
    }

    private Board board;
    private DeliveryAnnouncementUseCase announcements;
    private ManageDaoRulesUseCase rules;
    private BoardListingService service;
    private InMemoryStandingHold holds;

    @BeforeEach
    void setUp() {
        board = new Board();
        announcements = mock(DeliveryAnnouncementUseCase.class);
        rules = mock(ManageDaoRulesUseCase.class);
        when(rules.enforce(eq(TENANT), any(), any())).thenReturn(Mono.just(List.of()));
        when(announcements.cancelAnnouncement(any(), any(), any())).thenReturn(Mono.empty());
        holds = new InMemoryStandingHold();
        service = new BoardListingService(board, announcements, rules, holds);
    }

    private static CreateDeliveryAnnouncementCommand transportCommand(double weight, GeoCoordinates coords) {
        return new CreateDeliveryAnnouncementCommand(TENANT, OWNER, "Colis", "d", new BigDecimal("2000"), "XAF",
                new PackageSpecification(weight, 10, 10, 10, false, false, "box"),
                new DeliveryAddress(null, "pickup", "Bastos", "Yaoundé", "CM", coords),
                new DeliveryAddress(null, "drop", "Mvog-Ada", "Yaoundé", "CM", new GeoCoordinates(3.87, 11.52)),
                new RecipientInfo("Ada", "+237600000000", null, null), DeliveryUrgency.STANDARD);
    }

    private DeliveryAnnouncement announcement(UUID id, AnnouncementResponse... responses) {
        DeliveryAnnouncement a = mock(DeliveryAnnouncement.class);
        when(a.getId()).thenReturn(id);
        when(a.getResponses()).thenReturn(List.of(responses));
        return a;
    }

    private BoardListing publishedTransport(BoardAllocation allocation, UUID announcementId) {
        DeliveryAnnouncement a = announcement(announcementId);
        when(announcements.publishAnnouncement(any())).thenReturn(Mono.just(a));
        return service.publishTransport(transportCommand(5, new GeoCoordinates(3.85, 11.50)), allocation, 5.0, null, "motorcycle")
                .block().listing();
    }

    // ── publication ─────────────────────────────────────────────────────

    @Test
    @DisplayName("a transport entry is published through the delivery module, centred on the pickup, with the vehicle asked for")
    void publishTransport() {
        UUID announcementId = UUID.randomUUID();
        BoardListing listing = publishedTransport(BoardAllocation.FIRST_COME, announcementId);
        assertThat(listing.getAnnouncementId()).isEqualTo(announcementId);
        assertThat(listing.getCenter()).isEqualTo(GeoPoint.of(3.85, 11.50));
        assertThat(listing.getRadiusKm()).isEqualTo(5.0);
        assertThat(listing.getAllocation()).isEqualTo(BoardAllocation.FIRST_COME);
        assertThat(board.byId).containsKey(listing.getId());

        ArgumentCaptor<CreateDeliveryAnnouncementCommand> sent = ArgumentCaptor.forClass(CreateDeliveryAnnouncementCommand.class);
        verify(announcements).publishAnnouncement(sent.capture());
        assertThat(sent.getValue().details().requiredVehicleType()).isEqualTo("MOTORCYCLE");
        ArgumentCaptor<DaoRuleContext> checked = ArgumentCaptor.forClass(DaoRuleContext.class);
        verify(rules).enforce(eq(TENANT), eq(GeoPoint.of(3.85, 11.50)), checked.capture());
        assertThat(checked.getValue().vehicleType()).isEqualTo("MOTORCYCLE");
        assertThat(checked.getValue().weightKg()).isEqualTo(5.0);
    }

    @Test
    @DisplayName("a pickup with no coordinates cannot be shown on the map: refused before anything is published")
    void transportNeedsCoordinates() {
        StepVerifier.create(service.publishTransport(transportCommand(5, null), null, null, null, null))
                .expectError(BoardListingException.class).verify();
        verify(announcements, never()).publishAnnouncement(any());
    }

    @Test
    @DisplayName("warnings come back with the publication; an enforcing zone refuses before anything is published")
    void rulesAtPublication() {
        var warning = new DaoRuleViolation(UUID.randomUUID(), UUID.randomUUID(), DaoRuleType.MAX_WEIGHT_KG, "3", false);
        when(rules.enforce(eq(TENANT), any(), any())).thenReturn(Mono.just(List.of(warning)));
        DeliveryAnnouncement a = announcement(UUID.randomUUID());
        when(announcements.publishAnnouncement(any())).thenReturn(Mono.just(a));
        var published = service.publishTransport(transportCommand(5, new GeoCoordinates(3.85, 11.50)), null, null, null, null).block();
        assertThat(published.warnings()).containsExactly(warning);

        var blocking = new DaoRuleViolation(UUID.randomUUID(), UUID.randomUUID(), DaoRuleType.MAX_WEIGHT_KG, "3", true);
        when(rules.enforce(eq(TENANT), any(), any())).thenReturn(Mono.error(new DaoRuleViolationException(List.of(blocking))));
        StepVerifier.create(service.publishTransport(transportCommand(5, new GeoCoordinates(3.85, 11.50)), null, null, null, null))
                .expectError(DaoRuleViolationException.class).verify();
        verify(announcements, org.mockito.Mockito.times(1)).publishAnnouncement(any());
        StepVerifier.create(service.publishStorage(TENANT, OWNER, "Garage", null, BigDecimal.TEN, "XAF", null, PLACE, null, null, 3))
                .expectError(DaoRuleViolationException.class).verify();
        assertThat(board.byId.values().stream().filter(l -> l.getKind() == BoardListingKind.STORAGE)).isEmpty();
    }

    // ── transport bids ──────────────────────────────────────────────────

    @Test
    @DisplayName("on a first-come transport the first bidder is chosen at once; the second bid stays a plain bid")
    void firstComeTransport() {
        UUID announcementId = UUID.randomUUID();
        BoardListing listing = publishedTransport(BoardAllocation.FIRST_COME, announcementId);
        AnnouncementResponse mine = AnnouncementResponse.create(announcementId, CARRIER, Instant.now(), "n");
        DeliveryAnnouncement afterBid = announcement(announcementId, mine);
        when(announcements.respondToAnnouncement(any())).thenReturn(Mono.just(afterBid));
        when(announcements.selectResponse(any())).thenReturn(Mono.just(afterBid));

        var cmd = new RespondToAnnouncementCommand(TENANT, announcementId, CARRIER, Instant.now(), "n");
        service.bidTransport(cmd).block();
        assertThat(board.byId.get(listing.getId()).getStatus()).isEqualTo(BoardListingStatus.ASSIGNED);
        assertThat(board.byId.get(listing.getId()).getTakerId()).isEqualTo(CARRIER);
        ArgumentCaptor<SelectAnnouncementResponseCommand> chosen = ArgumentCaptor.forClass(SelectAnnouncementResponseCommand.class);
        verify(announcements).selectResponse(chosen.capture());
        assertThat(chosen.getValue().responseId()).isEqualTo(mine.getId());
        assertThat(chosen.getValue().clientId()).isEqualTo(OWNER);

        // a later bidder finds the entry taken
        StepVerifier.create(service.bidTransport(new RespondToAnnouncementCommand(TENANT, announcementId, UUID.randomUUID(), Instant.now(), "late")))
                .expectErrorSatisfies(e -> assertThat(e).isInstanceOf(BoardListingException.class).hasMessageContaining("taken")).verify();
    }

    @Test
    @DisplayName("when choosing the bidder fails, the entry goes back to open")
    void firstComeRollsBack() {
        UUID announcementId = UUID.randomUUID();
        BoardListing listing = publishedTransport(BoardAllocation.FIRST_COME, announcementId);
        AnnouncementResponse mine = AnnouncementResponse.create(announcementId, CARRIER, Instant.now(), "n");
        DeliveryAnnouncement afterBid = announcement(announcementId, mine);
        when(announcements.respondToAnnouncement(any())).thenReturn(Mono.just(afterBid));
        when(announcements.selectResponse(any())).thenReturn(Mono.error(new IllegalStateException("escrow failed")));
        StepVerifier.create(service.bidTransport(new RespondToAnnouncementCommand(TENANT, announcementId, CARRIER, Instant.now(), "n")))
                .expectError(IllegalStateException.class).verify();
        assertThat(board.byId.get(listing.getId()).getStatus()).isEqualTo(BoardListingStatus.OPEN);
        assertThat(board.byId.get(listing.getId()).getTakerId()).isNull();
    }

    @Test
    @DisplayName("on an auction transport a bid only adds a bid; nobody bids on their own entry or on an expired one")
    void auctionTransport() {
        UUID announcementId = UUID.randomUUID();
        BoardListing listing = publishedTransport(BoardAllocation.AUCTION, announcementId);
        DeliveryAnnouncement afterBid = announcement(announcementId, AnnouncementResponse.create(announcementId, CARRIER, Instant.now(), "n"));
        when(announcements.respondToAnnouncement(any())).thenReturn(Mono.just(afterBid));
        service.bidTransport(new RespondToAnnouncementCommand(TENANT, announcementId, CARRIER, Instant.now(), "n")).block();
        assertThat(board.byId.get(listing.getId()).getStatus()).isEqualTo(BoardListingStatus.OPEN);
        verify(announcements, never()).selectResponse(any());

        StepVerifier.create(service.bidTransport(new RespondToAnnouncementCommand(TENANT, announcementId, OWNER, Instant.now(), "me")))
                .expectErrorSatisfies(e -> assertThat(e).hasMessageContaining("own")).verify();

        BoardListing expired = BoardListing.publish(TENANT, OWNER, BoardListingKind.TRANSPORT, UUID.randomUUID(), "Old", null,
                BigDecimal.TEN, "XAF", null, PLACE, null, Duration.ofMinutes(15), null, Instant.now().minus(Duration.ofHours(2)));
        board.save(expired).block();
        StepVerifier.create(service.bidTransport(new RespondToAnnouncementCommand(TENANT, expired.getAnnouncementId(), CARRIER, Instant.now(), "x")))
                .expectErrorSatisfies(e -> assertThat(e).hasMessageContaining("expired")).verify();
    }

    @Test
    @DisplayName("an announcement that was not published through the board is still answered as before")
    void legacyAnnouncement() {
        UUID unknown = UUID.randomUUID();
        DeliveryAnnouncement a = announcement(unknown);
        when(announcements.respondToAnnouncement(any())).thenReturn(Mono.just(a));
        assertThat(service.bidTransport(new RespondToAnnouncementCommand(TENANT, unknown, CARRIER, Instant.now(), "n")).block()).isSameAs(a);
    }

    // ── storage ─────────────────────────────────────────────────────────

    private BoardListing storage(BoardAllocation allocation) {
        return service.publishStorage(TENANT, OWNER, "Garage", "dry", new BigDecimal("1500"), "XAF", allocation, PLACE, 5.0, null, 7)
                .block().listing();
    }

    @Test
    @DisplayName("first-come storage goes to exactly one of several simultaneous takers")
    void claimIsExclusive() throws Exception {
        BoardListing l = storage(BoardAllocation.FIRST_COME);
        AtomicInteger winners = new AtomicInteger();
        AtomicInteger losers = new AtomicInteger();
        var pool = java.util.concurrent.Executors.newFixedThreadPool(8);
        var start = new java.util.concurrent.CountDownLatch(1);
        List<java.util.concurrent.Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            futures.add(pool.submit(() -> {
                try {
                    start.await();
                    service.claimStorage(TENANT, l.getId(), UUID.randomUUID()).block();
                    winners.incrementAndGet();
                } catch (Exception e) {
                    losers.incrementAndGet();
                }
            }));
        }
        start.countDown();
        for (var f : futures) f.get();
        pool.shutdown();
        assertThat(winners.get()).isEqualTo(1);
        assertThat(losers.get()).isEqualTo(7);
        assertThat(board.byId.get(l.getId()).getStatus()).isEqualTo(BoardListingStatus.ASSIGNED);
    }

    @Test
    @DisplayName("claiming is for first-come entries, offers are for auctions, and nobody answers their own entry")
    void modesAreRespected() {
        BoardListing firstCome = storage(BoardAllocation.FIRST_COME);
        BoardListing auction = storage(BoardAllocation.AUCTION);
        StepVerifier.create(service.claimStorage(TENANT, auction.getId(), CARRIER)).expectErrorMessage("This entry is by offers: make an offer").verify();
        StepVerifier.create(service.offerOnStorage(TENANT, firstCome.getId(), CARRIER, BigDecimal.TEN, null))
                .expectErrorSatisfies(e -> assertThat(e).hasMessageContaining("first come")).verify();
        StepVerifier.create(service.claimStorage(TENANT, firstCome.getId(), OWNER)).expectErrorSatisfies(e -> assertThat(e).hasMessageContaining("own")).verify();
        StepVerifier.create(service.offerOnStorage(TENANT, auction.getId(), CARRIER, BigDecimal.ZERO, null)).expectError(BoardListingException.class).verify();
    }

    @Test
    @DisplayName("auction storage: one offer per person (a new one replaces it), only the owner sees and accepts offers")
    void auctionStorage() {
        BoardListing l = storage(BoardAllocation.AUCTION);
        UUID other = UUID.randomUUID();
        service.offerOnStorage(TENANT, l.getId(), CARRIER, new BigDecimal("1200"), "a").block();
        service.offerOnStorage(TENANT, l.getId(), CARRIER, new BigDecimal("1000"), "b").block();
        BoardOffer second = service.offerOnStorage(TENANT, l.getId(), other, new BigDecimal("1100"), null).block();
        assertThat(service.offerCount(l.getId()).block()).isEqualTo(2);

        StepVerifier.create(service.offersOf(TENANT, l.getId(), CARRIER)).expectError(LinkAccessDeniedException.class).verify();
        assertThat(service.offersOf(TENANT, l.getId(), OWNER).collectList().block()).hasSize(2);
        StepVerifier.create(service.acceptStorageOffer(TENANT, l.getId(), CARRIER, second.id())).expectError(LinkAccessDeniedException.class).verify();
        StepVerifier.create(service.acceptStorageOffer(TENANT, l.getId(), OWNER, UUID.randomUUID())).expectErrorSatisfies(e -> assertThat(e).hasMessageContaining("No such offer")).verify();

        BoardListing taken = service.acceptStorageOffer(TENANT, l.getId(), OWNER, second.id()).block();
        assertThat(taken.getStatus()).isEqualTo(BoardListingStatus.ASSIGNED);
        assertThat(taken.getTakerId()).isEqualTo(other);
        StepVerifier.create(service.offerOnStorage(TENANT, l.getId(), CARRIER, BigDecimal.ONE, null)).expectErrorSatisfies(e -> assertThat(e).hasMessageContaining("taken")).verify();
    }

    @Test
    @DisplayName("the owner cancels a storage entry; a transport entry is not handled as storage")
    void cancelStorage() {
        BoardListing l = storage(BoardAllocation.AUCTION);
        StepVerifier.create(service.cancelStorage(TENANT, l.getId(), CARRIER)).expectError(LinkAccessDeniedException.class).verify();
        assertThat(service.cancelStorage(TENANT, l.getId(), OWNER).block().getStatus()).isEqualTo(BoardListingStatus.CANCELLED);
        BoardListing t = publishedTransport(BoardAllocation.AUCTION, UUID.randomUUID());
        StepVerifier.create(service.claimStorage(TENANT, t.getId(), CARRIER)).expectError(BoardListingException.class).verify();
    }

    // ── expiry and queries ──────────────────────────────────────────────

    @Test
    @DisplayName("the sweep expires what is due, withdraws the announcement of a transport, and leaves the rest")
    void expiry() {
        Instant past = Instant.now().minus(Duration.ofHours(3));
        UUID announcementId = UUID.randomUUID();
        BoardListing oldTransport = BoardListing.publish(TENANT, OWNER, BoardListingKind.TRANSPORT, announcementId, "Old", null,
                BigDecimal.TEN, "XAF", null, PLACE, null, Duration.ofMinutes(15), null, past);
        BoardListing oldStorage = BoardListing.publish(TENANT, OWNER, BoardListingKind.STORAGE, null, "Old", null,
                BigDecimal.TEN, "XAF", null, PLACE, null, Duration.ofMinutes(15), 2, past);
        BoardListing fresh = storage(BoardAllocation.AUCTION);
        board.save(oldTransport).block();
        board.save(oldStorage).block();

        assertThat(service.expireDue(Instant.now()).block()).isEqualTo(2);
        assertThat(board.byId.get(oldTransport.getId()).getStatus()).isEqualTo(BoardListingStatus.EXPIRED);
        assertThat(board.byId.get(oldStorage.getId()).getStatus()).isEqualTo(BoardListingStatus.EXPIRED);
        assertThat(board.byId.get(fresh.getId()).getStatus()).isEqualTo(BoardListingStatus.OPEN);
        verify(announcements).cancelAnnouncement(TENANT, announcementId, OWNER);
        assertThat(service.expireDue(Instant.now()).block()).isZero();
    }

    @Test
    @DisplayName("an announcement that cannot be withdrawn at expiry does not stop the sweep")
    void expiryToleratesWithdrawFailure() {
        BoardListing old = BoardListing.publish(TENANT, OWNER, BoardListingKind.TRANSPORT, UUID.randomUUID(), "Old", null,
                BigDecimal.TEN, "XAF", null, PLACE, null, Duration.ofMinutes(15), null, Instant.now().minus(Duration.ofHours(3)));
        board.save(old).block();
        when(announcements.cancelAnnouncement(any(), any(), any())).thenReturn(Mono.error(new IllegalStateException("already assigned")));
        assertThat(service.expireDue(Instant.now()).block()).isEqualTo(1);
        assertThat(board.byId.get(old.getId()).getStatus()).isEqualTo(BoardListingStatus.EXPIRED);
    }

    @Test
    @DisplayName("nearby shows open entries whose radius covers the point, of the kinds asked for")
    void nearby() {
        BoardListing near = storage(BoardAllocation.AUCTION);
        publishedTransport(BoardAllocation.AUCTION, UUID.randomUUID());
        GeoPoint far = GeoPoint.of(4.5, 9.7);
        assertThat(service.nearby(TENANT, OWNER, far, null, 50).collectList().block()).isEmpty();
        assertThat(service.nearby(TENANT, OWNER, PLACE, null, 50).collectList().block()).hasSize(2);
        assertThat(service.nearby(TENANT, OWNER, PLACE, java.util.Set.of(BoardListingKind.STORAGE), 50).collectList().block())
                .extracting(BoardListing::getId).containsExactly(near.getId());
    }

    @Test
    @DisplayName("D-320: a held person is offered no entry, and the entry of a held person reads as missing for everybody else")
    void heldPersonIsOutOfTheBoard() {
        BoardListing mine = storage(BoardAllocation.AUCTION);
        UUID announcementId = UUID.randomUUID();
        publishedTransport(BoardAllocation.AUCTION, announcementId);

        holds.hold(CARRIER, "SUSPENDED").block();
        assertThat(service.nearby(TENANT, CARRIER, PLACE, null, 50).collectList().block()).isEmpty();
        assertThat(service.nearby(TENANT, OWNER, PLACE, null, 50).collectList().block()).hasSize(2);
        holds.release(CARRIER).block();
        assertThat(service.nearby(TENANT, CARRIER, PLACE, null, 50).collectList().block()).hasSize(2);

        holds.hold(OWNER, "BANNED").block();
        StepVerifier.create(service.get(TENANT, CARRIER, mine.getId()))
                .expectErrorSatisfies(e -> assertThat(e).isInstanceOf(BoardListingException.class).hasMessageStartingWith("Board entry not found")).verify();
        assertThat(service.get(TENANT, OWNER, mine.getId()).block().getId()).isEqualTo(mine.getId());
        StepVerifier.create(service.offerOnStorage(TENANT, mine.getId(), CARRIER, BigDecimal.TEN, null))
                .expectErrorSatisfies(e -> assertThat(e).hasMessageStartingWith("Board entry not found")).verify();
        StepVerifier.create(service.bidTransport(new RespondToAnnouncementCommand(TENANT, announcementId, CARRIER, Instant.now(), "n")))
                .expectErrorSatisfies(e -> assertThat(e).hasMessageStartingWith("Board entry not found")).verify();
        verify(announcements, never()).respondToAnnouncement(any());

        // Lifting the sanction gives everything back: nothing was deleted.
        holds.release(OWNER).block();
        assertThat(service.get(TENANT, CARRIER, mine.getId()).block().getId()).isEqualTo(mine.getId());
        assertThat(service.offerOnStorage(TENANT, mine.getId(), CARRIER, BigDecimal.TEN, null).block().amount()).isEqualByComparingTo("10");
    }
}
