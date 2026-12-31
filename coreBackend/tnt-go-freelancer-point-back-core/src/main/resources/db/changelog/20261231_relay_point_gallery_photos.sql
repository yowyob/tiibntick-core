-- D-403: a relay point has up to six pictures. The storefront and shop photos keep their own columns; the others are
-- listed here, one stored path per line (same convention as the courier vehicle photos).
ALTER TABLE gofreelancer_relay_point_visuals ADD COLUMN IF NOT EXISTS gallery_photo_urls TEXT;
