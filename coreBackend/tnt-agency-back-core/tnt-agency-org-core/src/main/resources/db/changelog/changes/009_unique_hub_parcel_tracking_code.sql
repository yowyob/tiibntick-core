--liquibase formatted sql
--changeset agency-org:009_unique_hub_parcel_tracking_code splitStatements:false
--comment: Audit 2026-12-25, REA-010. One tracking code per tenant. Created only when the data already satisfies it, so that an upgrade over old 4-digit codes that collided does not stop the start-up (the warning lists the situation).
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM agency_org.hub_parcel_records GROUP BY tenant_id, tracking_code HAVING COUNT(*) > 1) THEN
        RAISE WARNING 'hub_parcel_records holds duplicate tracking codes: uq_hub_parcel_tenant_tracking not created';
    ELSE
        CREATE UNIQUE INDEX IF NOT EXISTS uq_hub_parcel_tenant_tracking
            ON agency_org.hub_parcel_records (tenant_id, tracking_code);
    END IF;
END $$;
