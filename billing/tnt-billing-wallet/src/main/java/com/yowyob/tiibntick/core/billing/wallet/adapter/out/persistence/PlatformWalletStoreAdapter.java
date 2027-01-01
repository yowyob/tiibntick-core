package com.yowyob.tiibntick.core.billing.wallet.adapter.out.persistence;

import com.yowyob.tiibntick.core.billing.wallet.application.port.out.PlatformWalletStore;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** {@link PlatformWalletStore} over {@code tnt_platform_wallet_setting} (one row at most). */
@Repository
public class PlatformWalletStoreAdapter implements PlatformWalletStore {

    private final DatabaseClient db;

    public PlatformWalletStoreAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<UUID> find() {
        return db.sql("SELECT wallet_id FROM tnt_platform_wallet_setting WHERE id = 1")
                .map((row, meta) -> row.get("wallet_id", UUID.class)).one();
    }

    @Override
    public Mono<Void> save(UUID walletId, UUID chosenBy) {
        var spec = db.sql("""
                INSERT INTO tnt_platform_wallet_setting (id, wallet_id, set_by, set_at) VALUES (1, :wallet, :by, now())
                ON CONFLICT (id) DO UPDATE SET wallet_id = EXCLUDED.wallet_id, set_by = EXCLUDED.set_by, set_at = now()""")
                .bind("wallet", walletId);
        spec = chosenBy == null ? spec.bindNull("by", UUID.class) : spec.bind("by", chosenBy);
        return spec.fetch().rowsUpdated().then();
    }
}
