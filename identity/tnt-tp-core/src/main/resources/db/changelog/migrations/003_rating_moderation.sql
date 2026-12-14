-- Author: MANFOUO Braun
-- A rating removed by a platform administrator is kept (never deleted) but no longer counts (spec 7.4 L10).
ALTER TABLE tnt_tp_ratings ADD COLUMN IF NOT EXISTS moderated_at TIMESTAMPTZ;
ALTER TABLE tnt_tp_ratings ADD COLUMN IF NOT EXISTS moderation_reason TEXT;
ALTER TABLE tnt_tp_ratings ADD COLUMN IF NOT EXISTS moderated_by UUID;
CREATE INDEX IF NOT EXISTS idx_tnt_tp_ratings_moderated ON tnt_tp_ratings (moderated_at) WHERE moderated_at IS NOT NULL;
