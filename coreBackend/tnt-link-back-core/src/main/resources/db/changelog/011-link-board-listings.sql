-- liquibase formatted sql
-- changeset manfouo-braun:011-link-board-listings
-- comment: Link board listings (D-245): transport and storage entries with price, allocation mode, lifetime and visibility radius
CREATE TABLE IF NOT EXISTS tnt_link.board_listings (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    owner_id UUID NOT NULL,
    kind VARCHAR(12) NOT NULL,
    announcement_id UUID UNIQUE,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    price_amount NUMERIC(14, 2) NOT NULL,
    currency VARCHAR(8) NOT NULL,
    allocation VARCHAR(12) NOT NULL,
    center_latitude DOUBLE PRECISION NOT NULL,
    center_longitude DOUBLE PRECISION NOT NULL,
    radius_km DOUBLE PRECISION NOT NULL,
    storage_days INTEGER,
    expires_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(12) NOT NULL,
    taker_id UUID,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_board_listings_open ON tnt_link.board_listings (tenant_id, status, expires_at);
CREATE INDEX IF NOT EXISTS idx_board_listings_owner ON tnt_link.board_listings (tenant_id, owner_id, created_at DESC);

CREATE TABLE IF NOT EXISTS tnt_link.board_listing_offers (
    id UUID PRIMARY KEY,
    listing_id UUID NOT NULL REFERENCES tnt_link.board_listings (id),
    tenant_id UUID NOT NULL,
    offerer_id UUID NOT NULL,
    amount NUMERIC(14, 2) NOT NULL,
    note VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL,
    UNIQUE (listing_id, offerer_id)
);
-- rollback DROP TABLE IF EXISTS tnt_link.board_listing_offers; DROP TABLE IF EXISTS tnt_link.board_listings;
