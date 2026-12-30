# Journal des corrections de l'audit du 2026-12-25

Exécution de la décision D-355 (toutes les vagues, branche unique `feat/maj-reseau-link-covoiturage-hors-ligne`, rien de poussé).
Légende : **corrigé** = code + test exécuté ; **partiel** = une partie corrigée, le reste indiqué ; **décision** = attend un choix du mainteneur (question posée, registre) ; **DevOps** = relève du déploiement (Savio), consigné dans la spécification de la plateforme d'administration ; **reste** = pas encore traité.

## Vague 0 — fermer les portes

| Constat | Statut | Correction / test |
|---|---|---|
| SEC-001, SEC-025 WebSocket | corrigé | `/ws/**` n'est plus public ; jeton exigé, accès aux sujets par `TopicAccessPolicy` ; `TopicAccessPolicyTest` |
| SEC-002, SEC-003 routes Go héritées, adresses | corrigé | `SelfOrAdmin`, `/api/clients` et `/api/users` retirés (410) ; `LegacyRoutesAccessTest`, `AddressSearchTest` |
| SEC-004 `DeliveryPersonController` | corrigé | permissions `delivery-admin:manage`, soi-même ou administrateur |
| SEC-005 annonces / `X-Client-Id` | corrigé | l'identité du jeton prime, propriétaire vérifié ; `DeliveryControllerTest` |
| SEC-006, REA-001 média | corrigé | propriétaire pris du jeton, taille 10 Mio, lien ≤ 15 min, lecture réservée ; `MediaReadAccessTest` |
| SEC-007, BOOT-001 pièces d'identité | corrigé | octets magiques, zone privée, `StoredFilesController` ; `LocalFileStorageAdapterTest` |
| SEC-008 retrait au relais | corrigé | acteur du jeton ; `InventoryHubStaffTest` |
| SEC-009, IDF-001 catalogue, KYC tiers | corrigé | tenant et propriétaire ; `ProductControllerTenantTest`, `TpKycAccessTest` (permissions dédiées : **décision** en vague 4) |
| SEC-010 coûts de flotte | corrigé | `CostControllerFleetParamsAccessTest` |
| SEC-011 optimisation de tournée | corrigé | ≤ 200 arrêts, validation, authentifié |
| SEC-019 proxys Kernel | corrigé | `KernelHrmGatewayAdapterTest` |
| LMA-002/003/005/008/011/012 Market | partiel | commandes, offres, avis, statistiques, devis, création de fiche : `QuoteRequestSelectionTest`, ITs Market ; restent lectures de campagnes/contrats par client, applicateur hors-ligne |
| LMA-006 identité d'acteur ouverte | corrigé | `ActorIdentityMaskingTest` |
| F4 code de remise sans code, annulation, frais de garde | corrigé | `HandoverCodeGateAdapter`, `RelayDepositServiceTest` |
| LMA-021, LMA-022, LOG-018 | décision | question en vague 4 |

## Vague 1 — exactitude de l'argent

| Constat | Statut | Correction / test |
|---|---|---|
| BIL-001 pourcentages tronqués | corrigé | `DecimalPercentageRulesTest` (2,5 % → 250 sur 10 000, 19,25 %, 0,5 %…) |
| BIL-003 TVA sur un prix déjà payé | corrigé (D-356) | prix convenu = TTC, TVA extraite, émetteur non assujetti sans TVA, étiquettes harmonisées ; `InvoiceVatInclusiveTest`, `InvoiceBillingEventConsumerTest` |
| BIL-004, REA-002, BIL-020 projection des rapports | corrigé | en-tête `X-Yow-Event-Type`, TVA portée par l'événement, plus de taux en dur, erreur → gestionnaire d'erreurs ; `InvoiceEventReportConsumerTest` (la ventilation du rapport par pays reste, voir BIL-020 « reste ») |
| BIL-005 commission à 4 décimales | corrigé | part plateforme exacte transmise ; `SettlementEventPublicationTest` (1 500 → 50,00) |
| BIL-002, BIL-006 (PDF), REA-012, BOOT-006 | corrigé (D-357) | PDF OpenPDF + module média, jamais de fausse clé ; `InvoicePdfTest` |
| BIL-008 | corrigé (2026-12-30) | seul l'échec du PDF est toléré ; transaction courte (séquence + facture + événements), PDF après le commit ; `InvoiceServiceTest` (ordre begin → séquence → événements → commit → pdf, PDF en panne, événements en panne) |
| BIL-009 unicité par livraison | corrigé | index unique conditionnel + relecture sur doublon (`004`) |
| BIL-010 remises | partiel | remise plafonnée au prix, plancher après remises ; `DiscountFloorTest` ; restent code promo saisi et compteurs d'usage (**décision**) |
| BIL-006, BIL-M-005, REA-014, REA-M-001 règlements non enregistrés | corrigé | rapprochement périodique verrouillé + route d'administration ; `SettlementReconciliationTest` |
| IDF-002, REA-008 fidélité | corrigé | débit conditionnel, crédit atomique, un mouvement par facture/livraison ; `LoyaltyServiceTest` + `LoyaltySqlFullStackIT` |
| BIL-007, SEC-018 avoirs | décision | remboursements : question en vague 4 |
| BIL-015 `Money` dupliqué, BIL-013, BIL-012, BIL-011 DSL | reste | |

## Vague 2 — événements, transactions, concurrence (hors CI)

| Constat | Statut | Correction / test |
|---|---|---|
| LMA-001 version Market | corrigé | version relue avant l'écriture ; `MarketPersistenceFullStackIT` |
| REA-003 `@Transactional` Market | corrigé | `marketTransactionManager` ; `MarketPersistenceFullStackIT` (rollback) |
| REA-010 codes de suivi relais | corrigé | `SecureRandom`, 8 caractères, index unique conditionnel ; `TrackingCodeGeneratorTest` |
| SEC-013, BOOT-005, REA-015, LMA-029 adresse cliente | corrigé | `ClientAddress` (n-ième entrée depuis la droite) ; `ClientAddressTest` ; réglage `TNT_NETWORK_TRUSTED_PROXIES` → DevOps |
| SEC-012 JWT `iss`/`aud`, validCheckSum ANY, BOM, gate OBSERVE | reste | |
| CI (BOOT-008, BOOT-026), profil prod, secrets par défaut (BOOT-002, 004, 028, GOFPM-010, SEC-020) | DevOps | spécification d'administration, section « Corrections de l'audit » |

## Vague 3 — bugs, réactif, tests

| Constat | Statut | Correction / test |
|---|---|---|
| F10 `GlobalExceptionHandler` | corrigé | plus de message d'exception renvoyé, référence tracée ; `GlobalExceptionHandlerDatabaseTest` |
| SEC-022 `isSelf` | corrigé | second identifiant testé |
| IDF-007 notations | corrigé | routes d'arbitrage, noteur du jeton |
| IDF-008 dossier KYC jeté | corrigé | stockage, états, pas d'auto-validation ; `ActorKycServiceTest` |
| autres (GOFPM-011, REA-017/018, IDF-003 …) | reste | |

## Compléments des vagues 0 à 3 (lots fusionnés le 2026-12-25)

| Constat | Statut | Correction / test |
|---|---|---|
| IDF-003, IDF-009, IDF-010, IDF-016 | corrigé | évaluateur de permissions, claims `tid`/`actor`/`oid`/`aid` lus avec repli ; `TntPermissionEvaluatorTest`, `SecurityFoundationFullStackIT` |
| IDF-005 | corrigé | scopes `MARKET:*` et `LINK:*` enregistrés ; `PlatformScopeRegistryAlignmentTest` |
| IDF-006 | partiel | journal immuable des créations/rotations/révocations de clés et remplacements de scopes ; restent historique de scopes en table, rétention, tests de hachage |
| IDF-015 | corrigé | cache de statut borné, invalidation par Kafka entre instances ; bascule OBSERVE → ENFORCE laissée au DevOps (D-293) |
| IDF-017, IDF-018, IDF-019, IDF-021, IDF-022, IDF-024 | corrigé | aspect de permission toujours actif, évaluateur sans contexte d'un autre utilisateur, décisions d'organisation de livreurs attribuées à l'administrateur du jeton, adresse client de confiance, adaptateur d'identité réel (`NoOp` plus `@Primary`), `tnt_user_history` en ajout seul (déclencheur) |
| IDF-011, IDF-013 | partiel | filtre tenant et vues publiques déjà en place ; `@Version` non ajouté (changerait la sémantique de `save`) |
| IDF-023 | partiel | javadocs corrigés, aspect d'audit mort supprimé ; restent `PlatformScopeAspect`, table `outbox_entries` |
| IDF-012, IDF-014, IDF-020, IDF-025 | reste | produit ou faible risque |
| SEC-012 | corrigé (désactivé) | contrôle `iss`/`aud` piloté par `tnt.auth.jwt.enforce-issuer-audience` ; `TntJwtValidatorIssuerAudienceTest` |
| SEC-013, REA-026 | partiel | limiteur unique (Redis + repli mémoire) pour suivi public, Link et Go ; quota MAAS de `MapsController` non fait |
| SEC-014, SEC-015 | corrigé | pagination par défaut 100 / max 200 (`ListPaging`, `BoundedListAspect`), `@Valid` sur 123 corps de requête, `TntInputLimits` ; `ListWindowAndInputLimitsFullStackIT` |
| SEC-021, MET-012 | corrigé | `LogMasking` appliqué partout où des données personnelles étaient journalisées ; `LogPersonalDataTest` (balayage des sources) |
| SEC-023, SEC-025 | corrigé | `SCAN` au lieu de `KEYS`, `/uploads/` ignoré ; trames WebSocket bornées (`InboundFrameGuardTest`) |
| MET-006, MET-011 | corrigé | `POST /api/v1/users/me/terms` ; version des conditions exigée (D-377) |
| BIL-007, BIL-011, BIL-012, BIL-013, BIL-017 | corrigé / partiel | avoirs numérotés, DSL et cache du moteur de prix ; BIL-013 : ordre d'invalidation non revérifié |
| BIL-014 | corrigé | rapports comptables locaux en 410 (`RetiredLocalLedgerTest`) |
| BIL-015 | corrigé (2026-12-30) | `CurrencyScale` partagé par les 3 `Money` de facturation ; celui de Market (montants entiers en plus petite unité) aligné : échelle, affichage, arrondi HALF_UP ; `MoneyScaleTest`. Reste un `Money` unique partagé et les quantités de ligne en `double` |
| BIL-016, BIL-021, BIL-022, BIL-030 | corrigé | motif et journal pour les actions manuelles d'argent, facture payée = référence + montant exact, commissions bornées, réponse du Kernel hors des messages client |
| BIL-020, BIL-006 | partiel | export CSV sans injection de formule ; file des cas d'argent + compteur `tnt.wallet.exceptions.total` ; restent rapports alimentés par les règlements réels |
| BOOT-003, BOOT-007, BOOT-015, BOOT-029, BOOT-017 | corrigé | `X-Request-Id` assaini et renvoyé, contexte tenant dans les journaux, rétention d'idempotence 35 j |
| BOOT-009, BOOT-014, BOOT-016, BOOT-031 | corrigé / partiel | BOM aligné (`DependencyAlignmentTest`), règles ArchUnit (couches i18n/chat/legacy, cycles, blocage), compteurs morts supprimés + règles d'alerte Prometheus, un seul `SolutionContext` |
| BOOT-011 | corrigé | relais RH et documents hérités bornés (`KernelHrmGatewayAdapterProxyTest`, `KernelLegacyDocumentGatewayAdapterProxyTest`) ; le module documents hérités n'est pas assemblé dans l'application aujourd'hui |
| BOOT-012 | partiel | tests ajoutés (agency-billing, commission, wallet, dispute, sync) ; restent agency-staff, onboarding, intake, inbox, analytics, JaCoCo |
| REA-005, REA-006, REA-007, REA-009, REA-016, REA-017, REA-018, REA-019, REA-029 | corrigé / partiel | verrous de planificateurs, attentes bornées, erreurs non retentables vers `tnt.dlq`, place de relais atomique (REA-009 : dépôt Agency) |
| LOG-008, LOG-010, LOG-019, LOG-031, LOG-034, LOG-036, LOG-037 | corrigé | |
| LOG-018 | corrigé (D-362) | delta de synchronisation filtré par périmètre (`R2dbcEntityVersionRepositoryIntegrationTest`) |
| LMA-002, LMA-003, LMA-007, LMA-012 à LMA-015, LMA-018 à LMA-020, LMA-023 à LMA-029, LMA-032, LMA-033, LMA-035 | corrigé / partiel | voir les messages de commit ; LMA-004 (idempotence du portefeuille), LMA-019 (quorum DAO), LMA-024 (tests d'onboarding, flotte, personnel, inbox, analytics) restent |
| LMA-021, LMA-022 | corrigé (D-363) | `AgencyAccessGuard` + permission par route ; `AgencyRoutePermissionTest` ; pas de test HTTP par route |
| LMA-016, LMA-M-001 à LMA-M-007 | corrigé (D-372, D-383, D-360) | séquestre, commission 10 %, réception, remboursement, recherche d'offres, expiration des devis, codes promo ; `MarketMoneyFullStackIT` |
| GOFP-004, GOFP-005, GOFP-008 (clé), GOFP-010, GOFP-012 à GOFP-015, GOFP-021, GOFP-024, GOFP-026, GOFPM-012 à GOFPM-015 | corrigé / partiel | |
| GOFP-006, GOFP-007, GOFP-009, GOFP-018 à GOFP-020, GOFP-022, GOFP-027, GOFP-028, GOFPM-017 à GOFPM-019, LMA-030, LMA-031, LMA-034 | reste | gros refactors (borne SQL, pipeline d'éligibilité, outbox dans la transaction, index) |
| GOFP-017, GOFPM-016 | reste | `Double` → `BigDecimal` : change le schéma et le contrat |
| GOFP-023, GOFPM-010, GOFP-016, BOOT-013 | DevOps / décision | changeset déjà fusionné, comparaison avec le schéma de production |

## Vague 4 — état des fonctions décidées (D-358 à D-385)

| Fonction | Statut | Test |
|---|---|---|
| D-358 avoirs | corrigé | `CreditNoteFullStackIT` |
| D-361, D-367, D-369, D-373 argent (caisse, relais, contrôle quotidien, contre-remboursement) | corrigé, chemin Kernel non testé de bout en bout | `MoneyFlowsFullStackIT` + unitaires |
| D-362, D-363, D-364, D-378, D-382, D-385 accès, identité, sécurité | corrigé | voir ci-dessus |
| D-368, D-371, D-374, D-379 valeur déclarée, preuves, horaires, relais plein | corrigé | `R2dbcDeliveryProofRepositoryIntegrationTest`, `RelayScheduleServiceIntegrationTest`, `HubOccupancyFullStackIT` ; gel de preuve à l'ouverture d'un litige non testé ; `RelayDepositRetrievalFullStackIT` ignoré |
| D-372, D-383, D-360 Market | corrigé | `MarketMoneyFullStackIT` |
| D-377 conditions d'utilisation | corrigé | `TermsGateFullStackIT` |
| D-381 profils légaux et quantités du stock | **fait le 2026-12-30** | `LegalProfile` + table `tnt_legal_profiles` (changeset 007, amorçage), `TaxLine.of/includedIn(profil)`, `Invoice.createWithContext(…, profil)`, PDF avec pied du pays, routes `/api/v1/admin/legal-profiles`, stock en `NUMERIC(18,3)` (changeset 003 inventaire) ; `LegalProfileFullStackIT`, `StockConcurrencyFullStackIT`, gate Liquibase, `InvoiceTest` |
| D-384 indicateurs et exports CSV | **fait le 2026-12-30** | `PlatformIndicatorsService` + `/api/v1/admin/indicators`, `AccountingExportController` (`/api/v1/admin/exports/*.csv`), dans `tnt-billing-report` ; `PlatformIndicatorsFullStackIT` |
| D-375 droits des personnes | **fait le 2026-12-30 (périmètre registre + fichiers + messages)** | table `tnt_data_subject_requests` (V10), `DataSubjectRightsService`, routes `/api/v1/users/me/data-requests` et `/api/v1/admin/data-requests` ; `DataSubjectRightsFullStackIT` ; profils Go (identité, numéros de pièce et fiscal) exportés et anonymisés le 2026-12-30 (`DataSubjectRightsFullStackIT`, 3 tests) ; **reste** : profils Agency / Point relais / adresses, effacement côté Kernel |
| D-376 journal des lectures sensibles et registre | **fait le 2026-12-30 (3 lectures)** | `READ_KYC_SUBMISSIONS`, `READ_DELIVERY_PROOF`, `READ_EVIDENCE_LINK` dans le journal d'administration ; `docs/registre-des-traitements.md` ; `SensitiveReadJournalFullStackIT` |
| D-359 purges de conservation | **fait le 2026-12-30** | `RetentionPurgeService` (factures et avoirs 10 ans, KYC 5 ans, journal immuable jamais purgé), `RetentionPurgeFullStackIT` |
| D-380 outbox | à construire | en dernier, seul |

## Vague 4 — fonctions manquantes

Questions à poser au mainteneur (propositions et recommandations), puis implémentation. Voir le registre pour chaque entrée.

## Alignement des frontends sur les vagues 0 à 4 (D-389, 2026-12-25)

Fait directement, sans agent, sur la branche `main` de chaque dépôt ; rien n'est poussé.

| Frontend | Livré | Vérifié par | Reste |
|---|---|---|---|
| Go (`8e4b8d6`) | conditions d'utilisation (`TERMS_REQUIRED` → « J'accepte »), refus typés traduits (`coreErrorText` : 429, relais fermé/plein, preuve, contre-remboursement, clôture de caisse, journal d'administration), listes fenêtrées suivies (`X-Has-More`), clôture de caisse et dettes du livreur, valeur déclarée à l'envoi | `tsc`, vitest 712/712, contrat OpenAPI (section `unreleased` pour les trois routes non encore déployées) | capture de la preuve à la complétion générique (le DTO Go n'accepte que latitude/longitude), clôture côté relais, dépôt forcé |
| Point relais (`829dac8`) | horaires appliqués et fermetures (`schedule`, `closures`), refus `RELAY_CLOSED` (dérogation motivée au retrait) et `RELAY_FULL` (relais proches), 429, conditions, listes fenêtrées | `tsc`, vitest 27 fichiers | route de lecture du journal des dérogations (absente du Core) |
| Entry (`ed8b52f` et le précédent) | règles d'argent, de livraison et du Market, conditions d'utilisation (version courante, acceptations, journal), caisses des livreurs (attendu, clôture), règlements impayés (marquer payé), contrôle Core ↔ Kernel à la demande, arbitrage des remboursements Market ; motif de 10 caractères au moins pour les décisions sur de l'argent | `tsc`, vitest (fichier dédié + écrans rendus fr/en) | relevés (`/api/v1/admin/statements`), vue admin des horaires de relais, liste des nouvelles actions du journal |
| Market (`ed5f616`) | séquestre portefeuille (code du Kernel), réception, demande et décision de remboursement (nouvelle page prestataire `Commandes`), conditions d'utilisation, code promo à la commande, recherche d'offres en ligne (`searchOffers`, non branchée à un écran), erreurs typées 404/409/422/429 | `tsc`, vitest 182/182 avec faux Core HTTP | écran de saisie du code promo, branchement de la recherche en ligne, `/orders/from-quote` n'expose pas encore `promoCode` côté Core |

## Transactions Market : trois causes trouvées en faisant passer `MarketMoneyFullStackIT` (2026-12-25)

Symptôme : « Transaction synchronization is not active » au commit d'une transaction Market, au hasard d'une exécution à l'autre (le même appel passait une fois sur deux), puis le rôle `MARKET_PROVIDER` non accordé à la création d'une annonce. Cause commune : des opérations qui ouvrent leur propre transaction (écriture d'outbox, accord de rôle) lancées **dans** la transaction d'un service Market, sur un autre pool, et **en parallèle** sur le même contexte transactionnel : chacune suspend puis rétablit les synchronisations de la transaction englobante, qui finit par les perdre.

| Correctif | Où |
|---|---|
| les canaux d'une notification sont envoyés l'un après l'autre (`concatMap`) | `UserNotifier.dispatch` |
| les événements d'un agrégat sont publiés l'un après l'autre | `IMarketEventPublisher.publishAll`, création d'annonce |
| le rôle de prestataire est accordé après la transaction de création d'annonce, hors d'elle | `@GrantsMarketProviderRole` + `MarketProviderRoleAspect` (ordre le plus haut) |
| le contrôle de permission (et l'enrôlement) s'exécute avant l'ouverture de la transaction | `MarketPermissionAspect` (ordre le plus haut), déjà fait |
| un littéral `"billing.wallet_cod"` ressemblait à une clé de gabarit de notification et faisait échouer le garde i18n | `MoneyBookRepositoryAdapter` (schéma et table séparés) |

Vérifié : `MarketMoneyFullStackIT` 9/9 (deux exécutions de suite), `MarketOwnership` 7/7, `MarketEndUser` 5/5, `MarketPersistence` 7/7, `MarketEnforcement` 3/3, `TermsGate` 1/1 ; tests unitaires notify 168, wallet 120, Market 126.

## Devis → commande et code promo (D-390, 2026-12-30)

En câblant le code promo sur `POST /api/v1/platform/market/orders/from-quote` et en écrivant le premier test HTTP de cette route, deux défauts préexistants sont sortis (jamais vus : aucune IT ne passait par le service de commande) :

1. **Réponses de devis perdues** — `MarketQuoteRequestPersistenceAdapter.toDomain` relisait toujours une liste vide (TODO ancien : pas de fabrique `reconstitute` sur `QuoteResponse`) et chaque `save` réécrivait `responses_json` avec cette liste vide. Un devis perdait donc ses réponses à la modification suivante, et `getSelectedResponse()` renvoyait `null` (409 « selected response could not be resolved »). Corrigé : `QuoteResponse.reconstitute` et relecture du JSON (échec de lecture journalisé en ERREUR, jamais silencieux).
2. **Écriture d'outbox dans la transaction Market** — `EventPublisherService.publish` ouvre sa propre transaction (pool Core) ; lancée dans la transaction Market après des lectures par le pool Core, Spring suspend deux synchronisations de connexion du même pool et la seconde échoue (« No value for key [ConnectionPool[PostgreSQL]] bound to context », 409 trompeur). Corrigé dans `MarketKafkaEventPublisher.publish` : l'écriture est détachée du contexte transactionnel appelant (elle n'a jamais rejoint la transaction Market : aucune perte d'atomicité par rapport à avant).

Test : `MarketMoneyFullStackIT.promoCodeOnTheQuoteRoute` (201 sans code, 422 sur mauvais code et devis toujours sélectionné, 201 avec −10 %, relecture et second `save` du devis qui gardent la réponse).



## Mise en ligne du 2026-12-30 (D-397)

La branche de travail a été fusionnée avec `origin/main` (6 conflits résolus : changelog Agency, invitation du personnel, médias, gestionnaire d'exceptions, catalogue des rôles régénéré) puis `main` du Core a été avancé en avance rapide sur GitHub ; le déploiement automatique repart. Vérifié avant l'envoi : compilation complète des modules et des tests, `TiiBnTickApplicationIntegrationTest`, `AdminRoutesFullStackIT`, `DataSubjectRightsFullStackIT`, `RetentionPurgeFullStackIT`, `AgencyKernelAgencyAndGeoMirrorFullStackIT` (10/10). L'Entry est poussé sur `main` avec l'écran Conformité ; Go, Point relais, Market et Link étaient déjà à jour.
