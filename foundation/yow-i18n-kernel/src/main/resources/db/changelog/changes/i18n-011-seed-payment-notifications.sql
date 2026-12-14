--liquibase formatted sql
--changeset MANFOUO_Braun:i18n-011-seed-payment-notifications
--comment: Money notifications of a delivery escrow (held, released, refunded, frozen).
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.payment.held', 'fr', 'DEFAULT', $i18n$Le paiement de {{amount}} {{currency}} est sécurisé pour votre livraison : vous pouvez la réaliser.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.payment.held', 'en', 'DEFAULT', $i18n$The payment of {{amount}} {{currency}} is secured for your delivery: you can carry it out.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.payment.released', 'fr', 'DEFAULT', $i18n$Vous avez reçu {{amount}} {{currency}} pour votre livraison.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.payment.released', 'en', 'DEFAULT', $i18n$You received {{amount}} {{currency}} for your delivery.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.payment.released_payer', 'fr', 'DEFAULT', $i18n$Le paiement de {{amount}} {{currency}} a été remis au livreur.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.payment.released_payer', 'en', 'DEFAULT', $i18n$The payment of {{amount}} {{currency}} was handed to the courier.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.payment.refunded', 'fr', 'DEFAULT', $i18n${{amount}} {{currency}} vous ont été remboursés.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.payment.refunded', 'en', 'DEFAULT', $i18n${{amount}} {{currency}} were refunded to you.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.payment.refunded_courier', 'fr', 'DEFAULT', $i18n$Le paiement de {{amount}} {{currency}} de votre livraison a été remboursé au client.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.payment.refunded_courier', 'en', 'DEFAULT', $i18n$The payment of {{amount}} {{currency}} for your delivery was refunded to the client.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.payment.frozen', 'fr', 'DEFAULT', $i18n$Le paiement de {{amount}} {{currency}} est gelé le temps d'un incident ou d'un litige sur la livraison.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.payment.frozen', 'en', 'DEFAULT', $i18n$The payment of {{amount}} {{currency}} is frozen while an incident or a dispute on the delivery is handled.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
