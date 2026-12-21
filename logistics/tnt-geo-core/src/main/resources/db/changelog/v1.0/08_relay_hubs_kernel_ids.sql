--liquibase formatted sql
--changeset MANFOUO_Braun:008_relay_hubs_kernel_ids
--comment: D-225 (2026-12-21). A TiiBnTick POINT relay point is a Kernel AGENCY inside the Kernel ORGANIZATION that is its owner's network. Both ids are kept on the hub row (nullable, additive). One Kernel agency is at most one hub.

ALTER TABLE tnt_geography.relay_hubs ADD COLUMN IF NOT EXISTS kernel_organization_id UUID;
ALTER TABLE tnt_geography.relay_hubs ADD COLUMN IF NOT EXISTS kernel_agency_id UUID;

CREATE UNIQUE INDEX IF NOT EXISTS uq_relay_hubs_kernel_agency
    ON tnt_geography.relay_hubs (kernel_agency_id) WHERE kernel_agency_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_relay_hubs_kernel_organization
    ON tnt_geography.relay_hubs (kernel_organization_id) WHERE kernel_organization_id IS NOT NULL;
