package com.yowyob.tiibntick.bootstrap.config;

import com.yowyob.tiibntick.common.kafka.TntEventActor;
import com.yowyob.tiibntick.core.delivery.adapter.out.persistence.ParcelWriter;
import com.yowyob.tiibntick.core.delivery.adapter.out.persistence.repository.R2dbcParcelRepository;
import com.yowyob.tiibntick.core.delivery.domain.model.aggregate.Parcel;
import com.yowyob.tiibntick.core.delivery.domain.model.valueobject.PackageSpecification;
import io.r2dbc.spi.ConnectionFactories;
import io.r2dbc.spi.ConnectionFactory;
import io.r2dbc.spi.ConnectionFactoryOptions;
import io.r2dbc.spi.R2dbcException;
import liquibase.Contexts;
import liquibase.LabelExpression;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.data.r2dbc.repository.support.R2dbcRepositoryFactory;
import org.springframework.dao.PermissionDeniedDataAccessException;
import org.springframework.r2dbc.BadSqlGrammarException;

import java.sql.Connection;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The parcel INSERT of the Go path ({@code ParcelService.registerParcel} → {@code ParcelWriter}), run against the real
 * schema produced by the production master changelog on a real PostGIS server, through the same reactive stack as the
 * application (R2DBC PostgreSQL + Spring Data R2DBC entity template).
 *
 * <p>Context: on the dev Core, creating a parcel answered {@code 500 "executeMany; bad SQL grammar [INSERT INTO
 * "tnt_parcels" (…19 columns…)]"}; the PostgreSQL cause is hidden by Spring's translation and the server logs are not
 * reachable. This test pins what each possible cause looks like (exception type + SQLSTATE + PostgreSQL message), so
 * that the SQLSTATE now reported by the error handler identifies the cause without the logs, and proves that the
 * repair changeset {@code rep-l1-001-parcel-columns} restores a schema whose changelog table claims more than the
 * tables hold.
 */
@Tag("integration")
class ParcelInsertOnMigratedSchemaIntegrationTest {

    private static final String REPAIR_LABEL = "parcel-schema-repair";
    private static final Pattern JDBC_URL = Pattern.compile("jdbc:postgresql://([^:/]+):(\\d+)/([^?]+)");

    private static ConnectionFactory factory(Connection jdbc, String user, String password) throws Exception {
        Matcher m = JDBC_URL.matcher(jdbc.getMetaData().getURL());
        assertThat(m.find()).isTrue();
        return ConnectionFactories.get(ConnectionFactoryOptions.builder()
                .option(ConnectionFactoryOptions.DRIVER, "postgresql")
                .option(ConnectionFactoryOptions.HOST, m.group(1))
                .option(ConnectionFactoryOptions.PORT, Integer.parseInt(m.group(2)))
                .option(ConnectionFactoryOptions.DATABASE, m.group(3))
                .option(ConnectionFactoryOptions.USER, user)
                .option(ConnectionFactoryOptions.PASSWORD, password)
                .build());
    }

    private static ParcelWriter writer(ConnectionFactory factory) {
        R2dbcParcelRepository repository = new R2dbcRepositoryFactory(new R2dbcEntityTemplate(factory))
                .getRepository(R2dbcParcelRepository.class);
        return new ParcelWriter(repository);
    }

    /** The parcel the Go path registers: no tenant, no sender, a designation and a photo. */
    private static Parcel goPathParcel(String designation, String photoUrl) {
        PackageSpecification spec = new PackageSpecification(1.0, 10.0, 10.0, 10.0, false, false, null, designation,
                null);
        Parcel parcel = Parcel.create(spec, null, null, TntEventActor.system());
        parcel.attachPhoto(photoUrl);
        return parcel;
    }

    private static R2dbcException r2dbcCause(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof R2dbcException r) {
                return r;
            }
        }
        return null;
    }

    @Test
    @DisplayName("fresh install: the Go-path parcel is inserted and read back")
    void goPathParcelIsInsertedOnTheFullMasterSchema() throws Exception {
        try (Connection conn = Gdd1MigrationSupport.freshDatabase()) {
            Gdd1MigrationSupport.liquibase(conn).update(new Contexts(), new LabelExpression());
            String[] server = Gdd1MigrationSupport.serverSettings();
            ParcelWriter writer = writer(factory(conn, server[1], server[2]));

            Parcel parcel = goPathParcel("Carton électroménager", "https://files.example/photo.jpg");
            Parcel saved = writer.saveIfPending(parcel).block();

            assertThat(saved).isNotNull();
            assertThat(Gdd1MigrationSupport.count(conn, "SELECT COUNT(*) FROM tnt_parcels WHERE id = '"
                    + parcel.getId() + "'")).isEqualTo(1);
            assertThat(Gdd1MigrationSupport.value(conn, "SELECT status FROM tnt_parcels WHERE id = '"
                    + parcel.getId() + "'")).isEqualTo("CREATED");
        }
    }

    @Test
    @DisplayName("a column recorded as migrated but absent: bad SQL grammar 42703, then the repair changeset fixes it")
    void missingColumnReproducesTheSymptomAndTheRepairFixesIt() throws Exception {
        try (Connection conn = Gdd1MigrationSupport.freshDatabase()) {
            // The database as the previous deployment left it: every changeset but the repair, all recorded.
            Gdd1MigrationSupport.liquibase(conn).update(new Contexts(), new LabelExpression("!" + REPAIR_LABEL));
            conn.setAutoCommit(true);
            // A restored backup / a manual change: the table lost columns while DATABASECHANGELOG still claims them.
            Gdd1MigrationSupport.exec(conn, "ALTER TABLE tnt_parcels DROP COLUMN designation, "
                    + "DROP COLUMN custody_holder_type, DROP COLUMN failed_return_count");
            String[] server = Gdd1MigrationSupport.serverSettings();
            ParcelWriter writer = writer(factory(conn, server[1], server[2]));

            // The symptom, exactly as reported.
            assertThatThrownBy(() -> writer.saveIfPending(goPathParcel("Carton", "https://files.example/p.jpg"))
                    .block())
                    .isInstanceOf(BadSqlGrammarException.class)
                    .hasMessageContaining("executeMany; bad SQL grammar [INSERT INTO \"tnt_parcels\"")
                    .satisfies(e -> {
                        R2dbcException cause = r2dbcCause(e);
                        assertThat(cause).isNotNull();
                        assertThat(cause.getSqlState()).isEqualTo("42703");
                        assertThat(cause.getMessage()).contains("of relation \"tnt_parcels\" does not exist");
                    });

            // Re-running the old changesets changes nothing: Liquibase trusts its own table.
            Gdd1MigrationSupport.liquibase(conn).update(new Contexts(), new LabelExpression("!" + REPAIR_LABEL));
            assertThatThrownBy(() -> writer.saveIfPending(goPathParcel("Carton", "https://files.example/p.jpg"))
                    .block()).isInstanceOf(BadSqlGrammarException.class);

            // The new deployment: the repair changeset runs once, whatever the history says.
            Gdd1MigrationSupport.upgrade(conn);
            Parcel parcel = goPathParcel("Carton", "https://files.example/p.jpg");
            assertThat(writer.saveIfPending(parcel).block()).isNotNull();
            assertThat(Gdd1MigrationSupport.count(conn, "SELECT COUNT(*) FROM tnt_parcels WHERE id = '"
                    + parcel.getId() + "'")).isEqualTo(1);
            // Nothing left to run: the schema is stable again.
            assertThat(Gdd1MigrationSupport.unrun(Gdd1MigrationSupport.liquibase(conn))).isEmpty();
        }
    }

    @Test
    @DisplayName("the repair is a no-op on a healthy database and keeps the rows of a populated table")
    void repairIsHarmlessOnAHealthyPopulatedDatabase() throws Exception {
        try (Connection conn = Gdd1MigrationSupport.freshDatabase()) {
            Gdd1MigrationSupport.liquibase(conn).update(new Contexts(), new LabelExpression("!" + REPAIR_LABEL));
            conn.setAutoCommit(true);
            String[] server = Gdd1MigrationSupport.serverSettings();
            ParcelWriter writer = writer(factory(conn, server[1], server[2]));
            Parcel before = goPathParcel("Avant", "https://files.example/avant.jpg");
            writer.saveIfPending(before).block();

            Gdd1MigrationSupport.upgrade(conn);

            assertThat(Gdd1MigrationSupport.value(conn, "SELECT designation FROM tnt_parcels WHERE id = '"
                    + before.getId() + "'")).isEqualTo("Avant");
            assertThat(Gdd1MigrationSupport.value(conn, "SELECT tracking_code FROM tnt_parcels WHERE id = '"
                    + before.getId() + "'")).isEqualTo(before.getTrackingCode());
        }
    }

    @Test
    @DisplayName("a photo or a signature sent as a data URL overflowed the columns: same 'bad SQL grammar' (22001), fixed")
    void dataUrlPhotoAndSignatureOverflowedTheColumnsBeforeTheRepair() throws Exception {
        try (Connection conn = Gdd1MigrationSupport.freshDatabase()) {
            // The database as the previous deployment left it.
            Gdd1MigrationSupport.liquibase(conn).update(new Contexts(), new LabelExpression("!" + REPAIR_LABEL));
            conn.setAutoCommit(true);
            assertThat(columnType(conn, "tnt_parcels", "photo_url")).isEqualTo("character varying");
            assertThat(columnType(conn, "delivery_needs", "signature_url")).isEqualTo("character varying");
            String[] server = Gdd1MigrationSupport.serverSettings();
            ParcelWriter writer = writer(factory(conn, server[1], server[2]));
            // The compressed JPEG of the Send-a-parcel form (1024 px, quality 0.8) is tens of kilobytes of base64.
            String photo = "data:image/jpeg;base64," + "A".repeat(60_000);

            // The symptom, with every column present: the driver reports the oversized value as a grammar error.
            Throwable overflow = catchThrowable(() -> writer.saveIfPending(goPathParcel("Carton", photo)).block());
            assertThat(overflow).as(chain(overflow)).isInstanceOf(BadSqlGrammarException.class)
                    .hasMessageContaining("executeMany; bad SQL grammar [INSERT INTO \"tnt_parcels\"");
            R2dbcException cause = r2dbcCause(overflow);
            assertThat(cause.getSqlState()).isEqualTo("22001");
            assertThat(cause.getMessage()).contains("value too long for type character varying(1000)");

            // After the deployment of the repair, the same parcel is stored whole.
            Gdd1MigrationSupport.upgrade(conn);
            assertThat(columnType(conn, "tnt_parcels", "photo_url")).isEqualTo("text");
            assertThat(columnType(conn, "delivery_needs", "signature_url")).isEqualTo("text");
            Parcel parcel = goPathParcel("Carton", photo);
            assertThat(writer.saveIfPending(parcel).block()).isNotNull();
            assertThat(Gdd1MigrationSupport.value(conn, "SELECT length(photo_url) FROM tnt_parcels WHERE id = '"
                    + parcel.getId() + "'")).isEqualTo(photo.length());
        }
    }

    @Test
    @DisplayName("other causes: an oversized designation reads like the symptom (22001), a missing privilege does not (42501)")
    void otherCausesAreDistinguishableBySqlState() throws Exception {
        try (Connection conn = Gdd1MigrationSupport.freshDatabase()) {
            Gdd1MigrationSupport.liquibase(conn).update(new Contexts(), new LabelExpression());
            conn.setAutoCommit(true); // Liquibase leaves the connection in a transaction: the role below must be committed
            String[] server = Gdd1MigrationSupport.serverSettings();
            ParcelWriter owner = writer(factory(conn, server[1], server[2]));

            Throwable longDesignation = catchThrowable(
                    () -> owner.saveIfPending(goPathParcel("D".repeat(300), "https://files.example/p.jpg")).block());
            assertThat(longDesignation).as(chain(longDesignation)).isInstanceOf(BadSqlGrammarException.class);
            assertThat(r2dbcCause(longDesignation).getSqlState()).isEqualTo("22001");

            // A role that can read tnt_parcels but not write it.
            String role = "tnt_ro_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
            String db = JDBC_URL.matcher(conn.getMetaData().getURL()).results().findFirst().orElseThrow().group(3);
            Gdd1MigrationSupport.exec(conn, "CREATE ROLE " + role + " LOGIN PASSWORD 'ro_secret'");
            Gdd1MigrationSupport.exec(conn, "GRANT CONNECT ON DATABASE " + db + " TO " + role);
            Gdd1MigrationSupport.exec(conn, "GRANT USAGE ON SCHEMA public TO " + role);
            Gdd1MigrationSupport.exec(conn, "GRANT SELECT ON ALL TABLES IN SCHEMA public TO " + role);
            ParcelWriter readOnly = writer(factory(conn, role, "ro_secret"));
            Throwable denied = catchThrowable(
                    () -> readOnly.saveIfPending(goPathParcel("Carton", "https://files.example/p.jpg")).block());
            // Not a grammar error: Spring words it "executeMany; SQL [...]", never "bad SQL grammar [...]".
            assertThat(denied).as(chain(denied)).isInstanceOf(PermissionDeniedDataAccessException.class)
                    .isNotInstanceOf(BadSqlGrammarException.class);
            assertThat(denied.getMessage()).doesNotContain("bad SQL grammar");
            assertThat(r2dbcCause(denied).getSqlState()).isEqualTo("42501");
            Gdd1MigrationSupport.exec(conn, "DROP OWNED BY " + role);
            Gdd1MigrationSupport.exec(conn, "DROP ROLE " + role);
        }
    }

    private static Object columnType(Connection conn, String table, String column) throws Exception {
        return Gdd1MigrationSupport.value(conn, "SELECT data_type FROM information_schema.columns WHERE table_name = '"
                + table + "' AND column_name = '" + column + "'");
    }

    /** Every message of the cause chain, for assertion failures. */
    private static String chain(Throwable error) {
        StringBuilder out = new StringBuilder();
        for (Throwable t = error; t != null; t = t.getCause()) {
            out.append(t.getClass().getSimpleName()).append(": ").append(t.getMessage()).append(" <- ");
        }
        return out.toString();
    }

    private static Throwable catchThrowable(Runnable action) {
        try {
            action.run();
            return null;
        } catch (Throwable t) {
            return t;
        }
    }
}
