--liquibase formatted sql
--changeset MANFOUO_Braun:notify-005-consumed-events
--comment: Events already turned into a message by a notify consumer (tnt.user.* sanctions and identity, LA-3), so that a redelivery or a manual replay never sends the same message twice. Only the event id and its topic are kept, never a parameter.

CREATE TABLE IF NOT EXISTS notify_consumed_events (
    event_id   UUID         PRIMARY KEY,
    topic      VARCHAR(160) NOT NULL,
    handled_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS ix_notify_consumed_events_at ON notify_consumed_events (handled_at);

--rollback DROP TABLE IF EXISTS notify_consumed_events;
