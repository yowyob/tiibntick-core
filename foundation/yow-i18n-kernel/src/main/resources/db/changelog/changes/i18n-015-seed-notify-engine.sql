--liquibase formatted sql
--changeset MANFOUO_Braun:i18n-015-seed-notify-engine
--comment: Digest that replaces a burst of identical notifications (LA-2 sending system).
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.digest', 'fr', 'DEFAULT', $i18n$Vous avez reçu {{count}} notifications du même type. Ouvrez l'application pour les consulter.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.digest', 'en', 'DEFAULT', $i18n$You received {{count}} notifications of the same kind. Open the app to read them.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
