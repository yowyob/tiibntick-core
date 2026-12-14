--liquibase formatted sql
--changeset MANFOUO_Braun:i18n-013-seed-admin-broadcast
--comment: Message broadcast by a platform administrator (title + message).
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.admin.broadcast', 'fr', 'DEFAULT', $i18n${{title}} — {{message}}$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.admin.broadcast', 'en', 'DEFAULT', $i18n${{title}} — {{message}}$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
