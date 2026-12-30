-- liquibase formatted sql
-- Author: MANFOUO Braun
-- changeset manfouo-braun:tnt-actor-006 labels:tnt-actor-core
-- Messages written to the support by a person whose account is sanctioned (D-257 Q7): the support route is never
-- blocked, even for a banned person. Read and handled from the administration platform.
CREATE TABLE IF NOT EXISTS tnt_actor.tnt_user_support_message
(
    id         UUID PRIMARY KEY,
    user_id    UUID          NOT NULL,
    body       VARCHAR(2000) NOT NULL,
    created_at TIMESTAMPTZ   NOT NULL,
    handled_at TIMESTAMPTZ,
    handled_by UUID
);
CREATE INDEX IF NOT EXISTS ix_tnt_user_support_message_open
    ON tnt_actor.tnt_user_support_message (created_at) WHERE handled_at IS NULL;
CREATE INDEX IF NOT EXISTS ix_tnt_user_support_message_user
    ON tnt_actor.tnt_user_support_message (user_id, created_at DESC);

-- rollback DROP TABLE IF EXISTS tnt_actor.tnt_user_support_message;
