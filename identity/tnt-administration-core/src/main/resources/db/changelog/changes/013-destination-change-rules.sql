--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-administration-core — how the fee of a change of place after the pickup is computed (D-342).

--changeset MANFOUO_Braun:admin-013-destination-change-rules
--comment: Reference speed (km/h), ceiling of the road coefficient, minimum fee, and the courier's time to answer (minutes).
ALTER TABLE administration.tnt_platform_options
    ADD COLUMN IF NOT EXISTS dest_change_reference_speed_kmh  INTEGER       NOT NULL DEFAULT 30,
    ADD COLUMN IF NOT EXISTS dest_change_max_road_factor      NUMERIC(4, 2) NOT NULL DEFAULT 2.0,
    ADD COLUMN IF NOT EXISTS dest_change_minimum_fee          NUMERIC(14, 2) NOT NULL DEFAULT 200,
    ADD COLUMN IF NOT EXISTS dest_change_consent_minutes      INTEGER       NOT NULL DEFAULT 30;
--rollback ALTER TABLE administration.tnt_platform_options DROP COLUMN IF EXISTS dest_change_reference_speed_kmh, DROP COLUMN IF EXISTS dest_change_max_road_factor, DROP COLUMN IF EXISTS dest_change_minimum_fee, DROP COLUMN IF EXISTS dest_change_consent_minutes;
