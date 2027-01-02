package com.yowyob.tiibntick.core.billing.wallet.adapter.out.persistence;

import com.yowyob.tiibntick.core.billing.wallet.application.port.out.WalletDirectory;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** {@link WalletDirectory} over {@code tnt_wallet_directory}. */
@Repository
public class WalletDirectoryAdapter implements WalletDirectory {

    private final DatabaseClient db;

    public WalletDirectoryAdapter(DatabaseClient db) {
        this.db = db;
    }

    @Override
    public Mono<UUID> find(UUID ownerId) {
        return db.sql("SELECT wallet_id FROM tnt_wallet_directory WHERE owner_id = :owner")
                .bind("owner", ownerId)
                .map((row, meta) -> row.get("wallet_id", UUID.class)).one();
    }

    @Override
    public Mono<Void> remember(UUID ownerId, UUID walletId) {
        return db.sql("""
                INSERT INTO tnt_wallet_directory (owner_id, wallet_id, updated_at) VALUES (:owner, :wallet, now())
                ON CONFLICT (owner_id) DO UPDATE SET wallet_id = EXCLUDED.wallet_id, updated_at = now()""")
                .bind("owner", ownerId).bind("wallet", walletId)
                .fetch().rowsUpdated().then();
    }
}
