-- liquibase formatted sql
-- changeset manfouo-braun:017-link-person-standing-hold
-- comment: D-320 a person whose account is suspended or banned is held out of Link (board entries, alerts, suggestions, rankings). One row while the sanction lasts; lifting it deletes the row, so nothing the person published was ever removed, only masked. Read by joins on the owner or reporter id.
CREATE TABLE IF NOT EXISTS tnt_link.person_standing_hold (
    user_id UUID PRIMARY KEY,
    standing VARCHAR(16) NOT NULL,
    since TIMESTAMPTZ NOT NULL DEFAULT now()
);
-- rollback DROP TABLE IF EXISTS tnt_link.person_standing_hold;
