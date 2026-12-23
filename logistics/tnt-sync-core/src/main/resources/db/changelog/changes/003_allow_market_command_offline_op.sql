-- ============================================================
-- tnt-sync-core 003 — accept MARKET_COMMAND offline operations
-- OfflineOpType.MARKET_COMMAND exists in the code (and is applied by the Market module's
-- offline applier) but the check constraint created by 001 never listed it, so storing such an
-- operation failed with a constraint violation (HTTP 500 on /api/v1/sync/push).
-- Widening a check constraint only: no data is dropped. Re-runnable (DROP IF EXISTS + ADD).
-- ============================================================
ALTER TABLE tnt_offline_operation DROP CONSTRAINT IF EXISTS chk_offline_op_type;
ALTER TABLE tnt_offline_operation ADD CONSTRAINT chk_offline_op_type CHECK (type IN (
    'GPS_UPDATE','MISSION_STATUS_UPDATE','PACKAGE_SCAN',
    'HUB_DEPOSIT','DELIVERY_CONFIRMATION','ANOMALY_REPORT','FORM_SUBMISSION',
    'MARKET_COMMAND'
));
