--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-billing-invoice — the reference of the payment that settled an invoice is kept on the invoice
-- (audit 2026-12-25, BIL-021).

--changeset tnt-billing-invoice:006 labels:billing-invoice splitStatements:false
-- comment: additive and nullable; invoices paid before this change have no reference.
ALTER TABLE tnt_invoices ADD COLUMN IF NOT EXISTS payment_ref VARCHAR(120);
-- rollback ALTER TABLE tnt_invoices DROP COLUMN IF EXISTS payment_ref;
