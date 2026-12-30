-- LA-1ter (D-310): the e-mail typed for the recipient is kept on the delivery need (it was only a transient field, so
-- no recipient account was ever found), and the lookup "the parcels sent to me" gets its indexes.
-- Additive and idempotent.
ALTER TABLE delivery_needs ADD COLUMN IF NOT EXISTS recipient_email VARCHAR(255);
CREATE INDEX IF NOT EXISTS idx_delivery_needs_recipient_email
    ON delivery_needs (lower(btrim(recipient_email))) WHERE recipient_email IS NOT NULL;
CREATE INDEX IF NOT EXISTS idx_deliveries_delivery_need_id ON deliveries (delivery_need_id);
CREATE INDEX IF NOT EXISTS idx_gofp_users_email_lower ON gofp_users (lower(btrim(email)));
