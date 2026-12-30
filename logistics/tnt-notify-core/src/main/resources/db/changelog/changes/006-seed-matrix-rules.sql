--liquibase formatted sql
--changeset MANFOUO_Braun:notify-006-seed-matrix-rules
--comment: Rules catalogue lines of the notification matrix (D-280): the profile welcome is an INFO message that also goes by e-mail when the address is known (the engine owns its retries). Re-runnable: an administrator's edit of the line is kept.
INSERT INTO notify_rules (event_key, enabled, kind, channels_csv, bypass_quiet, dedupe_seconds, description)
VALUES ('notify.profile.created.*', TRUE, 'INFO', 'IN_APP,WEBSOCKET,EMAIL', FALSE, NULL,
        'Profile welcome: inbox, live and e-mail (when the address is known)')
ON CONFLICT (event_key) DO NOTHING;

--rollback DELETE FROM notify_rules WHERE event_key = 'notify.profile.created.*' AND updated_by IS NULL;
