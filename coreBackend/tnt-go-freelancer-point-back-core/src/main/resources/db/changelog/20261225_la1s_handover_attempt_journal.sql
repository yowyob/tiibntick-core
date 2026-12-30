-- LA-1s (D-318): immutable per-attempt journal of the handover codes. One row per code check (right, wrong, refused
-- because the step is blocked). The typed code and the expected code are NEVER stored. UPDATE and DELETE are refused.
CREATE TABLE IF NOT EXISTS gofp_handover_attempt_journal (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    delivery_id UUID NOT NULL,
    tenant_id UUID,
    step VARCHAR(20) NOT NULL,
    outcome VARCHAR(12) NOT NULL,
    actor_user_id UUID,
    CONSTRAINT chk_handover_journal_outcome CHECK (outcome IN ('OK', 'WRONG_CODE', 'BLOCKED'))
);
CREATE INDEX IF NOT EXISTS idx_handover_journal_delivery ON gofp_handover_attempt_journal (delivery_id, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_handover_journal_occurred ON gofp_handover_attempt_journal (occurred_at DESC);
CREATE OR REPLACE FUNCTION gofp_handover_attempt_journal_immutable() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'gofp_handover_attempt_journal is append-only: % refused', TG_OP USING ERRCODE = 'restrict_violation';
END;
$$ LANGUAGE plpgsql;
DROP TRIGGER IF EXISTS trg_handover_attempt_journal_immutable ON gofp_handover_attempt_journal;
CREATE TRIGGER trg_handover_attempt_journal_immutable
    BEFORE UPDATE OR DELETE ON gofp_handover_attempt_journal
    FOR EACH ROW EXECUTE FUNCTION gofp_handover_attempt_journal_immutable();
