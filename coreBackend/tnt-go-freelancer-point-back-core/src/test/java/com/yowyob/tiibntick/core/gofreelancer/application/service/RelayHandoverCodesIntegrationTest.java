package com.yowyob.tiibntick.core.gofreelancer.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.yowyob.tiibntick.core.auth.domain.model.HandoverCodeRules;
import com.yowyob.tiibntick.core.delivery.domain.model.enums.DeliveryStatus;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.R2dbcHandoverAttemptJournal;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.R2dbcHandoverAttemptStore;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IHandoverAttemptJournal;
import com.yowyob.tiibntick.core.gofreelancer.adapter.out.persistence.R2dbcRelayStepCodeStore;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.DeliveryRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryLifecyclePort;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.IDeliveryNeedRepository;
import com.yowyob.tiibntick.core.gofreelancer.application.port.out.RelayDepositRepository;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.HandoverCodeBlockedException;
import com.yowyob.tiibntick.core.gofreelancer.domain.exception.InvalidHandoverCodeException;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.Delivery;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.DeliveryNeed;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.GofpRelayPoint;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.HandoverStep;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayDeposit;
import com.yowyob.tiibntick.core.gofreelancer.domain.model.RelayStepCode;
import io.r2dbc.spi.ConnectionFactories;
import io.r2dbc.spi.ConnectionFactory;
import io.r2dbc.spi.ConnectionFactoryOptions;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.r2dbc.core.DatabaseClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The relay handover codes of D-269 on a real Postgres built from the module's changelog: the counter's deposit and exit
 * codes, the wrong-code counters (5 in a row block, alert at 10, a right code ends the series), and the rules for who
 * may read which code. Collaborators outside the module (delivery core, repositories of other tables) are doubles.
 */
@Testcontainers
@Tag("integration")
@DisplayName("Relay handover codes — counter codes, attempts, block and alert")
class RelayHandoverCodesIntegrationTest {

    private static final Duration WAIT = Duration.ofSeconds(20);
    private static final UUID TENANT = UUID.randomUUID();

    @Container
    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("tnt_gofp_handover_test").withUsername("tnt_test").withPassword("tnt_test_secret");

    static DatabaseClient db;
    static R2dbcHandoverAttemptStore attempts;
    static R2dbcRelayStepCodeStore stepCodes;
    static R2dbcHandoverAttemptJournal journal;
    final OtpService otp = new OtpService();
    final HandoverCodeCipher cipher = new HandoverCodeCipher("integration-test-secret");

    @BeforeAll
    static void schema() throws Exception {
        try (Connection c = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement st = c.createStatement()) {
            st.execute(Files.readString(Path.of("src/main/resources/db/changelog/20261224_create_relay_step_codes_and_attempts.sql")));
            st.execute(Files.readString(Path.of("src/main/resources/db/changelog/20261225_la1s_handover_attempt_journal.sql")));
        }
        ConnectionFactory cf = ConnectionFactories.get(ConnectionFactoryOptions.builder()
                .option(ConnectionFactoryOptions.DRIVER, "postgresql")
                .option(ConnectionFactoryOptions.HOST, POSTGRES.getHost())
                .option(ConnectionFactoryOptions.PORT, POSTGRES.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT))
                .option(ConnectionFactoryOptions.USER, POSTGRES.getUsername())
                .option(ConnectionFactoryOptions.PASSWORD, POSTGRES.getPassword())
                .option(ConnectionFactoryOptions.DATABASE, POSTGRES.getDatabaseName()).build());
        db = DatabaseClient.create(cf);
        attempts = new R2dbcHandoverAttemptStore(db);
        stepCodes = new R2dbcRelayStepCodeStore(db);
        journal = new R2dbcHandoverAttemptJournal(db);
    }

    private HandoverCodeVerifier verifier(HandoverCodeRules rules) {
        var v = new HandoverCodeVerifier(attempts, otp);
        v.setPolicy(t -> Mono.just(rules));
        v.setJournal(journal);
        return v;
    }

    // ── wrong-code counters ─────────────────────────────────────────────

    @Test
    @DisplayName("five wrong codes in a row block the step, and the right code is refused while it lasts")
    void fiveWrongCodesBlock() {
        var v = verifier(HandoverCodeRules.defaults());
        UUID delivery = UUID.randomUUID();
        String hash = otp.hashOtp("123456");

        for (int i = 1; i <= 5; i++) {
            assertThat(v.verify(TENANT, delivery, HandoverStep.PICKUP, "00000" + i, hash).block(WAIT)).isFalse();
        }

        assertThatThrownBy(() -> v.verify(TENANT, delivery, HandoverStep.PICKUP, "123456", hash).block(WAIT))
                .isInstanceOf(HandoverCodeBlockedException.class)
                .satisfies(e -> {
                    assertThat(((HandoverCodeBlockedException) e).getCode()).isEqualTo("HANDOVER_CODE_BLOCKED");
                    assertThat(((HandoverCodeBlockedException) e).getRetryAfterSeconds()).isBetween(1L, 15 * 60L);
                });
        // another step of the same delivery, and another delivery, are not blocked
        assertThat(v.verify(TENANT, delivery, HandoverStep.DELIVERY, "123456", hash).block(WAIT)).isTrue();
        assertThat(v.verify(TENANT, UUID.randomUUID(), HandoverStep.PICKUP, "123456", hash).block(WAIT)).isTrue();
    }

    @Test
    @DisplayName("a right code ends the series: four wrong, one right, four wrong again does not block")
    void aRightCodeEndsTheSeries() {
        var v = verifier(HandoverCodeRules.defaults());
        UUID delivery = UUID.randomUUID();
        String hash = otp.hashOtp("654321");

        for (int i = 0; i < 4; i++) v.verify(TENANT, delivery, HandoverStep.RELAY_RETRIEVAL, "111111", hash).block(WAIT);
        assertThat(v.verify(TENANT, delivery, HandoverStep.RELAY_RETRIEVAL, "654321", hash).block(WAIT)).isTrue();
        for (int i = 0; i < 4; i++) {
            assertThat(v.verify(TENANT, delivery, HandoverStep.RELAY_RETRIEVAL, "111111", hash).block(WAIT)).isFalse();
        }

        assertThat(v.verify(TENANT, delivery, HandoverStep.RELAY_RETRIEVAL, "654321", hash).block(WAIT)).isTrue();
    }

    @Test
    @DisplayName("the administrator's limits apply: 3 attempts, and a block that ran out starts a new series")
    void theAdministratorsLimitsApply() throws Exception {
        var v = verifier(new HandoverCodeRules(3, 0, 50));      // 3 wrong codes, a block of 0 minutes: over at once
        UUID delivery = UUID.randomUUID();
        String hash = otp.hashOtp("222222");

        for (int i = 0; i < 3; i++) v.verify(TENANT, delivery, HandoverStep.RELAY_DEPOSIT, "000000", hash).block(WAIT);
        Thread.sleep(50);

        // the block has run out: the right code goes through and a wrong one starts again at 1
        assertThat(v.verify(TENANT, delivery, HandoverStep.RELAY_DEPOSIT, "222222", hash).block(WAIT)).isTrue();
        assertThat(attempts.recordFailure(delivery, HandoverStep.RELAY_DEPOSIT, 3, Duration.ofMinutes(0), 50).block(WAIT).failures())
                .isEqualTo(1);
    }

    @Test
    @DisplayName("the alert is raised once, at ten wrong codes in all, and listed for the administrator without any code")
    void theAlertIsRaisedOnceAtTen() throws Exception {
        UUID delivery = UUID.randomUUID();
        var raised = new AtomicInteger();
        for (int i = 1; i <= 12; i++) {
            var f = attempts.recordFailure(delivery, HandoverStep.RELAY_EXIT, 100, Duration.ofMinutes(15), 10).block(WAIT);
            if (f.alertRaised()) {
                raised.incrementAndGet();
                assertThat(i).isEqualTo(10);
            }
            assertThat(f.cumulative()).isEqualTo(i);
        }

        assertThat(raised.get()).isEqualTo(1);
        var listed = attempts.alerted(200).filter(a -> a.deliveryId().equals(delivery)).collectList().block(WAIT);
        assertThat(listed).hasSize(1);
        assertThat(listed.get(0).step()).isEqualTo(HandoverStep.RELAY_EXIT);
        assertThat(listed.get(0).cumulative()).isEqualTo(12);
        assertThat(listed.get(0).alertedAt()).isNotNull();
        // nothing that looks like a code is stored: the table has counters only
        var columns = db.sql("SELECT column_name FROM information_schema.columns WHERE table_name = 'gofp_handover_attempts'")
                .map((r, m) -> r.get("column_name", String.class)).all().collectList().block(WAIT);
        assertThat(columns).doesNotContain("code", "code_hash", "typed_code");
    }

    @Test
    @DisplayName("simultaneous wrong codes are all counted, so the block cannot be skipped by going fast")
    void simultaneousWrongCodesAreAllCounted() {
        var v = verifier(new HandoverCodeRules(10, 15, 100));
        UUID delivery = UUID.randomUUID();
        String hash = otp.hashOtp("333333");

        Flux.range(0, 8).flatMap(i -> v.verify(TENANT, delivery, HandoverStep.DELIVERY, "00000" + i, hash)).blockLast(WAIT);

        assertThat(attempts.recordFailure(delivery, HandoverStep.DELIVERY, 10, Duration.ofMinutes(15), 100).block(WAIT).cumulative())
                .isEqualTo(9);
    }

    @Test
    @DisplayName("the administrator unblocks a step: the series restarts, the total stays, an unknown step is reported")
    void theAdministratorUnblocks() {
        var v = verifier(HandoverCodeRules.defaults());
        UUID delivery = UUID.randomUUID();
        String hash = otp.hashOtp("123456");
        for (int i = 0; i < 5; i++) v.verify(TENANT, delivery, HandoverStep.PICKUP, "00000" + i, hash).block(WAIT);
        assertThat(attempts.blockedUntil(delivery, HandoverStep.PICKUP).block(WAIT)).isNotNull();

        assertThat(attempts.unblock(delivery, HandoverStep.PICKUP).block(WAIT)).isTrue();

        assertThat(attempts.blockedUntil(delivery, HandoverStep.PICKUP).block(WAIT)).isNull();
        assertThat(v.verify(TENANT, delivery, HandoverStep.PICKUP, "123456", hash).block(WAIT)).isTrue();
        assertThat(attempts.recordFailure(delivery, HandoverStep.PICKUP, 100, Duration.ofMinutes(15), 100).block(WAIT).cumulative()).isEqualTo(6);
        assertThat(attempts.unblock(UUID.randomUUID(), HandoverStep.PICKUP).block(WAIT)).isFalse();
    }

    @Test
    @DisplayName("a missing code is not a guess: nothing is counted")
    void aMissingCodeCountsNothing() {
        var v = verifier(HandoverCodeRules.defaults());
        UUID delivery = UUID.randomUUID();

        for (int i = 0; i < 8; i++) {
            assertThat(v.verify(TENANT, delivery, HandoverStep.PICKUP, i % 2 == 0 ? null : " ", otp.hashOtp("123456")).block(WAIT)).isFalse();
        }

        assertThat(attempts.blockedUntil(delivery, HandoverStep.PICKUP).block(WAIT)).isNull();
    }

    // ── counter codes ───────────────────────────────────────────────────

    private record Fixture(RelayStepCodeService service, GofpRelayPoint relay, Delivery delivery, UUID packetId,
                           IDeliveryLifecyclePort lifecycle, RelayDepositRepository deposits) { }

    private Fixture fixture(String status, boolean atDestination, boolean targetsThisRelay, boolean parcelHeldHere) {
        UUID hub = UUID.randomUUID();
        GofpRelayPoint relay = new GofpRelayPoint();
        relay.setId(UUID.randomUUID());
        relay.setCoreRelayPointId(hub);
        UUID need = UUID.randomUUID();
        Delivery delivery = new Delivery();
        delivery.setId(UUID.randomUUID());
        delivery.setDeliveryNeedId(need);

        DeliveryRepository deliveries = mock(DeliveryRepository.class);
        when(deliveries.findByDeliveryNeedId(need)).thenReturn(Mono.just(delivery));
        IDeliveryNeedRepository needs = mock(IDeliveryNeedRepository.class);
        DeliveryNeed n = new DeliveryNeed();
        n.setId(need);
        n.setTargetRelayPointId(targetsThisRelay ? relay.getId() : UUID.randomUUID());
        when(needs.findById(need)).thenReturn(Mono.just(n));
        IDeliveryLifecyclePort lifecycle = mock(IDeliveryLifecyclePort.class);
        when(lifecycle.findStateAnyTenant(delivery.getId())).thenReturn(Mono.just(new IDeliveryLifecyclePort.CoreDeliveryState(
                delivery.getId(), status, "TRK-1", UUID.randomUUID(), null, null, null, null, null, null, null, null,
                null, null, null, null, null, atDestination)));
        RelayDepositRepository deposits = mock(RelayDepositRepository.class);
        RelayDeposit held = new RelayDeposit();
        held.setPacketId(need);
        held.setRelayPointId(hub);
        when(deposits.findByRelayPointId(hub)).thenReturn(parcelHeldHere ? Flux.just(held) : Flux.empty());

        var service = new RelayStepCodeService(deliveries, needs, lifecycle, deposits, stepCodes, otp, cipher, verifier(HandoverCodeRules.defaults()));
        return new Fixture(service, relay, delivery, need, lifecycle, deposits);
    }

    @Test
    @DisplayName("the counter of the chosen relay reads a deposit code for a parcel on its way; the same code every time")
    void theCounterReadsTheDepositCode() {
        var f = fixture(DeliveryStatus.IN_TRANSIT.name(), true, true, false);

        var first = f.service().read(f.relay(), f.packetId()).block(WAIT);
        var again = f.service().read(f.relay(), f.packetId()).block(WAIT);

        assertThat(first.depositCode()).matches("\\d{6}");
        assertThat(again.depositCode()).isEqualTo(first.depositCode());
        assertThat(first.exitCode()).isNull();
    }

    @Test
    @DisplayName("no deposit code for a relay the sender did not choose, nor for a parcel not yet picked up")
    void noDepositCodeElsewhere() {
        var other = fixture(DeliveryStatus.IN_TRANSIT.name(), true, false, false);
        assertThat(other.service().read(other.relay(), other.packetId()).block(WAIT).depositCode()).isNull();
        var early = fixture(DeliveryStatus.ASSIGNED.name(), true, true, false);
        assertThat(early.service().read(early.relay(), early.packetId()).block(WAIT).depositCode()).isNull();
    }

    @Test
    @DisplayName("the exit code exists only for a parcel held at a relay on the way, never at its destination")
    void theExitCodeIsForIntermediateRelays() {
        var onTheWay = fixture(DeliveryStatus.AT_RELAY_HUB.name(), false, false, true);
        var atDestination = fixture(DeliveryStatus.AT_RELAY_HUB.name(), true, true, true);
        var notHere = fixture(DeliveryStatus.AT_RELAY_HUB.name(), false, false, false);

        assertThat(onTheWay.service().read(onTheWay.relay(), onTheWay.packetId()).block(WAIT).exitCode()).matches("\\d{6}");
        assertThat(atDestination.service().read(atDestination.relay(), atDestination.packetId()).block(WAIT).exitCode()).isNull();
        assertThat(notHere.service().read(notHere.relay(), notHere.packetId()).block(WAIT).exitCode()).isNull();
    }

    @Test
    @DisplayName("the courier's deposit code is checked against the counter's: missing, wrong (counted), wrong relay, right")
    void theCouriersDepositCodeIsChecked() {
        var f = fixture(DeliveryStatus.IN_TRANSIT.name(), true, true, false);
        UUID hub = f.relay().getCoreRelayPointId();
        String code = f.service().read(f.relay(), f.packetId()).block(WAIT).depositCode();
        UUID delivery = f.delivery().getId();

        assertThatThrownBy(() -> f.service().requireDepositCode(TENANT, delivery, hub, null).block(WAIT))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("code de dépôt");
        String wrong = code.equals("000000") ? "000001" : "000000";
        assertThatThrownBy(() -> f.service().requireDepositCode(TENANT, delivery, hub, wrong).block(WAIT))
                .isInstanceOf(InvalidHandoverCodeException.class);
        assertThatThrownBy(() -> f.service().requireDepositCode(TENANT, delivery, UUID.randomUUID(), code).block(WAIT))
                .as("the code of another relay point is not this one's")
                .isInstanceOf(InvalidHandoverCodeException.class);

        f.service().requireDepositCode(TENANT, delivery, hub, code).block(WAIT);

        var failures = attempts.recordFailure(delivery, HandoverStep.RELAY_DEPOSIT, 100, Duration.ofMinutes(15), 100).block(WAIT);
        assertThat(failures.cumulative()).isEqualTo(3);      // two wrong codes were counted, plus this probe; the missing one was not
    }

    @Test
    @DisplayName("a deposit code that was never issued cannot be guessed into existence: refused and counted")
    void aNeverIssuedCodeIsRefused() {
        var f = fixture(DeliveryStatus.IN_TRANSIT.name(), true, true, false);

        assertThatThrownBy(() -> f.service().requireDepositCode(TENANT, f.delivery().getId(), f.relay().getCoreRelayPointId(), "123456").block(WAIT))
                .isInstanceOf(InvalidHandoverCodeException.class);
    }

    @Test
    @DisplayName("once the step is done the code is closed: not readable again, not accepted, and a new one can be issued later")
    void onceDoneTheCodeIsClosed() {
        var f = fixture(DeliveryStatus.IN_TRANSIT.name(), true, true, false);
        UUID hub = f.relay().getCoreRelayPointId();
        UUID delivery = f.delivery().getId();
        String code = f.service().read(f.relay(), f.packetId()).block(WAIT).depositCode();

        f.service().consume(delivery, RelayStepCode.Kind.DEPOSIT).block(WAIT);

        assertThat(stepCodes.findOpen(delivery, RelayStepCode.Kind.DEPOSIT).block(WAIT)).isNull();
        assertThatThrownBy(() -> f.service().requireDepositCode(TENANT, delivery, hub, code).block(WAIT))
                .isInstanceOf(InvalidHandoverCodeException.class);
        String next = f.service().read(f.relay(), f.packetId()).block(WAIT).depositCode();
        assertThat(next).matches("\\d{6}");
    }

    @Test
    @DisplayName("the stored copy is encrypted and hashed, never the code in clear")
    void theStoredCopyIsNotTheCode() {
        var f = fixture(DeliveryStatus.IN_TRANSIT.name(), true, true, false);
        String code = f.service().read(f.relay(), f.packetId()).block(WAIT).depositCode();

        var row = stepCodes.findOpen(f.delivery().getId(), RelayStepCode.Kind.DEPOSIT).block(WAIT);

        assertThat(row.codeEnc()).doesNotContain(code).startsWith("v1:");
        assertThat(row.codeHash()).doesNotContain(code).startsWith("$2");
        assertThat(otp.verifyOtp(code, row.codeHash())).isTrue();
    }

    @Test
    @DisplayName("two counters of the same relay issuing at the same time end up with the same single code")
    void twoCountersGetTheSameCode() {
        var f = fixture(DeliveryStatus.IN_TRANSIT.name(), true, true, false);

        var codes = Flux.range(0, 6).flatMap(i -> f.service().read(f.relay(), f.packetId())).map(c -> c.depositCode())
                .collectList().block(WAIT);

        assertThat(codes).hasSize(6).containsOnly(codes.get(0));
    }

    // ── read without write (D-351) ──────────────────────────────────────

    private long openCodes(UUID delivery) {
        return db.sql("SELECT count(*) AS n FROM gofp_relay_step_codes WHERE delivery_id = :d")
                .bind("d", delivery).map((r, m) -> r.get("n", Long.class)).one().block(WAIT);
    }

    @Test
    @DisplayName("peek reads without writing: no code is created, and the explicit issuing then creates it once, idempotently")
    void peekNeverWrites() {
        var f = fixture(DeliveryStatus.IN_TRANSIT.name(), true, true, false);
        UUID delivery = f.delivery().getId();

        var before = f.service().peek(f.relay(), f.packetId()).block(WAIT);
        assertThat(before.depositCode()).isNull();
        assertThat(before.issuedNow()).isFalse();
        assertThat(openCodes(delivery)).as("a reading creates nothing").isZero();

        var issued = f.service().read(f.relay(), f.packetId()).block(WAIT);
        assertThat(issued.issuedNow()).isTrue();
        assertThat(issued.depositCode()).matches("\\d{6}");
        assertThat(openCodes(delivery)).isEqualTo(1);

        var again = f.service().read(f.relay(), f.packetId()).block(WAIT);
        assertThat(again.issuedNow()).as("idempotent: the second call creates nothing").isFalse();
        assertThat(again.depositCode()).isEqualTo(issued.depositCode());
        assertThat(f.service().peek(f.relay(), f.packetId()).block(WAIT).depositCode()).isEqualTo(issued.depositCode());
        assertThat(openCodes(delivery)).isEqualTo(1);
    }

    @Test
    @DisplayName("peek by another relay point does not read nor delete the code issued for the first one")
    void peekOfAnotherRelayDeletesNothing() {
        var f = fixture(DeliveryStatus.IN_TRANSIT.name(), true, true, false);
        f.service().read(f.relay(), f.packetId()).block(WAIT);
        GofpRelayPoint other = new GofpRelayPoint();
        other.setId(f.relay().getId());
        other.setCoreRelayPointId(UUID.randomUUID());

        assertThat(f.service().peek(other, f.packetId()).block(WAIT).depositCode()).isNull();

        assertThat(openCodes(f.delivery().getId())).isEqualTo(1);
    }

    // ── attempt journal (D-318) ─────────────────────────────────────────

    private IHandoverAttemptJournal.Query all(UUID delivery) {
        return new IHandoverAttemptJournal.Query(delivery, null, null, null, null, null, 50, 0);
    }

    @Test
    @DisplayName("every check leaves one line: wrong, right, then blocked; the journal never holds a code")
    void everyCheckIsJournaled() {
        var v = verifier(new HandoverCodeRules(2, 15, 100));
        UUID delivery = UUID.randomUUID();
        String hash = otp.hashOtp("123456");

        v.verify(TENANT, delivery, HandoverStep.PICKUP, "999999", hash).block(WAIT);
        v.verify(TENANT, delivery, HandoverStep.PICKUP, "888888", hash).block(WAIT);
        assertThatThrownBy(() -> v.verify(TENANT, delivery, HandoverStep.PICKUP, "123456", hash).block(WAIT))
                .isInstanceOf(HandoverCodeBlockedException.class);
        assertThat(v.verify(TENANT, delivery, HandoverStep.DELIVERY, "123456", hash).block(WAIT)).isTrue();

        var rows = journal.find(all(delivery)).collectList().block(WAIT);
        assertThat(rows).hasSize(4);
        assertThat(rows).extracting(IHandoverAttemptJournal.Entry::outcome).containsExactlyInAnyOrder(
                IHandoverAttemptJournal.Outcome.WRONG_CODE, IHandoverAttemptJournal.Outcome.WRONG_CODE,
                IHandoverAttemptJournal.Outcome.BLOCKED, IHandoverAttemptJournal.Outcome.OK);
        assertThat(rows).allSatisfy(r -> {
            assertThat(r.tenantId()).isEqualTo(TENANT);
            assertThat(r.occurredAt()).isNotNull();
        });
        var onlyPickupBlocked = journal.find(new IHandoverAttemptJournal.Query(delivery, HandoverStep.PICKUP,
                IHandoverAttemptJournal.Outcome.BLOCKED, null, null, null, 50, 0)).collectList().block(WAIT);
        assertThat(onlyPickupBlocked).hasSize(1);
        var columns = db.sql("SELECT column_name FROM information_schema.columns WHERE table_name = 'gofp_handover_attempt_journal'")
                .map((r, m) -> r.get("column_name", String.class)).all().collectList().block(WAIT);
        assertThat(columns).doesNotContain("code", "code_hash", "typed_code", "expected_code");
        var dump = db.sql("SELECT row_to_json(j)::text AS t FROM gofp_handover_attempt_journal j WHERE delivery_id = :d")
                .bind("d", delivery).map((r, m) -> r.get("t", String.class)).all().collectList().block(WAIT);
        assertThat(String.join(" ", dump)).doesNotContain("999999", "888888", "123456");
    }

    @Test
    @DisplayName("the journal is append-only: the database refuses any update or delete of a line")
    void theJournalIsImmutable() {
        UUID delivery = UUID.randomUUID();
        journal.append(delivery, TENANT, HandoverStep.RELAY_DEPOSIT, IHandoverAttemptJournal.Outcome.OK, UUID.randomUUID()).block(WAIT);

        assertThatThrownBy(() -> db.sql("UPDATE gofp_handover_attempt_journal SET outcome = 'WRONG_CODE' WHERE delivery_id = :d")
                .bind("d", delivery).fetch().rowsUpdated().block(WAIT)).hasMessageContaining("append-only");
        assertThatThrownBy(() -> db.sql("DELETE FROM gofp_handover_attempt_journal WHERE delivery_id = :d")
                .bind("d", delivery).fetch().rowsUpdated().block(WAIT)).hasMessageContaining("append-only");
        assertThat(journal.find(all(delivery)).collectList().block(WAIT)).hasSize(1);
    }
}
