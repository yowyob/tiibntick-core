--liquibase formatted sql
--changeset MANFOUO_Braun:i18n-014-seed-link-notifications
--comment: Link notifications (courier near, relay-point pooling reminders, challenge completed).
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.link.courier_near', 'fr', 'DEFAULT', $i18n$Votre livreur est à moins de {{meters}} m de l'adresse de livraison (colis {{deliveryId}}).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.link.courier_near', 'en', 'DEFAULT', $i18n$Your courier is within {{meters}} m of the delivery address (parcel {{deliveryId}}).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.link.courier_arriving', 'fr', 'DEFAULT', $i18n$Votre livreur arrive : il est à moins de {{meters}} m de l'adresse de livraison (colis {{deliveryId}}).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.link.courier_arriving', 'en', 'DEFAULT', $i18n$Your courier is arriving: within {{meters}} m of the delivery address (parcel {{deliveryId}}).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.link.pooling_confirm_deposit', 'fr', 'DEFAULT', $i18n$Vous êtes au relais {{hub}} : confirmez le dépôt du colis pour le passer à l'autre livreur.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.link.pooling_confirm_deposit', 'en', 'DEFAULT', $i18n$You are at relay point {{hub}}: confirm the parcel deposit to hand it over to the other courier.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.link.pooling_parcel_waiting', 'fr', 'DEFAULT', $i18n$Un colis vous attend au relais {{hub}} : confirmez sa réception pour le prendre en charge.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.link.pooling_parcel_waiting', 'en', 'DEFAULT', $i18n$A parcel is waiting for you at relay point {{hub}}: confirm its reception to take it over.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.link.challenge_completed', 'fr', 'DEFAULT', $i18n$Défi relevé : « {{title}} ». Vous gagnez {{points}} points.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.link.challenge_completed', 'en', 'DEFAULT', $i18n$Challenge completed: "{{title}}". You earn {{points}} points.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
