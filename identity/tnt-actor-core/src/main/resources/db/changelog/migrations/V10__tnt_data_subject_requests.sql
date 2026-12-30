-- liquibase formatted sql
-- Author: MANFOUO Braun
-- changeset manfouo-braun:tnt-actor-data-subject-requests labels:tnt-actor-core splitStatements:false
-- comment: rights of persons, law 2024/017 (D-375, audit MET-M-016/017): the person asks for an export of their data or
--          for its erasure, an administrator decides within 30 days. Additive; nothing existing is touched.
CREATE TABLE IF NOT EXISTS tnt_actor.tnt_data_subject_requests (
    id            UUID         PRIMARY KEY,
    tenant_id     UUID         NOT NULL,
    user_id       UUID         NOT NULL,
    kind          VARCHAR(10)  NOT NULL CHECK (kind IN ('EXPORT', 'ERASURE')),
    status        VARCHAR(10)  NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'REJECTED', 'COMPLETED')),
    requested_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    due_at        TIMESTAMPTZ  NOT NULL,
    decided_by    UUID,
    decided_at    TIMESTAMPTZ,
    decision_note VARCHAR(1000),
    result_json   TEXT
);
CREATE INDEX IF NOT EXISTS idx_tnt_dsr_user ON tnt_actor.tnt_data_subject_requests (user_id, requested_at DESC);
CREATE INDEX IF NOT EXISTS idx_tnt_dsr_pending ON tnt_actor.tnt_data_subject_requests (due_at) WHERE status = 'PENDING';
-- one open request of each kind per person
CREATE UNIQUE INDEX IF NOT EXISTS uq_tnt_dsr_open ON tnt_actor.tnt_data_subject_requests (user_id, kind) WHERE status = 'PENDING';
-- rollback DROP TABLE IF EXISTS tnt_actor.tnt_data_subject_requests;
