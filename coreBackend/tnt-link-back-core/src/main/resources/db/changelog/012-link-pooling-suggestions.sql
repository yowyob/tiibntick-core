-- liquibase formatted sql
-- changeset manfouo-braun:012-link-pooling-suggestions
-- comment: Link parcel pooling (D-246): a suggestion to hand a parcel over between two couriers at a relay point
CREATE TABLE IF NOT EXISTS tnt_link.pooling_suggestions (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    delivery_id UUID NOT NULL,
    giver_id UUID NOT NULL,
    taker_id UUID NOT NULL,
    taker_delivery_id UUID NOT NULL,
    hub_id UUID NOT NULL,
    hub_name VARCHAR(200),
    hub_latitude DOUBLE PRECISION NOT NULL,
    hub_longitude DOUBLE PRECISION NOT NULL,
    giver_to_hub_km NUMERIC(10, 3) NOT NULL,
    hub_to_destination_km NUMERIC(10, 3) NOT NULL,
    giver_saved_km NUMERIC(10, 3) NOT NULL,
    taker_detour_km NUMERIC(10, 3) NOT NULL,
    net_saved_km NUMERIC(10, 3) NOT NULL,
    status VARCHAR(12) NOT NULL,
    giver_answer VARCHAR(10),
    taker_answer VARCHAR(10),
    responsible_id UUID NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    deposited_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_pooling_giver ON tnt_link.pooling_suggestions (tenant_id, giver_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_pooling_taker ON tnt_link.pooling_suggestions (tenant_id, taker_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_pooling_hub ON tnt_link.pooling_suggestions (tenant_id, hub_id, status);
CREATE INDEX IF NOT EXISTS idx_pooling_due ON tnt_link.pooling_suggestions (status, expires_at);
-- One live transfer per parcel delivery: the same delivery cannot be pooled twice at once.
CREATE UNIQUE INDEX IF NOT EXISTS uq_pooling_one_live_per_delivery ON tnt_link.pooling_suggestions (delivery_id)
    WHERE status IN ('SUGGESTED', 'ACCEPTED', 'DEPOSITED');
-- rollback DROP TABLE IF EXISTS tnt_link.pooling_suggestions;
