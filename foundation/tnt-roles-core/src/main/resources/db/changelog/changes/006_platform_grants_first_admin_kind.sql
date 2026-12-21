--liquibase formatted sql
--changeset platform-admins:006_platform_grants_first_admin_kind
--comment: D-211/D-215 (2026-12-19): no system tenant any more; the protected grant kind SYSTEM_OWNER becomes FIRST_ADMIN (deployment allow-list). Rows of a former system owner become ordinary ASSIGNED grants (still administrators, now revocable). system_tenant_at_grant is no longer written and becomes nullable (no column is dropped).

ALTER TABLE tnt_platform_role_grants DROP CONSTRAINT IF EXISTS ck_tprg_grant_kind;

UPDATE tnt_platform_role_grants SET grant_kind = 'ASSIGNED' WHERE grant_kind = 'SYSTEM_OWNER';

ALTER TABLE tnt_platform_role_grants
    ADD CONSTRAINT ck_tprg_grant_kind CHECK (grant_kind IN ('FIRST_ADMIN', 'ASSIGNED'));

ALTER TABLE tnt_platform_role_grants ALTER COLUMN system_tenant_at_grant DROP NOT NULL;
