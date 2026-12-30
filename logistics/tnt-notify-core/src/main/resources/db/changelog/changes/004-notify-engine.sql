--liquibase formatted sql
--changeset MANFOUO_Braun:notify-004-engine
--comment: Automatic sending system (LA-2, D-264/D-265/D-273): durable outbox with retries and scheduled messages, rules catalogue, global settings (sobriety, retries, switches). A secret (handover code) is never stored in the outbox.

CREATE TABLE IF NOT EXISTS notify_settings (
    id                       SMALLINT PRIMARY KEY CHECK (id = 1),
    enabled                  BOOLEAN      NOT NULL DEFAULT TRUE,
    channels_off             VARCHAR(120) NOT NULL DEFAULT '',
    quiet_enabled            BOOLEAN      NOT NULL DEFAULT TRUE,
    quiet_start_hour         SMALLINT     NOT NULL DEFAULT 22 CHECK (quiet_start_hour BETWEEN 0 AND 23),
    quiet_end_hour           SMALLINT     NOT NULL DEFAULT 6  CHECK (quiet_end_hour BETWEEN 0 AND 23),
    zone                     VARCHAR(40)  NOT NULL DEFAULT 'Africa/Douala',
    hourly_cap               INTEGER      NOT NULL DEFAULT 20 CHECK (hourly_cap >= 0),
    burst_threshold          INTEGER      NOT NULL DEFAULT 3  CHECK (burst_threshold >= 0),
    burst_window_seconds     INTEGER      NOT NULL DEFAULT 300 CHECK (burst_window_seconds >= 0),
    dedupe_seconds           INTEGER      NOT NULL DEFAULT 30 CHECK (dedupe_seconds >= 0),
    max_attempts             INTEGER      NOT NULL DEFAULT 6  CHECK (max_attempts BETWEEN 1 AND 20),
    backoff_seconds          INTEGER      NOT NULL DEFAULT 30 CHECK (backoff_seconds BETWEEN 1 AND 3600),
    failure_alert_percent    INTEGER      NOT NULL DEFAULT 30 CHECK (failure_alert_percent BETWEEN 1 AND 100),
    failure_alert_min_volume INTEGER      NOT NULL DEFAULT 10 CHECK (failure_alert_min_volume >= 1),
    updated_at               TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_by               UUID
);
INSERT INTO notify_settings (id) VALUES (1) ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS notify_rules (
    event_key      VARCHAR(160) PRIMARY KEY,
    enabled        BOOLEAN      NOT NULL DEFAULT TRUE,
    kind           VARCHAR(12),
    channels_csv   VARCHAR(120),
    bypass_quiet   BOOLEAN      NOT NULL DEFAULT FALSE,
    dedupe_seconds INTEGER,
    description    VARCHAR(300),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_by     UUID,
    CONSTRAINT ck_notify_rules_kind CHECK (kind IS NULL OR kind IN ('LIVE', 'INFO', 'IMPORTANT', 'CRITICAL', 'SECRET'))
);

CREATE TABLE IF NOT EXISTS notify_outbox (
    id             UUID PRIMARY KEY,
    audience       VARCHAR(8)   NOT NULL,
    user_id        UUID,
    template_key   VARCHAR(160) NOT NULL,
    notify_kind    VARCHAR(12)  NOT NULL,
    payload        TEXT,
    status         VARCHAR(12)  NOT NULL,
    attempts       INTEGER      NOT NULL DEFAULT 0,
    available_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    sent_at        TIMESTAMPTZ,
    sent_channels  VARCHAR(120),
    last_error     VARCHAR(500),
    hold_reason    VARCHAR(20),
    dedupe_key     VARCHAR(300),
    group_key      VARCHAR(300),
    schedule_key   VARCHAR(200),
    tracked        BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT ck_notify_outbox_audience CHECK (audience IN ('USER', 'ADDRESS')),
    CONSTRAINT ck_notify_outbox_status CHECK (status IN ('PENDING', 'SENDING', 'RETRY', 'HELD', 'GROUPED', 'SCHEDULED',
                                                       'SENT', 'DEAD', 'CANCELLED', 'SUPPRESSED', 'MERGED'))
);
CREATE INDEX IF NOT EXISTS ix_notify_outbox_due ON notify_outbox (status, available_at)
    WHERE status IN ('PENDING', 'RETRY', 'HELD', 'GROUPED', 'SCHEDULED', 'SENDING');
CREATE INDEX IF NOT EXISTS ix_notify_outbox_user ON notify_outbox (user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS ix_notify_outbox_dedupe ON notify_outbox (dedupe_key, created_at DESC) WHERE dedupe_key IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS ux_notify_outbox_schedule ON notify_outbox (schedule_key)
    WHERE schedule_key IS NOT NULL AND status = 'SCHEDULED';

--rollback DROP TABLE IF EXISTS notify_outbox; DROP TABLE IF EXISTS notify_rules; DROP TABLE IF EXISTS notify_settings;
