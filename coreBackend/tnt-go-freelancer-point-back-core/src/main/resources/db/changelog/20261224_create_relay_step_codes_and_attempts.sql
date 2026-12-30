-- LA-1bis (D-269): codes held by the counter of a relay point for the deposit and exit steps, and the wrong-code
-- counters of every handover step (pickup, delivery, deposit, exit, relay retrieval).
CREATE TABLE IF NOT EXISTS gofp_relay_step_codes (
                 id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                 delivery_id UUID NOT NULL,
                 relay_point_id UUID NOT NULL,
                 kind VARCHAR(10) NOT NULL,
                 code_hash TEXT NOT NULL,
                 code_enc TEXT NOT NULL,
                 issued_at TIMESTAMPTZ NOT NULL DEFAULT now(),
                 consumed_at TIMESTAMPTZ,
                 CONSTRAINT chk_relay_step_kind CHECK (kind IN ('DEPOSIT', 'EXIT'))
             );
CREATE UNIQUE INDEX IF NOT EXISTS uq_relay_step_code_open ON gofp_relay_step_codes (delivery_id, kind) WHERE consumed_at IS NULL;
CREATE TABLE IF NOT EXISTS gofp_handover_attempts (
                 delivery_id UUID NOT NULL,
                 step VARCHAR(20) NOT NULL,
                 failures INTEGER NOT NULL DEFAULT 0,
                 cumulative INTEGER NOT NULL DEFAULT 0,
                 blocked_until TIMESTAMPTZ,
                 alerted_at TIMESTAMPTZ,
                 last_failure_at TIMESTAMPTZ,
                 PRIMARY KEY (delivery_id, step)
             );
CREATE INDEX IF NOT EXISTS idx_handover_attempts_alerted ON gofp_handover_attempts (alerted_at) WHERE alerted_at IS NOT NULL;
