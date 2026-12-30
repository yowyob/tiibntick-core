-- liquibase formatted sql
-- Author: MANFOUO Braun
-- changeset manfouo-braun:tnt-actor-008 labels:tnt-actor-core
-- The KYC file an actor submitted (document type + storage reference) and the decision taken on it. Until now the
-- submission only moved the status to UNDER_REVIEW: the reviewer had nothing to examine (audit 2026-12-25, IDF-008).
CREATE TABLE IF NOT EXISTS tnt_actor.tnt_actor_kyc_submission
(
    id               UUID PRIMARY KEY,
    tenant_id        UUID          NOT NULL,
    actor_id         UUID          NOT NULL,
    actor_type       VARCHAR(40)   NOT NULL,
    document_type    VARCHAR(80)   NOT NULL,
    document_ref     VARCHAR(2000) NOT NULL,
    submitted_at     TIMESTAMPTZ   NOT NULL,
    decision         VARCHAR(20),
    decided_by       UUID,
    decided_at       TIMESTAMPTZ,
    rejection_reason VARCHAR(2000)
);
CREATE INDEX IF NOT EXISTS idx_tnt_actor_kyc_submission_actor
    ON tnt_actor.tnt_actor_kyc_submission (tenant_id, actor_id, submitted_at DESC);
