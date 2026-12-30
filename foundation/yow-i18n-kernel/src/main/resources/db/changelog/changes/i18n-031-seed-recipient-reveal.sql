--liquibase formatted sql
--changeset MANFOUO_Braun:i18n-031-seed-recipient-reveal
--comment: Message to the recipient of a discreet surprise when the sender's reveal date has come (D-314).
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.reveal', 'fr', 'DEFAULT', $i18n$Un colis vous est destiné{{ref}}, avec ce message : « {{giftMessage}} ». Il vous sera remis bientôt.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.reveal', 'en', 'DEFAULT', $i18n$A parcel is meant for you{{ref}}, with this message: “{{giftMessage}}”. It will be handed to you soon.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
