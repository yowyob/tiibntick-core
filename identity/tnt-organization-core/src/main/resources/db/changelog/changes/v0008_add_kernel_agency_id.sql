-- liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-organization-core (L2 Identity)
-- Description: D-224 (2026-12-21). A branch (antenne) and an agency relay point each correspond to a Kernel AGENCY
-- (a site of a Kernel organization). organization_id keeps pointing at the Kernel ORGANIZATION of the company; the new
-- kernel_agency_id keeps the Kernel agency id so that the token's `aid` claim resolves to the row directly.
-- Additive and nullable: rows registered before this change keep NULL until the Agency product re-syncs them.
-- changeset manfouo-braun:v0008-add-kernel-agency-id-branch dbms:postgresql
ALTER TABLE tnt_branch ADD COLUMN IF NOT EXISTS kernel_agency_id UUID;
-- changeset manfouo-braun:v0008-idx-branch-kernel-agency-id dbms:postgresql
CREATE INDEX IF NOT EXISTS idx_tnt_branch_kernel_agency_id ON tnt_branch (kernel_agency_id) WHERE kernel_agency_id IS NOT NULL;
-- changeset manfouo-braun:v0008-add-kernel-agency-id-hub dbms:postgresql
ALTER TABLE tnt_hub_relais ADD COLUMN IF NOT EXISTS kernel_agency_id UUID;
-- changeset manfouo-braun:v0008-idx-hub-kernel-agency-id dbms:postgresql
CREATE INDEX IF NOT EXISTS idx_tnt_hub_relais_kernel_agency_id ON tnt_hub_relais (kernel_agency_id) WHERE kernel_agency_id IS NOT NULL;
