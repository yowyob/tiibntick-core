# Kernel API — Endpoints Reference

Auto-generated from `IWM Backend API` v0.1.0-SNAPSHOT OpenAPI spec (`openapi.json` in this directory). Server: https://kernel-core-dev.yowyob.com/kernel-api.

**Do not edit by hand** — regenerate with `scripts/fetch-kernel-openapi.sh` (fetches spec) then `python3 scripts/gen_kernel_api_docs.py` (rebuilds this file + `schemas.md`).

2409 operations across 1900 paths, 302 tags, 1846 schemas.

## Tags (controllers)

- [CRM Actions](#crm-actions) (5 ops)
- [Commentaires](#commentaires) (4 ops)
- [Réponses aux commentaires](#r-ponses-aux-commentaires) (5 ops)
- [Tier Bulk Export](#tier-bulk-export) (1 ops)
- [Tier Bulk Import](#tier-bulk-import) (2 ops)
- [Tier Documents](#tier-documents) (3 ops)
- [Tier Portal](#tier-portal) (5 ops)
- [abonnement-controller](#abonnement-controller) (6 ops)
- [account-connector-controller](#account-connector-controller) (4 ops)
- [account-recovery-controller](#account-recovery-controller) (2 ops)
- [account-type-controller](#account-type-controller) (7 ops)
- [accounting-bookkeeping-controller](#accounting-bookkeeping-controller) (61 ops)
- [accounting-controller](#accounting-controller) (8 ops)
- [accounting-legacy-bookkeeping-controller](#accounting-legacy-bookkeeping-controller) (124 ops)
- [accounting-legacy-brouillard-controller](#accounting-legacy-brouillard-controller) (6 ops)
- [accounting-legacy-operations-controller](#accounting-legacy-operations-controller) (92 ops)
- [accounting-legacy-rapport-controller](#accounting-legacy-rapport-controller) (18 ops)
- [accounting-operations-controller](#accounting-operations-controller) (26 ops)
- [accounting-period-controller](#accounting-period-controller) (3 ops)
- [accounting-read-controller](#accounting-read-controller) (3 ops)
- [accounting-reference-controller](#accounting-reference-controller) (2 ops)
- [accounting-report-controller](#accounting-report-controller) (6 ops)
- [accounting-workflow-controller](#accounting-workflow-controller) (1 ops)
- [actor-address-book-controller](#actor-address-book-controller) (6 ops)
- [actor-controller](#actor-controller) (7 ops)
- [actor-financial-profile-controller](#actor-financial-profile-controller) (1 ops)
- [address-controller](#address-controller) (3 ops)
- [admin-redacteur-controller](#admin-redacteur-controller) (8 ops)
- [administration-controller](#administration-controller) (31 ops)
- [advanced-asset-management-controller](#advanced-asset-management-controller) (5 ops)
- [agency-controller](#agency-controller) (6 ops)
- [agency-payments-controller](#agency-payments-controller) (6 ops)
- [agency-schedule-controller](#agency-schedule-controller) (5 ops)
- [application-launcher-controller](#application-launcher-controller) (2 ops)
- [application-public-file-controller](#application-public-file-controller) (1 ops)
- [article-conversion-controller](#article-conversion-controller) (2 ops)
- [article-requalification-controller](#article-requalification-controller) (1 ops)
- [article-stock-rule-controller](#article-stock-rule-controller) (2 ops)
- [asset-portfolio-controller](#asset-portfolio-controller) (3 ops)
- [attribute-definition-controller](#attribute-definition-controller) (2 ops)
- [audit-log-controller](#audit-log-controller) (2 ops)
- [auth-authorization-controller](#auth-authorization-controller) (1 ops)
- [auth-controller](#auth-controller) (42 ops)
- [auth-oidc-controller](#auth-oidc-controller) (6 ops)
- [auth-work-context-controller](#auth-work-context-controller) (2 ops)
- [bank-account-check-controller](#bank-account-check-controller) (4 ops)
- [bank-account-management-controller](#bank-account-management-controller) (3 ops)
- [bank-category-controller](#bank-category-controller) (8 ops)
- [bank-controller](#bank-controller) (8 ops)
- [bank-statement-controller](#bank-statement-controller) (16 ops)
- [bank-transaction-controller](#bank-transaction-controller) (6 ops)
- [billing-legacy-documents-controller](#billing-legacy-documents-controller) (75 ops)
- [billing-legacy-payments-controller](#billing-legacy-payments-controller) (7 ops)
- [billing-sales-core](#billing-sales-core) (57 ops)
- [blockchain-controller](#blockchain-controller) (11 ops)
- [blog-controller](#blog-controller) (17 ops)
- [budget-controller](#budget-controller) (7 ops)
- [bundle-controller](#bundle-controller) (4 ops)
- [business-actor-lookup-controller](#business-actor-lookup-controller) (1 ops)
- [business-domain-controller](#business-domain-controller) (2 ops)
- [cashier-operations-controller](#cashier-operations-controller) (80 ops)
- [catalog-controller](#catalog-controller) (6 ops)
- [category-controller](#category-controller) (5 ops)
- [chart-of-accounts-controller](#chart-of-accounts-controller) (6 ops)
- [check-deposit-controller](#check-deposit-controller) (8 ops)
- [check-payment-controller](#check-payment-controller) (9 ops)
- [checkbook-controller](#checkbook-controller) (5 ops)
- [checkout-session-controller](#checkout-session-controller) (10 ops)
- [client-application-access-service-controller](#client-application-access-service-controller) (2 ops)
- [client-application-access-service-review-controller](#client-application-access-service-review-controller) (1 ops)
- [client-application-controller](#client-application-controller) (26 ops)
- [client-application-opening-plans-controller](#client-application-opening-plans-controller) (1 ops)
- [client-application-own-presentation-controller](#client-application-own-presentation-controller) (2 ops)
- [client-application-own-redirect-uri-controller](#client-application-own-redirect-uri-controller) (2 ops)
- [client-application-presentation-review-controller](#client-application-presentation-review-controller) (9 ops)
- [client-application-redirect-uri-controller](#client-application-redirect-uri-controller) (2 ops)
- [client-application-redirect-uri-review-controller](#client-application-redirect-uri-review-controller) (5 ops)
- [client-application-sign-in-text-controller](#client-application-sign-in-text-controller) (4 ops)
- [client-controller](#client-controller) (24 ops)
- [commentaire-controller](#commentaire-controller) (4 ops)
- [commerce-administration-controller](#commerce-administration-controller) (9 ops)
- [commercial-plan-checkout-controller](#commercial-plan-checkout-controller) (7 ops)
- [compliance-controller](#compliance-controller) (7 ops)
- [connected-applications-controller](#connected-applications-controller) (4 ops)
- [consumption-correction-controller](#consumption-correction-controller) (4 ops)
- [contact-controller](#contact-controller) (3 ops)
- [cool-pay-gateway-controller](#cool-pay-gateway-controller) (7 ops)
- [courier-controller](#courier-controller) (14 ops)
- [course-controller](#course-controller) (25 ops)
- [currency-controller](#currency-controller) (5 ops)
- [customer-controller](#customer-controller) (27 ops)
- [customer-experience-controller](#customer-experience-controller) (7 ops)
- [declaration-controller](#declaration-controller) (2 ops)
- [delivery-controller](#delivery-controller) (19 ops)
- [department-controller](#department-controller) (7 ops)
- [discussion-group-controller](#discussion-group-controller) (16 ops)
- [dispute-controller](#dispute-controller) (18 ops)
- [document-governance-controller](#document-governance-controller) (6 ops)
- [document-hub-controller](#document-hub-controller) (5 ops)
- [domain-controller](#domain-controller) (1 ops)
- [editor-application-controller](#editor-application-controller) (4 ops)
- [email-controller](#email-controller) (1 ops)
- [email-verification-page-controller](#email-verification-page-controller) (1 ops)
- [employee-controller](#employee-controller) (34 ops)
- [employee-invitation-request-controller](#employee-invitation-request-controller) (6 ops)
- [employee-self-service-controller](#employee-self-service-controller) (4 ops)
- [exchange-rate-controller](#exchange-rate-controller) (4 ops)
- [expense-controller](#expense-controller) (9 ops)
- [fabric-audit-controller](#fabric-audit-controller) (1 ops)
- [favorite-controller](#favorite-controller) (4 ops)
- [feed-controller](#feed-controller) (3 ops)
- [file-controller](#file-controller) (7 ops)
- [final-settlement-controller](#final-settlement-controller) (4 ops)
- [fiscal-year-controller](#fiscal-year-controller) (4 ops)
- [fixed-asset-controller](#fixed-asset-controller) (7 ops)
- [formula-governance-controller](#formula-governance-controller) (11 ops)
- [forum-categorie-controller](#forum-categorie-controller) (6 ops)
- [garnishment-controller](#garnishment-controller) (6 ops)
- [gateway-client-auth-controller](#gateway-client-auth-controller) (1 ops)
- [gateway-forward-auth-controller](#gateway-forward-auth-controller) (1 ops)
- [general-options-controller](#general-options-controller) (16 ops)
- [generalized-inventory-campaign-controller](#generalized-inventory-campaign-controller) (5 ops)
- [guest-checkout-controller](#guest-checkout-controller) (4 ops)
- [internal-counterparty-controller](#internal-counterparty-controller) (1 ops)
- [inventory-controller](#inventory-controller) (5 ops)
- [inventory-session-controller](#inventory-session-controller) (6 ops)
- [invitation-activation-page-controller](#invitation-activation-page-controller) (2 ops)
- [jwk-set-controller](#jwk-set-controller) (1 ops)
- [kyc-verification-controller](#kyc-verification-controller) (1 ops)
- [leave-controller](#leave-controller) (9 ops)
- [lecteur-controlleur](#lecteur-controlleur) (5 ops)
- [ledger-controller](#ledger-controller) (3 ops)
- [legacy-banking-catalog-controller](#legacy-banking-catalog-controller) (28 ops)
- [legacy-banking-controller](#legacy-banking-controller) (5 ops)
- [legacy-check-controller](#legacy-check-controller) (3 ops)
- [legacy-point-of-interest-controller](#legacy-point-of-interest-controller) (4 ops)
- [legal-document-controller](#legal-document-controller) (3 ops)
- [loan-advance-controller](#loan-advance-controller) (10 ops)
- [lookup-table-admin-controller](#lookup-table-admin-controller) (5 ops)
- [manufacturing-bom-controller](#manufacturing-bom-controller) (8 ops)
- [manufacturing-configuration-controller](#manufacturing-configuration-controller) (4 ops)
- [manufacturing-production-order-controller](#manufacturing-production-order-controller) (16 ops)
- [manufacturing-resource-controller](#manufacturing-resource-controller) (2 ops)
- [material-conversion-controller](#material-conversion-controller) (2 ops)
- [material-movement-correction-controller](#material-movement-correction-controller) (2 ops)
- [material-product-location-controller](#material-product-location-controller) (2 ops)
- [material-request-controller](#material-request-controller) (7 ops)
- [material-stock-ledger-controller](#material-stock-ledger-controller) (5 ops)
- [material-stock-lot-controller](#material-stock-lot-controller) (5 ops)
- [material-stock-reservation-controller](#material-stock-reservation-controller) (2 ops)
- [material-stock-sales-controller](#material-stock-sales-controller) (1 ops)
- [material-stock-supply-controller](#material-stock-supply-controller) (1 ops)
- [material-stock-transfer-controller](#material-stock-transfer-controller) (6 ops)
- [material-stock-transformation-controller](#material-stock-transformation-controller) (2 ops)
- [material-transfer-correction-controller](#material-transfer-correction-controller) (2 ops)
- [media-controller](#media-controller) (4 ops)
- [medical-controller](#medical-controller) (15 ops)
- [medical-self-service-controller](#medical-self-service-controller) (1 ops)
- [mfa-totp-controller](#mfa-totp-controller) (5 ops)
- [mission-order-controller](#mission-order-controller) (12 ops)
- [newsletter-abonnement-controller](#newsletter-abonnement-controller) (3 ops)
- [newsletter-categorie-controller](#newsletter-categorie-controller) (6 ops)
- [newsletter-content-controller](#newsletter-content-controller) (14 ops)
- [newsletter-entity-controller](#newsletter-entity-controller) (12 ops)
- [newsletter-subscription-controller](#newsletter-subscription-controller) (4 ops)
- [notification-controller](#notification-controller) (14 ops)
- [observability-controller](#observability-controller) (6 ops)
- [offering-controller](#offering-controller) (6 ops)
- [opening-hours-controller](#opening-hours-controller) (2 ops)
- [operation-template-controller](#operation-template-controller) (4 ops)
- [operational-excellence-controller](#operational-excellence-controller) (9 ops)
- [operational-policy-controller](#operational-policy-controller) (4 ops)
- [operational-resource-controller](#operational-resource-controller) (6 ops)
- [operational-site-governance-controller](#operational-site-governance-controller) (5 ops)
- [operational-workspace-controller](#operational-workspace-controller) (6 ops)
- [org-content-controller](#org-content-controller) (1 ops)
- [organization-address-book-controller](#organization-address-book-controller) (12 ops)
- [organization-application-grant-controller](#organization-application-grant-controller) (4 ops)
- [organization-controller](#organization-controller) (12 ops)
- [organization-delegation-controller](#organization-delegation-controller) (5 ops)
- [organization-product-controller](#organization-product-controller) (6 ops)
- [organization-service-controller](#organization-service-controller) (12 ops)
- [organization-structure-controller](#organization-structure-controller) (12 ops)
- [passkey-controller](#passkey-controller) (5 ops)
- [password-reset-page-controller](#password-reset-page-controller) (2 ops)
- [pay-element-admin-controller](#pay-element-admin-controller) (5 ops)
- [pay-variable-controller](#pay-variable-controller) (3 ops)
- [payment-controller](#payment-controller) (24 ops)
- [payment-gateway-controller](#payment-gateway-controller) (5 ops)
- [payout-number-controller](#payout-number-controller) (6 ops)
- [payroll-document-controller](#payroll-document-controller) (6 ops)
- [payroll-employee-controller](#payroll-employee-controller) (9 ops)
- [payroll-onboarding-controller](#payroll-onboarding-controller) (1 ops)
- [payroll-run-controller](#payroll-run-controller) (12 ops)
- [payslip-self-service-controller](#payslip-self-service-controller) (3 ops)
- [personal-data-controller](#personal-data-controller) (5 ops)
- [physical-space-controller](#physical-space-controller) (3 ops)
- [plan-commercial-alias-controller](#plan-commercial-alias-controller) (16 ops)
- [plan-controller](#plan-controller) (9 ops)
- [planning-controller](#planning-controller) (8 ops)
- [platform-authorization-controller](#platform-authorization-controller) (1 ops)
- [platform-catalog-controller](#platform-catalog-controller) (6 ops)
- [platform-service-controller](#platform-service-controller) (3 ops)
- [podcast-controller](#podcast-controller) (15 ops)
- [point-of-interest-controller](#point-of-interest-controller) (2 ops)
- [post-controller](#post-controller) (9 ops)
- [pricing-controller](#pricing-controller) (4 ops)
- [product-classification-controller](#product-classification-controller) (7 ops)
- [product-definition-controller](#product-definition-controller) (19 ops)
- [product-enrichment-controller](#product-enrichment-controller) (7 ops)
- [product-media-batch-controller](#product-media-batch-controller) (1 ops)
- [product-transformation-controller](#product-transformation-controller) (3 ops)
- [production-output-correction-controller](#production-output-correction-controller) (2 ops)
- [production-quality-controller](#production-quality-controller) (5 ops)
- [production-scheduling-controller](#production-scheduling-controller) (12 ops)
- [production-specification-controller](#production-specification-controller) (15 ops)
- [profile-review-controller](#profile-review-controller) (7 ops)
- [prospect-controller](#prospect-controller) (26 ops)
- [public-client-application-controller](#public-client-application-controller) (1 ops)
- [public-file-controller](#public-file-controller) (1 ops)
- [public-newsletter-subscription-controller](#public-newsletter-subscription-controller) (2 ops)
- [public-newsletter-tracking-controller](#public-newsletter-tracking-controller) (1 ops)
- [public-organization-branding-controller](#public-organization-branding-controller) (1 ops)
- [purchase-order-controller](#purchase-order-controller) (5 ops)
- [purchase-price-correction-controller](#purchase-price-correction-controller) (2 ops)
- [qr-login-controller](#qr-login-controller) (4 ops)
- [quality-controller](#quality-controller) (7 ops)
- [realtime-ticket-controller](#realtime-ticket-controller) (1 ops)
- [receipt-controller](#receipt-controller) (4 ops)
- [receipt-correction-controller](#receipt-correction-controller) (3 ops)
- [reconciliation-match-controller](#reconciliation-match-controller) (16 ops)
- [recruitment-controller](#recruitment-controller) (21 ops)
- [redacteur-abonnement-controller](#redacteur-abonnement-controller) (3 ops)
- [redacteur-controller](#redacteur-controller) (7 ops)
- [resource-address-book-controller](#resource-address-book-controller) (6 ops)
- [resource-controller](#resource-controller) (17 ops)
- [resource-target-controller](#resource-target-controller) (8 ops)
- [retroactive-controller](#retroactive-controller) (5 ops)
- [review-controller](#review-controller) (10 ops)
- [review-self-service-controller](#review-self-service-controller) (1 ops)
- [rh-kpi-controller](#rh-kpi-controller) (3 ops)
- [role-controller](#role-controller) (9 ops)
- [sales-agent-commission-controller](#sales-agent-commission-controller) (2 ops)
- [sales-agent-controller](#sales-agent-controller) (24 ops)
- [sales-controller](#sales-controller) (8 ops)
- [scoped-resource-controller](#scoped-resource-controller) (9 ops)
- [search-reindex-controller](#search-reindex-controller) (3 ops)
- [security-overview-controller](#security-overview-controller) (2 ops)
- [sellable-product-controller](#sellable-product-controller) (5 ops)
- [service-bundle-controller](#service-bundle-controller) (8 ops)
- [service-composition-controller](#service-composition-controller) (5 ops)
- [service-execution-controller](#service-execution-controller) (5 ops)
- [session-tokens-controller](#session-tokens-controller) (3 ops)
- [settings-controller](#settings-controller) (2 ops)
- [settlement-controller](#settlement-controller) (19 ops)
- [skill-controller](#skill-controller) (7 ops)
- [social-declaration-controller](#social-declaration-controller) (6 ops)
- [solution-permission-controller](#solution-permission-controller) (1 ops)
- [statement-line-controller](#statement-line-controller) (4 ops)
- [step-loss-controller](#step-loss-controller) (2 ops)
- [stock-ledger-controller](#stock-ledger-controller) (5 ops)
- [stock-lot-controller](#stock-lot-controller) (5 ops)
- [stock-movement-correction-controller](#stock-movement-correction-controller) (2 ops)
- [stock-product-location-controller](#stock-product-location-controller) (2 ops)
- [stock-reservation-controller](#stock-reservation-controller) (2 ops)
- [stock-sales-controller](#stock-sales-controller) (1 ops)
- [stock-showcase-controller](#stock-showcase-controller) (3 ops)
- [stock-supply-controller](#stock-supply-controller) (1 ops)
- [stock-transfer-controller](#stock-transfer-controller) (6 ops)
- [stock-transfer-correction-controller](#stock-transfer-correction-controller) (2 ops)
- [stock-transformation-controller](#stock-transformation-controller) (2 ops)
- [supplier-controller](#supplier-controller) (29 ops)
- [system-audit-controller](#system-audit-controller) (4 ops)
- [tag-controller](#tag-controller) (4 ops)
- [tax-bracket-admin-controller](#tax-bracket-admin-controller) (5 ops)
- [tax-controller](#tax-controller) (5 ops)
- [third-party-address-book-controller](#third-party-address-book-controller) (6 ops)
- [third-party-controller](#third-party-controller) (10 ops)
- [tier-portal-billing-controller](#tier-portal-billing-controller) (2 ops)
- [timesheet-controller](#timesheet-controller) (7 ops)
- [traceability-controller](#traceability-controller) (6 ops)
- [training-budget-controller](#training-budget-controller) (5 ops)
- [training-controller](#training-controller) (16 ops)
- [transaction-type-controller](#transaction-type-controller) (6 ops)
- [treasury-access-controller](#treasury-access-controller) (2 ops)
- [treasury-controller](#treasury-controller) (7 ops)
- [treasury-reference-update-controller](#treasury-reference-update-controller) (5 ops)
- [trusted-device-controller](#trusted-device-controller) (5 ops)
- [unit-of-measure-controller](#unit-of-measure-controller) (3 ops)
- [user-controller](#user-controller) (10 ops)
- [user-follow-controller](#user-follow-controller) (5 ops)
- [user-profile-controller](#user-profile-controller) (1 ops)
- [user-sessions-controller](#user-sessions-controller) (4 ops)
- [valuation-count-controller](#valuation-count-controller) (8 ops)
- [wallet-hold-controller](#wallet-hold-controller) (1 ops)
- [warehouse-controller](#warehouse-controller) (10 ops)
- [warehouse-layout-controller](#warehouse-layout-controller) (2 ops)
- [warehouse-location-controller](#warehouse-location-controller) (3 ops)
- [warehouse-transfer-controller](#warehouse-transfer-controller) (3 ops)
- [workflow-request-controller](#workflow-request-controller) (4 ops)
- [workshop-day-controller](#workshop-day-controller) (1 ops)
- [Évaluations](#valuations) (9 ops)

## CRM Actions

### GET `/api/v1/actions`
Lister les actions — par tiers ou par utilisateur assigné

**Parameters:**
- `entityId` (query, string(uuid), optional)
- `entityType` (query, string, optional)
- `assignedTo` (query, string(uuid), optional)
- `status` (query, string, optional)

**Responses:** 200 → `CrmAction[]`


### POST `/api/v1/actions`
Créer une action CRM

**Request body:** `application/json` → `CreateActionRequest` (required)

**Responses:** 201 → `CrmAction`


### DELETE `/api/v1/actions/{id}`
Supprimer une action

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 204


### GET `/api/v1/actions/{id}`
Détail d'une action

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CrmAction`


### PATCH `/api/v1/actions/{id}`
Modifier une action (statut, date, note…)

**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateActionRequest` (required)

**Responses:** 200 → `CrmAction`



## Commentaires

### GET `/api/v1/ratings/comments`
Récupérer tous les commentaires

**Parameters:**
- `scope` (query, string, optional)

**Responses:** 200 → `Comment[]`; 500 → `Comment[]`


### POST `/api/v1/ratings/comments`
Créer un commentaire

**Request body:** `application/json` → `CommentDTO` (required)

**Responses:** 201 → `Comment`; 400 → `Comment`


### GET `/api/v1/ratings/comments/by-entityId`
Récupérer les commentaires d'une entité

**Parameters:**
- `entityId` (query, string(uuid), required)
- `scope` (query, string, optional)

**Responses:** 200 → `Comment[]`; 404 → `Comment[]`; 500 → `Comment[]`


### DELETE `/api/v1/ratings/comments/{commentId}`
Supprimer un commentaire

**Parameters:**
- `commentId` (path, string(uuid), required) — ID du commentaire à supprimer

**Responses:** 204; 404



## Réponses aux commentaires

### POST `/api/v1/ratings/comment_replies`
Créer une réponse à un commentaire

**Request body:** `application/json` → `CommentReplyDTO` (required)

**Responses:** 200 → `CommentReply`; 400 → `CommentReply`


### GET `/api/v1/ratings/comment_replies/replies`
Récupérer toutes les réponses

**Responses:** 200 → `CommentReply[]`


### GET `/api/v1/ratings/comment_replies/{commentId}`
Récupérer toutes les réponses

**Parameters:**
- `commentId` (path, string(uuid), required) — L'ID du commentaire pour lequel récupérer les réponses

**Responses:** 200 → `CommentReply[]`; 404 → `CommentReply[]`


### POST `/api/v1/ratings/comment_replies/{commentId}`
Créer une réponse à un commentaire

**Parameters:**
- `commentId` (path, string(uuid), required) — L'ID du commentaire auquel la réponse est liée

**Request body:** `application/json` → `CommentReplyDTO` (required)

**Responses:** 200 → `CommentReply`; 400 → `CommentReply`


### DELETE `/api/v1/ratings/comment_replies/{replyId}`
Supprimer une réponse

**Parameters:**
- `replyId` (path, string(uuid), required)

**Responses:** 204 → `object`; 404 → `object`



## Tier Bulk Export

### GET `/api/v1/tiers/export`
Exporter des tiers en CSV

**Parameters:**
- `organizationId` (query, string(uuid), required)
- `type` (query, string, required) — Type de tiers

**Responses:** 200 → `string`



## Tier Bulk Import

### POST `/api/v1/tiers/import`
Importer des tiers depuis un fichier CSV ou XLSX

**Parameters:**
- `organizationId` (query, string(uuid), optional) — Organisation cible (sinon contexte courant)
- `type` (query, string, required) — Type de tiers à créer

**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `TierImportResult`


### GET `/api/v1/tiers/import/template`
Télécharger un modèle CSV vide

**Parameters:**
- `type` (query, string, required) — Type de tiers

**Responses:** 200



## Tier Documents

### GET `/api/v1/tiers/{tierId}/documents`
Lister les documents d'un tiers (avec statut de verification)

**Parameters:**
- `tierId` (path, string(uuid), required)

**Responses:** 200 → `TierDocument[]`


### POST `/api/v1/tiers/{tierId}/documents`
Uploader un document pour un tiers

**Parameters:**
- `tierId` (path, string(uuid), required)
- `documentType` (query, string, required) — Type commercial (REGISTRE_COMMERCE, IDENTIFICATION, …)
- `kycDocumentType` (query, string, optional) — Sous-type KYC pour IDENTIFICATION
- `label` (query, string, optional) — Libellé optionnel

**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 201 → `TierDocument`


### DELETE `/api/v1/tiers/{tierId}/documents/{documentId}`
Supprimer un document

**Parameters:**
- `tierId` (path, string(uuid), required)
- `documentId` (path, string(uuid), required)

**Responses:** 204



## Tier Portal

### GET `/api/v1/portal/activities`
Mes activités CRM

**Responses:** 200 → `CrmAction[]`


### GET `/api/v1/portal/bank-accounts`
Mes comptes bancaires

**Responses:** 200 → `BankAccount[]`


### GET `/api/v1/portal/dashboard`
Tableau de bord enrichi

**Responses:** 200 → `TierPortalStatistics`


### GET `/api/v1/portal/me`
Mon profil tiers

**Responses:** 200 → `ThirdParty`


### PATCH `/api/v1/portal/me`
Mettre à jour mon profil

**Request body:** `application/json` → `PortalProfileUpdateRequest` (required)

**Responses:** 200 → `ThirdParty`



## abonnement-controller

### POST `/api/v1/education/abonnements`
S'abonner à un contenu (Blog, Podcast, Course)

**Parameters:**
- `X-User-Id` (header, string(uuid), required)

**Request body:** `application/json` → `AbonnementCreateDTO` (required)

**Responses:** 201 → `AbonnementResponseDTO`; 400 → `AbonnementResponseDTO`


### GET `/api/v1/education/abonnements/author/{authorId}/followers/count`
Obtenir le nombre d'abonnés distincts pour un auteur (tous contenus confondus)

**Parameters:**
- `authorId` (path, string(uuid), required)

**Responses:** 200 → `integer(int64)`


### GET `/api/v1/education/abonnements/content/{contentId}/check`
Vérifier si un utilisateur est abonné à un contenu

**Parameters:**
- `X-User-Id` (header, string(uuid), required)
- `contentId` (path, string(uuid), required)

**Responses:** 200 → `boolean`


### GET `/api/v1/education/abonnements/content/{contentId}/count`
Obtenir le nombre d'abonnés pour un contenu spécifique

**Parameters:**
- `contentId` (path, string(uuid), required)

**Responses:** 200 → `integer(int64)`


### GET `/api/v1/education/abonnements/user`
Obtenir la liste des abonnements d'un utilisateur

**Parameters:**
- `X-User-Id` (header, string(uuid), required)

**Responses:** 200 → `AbonnementResponseDTO[]`


### DELETE `/api/v1/education/abonnements/{contentId}`
Se désabonner d'un contenu

**Parameters:**
- `X-User-Id` (header, string(uuid), required)
- `contentId` (path, string(uuid), required)

**Responses:** 204



## account-connector-controller

### GET `/api/treasury/account-connectors`
**Responses:** 200 → `ApiResponseListAccountConnectorTypeResponse`


### POST `/api/treasury/account-connectors`
**Request body:** `application/json` → `RegisterAccountConnectorTypeRequest` (required)

**Responses:** 200 → `ApiResponseAccountConnectorTypeResponse`


### GET `/api/treasury/account-connectors/{connectorTypeId}/fields`
**Parameters:**
- `connectorTypeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListConnectorFieldResponse`


### POST `/api/treasury/account-connectors/{connectorTypeId}/fields`
**Parameters:**
- `connectorTypeId` (path, string(uuid), required)

**Request body:** `application/json` → `AddConnectorFieldRequest` (required)

**Responses:** 200 → `ApiResponseConnectorFieldResponse`



## account-recovery-controller

### POST `/api/auth/recovery/second-factor`
**Request body:** `application/json` → `RecoveryRequest` (required)

**Responses:** 200 → `ApiResponseRecoveryResponse`


### POST `/api/auth/recovery/{requestId}/cancel`
**Parameters:**
- `requestId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`



## account-type-controller

### GET `/api/treasury/account-types`
**Responses:** 200 → `ApiResponseListAccountTypeResponse`


### POST `/api/treasury/account-types`
**Request body:** `application/json` → `RegisterAccountTypeRequest` (required)

**Responses:** 200 → `ApiResponseAccountTypeResponse`


### GET `/api/treasury/account-types/sub-types`
**Parameters:**
- `accountTypeId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListAccountSubTypeResponse`


### POST `/api/treasury/account-types/sub-types`
**Request body:** `application/json` → `RegisterAccountSubTypeRequest` (required)

**Responses:** 200 → `ApiResponseAccountSubTypeResponse`


### GET `/api/treasury/account-types/{accountTypeId}/sub-types`
**Parameters:**
- `accountTypeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListAccountSubTypeResponse`


### GET `/api/treasury/account-types/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAccountTypeResponse`


### POST `/api/treasury/account-types/{id}/deactivate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAccountTypeResponse`



## accounting-bookkeeping-controller

### GET `/api/accounting-service/accounts`
**Responses:** 200 → `AccountView[]`


### POST `/api/accounting-service/accounts`
**Request body:** `application/json` → `CreateAccountRequest` (required)

**Responses:** 200 → `AccountView`


### POST `/api/accounting-service/accounts/generate`
**Request body:** `application/json` → `GenerateAccountRequest` (required)

**Responses:** 200 → `AccountView`


### GET `/api/accounting-service/accounts/search`
**Parameters:**
- `query` (query, string, required)

**Responses:** 200 → `AccountView[]`


### GET `/api/accounting-service/accounts/type/{accountType}`
**Parameters:**
- `accountType` (path, string, required)

**Responses:** 200 → `AccountView[]`


### DELETE `/api/accounting-service/accounts/{accountId}`
**Parameters:**
- `accountId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting-service/accounts/{accountId}`
**Parameters:**
- `accountId` (path, string(uuid), required)

**Responses:** 200 → `AccountView`


### PUT `/api/accounting-service/accounts/{accountId}`
**Parameters:**
- `accountId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateAccountRequest` (required)

**Responses:** 200 → `AccountView`


### GET `/api/accounting-service/bank-reconciliations`
**Responses:** 200 → `BankReconciliationView[]`


### POST `/api/accounting-service/bank-reconciliations`
**Request body:** `application/json` → `CreateBankReconciliationRequest` (required)

**Responses:** 200 → `BankReconciliationView`


### GET `/api/accounting-service/bank-statement-postings`
**Responses:** 200 → `BankStatementPostingView[]`


### POST `/api/accounting-service/bank-statement-postings`
**Request body:** `application/json` → `CreateBankStatementPostingRequest` (required)

**Responses:** 200 → `BankStatementPostingView`


### GET `/api/accounting-service/cash-register-postings`
**Responses:** 200 → `CashRegisterPostingView[]`


### POST `/api/accounting-service/cash-register-postings`
**Request body:** `application/json` → `CreateCashRegisterPostingRequest` (required)

**Responses:** 200 → `CashRegisterPostingView`


### GET `/api/accounting-service/currencies`
**Responses:** 200 → `CurrencyView[]`


### POST `/api/accounting-service/currencies`
**Request body:** `application/json` → `CreateCurrencyRequest` (required)

**Responses:** 200 → `CurrencyView`


### GET `/api/accounting-service/draft-entries`
**Responses:** 200 → `DraftEntryView[]`


### POST `/api/accounting-service/draft-entries`
**Request body:** `application/json` → `CreateDraftEntryRequest` (required)

**Responses:** 200 → `DraftEntryView`


### POST `/api/accounting-service/draft-entries/{draftEntryId}/post`
**Parameters:**
- `draftEntryId` (path, string(uuid), required)

**Responses:** 200 → `AccountingEntryView`


### GET `/api/accounting-service/entries`
**Responses:** 200 → `AccountingEntryView[]`


### POST `/api/accounting-service/entries`
**Request body:** `application/json` → `CreateEntryRequest` (required)

**Responses:** 200 → `AccountingEntryView`


### POST `/api/accounting-service/entries/generate`
**Request body:** `application/json` → `CreateOperationRequest` (required)

**Responses:** 200 → `AccountingEntryView`


### GET `/api/accounting-service/entries/non-validated`
**Responses:** 200 → `AccountingEntryView[]`


### GET `/api/accounting-service/entries/search`
**Parameters:**
- `journalId` (query, string(uuid), optional)

**Responses:** 200 → `AccountingEntryView[]`


### DELETE `/api/accounting-service/entries/{entryId}`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting-service/entries/{entryId}`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200 → `AccountingEntryView`


### PUT `/api/accounting-service/entries/{entryId}`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateEntryRequest` (required)

**Responses:** 200 → `AccountingEntryView`


### PUT `/api/accounting-service/entries/{entryId}/cancel`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200 → `AccountingEntryView`


### PUT `/api/accounting-service/entries/{entryId}/deactivate`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200


### POST `/api/accounting-service/entries/{entryId}/validate`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200 → `AccountingEntryView`


### GET `/api/accounting-service/exchange-rates`
**Responses:** 200 → `ExchangeRateView[]`


### POST `/api/accounting-service/exchange-rates`
**Request body:** `application/json` → `CreateExchangeRateRequest` (required)

**Responses:** 200 → `ExchangeRateView`


### GET `/api/accounting-service/invoice-accounting`
**Responses:** 200 → `InvoiceAccountingView[]`


### POST `/api/accounting-service/invoice-accounting`
**Request body:** `application/json` → `CreateInvoiceAccountingRequest` (required)

**Responses:** 200 → `InvoiceAccountingView`


### GET `/api/accounting-service/invoice-uploads`
**Responses:** 200 → `InvoiceUploadView[]`


### POST `/api/accounting-service/invoice-uploads`
**Request body:** `application/json` → `CreateInvoiceUploadRequest` (required)

**Responses:** 200 → `InvoiceUploadView`


### GET `/api/accounting-service/journal-audits`
**Responses:** 200 → `JournalAuditView[]`


### GET `/api/accounting-service/journals`
**Responses:** 200 → `JournalView[]`


### POST `/api/accounting-service/journals`
**Request body:** `application/json` → `CreateJournalRequest` (required)

**Responses:** 200 → `JournalView`


### GET `/api/accounting-service/journals/count/type/{type}`
**Parameters:**
- `type` (path, string, required)

**Responses:** 200 → `integer(int64)`


### GET `/api/accounting-service/journals/search`
**Parameters:**
- `query` (query, string, required)

**Responses:** 200 → `JournalView[]`


### GET `/api/accounting-service/journals/type/{type}`
**Parameters:**
- `type` (path, string, required)

**Responses:** 200 → `JournalView[]`


### DELETE `/api/accounting-service/journals/{journalId}`
**Parameters:**
- `journalId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting-service/journals/{journalId}`
**Parameters:**
- `journalId` (path, string(uuid), required)

**Responses:** 200 → `JournalView`


### PUT `/api/accounting-service/journals/{journalId}`
**Parameters:**
- `journalId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateJournalRequest` (required)

**Responses:** 200 → `JournalView`


### GET `/api/accounting-service/letterings`
**Responses:** 200 → `LetteringView[]`


### POST `/api/accounting-service/letterings`
**Request body:** `application/json` → `CreateLetteringRequest` (required)

**Responses:** 200 → `LetteringView`


### GET `/api/accounting-service/operations`
**Responses:** 200 → `AccountingOperationView[]`


### POST `/api/accounting-service/operations`
**Request body:** `application/json` → `CreateOperationRequest` (required)

**Responses:** 200 → `AccountingOperationView`


### GET `/api/accounting-service/plan-accounts`
**Responses:** 200 → `PlanAccountView[]`


### POST `/api/accounting-service/plan-accounts`
**Request body:** `application/json` → `CreatePlanAccountRequest` (required)

**Responses:** 200 → `PlanAccountView`


### GET `/api/accounting-service/plan-accounts/class/{accountClass}`
**Parameters:**
- `accountClass` (path, string, required)

**Responses:** 200 → `PlanAccountView[]`


### POST `/api/accounting-service/plan-accounts/init-ohada`
**Responses:** 200 → `PlanAccountView[]`


### GET `/api/accounting-service/pointings`
**Responses:** 200 → `PointingView[]`


### POST `/api/accounting-service/pointings`
**Request body:** `application/json` → `CreatePointingRequest` (required)

**Responses:** 200 → `PointingView`


### GET `/api/accounting-service/settings`
**Responses:** 200 → `AccountingSettingView[]`


### POST `/api/accounting-service/settings`
**Request body:** `application/json` → `UpsertSettingRequest` (required)

**Responses:** 200 → `AccountingSettingView`


### GET `/api/accounting-service/stock-movement-postings`
**Responses:** 200 → `StockMovementPostingView[]`


### POST `/api/accounting-service/stock-movement-postings`
**Request body:** `application/json` → `CreateStockMovementPostingRequest` (required)

**Responses:** 200 → `StockMovementPostingView`


### GET `/api/accounting-service/taxes`
**Responses:** 200 → `TaxDefinitionView[]`


### POST `/api/accounting-service/taxes`
**Request body:** `application/json` → `CreateTaxDefinitionRequest` (required)

**Responses:** 200 → `TaxDefinitionView`



## accounting-controller

### GET `/api/accounting/invoices`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListInvoiceResponse`


### POST `/api/accounting/invoices`
**Request body:** `application/json` → `CreateInvoiceRequest` (required)

**Responses:** 200 → `ApiResponseInvoiceResponse`


### POST `/api/accounting/invoices/from-orders/{orderId}`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseInvoiceResponse`


### DELETE `/api/accounting/invoices/{invoiceId}`
**Parameters:**
- `invoiceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/accounting/invoices/{invoiceId}`
**Parameters:**
- `invoiceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseInvoiceResponse`


### PATCH `/api/accounting/invoices/{invoiceId}`
**Parameters:**
- `invoiceId` (path, string(uuid), required)

**Request body:** `application/json` → `CreateInvoiceRequest` (required)

**Responses:** 200 → `ApiResponseInvoiceResponse`


### POST `/api/accounting/invoices/{invoiceId}/post`
**Parameters:**
- `invoiceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseInvoiceResponse`


### POST `/api/accounting/invoices/{invoiceId}/validate`
**Parameters:**
- `invoiceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseInvoiceResponse`



## accounting-legacy-bookkeeping-controller

### GET `/api/accounting-service/audit`
**Parameters:**
- `action` (query, string, optional)
- `entryId` (query, string(uuid), optional)
- `query` (query, string, optional)

**Responses:** 200 → `JournalAuditView[]`


### GET `/api/accounting-service/audit/action/{action}`
**Parameters:**
- `action` (path, string, required)

**Responses:** 200 → `JournalAuditView[]`


### GET `/api/accounting-service/audit/entry/{entryId}`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200 → `JournalAuditView[]`


### GET `/api/accounting-service/audit/organization/{organizationId}`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `JournalAuditView[]`


### GET `/api/accounting-service/audit/period/{periodId}`
**Parameters:**
- `periodId` (path, string(uuid), required)

**Responses:** 200 → `JournalAuditView[]`


### GET `/api/accounting-service/audit/search`
**Parameters:**
- `query` (query, string, required)

**Responses:** 200 → `JournalAuditView[]`


### GET `/api/accounting-service/audit/user/{userId}`
**Parameters:**
- `userId` (path, string(uuid), required)

**Responses:** 200 → `JournalAuditView[]`


### GET `/api/accounting-service/bank-statements/{statementId}/candidates`
**Parameters:**
- `statementId` (path, string(uuid), required)

**Responses:** 200 → `AccountingEntryView[]`


### POST `/api/accounting-service/bank-statements/{statementId}/reconcile/{detailId}`
**Parameters:**
- `statementId` (path, string(uuid), required)
- `detailId` (path, string(uuid), required)

**Responses:** 200 → `BankReconciliationView`


### GET `/api/accounting-service/brouillards`
**Responses:** 200 → `DraftEntryView[]`


### POST `/api/accounting-service/brouillards/upload`
**Request body:** `application/json` → `CreateDraftEntryRequest` (required)

**Responses:** 200 → `DraftEntryView`


### DELETE `/api/accounting-service/brouillards/{draftEntryId}`
**Parameters:**
- `draftEntryId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting-service/brouillards/{draftEntryId}`
**Parameters:**
- `draftEntryId` (path, string(uuid), required)

**Responses:** 200 → `DraftEntryView`


### POST `/api/accounting-service/brouillards/{draftEntryId}/reject`
**Parameters:**
- `draftEntryId` (path, string(uuid), required)

**Responses:** 200


### POST `/api/accounting-service/brouillards/{draftEntryId}/validate`
**Parameters:**
- `draftEntryId` (path, string(uuid), required)

**Responses:** 200 → `AccountingEntryView`


### GET `/api/accounting-service/comptes`
**Responses:** 200 → `AccountView[]`


### POST `/api/accounting-service/comptes`
**Request body:** `application/json` → `CreateAccountRequest` (required)

**Responses:** 200 → `AccountView`


### GET `/api/accounting-service/comptes/search`
**Parameters:**
- `query` (query, string, required)

**Responses:** 200 → `AccountView[]`


### GET `/api/accounting-service/comptes/type/{accountType}`
**Parameters:**
- `accountType` (path, string, required)

**Responses:** 200 → `AccountView[]`


### DELETE `/api/accounting-service/comptes/{accountId}`
**Parameters:**
- `accountId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting-service/comptes/{accountId}`
**Parameters:**
- `accountId` (path, string(uuid), required)

**Responses:** 200 → `AccountView`


### PUT `/api/accounting-service/comptes/{accountId}`
**Parameters:**
- `accountId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateAccountRequest` (required)

**Responses:** 200 → `AccountView`


### DELETE `/api/accounting-service/currencies/{currencyId}`
**Parameters:**
- `currencyId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting-service/currencies/{currencyId}`
**Parameters:**
- `currencyId` (path, string(uuid), required)

**Responses:** 200 → `CurrencyView`


### PUT `/api/accounting-service/currencies/{currencyId}`
**Parameters:**
- `currencyId` (path, string(uuid), required)

**Request body:** `application/json` → `CreateCurrencyRequest` (required)

**Responses:** 200 → `CurrencyView`


### GET `/api/accounting-service/ecritures`
**Responses:** 200 → `AccountingEntryView[]`


### POST `/api/accounting-service/ecritures`
**Request body:** `application/json` → `CreateEntryRequest` (required)

**Responses:** 200 → `AccountingEntryView`


### POST `/api/accounting-service/ecritures/generate`
**Request body:** `application/json` → `CreateOperationRequest` (required)

**Responses:** 200 → `AccountingEntryView`


### GET `/api/accounting-service/ecritures/non-validated`
**Responses:** 200 → `AccountingEntryView[]`


### GET `/api/accounting-service/ecritures/search`
**Parameters:**
- `query` (query, string, optional)
- `journalId` (query, string(uuid), optional)

**Responses:** 200 → `AccountingEntryView[]`


### DELETE `/api/accounting-service/ecritures/{entryId}`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting-service/ecritures/{entryId}`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200 → `AccountingEntryView`


### PUT `/api/accounting-service/ecritures/{entryId}`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateEntryRequest` (required)

**Responses:** 200 → `AccountingEntryView`


### POST `/api/accounting-service/ecritures/{entryId}/validate`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200 → `AccountingEntryView`


### GET `/api/accounting-service/exchange-rates/latest`
**Responses:** 200 → `ExchangeRateView`


### DELETE `/api/accounting-service/exchange-rates/{exchangeRateId}`
**Parameters:**
- `exchangeRateId` (path, string(uuid), required)

**Responses:** 200


### POST `/api/accounting-service/invoices/purchase`
**Request body:** `application/json` → `CreateInvoiceAccountingRequest` (required)

**Responses:** 200 → `InvoiceAccountingView`


### POST `/api/accounting-service/invoices/sale`
**Request body:** `application/json` → `CreateInvoiceAccountingRequest` (required)

**Responses:** 200 → `InvoiceAccountingView`


### POST `/api/accounting-service/invoices/upload`
**Request body:** `application/json` → `CreateInvoiceUploadRequest` (required)

**Responses:** 200 → `InvoiceUploadView`


### GET `/api/accounting-service/journals/active`
**Responses:** 200 → `JournalView[]`


### GET `/api/accounting-service/journals/{journalId}/comptes`
**Parameters:**
- `journalId` (path, string(uuid), required)

**Responses:** 200 → `AccountView[]`


### GET `/api/accounting-service/operations/by-no-compte`
**Parameters:**
- `accountNo` (query, string, required)

**Responses:** 200 → `AccountingOperationView[]`


### GET `/api/accounting-service/operations/search`
**Parameters:**
- `query` (query, string, required)

**Responses:** 200 → `AccountingOperationView[]`


### DELETE `/api/accounting-service/operations/{operationId}`
**Parameters:**
- `operationId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting-service/operations/{operationId}`
**Parameters:**
- `operationId` (path, string(uuid), required)

**Responses:** 200 → `AccountingOperationView`


### PUT `/api/accounting-service/operations/{operationId}`
**Parameters:**
- `operationId` (path, string(uuid), required)

**Request body:** `application/json` → `CreateOperationRequest` (required)

**Responses:** 200 → `AccountingOperationView`


### GET `/api/accounting-service/plan-comptable`
**Responses:** 200 → `PlanAccountView[]`


### POST `/api/accounting-service/plan-comptable`
**Request body:** `application/json` → `CreatePlanAccountRequest` (required)

**Responses:** 200 → `PlanAccountView`


### GET `/api/accounting-service/plan-comptable/actifs`
**Responses:** 200 → `PlanAccountView[]`


### POST `/api/accounting-service/plan-comptable/admin/init-ohada`
**Responses:** 200 → `PlanAccountView[]`


### GET `/api/accounting-service/plan-comptable/classe/{classe}`
**Parameters:**
- `classe` (path, string, required)

**Responses:** 200 → `PlanAccountView[]`


### POST `/api/accounting-service/plan-comptable/import`
**Request body:** `application/json` → `CreatePlanAccountRequest[]` (required)

**Responses:** 200 → `PlanAccountView[]`


### GET `/api/accounting-service/plan-comptable/prefix/{prefix}`
**Parameters:**
- `prefix` (path, string, required)

**Responses:** 200 → `PlanAccountView[]`


### DELETE `/api/accounting-service/plan-comptable/{planAccountId}`
**Parameters:**
- `planAccountId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting-service/plan-comptable/{planAccountId}`
**Parameters:**
- `planAccountId` (path, string(uuid), required)

**Responses:** 200 → `PlanAccountView`


### PUT `/api/accounting-service/plan-comptable/{planAccountId}`
**Parameters:**
- `planAccountId` (path, string(uuid), required)

**Request body:** `application/json` → `CreatePlanAccountRequest` (required)

**Responses:** 200 → `PlanAccountView`


### POST `/api/accounting-service/pointage/import`
**Request body:** `application/json` → `CreatePointingRequest` (required)

**Responses:** 200 → `PointingView`


### PUT `/api/accounting-service/settings`
**Request body:** `application/json` → `UpsertSettingRequest` (required)

**Responses:** 200 → `AccountingSettingView`


### GET `/api/accounting-service/settings/{type}`
**Parameters:**
- `type` (path, string, required)

**Responses:** 200 → `AccountingSettingView`


### DELETE `/api/accounting-service/taxes/{taxId}`
**Parameters:**
- `taxId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting-service/taxes/{taxId}`
**Parameters:**
- `taxId` (path, string(uuid), required)

**Responses:** 200 → `TaxDefinitionView`


### PUT `/api/accounting-service/taxes/{taxId}`
**Parameters:**
- `taxId` (path, string(uuid), required)

**Request body:** `application/json` → `CreateTaxDefinitionRequest` (required)

**Responses:** 200 → `TaxDefinitionView`


### GET `/api/accounting/audit`
**Parameters:**
- `action` (query, string, optional)
- `entryId` (query, string(uuid), optional)
- `query` (query, string, optional)

**Responses:** 200 → `JournalAuditView[]`


### GET `/api/accounting/audit/action/{action}`
**Parameters:**
- `action` (path, string, required)

**Responses:** 200 → `JournalAuditView[]`


### GET `/api/accounting/audit/entry/{entryId}`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200 → `JournalAuditView[]`


### GET `/api/accounting/audit/organization/{organizationId}`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `JournalAuditView[]`


### GET `/api/accounting/audit/period/{periodId}`
**Parameters:**
- `periodId` (path, string(uuid), required)

**Responses:** 200 → `JournalAuditView[]`


### GET `/api/accounting/audit/search`
**Parameters:**
- `query` (query, string, required)

**Responses:** 200 → `JournalAuditView[]`


### GET `/api/accounting/audit/user/{userId}`
**Parameters:**
- `userId` (path, string(uuid), required)

**Responses:** 200 → `JournalAuditView[]`


### GET `/api/accounting/bank-statements/{statementId}/candidates`
**Parameters:**
- `statementId` (path, string(uuid), required)

**Responses:** 200 → `AccountingEntryView[]`


### POST `/api/accounting/bank-statements/{statementId}/reconcile/{detailId}`
**Parameters:**
- `statementId` (path, string(uuid), required)
- `detailId` (path, string(uuid), required)

**Responses:** 200 → `BankReconciliationView`


### GET `/api/accounting/comptes`
**Responses:** 200 → `AccountView[]`


### POST `/api/accounting/comptes`
**Request body:** `application/json` → `CreateAccountRequest` (required)

**Responses:** 200 → `AccountView`


### GET `/api/accounting/comptes/search`
**Parameters:**
- `query` (query, string, required)

**Responses:** 200 → `AccountView[]`


### GET `/api/accounting/comptes/type/{accountType}`
**Parameters:**
- `accountType` (path, string, required)

**Responses:** 200 → `AccountView[]`


### DELETE `/api/accounting/comptes/{accountId}`
**Parameters:**
- `accountId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting/comptes/{accountId}`
**Parameters:**
- `accountId` (path, string(uuid), required)

**Responses:** 200 → `AccountView`


### PUT `/api/accounting/comptes/{accountId}`
**Parameters:**
- `accountId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateAccountRequest` (required)

**Responses:** 200 → `AccountView`


### GET `/api/accounting/ecritures`
**Responses:** 200 → `AccountingEntryView[]`


### POST `/api/accounting/ecritures`
**Request body:** `application/json` → `CreateEntryRequest` (required)

**Responses:** 200 → `AccountingEntryView`


### POST `/api/accounting/ecritures/generate`
**Request body:** `application/json` → `CreateOperationRequest` (required)

**Responses:** 200 → `AccountingEntryView`


### GET `/api/accounting/ecritures/non-validated`
**Responses:** 200 → `AccountingEntryView[]`


### GET `/api/accounting/ecritures/search`
**Parameters:**
- `query` (query, string, optional)
- `journalId` (query, string(uuid), optional)

**Responses:** 200 → `AccountingEntryView[]`


### DELETE `/api/accounting/ecritures/{entryId}`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting/ecritures/{entryId}`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200 → `AccountingEntryView`


### PUT `/api/accounting/ecritures/{entryId}`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateEntryRequest` (required)

**Responses:** 200 → `AccountingEntryView`


### POST `/api/accounting/ecritures/{entryId}/validate`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200 → `AccountingEntryView`


### POST `/api/accounting/invoices/purchase`
**Request body:** `application/json` → `CreateInvoiceAccountingRequest` (required)

**Responses:** 200 → `InvoiceAccountingView`


### POST `/api/accounting/invoices/sale`
**Request body:** `application/json` → `CreateInvoiceAccountingRequest` (required)

**Responses:** 200 → `InvoiceAccountingView`


### POST `/api/accounting/invoices/upload`
**Request body:** `application/json` → `CreateInvoiceUploadRequest` (required)

**Responses:** 200 → `InvoiceUploadView`


### POST `/api/accounting/journals`
**Request body:** `application/json` → `CreateJournalRequest` (required)

**Responses:** 200 → `JournalView`


### GET `/api/accounting/journals/active`
**Responses:** 200 → `JournalView[]`


### DELETE `/api/accounting/journals/{journalId}`
**Parameters:**
- `journalId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting/journals/{journalId}`
**Parameters:**
- `journalId` (path, string(uuid), required)

**Responses:** 200 → `JournalView`


### PUT `/api/accounting/journals/{journalId}`
**Parameters:**
- `journalId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateJournalRequest` (required)

**Responses:** 200 → `JournalView`


### GET `/api/accounting/journals/{journalId}/comptes`
**Parameters:**
- `journalId` (path, string(uuid), required)

**Responses:** 200 → `AccountView[]`


### GET `/api/accounting/operations/by-no-compte`
**Parameters:**
- `accountNo` (query, string, required)

**Responses:** 200 → `AccountingOperationView[]`


### GET `/api/accounting/operations/search`
**Parameters:**
- `query` (query, string, required)

**Responses:** 200 → `AccountingOperationView[]`


### DELETE `/api/accounting/operations/{operationId}`
**Parameters:**
- `operationId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting/operations/{operationId}`
**Parameters:**
- `operationId` (path, string(uuid), required)

**Responses:** 200 → `AccountingOperationView`


### PUT `/api/accounting/operations/{operationId}`
**Parameters:**
- `operationId` (path, string(uuid), required)

**Request body:** `application/json` → `CreateOperationRequest` (required)

**Responses:** 200 → `AccountingOperationView`


### GET `/api/accounting/plan-comptable`
**Responses:** 200 → `PlanAccountView[]`


### POST `/api/accounting/plan-comptable`
**Request body:** `application/json` → `CreatePlanAccountRequest` (required)

**Responses:** 200 → `PlanAccountView`


### GET `/api/accounting/plan-comptable/actifs`
**Responses:** 200 → `PlanAccountView[]`


### POST `/api/accounting/plan-comptable/admin/init-ohada`
**Responses:** 200 → `PlanAccountView[]`


### GET `/api/accounting/plan-comptable/classe/{classe}`
**Parameters:**
- `classe` (path, string, required)

**Responses:** 200 → `PlanAccountView[]`


### POST `/api/accounting/plan-comptable/import`
**Request body:** `application/json` → `CreatePlanAccountRequest[]` (required)

**Responses:** 200 → `PlanAccountView[]`


### GET `/api/accounting/plan-comptable/prefix/{prefix}`
**Parameters:**
- `prefix` (path, string, required)

**Responses:** 200 → `PlanAccountView[]`


### DELETE `/api/accounting/plan-comptable/{planAccountId}`
**Parameters:**
- `planAccountId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting/plan-comptable/{planAccountId}`
**Parameters:**
- `planAccountId` (path, string(uuid), required)

**Responses:** 200 → `PlanAccountView`


### PUT `/api/accounting/plan-comptable/{planAccountId}`
**Parameters:**
- `planAccountId` (path, string(uuid), required)

**Request body:** `application/json` → `CreatePlanAccountRequest` (required)

**Responses:** 200 → `PlanAccountView`


### POST `/api/accounting/pointage/import`
**Request body:** `application/json` → `CreatePointingRequest` (required)

**Responses:** 200 → `PointingView`


### GET `/api/accounting/settings`
**Responses:** 200 → `AccountingSettingView[]`


### PUT `/api/accounting/settings`
**Request body:** `application/json` → `UpsertSettingRequest` (required)

**Responses:** 200 → `AccountingSettingView`


### GET `/api/accounting/settings/{type}`
**Parameters:**
- `type` (path, string, required)

**Responses:** 200 → `AccountingSettingView`


### POST `/api/comptable/lettrage/auto`
**Responses:** 200 → `LetteringView`


### GET `/api/comptable/lettrage/status`
**Responses:** 200 → `object`


### POST `/api/comptable/releve/import/{releveId}`
**Parameters:**
- `releveId` (path, string(uuid), required)

**Responses:** 200 → `object`


### GET `/api/comptable/releve/list`
**Responses:** 200 → `BankStatementPostingView[]`


### POST `/api/comptable/releve/upload`
**Parameters:**
- `compteBancaire` (query, string, required)

**Request body:** `multipart/form-data` → `object`, `application/json` → `CreateBankStatementPostingRequest` (required)

**Responses:** 200


### GET `/api/comptable/stock/impact-comptable/{movementId}`
**Parameters:**
- `movementId` (path, string(uuid), required)

**Responses:** 200 → `StockMovementPostingView`


### POST `/api/comptable/stock/mouvement`
**Request body:** `application/json` → `CreateStockMovementPostingRequest` (required)

**Responses:** 200 → `StockMovementPostingView`


### GET `/api/comptable/stock/mouvements`
**Responses:** 200 → `StockMovementPostingView[]`


### POST `/api/v1/accounting/cash-movements`
**Request body:** `application/json` → `CreateCashRegisterPostingRequest` (required)

**Responses:** 200 → `CashRegisterPostingView`



## accounting-legacy-brouillard-controller

### GET `/api/accounting/brouillards`
**Parameters:**
- `statut` (query, string, optional)
- `type` (query, string, optional)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListBrouillardComptableDto`


### POST `/api/accounting/brouillards/upload`
**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `ApiResponseBrouillardComptableDto`


### DELETE `/api/accounting/brouillards/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting/brouillards/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBrouillardComptableDto`


### POST `/api/accounting/brouillards/{id}/reject`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `BrouillardRejectionRequest` (required)

**Responses:** 200 → `ApiResponseBrouillardComptableDto`


### POST `/api/accounting/brouillards/{id}/validate`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `BrouillardValidationRequest` (optional)

**Responses:** 200 → `ApiResponseBrouillardComptableDto`



## accounting-legacy-operations-controller

### GET `/api/accounting-service/attachments/download/{fileName}`
**Parameters:**
- `fileName` (path, string, required)

**Responses:** 200 → `string(byte)`


### POST `/api/accounting-service/attachments/upload`
**Parameters:**
- `targetType` (query, string, optional)
- `targetId` (query, string(uuid), optional)

**Request body:** `multipart/form-data` → `object`, `application/json` → `CreateAttachmentRequest` (required)

**Responses:** 200 → `AttachmentView`


### GET `/api/accounting-service/exercices`
**Responses:** 200 → `FiscalYearView[]`


### POST `/api/accounting-service/exercices`
**Request body:** `application/json` → `CreateFiscalYearRequest` (required)

**Responses:** 200 → `FiscalYearView`


### GET `/api/accounting-service/exercices/active`
**Responses:** 200 → `FiscalYearView`


### DELETE `/api/accounting-service/exercices/{fiscalYearId}`
**Parameters:**
- `fiscalYearId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting-service/exercices/{fiscalYearId}`
**Parameters:**
- `fiscalYearId` (path, string(uuid), required)

**Responses:** 200 → `FiscalYearView`


### PUT `/api/accounting-service/exercices/{fiscalYearId}`
**Parameters:**
- `fiscalYearId` (path, string(uuid), required)

**Request body:** `application/json` → `CreateFiscalYearRequest` (required)

**Responses:** 200 → `FiscalYearView`


### POST `/api/accounting-service/exercices/{fiscalYearId}/close`
**Parameters:**
- `fiscalYearId` (path, string(uuid), required)

**Responses:** 200 → `FiscalYearView`


### GET `/api/accounting-service/exercices/{fiscalYearId}/periodes`
**Parameters:**
- `fiscalYearId` (path, string(uuid), required)

**Responses:** 200 → `AccountingPeriodView[]`


### GET `/api/accounting-service/immobilisations`
**Responses:** 200 → `FixedAssetView[]`


### POST `/api/accounting-service/immobilisations`
**Request body:** `application/json` → `CreateFixedAssetRequest` (required)

**Responses:** 200 → `FixedAssetView`


### POST `/api/accounting-service/immobilisations/post-depreciation`
**Responses:** 200 → `FixedAssetView[]`


### GET `/api/accounting-service/immobilisations/{fixedAssetId}`
**Parameters:**
- `fixedAssetId` (path, string(uuid), required)

**Responses:** 200 → `FixedAssetView`


### POST `/api/accounting-service/immobilisations/{fixedAssetId}/generate-schedule`
**Parameters:**
- `fixedAssetId` (path, string(uuid), required)

**Responses:** 200 → `object`


### GET `/api/accounting-service/notifications/unread`
**Responses:** 200 → `NotificationView[]`


### POST `/api/accounting-service/notifications/{notificationId}/read`
**Parameters:**
- `notificationId` (path, string(uuid), required)

**Responses:** 200 → `NotificationView`


### GET `/api/accounting-service/periodes`
**Responses:** 200 → `AccountingPeriodView[]`


### POST `/api/accounting-service/periodes`
**Request body:** `application/json` → `CreatePeriodRequest` (required)

**Responses:** 200 → `AccountingPeriodView`


### GET `/api/accounting-service/periodes/by-date`
**Parameters:**
- `date` (query, string(date), required)

**Responses:** 200 → `AccountingPeriodView`


### GET `/api/accounting-service/periodes/code/{code}`
**Parameters:**
- `code` (path, string, required)

**Responses:** 200 → `AccountingPeriodView`


### GET `/api/accounting-service/periodes/non-closed`
**Responses:** 200 → `AccountingPeriodView[]`


### GET `/api/accounting-service/periodes/range`
**Parameters:**
- `startDate` (query, string(date), required)
- `endDate` (query, string(date), required)

**Responses:** 200 → `AccountingPeriodView[]`


### DELETE `/api/accounting-service/periodes/{periodId}`
**Parameters:**
- `periodId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting-service/periodes/{periodId}`
**Parameters:**
- `periodId` (path, string(uuid), required)

**Responses:** 200 → `AccountingPeriodView`


### PUT `/api/accounting-service/periodes/{periodId}`
**Parameters:**
- `periodId` (path, string(uuid), required)

**Request body:** `application/json` → `CreatePeriodRequest` (required)

**Responses:** 200 → `AccountingPeriodView`


### PUT `/api/accounting-service/periodes/{periodId}/close`
**Parameters:**
- `periodId` (path, string(uuid), required)

**Responses:** 200 → `AccountingPeriodView`


### GET `/api/accounting-service/rapport/balance`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `ReportExportView`


### GET `/api/accounting-service/rapport/balance/export/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting-service/rapport/balance/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting-service/rapport/bilan`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `ReportExportView`


### GET `/api/accounting-service/rapport/bilan/export/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting-service/rapport/bilan/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting-service/rapport/compte-resultat`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `ReportExportView`


### GET `/api/accounting-service/rapport/compte-resultat/export/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting-service/rapport/compte-resultat/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting-service/rapport/flux-tresorerie`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `ReportExportView`


### GET `/api/accounting-service/rapport/flux-tresorerie/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting-service/rapport/grand-livre`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `ReportExportView`


### GET `/api/accounting-service/rapport/grand-livre/export/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting-service/rapport/grand-livre/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting-service/rapport/resume-executif`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `ReportExportView`


### GET `/api/accounting-service/rapport/resume-executif/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### POST `/api/accounting-service/tax-declarations/generate`
**Request body:** `application/json` → `CreateTaxDeclarationRequest` (required)

**Responses:** 200 → `TaxDeclarationView`


### GET `/api/accounting-service/tax-declarations/search`
**Parameters:**
- `query` (query, string, required)

**Responses:** 200 → `TaxDeclarationView[]`


### GET `/api/accounting-service/tax-declarations/type/{type}`
**Parameters:**
- `type` (path, string, required)

**Responses:** 200 → `TaxDeclarationView[]`


### DELETE `/api/accounting-service/tax-declarations/{declarationId}`
**Parameters:**
- `declarationId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting-service/tax-declarations/{declarationId}`
**Parameters:**
- `declarationId` (path, string(uuid), required)

**Responses:** 200 → `TaxDeclarationView`


### GET `/api/accounting/attachments/download/{fileName}`
**Parameters:**
- `fileName` (path, string, required)

**Responses:** 200 → `string(byte)`


### POST `/api/accounting/attachments/upload`
**Parameters:**
- `targetType` (query, string, optional)
- `targetId` (query, string(uuid), optional)

**Request body:** `multipart/form-data` → `object`, `application/json` → `CreateAttachmentRequest` (required)

**Responses:** 200 → `AttachmentView`


### GET `/api/accounting/exercices`
**Responses:** 200 → `FiscalYearView[]`


### POST `/api/accounting/exercices`
**Request body:** `application/json` → `CreateFiscalYearRequest` (required)

**Responses:** 200 → `FiscalYearView`


### GET `/api/accounting/exercices/active`
**Responses:** 200 → `FiscalYearView`


### DELETE `/api/accounting/exercices/{fiscalYearId}`
**Parameters:**
- `fiscalYearId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting/exercices/{fiscalYearId}`
**Parameters:**
- `fiscalYearId` (path, string(uuid), required)

**Responses:** 200 → `FiscalYearView`


### PUT `/api/accounting/exercices/{fiscalYearId}`
**Parameters:**
- `fiscalYearId` (path, string(uuid), required)

**Request body:** `application/json` → `CreateFiscalYearRequest` (required)

**Responses:** 200 → `FiscalYearView`


### POST `/api/accounting/exercices/{fiscalYearId}/close`
**Parameters:**
- `fiscalYearId` (path, string(uuid), required)

**Responses:** 200 → `FiscalYearView`


### GET `/api/accounting/exercices/{fiscalYearId}/periodes`
**Parameters:**
- `fiscalYearId` (path, string(uuid), required)

**Responses:** 200 → `AccountingPeriodView[]`


### GET `/api/accounting/immobilisations`
**Responses:** 200 → `FixedAssetView[]`


### POST `/api/accounting/immobilisations`
**Request body:** `application/json` → `CreateFixedAssetRequest` (required)

**Responses:** 200 → `FixedAssetView`


### POST `/api/accounting/immobilisations/post-depreciation`
**Responses:** 200 → `FixedAssetView[]`


### GET `/api/accounting/immobilisations/{fixedAssetId}`
**Parameters:**
- `fixedAssetId` (path, string(uuid), required)

**Responses:** 200 → `FixedAssetView`


### POST `/api/accounting/immobilisations/{fixedAssetId}/generate-schedule`
**Parameters:**
- `fixedAssetId` (path, string(uuid), required)

**Responses:** 200 → `object`


### GET `/api/accounting/notifications/unread`
**Responses:** 200 → `NotificationView[]`


### POST `/api/accounting/notifications/{notificationId}/read`
**Parameters:**
- `notificationId` (path, string(uuid), required)

**Responses:** 200 → `NotificationView`


### GET `/api/accounting/periodes`
**Responses:** 200 → `AccountingPeriodView[]`


### POST `/api/accounting/periodes`
**Request body:** `application/json` → `CreatePeriodRequest` (required)

**Responses:** 200 → `AccountingPeriodView`


### GET `/api/accounting/periodes/by-date`
**Parameters:**
- `date` (query, string(date), required)

**Responses:** 200 → `AccountingPeriodView`


### GET `/api/accounting/periodes/code/{code}`
**Parameters:**
- `code` (path, string, required)

**Responses:** 200 → `AccountingPeriodView`


### GET `/api/accounting/periodes/non-closed`
**Responses:** 200 → `AccountingPeriodView[]`


### GET `/api/accounting/periodes/range`
**Parameters:**
- `startDate` (query, string(date), required)
- `endDate` (query, string(date), required)

**Responses:** 200 → `AccountingPeriodView[]`


### DELETE `/api/accounting/periodes/{periodId}`
**Parameters:**
- `periodId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting/periodes/{periodId}`
**Parameters:**
- `periodId` (path, string(uuid), required)

**Responses:** 200 → `AccountingPeriodView`


### PUT `/api/accounting/periodes/{periodId}`
**Parameters:**
- `periodId` (path, string(uuid), required)

**Request body:** `application/json` → `CreatePeriodRequest` (required)

**Responses:** 200 → `AccountingPeriodView`


### PUT `/api/accounting/periodes/{periodId}/close`
**Parameters:**
- `periodId` (path, string(uuid), required)

**Responses:** 200 → `AccountingPeriodView`


### POST `/api/accounting/tax-declarations/generate`
**Request body:** `application/json` → `CreateTaxDeclarationRequest` (required)

**Responses:** 200 → `TaxDeclarationView`


### GET `/api/accounting/tax-declarations/search`
**Parameters:**
- `query` (query, string, required)

**Responses:** 200 → `TaxDeclarationView[]`


### GET `/api/accounting/tax-declarations/type/{type}`
**Parameters:**
- `type` (path, string, required)

**Responses:** 200 → `TaxDeclarationView[]`


### DELETE `/api/accounting/tax-declarations/{declarationId}`
**Parameters:**
- `declarationId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting/tax-declarations/{declarationId}`
**Parameters:**
- `declarationId` (path, string(uuid), required)

**Responses:** 200 → `TaxDeclarationView`


### POST `/api/comptable/cloture/annuler/{periodeId}`
**Parameters:**
- `periodeId` (path, string(uuid), required)

**Responses:** 200 → `ClosingRunView`


### POST `/api/comptable/cloture/mensuelle/{periodeId}`
**Parameters:**
- `periodeId` (path, string(uuid), required)

**Responses:** 200 → `ClosingRunView`


### GET `/api/comptable/cloture/status/{periodeId}`
**Parameters:**
- `periodeId` (path, string(uuid), required)

**Responses:** 200 → `object`


### POST `/api/comptable/sync/elasticsearch`
**Responses:** 200 → `SynchronizationJobView`


### POST `/api/comptable/sync/redis/clear`
**Responses:** 200 → `object`


### GET `/api/comptable/sync/status`
**Responses:** 200 → `object`


### POST `/api/debug/kafka/test`
**Responses:** 200 → `object`


### GET `/api/debug/organization/info`
**Responses:** 200 → `object`


### DELETE `/api/debug/redis/clear/{key}`
**Parameters:**
- `key` (path, string, required)

**Responses:** 200 → `object`


### GET `/api/debug/redis/test`
**Responses:** 200 → `object`


### POST `/api/debug/redis/test`
**Responses:** 200 → `object`


### POST `/api/debug/sync/test`
**Responses:** 200 → `SynchronizationJobView`



## accounting-legacy-rapport-controller

### GET `/api/accounting/rapport/balance`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `ApiResponseBalanceDesComptesDto`


### GET `/api/accounting/rapport/balance/export/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting/rapport/balance/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting/rapport/bilan`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `ApiResponseBilanDto`


### GET `/api/accounting/rapport/bilan/export/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting/rapport/bilan/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting/rapport/compte-resultat`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `ApiResponseCompteResultatDto`


### GET `/api/accounting/rapport/compte-resultat/export/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting/rapport/compte-resultat/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting/rapport/flux-tresorerie`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `ApiResponseCashFlowDto`


### GET `/api/accounting/rapport/flux-tresorerie/export/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting/rapport/flux-tresorerie/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting/rapport/grand-livre`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `ApiResponseListGrandLivreDto`


### GET `/api/accounting/rapport/grand-livre/export/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting/rapport/grand-livre/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting/rapport/resume-executif`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `ApiResponseExecutiveSummaryDto`


### GET `/api/accounting/rapport/resume-executif/export/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`


### GET `/api/accounting/rapport/resume-executif/pdf`
**Parameters:**
- `date_debut` (query, string(date), required)
- `date_fin` (query, string(date), required)

**Responses:** 200 → `string(byte)`



## accounting-operations-controller

### GET `/api/accounting-service/attachments`
**Responses:** 200 → `AttachmentView[]`


### POST `/api/accounting-service/attachments`
**Request body:** `application/json` → `CreateAttachmentRequest` (required)

**Responses:** 200 → `AttachmentView`


### GET `/api/accounting-service/closing-runs`
**Responses:** 200 → `ClosingRunView[]`


### POST `/api/accounting-service/closing-runs`
**Request body:** `application/json` → `StartClosingRunRequest` (required)

**Responses:** 200 → `ClosingRunView`


### POST `/api/accounting-service/closing-runs/{runId}/complete`
**Parameters:**
- `runId` (path, string(uuid), required)

**Responses:** 200 → `ClosingRunView`


### GET `/api/accounting-service/dashboard`
**Responses:** 200 → `AccountingDashboardView`


### GET `/api/accounting-service/fiscal-years`
**Responses:** 200 → `FiscalYearView[]`


### POST `/api/accounting-service/fiscal-years`
**Request body:** `application/json` → `CreateFiscalYearRequest` (required)

**Responses:** 200 → `FiscalYearView`


### POST `/api/accounting-service/fiscal-years/{fiscalYearId}/close`
**Parameters:**
- `fiscalYearId` (path, string(uuid), required)

**Responses:** 200 → `FiscalYearView`


### GET `/api/accounting-service/fixed-assets`
**Responses:** 200 → `FixedAssetView[]`


### POST `/api/accounting-service/fixed-assets`
**Request body:** `application/json` → `CreateFixedAssetRequest` (required)

**Responses:** 200 → `FixedAssetView`


### POST `/api/accounting-service/fixed-assets/{fixedAssetId}/depreciate`
**Parameters:**
- `fixedAssetId` (path, string(uuid), required)

**Request body:** `application/json` → `DepreciateFixedAssetRequest` (required)

**Responses:** 200 → `FixedAssetView`


### GET `/api/accounting-service/notifications`
**Responses:** 200 → `NotificationView[]`


### POST `/api/accounting-service/notifications`
**Request body:** `application/json` → `CreateNotificationRequest` (required)

**Responses:** 200 → `NotificationView`


### POST `/api/accounting-service/notifications/{notificationId}/acknowledge`
**Parameters:**
- `notificationId` (path, string(uuid), required)

**Responses:** 200 → `NotificationView`


### GET `/api/accounting-service/periods`
**Responses:** 200 → `AccountingPeriodView[]`


### POST `/api/accounting-service/periods`
**Request body:** `application/json` → `CreatePeriodRequest` (required)

**Responses:** 200 → `AccountingPeriodView`


### POST `/api/accounting-service/periods/{periodId}/close`
**Parameters:**
- `periodId` (path, string(uuid), required)

**Responses:** 200 → `AccountingPeriodView`


### GET `/api/accounting-service/report-exports`
**Responses:** 200 → `ReportExportView[]`


### POST `/api/accounting-service/report-exports`
**Request body:** `application/json` → `GenerateReportExportRequest` (required)

**Responses:** 200 → `ReportExportView`


### GET `/api/accounting-service/synchronization-jobs`
**Responses:** 200 → `SynchronizationJobView[]`


### POST `/api/accounting-service/synchronization-jobs`
**Request body:** `application/json` → `StartSynchronizationJobRequest` (required)

**Responses:** 200 → `SynchronizationJobView`


### POST `/api/accounting-service/synchronization-jobs/{jobId}/complete`
**Parameters:**
- `jobId` (path, string(uuid), required)

**Request body:** `application/json` → `CompleteSynchronizationJobRequest` (required)

**Responses:** 200 → `SynchronizationJobView`


### GET `/api/accounting-service/tax-declarations`
**Responses:** 200 → `TaxDeclarationView[]`


### POST `/api/accounting-service/tax-declarations`
**Request body:** `application/json` → `CreateTaxDeclarationRequest` (required)

**Responses:** 200 → `TaxDeclarationView`


### POST `/api/accounting-service/tax-declarations/{declarationId}/submit`
**Parameters:**
- `declarationId` (path, string(uuid), required)

**Responses:** 200 → `TaxDeclarationView`



## accounting-period-controller

### GET `/api/accounting/periods`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `fiscalYearId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListAccountingPeriodResponse`


### POST `/api/accounting/periods`
**Request body:** `application/json` → `CreateAccountingPeriodRequest` (required)

**Responses:** 200 → `ApiResponseAccountingPeriodResponse`


### POST `/api/accounting/periods/{periodId}/close`
**Parameters:**
- `periodId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAccountingPeriodResponse`



## accounting-read-controller

### GET `/api/accounting/journals`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListAccountingJournalResponse`


### GET `/api/accounting/open-items/payables`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListOpenAccountingItemResponse`


### GET `/api/accounting/open-items/receivables`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListOpenAccountingItemResponse`



## accounting-reference-controller

### GET `/api/accounting-service/reference-data/organizations/my`
**Responses:** 200 → `OrganizationSummaryView[]`


### GET `/api/accounting-service/reference-data/reporting`
**Responses:** 200 → `AccountingReferenceDataView`



## accounting-report-controller

### GET `/api/accounting/reports/aged-balance`
**Parameters:**
- `referenceDate` (query, string(date), optional)

**Responses:** 200 → `AgedBalance`


### GET `/api/accounting/reports/balance-sheet`
**Parameters:**
- `from` (query, string(date), required)
- `to` (query, string(date), required)

**Responses:** 200 → `BalanceSheet`


### GET `/api/accounting/reports/cash-flow`
**Parameters:**
- `from` (query, string(date), required)
- `to` (query, string(date), required)

**Responses:** 200 → `CashFlowStatement`


### GET `/api/accounting/reports/general-ledger`
**Parameters:**
- `from` (query, string(date), required)
- `to` (query, string(date), required)

**Responses:** 200 → `GeneralLedger`


### GET `/api/accounting/reports/income-statement`
**Parameters:**
- `from` (query, string(date), required)
- `to` (query, string(date), required)

**Responses:** 200 → `IncomeStatement`


### GET `/api/accounting/reports/trial-balance`
**Parameters:**
- `from` (query, string(date), required)
- `to` (query, string(date), required)

**Responses:** 200 → `TrialBalance`



## accounting-workflow-controller

### GET `/api/accounting-service/workflows/closing/preview`
**Responses:** 200 → `AccountingClosingPreviewView`



## actor-address-book-controller

### GET `/api/actors/{actorId}/addresses`
**Parameters:**
- `actorId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListAddressResponse`


### POST `/api/actors/{actorId}/addresses`
**Parameters:**
- `actorId` (path, string(uuid), required)

**Request body:** `application/json` → `NestedAddressRequest` (required)

**Responses:** 200 → `ApiResponseAddressResponse`


### DELETE `/api/actors/{actorId}/addresses/{addressId}`
**Parameters:**
- `actorId` (path, string(uuid), required)
- `addressId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/actors/{actorId}/contacts`
**Parameters:**
- `actorId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListContactResponse`


### POST `/api/actors/{actorId}/contacts`
**Parameters:**
- `actorId` (path, string(uuid), required)

**Request body:** `application/json` → `NestedContactRequest` (required)

**Responses:** 200 → `ApiResponseContactResponse`


### DELETE `/api/actors/{actorId}/contacts/{contactId}`
**Parameters:**
- `actorId` (path, string(uuid), required)
- `contactId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`



## actor-controller

### POST `/api/actors`
**Request body:** `application/json` → `CreateActorRequest` (required)

**Responses:** 200 → `ApiResponseActorResponse`


### GET `/api/actors/me`
**Responses:** 200 → `ApiResponseBusinessActorResponse`


### PUT `/api/actors/me`
**Request body:** `application/json` → `BusinessActorRequest` (required)

**Responses:** 200 → `ApiResponseBusinessActorResponse`


### PUT `/api/actors/me/identity`
**Request body:** `application/json` → `UpdateActorRequest` (required)

**Responses:** 200 → `ApiResponseActorResponse`


### POST `/api/actors/me/reactivate`
**Responses:** 200 → `ApiResponseBusinessActorResponse`


### POST `/api/actors/onboarding`
**Request body:** `application/json` → `BusinessActorRequest` (required)

**Responses:** 200 → `ApiResponseBusinessActorResponse`


### PUT `/api/actors/{actorId}`
**Parameters:**
- `actorId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateActorRequest` (required)

**Responses:** 200 → `ApiResponseActorResponse`



## actor-financial-profile-controller

### POST `/api/third-parties/actors/{actorId}/financial-profile`
**Parameters:**
- `actorId` (path, string(uuid), required)

**Request body:** `application/json` → `EnsureActorFinancialProfileRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`



## address-controller

### GET `/api/addresses`
**Parameters:**
- `X-Tenant-Id` (header, string(uuid), required)
- `addressableType` (query, string, required)
- `addressableId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListAddressResponse`


### POST `/api/addresses`
**Parameters:**
- `X-Tenant-Id` (header, string(uuid), required)

**Request body:** `application/json` → `CreateAddressRequest` (required)

**Responses:** 200 → `ApiResponseAddressResponse`


### DELETE `/api/addresses/{addressId}`
**Parameters:**
- `X-Tenant-Id` (header, string(uuid), required)
- `addressId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`



## admin-redacteur-controller

### GET `/api/v1/newsletter/admin/redacteurs/pending`
**Parameters:**
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `RedacteurRequestResponse[]`


### GET `/api/v1/newsletter/admin/redacteurs/pending/count`
**Responses:** 200 → `integer(int64)`


### GET `/api/v1/newsletter/admin/redacteurs/requests`
**Parameters:**
- `status` (query, string, optional)

**Responses:** 200 → `RedacteurRequestResponse[]`


### GET `/api/v1/newsletter/admin/redacteurs/requests/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `RedacteurRequestResponse`


### POST `/api/v1/newsletter/admin/redacteurs/requests/{id}/activate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `RedacteurRequestResponse`


### POST `/api/v1/newsletter/admin/redacteurs/requests/{id}/approve`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `ApprovalRequest` (required)

**Responses:** 200 → `RedacteurRequestResponse`


### POST `/api/v1/newsletter/admin/redacteurs/requests/{id}/reject`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RejectionRequest` (required)

**Responses:** 200 → `RedacteurRequestResponse`


### POST `/api/v1/newsletter/admin/redacteurs/requests/{id}/revoke`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `RedacteurRequestResponse`



## administration-controller

### GET `/api/administration/audit`
**Parameters:**
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListAdministrationAuditResponse`


### GET `/api/administration/governance/agencies`
**Parameters:**
- `organizationId` (query, string(uuid), optional)
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListAgencyResponse`


### POST `/api/administration/governance/agencies/{agencyId}`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `GovernanceActionRequest` (required)

**Responses:** 200 → `ApiResponseAgencyResponse`


### GET `/api/administration/governance/business-actors`
**Parameters:**
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListBusinessActorResponse`


### GET `/api/administration/governance/business-actors/all`
**Parameters:**
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListBusinessActorResponse`


### POST `/api/administration/governance/business-actors/{businessActorId}`
**Parameters:**
- `businessActorId` (path, string(uuid), required)

**Request body:** `application/json` → `GovernanceActionRequest` (required)

**Responses:** 200 → `ApiResponseBusinessActorResponse`


### POST `/api/administration/governance/business-actors/{primaryBusinessActorId}/merge/{duplicateBusinessActorId}`
**Parameters:**
- `primaryBusinessActorId` (path, string(uuid), required)
- `duplicateBusinessActorId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBusinessActorResponse`


### POST `/api/administration/governance/identity-onboarding/{userId}`
**Parameters:**
- `userId` (path, string(uuid), required)

**Request body:** `application/json` → `GovernanceActionRequest` (required)

**Responses:** 200 → `ApiResponseIdentityOnboardingGovernanceResponse`


### GET `/api/administration/governance/organizations`
**Parameters:**
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListOrganizationResponse`


### GET `/api/administration/governance/organizations/all`
**Parameters:**
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListOrganizationResponse`


### POST `/api/administration/governance/organizations/{organizationId}`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `GovernanceActionRequest` (required)

**Responses:** 200 → `ApiResponseOrganizationResponse`


### POST `/api/administration/governance/organizations/{organizationId}/all`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `GovernanceActionRequest` (required)

**Responses:** 200 → `ApiResponseOrganizationResponse`


### GET `/api/administration/permissions`
**Responses:** 200 → `ApiResponseListAdministrationPermissionResponse`


### GET `/api/administration/role-templates`
**Responses:** 200 → `ApiResponseListAdministrativeRoleTemplateResponse`


### POST `/api/administration/role-templates/{templateCode}/provision`
**Parameters:**
- `templateCode` (path, string, required)

**Responses:** 200 → `ApiResponseAdministrationRoleResponse`


### GET `/api/administration/roles`
**Responses:** 200 → `ApiResponseListAdministrationRoleResponse`


### POST `/api/administration/roles`
**Request body:** `application/json` → `CreateAdministrativeRoleRequest` (required)

**Responses:** 200 → `ApiResponseAdministrationRoleResponse`


### POST `/api/administration/roles/defaults`
**Responses:** 200 → `ApiResponseListAdministrationRoleResponse`


### DELETE `/api/administration/roles/{roleId}`
**Parameters:**
- `roleId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/administration/roles/{roleId}`
**Parameters:**
- `roleId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAdministrationRoleResponse`


### PATCH `/api/administration/roles/{roleId}`
**Parameters:**
- `roleId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateAdministrativeRoleRequest` (required)

**Responses:** 200 → `ApiResponseAdministrationRoleResponse`


### POST `/api/administration/roles/{roleId}/clone`
**Parameters:**
- `roleId` (path, string(uuid), required)

**Request body:** `application/json` → `CloneAdministrativeRoleRequest` (required)

**Responses:** 200 → `ApiResponseAdministrationRoleResponse`


### PUT `/api/administration/roles/{roleId}/permissions`
**Parameters:**
- `roleId` (path, string(uuid), required)

**Request body:** `application/json` → `ReplaceRolePermissionsRequest` (required)

**Responses:** 200 → `ApiResponseAdministrationRoleResponse`


### GET `/api/administration/settings/general-options`
**Responses:** 200 → `ApiResponseAdministrationGeneralOptionsResponse`


### PUT `/api/administration/settings/general-options`
**Request body:** `application/json` → `UpdateAdministrativeGeneralOptionsRequest` (required)

**Responses:** 200 → `ApiResponseAdministrationGeneralOptionsResponse`


### GET `/api/administration/settings/platform-options`
**Responses:** 200 → `ApiResponseAdministrativePlatformOptionsResponse`


### PUT `/api/administration/settings/platform-options`
**Request body:** `application/json` → `UpdateAdministrativePlatformOptionsRequest` (required)

**Responses:** 200 → `ApiResponseAdministrativePlatformOptionsResponse`


### GET `/api/administration/users`
**Responses:** 200 → `ApiResponseListAdministrationUserResponse`


### GET `/api/administration/users/{userId}/roles`
**Parameters:**
- `userId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListAdministrationUserRoleAssignmentResponse`


### POST `/api/administration/users/{userId}/roles`
**Parameters:**
- `userId` (path, string(uuid), required)

**Request body:** `application/json` → `AssignAdministrativeRoleRequest` (required)

**Responses:** 200 → `ApiResponseAdministrationUserRoleAssignmentResponse`


### DELETE `/api/administration/users/{userId}/roles/{assignmentId}`
**Parameters:**
- `userId` (path, string(uuid), required)
- `assignmentId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`



## advanced-asset-management-controller

### GET `/api/organizations/{organizationId}/advanced-assets`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListAssetProfileResponse`


### GET `/api/organizations/{organizationId}/advanced-assets/overview`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAdvancedAssetOverview`


### GET `/api/resources/{resourceId}/asset-profile`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAssetProfileResponse`


### PUT `/api/resources/{resourceId}/asset-profile`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Request body:** `application/json` → `UpsertAssetProfileRequest` (required)

**Responses:** 200 → `ApiResponseAssetProfileResponse`


### POST `/api/resources/{resourceId}/retire`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Request body:** `application/json` → `RetireAssetRequest` (required)

**Responses:** 200 → `ApiResponseAssetProfileResponse`



## agency-controller

### GET `/api/organizations/{organizationId}/agencies`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListAgencyResponse`


### POST `/api/organizations/{organizationId}/agencies`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `CreateAgencyRequest` (required)

**Responses:** 200 → `ApiResponseAgencyResponse`


### PATCH `/api/organizations/{organizationId}/agencies/{agencyId}`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateAgencyRequest` (required)

**Responses:** 200 → `ApiResponseAgencyResponse`


### POST `/api/organizations/{organizationId}/agencies/{agencyId}/activate`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `GovernanceActionRequest` (required)

**Responses:** 200 → `ApiResponseAgencyResponse`


### POST `/api/organizations/{organizationId}/agencies/{agencyId}/close`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `GovernanceActionRequest` (required)

**Responses:** 200 → `ApiResponseAgencyResponse`


### POST `/api/organizations/{organizationId}/agencies/{agencyId}/suspend`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `GovernanceActionRequest` (required)

**Responses:** 200 → `ApiResponseAgencyResponse`



## agency-payments-controller

### GET `/api/payments/agencies/overview`
**Parameters:**
- `agencyIds` (query, string(uuid)[], optional)
- `from` (query, string(date-time), optional)
- `to` (query, string(date-time), optional)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseOverview`


### GET `/api/payments/agencies/withdrawal-requests`
**Responses:** 200 → `ApiResponseListApprovalResponse`


### POST `/api/payments/agencies/withdrawal-requests/{requestId}/decision`
**Parameters:**
- `requestId` (path, string(uuid), required)

**Request body:** `application/json` → `DecisionRequest` (required)

**Responses:** 200 → `ApiResponseApprovalResponse`


### GET `/api/payments/agencies/{agencyId}/withdrawal-policy`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePolicy`


### PUT `/api/payments/agencies/{agencyId}/withdrawal-policy`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `CeilingRequest` (required)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/payments/agencies/{agencyId}/withdrawal-requests`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `ApprovalRequest` (required)

**Responses:** 200 → `ApiResponseApprovalResponse`



## agency-schedule-controller

### GET `/api/agencies/{agencyId}/schedule`
**Parameters:**
- `agencyId` (path, string(uuid), required)
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseAgencyScheduleResponse`


### POST `/api/agencies/{agencyId}/schedule/exceptions`
**Parameters:**
- `agencyId` (path, string(uuid), required)
- `organizationId` (query, string(uuid), required)

**Request body:** `application/json` → `OpeningHoursExceptionRequest` (required)

**Responses:** 200 → `ApiResponseOpeningHoursExceptionResponse`


### DELETE `/api/agencies/{agencyId}/schedule/exceptions/{exceptionId}`
**Parameters:**
- `exceptionId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PUT `/api/agencies/{agencyId}/schedule/regular`
**Parameters:**
- `agencyId` (path, string(uuid), required)
- `organizationId` (query, string(uuid), required)

**Request body:** `application/json` → `RegularOpeningHoursRequest` (required)

**Responses:** 200 → `ApiResponseListOpeningHoursResponse`


### GET `/api/agencies/{agencyId}/schedule/status`
**Parameters:**
- `agencyId` (path, string(uuid), required)
- `organizationId` (query, string(uuid), required)
- `at` (query, string(date-time), optional)

**Responses:** 200 → `ApiResponseAgencyOpenStatusResponse`



## application-launcher-controller

### GET `/api/public/application-launcher`
**Responses:** 200 → `ApiResponseListLauncherEntry`


### GET `/api/public/application-launcher/families`
**Responses:** 200 → `ApiResponseListString`



## application-public-file-controller

### POST `/api/application-files`
**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `ApiResponseApplicationFileResponse`



## article-conversion-controller

### GET `/api/manufacturing/conversions`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `productId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListArticleConversion`


### POST `/api/manufacturing/conversions`
**Request body:** `application/json` → `DefineConversionRequest` (required)

**Responses:** 200 → `ApiResponseArticleConversion`



## article-requalification-controller

### POST `/api/material-stock/requalifications`
**Request body:** `application/json` → `RequalifyArticleRequest` (required)

**Responses:** 200 → `ApiResponseObject`



## article-stock-rule-controller

### GET `/api/product-core/products/{productId}/stock-rules`
**Parameters:**
- `productId` (path, string(uuid), required)
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseStockRuleResponse`


### PUT `/api/product-core/products/{productId}/stock-rules`
**Parameters:**
- `productId` (path, string(uuid), required)

**Request body:** `application/json` → `StockRuleRequest` (required)

**Responses:** 200 → `ApiResponseStockRuleResponse`



## asset-portfolio-controller

### GET `/api/organizations/{organizationId}/agencies/{agencyId}/asset-portfolio`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAssetPortfolioView`


### GET `/api/organizations/{organizationId}/asset-portfolio`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAssetPortfolioView`


### GET `/api/warehouses/{warehouseId}/asset-portfolio`
**Parameters:**
- `warehouseId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAssetPortfolioView`



## attribute-definition-controller

### GET `/api/product-core/attribute-definitions`
**Responses:** 200 → `ApiResponseListAttributeDefinitionView`


### POST `/api/product-core/attribute-definitions`
**Request body:** `application/json` → `CreateRequest` (required)

**Responses:** 200 → `ApiResponseAttributeDefinitionView`



## audit-log-controller

### GET `/api/treasury/audit-logs`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListAuditLogResponse`


### GET `/api/treasury/audit-logs/entity`
**Parameters:**
- `entityId` (query, string(uuid), required)
- `entityType` (query, string, required)

**Responses:** 200 → `ApiResponseListAuditLogResponse`



## auth-authorization-controller

### POST `/api/auth/authorize`
**Parameters:**
- `Authorization` (header, string, optional)

**Request body:** `application/json` → `AuthorizeRequest` (required)

**Responses:** 200 → `ApiResponseObject`



## auth-controller

### POST `/api/auth/captcha`
**Responses:** 200 → `ApiResponseCaptchaChallengeResponse`


### POST `/api/auth/captcha/verify`
**Request body:** `application/json` → `VerifyCaptchaRequest` (required)

**Responses:** 200 → `ApiResponseCaptchaVerificationResponse`


### POST `/api/auth/change-password`
**Request body:** `application/json` → `ChangePasswordRequest` (required)

**Responses:** 200 → `ApiResponseUserAccountResponse`


### POST `/api/auth/discover-contexts`
**Request body:** `application/json` → `LoginRequest` (required)

**Responses:** 200 → `ApiResponseDiscoverLoginContextsResponse`


### POST `/api/auth/discover-sign-up-contexts`
**Request body:** `application/json` → `DiscoverSignUpContextsRequest` (required)

**Responses:** 200 → `ApiResponseDiscoverSignUpContextsResponse`


### POST `/api/auth/email-verification/confirm`
**Request body:** `application/json` → `ConfirmEmailVerificationRequest` (required)

**Responses:** 200 → `ApiResponseUserAccountResponse`


### POST `/api/auth/email-verification/request`
**Responses:** 200 → `ApiResponseIssuedAuthChallengeResponse`


### POST `/api/auth/email-verification/resend`
**Request body:** `application/json` → `object` (required)

**Responses:** 200 → `ApiResponseIssuedAuthChallengeResponse`


### POST `/api/auth/forgot-password`
**Request body:** `application/json` → `ForgotPasswordRequest` (required)

**Responses:** 200 → `ApiResponseForgotPasswordResponse`


### POST `/api/auth/identify`
**Request body:** `application/json` → `IdentifyAccountRequest` (required)

**Responses:** 200 → `ApiResponseIdentifyAccountResponse`


### POST `/api/auth/identity-migration/challenge`
**Request body:** `application/json` → `UsernameMigrationChallengeRequest` (required)

**Responses:** 200 → `ApiResponseOtpChallengeResponse`


### POST `/api/auth/identity-migration/confirm`
**Request body:** `application/json` → `UsernameMigrationConfirmRequest` (required)

**Responses:** 200 → `ApiResponseUserAccountResponse`


### POST `/api/auth/login`
**Parameters:**
- `X-Auth-Second-Factor` (header, string, optional)

**Request body:** `application/json` → `LoginRequest` (required)

**Responses:** 200 → `ApiResponseObject`


### POST `/api/auth/login/mfa/confirm`
**Request body:** `application/json` → `ConfirmMfaLoginRequest` (required)

**Responses:** 200 → `ApiResponseLoginResponse`


### GET `/api/auth/me/memberships`
**Responses:** 200 → `ApiResponseListUserMembershipResponse`


### POST `/api/auth/me/spaces`
**Request body:** `application/json` → `OwnedSpaceNameRequest` (optional)

**Responses:** 200 → `ApiResponseObject`


### DELETE `/api/auth/me/spaces/{tenantId}`
**Parameters:**
- `tenantId` (path, string(uuid), required)

**Request body:** `application/json` → `DeleteOwnedSpaceRequest` (required)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/auth/me/spaces/{tenantId}/deletion-challenge`
**Parameters:**
- `tenantId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOtpChallengeResponse`


### PUT `/api/auth/me/spaces/{tenantId}/name`
**Parameters:**
- `tenantId` (path, string(uuid), required)

**Request body:** `application/json` → `OwnedSpaceNameRequest` (required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/auth/me/workspaces`
**Parameters:**
- `serviceCode` (query, string, required)

**Responses:** 200 → `ApiResponseListUserWorkspaceResponse`


### POST `/api/auth/mfa/confirm`
**Request body:** `application/json` → `ConfirmMfaRequest` (required)

**Responses:** 200 → `ApiResponseUserAccountResponse`


### POST `/api/auth/mfa/disable`
**Request body:** `application/json` → `DisableMfaRequest` (optional)

**Responses:** 200 → `ApiResponseUserAccountResponse`


### POST `/api/auth/mfa/disable/challenge`
**Responses:** 200 → `ApiResponseOtpChallengeResponse`


### POST `/api/auth/mfa/enable`
**Request body:** `application/json` → `EnableMfaRequest` (required)

**Responses:** 200 → `ApiResponseOtpChallengeResponse`


### POST `/api/auth/otp`
**Request body:** `application/json` → `IssueOtpRequest` (required)

**Responses:** 200 → `ApiResponseOtpChallengeResponse`


### POST `/api/auth/otp/verify`
**Request body:** `application/json` → `VerifyOtpRequest` (required)

**Responses:** 200 → `ApiResponseOtpVerificationResponse`


### POST `/api/auth/passkeys/authentication`
**Responses:** 200 → `ApiResponseObject`


### POST `/api/auth/passkeys/login`
**Request body:** `application/json` → `PasskeyLoginRequest` (required)

**Responses:** 200 → `ApiResponseObject`


### POST `/api/auth/password-reset/issue`
**Request body:** `application/json` → `IssuePasswordResetRequest` (required)

**Responses:** 200 → `ApiResponseIssuedAuthChallengeResponse`


### POST `/api/auth/phone-verification/confirm`
**Request body:** `application/json` → `ConfirmMfaRequest` (required)

**Responses:** 200 → `ApiResponseUserAccountResponse`


### POST `/api/auth/phone-verification/request`
**Request body:** `application/json` → `IssueOtpRequest` (required)

**Responses:** 200 → `ApiResponseOtpChallengeResponse`


### POST `/api/auth/phone/login`
**Request body:** `application/json` → `PhoneLoginConfirmRequest` (required)

**Responses:** 200 → `ApiResponseObject`


### POST `/api/auth/phone/login/request`
**Request body:** `application/json` → `PhoneLoginRequest` (required)

**Responses:** 200 → `ApiResponsePhoneLoginChallengeResponse`


### POST `/api/auth/register`
**Request body:** `application/json` → `RegisterUserRequest` (required)

**Responses:** 200 → `ApiResponseUserAccountResponse`


### POST `/api/auth/reset-password`
**Request body:** `application/json` → `ResetPasswordRequest` (required)

**Responses:** 200 → `ApiResponseUserAccountResponse`


### POST `/api/auth/select-context`
**Request body:** `application/json` → `SelectLoginContextRequest` (required)

**Responses:** 200 → `ApiResponseObject`


### GET `/api/auth/sign-in/approval/{approvalId}`
**Parameters:**
- `approvalId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseObject`


### POST `/api/auth/sign-in/approval/{approvalId}/complete`
**Parameters:**
- `approvalId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseObject`


### POST `/api/auth/sign-in/qr/{sessionId}/complete`
**Parameters:**
- `sessionId` (path, string(uuid), required)

**Request body:** `application/json` → `QrCompleteRequest` (required)

**Responses:** 200 → `ApiResponseObject`


### POST `/api/auth/sign-up`
**Request body:** `application/json` → `PublicSignUpRequest` (required)

**Responses:** 200 → `ApiResponseObject`


### POST `/api/auth/users/{userId}/mfa-exemption`
**Parameters:**
- `userId` (path, string(uuid), required)

**Request body:** `application/json` → `MfaExemptionRequest` (required)

**Responses:** 200 → `ApiResponseUserAccountResponse`


### POST `/api/auth/users/{userId}/reset-password`
**Parameters:**
- `userId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAdminResetPasswordResponse`



## auth-oidc-controller

### GET `/.well-known/oauth-authorization-server`
**Responses:** 200 → `object`


### GET `/.well-known/openid-configuration`
**Responses:** 200 → `object`


### POST `/oauth2/introspect`
**Parameters:**
- `Authorization` (header, string, optional)

**Responses:** 200 → `object`


### POST `/oauth2/token`
**Parameters:**
- `Authorization` (header, string, optional)

**Responses:** 200 → `object`


### GET `/oauth2/userinfo`
**Parameters:**
- `Authorization` (header, string, optional)

**Responses:** 200 → `object`


### POST `/oauth2/userinfo`
**Parameters:**
- `Authorization` (header, string, optional)

**Responses:** 200 → `object`



## auth-work-context-controller

### GET `/api/auth/me/contexts`
**Parameters:**
- `clientId` (query, string, optional)
- `Authorization` (header, string, optional)

**Responses:** 200 → `ApiResponseObject`


### POST `/api/auth/switch-context`
**Parameters:**
- `Authorization` (header, string, optional)

**Request body:** `application/json` → `SwitchContextRequest` (optional)

**Responses:** 200 → `ApiResponseObject`



## bank-account-check-controller

### GET `/api/treasury/bank-accounts/checks`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `bankAccountId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListCheckPaymentResponse`


### POST `/api/treasury/bank-accounts/checks`
**Request body:** `application/json` → `RegisterCheckPaymentRequest` (required)

**Responses:** 200 → `ApiResponseCheckPaymentResponse`


### GET `/api/treasury/bank-accounts/checks/{checkPaymentId}`
**Parameters:**
- `checkPaymentId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCheckPaymentResponse`


### POST `/api/treasury/bank-accounts/checks/{checkPaymentId}/clear`
**Parameters:**
- `checkPaymentId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCheckPaymentResponse`



## bank-account-management-controller

### GET `/api/treasury/bank-accounts/{bankAccountId}/balance-check`
**Parameters:**
- `bankAccountId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBalanceConsistency`


### PUT `/api/treasury/bank-accounts/{bankAccountId}/overdraft`
**Parameters:**
- `bankAccountId` (path, string(uuid), required)

**Request body:** `application/json` → `ConfigureOverdraftRequest` (required)

**Responses:** 200 → `ApiResponseBankAccountResponse`


### PUT `/api/treasury/bank-accounts/{bankAccountId}/status`
**Parameters:**
- `bankAccountId` (path, string(uuid), required)

**Request body:** `application/json` → `ChangeAccountStatusRequest` (required)

**Responses:** 200 → `ApiResponseBankAccountResponse`



## bank-category-controller

### GET `/api/banking/bank-categories`
**Responses:** 200 → `ApiResponseListBankCategoryResponse`


### POST `/api/banking/bank-categories`
**Request body:** `application/json` → `BankCategoryRequest` (required)

**Responses:** 200 → `ApiResponseBankCategoryResponse`


### GET `/api/banking/bank-categories/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBankCategoryResponse`


### POST `/api/banking/bank-categories/{id}/deactivate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBankCategoryResponse`


### GET `/api/treasury/bank-categories`
**Responses:** 200 → `ApiResponseListBankCategoryResponse`


### POST `/api/treasury/bank-categories`
**Request body:** `application/json` → `BankCategoryRequest` (required)

**Responses:** 200 → `ApiResponseBankCategoryResponse`


### GET `/api/treasury/bank-categories/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBankCategoryResponse`


### POST `/api/treasury/bank-categories/{id}/deactivate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBankCategoryResponse`



## bank-controller

### GET `/api/banking/banks`
**Parameters:**
- `activeOnly` (query, boolean, optional)

**Responses:** 200 → `ApiResponseListBankResponse`


### POST `/api/banking/banks`
**Request body:** `application/json` → `RegisterBankRequest` (required)

**Responses:** 200 → `ApiResponseBankResponse`


### GET `/api/banking/banks/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBankResponse`


### POST `/api/banking/banks/{id}/deactivate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBankResponse`


### GET `/api/treasury/banks`
**Parameters:**
- `activeOnly` (query, boolean, optional)

**Responses:** 200 → `ApiResponseListBankResponse`


### POST `/api/treasury/banks`
**Request body:** `application/json` → `RegisterBankRequest` (required)

**Responses:** 200 → `ApiResponseBankResponse`


### GET `/api/treasury/banks/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBankResponse`


### POST `/api/treasury/banks/{id}/deactivate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBankResponse`



## bank-statement-controller

### GET `/api/banking/statements`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `bankAccountId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListBankStatementResponse`


### POST `/api/banking/statements`
**Request body:** `application/json` → `RegisterBankStatementRequest` (required)

**Responses:** 200 → `ApiResponseBankStatementResponse`


### POST `/api/banking/statements/import`
**Request body:** `application/json` → `RegisterBankStatementRequest` (required)

**Responses:** 200 → `ApiResponseBankStatementResponse`


### POST `/api/banking/statements/upload`
**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `ApiResponseStatementUploadResponse`


### GET `/api/banking/statements/{statementId}`
**Parameters:**
- `statementId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBankStatementResponse`


### POST `/api/banking/statements/{statementId}/close`
**Parameters:**
- `statementId` (path, string(uuid), required)
- `confirmIgnored` (query, boolean, optional)

**Responses:** 200 → `ApiResponseBankStatementResponse`


### GET `/api/banking/statements/{statementId}/lines`
**Parameters:**
- `statementId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListStatementLineResponse`


### POST `/api/banking/statements/{statementId}/lines`
**Parameters:**
- `statementId` (path, string(uuid), required)
- `allowDuplicates` (query, boolean, optional)

**Request body:** `application/json` → `ImportStatementLinesRequest` (required)

**Responses:** 200 → `ApiResponseListStatementLineResponse`


### GET `/api/treasury/statements`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `bankAccountId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListBankStatementResponse`


### POST `/api/treasury/statements`
**Request body:** `application/json` → `RegisterBankStatementRequest` (required)

**Responses:** 200 → `ApiResponseBankStatementResponse`


### POST `/api/treasury/statements/import`
**Request body:** `application/json` → `RegisterBankStatementRequest` (required)

**Responses:** 200 → `ApiResponseBankStatementResponse`


### POST `/api/treasury/statements/upload`
**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `ApiResponseStatementUploadResponse`


### GET `/api/treasury/statements/{statementId}`
**Parameters:**
- `statementId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBankStatementResponse`


### POST `/api/treasury/statements/{statementId}/close`
**Parameters:**
- `statementId` (path, string(uuid), required)
- `confirmIgnored` (query, boolean, optional)

**Responses:** 200 → `ApiResponseBankStatementResponse`


### GET `/api/treasury/statements/{statementId}/lines`
**Parameters:**
- `statementId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListStatementLineResponse`


### POST `/api/treasury/statements/{statementId}/lines`
**Parameters:**
- `statementId` (path, string(uuid), required)
- `allowDuplicates` (query, boolean, optional)

**Request body:** `application/json` → `ImportStatementLinesRequest` (required)

**Responses:** 200 → `ApiResponseListStatementLineResponse`



## bank-transaction-controller

### GET `/api/treasury/bank-accounts/{bankAccountId}/transactions`
**Parameters:**
- `bankAccountId` (path, string(uuid), required)
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListBankTransactionResponse`


### GET `/api/treasury/transactions`
**Parameters:**
- `bankAccountId` (query, string(uuid), optional)
- `status` (query, string[], optional)
- `direction` (query, string, optional)
- `dateFrom` (query, string(date), optional)
- `dateTo` (query, string(date), optional)
- `search` (query, string, optional)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseBankTransactionPageResponse`


### POST `/api/treasury/transactions`
**Request body:** `application/json` → `RegisterBankTransactionRequest` (required)

**Responses:** 200 → `ApiResponseBankTransactionResponse`


### GET `/api/treasury/transactions/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBankTransactionResponse`


### POST `/api/treasury/transactions/{id}/cancel`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `ReasonRequest` (required)

**Responses:** 200 → `ApiResponseBankTransactionResponse`


### POST `/api/treasury/transactions/{id}/validate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBankTransactionResponse`



## billing-legacy-documents-controller

### GET `/api/bon-commande`
**Responses:** 200 → `CommercialDocumentView[]`


### POST `/api/bon-commande`
**Request body:** `application/json` → `CreateCommercialDocumentRequest` (required)

**Responses:** 200 → `CommercialDocumentView`


### GET `/api/bon-commande/client/{idClient}`
**Parameters:**
- `idClient` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView[]`


### DELETE `/api/bon-commande/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/bon-commande/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### PUT `/api/bon-commande/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CreateCommercialDocumentRequest` (required)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/bon-commande/{id}/effectuer`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/bon-commande/{id}/payments/bank`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RecordBankSettlementRequest` (required)

**Responses:** 200 → `PaymentView`


### POST `/api/bon-commande/{id}/payments/cashier`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RecordCashierPaymentRequest` (required)

**Responses:** 200 → `PaymentView`


### POST `/api/bon-commande/{id}/sync/accounting-invoice`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `SyncDocumentToAccountingRequest` (optional)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/bon-commande/{id}/sync/cashier-bill`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### GET `/api/bons-achat`
**Responses:** 200 → `CommercialDocumentView[]`


### POST `/api/bons-achat`
**Request body:** `application/json` → `CreateCommercialDocumentRequest` (required)

**Responses:** 200 → `CommercialDocumentView`


### GET `/api/bons-achat/client/{idClient}`
**Parameters:**
- `idClient` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView[]`


### DELETE `/api/bons-achat/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/bons-achat/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### PUT `/api/bons-achat/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CreateCommercialDocumentRequest` (required)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/bons-achat/{id}/effectuer`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/bons-achat/{id}/payments/bank`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RecordBankSettlementRequest` (required)

**Responses:** 200 → `PaymentView`


### POST `/api/bons-achat/{id}/payments/cashier`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RecordCashierPaymentRequest` (required)

**Responses:** 200 → `PaymentView`


### POST `/api/bons-achat/{id}/sync/accounting-invoice`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `SyncDocumentToAccountingRequest` (optional)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/bons-achat/{id}/sync/cashier-bill`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### GET `/api/bons-livraison`
**Responses:** 200 → `CommercialDocumentView[]`


### POST `/api/bons-livraison`
**Request body:** `application/json` → `CreateCommercialDocumentRequest` (required)

**Responses:** 200 → `CommercialDocumentView`


### GET `/api/bons-livraison/client/{idClient}`
**Parameters:**
- `idClient` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView[]`


### DELETE `/api/bons-livraison/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/bons-livraison/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### PUT `/api/bons-livraison/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CreateCommercialDocumentRequest` (required)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/bons-livraison/{id}/effectuer`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/bons-livraison/{id}/payments/bank`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RecordBankSettlementRequest` (required)

**Responses:** 200 → `PaymentView`


### POST `/api/bons-livraison/{id}/payments/cashier`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RecordCashierPaymentRequest` (required)

**Responses:** 200 → `PaymentView`


### POST `/api/bons-livraison/{id}/sync/accounting-invoice`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `SyncDocumentToAccountingRequest` (optional)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/bons-livraison/{id}/sync/cashier-bill`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### GET `/api/documents-commerciaux/non-relies`
**Responses:** 200 → `CommercialDocumentView[]`


### GET `/api/facture-fournisseurs`
**Responses:** 200 → `CommercialDocumentView[]`


### POST `/api/facture-fournisseurs`
**Request body:** `application/json` → `CreateCommercialDocumentRequest` (required)

**Responses:** 200 → `CommercialDocumentView`


### GET `/api/facture-fournisseurs/client/{idClient}`
**Parameters:**
- `idClient` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView[]`


### DELETE `/api/facture-fournisseurs/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/facture-fournisseurs/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### PUT `/api/facture-fournisseurs/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CreateCommercialDocumentRequest` (required)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/facture-fournisseurs/{id}/effectuer`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/facture-fournisseurs/{id}/payments/bank`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RecordBankSettlementRequest` (required)

**Responses:** 200 → `PaymentView`


### POST `/api/facture-fournisseurs/{id}/payments/cashier`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RecordCashierPaymentRequest` (required)

**Responses:** 200 → `PaymentView`


### POST `/api/facture-fournisseurs/{id}/sync/accounting-invoice`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `SyncDocumentToAccountingRequest` (optional)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/facture-fournisseurs/{id}/sync/cashier-bill`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### GET `/api/factures-proforma`
**Responses:** 200 → `CommercialDocumentView[]`


### POST `/api/factures-proforma`
**Request body:** `application/json` → `CreateCommercialDocumentRequest` (required)

**Responses:** 200 → `CommercialDocumentView`


### GET `/api/factures-proforma/client/{idClient}`
**Parameters:**
- `idClient` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView[]`


### DELETE `/api/factures-proforma/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/factures-proforma/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### PUT `/api/factures-proforma/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CreateCommercialDocumentRequest` (required)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/factures-proforma/{id}/effectuer`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/factures-proforma/{id}/payments/bank`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RecordBankSettlementRequest` (required)

**Responses:** 200 → `PaymentView`


### POST `/api/factures-proforma/{id}/payments/cashier`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RecordCashierPaymentRequest` (required)

**Responses:** 200 → `PaymentView`


### POST `/api/factures-proforma/{id}/sync/accounting-invoice`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `SyncDocumentToAccountingRequest` (optional)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/factures-proforma/{id}/sync/cashier-bill`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### GET `/api/v1/facturation/bon-receptions`
**Responses:** 200 → `CommercialDocumentView[]`


### POST `/api/v1/facturation/bon-receptions`
**Request body:** `application/json` → `CreateCommercialDocumentRequest` (required)

**Responses:** 200 → `CommercialDocumentView`


### DELETE `/api/v1/facturation/bon-receptions/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/v1/facturation/bon-receptions/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### PUT `/api/v1/facturation/bon-receptions/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CreateCommercialDocumentRequest` (required)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/v1/facturation/bon-receptions/{id}/effectuer`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/v1/facturation/bon-receptions/{id}/payments/bank`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RecordBankSettlementRequest` (required)

**Responses:** 200 → `PaymentView`


### POST `/api/v1/facturation/bon-receptions/{id}/payments/cashier`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RecordCashierPaymentRequest` (required)

**Responses:** 200 → `PaymentView`


### POST `/api/v1/facturation/bon-receptions/{id}/sync/accounting-invoice`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `SyncDocumentToAccountingRequest` (optional)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/v1/facturation/bon-receptions/{id}/sync/cashier-bill`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### GET `/api/v1/facturation/note-credits`
**Responses:** 200 → `CommercialDocumentView[]`


### POST `/api/v1/facturation/note-credits`
**Request body:** `application/json` → `CreateCommercialDocumentRequest` (required)

**Responses:** 200 → `CommercialDocumentView`


### DELETE `/api/v1/facturation/note-credits/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/v1/facturation/note-credits/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`


### PUT `/api/v1/facturation/note-credits/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CreateCommercialDocumentRequest` (required)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/v1/facturation/note-credits/{id}/payments/bank`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RecordBankSettlementRequest` (required)

**Responses:** 200 → `PaymentView`


### POST `/api/v1/facturation/note-credits/{id}/payments/cashier`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RecordCashierPaymentRequest` (required)

**Responses:** 200 → `PaymentView`


### POST `/api/v1/facturation/note-credits/{id}/sync/accounting-invoice`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `SyncDocumentToAccountingRequest` (optional)

**Responses:** 200 → `CommercialDocumentView`


### POST `/api/v1/facturation/note-credits/{id}/sync/cashier-bill`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CommercialDocumentView`



## billing-legacy-payments-controller

### GET `/api/paiement`
**Responses:** 200 → `PaymentView[]`


### POST `/api/paiement`
**Request body:** `application/json` → `CreatePaymentRequest` (required)

**Responses:** 200 → `PaymentView`


### GET `/api/paiement/client/{clientId}`
**Parameters:**
- `clientId` (path, string(uuid), required)

**Responses:** 200 → `PaymentView[]`


### GET `/api/paiement/facture/{factureId}`
**Parameters:**
- `factureId` (path, string(uuid), required)

**Responses:** 200 → `PaymentView[]`


### DELETE `/api/paiement/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/paiement/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `PaymentView`


### PUT `/api/paiement/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `UpdatePaymentRequest` (required)

**Responses:** 200 → `PaymentView`



## billing-sales-core

### GET `/api/factures`
Récupérer toutes les factures

**Responses:** 200 → `FactureResponse[]`


### POST `/api/factures`
Créer une facture client

**Request body:** `application/json` → `CreateFactureRequest` (required)

**Responses:** 201 → `FactureResponse`


### GET `/api/factures-fournisseur`
Récupérer toutes les factures fournisseur

**Responses:** 200 → `FactureFournisseurResponse[]`


### POST `/api/factures-fournisseur`
Créer une facture fournisseur

**Request body:** `application/json` → `CreateFactureFournisseurRequest` (required)

**Responses:** 201 → `FactureFournisseurResponse`


### GET `/api/factures-fournisseur/agence/{agencyId}`
Récupérer les factures fournisseur par agence

**Parameters:**
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `FactureFournisseurResponse[]`


### GET `/api/factures-fournisseur/organisation/{organizationId}`
Récupérer les factures fournisseur par organisation

**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `FactureFournisseurResponse[]`


### DELETE `/api/factures-fournisseur/{id}`
Supprimer une facture fournisseur

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 204


### GET `/api/factures-fournisseur/{id}`
Récupérer une facture fournisseur par ID

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `FactureFournisseurResponse`


### PUT `/api/factures-fournisseur/{id}`
Mettre à jour une facture fournisseur

**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CreateFactureFournisseurRequest` (required)

**Responses:** 200 → `FactureFournisseurResponse`


### GET `/api/factures/agence/{agencyId}`
Récupérer les factures par agence

**Parameters:**
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `FactureResponse[]`


### GET `/api/factures/client/{clientId}`
Récupérer les factures d'un client

**Parameters:**
- `clientId` (path, string(uuid), required)

**Responses:** 200 → `FactureResponse[]`


### GET `/api/factures/en-retard`
Récupérer les factures en retard

**Responses:** 200 → `FactureResponse[]`


### GET `/api/factures/etat/{etat}`
Récupérer les factures par état

**Parameters:**
- `etat` (path, string, required)

**Responses:** 200 → `FactureResponse[]`


### GET `/api/factures/non-payees`
Récupérer les factures non payées

**Responses:** 200 → `FactureResponse[]`


### GET `/api/factures/numero/{numero}`
Récupérer une facture par numéro

**Parameters:**
- `numero` (path, string, required)

**Responses:** 200 → `FactureResponse`


### GET `/api/factures/organisation/{organizationId}`
Récupérer les factures par organisation

**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `FactureResponse[]`


### PUT `/api/factures/purchases/accounted/{factureId}`
Mark a supplier invoice as accounted (callback from the accounting backend)

**Parameters:**
- `factureId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/factures/purchases/{factureId}`
Get a supplier invoice by id (proxied from account)

**Parameters:**
- `factureId` (path, string(uuid), required)

**Responses:** 200 → `object`


### PUT `/api/factures/sales/accounted/{factureId}`
Mark a client invoice as accounted (callback from the accounting backend)

**Parameters:**
- `factureId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/factures/sales/{factureId}`
Get a client invoice by id (proxied from account)

**Parameters:**
- `factureId` (path, string(uuid), required)

**Responses:** 200 → `object`


### GET `/api/factures/vendeur/{sellerId}`
Récupérer les factures créées par un vendeur

**Parameters:**
- `sellerId` (path, string(uuid), required)

**Responses:** 200 → `FactureResponse[]`


### DELETE `/api/factures/{id}`
Supprimer une facture

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 204


### GET `/api/factures/{id}`
Récupérer une facture par ID

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `FactureResponse`


### PUT `/api/factures/{id}`
Mettre à jour une facture

**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CreateFactureRequest` (required)

**Responses:** 200 → `FactureResponse`


### PUT `/api/factures/{id}/paiement`
Enregistrer un paiement partiel ou total

**Parameters:**
- `id` (path, string(uuid), required)
- `montant` (query, number, required)

**Responses:** 200 → `FactureResponse`


### PUT `/api/factures/{id}/paye`
Solder une facture sans encaissement (ajustement motivé)

**Parameters:**
- `id` (path, string(uuid), required)
- `motif` (query, string, required)

**Responses:** 200 → `FactureResponse`


### GET `/api/fournisseurs`
List suppliers

**Responses:** 200 → `UpdatedClientResponse[]`


### GET `/api/fournisseurs/{id}`
Get a supplier by id

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `UpdatedClientResponse`


### GET `/api/organizations/{organizationId}/branding`
Get an organization's branding

**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `OrganizationBrandingResponse`


### GET `/api/pos-sessions`
List sessions

**Parameters:**
- `salesPointId` (query, string(uuid), optional)
- `sellerId` (query, string(uuid), optional)
- `organizationId` (query, string(uuid), optional)
- `agencyId` (query, string(uuid), optional)

**Responses:** 200 → `SessionResponse[]`


### POST `/api/pos-sessions`
Open a new session

**Request body:** `application/json` → `CreateSessionRequest` (required)

**Responses:** 201 → `SessionResponse`


### POST `/api/pos-sessions/schedule`
Schedule a future session

**Request body:** `application/json` → `CreateSessionRequest` (required)

**Responses:** 201 → `SessionResponse`


### DELETE `/api/pos-sessions/{id}`
Delete a session

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 204


### GET `/api/pos-sessions/{id}`
Get a session by id

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `SessionResponse`


### PUT `/api/pos-sessions/{id}`
Update a session

**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateSessionRequest` (required)

**Responses:** 200 → `SessionResponse`


### POST `/api/pos-sessions/{id}/cancel`
Cancel a session

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `SessionResponse`


### POST `/api/pos-sessions/{id}/close`
Close a session

**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CloseSessionRequest` (required)

**Responses:** 200 → `SessionResponse`


### POST `/api/pos-sessions/{id}/reopen`
Reopen a closed session

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `SessionResponse`


### POST `/api/pos-sessions/{id}/resume`
Resume a suspended session

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `SessionResponse`


### POST `/api/pos-sessions/{id}/start`
Start a scheduled session

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `SessionResponse`


### POST `/api/pos-sessions/{id}/suspend`
Suspend a session

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `SessionResponse`


### GET `/api/sales-points`
List sales points

**Parameters:**
- `organizationId` (query, string(uuid), optional)
- `agencyId` (query, string(uuid), optional)

**Responses:** 200 → `SalesPointResponse[]`


### POST `/api/sales-points`
Create a sales point

**Request body:** `application/json` → `CreateSalesPointRequest` (required)

**Responses:** 201 → `SalesPointResponse`


### DELETE `/api/sales-points/{id}`
Delete a sales point

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 204


### GET `/api/sales-points/{id}`
Get a sales point by id

**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `SalesPointResponse`


### PUT `/api/sales-points/{id}`
Update a sales point

**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateSalesPointRequest` (required)

**Responses:** 200 → `SalesPointResponse`


### GET `/api/sellers`
List cashiers for the current organization

**Responses:** 200 → `KernelCashierResponse[]`


### POST `/api/sellers`
Create a seller account

**Request body:** `application/json` → `CreateSellerRequest` (required)

**Responses:** 201 → `CreateSellerResponse`


### GET `/api/sellers/local`
List local seller accounts for an organization

**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `SellerListItemResponse[]`


### DELETE `/api/sellers/{sellerId}`
Delete a seller account

**Parameters:**
- `sellerId` (path, string(uuid), required)

**Responses:** 204


### POST `/api/sellers/{sellerId}/agency`
Assign a seller to an agency

**Parameters:**
- `sellerId` (path, string(uuid), required)

**Request body:** `application/json` → `AssignAgencyRequest` (required)

**Responses:** 200 → `AssignAgencyResponse`


### PUT `/api/sellers/{sellerId}/permissions`
Update a seller's permissions

**Parameters:**
- `sellerId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateSellerPermissionsRequest` (required)

**Responses:** 200 → `SellerListItemResponse`


### PUT `/api/sellers/{sellerId}/photo`
Update a seller's photo

**Parameters:**
- `sellerId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateSellerPhotoRequest` (required)

**Responses:** 200 → `SellerListItemResponse`


### GET `/api/sellers/{sellerId}/ui-permissions`
Get a seller's UI permissions

**Parameters:**
- `sellerId` (path, string(uuid), required)

**Responses:** 200 → `UIPermissionsResponse`


### POST `/api/sellers/{sellerId}/ui-permissions`
Set a seller's UI permissions

**Parameters:**
- `sellerId` (path, string(uuid), required)

**Request body:** `application/json` → `UIPermissionsRequest` (required)

**Responses:** 200 → `UIPermissionsResponse`


### GET `/api/third-parties/{thirdPartyId}/sale-config`
Get a third party's sale configuration

**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `SaleConfigResponse`


### POST `/api/third-parties/{thirdPartyId}/sale-config`
Set a third party's sale configuration

**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `SetSaleConfigRequest` (required)

**Responses:** 200 → `SaleConfigResponse`



## blockchain-controller

### POST `/api/v1/blockchain/anchors`
**Request body:** `application/json` → `AnchorDocumentRequest` (required)

**Responses:** 200 → `ApiResponseTransactionResponse`


### GET `/api/v1/blockchain/blocks`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `chainCode` (query, string, optional)

**Responses:** 200 → `ApiResponseListBlockResponse`


### GET `/api/v1/blockchain/blocks/{blockId}/transactions`
**Parameters:**
- `blockId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListTransactionResponse`


### POST `/api/v1/blockchain/crypto/sign`
**Request body:** `application/json` → `SignPayloadRequest` (required)

**Responses:** 200 → `ApiResponseSignatureResponse`


### POST `/api/v1/blockchain/mine`
**Request body:** `application/json` → `MineBlockRequest` (required)

**Responses:** 200 → `ApiResponseBlockResponse`


### GET `/api/v1/blockchain/transactions`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `chainCode` (query, string, optional)

**Responses:** 200 → `ApiResponseListTransactionResponse`


### POST `/api/v1/blockchain/transactions`
**Request body:** `application/json` → `TransactionRequest` (required)

**Responses:** 200 → `ApiResponseTransactionResponse`


### POST `/api/v1/blockchain/transactions/signing-payload`
**Request body:** `application/json` → `TransactionRequest` (required)

**Responses:** 200 → `ApiResponseSigningPayloadResponse`


### GET `/api/v1/blockchain/validate`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `chainCode` (query, string, optional)

**Responses:** 200 → `ApiResponseChainValidationReport`


### GET `/api/v1/blockchain/wallets`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListWalletResponse`


### POST `/api/v1/blockchain/wallets`
**Request body:** `application/json` → `CreateWalletRequest` (required)

**Responses:** 200 → `ApiResponseGeneratedWalletResponse`



## blog-controller

### GET `/api/v1/education/blogs`
Obtenir tous les blogs 

**Parameters:**
- `authorId` (query, string, optional)
- `status` (query, string, optional)

**Responses:** 200 → `Blog[]`; 404 → `Blog[]`


### POST `/api/v1/education/blogs`
Créer un blog

**Request body:** `application/json` → `BlogCreateDTO` (required)

**Responses:** 201 → `Blog`; 400 → `Blog`; 500 → `Blog`


### GET `/api/v1/education/blogs/count-by-author/{id}`
Nombre de contenus par auteur

**Parameters:**
- `id` (path, string, required)

**Responses:** 200 → `integer(int32)`


### GET `/api/v1/education/blogs/published`
Obtenir tous les blogs avec des paramètres optionnels

**Parameters:**
- `status` (query, string, required)

**Responses:** 200 → `array`; 404 → `array`


### GET `/api/v1/education/blogs/test`
**Responses:** 200 → `string`


### GET `/api/v1/education/blogs/{idBlog}/blogpodcast`
**Responses:** 200 → `DataBuffer[]`


### GET `/api/v1/education/blogs/{idBlog}/coverblog`
**Parameters:**
- `idBlog` (path, string(uuid), required)

**Responses:** 200 → `DataBuffer[]`


### GET `/api/v1/education/blogs/{idblogs}/categories`
**Parameters:**
- `idblogs` (path, string, required)

**Responses:** 200 → `string[]`


### GET `/api/v1/education/blogs/{idblogs}/tags`
**Parameters:**
- `idblogs` (path, string, required)

**Responses:** 200 → `string[]`


### GET `/api/v1/education/blogs/{id}`
Obtenir un blog par son Id

**Parameters:**
- `id` (path, string, required)

**Responses:** 200 → `Blog`; 400 → `Blog`


### PUT `/api/v1/education/blogs/{id}`
Modifier un blog en utilisant l'Id du blog concerné

**Parameters:**
- `id` (path, string, required)

**Request body:** `application/json` → `BlogCreateDTO` (required)

**Responses:** 200 → `Blog`; 404 → `Blog`


### PATCH `/api/v1/education/blogs/{id}/archive`
Supprimer un blog par son Id (l'action de suppression est traitée comme une archive)

**Parameters:**
- `id` (path, string, required)

**Responses:** 200; 400; 404


### POST `/api/v1/education/blogs/{id}/audio`
Uploader l'audio du blog

**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `Blog`; 404 → `Blog`; 500 → `Blog`


### POST `/api/v1/education/blogs/{id}/cover`
Uploader la couverture du blog

**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `Blog`; 404 → `Blog`; 500 → `Blog`


### PATCH `/api/v1/education/blogs/{id}/publish`
Publier un blog en utilisant son Id

**Parameters:**
- `id` (path, string, required)

**Responses:** 201 → `Blog`; 404 → `Blog`


### PATCH `/api/v1/education/blogs/{id}/reject`
Rejeter un blog soumis en utilisant son Id

**Parameters:**
- `id` (path, string, required)

**Responses:** 200 → `Blog`; 404 → `Blog`


### PATCH `/api/v1/education/blogs/{id}/submit`
Soumettre un brouillon de blog pour validation par l'admin

**Parameters:**
- `id` (path, string, required)

**Responses:** 200 → `Blog`; 400 → `Blog`; 404 → `Blog`



## budget-controller

### POST `/api/accounting/budgets`
**Request body:** `application/json` → `Budget` (required)

**Responses:** 200 → `Budget`


### GET `/api/accounting/budgets/exercice/{exerciceId}`
**Parameters:**
- `exerciceId` (path, string(uuid), required)

**Responses:** 200 → `Budget[]`


### GET `/api/accounting/budgets/exercice/{exerciceId}/vs-realise`
**Parameters:**
- `exerciceId` (path, string(uuid), required)

**Responses:** 200 → `BudgetVsRealise`


### GET `/api/accounting/budgets/periode/{periodeId}`
**Parameters:**
- `periodeId` (path, string(uuid), required)

**Responses:** 200 → `Budget[]`


### DELETE `/api/accounting/budgets/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting/budgets/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `Budget`


### PUT `/api/accounting/budgets/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `Budget` (required)

**Responses:** 200 → `Budget`



## bundle-controller

### POST `/api/product-core/bundles`
**Request body:** `application/json` → `CreateRequest` (required)

**Responses:** 200 → `ApiResponseBundleView`


### POST `/api/product-core/bundles/{id}/activate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBundleView`


### GET `/api/product-core/bundles/{id}/items`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListItemView`


### POST `/api/product-core/bundles/{id}/items`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `ItemRequest` (required)

**Responses:** 200 → `ApiResponseUUID`



## business-actor-lookup-controller

### GET `/api/business-actors/lookup`
**Parameters:**
- `email` (query, string, required)

**Responses:** 200 → `ApiResponseBusinessActorMatch`



## business-domain-controller

### GET `/api/business-domains`
**Responses:** 200 → `ApiResponseListBusinessDomainResponse`


### POST `/api/business-domains`
**Request body:** `application/json` → `CreateBusinessDomainRequest` (required)

**Responses:** 200 → `ApiResponseBusinessDomainResponse`



## cashier-operations-controller

### POST `/api/accounts/transfer`
**Request body:** `application/json` → `TransferRequest` (required)

**Responses:** 200 → `CashDrawerAccountView`


### POST `/api/accounts/transfer-p2p`
**Request body:** `application/json` → `P2PTransferRequest` (required)

**Responses:** 200 → `CashDrawerAccountView`


### POST `/api/accounts/withdraw`
**Request body:** `application/json` → `WithdrawRequest` (required)

**Responses:** 200 → `CashDrawerAccountView`


### GET `/api/admin/accounts`
**Responses:** 200 → `CashDrawerAccountView[]`


### DELETE `/api/admin/assignments`
**Request body:** `application/json` → `DeleteAssignmentRequest` (required)

**Responses:** 200


### GET `/api/admin/assignments`
**Responses:** 200 → `CashierAssignmentView[]`


### POST `/api/admin/assignments`
**Request body:** `application/json` → `CreateAssignmentRequest` (required)

**Responses:** 200 → `CashierAssignmentView`


### DELETE `/api/admin/cashier-agency-assignments`
**Request body:** `application/json` → `DeleteAssignmentRequest` (required)

**Responses:** 200


### GET `/api/admin/cashier-agency-assignments`
**Responses:** 200 → `CashierAssignmentView[]`


### POST `/api/admin/cashier-agency-assignments`
**Request body:** `application/json` → `CreateAssignmentRequest` (required)

**Responses:** 200 → `CashierAssignmentView`


### GET `/api/admin/documents`
**Responses:** 200 → `CashDocumentView[]`


### GET `/api/admin/reconciliations`
**Responses:** 200 → `CashReconciliationView[]`


### GET `/api/audit`
**Responses:** 200 → `CashAuditEntryView[]`


### POST `/api/audit`
**Request body:** `application/json` → `CreateAuditEntryRequest` (required)

**Responses:** 200 → `CashAuditEntryView`


### GET `/api/bills`
**Responses:** 200 → `BillView[]`


### POST `/api/bills`
**Request body:** `application/json` → `CreateBillRequest` (required)

**Responses:** 200 → `BillView`


### POST `/api/bills/import/accounting-invoices/{invoiceId}`
**Parameters:**
- `invoiceId` (path, string(uuid), required)

**Responses:** 200 → `BillView`


### POST `/api/bills/pay`
**Parameters:**
- `billId` (query, string(uuid), required)

**Request body:** `application/json` → `PayBillRequest` (required)

**Responses:** 200 → `BillView`


### POST `/api/bills/{billId}/sync-linked-service`
**Parameters:**
- `billId` (path, string(uuid), required)

**Responses:** 200 → `BillView`


### GET `/api/cash-registers`
**Responses:** 200 → `CashRegisterView[]`


### POST `/api/cash-registers`
**Request body:** `application/json` → `CreateCashRegisterRequest` (required)

**Responses:** 200 → `CashRegisterView`


### DELETE `/api/cash-registers/{registerId}`
**Parameters:**
- `registerId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/cash-registers/{registerId}`
**Parameters:**
- `registerId` (path, string(uuid), required)

**Responses:** 200 → `CashRegisterView`


### PUT `/api/cash-registers/{registerId}`
**Parameters:**
- `registerId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateCashRegisterRequest` (required)

**Responses:** 200 → `CashRegisterView`


### POST `/api/cash-registers/{registerId}/assign`
**Parameters:**
- `registerId` (path, string(uuid), required)

**Request body:** `application/json` → `AssignCashRegisterRequest` (required)

**Responses:** 200 → `CashRegisterView`


### GET `/api/cashier/accounts`
**Responses:** 200 → `CashDrawerAccountView[]`


### GET `/api/cashier/bills`
**Responses:** 200 → `BillView[]`


### POST `/api/cashier/bills/import/accounting-invoices/{invoiceId}`
**Parameters:**
- `invoiceId` (path, string(uuid), required)

**Responses:** 200 → `BillView`


### POST `/api/cashier/bills/{billId}/sync-linked-service`
**Parameters:**
- `billId` (path, string(uuid), required)

**Responses:** 200 → `BillView`


### GET `/api/cashier/bills/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `BillView`


### GET `/api/cashier/fund-requests`
**Responses:** 200 → `FundRequestView[]`


### POST `/api/cashier/fund-requests`
**Request body:** `application/json` → `CreateFundRequest` (required)

**Responses:** 200 → `FundRequestView`


### POST `/api/cashier/fund-requests/{requestId}/fund`
**Parameters:**
- `requestId` (path, string(uuid), required)

**Request body:** `application/json` → `FulfillFundRequestRequest` (required)

**Responses:** 200 → `FundRequestView`


### GET `/api/cashier/movements`
**Responses:** 200 → `CashMovementView[]`


### GET `/api/cashier/notifications`
**Responses:** 200 → `CashNotificationView[]`


### POST `/api/cashier/notifications/test`
**Request body:** `application/json` → `CreateNotificationRequest` (required)

**Responses:** 200 → `CashNotificationView`


### GET `/api/cashier/reconciliations`
**Responses:** 200 → `CashReconciliationView[]`


### GET `/api/cashier/sessions`
**Responses:** 200 → `CashierSessionView[]`


### GET `/api/cashiers`
**Responses:** 200 → `CashierProfileView[]`


### POST `/api/cashiers`
**Request body:** `application/json` → `CreateCashierProfileRequest` (required)

**Responses:** 200 → `CashierProfileView`


### GET `/api/cashiers/available`
**Responses:** 200 → `CashierProfileView[]`


### GET `/api/cashiers/self-profile`
**Parameters:**
- `principalEmail` (query, string, required)

**Responses:** 200 → `CashierProfileView`


### PUT `/api/cashiers/self-profile`
**Parameters:**
- `principalEmail` (query, string, required)

**Request body:** `application/json` → `UpdateMyProfileRequest` (required)

**Responses:** 200 → `CashierProfileView`


### GET `/api/cashiers/with-profile`
**Responses:** 200 → `CashierProfileView[]`


### DELETE `/api/cashiers/{cashierId}`
**Parameters:**
- `cashierId` (path, string(uuid), required)

**Responses:** 200


### PUT `/api/cashiers/{cashierId}`
**Parameters:**
- `cashierId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateCashierProfileRequest` (required)

**Responses:** 200 → `CashierProfileView`


### GET `/api/config/denominations`
**Responses:** 200 → `DenominationView[]`


### GET `/api/dashboard/stat`
**Responses:** 200 → `CashDashboardView`


### GET `/api/dashboard/stats`
**Responses:** 200 → `CashDashboardView`


### GET `/api/lookup/admin`
**Responses:** 200 → `CashierLookupView`


### GET `/api/lookup/cashier`
**Responses:** 200 → `CashierLookupView`


### GET `/api/lookup/customer`
**Responses:** 200 → `object`


### GET `/api/lookup/organization`
**Responses:** 200 → `object`


### POST `/api/movements/transfer`
**Request body:** `application/json` → `CreateMovementRequest` (required)

**Responses:** 200 → `CashMovementView`


### POST `/api/movements/{movementId}/account`
**Parameters:**
- `movementId` (path, string(uuid), required)
- `accountId` (query, string(uuid), required)

**Responses:** 200 → `CashMovementView`


### POST `/api/notify-unauthorized`
**Request body:** `application/json` → `NotifyUnauthorizedRequest` (required)

**Responses:** 200 → `CashNotificationView`


### POST `/api/reconciliations/{reconciliationId}/justify`
**Parameters:**
- `reconciliationId` (path, string(uuid), required)

**Request body:** `application/json` → `JustifyReconciliationRequest` (required)

**Responses:** 200 → `CashReconciliationView`


### POST `/api/reconciliations/{reconciliationId}/review`
**Parameters:**
- `reconciliationId` (path, string(uuid), required)

**Request body:** `application/json` → `ReviewReconciliationRequest` (required)

**Responses:** 200 → `CashReconciliationView`


### GET `/api/reports/audit`
**Responses:** 200 → `CashReportView`


### POST `/api/reports/register/{registerId}`
**Parameters:**
- `registerId` (path, string(uuid), required)

**Responses:** 200 → `CashReportView`


### GET `/api/reports/session/{sessionId}`
**Parameters:**
- `sessionId` (path, string(uuid), required)

**Responses:** 200 → `CashReportView`


### GET `/api/reports/transactions`
**Responses:** 200 → `CashReportView`


### GET `/api/reports/x/{sessionId}`
**Parameters:**
- `sessionId` (path, string(uuid), required)

**Responses:** 200 → `CashReportView`


### POST `/api/reports/z/{sessionId}`
**Parameters:**
- `sessionId` (path, string(uuid), required)

**Responses:** 200 → `CashReportView`


### GET `/api/sessions`
**Responses:** 200 → `CashierSessionView[]`


### POST `/api/sessions`
**Request body:** `application/json` → `CreateSessionRequest` (required)

**Responses:** 200 → `CashierSessionView`


### POST `/api/sessions/{sessionId}/close`
**Parameters:**
- `sessionId` (path, string(uuid), required)

**Request body:** `application/json` → `CloseSessionRequest` (required)

**Responses:** 200 → `CashierSessionView`


### DELETE `/api/sessions/{sessionId}/lock`
**Parameters:**
- `sessionId` (path, string(uuid), required)

**Responses:** 200 → `CashierSessionView`


### POST `/api/sessions/{sessionId}/lock`
**Parameters:**
- `sessionId` (path, string(uuid), required)

**Responses:** 200 → `CashierSessionView`


### GET `/api/transactions`
**Responses:** 200 → `CashMovementView[]`


### GET `/api/transactions/recent`
**Responses:** 200 → `CashMovementView[]`


### GET `/api/users/admins`
**Responses:** 200 → `CashierProfileView[]`


### POST `/api/users/admins`
**Request body:** `application/json` → `CreateCashierProfileRequest` (required)

**Responses:** 200 → `CashierProfileView`


### DELETE `/api/users/admins/{adminId}`
**Parameters:**
- `adminId` (path, string(uuid), required)

**Responses:** 200


### PUT `/api/users/admins/{adminId}`
**Parameters:**
- `adminId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateCashierProfileRequest` (required)

**Responses:** 200 → `CashierProfileView`


### GET `/api/users/cashiers`
**Responses:** 200 → `CashierProfileView[]`


### POST `/api/users/cashiers`
**Request body:** `application/json` → `CreateCashierProfileRequest` (required)

**Responses:** 200 → `CashierProfileView`


### DELETE `/api/users/cashiers/{cashierId}`
**Parameters:**
- `cashierId` (path, string(uuid), required)

**Responses:** 200


### PUT `/api/users/cashiers/{cashierId}`
**Parameters:**
- `cashierId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateCashierProfileRequest` (required)

**Responses:** 200 → `CashierProfileView`


### GET `/api/users/profile`
**Parameters:**
- `principalEmail` (query, string, required)

**Responses:** 200 → `CashierProfileView`



## catalog-controller

### POST `/api/product-core/catalogs`
**Request body:** `application/json` → `CreateRequest` (required)

**Responses:** 200 → `ApiResponseCatalogView`


### POST `/api/product-core/catalogs/entries/{entryId}/publish`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseEntryView`


### GET `/api/product-core/catalogs/{id}/entries`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListEntryView`


### POST `/api/product-core/catalogs/{id}/entries`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `EntryRequest` (required)

**Responses:** 200 → `ApiResponseEntryView`


### POST `/api/product-core/catalogs/{id}/publish`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCatalogView`


### POST `/api/product-core/catalogs/{id}/sections`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `SectionRequest` (required)

**Responses:** 200 → `ApiResponseUUID`



## category-controller

### GET `/api/v1/education/categories`
Récupérer toutes les catégories

**Responses:** 200 → `CategoryEntity[]`; 500 → `CategoryEntity[]`


### POST `/api/v1/education/categories`
Créer une nouvelle catégorie

**Request body:** `application/json` → `CategoryCreateDTO` (required)

**Responses:** 201 → `CategoryEntity`; 400 → `CategoryEntity`


### DELETE `/api/v1/education/categories/{categoryId}`
Supprimer une catégorie

**Parameters:**
- `categoryId` (path, string, required)

**Responses:** 204; 404


### GET `/api/v1/education/categories/{categoryId}`
Obtenir une catégorie par son ID

**Parameters:**
- `categoryId` (path, string, required)

**Responses:** 200 → `CategoryEntity`; 404 → `CategoryEntity`


### PUT `/api/v1/education/categories/{categoryId}`
Mettre à jour une catégorie

**Parameters:**
- `categoryId` (path, string, required)

**Request body:** `application/json` → `CategoryCreateDTO` (required)

**Responses:** 200 → `CategoryEntity`; 400 → `CategoryEntity`; 404 → `CategoryEntity`



## chart-of-accounts-controller

### GET `/api/accounting/accounts`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListAccountResponse`


### POST `/api/accounting/accounts`
**Request body:** `application/json` → `CreateAccountRequest` (required)

**Responses:** 200 → `ApiResponseAccountResponse`


### POST `/api/accounting/accounts/generate`
**Request body:** `application/json` → `CreateAccountGenerationRequest` (required)

**Responses:** 200 → `ApiResponseAccountResponse`


### GET `/api/accounting/accounts/search`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `prefix` (query, string, required)

**Responses:** 200 → `ApiResponseListAccountResponse`


### GET `/api/accounting/accounts/{accountId}`
**Parameters:**
- `accountId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAccountResponse`


### PATCH `/api/accounting/accounts/{accountId}`
**Parameters:**
- `accountId` (path, string(uuid), required)

**Request body:** `application/json` → `CreateAccountRequest` (required)

**Responses:** 200 → `ApiResponseAccountResponse`



## check-deposit-controller

### GET `/api/treasury/check-deposits`
**Parameters:**
- `bankAccountId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListCheckDepositResponse`


### POST `/api/treasury/check-deposits`
**Request body:** `application/json` → `CreateCheckDepositRequest` (required)

**Responses:** 200 → `ApiResponseCheckDepositResponse`


### GET `/api/treasury/check-deposits/{depositId}`
**Parameters:**
- `depositId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCheckDepositResponse`


### POST `/api/treasury/check-deposits/{depositId}/checks`
**Parameters:**
- `depositId` (path, string(uuid), required)

**Request body:** `application/json` → `AddCheckToDepositRequest` (required)

**Responses:** 200 → `ApiResponseCheckDepositResponse`


### DELETE `/api/treasury/check-deposits/{depositId}/checks/{checkId}`
**Parameters:**
- `depositId` (path, string(uuid), required)
- `checkId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCheckDepositResponse`


### POST `/api/treasury/check-deposits/{depositId}/reject`
**Parameters:**
- `depositId` (path, string(uuid), required)

**Request body:** `application/json` → `ReasonRequest` (required)

**Responses:** 200 → `ApiResponseCheckDepositResponse`


### POST `/api/treasury/check-deposits/{depositId}/submit`
**Parameters:**
- `depositId` (path, string(uuid), required)
- `depositDate` (query, string(date), optional)

**Responses:** 200 → `ApiResponseCheckDepositResponse`


### POST `/api/treasury/check-deposits/{depositId}/validate`
**Parameters:**
- `depositId` (path, string(uuid), required)
- `operationDate` (query, string(date), optional)

**Responses:** 200 → `ApiResponseCheckDepositResponse`



## check-payment-controller

### GET `/api/treasury/checks`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `bankAccountId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListCheckPaymentResponse`


### POST `/api/treasury/checks`
**Request body:** `application/json` → `RegisterCheckPaymentRequest` (required)

**Responses:** 200 → `ApiResponseCheckPaymentResponse`


### GET `/api/treasury/checks/{checkPaymentId}`
**Parameters:**
- `checkPaymentId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCheckPaymentResponse`


### POST `/api/treasury/checks/{checkPaymentId}/bounce`
**Parameters:**
- `checkPaymentId` (path, string(uuid), required)
- `operationDate` (query, string(date), optional)

**Request body:** `application/json` → `ReasonRequest` (required)

**Responses:** 200 → `ApiResponseCheckPaymentResponse`


### POST `/api/treasury/checks/{checkPaymentId}/cancel`
**Parameters:**
- `checkPaymentId` (path, string(uuid), required)

**Request body:** `application/json` → `ReasonRequest` (required)

**Responses:** 200 → `ApiResponseCheckPaymentResponse`


### POST `/api/treasury/checks/{checkPaymentId}/cash`
**Parameters:**
- `checkPaymentId` (path, string(uuid), required)
- `operationDate` (query, string(date), optional)

**Responses:** 200 → `ApiResponseCheckPaymentResponse`


### POST `/api/treasury/checks/{checkPaymentId}/deposit`
**Parameters:**
- `checkPaymentId` (path, string(uuid), required)
- `depositId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseCheckPaymentResponse`


### POST `/api/treasury/checks/{checkPaymentId}/issue`
**Parameters:**
- `checkPaymentId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCheckPaymentResponse`


### POST `/api/treasury/checks/{checkPaymentId}/reject`
**Parameters:**
- `checkPaymentId` (path, string(uuid), required)

**Request body:** `application/json` → `ReasonRequest` (required)

**Responses:** 200 → `ApiResponseCheckPaymentResponse`



## checkbook-controller

### GET `/api/treasury/checkbooks`
**Parameters:**
- `bankAccountId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListCheckbookResponse`


### POST `/api/treasury/checkbooks`
**Request body:** `application/json` → `RegisterCheckbookRequest` (required)

**Responses:** 200 → `ApiResponseCheckbookResponse`


### GET `/api/treasury/checkbooks/{checkbookId}`
**Parameters:**
- `checkbookId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCheckbookResponse`


### POST `/api/treasury/checkbooks/{checkbookId}/close`
**Parameters:**
- `checkbookId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCheckbookResponse`


### GET `/api/treasury/checkbooks/{checkbookId}/stats`
**Parameters:**
- `checkbookId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCheckbookStats`



## checkout-session-controller

### POST `/api/payments/checkout-sessions`
**Request body:** `application/json` → `CreateRequest` (required)

**Responses:** 200 → `ApiResponseCreatedResponse`


### GET `/api/payments/checkout-sessions/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSessionResponse`


### POST `/api/payments/checkout-sessions/{id}/cancel`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSessionResponse`


### POST `/api/payments/checkout-sessions/{id}/challenge`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `ChallengeRequest` (optional)

**Responses:** 200 → `ApiResponseChallengeResponse`


### POST `/api/payments/checkout-sessions/{id}/confirm`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `ConfirmRequest` (required)

**Responses:** 200 → `ApiResponseSessionResponse`


### GET `/api/payments/checkout-sessions/{id}/hold`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseHoldResponse`


### POST `/api/payments/checkout-sessions/{id}/hold/refund`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `HoldAmountRequest` (optional)

**Responses:** 200 → `ApiResponseHoldResponse`


### POST `/api/payments/checkout-sessions/{id}/hold/release`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `HoldAmountRequest` (optional)

**Responses:** 200 → `ApiResponseHoldResponse`


### POST `/api/payments/checkout-sessions/{id}/hold/settle`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `HoldSettleRequest` (required)

**Responses:** 200 → `ApiResponseHoldResponse`


### GET `/api/payments/checkout-sessions/{id}/view`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseViewResponse`



## client-application-access-service-controller

### GET `/api/client-applications/{clientApplicationId}/access-service`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAccessServiceResponse`


### PUT `/api/client-applications/{clientApplicationId}/access-service`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `SetAccessServiceRequest` (optional)

**Responses:** 200 → `ApiResponseAccessServiceResponse`



## client-application-access-service-review-controller

### GET `/api/client-applications/access-services`
**Responses:** 200 → `ApiResponseListDeclaredAccessServices`



## client-application-controller

### GET `/api/client-applications`
**Responses:** 200 → `ApiResponseListClientApplicationResponse`


### POST `/api/client-applications`
**Request body:** `application/json` → `CreateClientApplicationRequest` (required)

**Responses:** 200 → `ApiResponseProvisionedClientApplicationResponse`


### GET `/api/client-applications/me`
**Responses:** 200 → `ApiResponseMyClientApplicationResponse`


### GET `/api/client-applications/mine`
**Responses:** 200 → `ApiResponseListClientApplicationResponse`


### POST `/api/client-applications/mine`
**Request body:** `application/json` → `RequestOwnClientApplicationRequest` (required)

**Responses:** 200 → `ApiResponseProvisionedClientApplicationResponse`


### POST `/api/client-applications/mine/{clientApplicationId}/revoke`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseClientApplicationResponse`


### POST `/api/client-applications/mine/{clientApplicationId}/rotate-secret`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseProvisionedClientApplicationResponse`


### PATCH `/api/client-applications/mine/{clientApplicationId}/services`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateOwnClientApplicationServicesRequest` (required)

**Responses:** 200 → `ApiResponseClientApplicationResponse`


### POST `/api/client-applications/ownership-claim`
**Request body:** `application/json` → `ClaimClientApplicationOwnershipRequest` (required)

**Responses:** 200 → `ApiResponseClientApplicationOwnershipClaimResponse`


### GET `/api/client-applications/ownership-claims`
**Responses:** 200 → `ApiResponseListClientApplicationOwnershipClaimResponse`


### POST `/api/client-applications/ownership-claims/{claimId}/approve`
**Parameters:**
- `claimId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseClientApplicationResponse`


### POST `/api/client-applications/ownership-claims/{claimId}/reject`
**Parameters:**
- `claimId` (path, string(uuid), required)

**Request body:** `application/json` → `ReviewClientApplicationRequest` (optional)

**Responses:** 200 → `ApiResponseClientApplicationOwnershipClaimResponse`


### GET `/api/client-applications/pending-review`
**Responses:** 200 → `ApiResponseListClientApplicationResponse`


### GET `/api/client-applications/plans`
**Responses:** 200 → `ApiResponseListClientApplicationPlanResponse`


### POST `/api/client-applications/plans`
**Request body:** `application/json` → `SaveClientApplicationPlanRequest` (required)

**Responses:** 200 → `ApiResponseClientApplicationPlanResponse`


### DELETE `/api/client-applications/plans/{planCode}`
**Parameters:**
- `planCode` (path, string, required)

**Responses:** 200 → `ApiResponseVoid`


### PATCH `/api/client-applications/plans/{planCode}`
**Parameters:**
- `planCode` (path, string, required)

**Request body:** `application/json` → `SaveClientApplicationPlanRequest` (required)

**Responses:** 200 → `ApiResponseClientApplicationPlanResponse`


### PATCH `/api/client-applications/{clientApplicationId}`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateClientApplicationRequest` (required)

**Responses:** 200 → `ApiResponseClientApplicationResponse`


### POST `/api/client-applications/{clientApplicationId}/activate`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseClientApplicationResponse`


### POST `/api/client-applications/{clientApplicationId}/approve`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseClientApplicationResponse`


### POST `/api/client-applications/{clientApplicationId}/owner`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `AssignClientApplicationOwnerRequest` (required)

**Responses:** 200 → `ApiResponseClientApplicationResponse`


### POST `/api/client-applications/{clientApplicationId}/ownership-claim`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseClientApplicationOwnershipClaimResponse`


### POST `/api/client-applications/{clientApplicationId}/reject`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `ReviewClientApplicationRequest` (optional)

**Responses:** 200 → `ApiResponseClientApplicationResponse`


### POST `/api/client-applications/{clientApplicationId}/revoke`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseClientApplicationResponse`


### POST `/api/client-applications/{clientApplicationId}/rotate-secret`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `RotateClientApplicationSecretRequest` (optional)

**Responses:** 200 → `ApiResponseProvisionedClientApplicationResponse`


### POST `/api/client-applications/{clientApplicationId}/services/withdraw`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `WithdrawClientApplicationServicesRequest` (optional)

**Responses:** 200 → `ApiResponseClientApplicationResponse`



## client-application-opening-plans-controller

### GET `/api/client-applications/by-client-id/{clientId}/opening-plans`
**Parameters:**
- `clientId` (path, string, required)

**Responses:** 200 → `ApiResponseOpeningPlansResponse`



## client-application-own-presentation-controller

### GET `/api/client-applications/mine/{clientApplicationId}/presentation`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePresentationView`


### PUT `/api/client-applications/mine/{clientApplicationId}/presentation`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `ProposePresentationRequest` (optional)

**Responses:** 200 → `ApiResponsePresentationView`



## client-application-own-redirect-uri-controller

### GET `/api/client-applications/mine/{clientApplicationId}/redirect-uris`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseRedirectUrisView`


### PUT `/api/client-applications/mine/{clientApplicationId}/redirect-uris`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `RequestRedirectUris` (required)

**Responses:** 200 → `ApiResponseRedirectUrisView`



## client-application-presentation-review-controller

### GET `/api/client-applications/presentation-requests`
**Responses:** 200 → `ApiResponseListPresentationView`


### GET `/api/client-applications/presentations`
**Responses:** 200 → `ApiResponseListPresentationView`


### GET `/api/client-applications/presentations/publishable`
**Responses:** 200 → `ApiResponseListPresentationView`


### POST `/api/client-applications/{clientApplicationId}/presentation/approve`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePresentationView`


### POST `/api/client-applications/{clientApplicationId}/presentation/family`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `FamilyRequest` (optional)

**Responses:** 200 → `ApiResponsePresentationView`


### POST `/api/client-applications/{clientApplicationId}/presentation/publish`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePresentationView`


### POST `/api/client-applications/{clientApplicationId}/presentation/reject`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `ReviewNoteRequest` (optional)

**Responses:** 200 → `ApiResponsePresentationView`


### POST `/api/client-applications/{clientApplicationId}/presentation/revoke`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `ReviewNoteRequest` (optional)

**Responses:** 200 → `ApiResponsePresentationView`


### POST `/api/client-applications/{clientApplicationId}/presentation/unpublish`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `ReviewNoteRequest` (optional)

**Responses:** 200 → `ApiResponsePresentationView`



## client-application-redirect-uri-controller

### GET `/api/client-applications/{clientApplicationId}/redirect-uris`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseRedirectUrisResponse`


### PUT `/api/client-applications/{clientApplicationId}/redirect-uris`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `ReplaceRedirectUrisRequest` (required)

**Responses:** 200 → `ApiResponseRedirectUrisResponse`



## client-application-redirect-uri-review-controller

### GET `/api/client-applications/redirect-uri-requests`
**Responses:** 200 → `ApiResponseListRedirectUrisView`


### GET `/api/client-applications/redirect-uris`
**Responses:** 200 → `ApiResponseListRedirectUrisView`


### POST `/api/client-applications/{clientApplicationId}/redirect-uris/approve`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseRedirectUrisView`


### POST `/api/client-applications/{clientApplicationId}/redirect-uris/reject`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseRedirectUrisView`


### POST `/api/client-applications/{clientApplicationId}/redirect-uris/revoke`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `RevokeRedirectUrisRequest` (optional)

**Responses:** 200 → `ApiResponseRedirectUrisView`



## client-application-sign-in-text-controller

### GET `/api/client-applications/mine/{clientApplicationId}/sign-in-text`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSignInTextBody`


### PUT `/api/client-applications/mine/{clientApplicationId}/sign-in-text`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `SignInTextBody` (required)

**Responses:** 200 → `ApiResponseSignInTextBody`


### GET `/api/client-applications/{clientApplicationId}/sign-in-text`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSignInTextBody`


### PUT `/api/client-applications/{clientApplicationId}/sign-in-text`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `SignInTextBody` (required)

**Responses:** 200 → `ApiResponseSignInTextBody`



## client-controller

### GET `/api/clients`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `prospect` (query, boolean, optional)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### POST `/api/clients`
**Request body:** `application/json` → `CreateCommercialThirdPartyRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/clients/by-accounting-account/{accountingAccount}`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `accountingAccount` (path, string, required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/clients/by-bank-account/{bankAccountNumber}`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `bankAccountNumber` (path, string, required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/clients/search`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `q` (query, string, required)
- `segment` (query, string, optional)
- `minimumQualificationScore` (query, integer(int32), optional)
- `active` (query, boolean, optional)
- `followUpStatus` (query, string, optional)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListThirdPartySearchResponse`


### GET `/api/clients/statistics`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyStatisticsResponse`


### GET `/api/clients/without-accounting-account`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### GET `/api/clients/without-bank-account`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### DELETE `/api/clients/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/clients/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/clients/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateThirdPartyRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/clients/{thirdPartyId}/accounting-account`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `string` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/clients/{thirdPartyId}/activate`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/clients/{thirdPartyId}/bank-account`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `string` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/clients/{thirdPartyId}/bank-accounts`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListThirdPartyBankAccountResponse`


### POST `/api/clients/{thirdPartyId}/bank-accounts`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyBankAccountRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyBankAccountResponse`


### DELETE `/api/clients/{thirdPartyId}/bank-accounts/{bankAccountId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)
- `bankAccountId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PATCH `/api/clients/{thirdPartyId}/bank-accounts/{bankAccountId}/set-primary`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)
- `bankAccountId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PATCH `/api/clients/{thirdPartyId}/deactivate`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/clients/{thirdPartyId}/follow-up/complete`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyFollowUpRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/clients/{thirdPartyId}/follow-up/schedule`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyFollowUpRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/clients/{thirdPartyId}/qualification`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyQualificationRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### POST `/api/clients/{thirdPartyId}/resend-credentials`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/clients/{thirdPartyId}/score/recompute`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`



## commentaire-controller

### POST `/api/v1/forum/commentaires/`
**Request body:** `application/json` → `Commentaire` (required)

**Responses:** 200 → `object`


### GET `/api/v1/forum/commentaires/post/{postId}`
**Parameters:**
- `postId` (path, string(uuid), required)
- `scope` (query, string, optional)

**Responses:** 200 → `Commentaire[]`


### DELETE `/api/v1/forum/commentaires/{commentaireId}`
**Parameters:**
- `commentaireId` (path, string(uuid), required)

**Responses:** 200


### PUT `/api/v1/forum/commentaires/{commentaireId}`
**Parameters:**
- `commentaireId` (path, string(uuid), required)

**Request body:** `application/json` → `Commentaire` (required)

**Responses:** 200 → `object`



## commerce-administration-controller

### GET `/api/admin/commerce/bundle-discounts`
**Responses:** 200 → `ApiResponseListBundleDiscountView`


### PUT `/api/admin/commerce/bundle-discounts`
**Request body:** `application/json` → `BundleDiscountRequest` (required)

**Responses:** 200 → `ApiResponseBundleDiscountView`


### POST `/api/admin/commerce/bundle-discounts/challenge`
**Request body:** `application/json` → `BundleDiscountRequest` (required)

**Responses:** 200 → `ApiResponseChallengeView`


### GET `/api/admin/commerce/options`
**Responses:** 200 → `ApiResponseOptionsView`


### PUT `/api/admin/commerce/options/free-service-activation`
**Request body:** `application/json` → `FreeActivationRequest` (required)

**Responses:** 200 → `ApiResponseOptionsView`


### POST `/api/admin/commerce/options/free-service-activation/challenge`
**Request body:** `application/json` → `FreeActivationRequest` (required)

**Responses:** 200 → `ApiResponseChallengeView`


### GET `/api/admin/commerce/service-prices`
**Responses:** 200 → `ApiResponseListServicePriceView`


### PUT `/api/admin/commerce/service-prices`
**Request body:** `application/json` → `ServicePriceRequest` (required)

**Responses:** 200 → `ApiResponseServicePriceView`


### POST `/api/admin/commerce/service-prices/challenge`
**Request body:** `application/json` → `ServicePriceRequest` (required)

**Responses:** 200 → `ApiResponseChallengeView`



## commercial-plan-checkout-controller

### GET `/api/commercial-plans/orders`
**Parameters:**
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListCommercialPlanOrderResponse`


### GET `/api/commercial-plans/orders/{orderId}`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCommercialPlanOrderResponse`


### POST `/api/commercial-plans/orders/{orderId}/refresh`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCommercialPlanOrderResponse`


### POST `/api/commercial-plans/{planCode}/checkout`
**Parameters:**
- `planCode` (path, string, required)

**Request body:** `application/json` → `CommercialPlanCheckoutRequest` (required)

**Responses:** 200 → `ApiResponseCommercialPlanCheckoutResponse`


### POST `/api/commercial-plans/{planCode}/quote`
**Parameters:**
- `planCode` (path, string, required)

**Request body:** `application/json` → `CommercialPlanQuoteRequest` (optional)

**Responses:** 200 → `ApiResponseCommercialPlanQuoteResponse`


### POST `/api/commercial-plans/{planCode}/wallet-checkout`
**Parameters:**
- `planCode` (path, string, required)

**Request body:** `application/json` → `WalletCheckoutConfirmRequest` (required)

**Responses:** 200 → `ApiResponseCommercialPlanOrderResponse`


### POST `/api/commercial-plans/{planCode}/wallet-checkout/challenge`
**Parameters:**
- `planCode` (path, string, required)

**Request body:** `application/json` → `CommercialPlanQuoteRequest` (optional)

**Responses:** 200 → `ApiResponseWalletCheckoutChallengeResponse`



## compliance-controller

### POST `/api/product-core/compliance/certifications`
**Request body:** `application/json` → `CertificationRequest` (required)

**Responses:** 200 → `ApiResponseUUID`


### GET `/api/product-core/compliance/certifications/valid`
**Parameters:**
- `organizationProductId` (query, string(uuid), required)
- `date` (query, string, optional)

**Responses:** 200 → `ApiResponseListCertView`


### POST `/api/product-core/compliance/entitlements`
**Request body:** `application/json` → `EntitlementRequest` (required)

**Responses:** 200 → `ApiResponseEntitlementView`


### POST `/api/product-core/compliance/entitlements/{id}/activate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseEntitlementView`


### POST `/api/product-core/compliance/licenses`
**Request body:** `application/json` → `LicenseRequest` (required)

**Responses:** 200 → `ApiResponseUUID`


### POST `/api/product-core/compliance/support-plans`
**Request body:** `application/json` → `SupportPlanRequest` (required)

**Responses:** 200 → `ApiResponseUUID`


### POST `/api/product-core/compliance/warranties`
**Request body:** `application/json` → `WarrantyRequest` (required)

**Responses:** 200 → `ApiResponseUUID`



## connected-applications-controller

### GET `/api/auth/me/connected-applications`
**Responses:** 200 → `ApiResponseListConnectedApplicationResponse`


### POST `/api/auth/me/connected-applications`
**Request body:** `application/json` → `GrantRequest` (required)

**Responses:** 200 → `ApiResponseConnectedApplicationResponse`


### GET `/api/auth/me/connected-applications/pending`
**Parameters:**
- `client_id` (query, string, required)
- `scope` (query, string, optional)

**Responses:** 200 → `ApiResponseConsentScreenResponse`


### DELETE `/api/auth/me/connected-applications/{clientApplicationId}`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`



## consumption-correction-controller

### GET `/api/manufacturing/production-orders/{orderId}/consumption`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListConsumedComponent`


### GET `/api/manufacturing/production-orders/{orderId}/consumption/corrections`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListConsumptionCorrectionResponse`


### POST `/api/manufacturing/production-orders/{orderId}/consumption/corrections`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Request body:** `application/json` → `CorrectConsumptionRequest` (required)

**Responses:** 200 → `ApiResponseConsumptionCorrectionResponse`


### GET `/api/manufacturing/production-orders/{orderId}/consumption/reserved`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListReservedMaterial`



## contact-controller

### GET `/api/contacts`
**Parameters:**
- `X-Tenant-Id` (header, string(uuid), required)
- `contactableType` (query, string, required)
- `contactableId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListContactResponse`


### POST `/api/contacts`
**Parameters:**
- `X-Tenant-Id` (header, string(uuid), required)

**Request body:** `application/json` → `CreateContactRequest` (required)

**Responses:** 200 → `ApiResponseContactResponse`


### DELETE `/api/contacts/{contactId}`
**Parameters:**
- `X-Tenant-Id` (header, string(uuid), required)
- `contactId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`



## cool-pay-gateway-controller

### POST `/yowyob-pay/api/v1/coolpay/callback`
**Parameters:**
- `x-mycoolpay-signature` (header, string, optional)

**Request body:** `application/json` → `string` (optional)

**Responses:** 200 → `ApiResponseString`


### GET `/yowyob-pay/api/v1/coolpay/cancel`
**Parameters:**
- `transaction_ref` (query, string, optional)

**Responses:** 200


### POST `/yowyob-pay/api/v1/coolpay/cancel`
**Parameters:**
- `transaction_ref` (query, string, optional)

**Responses:** 200


### GET `/yowyob-pay/api/v1/coolpay/error`
**Parameters:**
- `transaction_ref` (query, string, optional)

**Responses:** 200


### POST `/yowyob-pay/api/v1/coolpay/error`
**Parameters:**
- `transaction_ref` (query, string, optional)

**Responses:** 200


### GET `/yowyob-pay/api/v1/coolpay/success`
**Parameters:**
- `transaction_ref` (query, string, optional)

**Responses:** 200


### POST `/yowyob-pay/api/v1/coolpay/success`
**Parameters:**
- `transaction_ref` (query, string, optional)

**Responses:** 200



## courier-controller

### GET `/api/couriers/applications`
**Parameters:**
- `status` (query, string[], optional)

**Responses:** 200 → `ApiResponseListApplicationResponse`


### GET `/api/couriers/applications/{applicationId}`
**Parameters:**
- `applicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseApplicationResponse`


### POST `/api/couriers/applications/{applicationId}/approve`
**Parameters:**
- `applicationId` (path, string(uuid), required)

**Request body:** `application/json` → `TextRequest` (optional)

**Responses:** 200 → `ApiResponseApplicationResponse`


### POST `/api/couriers/applications/{applicationId}/deactivate`
**Parameters:**
- `applicationId` (path, string(uuid), required)

**Request body:** `application/json` → `TextRequest` (optional)

**Responses:** 200 → `ApiResponseApplicationResponse`


### POST `/api/couriers/applications/{applicationId}/reinstate`
**Parameters:**
- `applicationId` (path, string(uuid), required)

**Request body:** `application/json` → `TextRequest` (optional)

**Responses:** 200 → `ApiResponseApplicationResponse`


### POST `/api/couriers/applications/{applicationId}/reject`
**Parameters:**
- `applicationId` (path, string(uuid), required)

**Request body:** `application/json` → `TextRequest` (required)

**Responses:** 200 → `ApiResponseApplicationResponse`


### POST `/api/couriers/applications/{applicationId}/review`
**Parameters:**
- `applicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseApplicationResponse`


### POST `/api/couriers/applications/{applicationId}/suspend`
**Parameters:**
- `applicationId` (path, string(uuid), required)

**Request body:** `application/json` → `TextRequest` (required)

**Responses:** 200 → `ApiResponseApplicationResponse`


### GET `/api/couriers/me/application`
**Responses:** 200 → `ApiResponseApplicationResponse`


### POST `/api/couriers/me/application`
**Request body:** `application/json` → `ApplicationRequest` (required)

**Responses:** 200 → `ApiResponseApplicationResponse`


### PUT `/api/couriers/me/application`
**Request body:** `application/json` → `ApplicationRequest` (required)

**Responses:** 200 → `ApiResponseApplicationResponse`


### POST `/api/couriers/me/application/submit`
**Responses:** 200 → `ApiResponseApplicationResponse`


### PUT `/api/couriers/me/availability`
**Request body:** `application/json` → `AvailabilityRequest` (required)

**Responses:** 200 → `ApiResponseApplicationResponse`


### POST `/api/couriers/me/deactivate`
**Responses:** 200 → `ApiResponseApplicationResponse`



## course-controller

### GET `/api/v1/education/courses`
Obtenir tous les cours

**Parameters:**
- `authorId` (query, string, optional)
- `status` (query, string, optional)

**Responses:** 200 → `Course[]`; 404 → `Course[]`


### POST `/api/v1/education/courses`
Créer un cours

**Request body:** `application/json` → `CourseCreateDto` (required)

**Responses:** 201 → `Course`; 400 → `Course`; 500 → `Course`


### GET `/api/v1/education/courses/count-by-author/{id}`
Nombre de contenus par auteur

**Parameters:**
- `id` (path, string, required)

**Responses:** 200 → `integer(int32)`


### POST `/api/v1/education/courses/units/{unitId}/complete`
Marquer une unité de cours comme complétée

**Parameters:**
- `unitId` (path, string(uuid), required)
- `X-User-Id` (header, string(uuid), required)

**Responses:** 200


### GET `/api/v1/education/courses/{courseId}/units`
Lister les unités (chapitres) d'un cours

**Parameters:**
- `courseId` (path, string(uuid), required)

**Responses:** 200 → `UnitCourse[]`


### POST `/api/v1/education/courses/{courseId}/units`
Créer une unité (chapitre) pour un cours

**Parameters:**
- `courseId` (path, string(uuid), required)

**Request body:** `application/json` → `UnitCourseCreateDTO` (required)

**Responses:** 200 → `UnitCourse`


### DELETE `/api/v1/education/courses/{courseId}/units/{unitId}`
Supprimer une unité de cours

**Parameters:**
- `courseId` (path, string(uuid), required)
- `unitId` (path, string(uuid), required)

**Responses:** 200


### GET `/api/v1/education/courses/{courseId}/units/{unitId}`
Obtenir une unité de cours par son Id

**Parameters:**
- `courseId` (path, string(uuid), required)
- `unitId` (path, string(uuid), required)

**Responses:** 200 → `UnitCourse`


### PUT `/api/v1/education/courses/{courseId}/units/{unitId}`
Modifier une unité de cours

**Parameters:**
- `courseId` (path, string(uuid), required)
- `unitId` (path, string(uuid), required)

**Request body:** `application/json` → `UnitCourseCreateDTO` (required)

**Responses:** 200 → `UnitCourse`


### PATCH `/api/v1/education/courses/{courseId}/units/{unitId}/publish`
Publier une unité de cours indépendamment du cours parent

**Parameters:**
- `courseId` (path, string(uuid), required)
- `unitId` (path, string(uuid), required)

**Responses:** 200 → `UnitCourse`


### PATCH `/api/v1/education/courses/{courseId}/units/{unitId}/reject`
Rejeter une unité de cours indépendamment du cours parent

**Parameters:**
- `courseId` (path, string(uuid), required)
- `unitId` (path, string(uuid), required)

**Responses:** 200 → `UnitCourse`


### GET `/api/v1/education/courses/{idCourse}/audiocourse`
Obtenir le fichier audio d'un cours

**Parameters:**
- `idCourse` (path, string(uuid), required)

**Responses:** 200 → `DataBuffer[]`


### GET `/api/v1/education/courses/{idCourse}/categories`
Obtenir les catégories d'un cours

**Parameters:**
- `idCourse` (path, string, required)

**Responses:** 200 → `string[]`


### GET `/api/v1/education/courses/{idCourse}/covercourse`
Obtenir l'image de couverture d'un cours

**Parameters:**
- `idCourse` (path, string(uuid), required)

**Responses:** 200 → `DataBuffer[]`


### GET `/api/v1/education/courses/{idCourse}/tags`
Obtenir les tags d'un cours

**Parameters:**
- `idCourse` (path, string, required)

**Responses:** 200 → `string[]`


### GET `/api/v1/education/courses/{id}`
Obtenir un cours par son Id

**Parameters:**
- `id` (path, string, required)

**Responses:** 200 → `Course`; 404 → `Course`


### PUT `/api/v1/education/courses/{id}`
Modifier un cours en utilisant l'Id du cours concerné

**Parameters:**
- `id` (path, string, required)

**Request body:** `application/json` → `CourseCreateDto` (required)

**Responses:** 200 → `Course`; 404 → `Course`


### PATCH `/api/v1/education/courses/{id}/archive`
Supprimer un cours par son Id (l'action de suppression est traitée comme une archive)

**Parameters:**
- `id` (path, string, required)

**Responses:** 200; 400; 404


### POST `/api/v1/education/courses/{id}/audio`
Uploader l'audio d'un cours

**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `Course`


### POST `/api/v1/education/courses/{id}/cover`
Uploader la couverture d'un cours

**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `Course`


### POST `/api/v1/education/courses/{id}/enroll`
S'inscrire à un cours

**Parameters:**
- `id` (path, string(uuid), required)
- `X-User-Id` (header, string(uuid), required)

**Responses:** 200


### GET `/api/v1/education/courses/{id}/progress`
Obtenir la progression d'un cours

**Parameters:**
- `id` (path, string(uuid), required)
- `X-User-Id` (header, string(uuid), required)

**Responses:** 200 → `CourseProgressView`


### PATCH `/api/v1/education/courses/{id}/publish`
Publier un cours en utilisant son Id

**Parameters:**
- `id` (path, string, required)

**Responses:** 200 → `Course`; 404 → `Course`


### PATCH `/api/v1/education/courses/{id}/reject`
Rejeter un cours soumis en utilisant son Id

**Parameters:**
- `id` (path, string, required)

**Responses:** 200 → `Course`; 404 → `Course`


### PATCH `/api/v1/education/courses/{id}/submit`
Soumettre un brouillon de cours pour validation par l'admin

**Parameters:**
- `id` (path, string, required)

**Responses:** 200 → `Course`; 400 → `Course`; 404 → `Course`



## currency-controller

### GET `/api/accounting/currencies`
**Parameters:**
- `onlyActive` (query, boolean, optional)

**Responses:** 200 → `Currency[]`


### POST `/api/accounting/currencies`
**Request body:** `application/json` → `Currency` (required)

**Responses:** 200 → `Currency`


### DELETE `/api/accounting/currencies/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting/currencies/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `Currency`


### PUT `/api/accounting/currencies/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `Currency` (required)

**Responses:** 200 → `Currency`



## customer-controller

### GET `/api/customers`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `prospect` (query, boolean, optional)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### POST `/api/customers`
**Request body:** `application/json` → `CreateCommercialThirdPartyRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/customers/by-accounting-account/{accountingAccount}`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `accountingAccount` (path, string, required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/customers/by-bank-account/{bankAccountNumber}`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `bankAccountNumber` (path, string, required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/customers/by-member/{memberId}`
**Parameters:**
- `memberId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/customers/search`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `q` (query, string, required)
- `segment` (query, string, optional)
- `minimumQualificationScore` (query, integer(int32), optional)
- `active` (query, boolean, optional)
- `followUpStatus` (query, string, optional)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListThirdPartySearchResponse`


### GET `/api/customers/statistics`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyStatisticsResponse`


### GET `/api/customers/without-accounting-account`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### GET `/api/customers/without-bank-account`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### DELETE `/api/customers/{id}/link-employee`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/customers/{id}/link-employee/{memberId}`
**Parameters:**
- `id` (path, string(uuid), required)
- `memberId` (path, string(uuid), required)
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### DELETE `/api/customers/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/customers/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/customers/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateThirdPartyRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/customers/{thirdPartyId}/accounting-account`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `string` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/customers/{thirdPartyId}/activate`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/customers/{thirdPartyId}/bank-account`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `string` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/customers/{thirdPartyId}/bank-accounts`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListThirdPartyBankAccountResponse`


### POST `/api/customers/{thirdPartyId}/bank-accounts`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyBankAccountRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyBankAccountResponse`


### DELETE `/api/customers/{thirdPartyId}/bank-accounts/{bankAccountId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)
- `bankAccountId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PATCH `/api/customers/{thirdPartyId}/bank-accounts/{bankAccountId}/set-primary`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)
- `bankAccountId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PATCH `/api/customers/{thirdPartyId}/deactivate`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/customers/{thirdPartyId}/follow-up/complete`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyFollowUpRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/customers/{thirdPartyId}/follow-up/schedule`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyFollowUpRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/customers/{thirdPartyId}/qualification`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyQualificationRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### POST `/api/customers/{thirdPartyId}/resend-credentials`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/customers/{thirdPartyId}/score/recompute`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`



## customer-experience-controller

### POST `/api/product-core/cx/questions`
**Request body:** `application/json` → `QuestionRequest` (required)

**Responses:** 200 → `ApiResponseUUID`


### POST `/api/product-core/cx/questions/{id}/answers`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `AnswerRequest` (required)

**Responses:** 200 → `ApiResponseUUID`


### GET `/api/product-core/cx/reviews`
**Parameters:**
- `productOfferingId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListReviewView`


### POST `/api/product-core/cx/reviews`
**Request body:** `application/json` → `ReviewRequest` (required)

**Responses:** 200 → `ApiResponseReviewView`


### POST `/api/product-core/cx/reviews/{id}/approve`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseReviewView`


### POST `/api/product-core/cx/tickets`
**Request body:** `application/json` → `TicketRequest` (required)

**Responses:** 200 → `ApiResponseTicketView`


### POST `/api/product-core/cx/tickets/{id}/resolve`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTicketView`



## declaration-controller

### GET `/api/v1/payroll/declarations`
**Parameters:**
- `type` (query, string, required)
- `runId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseDeclarationResponse`


### GET `/api/v1/payroll/declarations/csv`
**Parameters:**
- `type` (query, string, required)
- `runId` (query, string(uuid), required)

**Responses:** 200 → `string`



## delivery-controller

### POST `/api/deliveries`
**Parameters:**
- `Idempotency-Key` (header, string, optional)

**Request body:** `application/json` → `CreateRequest` (required)

**Responses:** 200 → `ApiResponseDeliveryResponse`


### GET `/api/deliveries/payment-links/{token}`
**Parameters:**
- `token` (path, string, required)

**Responses:** 200 → `ApiResponsePaymentLinkView`


### POST `/api/deliveries/payment-links/{token}/challenge`
**Parameters:**
- `token` (path, string, required)

**Request body:** `application/json` → `ConfirmRequest` (required)

**Responses:** 200 → `ApiResponseHoldChallenge`


### POST `/api/deliveries/payment-links/{token}/pay`
**Parameters:**
- `token` (path, string, required)
- `Idempotency-Key` (header, string, optional)

**Request body:** `application/json` → `ConfirmRequest` (required)

**Responses:** 200 → `ApiResponseLinkPaidResponse`


### GET `/api/deliveries/queue`
**Responses:** 200 → `ApiResponseListDeliveryResponse`


### GET `/api/deliveries/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseDeliveryResponse`


### POST `/api/deliveries/{id}/assign`
**Parameters:**
- `id` (path, string(uuid), required)
- `Idempotency-Key` (header, string, optional)

**Request body:** `application/json` → `ManualAssignRequest` (required)

**Responses:** 200 → `ApiResponseDeliveryResponse`


### POST `/api/deliveries/{id}/cancel`
**Parameters:**
- `id` (path, string(uuid), required)
- `Idempotency-Key` (header, string, optional)

**Request body:** `application/json` → `ReasonRequest` (optional)

**Responses:** 200 → `ApiResponseDeliveryResponse`


### POST `/api/deliveries/{id}/confirm`
**Parameters:**
- `id` (path, string(uuid), required)
- `Idempotency-Key` (header, string, optional)

**Request body:** `application/json` → `ConfirmRequest` (required)

**Responses:** 200 → `ApiResponseDeliveryResponse`


### GET `/api/deliveries/{id}/custody`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListCustodyResponse`


### POST `/api/deliveries/{id}/dispatch`
**Parameters:**
- `id` (path, string(uuid), required)
- `Idempotency-Key` (header, string, optional)

**Responses:** 200 → `ApiResponseOfferResponse`


### POST `/api/deliveries/{id}/handover`
**Parameters:**
- `id` (path, string(uuid), required)
- `Idempotency-Key` (header, string, optional)

**Request body:** `application/json` → `HandoverRequest` (required)

**Responses:** 200 → `ApiResponseDeliveryResponse`


### POST `/api/deliveries/{id}/offers/{offerId}/accept`
**Parameters:**
- `id` (path, string(uuid), required)
- `offerId` (path, string(uuid), required)
- `Idempotency-Key` (header, string, optional)

**Request body:** `application/json` → `AcceptRequest` (required)

**Responses:** 200 → `ApiResponseDeliveryResponse`


### POST `/api/deliveries/{id}/offers/{offerId}/decline`
**Parameters:**
- `id` (path, string(uuid), required)
- `offerId` (path, string(uuid), required)
- `Idempotency-Key` (header, string, optional)

**Responses:** 200 → `ApiResponseOfferResponse`


### POST `/api/deliveries/{id}/payment-challenge`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `ConfirmRequest` (required)

**Responses:** 200 → `ApiResponseHoldChallenge`


### POST `/api/deliveries/{id}/payment-link`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePaymentLinkResponse`


### POST `/api/deliveries/{id}/price`
**Parameters:**
- `id` (path, string(uuid), required)
- `Idempotency-Key` (header, string, optional)

**Responses:** 200 → `ApiResponseDeliveryResponse`


### POST `/api/deliveries/{id}/ratings`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RatingRequest` (required)

**Responses:** 200 → `ApiResponseDeliveryResponse`


### GET `/api/public/deliveries/{token}`
**Parameters:**
- `token` (path, string, required)

**Responses:** 200 → `ApiResponseTrackingResponse`



## department-controller

### GET `/api/spare/departments`
**Parameters:**
- `agencyId` (query, string(uuid), optional)
- `active` (query, boolean, optional)

**Responses:** 200 → `ApiResponseListDepartmentResponse`


### POST `/api/spare/departments`
**Request body:** `application/json` → `CreateDepartmentRequest` (required)

**Responses:** 200 → `ApiResponseDepartmentResponse`


### DELETE `/api/spare/departments/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### PATCH `/api/spare/departments/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateDepartmentRequest` (required)

**Responses:** 200 → `ApiResponseDepartmentResponse`


### GET `/api/spare/departments/{id}/members`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListDepartmentMemberResponse`


### POST `/api/spare/departments/{id}/members`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CreateDepartmentMemberRequest` (required)

**Responses:** 200 → `ApiResponseDepartmentMemberResponse`


### DELETE `/api/spare/departments/{id}/members/{userId}`
**Parameters:**
- `id` (path, string(uuid), required)
- `userId` (path, string(uuid), required)

**Responses:** 200



## discussion-group-controller

### POST `/api/v1/forum/groups`
**Request body:** `application/json` → `DiscussionGroup` (required)

**Responses:** 200 → `object`


### GET `/api/v1/forum/groups/all`
**Parameters:**
- `scope` (query, string, optional)

**Responses:** 200 → `DiscussionGroup[]`


### GET `/api/v1/forum/groups/mine`
**Parameters:**
- `userId` (query, string(uuid), required)
- `scope` (query, string, optional)

**Responses:** 200 → `DiscussionGroup[]`


### GET `/api/v1/forum/groups/public`
**Parameters:**
- `scope` (query, string, optional)

**Responses:** 200 → `DiscussionGroup[]`


### PUT `/api/v1/forum/groups/requests/{requestId}/approve`
**Parameters:**
- `requestId` (path, string(uuid), required)
- `adminId` (query, string(uuid), required)

**Responses:** 200 → `object`


### PUT `/api/v1/forum/groups/requests/{requestId}/reject`
**Parameters:**
- `requestId` (path, string(uuid), required)
- `adminId` (query, string(uuid), required)

**Responses:** 200 → `object`


### GET `/api/v1/forum/groups/{communityId}/forums`
**Parameters:**
- `communityId` (path, string(uuid), required)
- `scope` (query, string, optional)

**Responses:** 200 → `DiscussionGroup[]`


### DELETE `/api/v1/forum/groups/{groupId}`
**Parameters:**
- `groupId` (path, string(uuid), required)

**Responses:** 200 → `object`


### GET `/api/v1/forum/groups/{groupId}`
**Parameters:**
- `groupId` (path, string(uuid), required)

**Responses:** 200 → `DiscussionGroup`


### PUT `/api/v1/forum/groups/{groupId}`
**Parameters:**
- `groupId` (path, string(uuid), required)

**Request body:** `application/json` → `DiscussionGroup` (required)

**Responses:** 200 → `DiscussionGroup`


### POST `/api/v1/forum/groups/{groupId}/members`
**Parameters:**
- `groupId` (path, string(uuid), required)
- `memberId` (query, string(uuid), required)

**Responses:** 200 → `object`


### DELETE `/api/v1/forum/groups/{groupId}/mine`
**Parameters:**
- `groupId` (path, string(uuid), required)

**Responses:** 200 → `object`


### GET `/api/v1/forum/groups/{groupId}/requests`
**Parameters:**
- `groupId` (path, string(uuid), required)

**Responses:** 200 → `JoinRequest[]`


### POST `/api/v1/forum/groups/{groupId}/requests`
**Parameters:**
- `groupId` (path, string(uuid), required)
- `userId` (query, string(uuid), required)

**Responses:** 200 → `object`


### PUT `/api/v1/forum/groups/{id}/reject`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `object`


### PUT `/api/v1/forum/groups/{id}/validate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `object`



## dispute-controller

### GET `/api/disputes`
**Parameters:**
- `subjectType` (query, string, required)
- `subjectId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListDisputeResponse`


### POST `/api/disputes`
**Request body:** `application/json` → `OpenDisputeRequest` (required)

**Responses:** 200 → `ApiResponseDisputeResponse`


### GET `/api/disputes/mine`
**Responses:** 200 → `ApiResponseListDisputeResponse`


### GET `/api/disputes/queue`
**Parameters:**
- `status` (query, string[], optional)

**Responses:** 200 → `ApiResponseListDisputeResponse`


### GET `/api/disputes/{disputeId}`
**Parameters:**
- `disputeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseDisputeResponse`


### POST `/api/disputes/{disputeId}/appeal`
**Parameters:**
- `disputeId` (path, string(uuid), required)

**Request body:** `application/json` → `TextRequest` (required)

**Responses:** 200 → `ApiResponseDisputeResponse`


### POST `/api/disputes/{disputeId}/close`
**Parameters:**
- `disputeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseDisputeResponse`


### POST `/api/disputes/{disputeId}/decision`
**Parameters:**
- `disputeId` (path, string(uuid), required)

**Request body:** `application/json` → `DecisionRequest` (required)

**Responses:** 200 → `ApiResponseDisputeResponse`


### GET `/api/disputes/{disputeId}/evidence`
**Parameters:**
- `disputeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListEvidenceResponse`


### POST `/api/disputes/{disputeId}/evidence`
**Parameters:**
- `disputeId` (path, string(uuid), required)

**Request body:** `application/json` → `EvidenceRequest` (required)

**Responses:** 200 → `ApiResponseEvidenceResponse`


### GET `/api/disputes/{disputeId}/history`
**Parameters:**
- `disputeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListHistoryResponse`


### POST `/api/disputes/{disputeId}/mediation`
**Parameters:**
- `disputeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseDisputeResponse`


### GET `/api/disputes/{disputeId}/messages`
**Parameters:**
- `disputeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListMessageResponse`


### POST `/api/disputes/{disputeId}/messages`
**Parameters:**
- `disputeId` (path, string(uuid), required)

**Request body:** `application/json` → `MessageRequest` (required)

**Responses:** 200 → `ApiResponseMessageResponse`


### POST `/api/disputes/{disputeId}/reject`
**Parameters:**
- `disputeId` (path, string(uuid), required)

**Request body:** `application/json` → `TextRequest` (required)

**Responses:** 200 → `ApiResponseDisputeResponse`


### POST `/api/disputes/{disputeId}/request-information`
**Parameters:**
- `disputeId` (path, string(uuid), required)

**Request body:** `application/json` → `TextRequest` (optional)

**Responses:** 200 → `ApiResponseDisputeResponse`


### POST `/api/disputes/{disputeId}/take`
**Parameters:**
- `disputeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseDisputeResponse`


### POST `/api/disputes/{disputeId}/withdraw`
**Parameters:**
- `disputeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseDisputeResponse`



## document-governance-controller

### POST `/api/document-governance/documents/{documentLinkId}/reviews`
**Parameters:**
- `documentLinkId` (path, string(uuid), required)

**Request body:** `application/json` → `ReviewDocumentRequest` (required)

**Responses:** 200 → `ApiResponseReviewResponse`


### PUT `/api/document-governance/organizations/{organizationId}/agencies/{agencyId}/policies/{targetType}/{documentCategory}`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)
- `targetType` (path, string, required)
- `documentCategory` (path, string, required)

**Request body:** `application/json` → `UpsertPolicyRequest` (required)

**Responses:** 200 → `ApiResponsePolicyResponse`


### GET `/api/document-governance/organizations/{organizationId}/checklist/{targetType}/{targetId}`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `targetType` (path, string, required)
- `targetId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseDocumentChecklist`


### GET `/api/document-governance/organizations/{organizationId}/overview`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseDocumentGovernanceOverview`


### PUT `/api/document-governance/organizations/{organizationId}/policies/{targetType}/{documentCategory}`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `targetType` (path, string, required)
- `documentCategory` (path, string, required)

**Request body:** `application/json` → `UpsertPolicyRequest` (required)

**Responses:** 200 → `ApiResponsePolicyResponse`


### GET `/api/document-governance/targets/{targetType}/{targetId}`
**Parameters:**
- `targetType` (path, string, required)
- `targetId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListDocumentStatusView`



## document-hub-controller

### GET `/api/document-hub/accounts/{userId}`
**Parameters:**
- `userId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListDocumentLinkView`


### POST `/api/document-hub/links`
**Request body:** `application/json` → `AttachDocumentRequest` (required)

**Responses:** 200 → `ApiResponseDocumentLinkView`


### GET `/api/document-hub/organizations/{organizationId}`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListDocumentLinkView`


### GET `/api/document-hub/organizations/{organizationId}/overview`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseDocumentHubOverview`


### GET `/api/document-hub/targets/{targetType}/{targetId}`
**Parameters:**
- `targetType` (path, string, required)
- `targetId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListDocumentLinkView`



## domain-controller

### GET `/api/v1/education/domains`
**Responses:** 200 → `string[]`



## editor-application-controller

### GET `/api/v1/education/editor-applications`
Lister les candidatures (admin), filtre ?status=

**Parameters:**
- `status` (query, string, optional)

**Responses:** 200 → `EditorApplication[]`


### POST `/api/v1/education/editor-applications`
Soumettre une candidature pour devenir rédacteur

**Request body:** `application/json` → `EditorApplicationCreateDTO` (required)

**Responses:** 200 → `EditorApplication`


### GET `/api/v1/education/editor-applications/me`
Mes candidatures (utilisateur courant)

**Responses:** 200 → `EditorApplication[]`


### PATCH `/api/v1/education/editor-applications/{id}/status`
Changer le statut d'une candidature (admin)

**Parameters:**
- `id` (path, string, required)

**Request body:** `application/json` → `EditorApplicationStatusDTO` (required)

**Responses:** 200 → `EditorApplication`



## email-controller

### POST `/api/v1/newsletter/emails/send`
**Request body:** `application/json` → `EmailRequestDto` (required)

**Responses:** 200 → `object`



## email-verification-page-controller

### GET `/auth/verify-email`
**Parameters:**
- `token` (query, string, optional)

**Responses:** 200 → `string`



## employee-controller

### GET `/api/employees`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListEmployeeMembershipResponse`


### POST `/api/employees/invitations/accept`
**Request body:** `application/json` → `AcceptInvitationRequest` (required)

**Responses:** 200 → `ApiResponseEmployeeMembershipResponse`


### POST `/api/employees/invite`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Request body:** `application/json` → `InviteEmployeeRequest` (required)

**Responses:** 200 → `ApiResponseEmployeeMembershipResponse`


### GET `/api/employees/roles`
**Responses:** 200 → `ApiResponseListOrganizationRoleResponse`


### DELETE `/api/employees/{membershipId}`
**Parameters:**
- `membershipId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PUT `/api/employees/{membershipId}`
**Parameters:**
- `membershipId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateEmployeeMembershipRequest` (required)

**Responses:** 200 → `ApiResponseEmployeeMembershipResponse`


### POST `/api/employees/{membershipId}/resend-invitation`
**Parameters:**
- `membershipId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseEmployeeMembershipResponse`


### GET `/api/v1/hrm/employees`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListEmployeeResponse`


### POST `/api/v1/hrm/employees`
**Request body:** `application/json` → `CreateEmployeeRequest` (required)

**Responses:** 200 → `ApiResponseEmployeeResponse`


### GET `/api/v1/hrm/employees/check-cnps`
**Parameters:**
- `value` (query, string, required)

**Responses:** 200 → `ApiResponseBoolean`


### PUT `/api/v1/hrm/employees/me/photo`
**Request body:** `application/json` → `SetEmployeePhotoRequest` (required)

**Responses:** 200 → `ApiResponseEmployeeResponse`


### GET `/api/v1/hrm/employees/{employeeId}`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseEmployeeResponse`


### PUT `/api/v1/hrm/employees/{employeeId}`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateEmployeeRequest` (required)

**Responses:** 200 → `ApiResponseEmployeeResponse`


### GET `/api/v1/hrm/employees/{employeeId}/contracts`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListContractResponse`


### POST `/api/v1/hrm/employees/{employeeId}/contracts`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Request body:** `application/json` → `AddContractRequest` (required)

**Responses:** 200 → `ApiResponseContractResponse`


### GET `/api/v1/hrm/employees/{employeeId}/contracts/{contractId}`
**Parameters:**
- `employeeId` (path, string(uuid), required)
- `contractId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseContractResponse`


### PUT `/api/v1/hrm/employees/{employeeId}/contracts/{contractId}`
**Parameters:**
- `employeeId` (path, string(uuid), required)
- `contractId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateContractRequest` (required)

**Responses:** 200 → `ApiResponseContractResponse`


### POST `/api/v1/hrm/employees/{employeeId}/contracts/{contractId}/renew`
**Parameters:**
- `employeeId` (path, string(uuid), required)
- `contractId` (path, string(uuid), required)

**Request body:** `application/json` → `RenewContractRequest` (required)

**Responses:** 200 → `ApiResponseContractResponse`


### PUT `/api/v1/hrm/employees/{employeeId}/contracts/{contractId}/terminate`
**Parameters:**
- `employeeId` (path, string(uuid), required)
- `contractId` (path, string(uuid), required)

**Request body:** `application/json` → `TerminateContractRequest` (required)

**Responses:** 200 → `ApiResponseContractResponse`


### GET `/api/v1/hrm/employees/{employeeId}/dependents`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListDependentResponse`


### POST `/api/v1/hrm/employees/{employeeId}/dependents`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Request body:** `application/json` → `AddDependentRequest` (required)

**Responses:** 200 → `ApiResponseDependentResponse`


### GET `/api/v1/hrm/employees/{employeeId}/emergency-contacts`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListEmergencyContactResponse`


### POST `/api/v1/hrm/employees/{employeeId}/emergency-contacts`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Request body:** `application/json` → `AddEmergencyContactRequest` (required)

**Responses:** 200 → `ApiResponseEmergencyContactResponse`


### DELETE `/api/v1/hrm/employees/{employeeId}/emergency-contacts/{contactId}`
**Parameters:**
- `employeeId` (path, string(uuid), required)
- `contactId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PATCH `/api/v1/hrm/employees/{employeeId}/emergency-contacts/{contactId}`
**Parameters:**
- `employeeId` (path, string(uuid), required)
- `contactId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateEmergencyContactRequest` (required)

**Responses:** 200 → `ApiResponseEmergencyContactResponse`


### GET `/api/v1/hrm/employees/{employeeId}/leave-balances`
**Parameters:**
- `employeeId` (path, string(uuid), required)
- `annee` (query, integer(int32), required)

**Responses:** 200 → `ApiResponseListLeaveBalanceResponse`


### GET `/api/v1/hrm/employees/{employeeId}/personal-info`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePersonalInfoResponse`


### PUT `/api/v1/hrm/employees/{employeeId}/personal-info`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Request body:** `application/json` → `UpsertPersonalInfoRequest` (required)

**Responses:** 200 → `ApiResponsePersonalInfoResponse`


### PUT `/api/v1/hrm/employees/{employeeId}/photo`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Request body:** `application/json` → `SetEmployeePhotoRequest` (required)

**Responses:** 200 → `ApiResponseEmployeeResponse`


### GET `/api/v1/hrm/employees/{employeeId}/profile`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseEmployeeProfileResponse`


### PUT `/api/v1/hrm/employees/{employeeId}/reactivate`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseEmployeeResponse`


### PUT `/api/v1/hrm/employees/{employeeId}/suspend`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Request body:** `application/json` → `SuspendRequest` (required)

**Responses:** 200 → `ApiResponseEmployeeResponse`


### PUT `/api/v1/hrm/employees/{employeeId}/terminate`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Request body:** `application/json` → `TerminateEmployeeRequest` (required)

**Responses:** 200 → `ApiResponseEmployeeResponse`


### GET `/api/v1/hrm/employees/{employeeId}/timeline`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListTimelineEventResponse`



## employee-invitation-request-controller

### GET `/api/v1/hrm/employee-invitation-requests`
**Parameters:**
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListInvitationRequestResponse`


### POST `/api/v1/hrm/employee-invitation-requests`
**Request body:** `application/json` → `InitiateRequestPayload` (required)

**Responses:** 200 → `ApiResponseInvitationRequestResponse`


### DELETE `/api/v1/hrm/employee-invitation-requests/{requestId}`
**Parameters:**
- `requestId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseInvitationRequestResponse`


### GET `/api/v1/hrm/employee-invitation-requests/{requestId}`
**Parameters:**
- `requestId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseInvitationRequestResponse`


### POST `/api/v1/hrm/employee-invitation-requests/{requestId}/mark-invited`
**Parameters:**
- `requestId` (path, string(uuid), required)

**Request body:** `application/json` → `MarkInvitedPayload` (optional)

**Responses:** 200 → `ApiResponseInvitationRequestResponse`


### POST `/api/v1/hrm/employee-invitation-requests/{requestId}/reject`
**Parameters:**
- `requestId` (path, string(uuid), required)

**Request body:** `application/json` → `RejectPayload` (optional)

**Responses:** 200 → `ApiResponseInvitationRequestResponse`



## employee-self-service-controller

### POST `/api/v1/hrm/employees/me/emergency-contacts`
**Request body:** `application/json` → `AddEmergencyContactRequest` (required)

**Responses:** 200 → `ApiResponseEmergencyContactResponse`


### DELETE `/api/v1/hrm/employees/me/emergency-contacts/{contactId}`
**Parameters:**
- `contactId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PATCH `/api/v1/hrm/employees/me/emergency-contacts/{contactId}`
**Parameters:**
- `contactId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateEmergencyContactRequest` (required)

**Responses:** 200 → `ApiResponseEmergencyContactResponse`


### PUT `/api/v1/hrm/employees/me/personal-info`
**Request body:** `application/json` → `UpsertPersonalInfoRequest` (required)

**Responses:** 200 → `ApiResponsePersonalInfoResponse`



## exchange-rate-controller

### GET `/api/accounting/exchange-rates`
**Responses:** 200 → `ExchangeRate[]`


### POST `/api/accounting/exchange-rates`
**Request body:** `application/json` → `ExchangeRate` (required)

**Responses:** 200 → `ExchangeRate`


### GET `/api/accounting/exchange-rates/latest`
**Parameters:**
- `sourceId` (query, string(uuid), required)
- `targetId` (query, string(uuid), required)
- `date` (query, string(date-time), optional)

**Responses:** 200 → `ExchangeRate`


### DELETE `/api/accounting/exchange-rates/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200



## expense-controller

### GET `/api/v1/hrm/expenses`
**Parameters:**
- `employeeId` (query, string(uuid), optional)
- `organizationId` (query, string(uuid), optional)
- `missionOrderId` (query, string(uuid), optional)
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListExpenseReportResponse`


### POST `/api/v1/hrm/expenses`
**Request body:** `application/json` → `CreateExpenseReportRequest` (required)

**Responses:** 200 → `ApiResponseExpenseReportResponse`


### GET `/api/v1/hrm/expenses/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseExpenseReportResponse`


### PUT `/api/v1/hrm/expenses/{id}/approve`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseExpenseReportResponse`


### GET `/api/v1/hrm/expenses/{id}/lines`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListExpenseLineResponse`


### POST `/api/v1/hrm/expenses/{id}/lines`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `AddExpenseLineRequest` (required)

**Responses:** 200 → `ApiResponseExpenseLineResponse`


### PUT `/api/v1/hrm/expenses/{id}/reimburse`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseExpenseReportResponse`


### PUT `/api/v1/hrm/expenses/{id}/reject`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseExpenseReportResponse`


### PUT `/api/v1/hrm/expenses/{id}/submit`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseExpenseReportResponse`



## fabric-audit-controller

### GET `/api/manufacturing/audit`
**Parameters:**
- `organizationId` (query, string(uuid), optional)
- `agencyId` (query, string(uuid), optional)
- `action` (query, string, optional)
- `actor` (query, string(uuid), optional)
- `productId` (query, string(uuid), optional)
- `from` (query, string(date-time), optional)
- `to` (query, string(date-time), optional)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponsePage`



## favorite-controller

### GET `/api/v1/education/favorites/all`
Obtenir tous les favoris

**Responses:** 200 → `Favorite[]`


### GET `/api/v1/education/favorites/count/{entity_id}`
Obtenir le nombre total de favoris pour une entité

**Parameters:**
- `entity_id` (path, string, required) — ID de l'entité pour laquelle récupérer le nombre de favoris

**Responses:** 200 → `integer(int32)`


### POST `/api/v1/education/favorites/toggle`
Ajouter ou supprimer un favori

**Parameters:**
- `userId` (query, string, required) — ID de l'utilisateur
- `entity_id` (query, string, required) — ID de l'entité à ajouter ou retirer des favoris
- `entityType` (query, string, required) — Type de l'entité (ex: blog, podcast)

**Responses:** 200 → `string`; 400 → `string`


### GET `/api/v1/education/favorites/{userId}`
Récupérer les favoris d'un utilisateur

**Parameters:**
- `userId` (path, string, required) — Identifiant de l'utilisateur

**Responses:** 200 → `Favorite[]`



## feed-controller

### GET `/api/v1/education/feed/blogs`
Fil d'actualité des blogs (personnalisé si abonnements)

**Parameters:**
- `X-User-Id` (header, string(uuid), optional)
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `FeedItemDTO[]`


### GET `/api/v1/education/feed/courses`
Fil d'actualité des cours (personnalisé si abonnements)

**Parameters:**
- `X-User-Id` (header, string(uuid), optional)
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `FeedItemDTO[]`


### GET `/api/v1/education/feed/podcasts`
Fil d'actualité des podcasts (personnalisé si abonnements)

**Parameters:**
- `X-User-Id` (header, string(uuid), optional)
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `FeedItemDTO[]`



## file-controller

### POST `/api/files`
**Parameters:**
- `documentType` (query, string, optional)
- `public` (query, string, optional)

**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `ApiResponseStoredFileResponse`


### GET `/api/files/{fileId}`
**Parameters:**
- `fileId` (path, string(uuid), required)

**Responses:** 200 → `string(binary)`


### GET `/api/files/{fileId}/content`
**Parameters:**
- `fileId` (path, string(uuid), required)

**Responses:** 200 → `string(binary)`


### GET `/api/files/{fileId}/metadata`
**Parameters:**
- `fileId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseStoredFileResponse`


### POST `/api/files/{fileId}/reanalyze`
**Parameters:**
- `fileId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseStoredFileResponse`


### GET `/api/files/{fileId}/review`
**Parameters:**
- `fileId` (path, string(uuid), required)

**Responses:** 200 → `string(binary)`


### GET `/api/files/{fileId}/signed-url`
**Parameters:**
- `fileId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSignedUrlResponse`



## final-settlement-controller

### GET `/api/v1/payroll/final-settlements`
**Parameters:**
- `employeeId` (query, string(uuid), optional)
- `organizationId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListFinalSettlementResponse`


### POST `/api/v1/payroll/final-settlements`
**Request body:** `application/json` → `CalculateRequest` (required)

**Responses:** 200 → `ApiResponseFinalSettlementResponse`


### GET `/api/v1/payroll/final-settlements/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseFinalSettlementResponse`


### PUT `/api/v1/payroll/final-settlements/{id}/pay`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseFinalSettlementResponse`



## fiscal-year-controller

### GET `/api/accounting/fiscal-years`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListFiscalYearResponse`


### POST `/api/accounting/fiscal-years`
**Request body:** `application/json` → `CreateFiscalYearRequest` (required)

**Responses:** 200 → `ApiResponseFiscalYearResponse`


### GET `/api/accounting/fiscal-years/{fiscalYearId}`
**Parameters:**
- `fiscalYearId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseFiscalYearResponse`


### POST `/api/accounting/fiscal-years/{fiscalYearId}/close`
**Parameters:**
- `fiscalYearId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseFiscalYearResponse`



## fixed-asset-controller

### GET `/api/accounting/fixed-assets`
**Parameters:**
- `status` (query, string, optional)

**Responses:** 200 → `FixedAsset[]`


### POST `/api/accounting/fixed-assets`
**Request body:** `application/json` → `FixedAsset` (required)

**Responses:** 200 → `FixedAsset`


### DELETE `/api/accounting/fixed-assets/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting/fixed-assets/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `FixedAsset`


### PUT `/api/accounting/fixed-assets/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `FixedAsset` (required)

**Responses:** 200 → `FixedAsset`


### POST `/api/accounting/fixed-assets/{id}/discard`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `FixedAsset`


### POST `/api/accounting/fixed-assets/{id}/sell`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `FixedAsset` (required)

**Responses:** 200 → `FixedAsset`



## formula-governance-controller

### DELETE `/api/manufacturing/boms/{bomId}`
**Parameters:**
- `bomId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/manufacturing/boms/{bomId}/archive`
**Parameters:**
- `bomId` (path, string(uuid), required)
- `cancelReserved` (query, boolean, optional)

**Request body:** `application/json` → `ReasonRequest` (required)

**Responses:** 200 → `ApiResponseBomResponse`


### GET `/api/manufacturing/boms/{bomId}/authorizations`
**Parameters:**
- `bomId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListFormulaAuthorization`


### POST `/api/manufacturing/boms/{bomId}/authorizations`
**Parameters:**
- `bomId` (path, string(uuid), required)

**Request body:** `application/json` → `AuthorizeRequest` (required)

**Responses:** 200 → `ApiResponseFormulaAuthorization`


### POST `/api/manufacturing/boms/{bomId}/authorizations/{authorizationId}/revoke`
**Parameters:**
- `bomId` (path, string(uuid), required)
- `authorizationId` (path, string(uuid), required)

**Request body:** `application/json` → `ReasonRequest` (required)

**Responses:** 200 → `ApiResponseFormulaAuthorization`


### POST `/api/manufacturing/boms/{bomId}/discard`
**Parameters:**
- `bomId` (path, string(uuid), required)

**Request body:** `application/json` → `ReasonRequest` (required)

**Responses:** 200 → `ApiResponseBomResponse`


### GET `/api/manufacturing/boms/{bomId}/journal`
**Parameters:**
- `bomId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListFormulaJournalEntry`


### GET `/api/manufacturing/boms/{bomId}/orders-to-move`
**Parameters:**
- `bomId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListProductionOrderResponse`


### GET `/api/manufacturing/boms/{bomId}/parent-evolution`
**Parameters:**
- `bomId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseFormulaEvolution`


### POST `/api/manufacturing/boms/{bomId}/parent-evolution/adopt`
**Parameters:**
- `bomId` (path, string(uuid), required)

**Request body:** `application/json` → `AdoptParentRequest` (required)

**Responses:** 200 → `ApiResponseBomResponse`


### POST `/api/manufacturing/boms/{bomId}/restore`
**Parameters:**
- `bomId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBomResponse`



## forum-categorie-controller

### GET `/api/v1/forum/categories/all`
**Parameters:**
- `scope` (query, string, optional)

**Responses:** 200 → `Categorie[]`


### GET `/api/v1/forum/categories/groupe/{groupeId}`
**Parameters:**
- `groupeId` (path, string(uuid), required)
- `scope` (query, string, optional)

**Responses:** 200 → `Categorie[]`


### DELETE `/api/v1/forum/categories/{categorieId}`
**Parameters:**
- `categorieId` (path, string(uuid), required)

**Responses:** 200 → `object`


### GET `/api/v1/forum/categories/{categorieId}`
**Parameters:**
- `categorieId` (path, string(uuid), required)
- `scope` (query, string, optional)

**Responses:** 200 → `Categorie`


### PUT `/api/v1/forum/categories/{categorieId}`
**Parameters:**
- `categorieId` (path, string(uuid), required)

**Request body:** `application/json` → `Categorie` (required)

**Responses:** 200 → `Categorie`


### POST `/api/v1/forum/categories/{groupeId}`
**Parameters:**
- `groupeId` (path, string(uuid), required)

**Request body:** `application/json` → `Categorie` (required)

**Responses:** 200 → `object`



## garnishment-controller

### GET `/api/v1/payroll/garnishments`
**Parameters:**
- `employeeId` (query, string(uuid), optional)
- `organizationId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListGarnishmentResponse`


### POST `/api/v1/payroll/garnishments`
**Request body:** `application/json` → `CreateRequest` (required)

**Responses:** 200 → `ApiResponseGarnishmentResponse`


### DELETE `/api/v1/payroll/garnishments/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseGarnishmentResponse`


### GET `/api/v1/payroll/garnishments/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseGarnishmentResponse`


### PUT `/api/v1/payroll/garnishments/{id}/resume`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseGarnishmentResponse`


### PUT `/api/v1/payroll/garnishments/{id}/suspend`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseGarnishmentResponse`



## gateway-client-auth-controller

### GET `/api/gateway/client-auth`
**Parameters:**
- `service` (query, string, optional)
- `X-Forwarded-Uri` (header, string, optional)
- `X-Forwarded-Method` (header, string, optional)
- `X-Client-Id` (header, string, optional)
- `X-Api-Key` (header, string, optional)
- `X-Tenant-Id` (header, string, optional)
- `X-Organization-Id` (header, string, optional)

**Responses:** 200 → `ApiResponseMapStringObject`



## gateway-forward-auth-controller

### GET `/api/gateway/forward-auth`
**Parameters:**
- `service` (query, string, optional)
- `X-Forwarded-Host` (header, string, optional)
- `X-Forwarded-Uri` (header, string, optional)
- `X-Forwarded-Method` (header, string, optional)
- `Authorization` (header, string, optional)

**Responses:** 200 → `ApiResponseMapStringObject`



## general-options-controller

### GET `/api/general-options`
**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`


### PUT `/api/general-options`
**Request body:** `application/json` → `UpdateAppBusinessSettingsRequest` (required)

**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`


### GET `/api/general-options/api/settings/agency/{agencyId}`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`


### PUT `/api/general-options/api/settings/agency/{agencyId}`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateAppBusinessSettingsRequest` (required)

**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`


### GET `/api/general-options/api/settings/global`
**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`


### PUT `/api/general-options/api/settings/global`
**Request body:** `application/json` → `UpdateAppBusinessSettingsRequest` (required)

**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`


### GET `/api/generalOptions`
**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`


### PUT `/api/generalOptions`
**Request body:** `application/json` → `UpdateAppBusinessSettingsRequest` (required)

**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`


### GET `/api/generalOptions/api/settings/agency/{agencyId}`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`


### PUT `/api/generalOptions/api/settings/agency/{agencyId}`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateAppBusinessSettingsRequest` (required)

**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`


### GET `/api/generalOptions/api/settings/global`
**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`


### PUT `/api/generalOptions/api/settings/global`
**Request body:** `application/json` → `UpdateAppBusinessSettingsRequest` (required)

**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`


### GET `/api/settings/agency/{agencyId}`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`


### PUT `/api/settings/agency/{agencyId}`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateAppBusinessSettingsRequest` (required)

**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`


### GET `/api/settings/global`
**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`


### PUT `/api/settings/global`
**Request body:** `application/json` → `UpdateAppBusinessSettingsRequest` (required)

**Responses:** 200 → `ApiResponseAppBusinessSettingsResponse`



## generalized-inventory-campaign-controller

### GET `/api/organizations/{organizationId}/generalized-inventory-campaigns`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListCampaignResponse`


### POST `/api/organizations/{organizationId}/generalized-inventory-campaigns`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `PlanCampaignRequest` (required)

**Responses:** 200 → `ApiResponseCampaignResponse`


### POST `/api/organizations/{organizationId}/generalized-inventory-campaigns/{campaignId}/approve`
**Parameters:**
- `campaignId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCampaignResponse`


### POST `/api/organizations/{organizationId}/generalized-inventory-campaigns/{campaignId}/start`
**Parameters:**
- `campaignId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCampaignResponse`


### POST `/api/organizations/{organizationId}/generalized-inventory-campaigns/{campaignId}/submit`
**Parameters:**
- `campaignId` (path, string(uuid), required)

**Request body:** `application/json` → `SubmitCampaignRequest` (required)

**Responses:** 200 → `ApiResponseCampaignResponse`



## guest-checkout-controller

### GET `/api/payments/guest-checkout/{sessionId}`
**Parameters:**
- `sessionId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAchatResponse`


### POST `/api/payments/guest-checkout/{sessionId}/mobile-money`
**Parameters:**
- `sessionId` (path, string(uuid), required)

**Request body:** `application/json` → `PayerRequest` (optional)

**Responses:** 200 → `ApiResponsePaiementResponse`


### GET `/api/payments/guest-checkout/{sessionId}/qr.png`
**Parameters:**
- `sessionId` (path, string(uuid), required)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `string(byte)`


### POST `/api/payments/guest-checkout/{sessionId}/refresh`
**Parameters:**
- `sessionId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseIssueResponse`



## internal-counterparty-controller

### POST `/api/internal-counterparties/resolve`
**Request body:** `application/json` → `ResolveInternalCounterpartyRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`



## inventory-controller

### GET `/api/inventory/movements`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `productId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListStockMovementResponse`


### POST `/api/inventory/movements`
**Request body:** `application/json` → `RecordStockMovementRequest` (required)

**Responses:** 200 → `ApiResponseStockMovementResponse`


### GET `/api/inventory/movements/balance`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `productId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseStockBalanceResponse`


### GET `/api/inventory/movements/{movementId}`
**Parameters:**
- `movementId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseStockMovementResponse`


### POST `/api/inventory/movements/{movementId}/validate`
**Parameters:**
- `movementId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseStockMovementResponse`



## inventory-session-controller

### GET `/api/inventories`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListInventorySessionResponse`


### POST `/api/inventories`
**Request body:** `application/json` → `CreateInventorySessionRequest` (required)

**Responses:** 200 → `ApiResponseInventorySessionResponse`


### POST `/api/inventories/{inventoryId}/validate`
**Parameters:**
- `inventoryId` (path, string(uuid), required)

**Request body:** `application/json` → `ValidateInventorySessionRequest` (optional)

**Responses:** 200 → `ApiResponseInventorySessionResponse`


### GET `/api/inventory/sessions`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListInventorySessionResponse`


### POST `/api/inventory/sessions`
**Request body:** `application/json` → `CreateInventorySessionRequest` (required)

**Responses:** 200 → `ApiResponseInventorySessionResponse`


### POST `/api/inventory/sessions/{inventoryId}/validate`
**Parameters:**
- `inventoryId` (path, string(uuid), required)

**Request body:** `application/json` → `ValidateInventorySessionRequest` (optional)

**Responses:** 200 → `ApiResponseInventorySessionResponse`



## invitation-activation-page-controller

### GET `/auth/activate-invitation`
**Parameters:**
- `token` (query, string, optional)

**Responses:** 200 → `string`


### POST `/auth/activate-invitation`
**Request body:** `application/x-www-form-urlencoded` → `object` (optional)

**Responses:** 200 → `string`



## jwk-set-controller

### GET `/.well-known/jwks.json`
**Responses:** 200 → `object`



## kyc-verification-controller

### POST `/api/kyc/verify`
**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `DocumentAnalysisResponse`



## leave-controller

### GET `/api/v1/hrm/leaves`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListLeaveResponse`


### POST `/api/v1/hrm/leaves`
**Request body:** `application/json` → `SubmitLeaveRequest` (required)

**Responses:** 200 → `ApiResponseLeaveResponse`


### POST `/api/v1/hrm/leaves/accrual/run`
**Responses:** 200 → `ApiResponseInteger`


### GET `/api/v1/hrm/leaves/employee/{employeeId}`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListLeaveResponse`


### GET `/api/v1/hrm/leaves/pending`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListLeaveResponse`


### GET `/api/v1/hrm/leaves/{leaveRequestId}`
**Parameters:**
- `leaveRequestId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseLeaveResponse`


### PUT `/api/v1/hrm/leaves/{leaveRequestId}/approve`
**Parameters:**
- `leaveRequestId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseLeaveResponse`


### PUT `/api/v1/hrm/leaves/{leaveRequestId}/cancel`
**Parameters:**
- `leaveRequestId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseLeaveResponse`


### PUT `/api/v1/hrm/leaves/{leaveRequestId}/reject`
**Parameters:**
- `leaveRequestId` (path, string(uuid), required)

**Request body:** `application/json` → `RejectLeaveRequest` (required)

**Responses:** 200 → `ApiResponseLeaveResponse`



## lecteur-controlleur

### DELETE `/api/v1/newsletter/lecteurs/{userId}/categories`
**Parameters:**
- `userId` (path, string(uuid), required)

**Responses:** 200 → `LecteurResponse`


### PUT `/api/v1/newsletter/lecteurs/{userId}/categories`
**Parameters:**
- `userId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateCategoriesRequest` (required)

**Responses:** 200 → `LecteurResponse`


### GET `/api/v1/newsletter/lecteurs/{userId}/preferences`
**Parameters:**
- `userId` (path, string(uuid), required)

**Responses:** 200 → `LecteurResponse`


### POST `/api/v1/newsletter/lecteurs/{userId}/subscribe`
**Parameters:**
- `userId` (path, string(uuid), required)

**Request body:** `application/json` → `SubscribeRequest` (required)

**Responses:** 200 → `LecteurResponse`


### POST `/api/v1/newsletter/lecteurs/{userId}/unsubscribe/{newsletterId}`
**Parameters:**
- `userId` (path, string(uuid), required)
- `newsletterId` (path, string(uuid), required)

**Responses:** 204



## ledger-controller

### GET `/api/accounting/ledgers`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `type` (query, string, optional)

**Responses:** 200 → `ApiResponseListLedgerResponse`


### POST `/api/accounting/ledgers`
**Request body:** `application/json` → `CreateLedgerRequest` (required)

**Responses:** 200 → `ApiResponseLedgerResponse`


### GET `/api/accounting/ledgers/{ledgerId}`
**Parameters:**
- `ledgerId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseLedgerResponse`



## legacy-banking-catalog-controller

### GET `/api/audit-logs`
**Responses:** 200 → `AuditLogView[]`


### GET `/api/audit-logs/actions`
**Responses:** 200 → `string[]`


### GET `/api/audit-logs/count`
**Responses:** 200 → `integer(int64)`


### GET `/api/audit-logs/entity/{entityId}`
**Parameters:**
- `entityId` (path, string(uuid), required)

**Responses:** 200 → `AuditLogView[]`


### GET `/api/audit-logs/modules`
**Responses:** 200 → `string[]`


### GET `/api/audit-logs/today`
**Responses:** 200 → `AuditLogView[]`


### GET `/api/audit-logs/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `AuditLogView`


### GET `/api/banks`
**Responses:** 200 → `BankView[]`


### POST `/api/banks`
**Request body:** `application/json` → `CreateBankRequest` (required)

**Responses:** 200 → `BankView`


### GET `/api/banks/code/{code}`
**Parameters:**
- `code` (path, string, required)

**Responses:** 200 → `BankView`


### DELETE `/api/banks/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/banks/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `BankView`


### PUT `/api/banks/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateBankRequest` (required)

**Responses:** 200 → `BankView`


### POST `/api/statement-lines`
**Request body:** `application/json` → `CreateStatementLineRequest` (required)

**Responses:** 200 → `StatementLineView`


### GET `/api/statement-lines/statement/{statementId}`
**Parameters:**
- `statementId` (path, string(uuid), required)

**Responses:** 200 → `StatementLineView[]`


### POST `/api/statement-lines/statement/{statementId}/batch`
**Parameters:**
- `statementId` (path, string(uuid), required)

**Request body:** `application/json` → `BatchStatementLinesRequest` (required)

**Responses:** 200 → `StatementLineView[]`


### GET `/api/statement-lines/statement/{statementId}/matched`
**Parameters:**
- `statementId` (path, string(uuid), required)

**Responses:** 200 → `StatementLineView[]`


### GET `/api/statement-lines/statement/{statementId}/unmatched`
**Parameters:**
- `statementId` (path, string(uuid), required)

**Responses:** 200 → `StatementLineView[]`


### DELETE `/api/statement-lines/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/statement-lines/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `StatementLineView`


### POST `/api/statement-lines/{id}/ignore`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `StatementLineView`


### POST `/api/statement-lines/{id}/reset`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `StatementLineView`


### GET `/api/transaction-types`
**Responses:** 200 → `TransactionTypeView[]`


### POST `/api/transaction-types`
**Request body:** `application/json` → `CreateTransactionTypeRequest` (required)

**Responses:** 200 → `TransactionTypeView`


### GET `/api/transaction-types/category/{category}`
**Parameters:**
- `category` (path, string, required)

**Responses:** 200 → `TransactionTypeView[]`


### DELETE `/api/transaction-types/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/transaction-types/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `TransactionTypeView`


### PUT `/api/transaction-types/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateTransactionTypeRequest` (required)

**Responses:** 200 → `TransactionTypeView`



## legacy-banking-controller

### GET `/api/banking/accounts`
**Parameters:**
- `organizationId` (query, string(uuid), optional)
- `agencyId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListBankAccountResponse`


### POST `/api/banking/accounts`
**Request body:** `application/json` → `RegisterBankAccountRequest` (required)

**Responses:** 200 → `ApiResponseBankAccountResponse`


### GET `/api/banking/accounts/{bankAccountId}`
**Parameters:**
- `bankAccountId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBankAccountResponse`


### GET `/api/banking/accounts/{bankAccountId}/transactions`
**Parameters:**
- `bankAccountId` (path, string(uuid), required)
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListBankTransactionResponse`


### POST `/api/banking/transactions`
**Request body:** `application/json` → `RegisterBankTransactionRequest` (required)

**Responses:** 200 → `ApiResponseBankTransactionResponse`



## legacy-check-controller

### GET `/api/banking/checks`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `status` (query, string, optional)
- `bankAccountId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListCheckPaymentResponse`


### POST `/api/banking/checks`
**Request body:** `application/json` → `RegisterCheckPaymentRequest` (required)

**Responses:** 200 → `ApiResponseCheckPaymentResponse`


### POST `/api/banking/checks/{checkPaymentId}/deposit`
**Parameters:**
- `checkPaymentId` (path, string(uuid), required)
- `accountId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseCheckPaymentResponse`



## legacy-point-of-interest-controller

### GET `/api/pois`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListPointOfInterestResponse`


### POST `/api/pois`
**Request body:** `application/json` → `CreatePointOfInterestRequest` (required)

**Responses:** 200 → `ApiResponsePointOfInterestResponse`


### DELETE `/api/pois/link`
**Parameters:**
- `agencyId` (query, string(uuid), required)
- `poiId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/pois/link`
**Request body:** `application/json` → `LinkPointOfInterestRequest` (required)

**Responses:** 200 → `ApiResponseVoid`



## legal-document-controller

### GET `/api/settings/legal-documents`
**Responses:** 200 → `ApiResponseListLegalDocumentResponse`


### GET `/api/settings/legal-documents/{slug}`
**Parameters:**
- `slug` (path, string, required)

**Responses:** 200 → `ApiResponseLegalDocumentResponse`


### PUT `/api/settings/legal-documents/{slug}`
**Parameters:**
- `slug` (path, string, required)

**Request body:** `application/json` → `UpsertLegalDocumentRequest` (required)

**Responses:** 200 → `ApiResponseLegalDocumentResponse`



## loan-advance-controller

### GET `/api/v1/hrm/loan-advances`
**Responses:** 200 → `ApiResponseListLoanAdvanceResponse`


### POST `/api/v1/hrm/loan-advances`
**Request body:** `application/json` → `RequestLoanAdvanceRequest` (required)

**Responses:** 200 → `ApiResponseLoanAdvanceResponse`


### GET `/api/v1/hrm/loan-advances/employee/{employeeId}`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListLoanAdvanceResponse`


### GET `/api/v1/hrm/loan-advances/mine`
**Responses:** 200 → `ApiResponseListLoanAdvanceResponse`


### POST `/api/v1/hrm/loan-advances/mine`
**Request body:** `application/json` → `MyLoanRequest` (required)

**Responses:** 200 → `ApiResponseLoanAdvanceResponse`


### GET `/api/v1/hrm/loan-advances/mine/{loanAdvanceId}/repayments`
**Parameters:**
- `loanAdvanceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListLoanRepaymentResponse`


### GET `/api/v1/hrm/loan-advances/{loanAdvanceId}`
**Parameters:**
- `loanAdvanceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseLoanAdvanceResponse`


### PUT `/api/v1/hrm/loan-advances/{loanAdvanceId}/approve`
**Parameters:**
- `loanAdvanceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseLoanAdvanceResponse`


### PUT `/api/v1/hrm/loan-advances/{loanAdvanceId}/reject`
**Parameters:**
- `loanAdvanceId` (path, string(uuid), required)

**Request body:** `application/json` → `RejectLoanRequest` (required)

**Responses:** 200 → `ApiResponseLoanAdvanceResponse`


### GET `/api/v1/hrm/loan-advances/{loanAdvanceId}/repayments`
**Parameters:**
- `loanAdvanceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListLoanRepaymentResponse`



## lookup-table-admin-controller

### GET `/api/v1/payroll/lookup-tables`
**Parameters:**
- `countryCode` (query, string, required)

**Responses:** 200 → `ApiResponseListLookupTableResponse`


### POST `/api/v1/payroll/lookup-tables`
**Request body:** `application/json` → `CreateLookupTableRequest` (required)

**Responses:** 200 → `ApiResponseLookupTableResponse`


### DELETE `/api/v1/payroll/lookup-tables/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseLookupTableResponse`


### GET `/api/v1/payroll/lookup-tables/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseLookupTableResponse`


### PUT `/api/v1/payroll/lookup-tables/{id}/activate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseLookupTableResponse`



## manufacturing-bom-controller

### GET `/api/manufacturing/boms`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListBomResponse`


### POST `/api/manufacturing/boms`
**Request body:** `application/json` → `CreateBomRequest` (required)

**Responses:** 200 → `ApiResponseBomResponse`


### GET `/api/manufacturing/boms/discarded`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListBomResponse`


### GET `/api/manufacturing/boms/{bomId}`
**Parameters:**
- `bomId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBomResponse`


### PUT `/api/manufacturing/boms/{bomId}`
**Parameters:**
- `bomId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateBomRequest` (required)

**Responses:** 200 → `ApiResponseBomResponse`


### POST `/api/manufacturing/boms/{bomId}/derive`
**Parameters:**
- `bomId` (path, string(uuid), required)

**Request body:** `application/json` → `DeriveBomRequest` (required)

**Responses:** 200 → `ApiResponseBomResponse`


### POST `/api/manufacturing/boms/{bomId}/publish`
**Parameters:**
- `bomId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBomResponse`


### GET `/api/manufacturing/boms/{bomId}/versions`
**Parameters:**
- `bomId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListBomResponse`



## manufacturing-configuration-controller

### GET `/api/manufacturing/configuration/{type}`
**Parameters:**
- `type` (path, string, required)
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListItemResponse`


### POST `/api/manufacturing/configuration/{type}`
**Parameters:**
- `type` (path, string, required)

**Request body:** `application/json` → `ItemRequest` (required)

**Responses:** 200 → `ApiResponseItemResponse`


### DELETE `/api/manufacturing/configuration/{type}/{id}`
**Parameters:**
- `type` (path, string, required)
- `id` (path, string(uuid), required)
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PUT `/api/manufacturing/configuration/{type}/{id}`
**Parameters:**
- `type` (path, string, required)
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `ItemRequest` (required)

**Responses:** 200 → `ApiResponseItemResponse`



## manufacturing-production-order-controller

### GET `/api/manufacturing/production-orders`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseObject`


### POST `/api/manufacturing/production-orders`
**Request body:** `application/json` → `CreateProductionOrderRequest` (required)

**Responses:** 200 → `ApiResponseProductionOrderResponse`


### GET `/api/manufacturing/production-orders/capacity`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `bomId` (query, string(uuid), required)
- `from` (query, string(date-time), optional)
- `until` (query, string(date-time), optional)

**Responses:** 200 → `ApiResponseProductionCapacity`


### GET `/api/manufacturing/production-orders/capacity/all`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `from` (query, string(date-time), optional)
- `until` (query, string(date-time), optional)

**Responses:** 200 → `ApiResponseListProductionCapacity`


### GET `/api/manufacturing/production-orders/feasibility`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `bomId` (query, string(uuid), required)
- `quantity` (query, number, required)

**Responses:** 200 → `ApiResponseProductionFeasibility`


### GET `/api/manufacturing/production-orders/production-mix`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `strategy` (query, string, optional)
- `valuation` (query, string, optional)

**Responses:** 200 → `ApiResponseProductionMix`


### POST `/api/manufacturing/production-orders/program`
**Request body:** `application/json` → `ProductionProgramRequest` (required)

**Responses:** 200 → `ApiResponseProductionProgram`


### POST `/api/manufacturing/production-orders/{orderId}/cancel`
**Parameters:**
- `orderId` (path, string(uuid), required)
- `disposition` (query, string, optional)

**Responses:** 200 → `ApiResponseProductionOrderResponse`


### POST `/api/manufacturing/production-orders/{orderId}/complete`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Request body:** `application/json` → `CompleteProductionOrderRequest` (required)

**Responses:** 200 → `ApiResponseProductionOrderResponse`


### GET `/api/manufacturing/production-orders/{orderId}/expected-outputs`
**Parameters:**
- `orderId` (path, string(uuid), required)
- `quantity` (query, number, required)

**Responses:** 200 → `ApiResponseListExpectedOutput`


### POST `/api/manufacturing/production-orders/{orderId}/move-to-active-version`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseProductionOrderResponse`


### GET `/api/manufacturing/production-orders/{orderId}/output-lots`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListProductionOutputLotResponse`


### POST `/api/manufacturing/production-orders/{orderId}/output-lots/{lotId}/quality`
**Parameters:**
- `orderId` (path, string(uuid), required)
- `lotId` (path, string(uuid), required)

**Request body:** `application/json` → `AssessOutputQualityRequest` (required)

**Responses:** 200 → `ApiResponseProductionOutputLotResponse`


### POST `/api/manufacturing/production-orders/{orderId}/pause`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseProductionOrderResponse`


### POST `/api/manufacturing/production-orders/{orderId}/release`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Request body:** `application/json` → `ReleaseProductionOrderRequest` (optional)

**Responses:** 200 → `ApiResponseProductionOrderResponse`


### POST `/api/manufacturing/production-orders/{orderId}/resume`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseProductionOrderResponse`



## manufacturing-resource-controller

### GET `/api/product-core/manufacturing-resources/work-centers`
**Parameters:**
- `siteId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListWorkCenterView`


### POST `/api/product-core/manufacturing-resources/work-centers`
**Request body:** `application/json` → `WorkCenterRequest` (required)

**Responses:** 200 → `ApiResponseWorkCenterView`



## material-conversion-controller

### POST `/api/material-stock/conversions/to-finished`
**Request body:** `application/json` → `ConvertMaterialRequest` (required)

**Responses:** 200 → `ApiResponseObject`


### POST `/api/material-stock/conversions/to-raw`
**Request body:** `application/json` → `ConvertMaterialRequest` (required)

**Responses:** 200 → `ApiResponseObject`



## material-movement-correction-controller

### GET `/api/material-stock/movements/{movementId}/corrections`
**Parameters:**
- `movementId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListCorrectionResponse`


### POST `/api/material-stock/movements/{movementId}/corrections`
**Parameters:**
- `movementId` (path, string(uuid), required)

**Request body:** `application/json` → `CorrectMovementRequest` (required)

**Responses:** 200 → `ApiResponseCorrectionResponse`



## material-product-location-controller

### GET `/api/material-stock/locations`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListMaterialProductLocationResponse`


### PUT `/api/material-stock/locations`
**Request body:** `application/json` → `MaterialSetProductLocationRequest` (required)

**Responses:** 200 → `ApiResponseMaterialProductLocationResponse`



## material-request-controller

### GET `/api/spare/material-requests`
**Parameters:**
- `agencyId` (query, string(uuid), optional)
- `departmentId` (query, string(uuid), optional)
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListMaterialRequestResponse`


### POST `/api/spare/material-requests`
**Request body:** `application/json` → `CreateMaterialRequestRequest` (required)

**Responses:** 200 → `ApiResponseMaterialRequestResponse`


### POST `/api/spare/material-requests/{id}/approve`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMaterialRequestResponse`


### POST `/api/spare/material-requests/{id}/close`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CloseMaterialRequestRequest` (optional)

**Responses:** 200 → `ApiResponseMaterialRequestResponse`


### POST `/api/spare/material-requests/{id}/issue`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `MaterialActionRequest` (required)

**Responses:** 200 → `ApiResponseMaterialRequestResponse`


### POST `/api/spare/material-requests/{id}/reject`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RejectMaterialRequestRequest` (optional)

**Responses:** 200 → `ApiResponseMaterialRequestResponse`


### POST `/api/spare/material-requests/{id}/return`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `MaterialActionRequest` (required)

**Responses:** 200 → `ApiResponseMaterialRequestResponse`



## material-stock-ledger-controller

### GET `/api/material-stock/balances`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `productId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseMaterialStockBalanceResponse`


### GET `/api/material-stock/balances/agency`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListMaterialStockBalanceResponse`


### GET `/api/material-stock/movements`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `productId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListMaterialStockMovementResponse`


### POST `/api/material-stock/movements`
**Request body:** `application/json` → `RecordMovementRequest` (required)

**Responses:** 200 → `ApiResponseMaterialStockMovementResponse`


### GET `/api/material-stock/movements/agency`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseObject`



## material-stock-lot-controller

### GET `/api/material-stock/lots`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `productId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListLotStockResponse`


### PUT `/api/material-stock/lots/placements`
**Request body:** `application/json` → `PlaceLotRequest` (required)

**Responses:** 200 → `ApiResponseListLotStockResponse`


### GET `/api/material-stock/lots/trace`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `referenceType` (query, string, required)
- `referenceId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListLotMovementResponse`


### GET `/api/material-stock/lots/{lotId}`
**Parameters:**
- `lotId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseLotHistoryResponse`


### PUT `/api/material-stock/lots/{lotId}/quality`
**Parameters:**
- `lotId` (path, string(uuid), required)

**Request body:** `application/json` → `LotQualityRequest` (required)

**Responses:** 200 → `ApiResponseLotResponse`



## material-stock-reservation-controller

### POST `/api/material-stock/reservations`
**Request body:** `application/json` → `ReserveStockRequest` (required)

**Responses:** 200 → `ApiResponseMaterialStockReservationResponse`


### POST `/api/material-stock/reservations/{reservationId}/release`
**Parameters:**
- `reservationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMaterialStockReservationResponse`



## material-stock-sales-controller

### POST `/api/material-stock/issues`
**Request body:** `application/json` → `IssueToCustomerRequest` (required)

**Responses:** 200 → `ApiResponseMaterialStockMovementResponse`



## material-stock-supply-controller

### POST `/api/material-stock/receipts`
**Request body:** `application/json` → `ReceiveFromSupplierRequest` (required)

**Responses:** 200 → `ApiResponseMaterialStockMovementResponse`



## material-stock-transfer-controller

### GET `/api/material-stock/transfers`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListMaterialStockTransferResponse`


### POST `/api/material-stock/transfers`
**Request body:** `application/json` → `RequestTransferRequest` (required)

**Responses:** 200 → `ApiResponseMaterialStockTransferResponse`


### POST `/api/material-stock/transfers/{transferId}/amend`
**Parameters:**
- `transferId` (path, string(uuid), required)

**Request body:** `application/json` → `AmendTransferRequest` (required)

**Responses:** 200 → `ApiResponseMaterialStockTransferResponse`


### POST `/api/material-stock/transfers/{transferId}/cancel`
**Parameters:**
- `transferId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMaterialStockTransferResponse`


### POST `/api/material-stock/transfers/{transferId}/receive`
**Parameters:**
- `transferId` (path, string(uuid), required)

**Request body:** `application/json` → `ReceiveTransferRequest` (optional)

**Responses:** 200 → `ApiResponseMaterialStockTransferResponse`


### POST `/api/material-stock/transfers/{transferId}/ship`
**Parameters:**
- `transferId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMaterialStockTransferResponse`



## material-stock-transformation-controller

### GET `/api/material-stock/transformations`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListMaterialStockTransformationResponse`


### POST `/api/material-stock/transformations`
**Request body:** `application/json` → `TransformStockRequest` (required)

**Responses:** 200 → `ApiResponseMaterialStockTransformationResponse`



## material-transfer-correction-controller

### GET `/api/material-stock/transfers/{transferId}/corrections`
**Parameters:**
- `transferId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListCorrectionResponse`


### POST `/api/material-stock/transfers/{transferId}/corrections`
**Parameters:**
- `transferId` (path, string(uuid), required)

**Request body:** `application/json` → `CorrectTransferRequest` (required)

**Responses:** 200 → `ApiResponseCorrectionResponse`



## media-controller

### GET `/api/public/education/media/{ressourceId}`
Servir une image de contenu (public)

**Parameters:**
- `ressourceId` (path, string(uuid), required)

**Responses:** 200 → `string(binary)`


### GET `/api/public/newsletter/media/{tenantId}/{fileId}`
Servir une image / un fichier de contenu de newsletter (public)

**Parameters:**
- `tenantId` (path, string(uuid), required)
- `fileId` (path, string(uuid), required)

**Responses:** 200 → `string(binary)`


### POST `/api/v1/education/media`
Téléverser une image à insérer dans le corps d'un contenu

**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `EditorMediaResponse`


### POST `/api/v1/newsletter/media`
Téléverser une image ou un fichier à inclure dans un contenu de newsletter

**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `MediaResponse`



## medical-controller

### GET `/api/v1/hrm/medical/activity-report`
**Parameters:**
- `year` (query, integer(int32), required)

**Responses:** 200 → `string(byte)`


### GET `/api/v1/hrm/medical/certificates`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListMedicalCertificateResponse`


### POST `/api/v1/hrm/medical/certificates`
**Request body:** `application/json` → `CreateMedicalCertificateRequest` (required)

**Responses:** 200 → `ApiResponseMedicalCertificateResponse`


### GET `/api/v1/hrm/medical/certificates/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMedicalCertificateResponse`


### GET `/api/v1/hrm/medical/convocations`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListMedicalConvocationResponse`


### POST `/api/v1/hrm/medical/convocations`
**Request body:** `application/json` → `CreateMedicalConvocationRequest` (required)

**Responses:** 200 → `ApiResponseMedicalConvocationResponse`


### POST `/api/v1/hrm/medical/convocations/{id}/cancel`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMedicalConvocationResponse`


### POST `/api/v1/hrm/medical/convocations/{id}/honor`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMedicalConvocationResponse`


### GET `/api/v1/hrm/medical/employees/{employeeId}/certificates`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListMedicalCertificateResponse`


### GET `/api/v1/hrm/medical/employees/{employeeId}/visits`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListMedicalVisitResponse`


### GET `/api/v1/hrm/medical/fitness`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListMedicalFitnessResponse`


### GET `/api/v1/hrm/medical/visits`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListMedicalVisitResponse`


### POST `/api/v1/hrm/medical/visits`
**Request body:** `application/json` → `CreateMedicalVisitRequest` (required)

**Responses:** 200 → `ApiResponseMedicalVisitResponse`


### GET `/api/v1/hrm/medical/visits/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMedicalVisitResponse`


### GET `/api/v1/hrm/medical/visits/{id}/fitness-certificate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `string(byte)`



## medical-self-service-controller

### POST `/api/v1/hrm/medical/me/certificates`
**Request body:** `application/json` → `SubmitMyCertificateRequest` (required)

**Responses:** 200 → `ApiResponseMedicalCertificateResponse`



## mfa-totp-controller

### DELETE `/api/auth/mfa/totp`
**Request body:** `application/json` → `TotpCodeRequest` (required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/auth/mfa/totp`
**Responses:** 200 → `ApiResponseTotpStatusResponse`


### POST `/api/auth/mfa/totp/confirm`
**Request body:** `application/json` → `TotpCodeRequest` (required)

**Responses:** 200 → `ApiResponseRecoveryCodesResponse`


### POST `/api/auth/mfa/totp/recovery-codes`
**Request body:** `application/json` → `TotpCodeRequest` (required)

**Responses:** 200 → `ApiResponseRecoveryCodesResponse`


### POST `/api/auth/mfa/totp/setup`
**Request body:** `application/json` → `TotpSetupRequest` (optional)

**Responses:** 200 → `ApiResponseTotpEnrollmentResponse`



## mission-order-controller

### GET `/api/v1/hrm/mission-orders`
**Parameters:**
- `employeeId` (query, string(uuid), optional)
- `organizationId` (query, string(uuid), optional)
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListMissionOrderResponse`


### POST `/api/v1/hrm/mission-orders`
**Request body:** `application/json` → `CreateMissionOrderRequest` (required)

**Responses:** 200 → `ApiResponseMissionOrderResponse`


### GET `/api/v1/hrm/mission-orders/declined`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListMissionOrderResponse`


### GET `/api/v1/hrm/mission-orders/pending-acceptance`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListMissionOrderResponse`


### GET `/api/v1/hrm/mission-orders/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMissionOrderResponse`


### PUT `/api/v1/hrm/mission-orders/{id}/accept`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMissionOrderResponse`


### POST `/api/v1/hrm/mission-orders/{id}/amend`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `AmendMissionOrderRequest` (required)

**Responses:** 200 → `ApiResponseMissionOrderResponse`


### PUT `/api/v1/hrm/mission-orders/{id}/cancel`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMissionOrderResponse`


### PUT `/api/v1/hrm/mission-orders/{id}/complete`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMissionOrderResponse`


### PUT `/api/v1/hrm/mission-orders/{id}/decline`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `DeclineMissionOrderRequest` (required)

**Responses:** 200 → `ApiResponseMissionOrderResponse`


### PUT `/api/v1/hrm/mission-orders/{id}/issue`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMissionOrderResponse`


### PUT `/api/v1/hrm/mission-orders/{id}/start`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMissionOrderResponse`



## newsletter-abonnement-controller

### GET `/api/v1/newsletter/abonnements/categories`
**Responses:** 200 → `CategorieResponse[]`


### DELETE `/api/v1/newsletter/abonnements/categories/{categorieId}`
**Parameters:**
- `categorieId` (path, string(uuid), required)

**Responses:** 204


### POST `/api/v1/newsletter/abonnements/categories/{categorieId}`
**Parameters:**
- `categorieId` (path, string(uuid), required)

**Request body:** `application/json` → `SubscribeRequest` (required)

**Responses:** 204



## newsletter-categorie-controller

### GET `/api/v1/newsletter/categorie`
**Responses:** 200 → `CategorieResponse[]`


### POST `/api/v1/newsletter/categorie`
**Request body:** `application/json` → `CategorieRequest` (required)

**Responses:** 201 → `CategorieResponse`


### GET `/api/v1/newsletter/categorie/nom/{nom}`
**Parameters:**
- `nom` (path, string, required)

**Responses:** 200 → `CategorieResponse`


### DELETE `/api/v1/newsletter/categorie/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 204


### GET `/api/v1/newsletter/categorie/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `CategorieResponse`


### PUT `/api/v1/newsletter/categorie/{id}`
**Parameters:**
- `id` (path, string(uuid), required)
- `description` (query, string, required)

**Responses:** 200 → `CategorieResponse`



## newsletter-content-controller

### GET `/api/v1/newsletter/contents`
**Parameters:**
- `statut` (query, string, optional)

**Responses:** 200 → `NewsletterContentResponse[]`


### GET `/api/v1/newsletter/contents/mine`
**Responses:** 200 → `NewsletterContentResponse[]`


### DELETE `/api/v1/newsletter/contents/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 204


### GET `/api/v1/newsletter/contents/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `NewsletterContentResponse`


### PUT `/api/v1/newsletter/contents/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `NewsletterContentUpdateRequest` (required)

**Responses:** 200 → `NewsletterContentResponse`


### GET `/api/v1/newsletter/contents/{id}/cover`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `DataBuffer[]`


### POST `/api/v1/newsletter/contents/{id}/cover`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `NewsletterContentResponse`


### GET `/api/v1/newsletter/contents/{id}/open-rate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `OpenRateResponse`


### POST `/api/v1/newsletter/contents/{id}/publish`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `NewsletterContentResponse`


### POST `/api/v1/newsletter/contents/{id}/reject`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `NewsletterContentResponse`


### POST `/api/v1/newsletter/contents/{id}/submit`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `NewsletterContentResponse`


### GET `/api/v1/newsletter/newsletters/{newsletterId}/contents`
**Parameters:**
- `newsletterId` (path, string(uuid), required)

**Responses:** 200 → `NewsletterContentResponse[]`


### POST `/api/v1/newsletter/newsletters/{newsletterId}/contents`
**Parameters:**
- `newsletterId` (path, string(uuid), required)

**Request body:** `application/json` → `NewsletterContentCreateRequest` (required)

**Responses:** 201 → `NewsletterContentResponse`


### GET `/api/v1/newsletter/newsletters/{newsletterId}/contents/count`
**Parameters:**
- `newsletterId` (path, string(uuid), required)

**Responses:** 200 → `NewsletterContentCountResponse`



## newsletter-entity-controller

### GET `/api/v1/newsletter/admin/newsletters`
**Parameters:**
- `status` (query, string, optional)
- `scope` (query, string, optional)

**Responses:** 200 → `NewsletterResponse[]`


### DELETE `/api/v1/newsletter/admin/newsletters/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 204


### POST `/api/v1/newsletter/admin/newsletters/{id}/approve`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `NewsletterResponse`


### POST `/api/v1/newsletter/admin/newsletters/{id}/reject`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `NewsletterResponse`


### GET `/api/v1/newsletter/admin/newsletters/{id}/subscribers`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `string[]`


### POST `/api/v1/newsletter/newsletters`
**Request body:** `application/json` → `NewsletterCreateRequest` (required)

**Responses:** 201 → `NewsletterResponse`


### GET `/api/v1/newsletter/newsletters/mine`
**Parameters:**
- `scope` (query, string, optional)

**Responses:** 200 → `NewsletterResponse[]`


### DELETE `/api/v1/newsletter/newsletters/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 204


### GET `/api/v1/newsletter/newsletters/{id}`
**Parameters:**
- `id` (path, string(uuid), required)
- `scope` (query, string, optional)

**Responses:** 200 → `NewsletterResponse`


### PUT `/api/v1/newsletter/newsletters/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `NewsletterCreateRequest` (required)

**Responses:** 200 → `NewsletterResponse`


### GET `/api/v1/newsletter/newsletters/{id}/subscribers`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `string[]`


### GET `/api/v1/newsletter/newsletters/{newsletterId}/open-rate`
**Parameters:**
- `newsletterId` (path, string(uuid), required)

**Responses:** 200 → `OpenRateResponse`



## newsletter-subscription-controller

### POST `/api/v1/newsletter/newsletters/subscribe/{token}`
**Parameters:**
- `token` (path, string(uuid), required)

**Request body:** `application/json` → `SubscribeRequest` (required)

**Responses:** 204


### GET `/api/v1/newsletter/newsletters/subscriptions`
**Responses:** 200 → `NewsletterResponse[]`


### DELETE `/api/v1/newsletter/newsletters/{newsletterId}/subscribe`
**Parameters:**
- `newsletterId` (path, string(uuid), required)

**Responses:** 204


### POST `/api/v1/newsletter/newsletters/{newsletterId}/subscribe`
**Parameters:**
- `newsletterId` (path, string(uuid), required)

**Request body:** `application/json` → `SubscribeRequest` (required)

**Responses:** 204



## notification-controller

### GET `/api/notifications/deliveries`
**Responses:** 200 → `NotificationDelivery[]`; 400 → `object`


### POST `/api/notifications/deliveries`
**Request body:** `application/json` → `SendNotificationRequest` (required)

**Responses:** 200 → `NotificationDelivery`; 400 → `object`


### GET `/api/notifications/inbox`
**Parameters:**
- `application` (query, string, optional)

**Responses:** 200 → `NotificationDelivery[]`; 400 → `object`


### POST `/api/notifications/inbox/{deliveryId}/read`
**Parameters:**
- `deliveryId` (path, string(uuid), required)

**Responses:** 200 → `NotificationDelivery`; 400 → `object`


### POST `/api/notifications/platform-deliveries`
**Request body:** `application/json` → `SendNotificationRequest` (required)

**Responses:** 200 → `NotificationDelivery`; 400 → `object`


### POST `/api/notifications/preferences`
**Request body:** `application/json` → `SavePreferenceRequest` (required)

**Responses:** 200 → `NotificationPreference`; 400 → `object`


### GET `/api/notifications/preferences/me`
**Parameters:**
- `application` (query, string, optional)

**Responses:** 200 → `NotificationPreference[]`; 400 → `object`


### GET `/api/notifications/preferences/users/{userId}`
**Parameters:**
- `userId` (path, string(uuid), required)
- `application` (query, string, optional)

**Responses:** 200 → `NotificationPreference[]`; 400 → `object`


### GET `/api/notifications/providers`
**Responses:** 200 → `NotificationProvider[]`; 400 → `object`


### POST `/api/notifications/providers`
**Request body:** `application/json` → `SaveProviderRequest` (required)

**Responses:** 200 → `NotificationProvider`; 400 → `object`


### GET `/api/notifications/reminders`
**Responses:** 200 → `NotificationReminder[]`; 400 → `object`


### POST `/api/notifications/reminders`
**Request body:** `application/json` → `SaveReminderRequest` (required)

**Responses:** 200 → `NotificationReminder`; 400 → `object`


### GET `/api/notifications/templates`
**Responses:** 200 → `NotificationTemplate[]`; 400 → `object`


### POST `/api/notifications/templates`
**Request body:** `application/json` → `SaveTemplateRequest` (required)

**Responses:** 200 → `NotificationTemplate`; 400 → `object`



## observability-controller

### GET `/api/observability/aggregates/version`
**Parameters:**
- `tenantId` (query, string(uuid), required)
- `aggregateType` (query, string, required)
- `aggregateId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponse`


### GET `/api/observability/outbox/events`
**Parameters:**
- `tenantId` (query, string(uuid), required)
- `status` (query, string, optional)
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponse`


### GET `/api/observability/outbox/summary`
**Parameters:**
- `tenantId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponse`


### GET `/api/observability/projections`
**Parameters:**
- `tenantId` (query, string(uuid), required)
- `domainType` (query, string, optional)
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponse`


### GET `/api/observability/projections/summary`
**Parameters:**
- `tenantId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponse`


### GET `/api/observability/runtime`
**Responses:** 200 → `ApiResponse`



## offering-controller

### POST `/api/product-core/offerings`
**Request body:** `application/json` → `CreateRequest` (required)

**Responses:** 200 → `ApiResponseOfferingView`


### POST `/api/product-core/offerings/delivery-options`
**Request body:** `application/json` → `DeliveryRequest` (required)

**Responses:** 200 → `ApiResponseDeliveryView`


### GET `/api/product-core/offerings/delivery-options/serving`
**Parameters:**
- `longitude` (query, number, required)
- `latitude` (query, number, required)

**Responses:** 200 → `ApiResponseListDeliveryView`


### POST `/api/product-core/offerings/markets`
**Request body:** `application/json` → `MarketRequest` (required)

**Responses:** 200 → `ApiResponseMarketView`


### GET `/api/product-core/offerings/markets/serving`
**Parameters:**
- `longitude` (query, number, required)
- `latitude` (query, number, required)

**Responses:** 200 → `ApiResponseListMarketView`


### POST `/api/product-core/offerings/{id}/enable-sales`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOfferingView`



## opening-hours-controller

### POST `/api/organizations/opening-hours`
**Request body:** `application/json` → `UpsertOpeningHoursRequest` (required)

**Responses:** 200 → `ApiResponseOpeningHoursResponse`


### GET `/api/organizations/opening-hours/{organizationId}/agencies/{agencyId}`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListOpeningHoursResponse`



## operation-template-controller

### GET `/api/accounting/operation-templates`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListOperationTemplateResponse`


### POST `/api/accounting/operation-templates`
**Request body:** `application/json` → `CreateOperationTemplateRequest` (required)

**Responses:** 200 → `ApiResponseOperationTemplateResponse`


### GET `/api/accounting/operation-templates/{templateId}`
**Parameters:**
- `templateId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOperationTemplateResponse`


### POST `/api/accounting/operation-templates/{templateId}/generate`
**Parameters:**
- `templateId` (path, string(uuid), required)

**Request body:** `application/json` → `GenerateEntryFromTemplateRequest` (required)

**Responses:** 200 → `ApiResponseJournalEntryResponse`



## operational-excellence-controller

### POST `/api/administration/operational-excellence/documents/{documentLinkId}/approve`
**Parameters:**
- `documentLinkId` (path, string(uuid), required)

**Request body:** `application/json` → `ApproveDocumentRequest` (required)

**Responses:** 200 → `ApiResponseDocumentReviewResponse`


### POST `/api/administration/operational-excellence/organizations/{organizationId}/agencies/{agencyId}/commission-site`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `CommissionSiteRequest` (required)

**Responses:** 200 → `ApiResponseAgencyOperationalPilotageView`


### GET `/api/administration/operational-excellence/organizations/{organizationId}/agencies/{agencyId}/pilotage`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseAgencyOperationalPilotageView`


### GET `/api/administration/operational-excellence/organizations/{organizationId}/compliance`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOperationalComplianceOverview`


### POST `/api/administration/operational-excellence/organizations/{organizationId}/inventory-campaigns/prepare`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `PrepareInventoryCampaignRequest` (required)

**Responses:** 200 → `ApiResponseGeneralizedInventoryCampaignResponse`


### GET `/api/administration/operational-excellence/organizations/{organizationId}/pilotage`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOrganizationOperationalPilotageView`


### GET `/api/administration/operational-excellence/organizations/{organizationId}/timeline`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListTimelineEntryView`


### POST `/api/administration/operational-excellence/resources/{resourceId}/commission`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Request body:** `application/json` → `CommissionAssetRequest` (required)

**Responses:** 200 → `ApiResponseAssetProfileResponse`


### POST `/api/administration/operational-excellence/resources/{resourceId}/retire`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Request body:** `application/json` → `RetireAssetRequest` (required)

**Responses:** 200 → `ApiResponseAssetProfileResponse`



## operational-policy-controller

### GET `/api/settings/organizations/{organizationId}/agencies/{agencyId}/operational-policy`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOperationalPolicyResponse`


### PUT `/api/settings/organizations/{organizationId}/agencies/{agencyId}/operational-policy`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `UpsertOperationalPolicyRequest` (required)

**Responses:** 200 → `ApiResponseOperationalPolicyResponse`


### GET `/api/settings/organizations/{organizationId}/operational-policy`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOperationalPolicyResponse`


### PUT `/api/settings/organizations/{organizationId}/operational-policy`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `UpsertOperationalPolicyRequest` (required)

**Responses:** 200 → `ApiResponseOperationalPolicyResponse`



## operational-resource-controller

### POST `/api/product-core/operational-resources`
**Request body:** `application/json` → `CreateRequest` (required)

**Responses:** 200 → `ApiResponseResourceView`


### GET `/api/product-core/operational-resources/near`
**Parameters:**
- `longitude` (query, number, required)
- `latitude` (query, number, required)
- `radiusMeters` (query, number(double), optional)

**Responses:** 200 → `ApiResponseListResourceView`


### PUT `/api/product-core/operational-resources/{id}/capacity-details`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CapacityRequest` (required)

**Responses:** 200 → `ApiResponseObject`


### PUT `/api/product-core/operational-resources/{id}/facility-details`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `FacilityRequest` (required)

**Responses:** 200 → `ApiResponseObject`


### PUT `/api/product-core/operational-resources/{id}/human-details`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `HumanRequest` (required)

**Responses:** 200 → `ApiResponseObject`


### PUT `/api/product-core/operational-resources/{id}/position`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `PositionRequest` (required)

**Responses:** 200 → `ApiResponseResourceView`



## operational-site-governance-controller

### GET `/api/organizations/{organizationId}/agencies/{agencyId}/operational-responsibilities`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)
- `physicalSpaceId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListOperationalResponsibilityResponse`


### POST `/api/organizations/{organizationId}/agencies/{agencyId}/operational-responsibilities`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `AssignOperationalResponsibilityRequest` (required)

**Responses:** 200 → `ApiResponseOperationalResponsibilityResponse`


### GET `/api/organizations/{organizationId}/agencies/{agencyId}/operational-site-profile`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOperationalSiteProfileResponse`


### PUT `/api/organizations/{organizationId}/agencies/{agencyId}/operational-site-profile`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `UpsertOperationalSiteProfileRequest` (required)

**Responses:** 200 → `ApiResponseOperationalSiteProfileResponse`


### GET `/api/organizations/{organizationId}/agencies/{agencyId}/operational-site-readiness`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOperationalSiteReadinessView`



## operational-workspace-controller

### GET `/api/organizations/{organizationId}/agencies/{agencyId}/generalized-inventory`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseGeneralizedInventoryView`


### GET `/api/organizations/{organizationId}/agencies/{agencyId}/operational-site`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOperationalSiteView`


### GET `/api/organizations/{organizationId}/generalized-inventory`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseGeneralizedInventoryView`


### GET `/api/organizations/{organizationId}/service-workspaces/{workspaceCode}`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `workspaceCode` (path, string, required)

**Responses:** 200 → `ApiResponseServiceWorkspaceView`


### GET `/api/warehouses/{warehouseId}/generalized-inventory`
**Parameters:**
- `warehouseId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseGeneralizedInventoryView`


### GET `/api/warehouses/{warehouseId}/operational-site`
**Parameters:**
- `warehouseId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOperationalSiteView`



## org-content-controller

### GET `/api/v1/education/org/content`
Lister les contenus d'éducation de mon organisation active

**Parameters:**
- `type` (query, string, required)

**Responses:** 200 → `array`



## organization-address-book-controller

### GET `/api/agencies/{agencyId}/addresses`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListAddressResponse`


### POST `/api/agencies/{agencyId}/addresses`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `NestedAddressRequest` (required)

**Responses:** 200 → `ApiResponseAddressResponse`


### DELETE `/api/agencies/{agencyId}/addresses/{addressId}`
**Parameters:**
- `agencyId` (path, string(uuid), required)
- `addressId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/agencies/{agencyId}/contacts`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListContactResponse`


### POST `/api/agencies/{agencyId}/contacts`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `NestedContactRequest` (required)

**Responses:** 200 → `ApiResponseContactResponse`


### DELETE `/api/agencies/{agencyId}/contacts/{contactId}`
**Parameters:**
- `agencyId` (path, string(uuid), required)
- `contactId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/organizations/{organizationId}/addresses`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListAddressResponse`


### POST `/api/organizations/{organizationId}/addresses`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `NestedAddressRequest` (required)

**Responses:** 200 → `ApiResponseAddressResponse`


### DELETE `/api/organizations/{organizationId}/addresses/{addressId}`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `addressId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/organizations/{organizationId}/contacts`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListContactResponse`


### POST `/api/organizations/{organizationId}/contacts`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `NestedContactRequest` (required)

**Responses:** 200 → `ApiResponseContactResponse`


### DELETE `/api/organizations/{organizationId}/contacts/{contactId}`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `contactId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`



## organization-application-grant-controller

### GET `/api/application-grants/mine`
**Responses:** 200 → `ApiResponseListGrantView`


### GET `/api/organizations/{organizationId}/application-grants`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListGrantView`


### DELETE `/api/organizations/{organizationId}/application-grants/{clientId}`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `clientId` (path, string, required)

**Responses:** 200 → `ApiResponseVoid`


### PUT `/api/organizations/{organizationId}/application-grants/{clientId}`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `clientId` (path, string, required)

**Request body:** `application/json` → `GrantRequest` (required)

**Responses:** 200 → `ApiResponseGrantView`



## organization-controller

### GET `/api/organizations`
**Responses:** 200 → `ApiResponseListOrganizationResponse`


### POST `/api/organizations`
**Request body:** `application/json` → `CreateOrganizationRequest` (required)

**Responses:** 200 → `ApiResponseOrganizationResponse`


### GET `/api/organizations/my`
**Responses:** 200 → `ApiResponseListOrganizationResponse`


### GET `/api/organizations/search`
**Parameters:**
- `q` (query, string, required)
- `organizationType` (query, string, optional)

**Responses:** 200 → `ApiResponseListOrganizationSearchResponse`


### GET `/api/organizations/{organizationId}`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOrganizationResponse`


### PATCH `/api/organizations/{organizationId}`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateOrganizationRequest` (required)

**Responses:** 200 → `ApiResponseOrganizationResponse`


### POST `/api/organizations/{organizationId}/approve`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `GovernanceActionRequest` (required)

**Responses:** 200 → `ApiResponseOrganizationResponse`


### POST `/api/organizations/{organizationId}/close`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `GovernanceActionRequest` (required)

**Responses:** 200 → `ApiResponseOrganizationResponse`


### POST `/api/organizations/{organizationId}/reject`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `GovernanceActionRequest` (required)

**Responses:** 200 → `ApiResponseOrganizationResponse`


### POST `/api/organizations/{organizationId}/reopen`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `GovernanceActionRequest` (required)

**Responses:** 200 → `ApiResponseOrganizationResponse`


### POST `/api/organizations/{organizationId}/suspend`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `GovernanceActionRequest` (required)

**Responses:** 200 → `ApiResponseOrganizationResponse`


### POST `/api/organizations/{organizationId}/transfer/{newOwnerId}`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `newOwnerId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOrganizationResponse`



## organization-delegation-controller

### GET `/api/organizations/{organizationId}/delegation/change-requests`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListChangeRequestResponse`


### POST `/api/organizations/{organizationId}/delegation/change-requests`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `SubmitChangeRequest` (required)

**Responses:** 200 → `ApiResponseChangeRequestResponse`


### POST `/api/organizations/{organizationId}/delegation/change-requests/{requestId}/decision`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `requestId` (path, string(uuid), required)

**Request body:** `application/json` → `DecisionRequest` (required)

**Responses:** 200 → `ApiResponseChangeRequestResponse`


### DELETE `/api/organizations/{organizationId}/delegation/manager`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/organizations/{organizationId}/delegation/manager`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `AssignManagerRequest` (required)

**Responses:** 200 → `ApiResponseManagerResponse`



## organization-product-controller

### POST `/api/product-core/organization-products`
**Request body:** `application/json` → `RegisterRequest` (required)

**Responses:** 200 → `ApiResponseOrgProductView`


### GET `/api/product-core/organization-products/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOrgProductView`


### POST `/api/product-core/organization-products/{id}/capabilities/{capability}`
**Parameters:**
- `id` (path, string(uuid), required)
- `capability` (path, string, required)

**Responses:** 200 → `ApiResponseOrgProductView`


### GET `/api/product-core/organization-products/{id}/roles`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListRoleView`


### POST `/api/product-core/organization-products/{id}/roles`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `AssignRoleRequest` (required)

**Responses:** 200 → `ApiResponseRoleView`


### PUT `/api/product-core/organization-products/{id}/stock-levels`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `StockLevelsRequest` (required)

**Responses:** 200 → `ApiResponseOrgProductView`



## organization-service-controller

### GET `/api/organizations/commercial-subscriptions/catalog`
**Responses:** 200 → `ApiResponseCommercialSubscriptionCatalogResponse`


### POST `/api/organizations/commercial-subscriptions/plans`
**Request body:** `application/json` → `SaveCommercialPlanRequest` (required)

**Responses:** 200 → `ApiResponseCommercialPlanCatalogResponse`


### DELETE `/api/organizations/commercial-subscriptions/plans/{planCode}`
**Parameters:**
- `planCode` (path, string, required)

**Responses:** 200 → `ApiResponseVoid`


### PATCH `/api/organizations/commercial-subscriptions/plans/{planCode}`
**Parameters:**
- `planCode` (path, string, required)

**Request body:** `application/json` → `SaveCommercialPlanRequest` (required)

**Responses:** 200 → `ApiResponseCommercialPlanCatalogResponse`


### GET `/api/organizations/services/catalog`
**Responses:** 200 → `ApiResponseListOrganizationServiceCatalogResponse`


### GET `/api/organizations/services/packs`
**Responses:** 200 → `ApiResponseListOrganizationServicePackResponse`


### POST `/api/organizations/{organizationId}/application-subscriptions`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `SubscribeToApplicationRequest` (required)

**Responses:** 200 → `ApiResponseApplicationSubscriptionResponse`


### POST `/api/organizations/{organizationId}/commercial-subscriptions`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `ApplyCommercialSubscriptionRequest` (required)

**Responses:** 200 → `ApiResponseOrganizationCommercialSubscriptionResponse`


### GET `/api/organizations/{organizationId}/services`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOrganizationServicesResponse`


### POST `/api/organizations/{organizationId}/services`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `SubscribeOrganizationServiceRequest` (required)

**Responses:** 200 → `ApiResponseOrganizationServicesResponse`


### DELETE `/api/organizations/{organizationId}/services/{serviceCode}`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `serviceCode` (path, string, required)

**Responses:** 200 → `ApiResponseOrganizationServicesResponse`


### PATCH `/api/organizations/{organizationId}/services/{serviceCode}/quota`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `serviceCode` (path, string, required)

**Request body:** `application/json` → `UpdateOrganizationServiceQuotaRequest` (required)

**Responses:** 200 → `ApiResponseOrganizationServicesResponse`



## organization-structure-controller

### GET `/api/agencies/{agencyId}/affiliations`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListAgencyAffiliationResponse`


### POST `/api/agencies/{agencyId}/affiliations`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `CreateAgencyAffiliationRequest` (required)

**Responses:** 200 → `ApiResponseAgencyAffiliationResponse`


### GET `/api/agencies/{agencyId}/domains`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListAgencyDomainResponse`


### POST `/api/agencies/{agencyId}/domains`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `LinkAgencyDomainRequest` (required)

**Responses:** 200 → `ApiResponseAgencyDomainResponse`


### GET `/api/organizations/{organizationId}/activities`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListProposedActivityResponse`


### POST `/api/organizations/{organizationId}/activities`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `CreateProposedActivityRequest` (required)

**Responses:** 200 → `ApiResponseProposedActivityResponse`


### GET `/api/organizations/{organizationId}/actors`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListOrganizationActorResponse`


### POST `/api/organizations/{organizationId}/actors`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `LinkOrganizationActorRequest` (required)

**Responses:** 200 → `ApiResponseOrganizationActorResponse`


### GET `/api/organizations/{organizationId}/certifications`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListCertificationResponse`


### POST `/api/organizations/{organizationId}/certifications`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `CreateCertificationRequest` (required)

**Responses:** 200 → `ApiResponseCertificationResponse`


### GET `/api/organizations/{organizationId}/domains`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListOrganizationDomainResponse`


### POST `/api/organizations/{organizationId}/domains`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `LinkOrganizationDomainRequest` (required)

**Responses:** 200 → `ApiResponseOrganizationDomainResponse`



## passkey-controller

### GET `/api/auth/me/passkeys`
**Responses:** 200 → `ApiResponseListPasskeyResponse`


### POST `/api/auth/me/passkeys`
**Request body:** `application/json` → `RegistrationRequest` (required)

**Responses:** 200 → `ApiResponsePasskeyResponse`


### POST `/api/auth/me/passkeys/registration`
**Responses:** 200 → `ApiResponseCeremonyResponse`


### DELETE `/api/auth/me/passkeys/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PATCH `/api/auth/me/passkeys/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RenameRequest` (required)

**Responses:** 200 → `ApiResponsePasskeyResponse`



## password-reset-page-controller

### GET `/auth/reset-password`
**Parameters:**
- `token` (query, string, optional)

**Responses:** 200 → `string`


### POST `/auth/reset-password`
**Request body:** `application/x-www-form-urlencoded` → `object` (optional)

**Responses:** 200 → `string`



## pay-element-admin-controller

### GET `/api/v1/payroll/pay-elements`
**Parameters:**
- `countryCode` (query, string, required)

**Responses:** 200 → `ApiResponseListPayElementResponse`


### POST `/api/v1/payroll/pay-elements`
**Request body:** `application/json` → `CreatePayElementRequest` (required)

**Responses:** 200 → `ApiResponsePayElementResponse`


### DELETE `/api/v1/payroll/pay-elements/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePayElementResponse`


### GET `/api/v1/payroll/pay-elements/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePayElementResponse`


### PUT `/api/v1/payroll/pay-elements/{id}/activate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePayElementResponse`



## pay-variable-controller

### GET `/api/v1/payroll/variables`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `period` (query, string, required)

**Responses:** 200 → `ApiResponseListPayVariableResponse`


### POST `/api/v1/payroll/variables`
**Request body:** `application/json` → `CapturePayVariableRequest` (required)

**Responses:** 200 → `ApiResponsePayVariableResponse`


### GET `/api/v1/payroll/variables/{employeeId}`
**Parameters:**
- `employeeId` (path, string(uuid), required)
- `period` (query, string, required)

**Responses:** 200 → `ApiResponsePayVariableResponse`



## payment-controller

### GET `/api/payments/receive-codes/{code}`
**Parameters:**
- `code` (path, string, required)

**Responses:** 200 → `ApiResponseReceiveCodeAnnouncementResponse`


### POST `/api/payments/wallets`
**Request body:** `application/json` → `CreateWalletRequest` (optional)

**Responses:** 200 → `ApiResponseWalletResponse`


### POST `/api/payments/wallets/agency/{agencyId}`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseWalletResponse`


### POST `/api/payments/wallets/agency/{agencyId}/recharge`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `WalletRechargeRequest` (required)

**Responses:** 200 → `ApiResponseWalletRechargeResponse`


### GET `/api/payments/wallets/mine`
**Responses:** 200 → `ApiResponseWalletResponse`


### POST `/api/payments/wallets/mine`
**Request body:** `application/json` → `CreateWalletRequest` (optional)

**Responses:** 200 → `ApiResponseWalletResponse`


### GET `/api/payments/wallets/owner/{ownerId}`
**Parameters:**
- `ownerId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseWalletResponse`


### GET `/api/payments/wallets/recharge-orders/{orderId}`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseWalletRechargeResponse`


### POST `/api/payments/wallets/recharge-orders/{orderId}/refresh`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseWalletRechargeResponse`


### GET `/api/payments/wallets/visible`
**Responses:** 200 → `ApiResponseListVisibleWalletResponse`


### GET `/api/payments/wallets/{walletId}`
**Parameters:**
- `walletId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseWalletResponse`


### GET `/api/payments/wallets/{walletId}/can-operate`
**Parameters:**
- `walletId` (path, string(uuid), required)
- `amount` (query, number, required)

**Responses:** 200 → `ApiResponseBoolean`


### POST `/api/payments/wallets/{walletId}/pay`
**Parameters:**
- `walletId` (path, string(uuid), required)

**Request body:** `application/json` → `TransactionRequest` (required)

**Responses:** 200 → `ApiResponseTransactionResponse`


### POST `/api/payments/wallets/{walletId}/pay/challenge`
**Parameters:**
- `walletId` (path, string(uuid), required)

**Request body:** `application/json` → `PaymentChallengeRequest` (required)

**Responses:** 200 → `ApiResponsePaymentChallengeResponse`


### POST `/api/payments/wallets/{walletId}/receive-codes`
**Parameters:**
- `walletId` (path, string(uuid), required)

**Request body:** `application/json` → `ReceiveCodeRequest` (optional)

**Responses:** 200 → `ApiResponseReceiveCodeResponse`


### POST `/api/payments/wallets/{walletId}/recharge`
**Parameters:**
- `walletId` (path, string(uuid), required)

**Request body:** `application/json` → `WalletRechargeRequest` (required)

**Responses:** 200 → `ApiResponseWalletRechargeResponse`


### GET `/api/payments/wallets/{walletId}/recharge-orders`
**Parameters:**
- `walletId` (path, string(uuid), required)
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListWalletRechargeResponse`


### GET `/api/payments/wallets/{walletId}/transactions`
**Parameters:**
- `walletId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListTransactionResponse`


### POST `/api/payments/wallets/{walletId}/transfers`
**Parameters:**
- `walletId` (path, string(uuid), required)

**Request body:** `application/json` → `TransferRequest` (required)

**Responses:** 200 → `ApiResponseTransactionResponse`


### POST `/api/payments/wallets/{walletId}/transfers/challenge`
**Parameters:**
- `walletId` (path, string(uuid), required)

**Request body:** `application/json` → `TransferChallengeRequest` (required)

**Responses:** 200 → `ApiResponsePaymentChallengeResponse`


### GET `/api/payments/wallets/{walletId}/withdrawals`
**Parameters:**
- `walletId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListWalletWithdrawal`


### POST `/api/payments/wallets/{walletId}/withdrawals`
**Parameters:**
- `walletId` (path, string(uuid), required)

**Request body:** `application/json` → `WithdrawalRequest` (required)

**Responses:** 200 → `ApiResponseTransactionResponse`


### POST `/api/payments/wallets/{walletId}/withdrawals/challenge`
**Parameters:**
- `walletId` (path, string(uuid), required)

**Request body:** `application/json` → `WithdrawalChallengeRequest` (required)

**Responses:** 200 → `ApiResponsePaymentChallengeResponse`


### GET `/api/payments/withdrawals/availability`
**Responses:** 200 → `ApiResponseWithdrawalAvailabilityResponse`



## payment-gateway-controller

### GET `/api/payments/orders`
**Parameters:**
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListPaymentOrderResponse`


### POST `/api/payments/orders`
**Request body:** `application/json` → `InitiatePaymentRequest` (required)

**Responses:** 200 → `ApiResponsePaymentOrderResponse`


### POST `/api/payments/orders/callbacks/{provider}`
**Parameters:**
- `provider` (path, string, required)
- `Stripe-Signature` (header, string, optional)

**Request body:** `application/json` → `string` (optional)

**Responses:** 200 → `ApiResponseString`


### GET `/api/payments/orders/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePaymentOrderResponse`


### POST `/api/payments/orders/{id}/refresh`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePaymentOrderResponse`



## payout-number-controller

### GET `/api/payments/wallets/{walletId}/payout-numbers`
**Parameters:**
- `walletId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListPayoutNumberResponse`


### POST `/api/payments/wallets/{walletId}/payout-numbers`
**Parameters:**
- `walletId` (path, string(uuid), required)

**Request body:** `application/json` → `AddPayoutNumberRequest` (required)

**Responses:** 200 → `ApiResponsePayoutNumberResponse`


### DELETE `/api/payments/wallets/{walletId}/payout-numbers/{numberId}`
**Parameters:**
- `walletId` (path, string(uuid), required)
- `numberId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/payments/wallets/{walletId}/payout-numbers/{numberId}/verify`
**Parameters:**
- `walletId` (path, string(uuid), required)
- `numberId` (path, string(uuid), required)

**Request body:** `application/json` → `VerifyPayoutNumberRequest` (required)

**Responses:** 200 → `ApiResponsePayoutNumberResponse`


### POST `/api/payments/wallets/{walletId}/payout-numbers/{numberId}/withdrawals`
**Parameters:**
- `walletId` (path, string(uuid), required)
- `numberId` (path, string(uuid), required)

**Request body:** `application/json` → `PayoutNumberWithdrawalRequest` (required)

**Responses:** 200 → `ApiResponseTransactionResponse`


### POST `/api/payments/wallets/{walletId}/payout-numbers/{numberId}/withdrawals/challenge`
**Parameters:**
- `walletId` (path, string(uuid), required)
- `numberId` (path, string(uuid), required)

**Request body:** `application/json` → `PayoutNumberChallengeRequest` (required)

**Responses:** 200 → `ApiResponsePaymentChallengeResponse`



## payroll-document-controller

### GET `/api/v1/payroll/documents`
**Parameters:**
- `employeeId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListDocumentResponse`


### POST `/api/v1/payroll/documents/final-settlement`
**Parameters:**
- `settlementId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseDocumentResponse`


### POST `/api/v1/payroll/documents/payslip`
**Parameters:**
- `entryId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseDocumentResponse`


### POST `/api/v1/payroll/documents/work-certificate`
**Parameters:**
- `employeeId` (query, string(uuid), required)
- `position` (query, string, optional)

**Responses:** 200 → `ApiResponseDocumentResponse`


### GET `/api/v1/payroll/documents/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseDocumentResponse`


### GET `/api/v1/payroll/documents/{id}/verify`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseDocumentVerification`



## payroll-employee-controller

### GET `/api/v1/payroll/employees`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListPayrollEmployeeResponse`


### POST `/api/v1/payroll/employees`
**Request body:** `application/json` → `UpsertPayrollEmployeeRequest` (required)

**Responses:** 200 → `ApiResponsePayrollEmployeeResponse`


### GET `/api/v1/payroll/employees/data-source`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseDataSourceResponse`


### PUT `/api/v1/payroll/employees/data-source`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Request body:** `application/json` → `DataSourceRequest` (required)

**Responses:** 200 → `ApiResponseDataSourceResponse`


### POST `/api/v1/payroll/employees/import`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Request body:** `application/json` → `CsvImportRequest` (required)

**Responses:** 200 → `ApiResponseCsvImportReport`


### GET `/api/v1/payroll/employees/template`
**Responses:** 200 → `ApiResponseCsvTemplateResponse`


### GET `/api/v1/payroll/employees/{payrollEmployeeId}`
**Parameters:**
- `payrollEmployeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePayrollEmployeeResponse`


### PUT `/api/v1/payroll/employees/{payrollEmployeeId}`
**Parameters:**
- `payrollEmployeeId` (path, string(uuid), required)

**Request body:** `application/json` → `UpsertPayrollEmployeeRequest` (required)

**Responses:** 200 → `ApiResponsePayrollEmployeeResponse`


### PUT `/api/v1/payroll/employees/{payrollEmployeeId}/deactivate`
**Parameters:**
- `payrollEmployeeId` (path, string(uuid), required)

**Request body:** `application/json` → `DeactivateRequest` (optional)

**Responses:** 200 → `ApiResponsePayrollEmployeeResponse`



## payroll-onboarding-controller

### GET `/api/v1/payroll/onboarding/manifest`
**Responses:** 200 → `ApiResponsePayrollOnboardingManifest`



## payroll-run-controller

### POST `/api/v1/payroll/entries/{payrollEntryId}/payment-callback`
**Parameters:**
- `payrollEntryId` (path, string(uuid), required)
- `status` (query, string, required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/v1/payroll/entries/{payrollEntryId}/payslip`
**Parameters:**
- `payrollEntryId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListPayslipLineResponse`


### GET `/api/v1/payroll/runs`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListPayrollRunResponse`


### POST `/api/v1/payroll/runs`
**Request body:** `application/json` → `RunPayrollRequest` (required)

**Responses:** 200 → `ApiResponsePayrollRunResponse`


### GET `/api/v1/payroll/runs/{payrollRunId}`
**Parameters:**
- `payrollRunId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePayrollRunResponse`


### PUT `/api/v1/payroll/runs/{payrollRunId}/approve`
**Parameters:**
- `payrollRunId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePayrollRunResponse`


### PUT `/api/v1/payroll/runs/{payrollRunId}/close`
**Parameters:**
- `payrollRunId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePayrollRunResponse`


### GET `/api/v1/payroll/runs/{payrollRunId}/entries`
**Parameters:**
- `payrollRunId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListPayrollEntryResponse`


### PUT `/api/v1/payroll/runs/{payrollRunId}/initiate-payment`
**Parameters:**
- `payrollRunId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePayrollRunResponse`


### PUT `/api/v1/payroll/runs/{payrollRunId}/mark-paid`
**Parameters:**
- `payrollRunId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePayrollRunResponse`


### PUT `/api/v1/payroll/runs/{payrollRunId}/reject`
**Parameters:**
- `payrollRunId` (path, string(uuid), required)

**Request body:** `application/json` → `RejectRunRequest` (required)

**Responses:** 200 → `ApiResponsePayrollRunResponse`


### PUT `/api/v1/payroll/runs/{payrollRunId}/validate`
**Parameters:**
- `payrollRunId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePayrollRunResponse`



## payslip-self-service-controller

### GET `/api/v1/payroll/my-entries`
**Responses:** 200 → `ApiResponseListMyPayslipResponse`


### GET `/api/v1/payroll/my-entries/{entryId}/payslip`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListPayslipLineResponse`


### POST `/api/v1/payroll/my-entries/{entryId}/payslip`
**Parameters:**
- `entryId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMyPayslipDocumentResponse`



## personal-data-controller

### DELETE `/api/auth/me/deletion`
**Responses:** 200 → `ApiResponseVoid`


### GET `/api/auth/me/deletion`
**Responses:** 200 → `ApiResponseDeletionResponse`


### POST `/api/auth/me/deletion`
**Request body:** `application/json` → `DeletionRequest` (required)

**Responses:** 200 → `ApiResponseDeletionResponse`


### POST `/api/auth/me/deletion/challenge`
**Responses:** 200 → `ApiResponseDeletionChallengeResponse`


### GET `/api/auth/me/export`
**Responses:** 200 → `object`



## physical-space-controller

### GET `/api/organizations/{organizationId}/agencies/{agencyId}/physical-spaces`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListPhysicalSpaceResponse`


### POST `/api/organizations/{organizationId}/agencies/{agencyId}/physical-spaces`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `CreatePhysicalSpaceRequest` (required)

**Responses:** 200 → `ApiResponsePhysicalSpaceResponse`


### GET `/api/organizations/{organizationId}/agencies/{agencyId}/physical-spaces/tree`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListPhysicalSpaceResponse`



## plan-commercial-alias-controller

### GET `/api/commercial-plans/auto-renewals`
**Parameters:**
- `organizationId` (query, string(uuid), optional)
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListAutoRenewalResponse`


### POST `/api/commercial-plans/auto-renewals/process`
**Parameters:**
- `daysBeforeExpiry` (query, integer(int32), optional)
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseRenewalProcessResult`


### GET `/api/commercial-plans/renewal-orders`
**Parameters:**
- `organizationId` (query, string(uuid), optional)
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListRenewalOrderResponse`


### GET `/api/commercial-plans/renewal-orders/{orderId}`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseRenewalOrderResponse`


### POST `/api/commercial-plans/renewal-orders/{orderId}/refresh`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseRenewalOrderResponse`


### DELETE `/api/commercial-plans/{planCode}/auto-renewal`
**Parameters:**
- `planCode` (path, string, required)
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseAutoRenewalResponse`


### POST `/api/commercial-plans/{planCode}/auto-renewal`
**Parameters:**
- `planCode` (path, string, required)

**Request body:** `application/json` → `AutoRenewalRequest` (required)

**Responses:** 200 → `ApiResponseAutoRenewalResponse`


### GET `/api/plans/auto-renewals`
**Parameters:**
- `organizationId` (query, string(uuid), optional)
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListAutoRenewalResponse`


### POST `/api/plans/auto-renewals/process`
**Parameters:**
- `daysBeforeExpiry` (query, integer(int32), optional)
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseRenewalProcessResult`


### GET `/api/plans/renewal-orders`
**Parameters:**
- `organizationId` (query, string(uuid), optional)
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListRenewalOrderResponse`


### GET `/api/plans/renewal-orders/{orderId}`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseRenewalOrderResponse`


### POST `/api/plans/renewal-orders/{orderId}/refresh`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseRenewalOrderResponse`


### DELETE `/api/plans/{planCode}/auto-renewal`
**Parameters:**
- `planCode` (path, string, required)
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseAutoRenewalResponse`


### POST `/api/plans/{planCode}/auto-renewal`
**Parameters:**
- `planCode` (path, string, required)

**Request body:** `application/json` → `AutoRenewalRequest` (required)

**Responses:** 200 → `ApiResponseAutoRenewalResponse`


### POST `/api/plans/{planCode}/checkout`
**Parameters:**
- `planCode` (path, string, required)

**Request body:** `application/json` → `CommercialPlanCheckoutRequest` (required)

**Responses:** 200 → `ApiResponseCommercialPlanCheckoutResponse`


### POST `/api/plans/{planCode}/quote`
**Parameters:**
- `planCode` (path, string, required)

**Request body:** `application/json` → `CommercialPlanQuoteRequest` (optional)

**Responses:** 200 → `ApiResponseCommercialPlanQuoteResponse`



## plan-controller

### GET `/api/plans`
**Responses:** 200 → `ApiResponseListCommercialPlanResponse`


### GET `/api/plans/subscriptions`
**Responses:** 200 → `ApiResponseListSubscriptionResponse`


### DELETE `/api/plans/{code}`
**Parameters:**
- `code` (path, string, required)

**Request body:** `application/json` → `PlanMfaRequest` (optional)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/plans/{code}`
**Parameters:**
- `code` (path, string, required)

**Responses:** 200 → `ApiResponseCommercialPlanResponse`


### PUT `/api/plans/{code}`
**Parameters:**
- `code` (path, string, required)

**Request body:** `application/json` → `SavePlanRequest` (required)

**Responses:** 200 → `ApiResponsePlanResponse`


### POST `/api/plans/{code}/challenge`
**Parameters:**
- `code` (path, string, required)

**Request body:** `application/json` → `SavePlanRequest` (required)

**Responses:** 200 → `ApiResponseChallengeResponse`


### POST `/api/plans/{code}/delete-challenge`
**Parameters:**
- `code` (path, string, required)

**Responses:** 200 → `ApiResponseChallengeResponse`


### POST `/api/plans/{code}/purchase`
**Parameters:**
- `code` (path, string, required)

**Request body:** `application/json` → `PurchaseRequest` (optional)

**Responses:** 200 → `ApiResponseSubscriptionResponse`


### POST `/api/plans/{code}/purchase/challenge`
**Parameters:**
- `code` (path, string, required)

**Request body:** `application/json` → `PurchaseRequest` (optional)

**Responses:** 200 → `ApiResponseChallengeResponse`



## planning-controller

### GET `/api/manufacturing/planning/demand`
**Parameters:**
- `organizationId` (query, string(uuid), optional)
- `agencyId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListDemandProfile`


### POST `/api/manufacturing/planning/demand`
**Request body:** `application/json` → `PlanDemandRequest` (required)

**Responses:** 200 → `ApiResponseDemandProfile`


### GET `/api/manufacturing/planning/demand/past`
**Parameters:**
- `organizationId` (query, string(uuid), optional)
- `agencyId` (query, string(uuid), optional)
- `productId` (query, string(uuid), required)
- `days` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponsePastDemand`


### POST `/api/manufacturing/planning/priorities`
**Request body:** `application/json` → `RankRequest` (required)

**Responses:** 200 → `ApiResponseSupplyPriority`


### GET `/api/manufacturing/planning/projection`
**Parameters:**
- `organizationId` (query, string(uuid), optional)
- `agencyId` (query, string(uuid), optional)
- `from` (query, string(date), optional)
- `horizonDays` (query, integer(int32), optional)
- `withDrafts` (query, boolean, optional)

**Responses:** 200 → `ApiResponseStockProjection`


### GET `/api/manufacturing/planning/snapshots`
**Parameters:**
- `organizationId` (query, string(uuid), optional)
- `agencyId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListProjectionSnapshot`


### POST `/api/manufacturing/planning/snapshots`
**Request body:** `application/json` → `SnapshotRequest` (required)

**Responses:** 200 → `ApiResponseProjectionSnapshot`


### GET `/api/manufacturing/planning/snapshots/{snapshotId}`
**Parameters:**
- `snapshotId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseProjectionSnapshot`



## platform-authorization-controller

### POST `/api/client-applications/me/authorize`
**Parameters:**
- `service` (query, string, required)

**Responses:** 200 → `ApiResponseMapStringObject`



## platform-catalog-controller

### GET `/api/client-applications/mine/{clientApplicationId}/permission-catalog`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListSubmissionResponse`


### POST `/api/client-applications/mine/{clientApplicationId}/permission-catalog`
**Parameters:**
- `clientApplicationId` (path, string(uuid), required)

**Request body:** `application/json` → `SubmitRequest` (required)

**Responses:** 200 → `ApiResponseSubmissionResponse`


### GET `/api/client-applications/permission-catalog`
**Responses:** 200 → `ApiResponseListPlatformView`


### GET `/api/client-applications/permission-catalog/submissions`
**Parameters:**
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListSubmissionResponse`


### POST `/api/client-applications/permission-catalog/submissions/{submissionId}/approve`
**Parameters:**
- `submissionId` (path, string(uuid), required)

**Request body:** `application/json` → `ReviewRequest` (optional)

**Responses:** 200 → `ApiResponseSubmissionResponse`


### POST `/api/client-applications/permission-catalog/submissions/{submissionId}/reject`
**Parameters:**
- `submissionId` (path, string(uuid), required)

**Request body:** `application/json` → `ReviewRequest` (required)

**Responses:** 200 → `ApiResponseSubmissionResponse`



## platform-service-controller

### GET `/api/platform-services`
**Responses:** 200 → `ApiResponseListCatalogServiceView`


### POST `/api/platform-services`
**Request body:** `application/json` → `RegisterExternalServiceRequest` (required)

**Responses:** 200 → `ApiResponseCatalogServiceView`


### DELETE `/api/platform-services/{code}`
**Parameters:**
- `code` (path, string, required)

**Responses:** 200 → `ApiResponseVoid`



## podcast-controller

### GET `/api/v1/education/podcasts`
Obtenir tous les podcasts ✅ 

**Parameters:**
- `authorId` (query, string, optional)
- `status` (query, string, optional)

**Responses:** 200 → `PodcastEntity[]`; 404 → `PodcastEntity[]`


### POST `/api/v1/education/podcasts`
Créer un podcast

**Request body:** `application/json` → `PodcastCreateDTO` (required)

**Responses:** 201 → `PodcastEntity`; 400 → `PodcastEntity`


### GET `/api/v1/education/podcasts/count-by-author/{id}`
Nombre de contenus par auteur

**Parameters:**
- `id` (path, string, required)

**Responses:** 200 → `integer(int32)`


### GET `/api/v1/education/podcasts/{idPodcast}/audiopodcast`
**Parameters:**
- `idPodcast` (path, string(uuid), required)

**Responses:** 200 → `DataBuffer[]`


### GET `/api/v1/education/podcasts/{idPodcast}/coverpodcast`
**Parameters:**
- `idPodcast` (path, string(uuid), required)

**Responses:** 200 → `DataBuffer[]`


### GET `/api/v1/education/podcasts/{idpodcast}/categories`
**Parameters:**
- `idpodcast` (path, string, required)

**Responses:** 200 → `string[]`


### GET `/api/v1/education/podcasts/{idpodcast}/tags`
**Parameters:**
- `idpodcast` (path, string, required)

**Responses:** 200 → `string[]`


### GET `/api/v1/education/podcasts/{id}`
Récupérer un podcast par son ID

**Parameters:**
- `id` (path, string, required)

**Responses:** 200 → `PodcastEntity`; 404 → `PodcastEntity`


### PUT `/api/v1/education/podcasts/{id}`
Mettre à jour un podcast

**Parameters:**
- `id` (path, string, required)

**Request body:** `application/json` → `PodcastCreateDTO` (required)

**Responses:** 200 → `PodcastEntity`; 404 → `PodcastEntity`


### PATCH `/api/v1/education/podcasts/{id}/archive`
Supprimer un podcast par son Id (traité comme une archive)

**Parameters:**
- `id` (path, string, required)

**Responses:** 200; 400; 404


### POST `/api/v1/education/podcasts/{id}/audio`
Uploader l'audio d'un podcast

**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `PodcastEntity`


### POST `/api/v1/education/podcasts/{id}/cover`
Uploader la couverture d'un podcast

**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `multipart/form-data` → `object` (optional)

**Responses:** 200 → `PodcastEntity`


### PATCH `/api/v1/education/podcasts/{id}/publish`
Publier un podcast

**Parameters:**
- `id` (path, string, required)

**Responses:** 200 → `PodcastEntity`; 404 → `PodcastEntity`


### PATCH `/api/v1/education/podcasts/{id}/reject`
Rejeter un podcast soumis

**Parameters:**
- `id` (path, string, required)

**Responses:** 200 → `PodcastEntity`; 404 → `PodcastEntity`


### PATCH `/api/v1/education/podcasts/{id}/submit`
Soumettre un brouillon de podcast pour validation par l'admin

**Parameters:**
- `id` (path, string, required)

**Responses:** 200 → `PodcastEntity`; 400 → `PodcastEntity`; 404 → `PodcastEntity`



## point-of-interest-controller

### POST `/api/organizations/points-of-interest`
**Request body:** `application/json` → `CreatePointOfInterestRequest` (required)

**Responses:** 200 → `ApiResponsePointOfInterestResponse`


### GET `/api/organizations/points-of-interest/{organizationId}/agencies/{agencyId}`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListPointOfInterestResponse`



## post-controller

### POST `/api/v1/forum/posts`
**Request body:** `application/json` → `Post` (required)

**Responses:** 200 → `Post`


### GET `/api/v1/forum/posts/auteur/{auteurId}`
**Parameters:**
- `auteurId` (path, string(uuid), required)
- `memberId` (query, string(uuid), required)
- `scope` (query, string, optional)

**Responses:** 200 → `Post[]`


### GET `/api/v1/forum/posts/categorie/{categorieId}`
**Parameters:**
- `categorieId` (path, string(uuid), required)
- `memberId` (query, string(uuid), required)
- `scope` (query, string, optional)

**Responses:** 200 → `Post[]`


### GET `/api/v1/forum/posts/groupe/{groupeId}`
**Parameters:**
- `groupeId` (path, string(uuid), required)
- `scope` (query, string, optional)

**Responses:** 200 → `Post[]`


### DELETE `/api/v1/forum/posts/{postId}`
**Parameters:**
- `postId` (path, string(uuid), required)
- `memberId` (query, string(uuid), required)

**Responses:** 200 → `object`


### GET `/api/v1/forum/posts/{postId}`
**Parameters:**
- `postId` (path, string(uuid), required)
- `memberId` (query, string(uuid), required)
- `scope` (query, string, optional)

**Responses:** 200 → `Post`


### PUT `/api/v1/forum/posts/{postId}`
**Parameters:**
- `postId` (path, string(uuid), required)
- `memberId` (query, string(uuid), required)

**Request body:** `application/json` → `Post` (required)

**Responses:** 200 → `Post`


### POST `/api/v1/forum/posts/{postId}/dislike`
**Parameters:**
- `postId` (path, string(uuid), required)
- `memberId` (query, string(uuid), required)

**Responses:** 200 → `ReactionResponse`


### POST `/api/v1/forum/posts/{postId}/like`
**Parameters:**
- `postId` (path, string(uuid), required)
- `memberId` (query, string(uuid), required)

**Responses:** 200 → `Post`



## pricing-controller

### POST `/api/product-core/pricing/price-lists`
**Request body:** `application/json` → `PriceListRequest` (required)

**Responses:** 200 → `ApiResponseUUID`


### POST `/api/product-core/pricing/price-lists/{id}/activate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseUUID`


### POST `/api/product-core/pricing/price-lists/{id}/rules`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `RuleRequest` (required)

**Responses:** 200 → `ApiResponseUUID`


### POST `/api/product-core/pricing/resolve`
**Request body:** `application/json` → `ResolveRequest` (required)

**Responses:** 200 → `ApiResponseResolvedPriceView`



## product-classification-controller

### POST `/api/product-core/classification/brands`
**Request body:** `application/json` → `BrandRequest` (required)

**Responses:** 200 → `ApiResponseBrandView`


### GET `/api/product-core/classification/categories`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListCategoryView`


### POST `/api/product-core/classification/categories`
**Request body:** `application/json` → `CategoryRequest` (required)

**Responses:** 200 → `ApiResponseCategoryView`


### PUT `/api/product-core/classification/categories/{categoryId}`
**Parameters:**
- `categoryId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateCategoryRequest` (required)

**Responses:** 200 → `ApiResponseCategoryView`


### GET `/api/product-core/classification/categories/{categoryId}/subtree`
**Parameters:**
- `categoryId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListCategoryView`


### GET `/api/product-core/classification/relations`
**Parameters:**
- `sourceProductId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListRelationView`


### POST `/api/product-core/classification/relations`
**Request body:** `application/json` → `RelationRequest` (required)

**Responses:** 200 → `ApiResponseRelationView`



## product-definition-controller

### GET `/api/product-core/products`
**Parameters:**
- `kind` (query, string, optional)

**Responses:** 200 → `ApiResponseListProductView`


### POST `/api/product-core/products`
**Request body:** `application/json` → `DefineProductRequest` (required)

**Responses:** 200 → `ApiResponseProductView`


### GET `/api/product-core/products/{productId}`
**Parameters:**
- `productId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseProductView`


### PUT `/api/product-core/products/{productId}`
**Parameters:**
- `productId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateProductRequest` (required)

**Responses:** 200 → `ApiResponseProductView`


### POST `/api/product-core/products/{productId}/activate`
**Parameters:**
- `productId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseProductView`


### PUT `/api/product-core/products/{productId}/category`
**Parameters:**
- `productId` (path, string(uuid), required)

**Request body:** `application/json` → `CategorizeProductRequest` (required)

**Responses:** 200 → `ApiResponseProductView`


### PUT `/api/product-core/products/{productId}/description`
**Parameters:**
- `productId` (path, string(uuid), required)

**Request body:** `application/json` → `DescribeProductRequest` (required)

**Responses:** 200 → `ApiResponseProductView`


### PUT `/api/product-core/products/{productId}/digital-details`
**Parameters:**
- `productId` (path, string(uuid), required)

**Request body:** `application/json` → `DigitalDetailsRequest` (required)

**Responses:** 200 → `ApiResponseDigitalProductDetails`


### GET `/api/product-core/products/{productId}/intangible-details`
**Parameters:**
- `productId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseIntangibleDetails`


### PUT `/api/product-core/products/{productId}/intangible-details`
**Parameters:**
- `productId` (path, string(uuid), required)

**Request body:** `application/json` → `IntangibleDetailsRequest` (required)

**Responses:** 200 → `ApiResponseIntangibleDetails`


### POST `/api/product-core/products/{productId}/retire`
**Parameters:**
- `productId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseProductView`


### PUT `/api/product-core/products/{productId}/subscription-details`
**Parameters:**
- `productId` (path, string(uuid), required)

**Request body:** `application/json` → `SubscriptionDetailsRequest` (required)

**Responses:** 200 → `ApiResponseSubscriptionProductDetails`


### POST `/api/product-core/products/{productId}/suspend`
**Parameters:**
- `productId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseProductView`


### GET `/api/product-core/products/{productId}/tangible-details`
**Parameters:**
- `productId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTangibleDetails`


### PUT `/api/product-core/products/{productId}/tangible-details`
**Parameters:**
- `productId` (path, string(uuid), required)

**Request body:** `application/json` → `TangibleDetailsRequest` (required)

**Responses:** 200 → `ApiResponseTangibleDetails`


### GET `/api/product-core/products/{productId}/variants`
**Parameters:**
- `productId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListVariantView`


### POST `/api/product-core/products/{productId}/variants`
**Parameters:**
- `productId` (path, string(uuid), required)

**Request body:** `application/json` → `AddVariantRequest` (required)

**Responses:** 200 → `ApiResponseVariantView`


### POST `/api/product-core/products/{productId}/variants/{variantId}/identifiers`
**Parameters:**
- `productId` (path, string(uuid), required)
- `variantId` (path, string(uuid), required)

**Request body:** `application/json` → `AddIdentifierRequest` (required)

**Responses:** 200 → `ApiResponseIdentifierView`


### PUT `/api/product-core/products/{productId}/virtual-credit-details`
**Parameters:**
- `productId` (path, string(uuid), required)

**Request body:** `application/json` → `VirtualCreditDetailsRequest` (required)

**Responses:** 200 → `ApiResponseVirtualCreditProductDetails`



## product-enrichment-controller

### GET `/api/product-core/products/{productId}/attributes`
**Parameters:**
- `productId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListAttributeView`


### POST `/api/product-core/products/{productId}/attributes`
**Parameters:**
- `productId` (path, string(uuid), required)

**Request body:** `application/json` → `AttributeRequest` (required)

**Responses:** 200 → `ApiResponseAttributeView`


### GET `/api/product-core/products/{productId}/media`
**Parameters:**
- `productId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListMediaView`


### POST `/api/product-core/products/{productId}/media`
**Parameters:**
- `productId` (path, string(uuid), required)

**Request body:** `application/json` → `MediaRequest` (required)

**Responses:** 200 → `ApiResponseMediaView`


### DELETE `/api/product-core/products/{productId}/media/{mediaId}`
**Parameters:**
- `productId` (path, string(uuid), required)
- `mediaId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/product-core/products/{productId}/media/{mediaId}/make-primary`
**Parameters:**
- `productId` (path, string(uuid), required)
- `mediaId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMediaView`


### POST `/api/product-core/products/{productId}/media/{mediaId}/reorder`
**Parameters:**
- `productId` (path, string(uuid), required)
- `mediaId` (path, string(uuid), required)

**Request body:** `application/json` → `ReorderRequest` (required)

**Responses:** 200 → `ApiResponseMediaView`



## product-media-batch-controller

### GET `/api/product-core/products-media`
**Parameters:**
- `productIds` (query, string(uuid)[], required)

**Responses:** 200 → `ApiResponseListMediaView`



## product-transformation-controller

### GET `/api/inventory/transformations`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListProductTransformationResponse`


### POST `/api/inventory/transformations`
**Request body:** `application/json` → `RecordTransformationRequest` (required)

**Responses:** 200 → `ApiResponseProductTransformationResponse`


### POST `/api/inventory/transformations/{transformationId}/validate`
**Parameters:**
- `transformationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseProductTransformationResponse`



## production-output-correction-controller

### GET `/api/manufacturing/production-orders/{orderId}/output-corrections`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListProductionOutputCorrectionResponse`


### POST `/api/manufacturing/production-orders/{orderId}/output-corrections`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Request body:** `application/json` → `CorrectOutputRequest` (required)

**Responses:** 200 → `ApiResponseProductionOutputCorrectionResponse`



## production-quality-controller

### GET `/api/manufacturing/production-orders/{orderId}/output-lots/{lotId}/measurements`
**Parameters:**
- `orderId` (path, string(uuid), required)
- `lotId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListQualityMeasurement`


### POST `/api/manufacturing/production-orders/{orderId}/output-lots/{lotId}/measurements`
**Parameters:**
- `orderId` (path, string(uuid), required)
- `lotId` (path, string(uuid), required)

**Request body:** `application/json` → `RecordResultsRequest` (required)

**Responses:** 200 → `ApiResponseListQualityMeasurement`


### GET `/api/manufacturing/quality/characteristics`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `productId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListQualityCharacteristic`


### POST `/api/manufacturing/quality/characteristics`
**Request body:** `application/json` → `DefineCharacteristicRequest` (required)

**Responses:** 200 → `ApiResponseQualityCharacteristic`


### POST `/api/manufacturing/quality/characteristics/{characteristicId}/retire`
**Parameters:**
- `characteristicId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseQualityCharacteristic`



## production-scheduling-controller

### GET `/api/manufacturing/production-orders/resources`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `category` (query, string, optional)

**Responses:** 200 → `ApiResponseListResourceView`


### PUT `/api/manufacturing/production-orders/steps/{stepId}`
**Parameters:**
- `stepId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateStepRequest` (required)

**Responses:** 200 → `ApiResponseStepView`


### POST `/api/manufacturing/production-orders/steps/{stepId}/finish`
**Parameters:**
- `stepId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseStepView`


### POST `/api/manufacturing/production-orders/steps/{stepId}/pause`
**Parameters:**
- `stepId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseStepView`


### DELETE `/api/manufacturing/production-orders/steps/{stepId}/resource`
**Parameters:**
- `stepId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseStepView`


### POST `/api/manufacturing/production-orders/steps/{stepId}/resource/{resourceId}`
**Parameters:**
- `stepId` (path, string(uuid), required)
- `resourceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseStepView`


### POST `/api/manufacturing/production-orders/steps/{stepId}/resume`
**Parameters:**
- `stepId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseStepView`


### POST `/api/manufacturing/production-orders/steps/{stepId}/start`
**Parameters:**
- `stepId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseStepView`


### GET `/api/manufacturing/production-orders/{orderId}/shortfalls`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseEtatDesManques`


### GET `/api/manufacturing/production-orders/{orderId}/steps`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListStepView`


### POST `/api/manufacturing/production-orders/{orderId}/steps`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Request body:** `application/json` → `PlanRequest` (required)

**Responses:** 200 → `ApiResponseListStepView`


### POST `/api/manufacturing/production-orders/{orderId}/steps/from-routing`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Request body:** `application/json` → `RoutingPlanRequest` (required)

**Responses:** 200 → `ApiResponseListStepView`



## production-specification-controller

### GET `/api/product-core/production-specifications`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListSpecView`


### POST `/api/product-core/production-specifications`
**Request body:** `application/json` → `CreateSpecRequest` (required)

**Responses:** 200 → `ApiResponseSpecView`


### GET `/api/product-core/production-specifications/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSpecView`


### POST `/api/product-core/production-specifications/{id}/activate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSpecView`


### POST `/api/product-core/production-specifications/{id}/approve`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSpecView`


### GET `/api/product-core/production-specifications/{id}/explode`
**Parameters:**
- `id` (path, string(uuid), required)
- `targetQuantity` (query, number, required)

**Responses:** 200 → `ApiResponseListRequiredMaterial`


### GET `/api/product-core/production-specifications/{id}/inputs`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListInputView`


### POST `/api/product-core/production-specifications/{id}/inputs`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `InputRequest` (required)

**Responses:** 200 → `ApiResponseUUID`


### PUT `/api/product-core/production-specifications/{id}/nomenclature`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `LinkBomRequest` (required)

**Responses:** 200 → `ApiResponseSpecView`


### GET `/api/product-core/production-specifications/{id}/operations`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListOperationView`


### POST `/api/product-core/production-specifications/{id}/operations`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `OperationRequest` (required)

**Responses:** 200 → `ApiResponseOperationView`


### DELETE `/api/product-core/production-specifications/{id}/operations/{opId}`
**Parameters:**
- `id` (path, string(uuid), required)
- `opId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PUT `/api/product-core/production-specifications/{id}/operations/{opId}`
**Parameters:**
- `id` (path, string(uuid), required)
- `opId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateOperationRequest` (required)

**Responses:** 200 → `ApiResponseOperationView`


### GET `/api/product-core/production-specifications/{id}/outputs`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListOutputView`


### POST `/api/product-core/production-specifications/{id}/outputs`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `OutputRequest` (required)

**Responses:** 200 → `ApiResponseUUID`



## profile-review-controller

### GET `/api/administration/profile-reviews`
**Parameters:**
- `subjectType` (query, string, optional)

**Responses:** 200 → `ApiResponseListPendingReviewView`


### GET `/api/administration/profile-reviews/page`
**Parameters:**
- `subjectType` (query, string, optional)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponsePendingPageView`


### GET `/api/administration/profile-reviews/subjects/{subjectType}/{subjectId}`
**Parameters:**
- `subjectType` (path, string, required)
- `subjectId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseProfileStatusView`


### POST `/api/administration/profile-reviews/{reviewId}/reject`
**Parameters:**
- `reviewId` (path, string(uuid), required)

**Request body:** `application/json` → `RejectRequest` (required)

**Responses:** 200 → `ApiResponseProfileStatusView`


### POST `/api/administration/profile-reviews/{reviewId}/validate`
**Parameters:**
- `reviewId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseProfileStatusView`


### GET `/api/profile-review/business-actor/me`
**Responses:** 200 → `ApiResponseProfileStatusView`


### GET `/api/profile-review/organizations/{organizationId}`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseProfileStatusView`



## prospect-controller

### GET `/api/prospects`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `prospect` (query, boolean, optional)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### POST `/api/prospects`
**Request body:** `application/json` → `CreateCommercialThirdPartyRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/prospects/by-accounting-account/{accountingAccount}`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `accountingAccount` (path, string, required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/prospects/by-bank-account/{bankAccountNumber}`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `bankAccountNumber` (path, string, required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/prospects/search`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `q` (query, string, required)
- `segment` (query, string, optional)
- `minimumQualificationScore` (query, integer(int32), optional)
- `active` (query, boolean, optional)
- `followUpStatus` (query, string, optional)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListThirdPartySearchResponse`


### GET `/api/prospects/statistics`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyStatisticsResponse`


### GET `/api/prospects/statistics/conversions`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseLong`


### GET `/api/prospects/without-accounting-account`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### GET `/api/prospects/without-bank-account`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### DELETE `/api/prospects/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/prospects/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/prospects/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateThirdPartyRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/prospects/{thirdPartyId}/accounting-account`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `string` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/prospects/{thirdPartyId}/activate`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/prospects/{thirdPartyId}/bank-account`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `string` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/prospects/{thirdPartyId}/bank-accounts`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListThirdPartyBankAccountResponse`


### POST `/api/prospects/{thirdPartyId}/bank-accounts`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyBankAccountRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyBankAccountResponse`


### DELETE `/api/prospects/{thirdPartyId}/bank-accounts/{bankAccountId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)
- `bankAccountId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PATCH `/api/prospects/{thirdPartyId}/bank-accounts/{bankAccountId}/set-primary`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)
- `bankAccountId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/prospects/{thirdPartyId}/convert`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/prospects/{thirdPartyId}/deactivate`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/prospects/{thirdPartyId}/follow-up/complete`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyFollowUpRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/prospects/{thirdPartyId}/follow-up/schedule`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyFollowUpRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/prospects/{thirdPartyId}/qualification`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyQualificationRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### POST `/api/prospects/{thirdPartyId}/resend-credentials`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/prospects/{thirdPartyId}/score/recompute`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`



## public-client-application-controller

### GET `/api/public/client-applications/{clientId}`
**Parameters:**
- `clientId` (path, string, required)

**Responses:** 200 → `ApiResponsePublicClientApplication`



## public-file-controller

### GET `/api/public/files/{tenantId}/{fileId}`
**Parameters:**
- `tenantId` (path, string(uuid), required)
- `fileId` (path, string(uuid), required)
- `exp` (query, integer(int64), optional)
- `sig` (query, string, optional)

**Responses:** 200 → `string(binary)`



## public-newsletter-subscription-controller

### GET `/api/public/newsletter/subscribe/{token}`
**Parameters:**
- `token` (path, string(uuid), required)

**Responses:** 200 → `PublicNewsletterResponse`


### POST `/api/public/newsletter/subscribe/{token}`
**Parameters:**
- `token` (path, string(uuid), required)

**Request body:** `application/json` → `SubscribeRequest` (required)

**Responses:** 204



## public-newsletter-tracking-controller

### GET `/api/public/newsletter/track/open/{token}`
**Parameters:**
- `token` (path, string(uuid), required)

**Responses:** 200 → `string(byte)`



## public-organization-branding-controller

### GET `/api/public/organizations/{organizationId}/branding`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `tenantId` (query, string(uuid), required)

**Responses:** 200 → `PublicOrganizationBrandingResponse`



## purchase-order-controller

### GET `/api/spare/purchase-orders`
**Responses:** 200 → `ApiResponseListPurchaseOrderResponse`


### POST `/api/spare/purchase-orders`
**Request body:** `application/json` → `CreateRequest` (required)

**Responses:** 200 → `ApiResponsePurchaseOrderResponse`


### DELETE `/api/spare/purchase-orders/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/spare/purchase-orders/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponsePurchaseOrderResponse`


### PATCH `/api/spare/purchase-orders/{id}/status`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateStatusRequest` (required)

**Responses:** 200 → `ApiResponsePurchaseOrderResponse`



## purchase-price-correction-controller

### POST `/api/material-stock/movements/{movementId}/price-corrections`
**Parameters:**
- `movementId` (path, string(uuid), required)

**Request body:** `application/json` → `CorrectPriceRequest` (required)

**Responses:** 200 → `ApiResponsePriceCorrectionResponse`


### GET `/api/material-stock/price-corrections`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `productId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListPriceCorrectionResponse`



## qr-login-controller

### POST `/api/auth/qr/sessions`
**Request body:** `application/json` → `CreateRequest` (optional)

**Responses:** 200 → `ApiResponseSessionCreeeResponse`


### POST `/api/auth/qr/sessions/{sessionId}/answer`
**Parameters:**
- `sessionId` (path, string(uuid), required)

**Request body:** `application/json` → `AnswerRequest` (required)

**Responses:** 200 → `ApiResponseReponseResponse`


### POST `/api/auth/qr/sessions/{sessionId}/claim`
**Parameters:**
- `sessionId` (path, string(uuid), required)

**Request body:** `application/json` → `SecretRequest` (required)

**Responses:** 200 → `ApiResponseDemandeResponse`


### POST `/api/auth/qr/sessions/{sessionId}/poll`
**Parameters:**
- `sessionId` (path, string(uuid), required)

**Request body:** `application/json` → `SecretRequest` (required)

**Responses:** 200 → `ApiResponseEtatResponse`



## quality-controller

### POST `/api/product-core/quality/inspections`
**Request body:** `application/json` → `InspectionRequest` (required)

**Responses:** 200 → `ApiResponseInspectionView`


### POST `/api/product-core/quality/inspections/{id}/complete`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `DecisionRequest` (required)

**Responses:** 200 → `ApiResponseInspectionView`


### GET `/api/product-core/quality/inspections/{id}/measurements`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListMeasurementView`


### POST `/api/product-core/quality/inspections/{id}/measurements`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `MeasurementRequest` (required)

**Responses:** 200 → `ApiResponseMeasurementView`


### POST `/api/product-core/quality/inspections/{id}/start`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseInspectionView`


### POST `/api/product-core/quality/specifications`
**Request body:** `application/json` → `SpecRequest` (required)

**Responses:** 200 → `ApiResponseSpecView`


### POST `/api/product-core/quality/specifications/{id}/characteristics`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CharacteristicRequest` (required)

**Responses:** 200 → `ApiResponseUUID`



## realtime-ticket-controller

### POST `/api/realtime/tickets`
**Request body:** `application/json` → `TicketRequest` (optional)

**Responses:** 200 → `ApiResponseTicketResponse`



## receipt-controller

### GET `/api/spare/receipts`
**Parameters:**
- `poId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListReceiptResponse`


### POST `/api/spare/receipts`
**Request body:** `application/json` → `CreateRequest` (required)

**Responses:** 200 → `ApiResponseReceiptResponse`


### GET `/api/spare/receipts/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseReceiptResponse`


### PATCH `/api/spare/receipts/{id}/post-to-stock`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseReceiptResponse`



## receipt-correction-controller

### GET `/api/manufacturing/production-orders/{orderId}/receipts`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListReceipt`


### GET `/api/manufacturing/production-orders/{orderId}/receipts/corrections`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListReceiptCorrection`


### POST `/api/manufacturing/production-orders/{orderId}/receipts/corrections`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Request body:** `application/json` → `CorrectReceiptRequest` (required)

**Responses:** 200 → `ApiResponseReceiptCorrection`



## reconciliation-match-controller

### POST `/api/banking/reconciliation/auto-match`
**Parameters:**
- `statementId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseAutoMatchResult`


### POST `/api/banking/reconciliation/manual-match`
**Request body:** `application/json` → `ManualMatchRequest` (required)

**Responses:** 200 → `ApiResponseReconciliationMatchResponse`


### POST `/api/banking/reconciliation/match-lines`
**Request body:** `application/json` → `MatchLinesRequest` (required)

**Responses:** 200 → `ApiResponseListReconciliationMatchResponse`


### POST `/api/banking/reconciliation/match-with-new`
**Request body:** `application/json` → `MatchWithNewTransactionRequest` (required)

**Responses:** 200 → `ApiResponseReconciliationMatchResponse`


### GET `/api/banking/reconciliation/matches`
**Parameters:**
- `statementLineId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListReconciliationMatchResponse`


### GET `/api/banking/reconciliation/suggestions`
**Parameters:**
- `statementLineId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListReconciliationSuggestionResponse`


### GET `/api/banking/reconciliation/summary`
**Parameters:**
- `statementId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseReconciliationSummary`


### POST `/api/banking/reconciliation/unmatch/{matchId}`
**Parameters:**
- `matchId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseReconciliationMatchResponse`


### POST `/api/treasury/reconciliation/auto-match`
**Parameters:**
- `statementId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseAutoMatchResult`


### POST `/api/treasury/reconciliation/manual-match`
**Request body:** `application/json` → `ManualMatchRequest` (required)

**Responses:** 200 → `ApiResponseReconciliationMatchResponse`


### POST `/api/treasury/reconciliation/match-lines`
**Request body:** `application/json` → `MatchLinesRequest` (required)

**Responses:** 200 → `ApiResponseListReconciliationMatchResponse`


### POST `/api/treasury/reconciliation/match-with-new`
**Request body:** `application/json` → `MatchWithNewTransactionRequest` (required)

**Responses:** 200 → `ApiResponseReconciliationMatchResponse`


### GET `/api/treasury/reconciliation/matches`
**Parameters:**
- `statementLineId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListReconciliationMatchResponse`


### GET `/api/treasury/reconciliation/suggestions`
**Parameters:**
- `statementLineId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListReconciliationSuggestionResponse`


### GET `/api/treasury/reconciliation/summary`
**Parameters:**
- `statementId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseReconciliationSummary`


### POST `/api/treasury/reconciliation/unmatch/{matchId}`
**Parameters:**
- `matchId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseReconciliationMatchResponse`



## recruitment-controller

### POST `/api/v1/hrm/applications`
**Request body:** `application/json` → `CreateApplicationRequest` (required)

**Responses:** 200 → `ApiResponseApplicationResponse`


### GET `/api/v1/hrm/applications/{applicationId}/interviews`
**Parameters:**
- `applicationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListInterviewResponse`


### GET `/api/v1/hrm/applications/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseApplicationResponse`


### POST `/api/v1/hrm/applications/{id}/convert-to-employee`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `ConvertApplicationRequest` (required)

**Responses:** 200 → `ApiResponseEmployeeResponse`


### PUT `/api/v1/hrm/applications/{id}/hire`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseApplicationResponse`


### PUT `/api/v1/hrm/applications/{id}/interview`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseApplicationResponse`


### PUT `/api/v1/hrm/applications/{id}/offer`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseApplicationResponse`


### PUT `/api/v1/hrm/applications/{id}/reject`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseApplicationResponse`


### PUT `/api/v1/hrm/applications/{id}/shortlist`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseApplicationResponse`


### POST `/api/v1/hrm/interviews`
**Request body:** `application/json` → `ScheduleInterviewRequest` (required)

**Responses:** 200 → `ApiResponseInterviewResponse`


### PUT `/api/v1/hrm/interviews/{id}/complete`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CompleteInterviewRequest` (required)

**Responses:** 200 → `ApiResponseInterviewResponse`


### GET `/api/v1/hrm/job-offers`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListJobOfferResponse`


### POST `/api/v1/hrm/job-offers`
**Request body:** `application/json` → `CreateJobOfferRequest` (required)

**Responses:** 200 → `ApiResponseJobOfferResponse`


### GET `/api/v1/hrm/job-offers/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseJobOfferResponse`


### PUT `/api/v1/hrm/job-offers/{id}/close`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseJobOfferResponse`


### PUT `/api/v1/hrm/job-offers/{id}/publish`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseJobOfferResponse`


### GET `/api/v1/hrm/job-offers/{jobOfferId}/applications`
**Parameters:**
- `jobOfferId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListApplicationResponse`


### POST `/api/v1/hrm/onboarding-tasks`
**Request body:** `application/json` → `CreateOnboardingTaskRequest` (required)

**Responses:** 200 → `ApiResponseOnboardingTaskResponse`


### GET `/api/v1/hrm/onboarding-tasks/employee/{employeeId}`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListOnboardingTaskResponse`


### PUT `/api/v1/hrm/onboarding-tasks/{id}/complete`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOnboardingTaskResponse`


### PUT `/api/v1/hrm/onboarding-tasks/{id}/start`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseOnboardingTaskResponse`



## redacteur-abonnement-controller

### GET `/api/v1/newsletter/redacteurs/abonnements`
**Responses:** 200 → `RedacteurResponse[]`


### DELETE `/api/v1/newsletter/redacteurs/{redacteurId}/subscribe`
**Parameters:**
- `redacteurId` (path, string(uuid), required)

**Responses:** 204


### POST `/api/v1/newsletter/redacteurs/{redacteurId}/subscribe`
**Parameters:**
- `redacteurId` (path, string(uuid), required)

**Request body:** `application/json` → `SubscribeRequest` (required)

**Responses:** 204



## redacteur-controller

### POST `/api/v1/newsletter/redacteurs`
**Request body:** `application/json` → `RedacteurCreationRequest` (required)

**Responses:** 201 → `RedacteurRequestResponse`


### GET `/api/v1/newsletter/redacteurs/by-user/{userId}`
**Parameters:**
- `userId` (path, string(uuid), required)

**Responses:** 200 → `RedacteurResponse`


### GET `/api/v1/newsletter/redacteurs/email`
**Parameters:**
- `email` (query, string, required)

**Responses:** 200 → `Redacteur`


### GET `/api/v1/newsletter/redacteurs/exists-by-email`
**Parameters:**
- `email` (query, string, required)

**Responses:** 200 → `boolean`


### GET `/api/v1/newsletter/redacteurs/me`
**Responses:** 200 → `RedacteurRequestResponse`


### GET `/api/v1/newsletter/redacteurs/request/{id}`
**Parameters:**
- `id` (path, string, required)

**Responses:** 200 → `RedacteurRequestResponse`


### GET `/api/v1/newsletter/redacteurs/{redacteurId}/open-rate`
**Parameters:**
- `redacteurId` (path, string(uuid), required)

**Responses:** 200 → `OpenRateResponse`



## resource-address-book-controller

### GET `/api/resources/{resourceId}/addresses`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListAddressResponse`


### POST `/api/resources/{resourceId}/addresses`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Request body:** `application/json` → `NestedAddressRequest` (required)

**Responses:** 200 → `ApiResponseAddressResponse`


### DELETE `/api/resources/{resourceId}/addresses/{addressId}`
**Parameters:**
- `resourceId` (path, string(uuid), required)
- `addressId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/resources/{resourceId}/contacts`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListContactResponse`


### POST `/api/resources/{resourceId}/contacts`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Request body:** `application/json` → `NestedContactRequest` (required)

**Responses:** 200 → `ApiResponseContactResponse`


### DELETE `/api/resources/{resourceId}/contacts/{contactId}`
**Parameters:**
- `resourceId` (path, string(uuid), required)
- `contactId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`



## resource-controller

### GET `/api/resources`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), optional)
- `category` (query, string, optional)
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListMaterialResourceResponse`


### POST `/api/resources`
**Request body:** `application/json` → `RegisterMaterialResourceRequest` (required)

**Responses:** 200 → `ApiResponseMaterialResourceResponse`


### GET `/api/resources/search`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `q` (query, string, required)
- `agencyId` (query, string(uuid), optional)
- `category` (query, string, optional)
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListMaterialResourceSearchResponse`


### GET `/api/resources/{resourceId}`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMaterialResourceResponse`


### GET `/api/resources/{resourceId}/assignments`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListResourceAssignmentResponse`


### POST `/api/resources/{resourceId}/assignments`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Request body:** `application/json` → `AssignMaterialResourceRequest` (required)

**Responses:** 200 → `ApiResponseMaterialResourceResponse`


### POST `/api/resources/{resourceId}/dispose`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMaterialResourceResponse`


### GET `/api/resources/{resourceId}/location-observations`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListResourceLocationObservationResponse`


### POST `/api/resources/{resourceId}/location-observations`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Request body:** `application/json` → `RecordLocationObservationRequest` (required)

**Responses:** 200 → `ApiResponseResourceLocationObservationResponse`


### GET `/api/resources/{resourceId}/maintenance`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListMaintenanceRecordResponse`


### POST `/api/resources/{resourceId}/maintenance`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Request body:** `application/json` → `RecordMaintenanceRequest` (required)

**Responses:** 200 → `ApiResponseMaterialResourceResponse`


### GET `/api/resources/{resourceId}/network-observations`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListResourceNetworkObservationResponse`


### POST `/api/resources/{resourceId}/network-observations`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Request body:** `application/json` → `RecordNetworkObservationRequest` (required)

**Responses:** 200 → `ApiResponseResourceNetworkObservationResponse`


### GET `/api/resources/{resourceId}/reservations`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListResourceReservationResponse`


### POST `/api/resources/{resourceId}/reservations`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Request body:** `application/json` → `ReserveMaterialResourceRequest` (required)

**Responses:** 200 → `ApiResponseMaterialResourceResponse`


### POST `/api/resources/{resourceId}/reservations/{reservationId}/release`
**Parameters:**
- `resourceId` (path, string(uuid), required)
- `reservationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseMaterialResourceResponse`


### POST `/api/resources/{resourceId}/unassign`
**Parameters:**
- `resourceId` (path, string(uuid), required)

**Request body:** `application/json` → `UnassignMaterialResourceRequest` (optional)

**Responses:** 200 → `ApiResponseMaterialResourceResponse`



## resource-target-controller

### GET `/api/actors/{actorId}/resources/assignments`
**Parameters:**
- `actorId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListResourceAssignmentResponse`


### GET `/api/actors/{actorId}/resources/reservations`
**Parameters:**
- `actorId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListResourceReservationResponse`


### GET `/api/agencies/{agencyId}/resources/assignments`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListResourceAssignmentResponse`


### GET `/api/agencies/{agencyId}/resources/reservations`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListResourceReservationResponse`


### GET `/api/organizations/{organizationId}/resources/assignments`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListResourceAssignmentResponse`


### GET `/api/organizations/{organizationId}/resources/reservations`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListResourceReservationResponse`


### GET `/api/physical-spaces/{spaceId}/resources/assignments`
**Parameters:**
- `spaceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListResourceAssignmentResponse`


### GET `/api/physical-spaces/{spaceId}/resources/reservations`
**Parameters:**
- `spaceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListResourceReservationResponse`



## retroactive-controller

### GET `/api/v1/payroll/retroactive`
**Parameters:**
- `employeeId` (query, string(uuid), optional)
- `organizationId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListRetroactiveResponse`


### POST `/api/v1/payroll/retroactive`
**Request body:** `application/json` → `CalculateRequest` (required)

**Responses:** 200 → `ApiResponseRetroactiveResponse`


### DELETE `/api/v1/payroll/retroactive/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseRetroactiveResponse`


### GET `/api/v1/payroll/retroactive/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseRetroactiveResponse`


### PUT `/api/v1/payroll/retroactive/{id}/apply`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseRetroactiveResponse`



## review-controller

### GET `/api/v1/hrm/reviews`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `periode` (query, string, required)

**Responses:** 200 → `ApiResponseListReviewResponse`


### POST `/api/v1/hrm/reviews`
**Request body:** `application/json` → `CreateReviewRequest` (required)

**Responses:** 200 → `ApiResponseReviewResponse`


### GET `/api/v1/hrm/reviews/employee/{employeeId}`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListReviewResponse`


### PUT `/api/v1/hrm/reviews/objectives/{objectiveId}/evaluate`
**Parameters:**
- `objectiveId` (path, string(uuid), required)

**Request body:** `application/json` → `EvaluateObjectiveRequest` (required)

**Responses:** 200 → `ApiResponseObjectiveResponse`


### GET `/api/v1/hrm/reviews/{reviewId}`
**Parameters:**
- `reviewId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseReviewResponse`


### PUT `/api/v1/hrm/reviews/{reviewId}/acknowledge`
**Parameters:**
- `reviewId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseReviewResponse`


### PUT `/api/v1/hrm/reviews/{reviewId}/finalize`
**Parameters:**
- `reviewId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseReviewResponse`


### GET `/api/v1/hrm/reviews/{reviewId}/objectives`
**Parameters:**
- `reviewId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListObjectiveResponse`


### POST `/api/v1/hrm/reviews/{reviewId}/objectives`
**Parameters:**
- `reviewId` (path, string(uuid), required)

**Request body:** `application/json` → `AddObjectiveRequest` (required)

**Responses:** 200 → `ApiResponseObjectiveResponse`


### PUT `/api/v1/hrm/reviews/{reviewId}/submit`
**Parameters:**
- `reviewId` (path, string(uuid), required)

**Request body:** `application/json` → `SubmitReviewRequest` (required)

**Responses:** 200 → `ApiResponseReviewResponse`



## review-self-service-controller

### PUT `/api/v1/hrm/reviews/me/{reviewId}/acknowledge`
**Parameters:**
- `reviewId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseReviewResponse`



## rh-kpi-controller

### GET `/api/v1/hrm/kpi`
**Parameters:**
- `orgId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListRhKpiSnapshotResponse`


### POST `/api/v1/hrm/kpi`
**Request body:** `application/json` → `CreateRhKpiSnapshotRequest` (required)

**Responses:** 200 → `ApiResponseRhKpiSnapshotResponse`


### GET `/api/v1/hrm/kpi/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseRhKpiSnapshotResponse`



## role-controller

### GET `/api/roles`
**Responses:** 200 → `RoleResponse[]`


### POST `/api/roles`
**Request body:** `application/json` → `CreateRoleRequest` (required)

**Responses:** 200 → `ApiResponseRoleResponse`


### GET `/api/roles/assignments`
**Parameters:**
- `userId` (query, string(uuid), required)

**Responses:** 200 → `UserRoleAssignmentResponse[]`


### POST `/api/roles/assignments`
**Request body:** `application/json` → `AssignRoleToUserRequest` (required)

**Responses:** 200 → `ApiResponseUserRoleAssignmentResponse`


### DELETE `/api/roles/assignments/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 204


### POST `/api/roles/solution`
**Request body:** `application/json` → `CreateRoleRequest` (required)

**Responses:** 200 → `ApiResponseRoleResponse`


### POST `/api/roles/solution/assignments`
**Request body:** `application/json` → `AssignRoleToUserRequest` (required)

**Responses:** 200 → `ApiResponseUserRoleAssignmentResponse`


### DELETE `/api/roles/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 204


### GET `/api/roles/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `RoleResponse`



## sales-agent-commission-controller

### GET `/api/sales-agents/{salesAgentId}/commissions`
**Parameters:**
- `salesAgentId` (path, string(uuid), required)
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListSalesAgentCommissionResponse`


### POST `/api/sales-agents/{salesAgentId}/commissions/{commissionId}/pay`
**Parameters:**
- `salesAgentId` (path, string(uuid), required)
- `commissionId` (path, string(uuid), required)

**Request body:** `application/json` → `PayCommissionRequest` (required)

**Responses:** 200 → `ApiResponseSalesAgentCommissionResponse`



## sales-agent-controller

### GET `/api/sales-agents`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `prospect` (query, boolean, optional)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### POST `/api/sales-agents`
**Request body:** `application/json` → `CreateCommercialThirdPartyRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/sales-agents/by-accounting-account/{accountingAccount}`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `accountingAccount` (path, string, required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/sales-agents/by-bank-account/{bankAccountNumber}`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `bankAccountNumber` (path, string, required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/sales-agents/search`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `q` (query, string, required)
- `segment` (query, string, optional)
- `minimumQualificationScore` (query, integer(int32), optional)
- `active` (query, boolean, optional)
- `followUpStatus` (query, string, optional)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListThirdPartySearchResponse`


### GET `/api/sales-agents/statistics`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyStatisticsResponse`


### GET `/api/sales-agents/without-accounting-account`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### GET `/api/sales-agents/without-bank-account`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### DELETE `/api/sales-agents/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/sales-agents/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/sales-agents/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateThirdPartyRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/sales-agents/{thirdPartyId}/accounting-account`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `string` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/sales-agents/{thirdPartyId}/activate`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/sales-agents/{thirdPartyId}/bank-account`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `string` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/sales-agents/{thirdPartyId}/bank-accounts`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListThirdPartyBankAccountResponse`


### POST `/api/sales-agents/{thirdPartyId}/bank-accounts`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyBankAccountRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyBankAccountResponse`


### DELETE `/api/sales-agents/{thirdPartyId}/bank-accounts/{bankAccountId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)
- `bankAccountId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PATCH `/api/sales-agents/{thirdPartyId}/bank-accounts/{bankAccountId}/set-primary`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)
- `bankAccountId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PATCH `/api/sales-agents/{thirdPartyId}/deactivate`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/sales-agents/{thirdPartyId}/follow-up/complete`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyFollowUpRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/sales-agents/{thirdPartyId}/follow-up/schedule`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyFollowUpRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/sales-agents/{thirdPartyId}/qualification`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyQualificationRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### POST `/api/sales-agents/{thirdPartyId}/resend-credentials`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/sales-agents/{thirdPartyId}/score/recompute`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`



## sales-controller

### GET `/api/sales/orders`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `salesAgentThirdPartyId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListSalesOrderResponse`


### POST `/api/sales/orders`
**Request body:** `application/json` → `CreateSalesOrderRequest` (required)

**Responses:** 200 → `ApiResponseSalesOrderResponse`


### DELETE `/api/sales/orders/{orderId}`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/sales/orders/{orderId}`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSalesOrderResponse`


### PATCH `/api/sales/orders/{orderId}`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Request body:** `application/json` → `CreateSalesOrderRequest` (required)

**Responses:** 200 → `ApiResponseSalesOrderResponse`


### POST `/api/sales/orders/{orderId}/cancel`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSalesOrderResponse`


### POST `/api/sales/orders/{orderId}/confirm`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSalesOrderResponse`


### POST `/api/sales/orders/{orderId}/returns`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Request body:** `application/json` → `RegisterSalesReturnRequest` (required)

**Responses:** 200 → `ApiResponseSalesReturnResponse`



## scoped-resource-controller

### GET `/api/organizations/{organizationId}/agencies/{agencyId}/resources`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)
- `category` (query, string, optional)
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListMaterialResourceResponse`


### POST `/api/organizations/{organizationId}/agencies/{agencyId}/resources`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `AgencyScopedResourceRequest` (required)

**Responses:** 200 → `ApiResponseMaterialResourceResponse`


### GET `/api/organizations/{organizationId}/agencies/{agencyId}/resources/search`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `agencyId` (path, string(uuid), required)
- `q` (query, string, required)
- `category` (query, string, optional)
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListMaterialResourceSearchResponse`


### GET `/api/organizations/{organizationId}/resources`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `category` (query, string, optional)
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListMaterialResourceResponse`


### POST `/api/organizations/{organizationId}/resources`
**Parameters:**
- `organizationId` (path, string(uuid), required)

**Request body:** `application/json` → `OrganizationScopedResourceRequest` (required)

**Responses:** 200 → `ApiResponseMaterialResourceResponse`


### GET `/api/organizations/{organizationId}/resources/search`
**Parameters:**
- `organizationId` (path, string(uuid), required)
- `q` (query, string, required)
- `category` (query, string, optional)
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListMaterialResourceSearchResponse`


### GET `/api/warehouses/{warehouseId}/resources`
**Parameters:**
- `warehouseId` (path, string(uuid), required)
- `category` (query, string, optional)
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListMaterialResourceResponse`


### POST `/api/warehouses/{warehouseId}/resources`
**Parameters:**
- `warehouseId` (path, string(uuid), required)

**Request body:** `application/json` → `WarehouseScopedResourceRequest` (required)

**Responses:** 200 → `ApiResponseMaterialResourceResponse`


### GET `/api/warehouses/{warehouseId}/resources/search`
**Parameters:**
- `warehouseId` (path, string(uuid), required)
- `q` (query, string, required)
- `category` (query, string, optional)
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListMaterialResourceSearchResponse`



## search-reindex-controller

### GET `/api/administration/search/reindex`
**Responses:** 200 → `ApiResponseSetString`


### POST `/api/administration/search/reindex`
**Parameters:**
- `types` (query, string[], optional)

**Responses:** 200 → `ApiResponseMapStringObject`


### GET `/api/administration/search/reindex/status`
**Responses:** 200 → `ApiResponseMapStringObject`



## security-overview-controller

### GET `/api/auth/me/security`
**Responses:** 200 → `ApiResponseSecurityOverview`


### GET `/api/auth/me/security/activity`
**Parameters:**
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListSecurityEvent`



## sellable-product-controller

### GET `/api/product-core/sellable-products`
**Parameters:**
- `organizationId` (query, string(uuid), optional)
- `familyCode` (query, string, optional)
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListSellableProduct`


### POST `/api/product-core/sellable-products`
**Request body:** `application/json` → `ProvisionSellableProductRequest` (required)

**Responses:** 200 → `ApiResponseMapStringUUID`


### GET `/api/product-core/sellable-products/search`
**Parameters:**
- `organizationId` (query, string(uuid), optional)
- `q` (query, string, optional)
- `familyCode` (query, string, optional)
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListProductSearchResult`


### GET `/api/product-core/sellable-products/{productId}`
**Parameters:**
- `productId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSellableProduct`


### PUT `/api/product-core/sellable-products/{productId}`
**Parameters:**
- `productId` (path, string(uuid), required)

**Request body:** `application/json` → `ReviseSellableProductRequest` (required)

**Responses:** 200 → `ApiResponseSellableProduct`



## service-bundle-controller

### POST `/api/service-bundles/checkout`
**Request body:** `application/json` → `ServiceBundleCheckoutRequest` (required)

**Responses:** 200 → `ApiResponseServiceBundleCheckoutResponse`


### GET `/api/service-bundles/orders`
**Parameters:**
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListServiceBundleOrderResponse`


### GET `/api/service-bundles/orders/{orderId}`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseServiceBundleOrderResponse`


### POST `/api/service-bundles/orders/{orderId}/refresh`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseServiceBundleOrderResponse`


### POST `/api/service-bundles/quote`
**Request body:** `application/json` → `ServiceBundleQuoteRequest` (required)

**Responses:** 200 → `ApiResponseServiceBundleQuoteResponse`


### POST `/api/service-bundles/wallet-checkout`
**Request body:** `application/json` → `WalletCheckoutConfirmRequest` (required)

**Responses:** 200 → `ApiResponseServiceBundleOrderResponse`


### POST `/api/service-bundles/wallet-checkout/challenge`
**Request body:** `application/json` → `ServiceBundleQuoteRequest` (required)

**Responses:** 200 → `ApiResponseWalletCheckoutChallengeResponse`


### GET `/api/service-pricing`
**Responses:** 200 → `ApiResponseListServicePriceResponse`



## service-composition-controller

### POST `/api/product-core/services`
**Request body:** `application/json` → `CreateRequest` (required)

**Responses:** 200 → `ApiResponseServiceView`


### POST `/api/product-core/services/{id}/product-requirements`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `ProductReqRequest` (required)

**Responses:** 200 → `ApiResponseUUID`


### POST `/api/product-core/services/{id}/resource-requirements`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `ResourceReqRequest` (required)

**Responses:** 200 → `ApiResponseUUID`


### GET `/api/product-core/services/{id}/sub-services`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListSubServiceView`


### POST `/api/product-core/services/{id}/sub-services`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `SubServiceRequest` (required)

**Responses:** 200 → `ApiResponseUUID`



## service-execution-controller

### POST `/api/product-core/service-executions`
**Request body:** `application/json` → `CreateRequest` (required)

**Responses:** 200 → `ApiResponseExecutionView`


### POST `/api/product-core/service-executions/{id}/allocations`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `AllocateRequest` (required)

**Responses:** 200 → `ApiResponseUUID`


### POST `/api/product-core/service-executions/{id}/complete`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `CompleteRequest` (required)

**Responses:** 200 → `ApiResponseExecutionView`


### POST `/api/product-core/service-executions/{id}/consumptions`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `ConsumptionRequest` (required)

**Responses:** 200 → `ApiResponseUUID`


### POST `/api/product-core/service-executions/{id}/start`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `StartRequest` (required)

**Responses:** 200 → `ApiResponseExecutionView`



## session-tokens-controller

### POST `/api/auth/logout`
**Parameters:**
- `Authorization` (header, string, optional)

**Request body:** `application/json` → `RefreshTokenRequest` (optional)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/auth/refresh`
**Request body:** `application/json` → `RefreshTokenRequest` (required)

**Responses:** 200 → `ApiResponseRefreshTokenResponse`


### POST `/api/auth/sync-token`
**Parameters:**
- `Authorization` (header, string, optional)
- `X-Client-Id` (header, string, optional)

**Responses:** 200 → `ApiResponseSyncTokenResponse`



## settings-controller

### GET `/api/settings/document-sequences`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListDocumentSequenceResponse`


### POST `/api/settings/document-sequences`
**Request body:** `application/json` → `UpsertDocumentSequenceRequest` (required)

**Responses:** 200 → `ApiResponseDocumentSequenceResponse`



## settlement-controller

### POST `/api/payments/cash-collections`
**Request body:** `application/json` → `CashCollectionRequest` (required)

**Responses:** 200 → `ApiResponseCashCollectionResponse`


### GET `/api/payments/cash-collections/outstanding`
**Parameters:**
- `courierWalletId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListCashCollectionResponse`


### GET `/api/payments/cash-collections/{collectionId}`
**Parameters:**
- `collectionId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCashCollectionResponse`


### POST `/api/payments/cash-collections/{collectionId}/cancel`
**Parameters:**
- `collectionId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCashCollectionResponse`


### POST `/api/payments/cash-collections/{collectionId}/collected`
**Parameters:**
- `collectionId` (path, string(uuid), required)

**Request body:** `application/json` → `AmountRequest` (required)

**Responses:** 200 → `ApiResponseCashCollectionResponse`


### POST `/api/payments/cash-collections/{collectionId}/correction`
**Parameters:**
- `collectionId` (path, string(uuid), required)

**Request body:** `application/json` → `AmountRequest` (required)

**Responses:** 200 → `ApiResponseCashCollectionResponse`


### POST `/api/payments/cash-collections/{collectionId}/remit`
**Parameters:**
- `collectionId` (path, string(uuid), required)

**Request body:** `application/json` → `RemitRequest` (required)

**Responses:** 200 → `ApiResponseCashCollectionResponse`


### POST `/api/payments/cash-collections/{collectionId}/remit/challenge`
**Parameters:**
- `collectionId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseChallengeResponse`


### GET `/api/payments/compensation-fund`
**Responses:** 200 → `ApiResponseFundResponse`


### POST `/api/payments/compensations`
**Request body:** `application/json` → `CompensationRequest` (required)

**Responses:** 200 → `ApiResponseCompensationResponse`


### GET `/api/payments/escrows`
**Parameters:**
- `subjectType` (query, string, required)
- `subjectId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseEscrowResponse`


### POST `/api/payments/escrows`
**Request body:** `application/json` → `EscrowHoldRequest` (required)

**Responses:** 200 → `ApiResponseEscrowResponse`


### POST `/api/payments/escrows/challenge`
**Request body:** `application/json` → `EscrowHoldRequest` (required)

**Responses:** 200 → `ApiResponseChallengeResponse`


### GET `/api/payments/escrows/{escrowId}`
**Parameters:**
- `escrowId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseEscrowResponse`


### POST `/api/payments/escrows/{escrowId}/decision`
**Parameters:**
- `escrowId` (path, string(uuid), required)

**Request body:** `application/json` → `DecisionRequest` (required)

**Responses:** 200 → `ApiResponseEscrowResponse`


### POST `/api/payments/escrows/{escrowId}/freeze`
**Parameters:**
- `escrowId` (path, string(uuid), required)

**Request body:** `application/json` → `ReasonRequest` (optional)

**Responses:** 200 → `ApiResponseEscrowResponse`


### POST `/api/payments/escrows/{escrowId}/refund`
**Parameters:**
- `escrowId` (path, string(uuid), required)

**Request body:** `application/json` → `ReasonRequest` (optional)

**Responses:** 200 → `ApiResponseEscrowResponse`


### POST `/api/payments/escrows/{escrowId}/release`
**Parameters:**
- `escrowId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseEscrowResponse`


### POST `/api/payments/escrows/{escrowId}/unfreeze`
**Parameters:**
- `escrowId` (path, string(uuid), required)

**Request body:** `application/json` → `ReasonRequest` (optional)

**Responses:** 200 → `ApiResponseEscrowResponse`



## skill-controller

### GET `/api/v1/hrm/skills`
**Responses:** 200 → `ApiResponseListSkillResponse`


### POST `/api/v1/hrm/skills`
**Request body:** `application/json` → `CreateSkillRequest` (required)

**Responses:** 200 → `ApiResponseSkillResponse`


### GET `/api/v1/hrm/skills/employee-skills`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListEmployeeSkillResponse`


### POST `/api/v1/hrm/skills/employee-skills`
**Request body:** `application/json` → `CreateEmployeeSkillRequest` (required)

**Responses:** 200 → `ApiResponseEmployeeSkillResponse`


### GET `/api/v1/hrm/skills/employees/{employeeId}/skills`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListEmployeeSkillResponse`


### GET `/api/v1/hrm/skills/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSkillResponse`


### GET `/api/v1/hrm/skills/{skillId}/employee-skills`
**Parameters:**
- `skillId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListEmployeeSkillResponse`



## social-declaration-controller

### GET `/api/v1/hrm/declarations`
**Parameters:**
- `orgId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListSocialDeclarationResponse`


### POST `/api/v1/hrm/declarations`
**Request body:** `application/json` → `CreateSocialDeclarationRequest` (required)

**Responses:** 200 → `ApiResponseSocialDeclarationResponse`


### GET `/api/v1/hrm/declarations/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSocialDeclarationResponse`


### PUT `/api/v1/hrm/declarations/{id}/acknowledge`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSocialDeclarationResponse`


### PUT `/api/v1/hrm/declarations/{id}/generate`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `GenerateRequest` (required)

**Responses:** 200 → `ApiResponseSocialDeclarationResponse`


### PUT `/api/v1/hrm/declarations/{id}/submit`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSocialDeclarationResponse`



## solution-permission-controller

### POST `/api/permissions/solution`
**Request body:** `application/json` → `DeclareSolutionPermissionsRequest` (required)

**Responses:** 200 → `ApiResponseInteger`



## statement-line-controller

### POST `/api/banking/statement-lines/{lineId}/ignore`
**Parameters:**
- `lineId` (path, string(uuid), required)

**Request body:** `application/json` → `ReasonRequest` (optional)

**Responses:** 200 → `ApiResponseStatementLineResponse`


### POST `/api/banking/statement-lines/{lineId}/reopen`
**Parameters:**
- `lineId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseStatementLineResponse`


### POST `/api/treasury/statement-lines/{lineId}/ignore`
**Parameters:**
- `lineId` (path, string(uuid), required)

**Request body:** `application/json` → `ReasonRequest` (optional)

**Responses:** 200 → `ApiResponseStatementLineResponse`


### POST `/api/treasury/statement-lines/{lineId}/reopen`
**Parameters:**
- `lineId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseStatementLineResponse`



## step-loss-controller

### GET `/api/manufacturing/production-orders/{orderId}/losses`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListStepLossResponse`


### POST `/api/manufacturing/production-orders/{orderId}/losses`
**Parameters:**
- `orderId` (path, string(uuid), required)

**Request body:** `application/json` → `StepLossRequest` (required)

**Responses:** 200 → `ApiResponseStepLossResponse`



## stock-ledger-controller

### GET `/api/stock/balances`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `productId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseStockBalanceResponse`


### GET `/api/stock/balances/agency`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListStockBalanceResponse`


### GET `/api/stock/movements`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `productId` (query, string(uuid), required)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseObject`


### POST `/api/stock/movements`
**Request body:** `application/json` → `RecordMovementRequest` (required)

**Responses:** 200 → `ApiResponseStockMovementResponse`


### GET `/api/stock/movements/agency`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseObject`



## stock-lot-controller

### GET `/api/stock/lots`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `productId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListLotStockResponse`


### PUT `/api/stock/lots/placements`
**Request body:** `application/json` → `PlaceLotRequest` (required)

**Responses:** 200 → `ApiResponseListLotStockResponse`


### GET `/api/stock/lots/trace`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `referenceType` (query, string, required)
- `referenceId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListLotMovementResponse`


### GET `/api/stock/lots/{lotId}`
**Parameters:**
- `lotId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseLotHistoryResponse`


### PUT `/api/stock/lots/{lotId}/quality`
**Parameters:**
- `lotId` (path, string(uuid), required)

**Request body:** `application/json` → `LotQualityRequest` (required)

**Responses:** 200 → `ApiResponseLotResponse`



## stock-movement-correction-controller

### GET `/api/stock/movements/{movementId}/corrections`
**Parameters:**
- `movementId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListCorrectionResponse`


### POST `/api/stock/movements/{movementId}/corrections`
**Parameters:**
- `movementId` (path, string(uuid), required)

**Request body:** `application/json` → `CorrectMovementRequest` (required)

**Responses:** 200 → `ApiResponseCorrectionResponse`



## stock-product-location-controller

### GET `/api/stock/locations`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListProductLocationResponse`


### PUT `/api/stock/locations`
**Request body:** `application/json` → `SetProductLocationRequest` (required)

**Responses:** 200 → `ApiResponseProductLocationResponse`



## stock-reservation-controller

### POST `/api/stock/reservations`
**Request body:** `application/json` → `ReserveStockRequest` (required)

**Responses:** 200 → `ApiResponseStockReservationResponse`


### POST `/api/stock/reservations/{reservationId}/release`
**Parameters:**
- `reservationId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseStockReservationResponse`



## stock-sales-controller

### POST `/api/stock/issues`
**Request body:** `application/json` → `IssueToCustomerRequest` (required)

**Responses:** 200 → `ApiResponseStockMovementResponse`



## stock-showcase-controller

### GET `/api/stock/showcase`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListShowcasedProductResponse`


### PUT `/api/stock/showcase`
**Request body:** `application/json` → `ShowcaseRequest` (required)

**Responses:** 200 → `ApiResponseShowcasedProductResponse`


### DELETE `/api/stock/showcase/{productId}`
**Parameters:**
- `productId` (path, string(uuid), required)
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`



## stock-supply-controller

### POST `/api/stock/receipts`
**Request body:** `application/json` → `ReceiveFromSupplierRequest` (required)

**Responses:** 200 → `ApiResponseStockMovementResponse`



## stock-transfer-controller

### GET `/api/stock/transfers`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListStockTransferResponse`


### POST `/api/stock/transfers`
**Request body:** `application/json` → `RequestTransferRequest` (required)

**Responses:** 200 → `ApiResponseStockTransferResponse`


### POST `/api/stock/transfers/{transferId}/amend`
**Parameters:**
- `transferId` (path, string(uuid), required)

**Request body:** `application/json` → `AmendTransferRequest` (required)

**Responses:** 200 → `ApiResponseStockTransferResponse`


### POST `/api/stock/transfers/{transferId}/cancel`
**Parameters:**
- `transferId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseStockTransferResponse`


### POST `/api/stock/transfers/{transferId}/receive`
**Parameters:**
- `transferId` (path, string(uuid), required)

**Request body:** `application/json` → `ReceiveTransferRequest` (optional)

**Responses:** 200 → `ApiResponseStockTransferResponse`


### POST `/api/stock/transfers/{transferId}/ship`
**Parameters:**
- `transferId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseStockTransferResponse`



## stock-transfer-correction-controller

### GET `/api/stock/transfers/{transferId}/corrections`
**Parameters:**
- `transferId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListCorrectionResponse`


### POST `/api/stock/transfers/{transferId}/corrections`
**Parameters:**
- `transferId` (path, string(uuid), required)

**Request body:** `application/json` → `CorrectTransferRequest` (required)

**Responses:** 200 → `ApiResponseCorrectionResponse`



## stock-transformation-controller

### GET `/api/stock/transformations`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListStockTransformationResponse`


### POST `/api/stock/transformations`
**Request body:** `application/json` → `TransformStockRequest` (required)

**Responses:** 200 → `ApiResponseStockTransformationResponse`



## supplier-controller

### GET `/api/product-core/suppliers`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListSupplierView`


### POST `/api/product-core/suppliers`
**Request body:** `application/json` → `RegisterRequest` (required)

**Responses:** 200 → `ApiResponseSupplierView`


### POST `/api/product-core/suppliers/{supplierId}/approve`
**Parameters:**
- `supplierId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSupplierView`


### PUT `/api/product-core/suppliers/{supplierId}/lead-time`
**Parameters:**
- `supplierId` (path, string(uuid), required)

**Request body:** `application/json` → `LeadTimeRequest` (required)

**Responses:** 200 → `ApiResponseSupplierView`


### POST `/api/product-core/suppliers/{supplierId}/suspend`
**Parameters:**
- `supplierId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseSupplierView`


### GET `/api/suppliers`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `prospect` (query, boolean, optional)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### POST `/api/suppliers`
**Request body:** `application/json` → `CreateCommercialThirdPartyRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/suppliers/by-accounting-account/{accountingAccount}`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `accountingAccount` (path, string, required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/suppliers/by-bank-account/{bankAccountNumber}`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `bankAccountNumber` (path, string, required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/suppliers/search`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `q` (query, string, required)
- `segment` (query, string, optional)
- `minimumQualificationScore` (query, integer(int32), optional)
- `active` (query, boolean, optional)
- `followUpStatus` (query, string, optional)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListThirdPartySearchResponse`


### GET `/api/suppliers/statistics`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyStatisticsResponse`


### GET `/api/suppliers/without-accounting-account`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### GET `/api/suppliers/without-bank-account`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### DELETE `/api/suppliers/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/suppliers/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/suppliers/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateThirdPartyRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/suppliers/{thirdPartyId}/accounting-account`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `string` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/suppliers/{thirdPartyId}/activate`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/suppliers/{thirdPartyId}/bank-account`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `string` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/suppliers/{thirdPartyId}/bank-accounts`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListThirdPartyBankAccountResponse`


### POST `/api/suppliers/{thirdPartyId}/bank-accounts`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyBankAccountRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyBankAccountResponse`


### DELETE `/api/suppliers/{thirdPartyId}/bank-accounts/{bankAccountId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)
- `bankAccountId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PATCH `/api/suppliers/{thirdPartyId}/bank-accounts/{bankAccountId}/set-primary`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)
- `bankAccountId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PATCH `/api/suppliers/{thirdPartyId}/deactivate`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/suppliers/{thirdPartyId}/follow-up/complete`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyFollowUpRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/suppliers/{thirdPartyId}/follow-up/schedule`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyFollowUpRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/suppliers/{thirdPartyId}/qualification`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyQualificationRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### POST `/api/suppliers/{thirdPartyId}/resend-credentials`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/suppliers/{thirdPartyId}/score/recompute`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`



## system-audit-controller

### GET `/api/system-audits/integrity-check`
**Parameters:**
- `from` (query, string(date-time), optional)
- `to` (query, string(date-time), optional)
- `maxScan` (query, integer(int32), optional)
- `organizationId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseIntegrityReport`


### GET `/api/system-audits/me`
**Parameters:**
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListSystemAuditResponse`


### GET `/api/system-audits/organization`
**Parameters:**
- `limit` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListSystemAuditResponse`


### GET `/api/system-audits/organization/search`
**Parameters:**
- `action` (query, string, optional)
- `actorUserId` (query, string(uuid), optional)
- `from` (query, string(date-time), optional)
- `to` (query, string(date-time), optional)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)
- `organizationId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseAuditPage`



## tag-controller

### GET `/api/v1/education/tags`
Récupérer tous les tags

**Responses:** 200 → `TagEntity[]`; 500 → `TagEntity[]`


### POST `/api/v1/education/tags`
Créer un nouveau tag 

**Request body:** `application/json` → `TagCreateDTO` (required)

**Responses:** 201 → `TagEntity`; 400 → `TagEntity`


### GET `/api/v1/education/tags/{tagId}`
Récupérer un tag par ID

**Parameters:**
- `tagId` (path, string, required)

**Responses:** 200 → `TagEntity`; 404 → `TagEntity`


### PUT `/api/v1/education/tags/{tagId}`
Mettre à jour un tag existant

**Parameters:**
- `tagId` (path, string, required)

**Request body:** `application/json` → `TagCreateDTO` (required)

**Responses:** 200 → `TagEntity`; 400 → `TagEntity`; 404 → `TagEntity`



## tax-bracket-admin-controller

### GET `/api/v1/payroll/tax-brackets`
**Parameters:**
- `countryCode` (query, string, required)

**Responses:** 200 → `ApiResponseListTaxBracketTableResponse`


### POST `/api/v1/payroll/tax-brackets`
**Request body:** `application/json` → `CreateTaxBracketTableRequest` (required)

**Responses:** 200 → `ApiResponseTaxBracketTableResponse`


### DELETE `/api/v1/payroll/tax-brackets/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTaxBracketTableResponse`


### GET `/api/v1/payroll/tax-brackets/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTaxBracketTableResponse`


### PUT `/api/v1/payroll/tax-brackets/{id}/activate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTaxBracketTableResponse`



## tax-controller

### GET `/api/accounting/taxes`
**Parameters:**
- `onlyActive` (query, boolean, optional)

**Responses:** 200 → `Tax[]`


### POST `/api/accounting/taxes`
**Request body:** `application/json` → `Tax` (required)

**Responses:** 200 → `Tax`


### DELETE `/api/accounting/taxes/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200


### GET `/api/accounting/taxes/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `Tax`


### PUT `/api/accounting/taxes/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `Tax` (required)

**Responses:** 200 → `Tax`



## third-party-address-book-controller

### GET `/api/third-parties/{thirdPartyId}/addresses`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListAddressResponse`


### POST `/api/third-parties/{thirdPartyId}/addresses`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `NestedAddressRequest` (required)

**Responses:** 200 → `ApiResponseAddressResponse`


### DELETE `/api/third-parties/{thirdPartyId}/addresses/{addressId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)
- `addressId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/third-parties/{thirdPartyId}/contacts`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListContactResponse`


### POST `/api/third-parties/{thirdPartyId}/contacts`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `NestedContactRequest` (required)

**Responses:** 200 → `ApiResponseContactResponse`


### DELETE `/api/third-parties/{thirdPartyId}/contacts/{contactId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)
- `contactId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`



## third-party-controller

### GET `/api/third-parties`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `role` (query, string, optional)
- `prospect` (query, boolean, optional)

**Responses:** 200 → `ApiResponseListThirdPartyResponse`


### POST `/api/third-parties`
**Request body:** `application/json` → `CreateThirdPartyRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### GET `/api/third-parties/search`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `q` (query, string, required)
- `role` (query, string, optional)
- `prospect` (query, boolean, optional)
- `segment` (query, string, optional)
- `minimumQualificationScore` (query, integer(int32), optional)
- `active` (query, boolean, optional)
- `followUpStatus` (query, string, optional)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponseListThirdPartySearchResponse`


### DELETE `/api/third-parties/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### GET `/api/third-parties/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/third-parties/{thirdPartyId}`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateThirdPartyRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/third-parties/{thirdPartyId}/follow-up/complete`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyFollowUpRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/third-parties/{thirdPartyId}/follow-up/schedule`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyFollowUpRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### PATCH `/api/third-parties/{thirdPartyId}/qualification`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Request body:** `application/json` → `ThirdPartyQualificationRequest` (required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`


### POST `/api/third-parties/{thirdPartyId}/score/recompute`
**Parameters:**
- `thirdPartyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseThirdPartyResponse`



## tier-portal-billing-controller

### GET `/api/v1/portal/billing/documents`
**Parameters:**
- `type` (query, string, required)

**Responses:** 200 → `CommercialDocumentView[]`


### GET `/api/v1/portal/billing/payments`
**Responses:** 200 → `PaymentView[]`



## timesheet-controller

### GET `/api/v1/hrm/timesheets`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `periode` (query, string, required)

**Responses:** 200 → `ApiResponseListTimesheetResponse`


### POST `/api/v1/hrm/timesheets`
**Request body:** `application/json` → `CreateTimesheetRequest` (required)

**Responses:** 200 → `ApiResponseTimesheetResponse`


### GET `/api/v1/hrm/timesheets/employee/{employeeId}`
**Parameters:**
- `employeeId` (path, string(uuid), required)
- `periode` (query, string, required)

**Responses:** 200 → `ApiResponseListTimesheetResponse`


### GET `/api/v1/hrm/timesheets/{timesheetId}`
**Parameters:**
- `timesheetId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTimesheetResponse`


### PUT `/api/v1/hrm/timesheets/{timesheetId}/reject`
**Parameters:**
- `timesheetId` (path, string(uuid), required)

**Request body:** `application/json` → `RejectTimesheetRequest` (required)

**Responses:** 200 → `ApiResponseTimesheetResponse`


### PUT `/api/v1/hrm/timesheets/{timesheetId}/submit`
**Parameters:**
- `timesheetId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTimesheetResponse`


### PUT `/api/v1/hrm/timesheets/{timesheetId}/validate`
**Parameters:**
- `timesheetId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTimesheetResponse`



## traceability-controller

### POST `/api/product-core/traceability/genealogy`
**Request body:** `application/json` → `GenealogyRequest` (required)

**Responses:** 200 → `ApiResponseUUID`


### POST `/api/product-core/traceability/lots`
**Request body:** `application/json` → `LotRequest` (required)

**Responses:** 200 → `ApiResponseLotView`


### POST `/api/product-core/traceability/lots/{lotId}/quarantine`
**Parameters:**
- `lotId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseLotView`


### POST `/api/product-core/traceability/lots/{lotId}/release`
**Parameters:**
- `lotId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseLotView`


### GET `/api/product-core/traceability/lots/{lotId}/trace-backward`
**Parameters:**
- `lotId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListGenealogyView`


### GET `/api/product-core/traceability/lots/{lotId}/trace-forward`
**Parameters:**
- `lotId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListGenealogyView`



## training-budget-controller

### GET `/api/v1/hrm/training-budgets`
**Parameters:**
- `organizationId` (query, string(uuid), optional)
- `annee` (query, integer(int32), required)

**Responses:** 200 → `ApiResponseListTrainingBudgetResponse`


### POST `/api/v1/hrm/training-budgets`
**Request body:** `application/json` → `CreateTrainingBudgetRequest` (required)

**Responses:** 200 → `ApiResponseTrainingBudgetResponse`


### GET `/api/v1/hrm/training-budgets/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTrainingBudgetResponse`


### PUT `/api/v1/hrm/training-budgets/{id}/engage`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `MontantRequest` (required)

**Responses:** 200 → `ApiResponseTrainingBudgetResponse`


### PUT `/api/v1/hrm/training-budgets/{id}/realiser`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `MontantRequest` (required)

**Responses:** 200 → `ApiResponseTrainingBudgetResponse`



## training-controller

### GET `/api/v1/hrm/trainings`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListTrainingResponse`


### POST `/api/v1/hrm/trainings`
**Request body:** `application/json` → `PlanTrainingRequest` (required)

**Responses:** 200 → `ApiResponseTrainingResponse`


### GET `/api/v1/hrm/trainings/enrollments/employee/{employeeId}`
**Parameters:**
- `employeeId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListEnrollmentResponse`


### PUT `/api/v1/hrm/trainings/enrollments/{enrollmentId}/cancel`
**Parameters:**
- `enrollmentId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseEnrollmentResponse`


### PUT `/api/v1/hrm/trainings/enrollments/{enrollmentId}/complete`
**Parameters:**
- `enrollmentId` (path, string(uuid), required)

**Request body:** `application/json` → `CompleteEnrollmentRequest` (required)

**Responses:** 200 → `ApiResponseEnrollmentResponse`


### GET `/api/v1/hrm/trainings/requests`
**Parameters:**
- `employeeId` (query, string(uuid), optional)
- `organizationId` (query, string(uuid), optional)
- `status` (query, string, optional)

**Responses:** 200 → `ApiResponseListTrainingRequestResponse`


### POST `/api/v1/hrm/trainings/requests`
**Request body:** `application/json` → `TrainingRequestRequest` (required)

**Responses:** 200 → `ApiResponseTrainingRequestResponse`


### PUT `/api/v1/hrm/trainings/requests/{requestId}/approve`
**Parameters:**
- `requestId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTrainingRequestResponse`


### PUT `/api/v1/hrm/trainings/requests/{requestId}/cancel`
**Parameters:**
- `requestId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTrainingRequestResponse`


### PUT `/api/v1/hrm/trainings/requests/{requestId}/reject`
**Parameters:**
- `requestId` (path, string(uuid), required)

**Request body:** `application/json` → `RejectTrainingRequestRequest` (required)

**Responses:** 200 → `ApiResponseTrainingRequestResponse`


### GET `/api/v1/hrm/trainings/{trainingId}`
**Parameters:**
- `trainingId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTrainingResponse`


### PUT `/api/v1/hrm/trainings/{trainingId}/cancel`
**Parameters:**
- `trainingId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTrainingResponse`


### PUT `/api/v1/hrm/trainings/{trainingId}/complete`
**Parameters:**
- `trainingId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTrainingResponse`


### GET `/api/v1/hrm/trainings/{trainingId}/enrollments`
**Parameters:**
- `trainingId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListEnrollmentResponse`


### POST `/api/v1/hrm/trainings/{trainingId}/enrollments`
**Parameters:**
- `trainingId` (path, string(uuid), required)

**Request body:** `application/json` → `EnrollRequest` (required)

**Responses:** 200 → `ApiResponseEnrollmentResponse`


### PUT `/api/v1/hrm/trainings/{trainingId}/start`
**Parameters:**
- `trainingId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTrainingResponse`



## transaction-type-controller

### GET `/api/treasury/transaction-types`
**Responses:** 200 → `ApiResponseListTransactionTypeResponse`


### POST `/api/treasury/transaction-types`
**Request body:** `application/json` → `RegisterTransactionTypeRequest` (required)

**Responses:** 200 → `ApiResponseTransactionTypeResponse`


### GET `/api/treasury/transaction-types/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTransactionTypeResponse`


### PUT `/api/treasury/transaction-types/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateTransactionTypeRequest` (required)

**Responses:** 200 → `ApiResponseTransactionTypeResponse`


### POST `/api/treasury/transaction-types/{id}/activate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTransactionTypeResponse`


### POST `/api/treasury/transaction-types/{id}/deactivate`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseTransactionTypeResponse`



## treasury-access-controller

### GET `/api/banking/access`
**Responses:** 200 → `ApiResponseTreasuryAccessResponse`


### GET `/api/treasury/access`
**Responses:** 200 → `ApiResponseTreasuryAccessResponse`



## treasury-controller

### GET `/api/treasury/bank-accounts`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListBankAccountResponse`


### POST `/api/treasury/bank-accounts`
**Request body:** `application/json` → `RegisterBankAccountRequest` (required)

**Responses:** 200 → `ApiResponseBankAccountResponse`


### GET `/api/treasury/bank-accounts/invoice-settlements`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `invoiceId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseListInvoiceSettlementResponse`


### POST `/api/treasury/bank-accounts/invoice-settlements`
**Request body:** `application/json` → `RegisterInvoiceSettlementRequest` (required)

**Responses:** 200 → `ApiResponseInvoiceSettlementResponse`


### GET `/api/treasury/bank-accounts/invoice-settlements/{settlementId}`
**Parameters:**
- `settlementId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseInvoiceSettlementResponse`


### GET `/api/treasury/bank-accounts/{bankAccountId}`
**Parameters:**
- `bankAccountId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBankAccountResponse`


### GET `/api/treasury/bank-accounts/{bankAccountId}/balance`
**Parameters:**
- `bankAccountId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseBalanceResponse`



## treasury-reference-update-controller

### PUT `/api/banking/bank-categories/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateBankCategoryRequest` (required)

**Responses:** 200 → `ApiResponseBankCategoryResponse`


### PUT `/api/banking/banks/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateBankRequest` (required)

**Responses:** 200 → `ApiResponseBankResponse`


### PUT `/api/treasury/account-types/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateAccountTypeRequest` (required)

**Responses:** 200 → `ApiResponseAccountTypeResponse`


### PUT `/api/treasury/bank-categories/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateBankCategoryRequest` (required)

**Responses:** 200 → `ApiResponseBankCategoryResponse`


### PUT `/api/treasury/banks/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateBankRequest` (required)

**Responses:** 200 → `ApiResponseBankResponse`



## trusted-device-controller

### GET `/api/auth/me/devices`
**Responses:** 200 → `ApiResponseListDeviceResponse`


### POST `/api/auth/me/devices`
**Request body:** `application/json` → `RegisterRequest` (required)

**Responses:** 200 → `ApiResponseDeviceResponse`


### GET `/api/auth/me/devices/pending-approval`
**Responses:** 200 → `ApiResponsePendingResponse`


### POST `/api/auth/me/devices/pending-approval/{approvalId}`
**Parameters:**
- `approvalId` (path, string(uuid), required)

**Request body:** `application/json` → `AnswerRequest` (required)

**Responses:** 200 → `ApiResponseAnswerResponse`


### DELETE `/api/auth/me/devices/{deviceId}`
**Parameters:**
- `deviceId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`



## unit-of-measure-controller

### GET `/api/product-core/units`
**Parameters:**
- `dimension` (query, string, optional)

**Responses:** 200 → `ApiResponseListUomView`


### POST `/api/product-core/units`
**Request body:** `application/json` → `CreateUomRequest` (required)

**Responses:** 200 → `ApiResponseUomView`


### GET `/api/product-core/units/{id}`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseUomView`



## user-controller

### GET `/api/users/me`
**Responses:** 200 → `ApiResponseUserAccountResponse`


### GET `/api/users/me/applications`
**Responses:** 200 → `ApiResponseListApplicationVisitResponse`


### POST `/api/users/me/applications`
**Request body:** `application/json` → `RememberApplicationRequest` (required)

**Responses:** 200 → `ApiResponseApplicationVisitResponse`


### DELETE `/api/users/me/applications/{code}`
**Parameters:**
- `code` (path, string, required)
- `organizationId` (query, string(uuid), optional)

**Responses:** 200 → `ApiResponseVoid`


### PUT `/api/users/me/avatar`
**Request body:** `application/json` → `UpdateAvatarRequest` (required)

**Responses:** 200 → `ApiResponseUserAccountResponse`


### POST `/api/users/me/deactivate`
**Parameters:**
- `Authorization` (header, string, optional)

**Request body:** `application/json` → `DeactivateAccountRequest` (required)

**Responses:** 200 → `ApiResponseVoid`


### POST `/api/users/me/deactivation-challenge`
**Responses:** 200 → `ApiResponseOtpChallengeResponse`


### PUT `/api/users/me/identity-onboarding`
**Request body:** `application/json` → `UpdateIdentityOnboardingRequest` (required)

**Responses:** 200 → `ApiResponseUserAccountResponse`


### PUT `/api/users/me/onboarding`
**Request body:** `application/json` → `UpdateOnboardingRequest` (required)

**Responses:** 200 → `ApiResponseUserAccountResponse`


### PUT `/api/users/me/plan`
**Request body:** `application/json` → `UpdatePlanRequest` (required)

**Responses:** 200 → `ApiResponseUserAccountResponse`



## user-follow-controller

### DELETE `/api/v1/education/follows/{followedId}`
**Parameters:**
- `followedId` (path, string(uuid), required)
- `X-User-Id` (header, string(uuid), required)

**Responses:** 200


### POST `/api/v1/education/follows/{followedId}`
**Parameters:**
- `followedId` (path, string(uuid), required)
- `X-User-Id` (header, string(uuid), required)

**Responses:** 200


### GET `/api/v1/education/follows/{userId}/counts`
**Parameters:**
- `userId` (path, string(uuid), required)
- `X-User-Id` (header, string(uuid), optional)

**Responses:** 200 → `FollowCountsView`


### GET `/api/v1/education/follows/{userId}/followers`
**Parameters:**
- `userId` (path, string(uuid), required)

**Responses:** 200 → `string(uuid)[]`


### GET `/api/v1/education/follows/{userId}/following`
**Parameters:**
- `userId` (path, string(uuid), required)

**Responses:** 200 → `string(uuid)[]`



## user-profile-controller

### GET `/api/v1/education/users/{userId}/profile`
**Parameters:**
- `userId` (path, string(uuid), required)
- `X-User-Id` (header, string(uuid), optional)

**Responses:** 200 → `UserPublicProfile`



## user-sessions-controller

### GET `/api/auth/me/sessions`
**Responses:** 200 → `ApiResponseListSessionResponse`


### POST `/api/auth/me/sessions/close-others`
**Request body:** `application/json` → `RefreshTokenRequest` (optional)

**Responses:** 200 → `ApiResponseClosedCountResponse`


### POST `/api/auth/me/sessions/current`
**Request body:** `application/json` → `RefreshTokenRequest` (optional)

**Responses:** 200 → `ApiResponseSessionResponse`


### DELETE `/api/auth/me/sessions/{sessionId}`
**Parameters:**
- `sessionId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`



## valuation-count-controller

### POST `/api/product-core/valuation/consume`
**Request body:** `application/json` → `ConsumeRequest` (required)

**Responses:** 200 → `ApiResponseBigDecimal`


### POST `/api/product-core/valuation/count-lines/{lineId}/record`
**Parameters:**
- `lineId` (path, string(uuid), required)
- `countedQuantity` (query, number, required)

**Responses:** 200 → `ApiResponseLineView`


### POST `/api/product-core/valuation/counts`
**Request body:** `application/json` → `CountRequest` (required)

**Responses:** 200 → `ApiResponseCountView`


### POST `/api/product-core/valuation/counts/{countId}/approve`
**Parameters:**
- `countId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCountView`


### GET `/api/product-core/valuation/counts/{countId}/lines`
**Parameters:**
- `countId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListLineView`


### POST `/api/product-core/valuation/counts/{countId}/lines`
**Parameters:**
- `countId` (path, string(uuid), required)

**Request body:** `application/json` → `LineRequest` (required)

**Responses:** 200 → `ApiResponseLineView`


### POST `/api/product-core/valuation/counts/{countId}/start`
**Parameters:**
- `countId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseCountView`


### POST `/api/product-core/valuation/layers`
**Request body:** `application/json` → `LayerRequest` (required)

**Responses:** 200 → `ApiResponseUUID`



## wallet-hold-controller

### GET `/api/payments/wallets/{walletId}/holds`
**Parameters:**
- `walletId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseWalletHoldsResponse`



## warehouse-controller

### GET `/api/product-core/warehouses`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListWarehouseView`


### POST `/api/product-core/warehouses`
**Request body:** `application/json` → `CreateRequest` (required)

**Responses:** 200 → `ApiResponseWarehouseView`


### GET `/api/product-core/warehouses/near`
**Parameters:**
- `longitude` (query, number, required)
- `latitude` (query, number, required)
- `radiusMeters` (query, number(double), optional)

**Responses:** 200 → `ApiResponseListWarehouseView`


### PUT `/api/product-core/warehouses/{id}/location`
**Parameters:**
- `id` (path, string(uuid), required)

**Request body:** `application/json` → `GeoRequest` (required)

**Responses:** 200 → `ApiResponseWarehouseView`


### GET `/api/product-core/warehouses/{warehouseId}/locations`
**Parameters:**
- `warehouseId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListLocationView`


### POST `/api/product-core/warehouses/{warehouseId}/locations`
**Parameters:**
- `warehouseId` (path, string(uuid), required)

**Request body:** `application/json` → `LocationRequest` (required)

**Responses:** 200 → `ApiResponseLocationView`


### GET `/api/warehouses`
**Responses:** 200 → `ApiResponseListAgencyResponse`


### POST `/api/warehouses`
**Request body:** `application/json` → `CreateAgencyRequest` (required)

**Responses:** 200 → `ApiResponseAgencyResponse`


### DELETE `/api/warehouses/{warehouseId}`
**Parameters:**
- `warehouseId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseVoid`


### PATCH `/api/warehouses/{warehouseId}`
**Parameters:**
- `warehouseId` (path, string(uuid), required)

**Request body:** `application/json` → `UpdateWarehouseRequest` (required)

**Responses:** 200 → `ApiResponseAgencyResponse`



## warehouse-layout-controller

### GET `/api/spare/warehouses/{agencyId}/layout`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseWarehouseLayoutResponse`


### PUT `/api/spare/warehouses/{agencyId}/layout`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Request body:** `application/json` → `WarehouseLayoutRequest` (required)

**Responses:** 200 → `ApiResponseWarehouseLayoutResponse`



## warehouse-location-controller

### GET `/api/spare/warehouses/products/{productId}/locations`
**Parameters:**
- `productId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListProductLocationResponse`


### GET `/api/spare/warehouses/{agencyId}/product-locations`
**Parameters:**
- `agencyId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseListProductLocationResponse`


### PUT `/api/spare/warehouses/{agencyId}/product-locations/{productId}`
**Parameters:**
- `agencyId` (path, string(uuid), required)
- `productId` (path, string(uuid), required)

**Request body:** `application/json` → `UpsertProductLocationRequest` (required)

**Responses:** 200 → `ApiResponseProductLocationResponse`



## warehouse-transfer-controller

### GET `/api/inventory/transfers`
**Parameters:**
- `organizationId` (query, string(uuid), required)

**Responses:** 200 → `ApiResponseListWarehouseTransferResponse`


### POST `/api/inventory/transfers`
**Request body:** `application/json` → `CreateWarehouseTransferRequest` (required)

**Responses:** 200 → `ApiResponseWarehouseTransferResponse`


### POST `/api/inventory/transfers/{transferId}/complete`
**Parameters:**
- `transferId` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseWarehouseTransferResponse`



## workflow-request-controller

### GET `/api/spare/workflow/requests`
**Parameters:**
- `status` (query, string, optional)
- `type` (query, string, optional)

**Responses:** 200 → `ApiResponseListWorkflowRequestResponse`


### POST `/api/spare/workflow/requests`
**Request body:** `application/json` → `CreateWorkflowRequest` (required)

**Responses:** 200 → `ApiResponseWorkflowRequestResponse`


### POST `/api/spare/workflow/requests/{id}/approve`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseWorkflowRequestResponse`


### POST `/api/spare/workflow/requests/{id}/reject`
**Parameters:**
- `id` (path, string(uuid), required)

**Responses:** 200 → `ApiResponseWorkflowRequestResponse`



## workshop-day-controller

### GET `/api/manufacturing/production-orders/day`
**Parameters:**
- `organizationId` (query, string(uuid), required)
- `agencyId` (query, string(uuid), required)
- `from` (query, string(date-time), required)
- `until` (query, string(date-time), required)
- `resourceId` (query, string(uuid), optional)
- `blockedOnly` (query, boolean, optional)
- `page` (query, integer(int32), optional)
- `size` (query, integer(int32), optional)

**Responses:** 200 → `ApiResponsePagedResultDayOrderResponse`



## Évaluations

### GET `/api/v1/ratings`
Obtenir toutes les évaluations

**Parameters:**
- `scope` (query, string, optional)

**Responses:** 200 → `Ratings[]`


### GET `/api/v1/ratings/hasDisliked`
Vérifie si un utilisateur a disliké

**Parameters:**
- `userId` (query, string(uuid), required)
- `entityId` (query, string(uuid), required)

**Responses:** 200 → `boolean`


### GET `/api/v1/ratings/hasLiked`
Vérifie si un utilisateur a liké

**Parameters:**
- `userId` (query, string(uuid), required)
- `entityId` (query, string(uuid), required)

**Responses:** 200 → `boolean`


### POST `/api/v1/ratings/like-or-dislike`
Donner un like ou un dislike

**Parameters:**
- `userId` (query, string(uuid), required)
- `entityId` (query, string(uuid), required)
- `entityType` (query, string, required)
- `isLike` (query, boolean, required)

**Responses:** 200 → `string`; 400 → `string`


### GET `/api/v1/ratings/most-commented`
Contenu le plus commenté

**Responses:** 200 → `string(uuid)`


### GET `/api/v1/ratings/most-liked`
Contenu le plus liké

**Parameters:**
- `entityType` (query, string, optional)

**Responses:** 200 → `EntityStats`


### POST `/api/v1/ratings/rate-application`
Évaluer 

**Parameters:**
- `userId` (query, string(uuid), required)
- `entityId` (query, string(uuid), optional)
- `entityType` (query, string, optional)
- `score` (query, integer(int32), required)
- `feedback` (query, string, optional)

**Responses:** 200 → `string`


### GET `/api/v1/ratings/totalDislikes`
Obtenir le nombre total de dislikes

**Parameters:**
- `entityId` (query, string(uuid), required)

**Responses:** 200 → `integer(int32)`


### GET `/api/v1/ratings/totalLikes`
Obtenir le nombre total de likes

**Parameters:**
- `entityId` (query, string(uuid), required)

**Responses:** 200 → `integer(int32)`


