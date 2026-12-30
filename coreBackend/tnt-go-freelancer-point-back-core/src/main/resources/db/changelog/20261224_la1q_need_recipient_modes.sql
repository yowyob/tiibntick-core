-- D-314/D-315: how the sender designates the recipient (SELF, ACCOUNT, EXTERNAL, SURPRISE_DISCREET, SURPRISE_SILENT,
-- NO_CONTACT), the chosen account, the surprise reveal date and gift message; and the immutable journal of the changes
-- of recipient (before and after the pick-up, with the extra fee of a change after it). Additive and idempotent.
ALTER TABLE delivery_needs ADD COLUMN IF NOT EXISTS recipient_mode    VARCHAR(24);
ALTER TABLE delivery_needs ADD COLUMN IF NOT EXISTS recipient_user_id UUID;
ALTER TABLE delivery_needs ADD COLUMN IF NOT EXISTS reveal_at         TIMESTAMPTZ;
ALTER TABLE delivery_needs ADD COLUMN IF NOT EXISTS gift_message      VARCHAR(500);
ALTER TABLE delivery_needs ADD COLUMN IF NOT EXISTS recipient_language    VARCHAR(8);
ALTER TABLE delivery_needs ADD COLUMN IF NOT EXISTS recipient_informed_at  TIMESTAMPTZ;
ALTER TABLE delivery_needs ADD COLUMN IF NOT EXISTS arrival_notified_at    TIMESTAMPTZ;
CREATE INDEX IF NOT EXISTS idx_delivery_needs_recipient_user ON delivery_needs (recipient_user_id)
    WHERE recipient_user_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_delivery_needs_recipient_phone ON delivery_needs (btrim(recipient_phone))
    WHERE recipient_phone IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_delivery_needs_announcement ON delivery_needs (announcement_id)
    WHERE announcement_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_gofp_users_phone_last9
    ON gofp_users (right(regexp_replace(coalesce(phone, ''), '\D', '', 'g'), 9));

CREATE TABLE IF NOT EXISTS gofp_recipient_changes (
    id                UUID PRIMARY KEY,
    delivery_need_id  UUID        NOT NULL,
    delivery_id       UUID,
    changed_by        UUID        NOT NULL,
    changed_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    phase             VARCHAR(16) NOT NULL,           -- BEFORE_PICKUP | AFTER_PICKUP
    kind              VARCHAR(24) NOT NULL,           -- CONTACT | ADDRESS | MODE | RELAY_TARGET
    before_snapshot   TEXT        NOT NULL,
    after_snapshot    TEXT        NOT NULL,
    fee_amount        NUMERIC(14, 2) NOT NULL DEFAULT 0,
    fee_currency      VARCHAR(8)  NOT NULL DEFAULT 'XAF',
    fee_status        VARCHAR(16) NOT NULL DEFAULT 'NONE',   -- NONE | DUE | PAID | WAIVED
    courier_consent   VARCHAR(16) NOT NULL DEFAULT 'NOT_NEEDED', -- NOT_NEEDED | PENDING | ACCEPTED | REFUSED
    note              VARCHAR(500)
);
CREATE INDEX IF NOT EXISTS idx_gofp_recipient_changes_need ON gofp_recipient_changes (delivery_need_id, changed_at);
