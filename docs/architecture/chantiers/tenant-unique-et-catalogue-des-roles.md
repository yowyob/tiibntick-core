# Tenant unique, fin du tenant système, premier administrateur, catalogue des rôles

Chantier du 2026-12-19, mis à jour le 2026-12-20. Décisions : D-211 à D-218 du registre (`docs/decisions/registre-decisions.md`) et directive du 2026-12-20 (section 1 du registre). **Exécution en cours sur la branche `feat/unique-tenant-no-system-tenant` (L1 et L2 faits, voir § 6).**

**Objectif d'acceptation du chantier : le Core démarre sans `TNT_SYSTEM_TENANT_ID` et sans aucun tenant système.**

## 1. Le modèle posé avec Savio (Kernel)

- Un seul tenant, `11111111-1111-1111-1111-111111111111`, où se trouve tout utilisateur après la création de son compte
  Yowyob ONE ID.
- Ensuite seulement, un utilisateur peut demander **son espace** (ce que le Core appelait « tenant ») : il y crée ses
  organisations et les abonne à des services.
- TiiBnTick, Fleetman, KSM, RidnGo sont une **couche au-dessus** : elles fournissent des services à la demande selon le
  contexte d'abonnement. Décision D-217 : le Core ne connaît pas l'abonnement.
- **Les espaces sont isolés entre eux et placés côte à côte dans ce tenant unique** (directive du 2026-12-20) : le tenant
  contient tous les espaces créés dans le Kernel. Le `tid` du jeton est donc le même pour tous ; l'isolation entre espaces
  repose sur la **portée** (identifiants d'organisation, d'agence, d'espace), jamais sur le tenant. Toute règle du Core qui
  protège une donnée « par tenant » doit se lire « par portée ».
- Le tenant système ne sert plus à rien (D-211) ; le premier administrateur est désigné par liste blanche (D-215).

## 2. État des lieux : à quoi sert le tenant système aujourd'hui

Mesuré dans les sources principales : 41 fichiers Java en production et 32 de tests référencent `SystemTenant` /
`SYSTEM_TENANT` / `getSystemTenantId`.

| # | Usage | Où | Remplacement décidé |
|---|---|---|---|
| U1 | Premier administrateur = propriétaire Kernel du tenant système (règle C1), entrée `SYSTEM_OWNER`, alertes au propriétaire | `tnt-roles-core` (`PlatformAdminService`, `PlatformAdminController`, `PlatformGrantKind`, `PlatformRoleGrant`), `TntSecurityConfig` | Liste blanche `TNT_FIRST_ADMIN_USER_IDS`, entrée `FIRST_ADMIN` (D-215) |
| U2 | Les 11 rôles sont déclarés dans le Kernel sous ce tenant ; l'évaluateur y relit les définitions | `TntRolesAutoConfiguration` (8 usages), `KernelRoleProvisioningAdapter`, `KernelRoleAssignmentAdapter`, `LocalReactivePermissionResolver`, outbox de synchronisation | Définitions dans le tenant unique, attribution selon la portée (D-213) |
| U3 | Périmètre marché de Go (D-208) et ~25 replis « pas de tenant » | `TenantContextHolder` (Go) et ses appelants : `DeliveryStatusApplicationService`, `DeliveryApplicationService`, `RelayDepositService`, `AnnouncementAccessGuard`, adaptateurs de notification, de géo, de persistance… | Plus aucun concept de tenant dans Go (D-214) |
| U4 | Flux sans contexte HTTP : événements du colis, Outbox litiges/incidents, indemnisation du portefeuille, « acteur système » des planificateurs | `Parcel`, `IncidentAggregateEventOutboxPublisher`, `DisputeAggregateEventOutboxPublisher`, `KernelDisputeCompensationAdapter`, `IncidentSlaMonitorScheduler`, `IncidentAutoEscalationScheduler` | Tenant de l'agrégat, sinon `tnt.platform.tenant-id` (D-216) |
| U5 | Configuration : `TNT_SYSTEM_TENANT_ID` obligatoire sans défaut, contrôle de cohérence au démarrage | `application.yml` (3 endroits), `tnt-bootstrap/docker-compose.yml`, `.env.example`, `.env.dev.example`, `.env.prod.example`, `SystemTenant`, `SystemTenantConsistencyCheck`, docs de déploiement | Supprimée de partout ; remplacée par `TNT_PLATFORM_TENANT_ID` → `tnt.platform.tenant-id` (tenant d'accueil, aucun droit). Déjà retirée du `.env` serveur et du modèle remis à l'infra (2026-12-20) |

`tnt.platform.tenant-id` **n'est pas un tenant système** : c'est le tenant d'accueil des utilisateurs, utilisé seulement
comme valeur de repli quand une donnée n'a pas de tenant. Il ne donne aucun droit.

## 3. Plan par lots (ordre, effort, tests)

Effort : S < ½ jour, M = 1 à 2 jours, L = 3 à 5 jours. Chaque lot : branche dédiée, registre et spec à jour, garde-fou
`LiquibaseMasterChangelogIntegrationTest` après tout changelog, tests d'intégration exécutés avant « vérifié ».

**Décisions du 2026-12-20 qui changent le plan :** la valeur du serveur est `fbd90da6-…` ; ses données de test ne sont
**pas** migrées (le lot L5 est supprimé, et les requêtes de comptage de L0 n'ont plus d'objet) ; le Core doit démarrer sans
`TNT_SYSTEM_TENANT_ID`, supprimée des fichiers d'environnement.

| Lot | Contenu | Effort | Dépend de |
|---|---|---|---|
| **L0** Confirmations | (a) à Savio : une définition de rôle de 11111111-… peut-elle être attribuée dans un autre espace ? le Kernel accepte-t-il, pour Go, l'appel de la garde `/api/v1/tenants/{id}/…` avec le tenant du jeton ? ; (b) liste des premiers administrateurs : **reçue** (2 comptes, dans les fichiers d'environnement) | S | — |
| **L1** Premier administrateur par liste blanche | Variable `TNT_FIRST_ADMIN_USER_IDS` ; à la première connexion d'un compte listé, entrée protégée `FIRST_ADMIN` ; `SYSTEM_OWNER` → `FIRST_ADMIN` (nouveau changeset, aucun changeset appliqué modifié) ; retrait de la règle C1, de `POST /claim-ownership`, de la prévisualisation « tenant étranger » ; alertes D-172 vers ces comptes ; docs du registre des administrateurs | M | — |
| **L2** Tenant d'accueil, fin de `SystemTenant` | Propriété `tnt.platform.tenant-id` (`TNT_PLATFORM_TENANT_ID`, valeur intégrée par défaut depuis D-223) ; remplace les usages U2 (définitions de rôles), U3 (périmètre marché de Go, en attendant L4) et U4 ; acteur système dérivé de cette valeur ; suppression de `SystemTenant`, `SystemTenantConsistencyCheck`, `TNT_SYSTEM_TENANT_ID` (`application.yml`, compose, `.env.example`, `.env.dev.example`, `.env.prod.example`, `.env` local, docs). **Une variable `TNT_SYSTEM_TENANT_ID` encore présente est ignorée avec un avertissement** (pas d'échec : un déploiement avec l'ancien fichier ne doit pas casser). Test d'acceptation : démarrage du Core complet sans la variable | M | L1 |
| **L3** Rôles : définition unique, attribution selon la portée | Attribution des rôles d'organisation/agence dans l'espace de l'organisation, des rôles de personne dans le tenant unique ; adaptation de `LocalReactivePermissionResolver`, du repli en base et de l'outbox ; tests sur PostGIS réel | L | L0(a), L2 |
| **L4** Go sans tenant | 4a : écritures avec le tenant unique, lecture du tenant retirée là où l'identifiant suffit ; 4b : retrait de `TenantContextHolder`, `underTenant`, `market-perimeter`, contournements `…AnyTenant` ; 4c : appels Kernel qui exigent un tenant gardent celui du jeton ; 4d (destructif, feu vert au déploiement) : suppression des colonnes `tenant_id` **propres à Go**, sauvegarde préalable | L (4a–4c), M (4d) | L2 |
| **L6** Catalogue des rôles | Document généré depuis `TntRole`/`TntPermission` : rôle, portée, permissions (90 déclarées), routes qui les exigent ; rôles propres au Kernel lus dans le jeton (OWNER, AGENCY_ADMIN…) à part ; test qui échoue si le document diverge ; liste des écarts (permission exigée donnée à personne, `hasRole` de la dette D-179) | M | — (parallèle) |

~~L5 Données~~ : **supprimé** (directive du 2026-12-20).

Ordre recommandé : L1 → L2 (le Core démarre alors sans tenant système) → L3 et L6 en parallèle → L4. L0(a) se pose à
Savio dès maintenant.

**Ordre de déploiement (corrigé par D-223, 2026-12-21).** Le mainteneur ne peut pas modifier le `.env` du serveur : la version du Core qui porte L1 et L2 doit donc démarrer avec **l'ancien** fichier. C'est le cas :
- `TNT_PLATFORM_TENANT_ID` est facultative ; absente, la valeur intégrée `PlatformTenant.DEFAULT_ID` (`11111111-1111-1111-1111-111111111111`, l'identifiant du tenant unique, ni secret ni privilège) s'applique et le démarrage le signale dans un avertissement. Une valeur présente mais qui n'est pas un UUID fait toujours échouer le démarrage ;
- `TNT_SYSTEM_TENANT_ID`, si elle est encore dans le fichier, est ignorée avec un avertissement (`LegacySystemTenantVariableWarning`) ;
- `TNT_FIRST_ADMIN_USER_IDS` absente = aucun premier administrateur par liste blanche ; les comptes qui avaient la protection de propriétaire système deviennent `ASSIGNED` (changeset `006`) et **restent administrateurs** (le registre, pas le jeton, décide) ;
- le jour où l'infra peut éditer le fichier : poser `TNT_PLATFORM_TENANT_ID` (même valeur) et `TNT_FIRST_ADMIN_USER_IDS`, retirer `TNT_SYSTEM_TENANT_ID`.

## 4. Points à confirmer avant d'écrire du code

1. **Savio** : définition de rôle partagée entre tenants (D-213), et garde `TenantPathGuard` pour les appels de Go (D-214).
2. **D-214, lecture retenue** : tables partagées avec Agency/Market (livraisons, annonces, colis) gardent leur `tenant_id` ; seules les colonnes propres à Go sont supprimées. À confirmer.
3. **Données de `fbd90da6-…`** : abandonnées, aucune migration (directive du 2026-12-20). Conséquence à accepter : après la bascule, rôles attribués, lignes de Go et événements rangés sous cette valeur ne sont plus retrouvés ; les comptes doivent rejouer la création de profil (idempotente). Les données d'autres espaces (organisations d'agence, points relais) ne sont pas concernées.
4. **Identifiants des premiers administrateurs** : liste reçue le 2026-12-19 (deux comptes), portée par `TNT_FIRST_ADMIN_USER_IDS` dans les fichiers d'environnement (hors dépôt) ; **jamais dans le dépôt**. La variable n'est lue qu'à partir du lot L1.

## 5. Sans objet

- Vérification de l'abonnement côté Core (D-217 : jamais) : aucun port, aucun appel aux souscriptions du Kernel.
- Route d'administration du catalogue (D-218) : document seulement.

## 6. Avancement

| Lot | État |
|---|---|
| L2 | fait (commit `refactor(tenant): replace the system tenant by the unique platform tenant`) |
| L1 | fait : `FIRST_ADMIN`, `TNT_FIRST_ADMIN_USER_IDS`, changeset `platform-admins:006`, alertes à tous les premiers administrateurs ; tests unitaires (roles 343, bootstrap) + `PlatformAdminFullStackIT` + `LiquibaseMasterChangelogIntegrationTest` verts |
| L3 | fait : définition de rôle unique sous le tenant unique ; une attribution sans tenant va au tenant unique (D-212, test `assignRole_agencyScopedRoleWithoutTenantId_goesToTheUniqueTenant`) ; l'évaluateur isole deux espaces côte à côte par la **portée** (`#AGENCY:<id>` / `#ORGANIZATION:<id>`, test `spacesSideBySideInTheUniqueTenant_areIsolatedByScope`) ; repli de lecture sous le tenant d'affectation conservé pour les données héritées |
| L4 | fait : `TenantContextHolder` ne lit plus le tenant du jeton et ne bascule plus de tenant (plus de `underTenant`, de périmètre marché D-208 ni de `MarketPerimeterMigration`) ; les consultations de tenant d'une annonce/livraison (`tenantOf`, C-56) et la recherche inter-tenant du statut d'un livreur par un administrateur (D-182) sont retirées ; tests Go : 737 verts. **4d (colonnes `tenant_id` propres à Go) : sans objet, vérifié le 2026-12-20 sur le schéma migré : aucune table `gofp_*` / `gofreelancer_*` ni table propre à Go ne porte de colonne `tenant_id` (le tenant vivait dans les tables partagées du cœur, qui le gardent) ; aucun changeset destructif n'est donc écrit.** |
| L6 | fait : document généré [`catalogue-des-roles.md`](../catalogue-des-roles.md) (11 rôles, permissions → rôles → routes, écarts, rôles Kernel lus dans le jeton `FREELANCER_OWNER`/`FREELANCER_SUB`) et test de synchronisation `RoleCatalogueDocumentTest` (échoue si le document diffère du code ; `-Dcatalogue.update=true` le régénère) |
| L6 bis | fait (2026-12-20, D-219) : tous les `hasRole`/`hasAnyRole` migrés vers `@RequirePermission` ; `gofp-admin:*` déclarées ; 16 permissions inutilisées retirées ([`permissions-retirees-et-ajoutees.md`](../permissions-retirees-et-ajoutees.md)) ; restent 15 permissions non appliquées (décision en attente) |
| L6 ter | fait (2026-12-20, D-220) : les 15 permissions non appliquées et `relay:read/write/operate` retirées partout (catalogue : 89 → 73) ; `HubRelaisService` aligné sur `hub:*` ; `SUPPORT_AGENT` reçoit `kyc:validate` et `freelancer-org:moderate` ; contrôle de propriété des organisations de livreurs (`FreelancerOrgAccessPolicy`), `FREELANCER` reçoit `freelancer-org:owner` ; détail dans `permissions-retirees-et-ajoutees.md` |
| L0 | fait : questions à Savio rédigées dans [`questions-savio-tenant-unique.md`](questions-savio-tenant-unique.md) (aucune réponse reçue) |

### Résultats des tests (2026-12-20)

- Unitaires, build complet : tout vert **sauf** `LayeringArchitectureTest.applicationMustNotDependOnAdapterInWeb` (violation de `FreelancerEligibilityService`, présente sur `main`).
- Intégration (conteneurs l7) : verts `PlatformAdminFullStackIT`, `LiquibaseMasterChangelogIntegrationTest`, `RelayDepositRetrievalFullStackIT`, `MobileBffFeedbackFullStackIT` (déplacés dans le tenant unique) et tous les autres modules.
- Rouges **identiques sur `main` propre** (vérifié dans un worktree séparé) : `KafkaAsyncWiringTest` (`everyTopicConstantIsDeclared` 101/102, `thresholdsChangeClearsTheDeliveryCache`), `PublicPathsSecurityIntegrationTest` (405 au lieu de 401, délai d'attente) ; `WalletSettlementRepositoryIntegrationTest.legacyLedgerTablesAreDropped` (liste de tables attendue périmée, module non touché par le chantier).
