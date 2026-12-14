--liquibase formatted sql
--changeset MANFOUO_Braun:i18n-012-seed-dispute-notifications
--comment: Dispute notifications (opened, mediator, ruling, compensation, closed, SLA).
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.opened', 'fr', 'DEFAULT', $i18n$Un litige {{ref}} a été ouvert à votre encontre. Consultez-le et répondez.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.opened', 'en', 'DEFAULT', $i18n$A dispute {{ref}} was opened against you. Review it and reply.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.mediator_assigned', 'fr', 'DEFAULT', $i18n$Le litige {{ref}} vous est confié en tant que médiateur.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.mediator_assigned', 'en', 'DEFAULT', $i18n$Dispute {{ref}} is assigned to you as mediator.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.mediator_assigned_party', 'fr', 'DEFAULT', $i18n$Un médiateur a été désigné pour votre litige {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.mediator_assigned_party', 'en', 'DEFAULT', $i18n$A mediator was assigned to your dispute {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.ruling', 'fr', 'DEFAULT', $i18n$Une décision a été rendue sur le litige {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.ruling', 'en', 'DEFAULT', $i18n$A ruling was issued on dispute {{ref}}.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.compensation', 'fr', 'DEFAULT', $i18n$L'indemnisation du litige {{ref}} a été versée ({{amount}}).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.compensation', 'en', 'DEFAULT', $i18n$The compensation for dispute {{ref}} was paid ({{amount}}).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.compensation_party', 'fr', 'DEFAULT', $i18n$Une indemnisation a été versée dans le litige {{ref}} ({{amount}}).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.compensation_party', 'en', 'DEFAULT', $i18n$A compensation was paid in dispute {{ref}} ({{amount}}).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.closed', 'fr', 'DEFAULT', $i18n$Le litige {{ref}} est clos.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.closed', 'en', 'DEFAULT', $i18n$Dispute {{ref}} is closed.$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.sla_breached', 'fr', 'DEFAULT', $i18n$Le délai de traitement du litige {{ref}} est dépassé ({{breach}}).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
INSERT INTO i18n.message (id, namespace, msg_key, language, variant, text, version, updated_by)
VALUES (gen_random_uuid(), 'notify', 'notify.dispute.sla_breached', 'en', 'DEFAULT', $i18n$The handling deadline of dispute {{ref}} is exceeded ({{breach}}).$i18n$, 1, 'seed')
ON CONFLICT (namespace, msg_key, language, variant) DO NOTHING;
