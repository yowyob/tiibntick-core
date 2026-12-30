-- liquibase formatted sql
-- Author: MANFOUO Braun
-- changeset manfouo-braun:tnt-actor-005 labels:tnt-actor-core
-- comment: Person registry (D-257..D-263, D-272). One row per person who uses TiiBnTick, keyed by the Kernel
--          account id (the JWT `sub`). It carries what belongs to the PERSON and not to one of its profiles:
--          presence, link to the Kernel actor id, standing (sanctions) and identity verification. No name,
--          e-mail, phone or photo (those stay in the Kernel). Additive only: no existing table is touched.

CREATE TABLE IF NOT EXISTS tnt_actor.tnt_user
(
    user_id              UUID PRIMARY KEY,
    first_seen_at        TIMESTAMPTZ  NOT NULL,
    first_seen_tenant_id UUID         NOT NULL,
    first_seen_platform  VARCHAR(40),
    last_seen_at         TIMESTAMPTZ  NOT NULL,
    kernel_actor_id      UUID,
    status               VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    status_reason        VARCHAR(500),
    status_since         TIMESTAMPTZ  NOT NULL,
    status_until         TIMESTAMPTZ,
    status_decided_by    UUID,
    identity_kyc_status  VARCHAR(16)  NOT NULL DEFAULT 'PENDING',
    identity_verified_at TIMESTAMPTZ,
    identity_reviewed_by UUID,
    identity_rejection   VARCHAR(500),
    terms_version        VARCHAR(20),
    terms_accepted_at    TIMESTAMPTZ,
    version              BIGINT       NOT NULL DEFAULT 0,
    created_at           TIMESTAMPTZ  NOT NULL,
    updated_at           TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_tnt_user_status CHECK (status IN ('ACTIVE', 'RESTRICTED', 'SUSPENDED', 'BANNED')),
    CONSTRAINT ck_tnt_user_kyc CHECK (identity_kyc_status IN ('PENDING', 'UNDER_REVIEW', 'VERIFIED', 'REJECTED')),
    CONSTRAINT ck_tnt_user_suspended_until CHECK (status <> 'SUSPENDED' OR status_until IS NOT NULL)
);

COMMENT ON TABLE tnt_actor.tnt_user IS
    'Person registry: one row per Kernel account (user_id = JWT sub). Standing, identity verification, presence.';
COMMENT ON COLUMN tnt_actor.tnt_user.kernel_actor_id IS
    'Kernel actor id (JWT claim actor), recorded at the person''s own connection. Never overwritten once set.';

CREATE UNIQUE INDEX IF NOT EXISTS ux_tnt_user_kernel_actor
    ON tnt_actor.tnt_user (kernel_actor_id) WHERE kernel_actor_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS ix_tnt_user_status
    ON tnt_actor.tnt_user (status) WHERE status <> 'ACTIVE';
CREATE INDEX IF NOT EXISTS ix_tnt_user_kyc
    ON tnt_actor.tnt_user (identity_kyc_status) WHERE identity_kyc_status = 'UNDER_REVIEW';

-- Append-only history of what changed (status, identity verification, terms): no UPDATE, no DELETE.
CREATE TABLE IF NOT EXISTS tnt_actor.tnt_user_history
(
    id             UUID PRIMARY KEY,
    user_id        UUID         NOT NULL,
    kind           VARCHAR(16)  NOT NULL,
    from_value     VARCHAR(16),
    to_value       VARCHAR(16)  NOT NULL,
    reason         VARCHAR(500),
    decided_by     UUID,
    correlation_id UUID,
    at             TIMESTAMPTZ  NOT NULL,
    CONSTRAINT ck_tnt_user_history_kind CHECK (kind IN ('STATUS', 'IDENTITY_KYC', 'TERMS'))
);
CREATE INDEX IF NOT EXISTS ix_tnt_user_history_user ON tnt_actor.tnt_user_history (user_id, at DESC);

-- One row for every person who already has a profile (profiles are keyed by the account id, i.e. the sub).
-- The oldest profile gives the first presence; the Kernel actor id stays empty until the person next connects.
INSERT INTO tnt_actor.tnt_user (user_id, first_seen_at, first_seen_tenant_id, last_seen_at, status_since,
                                created_at, updated_at)
SELECT p.actor_id, MIN(p.created_at), (ARRAY_AGG(p.tenant_id ORDER BY p.created_at))[1], MIN(p.created_at),
       MIN(p.created_at), MIN(p.created_at), MIN(p.created_at)
FROM (SELECT actor_id, tenant_id, created_at FROM tnt_actor.deliverer_profiles
      UNION ALL SELECT actor_id, tenant_id, created_at FROM tnt_actor.freelancer_profiles
      UNION ALL SELECT actor_id, tenant_id, created_at FROM tnt_actor.relay_operator_profiles
      UNION ALL SELECT actor_id, tenant_id, created_at FROM tnt_actor.client_profiles) p
GROUP BY p.actor_id
ON CONFLICT (user_id) DO NOTHING;

-- rollback DROP TABLE IF EXISTS tnt_actor.tnt_user_history;
-- rollback DROP TABLE IF EXISTS tnt_actor.tnt_user;
