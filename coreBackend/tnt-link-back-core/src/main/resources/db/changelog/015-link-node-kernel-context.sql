-- liquibase formatted sql
-- changeset manfouo-braun:015-link-node-kernel-context
-- comment: D-255 views by Kernel organization and by Kernel agency: the context (organization, agency) under which each node's owner last opened Link, taken from their token, never from a request body
ALTER TABLE tnt_link.network_nodes
    ADD COLUMN IF NOT EXISTS kernel_organization_id UUID,
    ADD COLUMN IF NOT EXISTS kernel_agency_id UUID;
CREATE INDEX IF NOT EXISTS idx_network_nodes_kernel_org ON tnt_link.network_nodes (tenant_id, kernel_organization_id) WHERE kernel_organization_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_network_nodes_kernel_agency ON tnt_link.network_nodes (tenant_id, kernel_agency_id) WHERE kernel_agency_id IS NOT NULL;
-- rollback DROP INDEX IF EXISTS tnt_link.idx_network_nodes_kernel_agency; DROP INDEX IF EXISTS tnt_link.idx_network_nodes_kernel_org; ALTER TABLE tnt_link.network_nodes DROP COLUMN IF EXISTS kernel_agency_id, DROP COLUMN IF EXISTS kernel_organization_id;
