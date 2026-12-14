--liquibase formatted sql
--changeset MANFOUO_Braun:i18n-010-seed-handover-recipient-code
--comment: The delivery code alone, sent to the recipient of a parcel (who has no account) by WhatsApp and SMS.
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.recipient_code', 'fr', 'DEFAULT', $i18n$TiiBnTick{{ref}} : votre code de livraison est {{deliveryCode}}. Donnez-le au livreur à la remise du colis, à personne d'autre.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.recipient_code', 'en', 'DEFAULT', $i18n$TiiBnTick{{ref}}: your delivery code is {{deliveryCode}}. Give it to the courier when you receive the parcel, to nobody else.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
