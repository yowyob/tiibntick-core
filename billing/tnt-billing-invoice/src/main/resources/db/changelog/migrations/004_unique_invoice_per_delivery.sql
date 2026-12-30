--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-billing-invoice — one live invoice per delivery (audit 2026-12-25, BIL-009)

--changeset tnt-billing-invoice:004 labels:billing-invoice splitStatements:false
-- comment: the "look for it, then insert" of the delivery invoice was racy (Kafka consumer and payment flow). The
-- unique index is created only when the data already satisfies it, so an upgrade of a database that holds duplicates
-- does not fail at start-up: the duplicates are then listed in the log and the index is added once they are settled.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM tnt_invoices WHERE mission_id IS NOT NULL AND status <> 'CANCELLED'
               GROUP BY tenant_id, mission_id HAVING COUNT(*) > 1) THEN
        RAISE WARNING 'tnt_invoices holds several live invoices for one delivery: uq_tnt_invoices_delivery not created';
    ELSE
        CREATE UNIQUE INDEX IF NOT EXISTS uq_tnt_invoices_delivery
            ON tnt_invoices (tenant_id, mission_id) WHERE mission_id IS NOT NULL AND status <> 'CANCELLED';
    END IF;
END $$;
