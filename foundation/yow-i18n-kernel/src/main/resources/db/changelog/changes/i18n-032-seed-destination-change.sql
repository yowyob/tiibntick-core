--liquibase formatted sql
--changeset MANFOUO_Braun:i18n-032-seed-destination-change
--comment: Messages of the change of place after the pickup (D-342): request to the courier, answers to the sender, new place to the recipient.
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.destination.change.requested', 'fr', 'DEFAULT', $i18n$Demande de changement de lieu pour le colis{{ref}} : l'expéditeur veut l'envoyer à {{place}}. Supplément prévu : {{fee}} {{currency}}. Répondez avant {{until}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.destination.change.requested', 'en', 'DEFAULT', $i18n$Change of place requested for parcel{{ref}}: the sender wants it sent to {{place}}. Expected supplement: {{fee}} {{currency}}. Answer before {{until}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.destination.change.accepted', 'fr', 'DEFAULT', $i18n$Le livreur a accepté d'envoyer votre colis à {{place}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.destination.change.accepted', 'en', 'DEFAULT', $i18n$The courier agreed to send your parcel to {{place}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.destination.change.refused', 'fr', 'DEFAULT', $i18n$Le livreur a refusé de changer le lieu ({{place}}) : le colis suit sa destination d'origine.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.destination.change.refused', 'en', 'DEFAULT', $i18n$The courier refused the change of place ({{place}}): the parcel keeps its original destination.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.destination.change.expired', 'fr', 'DEFAULT', $i18n$Le livreur n'a pas répondu à temps pour {{place}} : la destination reste la même.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.destination.change.expired', 'en', 'DEFAULT', $i18n$The courier did not answer in time for {{place}}: the destination stays the same.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.destination.change.cancelled', 'fr', 'DEFAULT', $i18n$L'expéditeur a retiré sa demande de changement vers {{place}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.destination.change.cancelled', 'en', 'DEFAULT', $i18n$The sender withdrew the request to change the place to {{place}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.place_changed', 'fr', 'DEFAULT', $i18n$Le colis{{ref}} ira finalement à : {{place}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.place_changed', 'en', 'DEFAULT', $i18n$The parcel{{ref}} will now go to: {{place}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
