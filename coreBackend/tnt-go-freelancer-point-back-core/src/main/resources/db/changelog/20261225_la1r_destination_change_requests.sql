-- D-342: a change of delivery address or relay point after the pickup is a request the elected courier accepts or
-- refuses; its fee is computed once (extra kilometres x state of the road, on the courier's own price grid) and frozen
-- in the request. Additive and idempotent.
CREATE TABLE IF NOT EXISTS gofp_destination_change_requests (
    id                UUID PRIMARY KEY,
    delivery_need_id  UUID        NOT NULL,
    delivery_id       UUID        NOT NULL,
    requested_by      UUID        NOT NULL,
    courier_user_id   UUID        NOT NULL,
    requested_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    kind              VARCHAR(16) NOT NULL,              -- ADDRESS | RELAY_TARGET
    new_address_id    UUID,
    new_relay_point_id UUID,
    place_label       VARCHAR(300) NOT NULL,
    phase             VARCHAR(16) NOT NULL,              -- BEFORE_PICKUP | AFTER_PICKUP
    extra_km          NUMERIC(10, 2),
    road_factor       NUMERIC(6, 2),
    fee_amount        NUMERIC(14, 2) NOT NULL DEFAULT 0,
    fee_currency      VARCHAR(8)  NOT NULL DEFAULT 'XAF',
    breakdown         VARCHAR(500),
    status            VARCHAR(12) NOT NULL DEFAULT 'PENDING',   -- PENDING | ACCEPTED | REFUSED | EXPIRED | CANCELLED
    expires_at        TIMESTAMPTZ NOT NULL,
    decided_at        TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS idx_gofp_dest_change_need ON gofp_destination_change_requests (delivery_need_id, requested_at);
CREATE INDEX IF NOT EXISTS idx_gofp_dest_change_courier_pending ON gofp_destination_change_requests (courier_user_id)
    WHERE status = 'PENDING';
CREATE INDEX IF NOT EXISTS idx_gofp_dest_change_lapse ON gofp_destination_change_requests (expires_at)
    WHERE status = 'PENDING';
CREATE UNIQUE INDEX IF NOT EXISTS uq_gofp_dest_change_one_pending ON gofp_destination_change_requests (delivery_need_id)
    WHERE status = 'PENDING';
