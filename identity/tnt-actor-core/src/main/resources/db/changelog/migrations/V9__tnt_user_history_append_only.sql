-- liquibase formatted sql
-- Author: MANFOUO Braun
-- changeset manfouo-braun:tnt-actor-user-history-append-only labels:tnt-actor-core splitStatements:false
-- comment: tnt_user_history was only "append-only" by convention (audit 2026-12-25, IDF-024). The history of sanctions
--          and of the identity verification is now protected like the administrator journal (tnt_admin_actions): a row
--          can neither be updated nor deleted, and the table cannot be truncated. Existing rows are untouched.

CREATE OR REPLACE FUNCTION tnt_actor.tnt_user_history_immutable() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'tnt_user_history is append-only: % refused', TG_OP USING ERRCODE = 'restrict_violation';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_tnt_user_history_immutable ON tnt_actor.tnt_user_history;
CREATE TRIGGER trg_tnt_user_history_immutable
    BEFORE UPDATE OR DELETE ON tnt_actor.tnt_user_history
    FOR EACH ROW EXECUTE FUNCTION tnt_actor.tnt_user_history_immutable();

DROP TRIGGER IF EXISTS trg_tnt_user_history_no_truncate ON tnt_actor.tnt_user_history;
CREATE TRIGGER trg_tnt_user_history_no_truncate
    BEFORE TRUNCATE ON tnt_actor.tnt_user_history
    FOR EACH STATEMENT EXECUTE FUNCTION tnt_actor.tnt_user_history_immutable();

-- rollback DROP TRIGGER IF EXISTS trg_tnt_user_history_no_truncate ON tnt_actor.tnt_user_history; DROP TRIGGER IF EXISTS trg_tnt_user_history_immutable ON tnt_actor.tnt_user_history; DROP FUNCTION IF EXISTS tnt_actor.tnt_user_history_immutable();
