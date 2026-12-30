--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-inventory-core — the stock quantities are exact decimals (D-381, audit BIL-024): a binary floating point
-- number cannot hold 0.1 and its sums drift; the check constraints are kept as they are.

--changeset tnt-inventory:003 labels:inventory,schema splitStatements:false
-- comment: widening conversion, no value is lost (3 decimals are enough for the units in use: kg, litres, pieces).
ALTER TABLE tnt_stock_entries ALTER COLUMN quantity TYPE NUMERIC(18,3) USING round(quantity::numeric, 3);
ALTER TABLE tnt_stock_entries ALTER COLUMN reserved_quantity TYPE NUMERIC(18,3) USING round(reserved_quantity::numeric, 3);
ALTER TABLE tnt_stock_entries ALTER COLUMN reorder_threshold TYPE NUMERIC(18,3) USING round(reorder_threshold::numeric, 3);
ALTER TABLE tnt_inventory_movements ALTER COLUMN quantity TYPE NUMERIC(18,3) USING round(quantity::numeric, 3);
ALTER TABLE tnt_inventory_alerts ALTER COLUMN current_quantity TYPE NUMERIC(18,3) USING round(current_quantity::numeric, 3);
ALTER TABLE tnt_inventory_alerts ALTER COLUMN threshold TYPE NUMERIC(18,3) USING round(threshold::numeric, 3);
-- rollback ALTER TABLE tnt_inventory_alerts ALTER COLUMN threshold TYPE DOUBLE PRECISION;
-- rollback ALTER TABLE tnt_inventory_alerts ALTER COLUMN current_quantity TYPE DOUBLE PRECISION;
-- rollback ALTER TABLE tnt_inventory_movements ALTER COLUMN quantity TYPE DOUBLE PRECISION;
-- rollback ALTER TABLE tnt_stock_entries ALTER COLUMN reorder_threshold TYPE DOUBLE PRECISION;
-- rollback ALTER TABLE tnt_stock_entries ALTER COLUMN reserved_quantity TYPE DOUBLE PRECISION;
-- rollback ALTER TABLE tnt_stock_entries ALTER COLUMN quantity TYPE DOUBLE PRECISION;
