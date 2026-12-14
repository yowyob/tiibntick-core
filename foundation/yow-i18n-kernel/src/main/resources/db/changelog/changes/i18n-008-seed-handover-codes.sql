--liquibase formatted sql
--changeset MANFOUO_Braun:i18n-008-seed-handover-codes
--comment: The pickup and delivery codes are sent to the owner of the request when the courier is elected: in-app text and e-mail (subject + body), fr/en, rendered in the language of the recipient's account.
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.codes', 'fr', 'DEFAULT', $i18n$Codes de remise{{ref}}

Code de retrait : {{pickupCode}} — à donner au livreur quand il prend le colis.
Code de livraison : {{deliveryCode}} — à transmettre au destinataire, qui le donne au livreur à la remise.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.codes', 'fr', 'EMAIL_SUBJECT', $i18n$TiiBnTick — vos codes de remise{{ref}}$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.codes', 'fr', 'EMAIL_BODY', $i18n$Votre livreur est choisi.

Code de retrait : {{pickupCode}} — à donner au livreur quand il prend le colis.
Code de livraison : {{deliveryCode}} — à transmettre au destinataire, qui le donne au livreur à la remise.

Ne communiquez ces codes qu'aux personnes concernées.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.codes', 'en', 'DEFAULT', $i18n$Handover codes{{ref}}

Pickup code: {{pickupCode}} — give it to the courier when they take the parcel.
Delivery code: {{deliveryCode}} — pass it on to the recipient, who gives it to the courier at hand-over.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.codes', 'en', 'EMAIL_SUBJECT', $i18n$TiiBnTick — your handover codes{{ref}}$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.codes', 'en', 'EMAIL_BODY', $i18n$Your courier is chosen.

Pickup code: {{pickupCode}} — give it to the courier when they take the parcel.
Delivery code: {{deliveryCode}} — pass it on to the recipient, who gives it to the courier at hand-over.

Share these codes only with the people concerned.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
