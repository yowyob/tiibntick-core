--liquibase formatted sql
--changeset MANFOUO_Braun:i18n-009-seed-handover-codes-ready
--comment: Neutral mobile push that announces the handover codes without ever carrying them (a push shows on a locked phone).
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.codes_ready', 'fr', 'DEFAULT', $i18n$Vos codes de remise sont prêts — ouvrez TiiBnTick pour les voir.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.codes_ready', 'en', 'DEFAULT', $i18n$Your handover codes are ready — open TiiBnTick to see them.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
