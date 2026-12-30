-- liquibase formatted sql
-- changeset manfouo-braun:013-link-reputation-challenges-geofence
-- comment: Link C6 (D-247): reputation from verified deliveries, geographic challenges, relay-point presence, proximity alerts
ALTER TABLE tnt_link.network_nodes ADD COLUMN IF NOT EXISTS delivered_count INTEGER NOT NULL DEFAULT 0;

-- One row per delivered parcel: the idempotence key of the reputation, and the data of the zone rankings and challenges.
CREATE TABLE IF NOT EXISTS tnt_link.delivery_reputation_events (
    delivery_id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    node_id UUID NOT NULL,
    zone_id UUID,
    verified BOOLEAN NOT NULL,
    distance_m DOUBLE PRECISION,
    points INTEGER NOT NULL DEFAULT 0,
    occurred_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_rep_events_zone ON tnt_link.delivery_reputation_events (tenant_id, zone_id, occurred_at) WHERE verified;
CREATE INDEX IF NOT EXISTS idx_rep_events_node ON tnt_link.delivery_reputation_events (node_id, occurred_at) WHERE verified;

CREATE TABLE IF NOT EXISTS tnt_link.zone_challenges (
    id UUID PRIMARY KEY,
    tenant_id UUID NOT NULL,
    zone_id UUID NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    target INTEGER NOT NULL CHECK (target > 0),
    reward_points INTEGER NOT NULL CHECK (reward_points >= 0),
    starts_at TIMESTAMPTZ NOT NULL,
    ends_at TIMESTAMPTZ NOT NULL,
    cancelled BOOLEAN NOT NULL DEFAULT FALSE,
    created_by UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_challenges_zone ON tnt_link.zone_challenges (tenant_id, zone_id, ends_at);

CREATE TABLE IF NOT EXISTS tnt_link.challenge_completions (
    challenge_id UUID NOT NULL,
    node_id UUID NOT NULL,
    reward_points INTEGER NOT NULL,
    completed_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (challenge_id, node_id)
);

-- Who is at a relay point now (entry and exit come from the realtime geofence).
CREATE TABLE IF NOT EXISTS tnt_link.hub_presence (
    tenant_id UUID NOT NULL,
    hub_id UUID NOT NULL,
    actor_id UUID NOT NULL,
    entered_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (hub_id, actor_id)
);

-- A proximity alert is sent once per parcel and distance threshold.
CREATE TABLE IF NOT EXISTS tnt_link.proximity_alerts (
    delivery_id UUID NOT NULL,
    threshold_m INTEGER NOT NULL,
    sent_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (delivery_id, threshold_m)
);
-- rollback DROP TABLE IF EXISTS tnt_link.proximity_alerts; DROP TABLE IF EXISTS tnt_link.hub_presence; DROP TABLE IF EXISTS tnt_link.challenge_completions; DROP TABLE IF EXISTS tnt_link.zone_challenges; DROP TABLE IF EXISTS tnt_link.delivery_reputation_events; ALTER TABLE tnt_link.network_nodes DROP COLUMN IF EXISTS delivered_count;
