--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-administration-core — mode of the person gate chosen by a platform administrator (D-313).

--changeset tnt-administration-core:009 labels:administration
-- comment: One row at most (id = 1). No row = the deployment property tnt.user.gate.mode applies. Every change is also written to the immutable journal tnt_admin_actions.
CREATE TABLE IF NOT EXISTS administration.tnt_account_gate_setting (
    id          SMALLINT    PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    mode        VARCHAR(10) NOT NULL CHECK (mode IN ('OFF', 'OBSERVE', 'ENFORCE')),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_by  UUID        NOT NULL
);

COMMENT ON TABLE administration.tnt_account_gate_setting IS 'Run-time mode of the person gate (OFF, OBSERVE, ENFORCE); single row.';

-- rollback DROP TABLE IF EXISTS administration.tnt_account_gate_setting;
