package com.yowyob.tiibntick.core.billing.invoice.adapter.out.persistence;

import com.yowyob.tiibntick.core.billing.invoice.application.port.out.LegalProfileRepository;
import com.yowyob.tiibntick.core.billing.invoice.domain.model.LegalProfile;
import io.r2dbc.spi.Readable;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.UUID;

/** R2DBC adapter of the legal profiles (D-381). */
@Component
public class LegalProfileRepositoryAdapter implements LegalProfileRepository {

    private static final String COLUMNS = "country_code, country_name, tax_id_label, vat_name, vat_code, "
            + "vat_rate_percent, default_currency, footer_text, confirmed";

    private final DatabaseClient db;

    public LegalProfileRepositoryAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<LegalProfile> findByCountry(String countryCode) {
        if (countryCode == null || countryCode.isBlank()) {
            return Mono.empty();
        }
        return db.sql("SELECT " + COLUMNS + " FROM tnt_legal_profiles WHERE country_code = :c")
                .bind("c", countryCode.trim().toUpperCase(Locale.ROOT))
                .map((row, meta) -> map(row)).one();
    }

    @Override
    public Flux<LegalProfile> findAll() {
        return db.sql("SELECT " + COLUMNS + " FROM tnt_legal_profiles ORDER BY country_code")
                .map((row, meta) -> map(row)).all();
    }

    @Override
    public Mono<LegalProfile> save(LegalProfile p, UUID updatedBy) {
        DatabaseClient.GenericExecuteSpec spec = db.sql(
                        "INSERT INTO tnt_legal_profiles (" + COLUMNS + ", updated_by, updated_at) VALUES "
                                + "(:cc, :cn, :tl, :vn, :vc, :vr, :cur, :ft, :ok, :by, now()) "
                                + "ON CONFLICT (country_code) DO UPDATE SET country_name = :cn, tax_id_label = :tl, "
                                + "vat_name = :vn, vat_code = :vc, vat_rate_percent = :vr, default_currency = :cur, "
                                + "footer_text = :ft, confirmed = :ok, updated_by = :by, updated_at = now()")
                .bind("cc", p.countryCode()).bind("cn", p.countryName()).bind("tl", p.taxIdLabel())
                .bind("vn", p.vatName()).bind("vc", p.vatCode()).bind("vr", p.vatRatePercent())
                .bind("cur", p.defaultCurrency()).bind("ok", p.confirmed());
        spec = p.footerText() == null ? spec.bindNull("ft", String.class) : spec.bind("ft", p.footerText());
        spec = updatedBy == null ? spec.bindNull("by", UUID.class) : spec.bind("by", updatedBy);
        return spec.fetch().rowsUpdated().then(findByCountry(p.countryCode()));
    }

    private static LegalProfile map(Readable r) {
        return new LegalProfile(r.get("country_code", String.class), r.get("country_name", String.class),
                r.get("tax_id_label", String.class), r.get("vat_name", String.class), r.get("vat_code", String.class),
                r.get("vat_rate_percent", BigDecimal.class), r.get("default_currency", String.class),
                r.get("footer_text", String.class), Boolean.TRUE.equals(r.get("confirmed", Boolean.class)));
    }
}
