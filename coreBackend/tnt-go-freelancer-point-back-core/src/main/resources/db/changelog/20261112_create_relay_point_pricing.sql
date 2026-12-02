-- Pricing policy for a Point Relais (gofp_relay_points), distinct from the
-- pre-existing `logistics_pricing`/RelayPointPricingPolicy, whose FK actually
-- points at the vehicle `logistics` table (plate_number, tank_capacity...) —
-- a naming collision, not a usable relay-point pricing store. See
-- RemindContexte.md (TiiBnTick-RelayPoint-Frontend repo) for the full story.
CREATE TABLE IF NOT EXISTS relay_point_pricing (
    id                      UUID            PRIMARY KEY DEFAULT uuid_generate_v4(),
    relay_point_id          UUID            NOT NULL UNIQUE,
    price_per_kg            DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    price_per_cbm           DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    price_per_day           DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    grace_period_days       INTEGER         NOT NULL DEFAULT 0,
    penalty_per_day         DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    fragile_surcharge       DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    perishable_surcharge    DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    base_fee                DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    currency                VARCHAR(10)     NOT NULL DEFAULT 'FCFA',
    created_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ     NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_relay_point_pricing_relay_point
        FOREIGN KEY (relay_point_id) REFERENCES gofp_relay_points(id) ON DELETE CASCADE
);
