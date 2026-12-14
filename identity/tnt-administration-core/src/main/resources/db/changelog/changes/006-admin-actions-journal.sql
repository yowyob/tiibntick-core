--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-administration-core — immutable journal of platform administrator actions (spec section 4 bis, D-204).

--changeset tnt-administration-core:006 labels:administration,audit splitStatements:false
-- comment: Append-only journal of what a TNT_ADMIN did, to whom and why. UPDATE and DELETE are refused by a trigger.

CREATE TABLE IF NOT EXISTS administration.tnt_admin_actions (
    id               UUID PRIMARY KEY,
    occurred_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    actor_user_id    UUID         NOT NULL,
    action           VARCHAR(80)  NOT NULL,
    object_type      VARCHAR(60)  NOT NULL,
    object_id        VARCHAR(100) NOT NULL,
    object_tenant_id UUID,
    reason           TEXT,
    details          TEXT
);

CREATE INDEX IF NOT EXISTS idx_admin_actions_occurred ON administration.tnt_admin_actions (occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_admin_actions_actor    ON administration.tnt_admin_actions (actor_user_id, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_admin_actions_object   ON administration.tnt_admin_actions (object_type, object_id);

CREATE OR REPLACE FUNCTION administration.tnt_admin_actions_immutable() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'tnt_admin_actions is append-only: % refused', TG_OP USING ERRCODE = 'restrict_violation';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_admin_actions_immutable ON administration.tnt_admin_actions;
CREATE TRIGGER trg_admin_actions_immutable
    BEFORE UPDATE OR DELETE ON administration.tnt_admin_actions
    FOR EACH ROW EXECUTE FUNCTION administration.tnt_admin_actions_immutable();

COMMENT ON TABLE administration.tnt_admin_actions IS 'Immutable journal of platform administrator actions.';

-- rollback DROP TRIGGER IF EXISTS trg_admin_actions_immutable ON administration.tnt_admin_actions; DROP FUNCTION IF EXISTS administration.tnt_admin_actions_immutable(); DROP TABLE IF EXISTS administration.tnt_admin_actions;
