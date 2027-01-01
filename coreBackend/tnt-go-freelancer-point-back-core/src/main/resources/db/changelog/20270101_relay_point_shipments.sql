-- D-415: which relay point a counter shipment belongs to. A shipment is published for the owner's account (he is the
-- client and the payer), so the owner's own announcements (TiiBnTick Go, same Kernel account) used to show up in the
-- point's "Shipments" tab. The link below is what makes a shipment "of the point": only linked announcements are listed
-- to, answered for and paid through that point. Additive; one announcement belongs to at most one point.
CREATE TABLE IF NOT EXISTS gofp_relay_point_shipments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    relay_point_id UUID NOT NULL REFERENCES gofp_relay_points (id) ON DELETE CASCADE,
    announcement_id UUID NOT NULL,
    need_id UUID,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uq_relay_shipment_announcement UNIQUE (announcement_id)
);
CREATE INDEX IF NOT EXISTS idx_relay_shipment_point ON gofp_relay_point_shipments (relay_point_id, created_at DESC);
