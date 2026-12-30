--liquibase formatted sql
--changeset MANFOUO_Braun:i18n-016-seed-notify-matrix
--comment: Texts (fr + en) of the notification matrix lines closed by LA-2 follow-up: Go inbox events, generic account welcome, sanctions and identity verification of a person, wallet withdrawal.
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.candidate.applied', 'fr', 'DEFAULT', $i18n${{name}} a postulé à votre course {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.candidate.applied', 'en', 'DEFAULT', $i18n${{name}} applied to your delivery {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.candidate.applied_price', 'fr', 'DEFAULT', $i18n${{name}} a postulé à votre course {{ref}} pour {{price}} XAF.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.candidate.applied_price', 'en', 'DEFAULT', $i18n${{name}} applied to your delivery {{ref}} for {{price}} XAF.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.candidate.applied_anon', 'fr', 'DEFAULT', $i18n$Un livreur a postulé à votre course {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.candidate.applied_anon', 'en', 'DEFAULT', $i18n$A courier applied to your delivery {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.candidate.applied_anon_price', 'fr', 'DEFAULT', $i18n$Un livreur a postulé à votre course {{ref}} pour {{price}} XAF.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.candidate.applied_anon_price', 'en', 'DEFAULT', $i18n$A courier applied to your delivery {{ref}} for {{price}} XAF.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.course.offered', 'fr', 'DEFAULT', $i18n$Une course vous est proposée : {{from}} → {{to}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.course.offered', 'en', 'DEFAULT', $i18n$A delivery is offered to you: {{from}} → {{to}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.course.offered_price', 'fr', 'DEFAULT', $i18n$Une course vous est proposée : {{from}} → {{to}}, {{price}} XAF.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.course.offered_price', 'en', 'DEFAULT', $i18n$A delivery is offered to you: {{from}} → {{to}}, {{price}} XAF.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.course.accepted', 'fr', 'DEFAULT', $i18n${{name}} a accepté votre course {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.course.accepted', 'en', 'DEFAULT', $i18n${{name}} accepted your delivery {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.course.accepted_anon', 'fr', 'DEFAULT', $i18n$Le livreur a accepté votre course {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.course.accepted_anon', 'en', 'DEFAULT', $i18n$The courier accepted your delivery {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.course.selected', 'fr', 'DEFAULT', $i18n$Vous avez été choisi pour la course {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.course.selected', 'en', 'DEFAULT', $i18n$You have been chosen for delivery {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.invitation.declined', 'fr', 'DEFAULT', $i18n${{name}} a décliné la course {{ref}} : choisissez un autre livreur.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.invitation.declined', 'en', 'DEFAULT', $i18n${{name}} declined delivery {{ref}}: choose another courier.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.invitation.declined_anon', 'fr', 'DEFAULT', $i18n$Le livreur a décliné la course {{ref}} : choisissez un autre livreur.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.invitation.declined_anon', 'en', 'DEFAULT', $i18n$The courier declined delivery {{ref}}: choose another courier.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.invitation.expired', 'fr', 'DEFAULT', $i18n$L'invitation pour la course {{ref}} a expiré sans réponse : choisissez un autre livreur.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.invitation.expired', 'en', 'DEFAULT', $i18n$The invitation for delivery {{ref}} expired unanswered: choose another courier.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.relay.incoming', 'fr', 'DEFAULT', $i18n$Un colis va arriver à votre relais : réf. {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.relay.incoming', 'en', 'DEFAULT', $i18n$A parcel is about to arrive at your relay point: ref. {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.parcel.picked_up', 'fr', 'DEFAULT', $i18n$Votre colis {{ref}} a été récupéré et est en route.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.parcel.picked_up', 'en', 'DEFAULT', $i18n$Your parcel {{ref}} has been picked up and is on its way.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.parcel.at_relay', 'fr', 'DEFAULT', $i18n$Votre colis {{ref}} est au relais {{relay}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.parcel.at_relay', 'en', 'DEFAULT', $i18n$Your parcel {{ref}} is at relay point {{relay}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.parcel.at_relay_anon', 'fr', 'DEFAULT', $i18n$Votre colis {{ref}} est au relais.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.parcel.at_relay_anon', 'en', 'DEFAULT', $i18n$Your parcel {{ref}} is at the relay point.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.relay.parcel_received', 'fr', 'DEFAULT', $i18n$Colis {{ref}} reçu, en attente de retrait.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.relay.parcel_received', 'en', 'DEFAULT', $i18n$Parcel {{ref}} received, waiting to be collected.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.parcel.handed_over', 'fr', 'DEFAULT', $i18n$Le colis {{ref}} a été remis.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.parcel.handed_over', 'en', 'DEFAULT', $i18n$Parcel {{ref}} has been handed over.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.relay.full', 'fr', 'DEFAULT', $i18n$Votre relais est plein.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.relay.full', 'en', 'DEFAULT', $i18n$Your relay point is full.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.relay.full_capacity', 'fr', 'DEFAULT', $i18n$Votre relais est plein ({{capacity}} colis).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.relay.full_capacity', 'en', 'DEFAULT', $i18n$Your relay point is full ({{capacity}} parcels).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.relay.chosen_full', 'fr', 'DEFAULT', $i18n$Le relais {{relay}} est plein : choisissez un autre relais ou faites livrer à l'adresse (colis {{ref}}).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.relay.chosen_full', 'en', 'DEFAULT', $i18n$Relay point {{relay}} is full: choose another relay point or have it delivered to the address (parcel {{ref}}).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.relay.chosen_full_anon', 'fr', 'DEFAULT', $i18n$Le relais choisi est plein : choisissez un autre relais ou faites livrer à l'adresse (colis {{ref}}).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.gofp.inbox.relay.chosen_full_anon', 'en', 'DEFAULT', $i18n$The chosen relay point is full: choose another relay point or have it delivered to the address (parcel {{ref}}).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.welcome', 'fr', 'DEFAULT', $i18n$Bienvenue sur TiiBnTick ! Créez votre profil pour commencer.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.welcome', 'en', 'DEFAULT', $i18n$Welcome to TiiBnTick! Create your profile to get started.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.standing.suspension_ended', 'fr', 'DEFAULT', $i18n$Votre suspension est terminée : votre compte est de nouveau actif.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.standing.suspension_ended', 'en', 'DEFAULT', $i18n$Your suspension has ended: your account is active again.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.identity.reset', 'fr', 'DEFAULT', $i18n$Votre vérification d'identité est remise en attente.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.user.identity.reset', 'en', 'DEFAULT', $i18n$Your identity verification is back to pending.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.wallet.withdrawal.done', 'fr', 'DEFAULT', $i18n$Votre retrait de {{amount}} {{currency}} vers le {{phone}} a été demandé.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.wallet.withdrawal.done', 'en', 'DEFAULT', $i18n$Your withdrawal of {{amount}} {{currency}} to {{phone}} has been requested.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
