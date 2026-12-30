--liquibase formatted sql
--changeset MANFOUO_Braun:i18n-017-seed-user-standing
--comment: Messages to a person whose standing (restricted, suspended, banned, lifted) or identity verification (verified, rejected) changed (LA-3, D-290).
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.standing.restricted', 'fr', 'DEFAULT', $i18n$Votre compte TiiBnTick est restreint : vous pouvez le consulter, mais plus créer ni modifier. Motif : {{reason}}. Pour en discuter, écrivez au support depuis l'application.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.standing.restricted', 'en', 'DEFAULT', $i18n$Your TiiBnTick account is restricted: you can still view it, but no longer create or change anything. Reason: {{reason}}. To discuss it, write to support from the app.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.standing.restricted_until', 'fr', 'DEFAULT', $i18n$Votre compte TiiBnTick est restreint jusqu'au {{until}} : vous pouvez le consulter, mais plus créer ni modifier. Motif : {{reason}}. Pour en discuter, écrivez au support depuis l'application.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.standing.restricted_until', 'en', 'DEFAULT', $i18n$Your TiiBnTick account is restricted until {{until}}: you can still view it, but no longer create or change anything. Reason: {{reason}}. To discuss it, write to support from the app.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.standing.suspended', 'fr', 'DEFAULT', $i18n$Votre compte TiiBnTick est suspendu. Motif : {{reason}}. Pour en discuter, écrivez au support depuis l'application.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.standing.suspended', 'en', 'DEFAULT', $i18n$Your TiiBnTick account is suspended. Reason: {{reason}}. To discuss it, write to support from the app.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.standing.suspended_until', 'fr', 'DEFAULT', $i18n$Votre compte TiiBnTick est suspendu jusqu'au {{until}}. Motif : {{reason}}. Pour en discuter, écrivez au support depuis l'application.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.standing.suspended_until', 'en', 'DEFAULT', $i18n$Your TiiBnTick account is suspended until {{until}}. Reason: {{reason}}. To discuss it, write to support from the app.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.standing.banned', 'fr', 'DEFAULT', $i18n$Votre compte TiiBnTick est banni. Motif : {{reason}}. Pour contester cette décision, écrivez au support depuis l'application.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.standing.banned', 'en', 'DEFAULT', $i18n$Your TiiBnTick account is banned. Reason: {{reason}}. To contest this decision, write to support from the app.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.standing.lifted', 'fr', 'DEFAULT', $i18n$Votre compte TiiBnTick est de nouveau actif : vous pouvez l'utiliser normalement.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.standing.lifted', 'en', 'DEFAULT', $i18n$Your TiiBnTick account is active again: you can use it normally.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.identity.verified', 'fr', 'DEFAULT', $i18n$Votre identité est vérifiée. Les fonctions qui l'exigent vous sont ouvertes.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.identity.verified', 'en', 'DEFAULT', $i18n$Your identity is verified. The features that require it are now open to you.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.identity.rejected', 'fr', 'DEFAULT', $i18n$Votre vérification d'identité n'a pas été acceptée. Ouvrez l'application pour en voir la raison et envoyer une nouvelle pièce.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.identity.rejected', 'en', 'DEFAULT', $i18n$Your identity verification was not accepted. Open the app to see why and send a new document.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
