-- ============================================================
-- Delta of the offline sync filtered by scope (decision D-362, audit LOG-018).
-- scope_keys = who may read the row (parties, organization / agency, staff, public); NULL = not computed yet: the
-- row is then read by tenant-wide staff only, and the backfill job (SyncScopeBackfill) gives it its keys.
-- ============================================================
ALTER TABLE tnt_entity_version ADD COLUMN IF NOT EXISTS scope_keys TEXT[];

CREATE INDEX IF NOT EXISTS idx_entity_version_scope_keys
    ON tnt_entity_version USING GIN (scope_keys);

CREATE INDEX IF NOT EXISTS idx_entity_version_scope_pending
    ON tnt_entity_version (updated_at) WHERE scope_keys IS NULL;
