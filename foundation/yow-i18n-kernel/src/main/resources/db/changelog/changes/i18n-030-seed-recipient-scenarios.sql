--liquibase formatted sql
--changeset MANFOUO_Braun:i18n-030-seed-recipient-scenarios
--comment: Messages to the recipient of a parcel, the sender and the failed-delivery chain (D-314, D-315).
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.pickup_code', 'fr', 'DEFAULT', $i18n$Colis{{ref}} : votre code de retrait est {{pickupCode}}. Donnez-le au livreur quand il vient chercher le colis. Le code de livraison est remis directement au destinataire.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.pickup_code', 'en', 'DEFAULT', $i18n$Parcel{{ref}}: your pickup code is {{pickupCode}}. Give it to the courier when he collects the parcel. The delivery code goes straight to the recipient.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.pickup_code', 'fr', 'EMAIL_SUBJECT', $i18n$Votre code de retrait$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.pickup_code', 'en', 'EMAIL_SUBJECT', $i18n$Your pickup code$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.pickup_code', 'fr', 'EMAIL_BODY', $i18n$Colis{{ref}} : votre code de retrait est {{pickupCode}}. Donnez-le au livreur quand il vient chercher le colis. Le code de livraison est remis directement au destinataire.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.handover.pickup_code', 'en', 'EMAIL_BODY', $i18n$Parcel{{ref}}: your pickup code is {{pickupCode}}. Give it to the courier when he collects the parcel. The delivery code goes straight to the recipient.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.incoming', 'fr', 'DEFAULT', $i18n${{sender}} vous envoie un colis{{ref}}. Retrouvez-le dans « Colis à recevoir » : votre code de livraison vous y attend, dans la messagerie du colis. Ne le donnez qu'au livreur, à l'arrivée.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.incoming', 'en', 'DEFAULT', $i18n${{sender}} is sending you a parcel{{ref}}. Find it under “Parcels to receive”: your delivery code is waiting there, in the parcel chat. Give it to the courier only, on arrival.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.incoming', 'fr', 'EMAIL_SUBJECT', $i18n$Un colis arrive pour vous$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.incoming', 'en', 'EMAIL_SUBJECT', $i18n$A parcel is coming for you$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.incoming', 'fr', 'EMAIL_BODY', $i18n${{sender}} vous envoie un colis{{ref}}. Retrouvez-le dans « Colis à recevoir » : votre code de livraison vous y attend, dans la messagerie du colis. Ne le donnez qu'au livreur, à l'arrivée.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.incoming', 'en', 'EMAIL_BODY', $i18n${{sender}} is sending you a parcel{{ref}}. Find it under “Parcels to receive”: your delivery code is waiting there, in the parcel chat. Give it to the courier only, on arrival.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.external', 'fr', 'DEFAULT', $i18n${{sender}} vous envoie un colis{{ref}}. Votre code de livraison : {{deliveryCode}}. Ne le donnez qu'au livreur, à l'arrivée. Suivi : {{trackUrl}}$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.external', 'en', 'DEFAULT', $i18n${{sender}} is sending you a parcel{{ref}}. Your delivery code: {{deliveryCode}}. Give it to the courier only, on arrival. Tracking: {{trackUrl}}$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.external', 'fr', 'EMAIL_SUBJECT', $i18n$Un colis arrive pour vous$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.external', 'en', 'EMAIL_SUBJECT', $i18n$A parcel is coming for you$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.external', 'fr', 'EMAIL_BODY', $i18n${{sender}} vous envoie un colis{{ref}}. Votre code de livraison : {{deliveryCode}}. Ne le donnez qu'au livreur, à l'arrivée. Suivi : {{trackUrl}}$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.external', 'en', 'EMAIL_BODY', $i18n${{sender}} is sending you a parcel{{ref}}. Your delivery code: {{deliveryCode}}. Give it to the courier only, on arrival. Tracking: {{trackUrl}}$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.external_nolink', 'fr', 'DEFAULT', $i18n${{sender}} vous envoie un colis{{ref}}. Votre code de livraison : {{deliveryCode}}. Ne le donnez qu'au livreur, à l'arrivée.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.external_nolink', 'en', 'DEFAULT', $i18n${{sender}} is sending you a parcel{{ref}}. Your delivery code: {{deliveryCode}}. Give it to the courier only, on arrival.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.external_nolink', 'fr', 'EMAIL_SUBJECT', $i18n$Un colis arrive pour vous$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.external_nolink', 'en', 'EMAIL_SUBJECT', $i18n$A parcel is coming for you$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.external_nolink', 'fr', 'EMAIL_BODY', $i18n${{sender}} vous envoie un colis{{ref}}. Votre code de livraison : {{deliveryCode}}. Ne le donnez qu'au livreur, à l'arrivée.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.external_nolink', 'en', 'EMAIL_BODY', $i18n${{sender}} is sending you a parcel{{ref}}. Your delivery code: {{deliveryCode}}. Give it to the courier only, on arrival.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.arriving', 'fr', 'DEFAULT', $i18n$Votre colis{{ref}} arrive : le livreur est en route. Gardez votre code de livraison, à ne donner qu'au livreur.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.arriving', 'en', 'DEFAULT', $i18n$Your parcel{{ref}} is on its way: the courier is coming. Keep your delivery code, to give to the courier only.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.arriving_gift', 'fr', 'DEFAULT', $i18n$Un colis{{ref}} arrive pour vous, avec ce message : « {{giftMessage}} ». Le livreur est en route.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.arriving_gift', 'en', 'DEFAULT', $i18n$A parcel{{ref}} is coming for you, with this message: “{{giftMessage}}”. The courier is on his way.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.sender.code_sent', 'fr', 'DEFAULT', $i18n$Colis{{ref}} : le code de livraison a été envoyé à {{recipient}} ({{channels}}). Vous ne le voyez pas, mais vous pouvez le renvoyer depuis le colis.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.sender.code_sent', 'en', 'DEFAULT', $i18n$Parcel{{ref}}: the delivery code was sent to {{recipient}} ({{channels}}). You do not see it, but you can send it again from the parcel.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.sender.recipient_unreached', 'fr', 'DEFAULT', $i18n$Colis{{ref}} : aucun contact joignable pour {{recipient}}. Le code de livraison ne peut pas lui être envoyé : ajoutez un contact ou remettez-lui le code vous-même.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.sender.recipient_unreached', 'en', 'DEFAULT', $i18n$Parcel{{ref}}: no reachable contact for {{recipient}}. The delivery code cannot be sent: add a contact or hand the code over yourself.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.replaced', 'fr', 'DEFAULT', $i18n$Le colis{{ref}} qui vous était destiné a été redirigé par l'expéditeur. Votre code de livraison n'est plus valable.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.recipient.replaced', 'en', 'DEFAULT', $i18n$The parcel{{ref}} meant for you was redirected by the sender. Your delivery code is no longer valid.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.attempt_failed', 'fr', 'DEFAULT', $i18n$Colis{{ref}} : la remise a échoué, une nouvelle tentative est prévue. Restez joignable.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.attempt_failed', 'en', 'DEFAULT', $i18n$Parcel{{ref}}: the hand-over failed, another attempt is planned. Stay reachable.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.held_at_relay', 'fr', 'DEFAULT', $i18n$Colis{{ref}} : il vous attend au point relais {{relay}} jusqu'au {{until}}. Passez le chercher avec votre code de livraison.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.held_at_relay', 'en', 'DEFAULT', $i18n$Parcel{{ref}}: it waits for you at the relay point {{relay}} until {{until}}. Come and collect it with your delivery code.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.storage_reminder', 'fr', 'DEFAULT', $i18n$Colis{{ref}} : dernier rappel, il attend au point relais {{relay}} jusqu'au {{until}}, puis repart chez l'expéditeur.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.storage_reminder', 'en', 'DEFAULT', $i18n$Parcel{{ref}}: last reminder, it waits at the relay point {{relay}} until {{until}}, then goes back to the sender.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.returned', 'fr', 'DEFAULT', $i18n$Colis{{ref}} : la remise n'a pas pu avoir lieu, il retourne chez l'expéditeur.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.parcel.returned', 'en', 'DEFAULT', $i18n$Parcel{{ref}}: the hand-over could not take place, it goes back to the sender.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
