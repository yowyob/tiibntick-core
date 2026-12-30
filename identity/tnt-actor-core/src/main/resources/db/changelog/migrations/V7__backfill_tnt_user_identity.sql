-- liquibase formatted sql
-- Author: MANFOUO Braun
-- changeset manfouo-braun:tnt-actor-007 labels:tnt-actor-core
-- A person is identity-verified as soon as one of their profiles is (D-262 Q19): carry the existing verifications
-- over to the person registry. Only rows still at their initial value are touched, so the script can run again.
UPDATE tnt_actor.tnt_user u
SET identity_kyc_status = 'VERIFIED',
    identity_verified_at = p.at,
    updated_at = now()
FROM (SELECT actor_id, MIN(updated_at) AS at
      FROM (SELECT actor_id, updated_at FROM tnt_actor.deliverer_profiles WHERE kyc_status = 'VERIFIED'
            UNION ALL SELECT actor_id, updated_at FROM tnt_actor.freelancer_profiles WHERE kyc_status = 'VERIFIED'
            UNION ALL SELECT actor_id, updated_at FROM tnt_actor.relay_operator_profiles WHERE kyc_status = 'VERIFIED'
            UNION ALL SELECT actor_id, updated_at FROM tnt_actor.client_profiles WHERE kyc_status = 'VERIFIED') v
      GROUP BY actor_id) p
WHERE u.user_id = p.actor_id AND u.identity_kyc_status = 'PENDING';

UPDATE tnt_actor.tnt_user u
SET identity_kyc_status = 'UNDER_REVIEW', updated_at = now()
WHERE u.identity_kyc_status = 'PENDING' AND u.user_id IN (
      SELECT actor_id FROM tnt_actor.deliverer_profiles WHERE kyc_status = 'UNDER_REVIEW'
      UNION SELECT actor_id FROM tnt_actor.freelancer_profiles WHERE kyc_status = 'UNDER_REVIEW'
      UNION SELECT actor_id FROM tnt_actor.relay_operator_profiles WHERE kyc_status = 'UNDER_REVIEW'
      UNION SELECT actor_id FROM tnt_actor.client_profiles WHERE kyc_status = 'UNDER_REVIEW');

-- rollback UPDATE tnt_actor.tnt_user SET identity_kyc_status = 'PENDING', identity_verified_at = NULL WHERE identity_kyc_status IN ('VERIFIED', 'UNDER_REVIEW');
