-- ============================================================
-- Giving a row its scope keys (SyncScopeBackfill) is not a change of the entity: it must neither move updated_at (the
-- clients would pull every backfilled row again) nor renew the version.
-- ============================================================
CREATE OR REPLACE FUNCTION tnt_entity_version_set_version()
RETURNS TRIGGER AS $$
BEGIN
    IF TG_OP = 'UPDATE'
       AND NEW.version = OLD.version
       AND NEW.operation = OLD.operation
       AND NEW.payload_json IS NOT DISTINCT FROM OLD.payload_json
       AND NEW.scope_keys IS DISTINCT FROM OLD.scope_keys THEN
        NEW.updated_at = OLD.updated_at;
        RETURN NEW;
    END IF;
    IF NEW.version IS NULL OR NEW.version = 0 THEN
        NEW.version = (EXTRACT(EPOCH FROM NOW()) * 1000)::BIGINT;
    END IF;
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;
