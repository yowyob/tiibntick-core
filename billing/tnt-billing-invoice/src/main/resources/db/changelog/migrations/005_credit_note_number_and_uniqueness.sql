--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-billing-invoice — credit notes get a sequential number, an author and at most one live note per invoice
-- (audit 2026-12-25, BIL-007; decision D-358: one credit note per invoice, issued by the administrator).

--changeset tnt-billing-invoice:005 labels:billing-invoice splitStatements:false
-- comment: additive; the unique index is created only when the data already satisfies it, so an upgrade of a database that holds several notes for one invoice does not fail at start-up (the duplicates are then settled by hand).
ALTER TABLE tnt_credit_notes ADD COLUMN IF NOT EXISTS number    VARCHAR(40);
ALTER TABLE tnt_credit_notes ADD COLUMN IF NOT EXISTS issued_by UUID;
CREATE UNIQUE INDEX IF NOT EXISTS uq_tnt_credit_notes_number ON tnt_credit_notes (tenant_id, number) WHERE number IS NOT NULL;
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM tnt_credit_notes WHERE status <> 'CANCELLED'
               GROUP BY original_invoice_id HAVING COUNT(*) > 1) THEN
        RAISE WARNING 'tnt_credit_notes: several live credit notes for one invoice; unique index uq_tnt_credit_notes_invoice not created';
    ELSE
        CREATE UNIQUE INDEX IF NOT EXISTS uq_tnt_credit_notes_invoice ON tnt_credit_notes (original_invoice_id) WHERE status <> 'CANCELLED';
    END IF;
END $$;
-- rollback DROP INDEX IF EXISTS uq_tnt_credit_notes_invoice; DROP INDEX IF EXISTS uq_tnt_credit_notes_number; ALTER TABLE tnt_credit_notes DROP COLUMN IF EXISTS issued_by; ALTER TABLE tnt_credit_notes DROP COLUMN IF EXISTS number;
