--liquibase formatted sql
--changeset agency-org:008_kernel_agency_id
--comment: D-224 (2026-12-21). A branch and an agency relay point each correspond to a Kernel AGENCY (a site of the Kernel organization of the company). kernel_agency_id keeps that id, as carried by the token's aid claim. Additive and nullable.

ALTER TABLE agency_org.agency_branches
    ADD COLUMN IF NOT EXISTS kernel_agency_id UUID;

ALTER TABLE agency_org.agency_relay_hubs
    ADD COLUMN IF NOT EXISTS kernel_agency_id UUID;

CREATE INDEX IF NOT EXISTS idx_agency_branches_kernel_agency
    ON agency_org.agency_branches (kernel_agency_id) WHERE kernel_agency_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_agency_hubs_kernel_agency
    ON agency_org.agency_relay_hubs (kernel_agency_id) WHERE kernel_agency_id IS NOT NULL;
