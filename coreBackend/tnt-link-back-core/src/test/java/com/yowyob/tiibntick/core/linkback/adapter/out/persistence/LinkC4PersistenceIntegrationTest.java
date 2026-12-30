package com.yowyob.tiibntick.core.linkback.adapter.out.persistence;

import com.yowyob.tiibntick.core.geo.domain.model.GeoPoint;
import com.yowyob.tiibntick.core.linkback.adapter.out.persistence.repository.NetworkAlertR2dbcRepository;
import com.yowyob.tiibntick.core.linkback.adapter.out.persistence.repository.NetworkNodeR2dbcRepository;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardAllocation;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListing;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListingKind;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardListingStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.BoardOffer;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoProposal;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoProposalStatus;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoRuleType;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoZone;
import com.yowyob.tiibntick.core.linkback.domain.model.DaoZoneRule;
import com.yowyob.tiibntick.core.linkback.domain.model.RuleEnforcement;
import io.r2dbc.postgresql.PostgresqlConnectionConfiguration;
import io.r2dbc.postgresql.PostgresqlConnectionFactory;
import io.r2dbc.spi.ConnectionFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import reactor.core.publisher.Flux;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.data.r2dbc.repository.config.EnableR2dbcRepositories;
import org.springframework.r2dbc.core.DatabaseClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The Link network projection against a real PostgreSQL + PostGIS, with the module's own
 * migration files (not a hand-written table): what the code writes is what the schema accepts.
 */
@Testcontainers
@Tag("integration")
class LinkC4PersistenceIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("tnt_link_c4").withUsername("tnt_test").withPassword("tnt_test_secret");

    private static final UUID TENANT = UUID.randomUUID();
    private static DaoZonePersistenceAdapter zoneAdapter;
    private static DaoProposalPersistenceAdapter proposalAdapter;
    private static DaoVotePersistenceAdapter voteAdapter;
    private static DaoRulePersistenceAdapter ruleAdapter;
    private static NotificationReadPersistenceAdapter readAdapter;
    private static BoardListingPersistenceAdapter boardAdapter;
    private static DatabaseClient db;

    @Configuration
    @EnableR2dbcRepositories(basePackageClasses = NetworkNodeR2dbcRepository.class)
    static class Config {
        @Bean R2dbcEntityTemplate r2dbcEntityTemplate(ConnectionFactory cf) { return new R2dbcEntityTemplate(cf); }
    }

    @BeforeAll
    static void setUp() throws Exception {
        ConnectionFactory cf = new PostgresqlConnectionFactory(PostgresqlConnectionConfiguration.builder()
                .host(POSTGRES.getHost()).port(POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT))
                .database(POSTGRES.getDatabaseName()).username(POSTGRES.getUsername()).password(POSTGRES.getPassword())
                .build());
        db = DatabaseClient.create(cf);
        for (String file : List.of("001-create-tnt-link-schema", "002-create-network-alerts", "003-create-network-nodes", "004-create-dao-zones", "005-create-leaderboard-index", "006-extend-network-nodes",
                "007-add-spatial-gist-indexes", "008-network-nodes-projection", "009-link-privacy-moderation-expiry", "015-link-node-kernel-context", "016-link-node-hidden-by-standing", "017-link-person-standing-hold", "010-link-dao-rules-and-read-receipts", "011-link-board-listings")) {
            String sql = new String(new ClassPathResource("db/changelog/" + file + ".sql").getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8);
            for (String statement : sql.lines().filter(l -> !l.trim().startsWith("--")).reduce("", (a, b) -> a + b + "\n")
                    .split(";\\s*\\n")) {
                if (!statement.isBlank()) {
                    db.sql(statement).then().block();
                }
            }
        }
        AnnotationConfigApplicationContext ctx = new AnnotationConfigApplicationContext();
        ctx.registerBean("connectionFactory", ConnectionFactory.class, () -> cf);
        ctx.register(Config.class);
        ctx.refresh();
        zoneAdapter = new DaoZonePersistenceAdapter(ctx.getBean(com.yowyob.tiibntick.core.linkback.adapter.out.persistence.repository.DaoZoneR2dbcRepository.class));
        proposalAdapter = new DaoProposalPersistenceAdapter(ctx.getBean(com.yowyob.tiibntick.core.linkback.adapter.out.persistence.repository.DaoProposalR2dbcRepository.class));
        voteAdapter = new DaoVotePersistenceAdapter(ctx.getBean(com.yowyob.tiibntick.core.linkback.adapter.out.persistence.repository.DaoProposalVoteR2dbcRepository.class));
        ruleAdapter = new DaoRulePersistenceAdapter(db);
        readAdapter = new NotificationReadPersistenceAdapter(db);
        boardAdapter = new BoardListingPersistenceAdapter(db);
    }
    @Test
    @DisplayName("a proposal keeps its rule through a round trip; only open proposals past their deadline are due")
    void proposalRuleAndDue() {
        DaoZone zone = zoneAdapter.save(DaoZone.create(TENANT, "Bastos", "d", GeoPoint.of(3.85, 11.5), 3, UUID.randomUUID())).block();
        DaoProposal withRule = proposalAdapter.save(DaoProposal.propose(zone.getId(), TENANT, "Light only", "d", UUID.randomUUID(),
                Instant.now().plus(Duration.ofDays(1)), DaoRuleType.MAX_WEIGHT_KG, "12.0")).block();
        DaoProposal plain = proposalAdapter.save(DaoProposal.propose(zone.getId(), TENANT, "Chat", "d", UUID.randomUUID(),
                Instant.now().plus(Duration.ofDays(1)))).block();
        DaoProposal read = proposalAdapter.findById(TENANT, withRule.getId()).block();
        assertThat(read.getRuleType()).isEqualTo(DaoRuleType.MAX_WEIGHT_KG);
        assertThat(read.getRuleValue()).isEqualTo("12");
        assertThat(proposalAdapter.findById(TENANT, plain.getId()).block().hasRule()).isFalse();

        Instant later = Instant.now().plus(Duration.ofDays(2));
        assertThat(proposalAdapter.findDueForClosing(Instant.now()).filter(p -> p.getZoneId().equals(zone.getId())).collectList().block()).isEmpty();
        var due = proposalAdapter.findDueForClosing(later).filter(p -> p.getZoneId().equals(zone.getId())).collectList().block();
        assertThat(due).hasSize(2);
        // closing twice in a row (second update of the same row) works, and a closed vote is no longer due
        read.vote(true);
        read.closeBy(false, later);
        proposalAdapter.save(read).block();
        assertThat(proposalAdapter.findById(TENANT, withRule.getId()).block().getStatus()).isEqualTo(DaoProposalStatus.APPROVED);
        assertThat(proposalAdapter.findDueForClosing(later).filter(p -> p.getZoneId().equals(zone.getId())).collectList().block()).hasSize(1);
    }

    @Test
    @DisplayName("LMA-018: concurrent votes are all counted from the register, a member counts once, and the tally of a closed vote is frozen")
    void concurrentVotesAreAllCounted() {
        DaoZone zone = zoneAdapter.save(DaoZone.create(TENANT, "Vote", "d", GeoPoint.of(3.85, 11.5), 3, UUID.randomUUID())).block();
        DaoProposal p = proposalAdapter.save(DaoProposal.propose(zone.getId(), TENANT, "Vote", "d", UUID.randomUUID(),
                Instant.now().plus(Duration.ofDays(1)))).block();
        java.util.List<UUID> voters = java.util.stream.IntStream.range(0, 12).mapToObj(i -> UUID.randomUUID()).toList();
        Flux.fromIterable(voters).flatMap(v -> voteAdapter.recordVote(p.getId(), v, voters.indexOf(v) % 3 != 0), 12).blockLast();
        // the same member again hits the unique key
        assertThat(org.assertj.core.api.Assertions.catchThrowable(() -> voteAdapter.recordVote(p.getId(), voters.get(0), true).block()))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);

        proposalAdapter.refreshTally(p.getId()).block();
        DaoProposal tallied = proposalAdapter.findById(TENANT, p.getId()).block();
        assertThat(tallied.getVotesFor()).isEqualTo(8);
        assertThat(tallied.getVotesAgainst()).isEqualTo(4);

        tallied.closeBy(true, Instant.now());
        proposalAdapter.save(tallied).block();
        voteAdapter.recordVote(p.getId(), UUID.randomUUID(), false).block();
        proposalAdapter.refreshTally(p.getId()).block();
        assertThat(proposalAdapter.findById(TENANT, p.getId()).block().getVotesAgainst()).isEqualTo(4);
    }

    @Test
    @DisplayName("an approved rule is kept once, listed, lifted; enforcement starts at WARN, can be changed, and unknown zones say so")
    void rulesAndEnforcement() {
        DaoZone zone = zoneAdapter.save(DaoZone.create(TENANT, "Mvog-Ada", "d", GeoPoint.of(3.84, 11.51), 2, UUID.randomUUID())).block();
        DaoProposal p = proposalAdapter.save(DaoProposal.propose(zone.getId(), TENANT, "Hours", "d", UUID.randomUUID(),
                Instant.now().plus(Duration.ofDays(1)), DaoRuleType.ALLOWED_HOURS, "06:00-20:00")).block();
        DaoZoneRule rule = DaoZoneRule.fromApproved(p);
        ruleAdapter.save(rule).block();
        ruleAdapter.save(DaoZoneRule.fromApproved(p)).block(); // the same proposal twice: still one rule

        var listed = ruleAdapter.findByZone(TENANT, zone.getId(), true).collectList().block();
        assertThat(listed).hasSize(1);
        assertThat(listed.get(0).type()).isEqualTo(DaoRuleType.ALLOWED_HOURS);
        assertThat(listed.get(0).value()).isEqualTo("06:00-20:00");
        assertThat(ruleAdapter.findByZone(UUID.randomUUID(), zone.getId(), true).collectList().block()).isEmpty();

        assertThat(ruleAdapter.enforcementOf(TENANT, zone.getId()).block()).isEqualTo(RuleEnforcement.WARN);
        assertThat(ruleAdapter.setEnforcement(TENANT, zone.getId(), RuleEnforcement.ENFORCE).block()).isTrue();
        assertThat(ruleAdapter.enforcementOf(TENANT, zone.getId()).block()).isEqualTo(RuleEnforcement.ENFORCE);
        assertThat(ruleAdapter.setEnforcement(TENANT, UUID.randomUUID(), RuleEnforcement.ENFORCE).block()).isFalse();
        // another tenant cannot change it
        assertThat(ruleAdapter.setEnforcement(UUID.randomUUID(), zone.getId(), RuleEnforcement.WARN).block()).isFalse();

        assertThat(ruleAdapter.deactivate(UUID.randomUUID(), rule.id()).block()).isFalse();
        assertThat(ruleAdapter.deactivate(TENANT, rule.id()).block()).isTrue();
        assertThat(ruleAdapter.deactivate(TENANT, rule.id()).block()).isFalse();
        assertThat(ruleAdapter.findByZone(TENANT, zone.getId(), true).collectList().block()).isEmpty();
        assertThat(ruleAdapter.findByZone(TENANT, zone.getId(), false).collectList().block()).hasSize(1);
    }

    @Test
    @DisplayName("read receipts are per person, keep the first reading time, and are not shared between people")
    void readReceipts() {
        Instant t1 = Instant.parse("2026-12-24T10:00:00Z");
        assertThat(readAdapter.markRead("t", "alice", List.of("n1", "n2"), t1).block()).isEqualTo(2);
        assertThat(readAdapter.markRead("t", "alice", List.of("n2", "n3"), t1.plusSeconds(60)).block()).isEqualTo(1);
        var seen = readAdapter.readAt("alice", List.of("n1", "n2", "n3", "n4")).block();
        assertThat(seen).containsOnlyKeys("n1", "n2", "n3");
        assertThat(seen.get("n2")).isEqualTo(t1);
        assertThat(readAdapter.readAt("bob", List.of("n1", "n2")).block()).isEmpty();
        assertThat(readAdapter.readAt("alice", List.of()).block()).isEmpty();
    }

    private static BoardListing storage(UUID owner, GeoPoint place, double radius, Duration life, Instant now) {
        return BoardListing.publish(TENANT, owner, BoardListingKind.STORAGE, null, "Garage", null, new BigDecimal("1500.50"),
                "XAF", BoardAllocation.FIRST_COME, place, radius, life, 7, now);
    }

    @Test
    @DisplayName("a board entry round-trips (null announcement and description included) and can be updated")
    void listingRoundTrip() {
        UUID owner = UUID.randomUUID();
        BoardListing storage = boardAdapter.save(storage(owner, GeoPoint.of(3.85, 11.50), 5, Duration.ofHours(2), Instant.now())).block();
        BoardListing read = boardAdapter.findById(TENANT, storage.getId()).block();
        assertThat(read.getKind()).isEqualTo(BoardListingKind.STORAGE);
        assertThat(read.getAnnouncementId()).isNull();
        assertThat(read.getDescription()).isNull();
        assertThat(read.getPriceAmount()).isEqualByComparingTo("1500.50");
        assertThat(read.getStorageDays()).isEqualTo(7);
        assertThat(read.getCenter()).isEqualTo(GeoPoint.of(3.85, 11.50));
        assertThat(boardAdapter.findById(UUID.randomUUID(), storage.getId()).block()).isNull();

        UUID announcement = UUID.randomUUID();
        BoardListing transport = boardAdapter.save(BoardListing.publish(TENANT, owner, BoardListingKind.TRANSPORT, announcement,
                "Colis", "fragile", BigDecimal.TEN, "XAF", BoardAllocation.AUCTION, GeoPoint.of(3.85, 11.50), null, null, null, Instant.now())).block();
        assertThat(boardAdapter.findByAnnouncementId(TENANT, announcement).block().getId()).isEqualTo(transport.getId());
        assertThat(boardAdapter.findByAnnouncementId(TENANT, UUID.randomUUID()).block()).isNull();

        read.cancelBy(owner, Instant.now());
        boardAdapter.save(read).block();
        assertThat(boardAdapter.findById(TENANT, storage.getId()).block().getStatus()).isEqualTo(BoardListingStatus.CANCELLED);
        assertThat(boardAdapter.findMine(TENANT, owner, 10).collectList().block()).hasSize(2);
    }

    @Test
    @DisplayName("nearby keeps open, unexpired entries whose own radius covers the point, of the kinds asked for, nearest first")
    void nearbyUsesRadiusAndKinds() {
        UUID tenant = TENANT;
        Instant now = Instant.now();
        GeoPoint me = GeoPoint.of(3.8600, 11.5000);
        BoardListing close = boardAdapter.save(BoardListing.publish(tenant, UUID.randomUUID(), BoardListingKind.STORAGE, null, "Close", null,
                BigDecimal.TEN, "XAF", null, GeoPoint.of(3.8610, 11.5000), 2.0, Duration.ofHours(1), 3, now)).block();       // 0.1 km, radius 2
        BoardListing mid = boardAdapter.save(BoardListing.publish(tenant, UUID.randomUUID(), BoardListingKind.STORAGE, null, "Mid", null,
                BigDecimal.TEN, "XAF", null, GeoPoint.of(3.9000, 11.5000), 10.0, Duration.ofHours(1), 3, now)).block();      // 4.4 km, radius 10
        boardAdapter.save(BoardListing.publish(tenant, UUID.randomUUID(), BoardListingKind.STORAGE, null, "Short radius", null,
                BigDecimal.TEN, "XAF", null, GeoPoint.of(3.9000, 11.5000), 1.0, Duration.ofHours(1), 3, now)).block();       // 4.4 km, radius 1: not for me
        BoardListing taken = boardAdapter.save(storage(UUID.randomUUID(), GeoPoint.of(3.8605, 11.5000), 5, Duration.ofHours(1), now)).block();
        assertThat(boardAdapter.claim(tenant, taken.getId(), UUID.randomUUID(), now).block()).isTrue();
        boardAdapter.save(BoardListing.publish(tenant, UUID.randomUUID(), BoardListingKind.STORAGE, null, "Expired", null,
                BigDecimal.TEN, "XAF", null, GeoPoint.of(3.8605, 11.5000), 5.0, Duration.ofMinutes(15), 3, now.minus(Duration.ofHours(2)))).block();
        boardAdapter.save(BoardListing.publish(UUID.randomUUID(), UUID.randomUUID(), BoardListingKind.STORAGE, null, "Other tenant", null,
                BigDecimal.TEN, "XAF", null, GeoPoint.of(3.8605, 11.5000), 5.0, Duration.ofHours(1), 3, now)).block();

        var found = boardAdapter.findNearby(tenant, me.latitude(), me.longitude(), List.of(BoardListingKind.STORAGE), now, 50)
                .map(BoardListing::getTitle).collectList().block();
        assertThat(found).containsSubsequence("Close", "Mid").doesNotContain("Short radius", "Expired", "Other tenant");
        assertThat(boardAdapter.findNearby(tenant, me.latitude(), me.longitude(), List.of(BoardListingKind.TRANSPORT), now, 50)
                .filter(l -> l.getId().equals(close.getId()) || l.getId().equals(mid.getId())).collectList().block()).isEmpty();
        assertThat(boardAdapter.findNearby(tenant, me.latitude(), me.longitude(), List.of(BoardListingKind.STORAGE), now, 1)
                .collectList().block()).hasSize(1);
    }

    @Test
    @DisplayName("several simultaneous claims: the database lets exactly one through; an expired entry cannot be claimed")
    void claimIsAtomic() {
        Instant now = Instant.now();
        BoardListing l = boardAdapter.save(storage(UUID.randomUUID(), GeoPoint.of(3.85, 11.50), 5, Duration.ofHours(1), now)).block();
        List<Boolean> results = reactor.core.publisher.Flux.range(0, 10)
                .flatMap(i -> boardAdapter.claim(TENANT, l.getId(), UUID.randomUUID(), now).subscribeOn(reactor.core.scheduler.Schedulers.parallel()), 10)
                .collectList().block();
        assertThat(results.stream().filter(b -> b).count()).isEqualTo(1);
        BoardListing after = boardAdapter.findById(TENANT, l.getId()).block();
        assertThat(after.getStatus()).isEqualTo(BoardListingStatus.ASSIGNED);
        assertThat(after.getTakerId()).isNotNull();

        BoardListing old = boardAdapter.save(storage(UUID.randomUUID(), GeoPoint.of(3.85, 11.50), 5, Duration.ofMinutes(15), now.minus(Duration.ofHours(2)))).block();
        assertThat(boardAdapter.claim(TENANT, old.getId(), UUID.randomUUID(), now).block()).isFalse();
        assertThat(boardAdapter.findDueForExpiry(now).map(BoardListing::getId).collectList().block()).contains(old.getId()).doesNotContain(l.getId());
    }

    @Test
    @DisplayName("one offer per person and entry: a second replaces the first; offers come cheapest first")
    void offers() {
        BoardListing l = boardAdapter.save(storage(UUID.randomUUID(), GeoPoint.of(3.85, 11.50), 5, Duration.ofHours(1), Instant.now())).block();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        boardAdapter.saveOffer(new BoardOffer(UUID.randomUUID(), l.getId(), TENANT, a, new BigDecimal("1200"), "first", Instant.now())).block();
        boardAdapter.saveOffer(new BoardOffer(UUID.randomUUID(), l.getId(), TENANT, b, new BigDecimal("1100"), null, Instant.now())).block();
        boardAdapter.saveOffer(new BoardOffer(UUID.randomUUID(), l.getId(), TENANT, a, new BigDecimal("900"), "better", Instant.now())).block();
        var offers = boardAdapter.findOffers(TENANT, l.getId()).collectList().block();
        assertThat(offers).hasSize(2);
        assertThat(offers.get(0).offererId()).isEqualTo(a);
        assertThat(offers.get(0).amount()).isEqualByComparingTo("900");
        assertThat(offers.get(0).note()).isEqualTo("better");
        assertThat(offers.get(1).note()).isNull();
        assertThat(boardAdapter.countOffers(l.getId()).block()).isEqualTo(2);
    }
}
