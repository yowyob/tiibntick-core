--liquibase formatted sql
--changeset tiibntick:004_vehicle_photos
--comment: D-403 — a vehicle has up to six pictures: their URLs (from the media upload), one per line

ALTER TABLE agency_fleet.vehicles ADD COLUMN IF NOT EXISTS photo_urls TEXT;
