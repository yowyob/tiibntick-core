--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-administration-core — two delivery attempts by default instead of three (D-315, maintainer answer of 2026-12-24).

--changeset MANFOUO_Braun:admin-010-delivery-attempts-default-two
--comment: New default of 2 attempts; the platform row is moved only when no administrator ever chose its value (updated_by is null).
ALTER TABLE administration.tnt_delivery_thresholds ALTER COLUMN max_delivery_attempts SET DEFAULT 2;
UPDATE administration.tnt_delivery_thresholds SET max_delivery_attempts = 2
 WHERE id = 'PLATFORM' AND max_delivery_attempts = 3 AND updated_by IS NULL;
--rollback ALTER TABLE administration.tnt_delivery_thresholds ALTER COLUMN max_delivery_attempts SET DEFAULT 3;
