--liquibase formatted sql
--changeset tnt-core:003_unique_invoice_per_mission splitStatements:false
--comment: One invoice per mission and one reference per tenant (audit 2026-12-25, LMA-023). The indexes are created only when the table holds no duplicate yet, so that an existing database still starts; the service checks for an existing invoice in any case.

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM agency_commercial.invoice_records GROUP BY tenant_id, mission_id HAVING count(*) > 1) THEN
        CREATE UNIQUE INDEX IF NOT EXISTS uq_agency_commercial_invoice_mission
            ON agency_commercial.invoice_records (tenant_id, mission_id);
    ELSE
        RAISE WARNING 'invoice_records holds several invoices for one mission: unique index uq_agency_commercial_invoice_mission not created';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM agency_commercial.invoice_records GROUP BY tenant_id, reference HAVING count(*) > 1) THEN
        CREATE UNIQUE INDEX IF NOT EXISTS uq_agency_commercial_invoice_reference
            ON agency_commercial.invoice_records (tenant_id, reference);
    ELSE
        RAISE WARNING 'invoice_records holds duplicate references: unique index uq_agency_commercial_invoice_reference not created';
    END IF;
END $$;

--rollback DROP INDEX IF EXISTS agency_commercial.uq_agency_commercial_invoice_mission;
--rollback DROP INDEX IF EXISTS agency_commercial.uq_agency_commercial_invoice_reference;
