--liquibase formatted sql
-- Author: MANFOUO Braun
-- Module: tnt-billing-invoice — legal profile per country (D-381, audit BIL-M-006): VAT, tax-id label and invoice footer
-- are read from this table instead of constants, and an administrator can change them without a deployment.

--changeset tnt-billing-invoice:007 labels:billing-invoice splitStatements:false
-- comment: additive. Seeded values other than Cameroon are NOT confirmed (confirmed = false) until the accounting
-- of each country has validated them; a country without a row is invoiced without VAT and the invoice says so.
CREATE TABLE IF NOT EXISTS tnt_legal_profiles (
    country_code     VARCHAR(2)    PRIMARY KEY,
    country_name     VARCHAR(80)   NOT NULL,
    tax_id_label     VARCHAR(40)   NOT NULL,
    vat_name         VARCHAR(60)   NOT NULL,
    vat_code         VARCHAR(30)   NOT NULL,
    vat_rate_percent NUMERIC(6,3)  NOT NULL CHECK (vat_rate_percent >= 0 AND vat_rate_percent <= 100),
    default_currency VARCHAR(3)    NOT NULL,
    footer_text      VARCHAR(500),
    confirmed        BOOLEAN       NOT NULL DEFAULT FALSE,
    updated_by       UUID,
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT now()
);
INSERT INTO tnt_legal_profiles (country_code, country_name, tax_id_label, vat_name, vat_code, vat_rate_percent, default_currency, confirmed) VALUES
  ('CM','Cameroun','NIU','TVA Cameroun','CM-TVA-1925',19.25,'XAF',TRUE),
  ('GA','Gabon','NIF','TVA Gabon','GA-TVA-1800',18,'XAF',FALSE),
  ('CG','Congo','NIU','TVA Congo','CG-TVA-1890',18.9,'XAF',FALSE),
  ('TD','Tchad','NIF','TVA Tchad','TD-TVA-1800',18,'XAF',FALSE),
  ('CF','Centrafrique','NIF','TVA Centrafrique','CF-TVA-1900',19,'XAF',FALSE),
  ('GQ','Guinée équatoriale','NIF','TVA Guinée équatoriale','GQ-TVA-1500',15,'XAF',FALSE),
  ('CI','Côte d''Ivoire','NCC','TVA Côte d''Ivoire','CI-TVA-1800',18,'XOF',FALSE),
  ('SN','Sénégal','NINEA','TVA Sénégal','SN-TVA-1800',18,'XOF',FALSE),
  ('ML','Mali','NIF','TVA Mali','ML-TVA-1800',18,'XOF',FALSE),
  ('BF','Burkina Faso','IFU','TVA Burkina Faso','BF-TVA-1800',18,'XOF',FALSE),
  ('BJ','Bénin','IFU','TVA Bénin','BJ-TVA-1800',18,'XOF',FALSE),
  ('TG','Togo','NIF','TVA Togo','TG-TVA-1800',18,'XOF',FALSE),
  ('NE','Niger','NIF','TVA Niger','NE-TVA-1900',19,'XOF',FALSE),
  ('NG','Nigeria','TIN','Nigeria VAT','NG-VAT-750',7.5,'NGN',FALSE),
  ('KE','Kenya','KRA PIN','Kenya VAT','KE-VAT-1600',16,'KES',FALSE)
ON CONFLICT (country_code) DO NOTHING;
-- rollback DROP TABLE IF EXISTS tnt_legal_profiles;
