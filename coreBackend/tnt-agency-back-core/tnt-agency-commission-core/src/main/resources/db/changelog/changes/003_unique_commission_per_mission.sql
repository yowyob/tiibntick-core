--liquibase formatted sql
--changeset tnt-core:003_unique_commission_per_mission splitStatements:false
--comment: One commission per mission and deliverer (audit 2026-12-25, LMA-026). Created only when the table holds no duplicate yet, so that an existing database still starts; the service looks for an existing commission in any case.

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM agency_commercial.commission_records WHERE mission_id IS NOT NULL
                   GROUP BY tenant_id, mission_id, deliverer_id HAVING count(*) > 1) THEN
        CREATE UNIQUE INDEX IF NOT EXISTS uq_agency_commercial_commission_mission_deliverer
            ON agency_commercial.commission_records (tenant_id, mission_id, deliverer_id) WHERE mission_id IS NOT NULL;
    ELSE
        RAISE WARNING 'commission_records holds several commissions for one mission and deliverer: unique index not created';
    END IF;
END $$;

--rollback DROP INDEX IF EXISTS agency_commercial.uq_agency_commercial_commission_mission_deliverer;
