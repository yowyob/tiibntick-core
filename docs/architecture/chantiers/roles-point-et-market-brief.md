# Chantier « Rôles POINT et Market, équipe d'un point relais, sécurité du Market »

> **Document de cadrage complet, écrit le 2026-12-22, à destination de la personne ou de l'outil qui exécutera le chantier.**
> Il contient le contexte vérifié, les décisions du mainteneur, la liste exhaustive du travail, les règles de commit, de test et
> de vérification, et un format de rapport. **Il est volontairement long : lisez-le en entier avant d'écrire une seule ligne.**
> Rien n'a été codé : ce document est le seul livrable de la séance qui l'a produit.
>
> **Mis à jour le 2026-12-22 (second passage)** : le catalogue `docs/architecture/catalogue-des-roles.md` a été régénéré depuis le code
> (sa seule différence venait de services d'agence ajoutés par les PR #54 et #55) ; le document
> `docs/architecture/roles-et-permissions-pour-le-kernel.md` liste rôles et permissions pour l'équipe du Kernel (format « nom + description courte »).
> Il décrit aussi les cinq rôles **prévus** : il doit être mis à jour dans les lots 2 et 6 (voir ci-dessous).

> **État au 2026-12-23 — chantier exécuté (décision D-229).** Les lots 0 à 8 ont été réalisés sur la branche
> `feat/relay-point-roles-and-market-enforcement` (Core et front POINT), non poussée ni fusionnée. **Écarts par rapport au cadrage ci-dessous** :
> (1) les envois du guichet : `relay-point-shipment:create|select` ont d'abord été écartées (D-229), puis **créées le 2026-12-23** (D-230 : les employés créent,
> propriétaire et gestionnaires paient ; client et payeur = propriétaire du point) ; (2) les permissions propres du Market, d'abord écartées, sont **créées le 2026-12-23**
> (D-231) : le backend Market transmet le jeton de la personne (`Authorization: Bearer`) sur `/api/v1/platform/market/**`, dix permissions `market-*` posées par
> `@MarketPermission`, mode `log` par défaut puis `identified` ; `MARKET_PROVIDER` est attribué à la création de la première annonce, aux prestataires existants par un
> administrateur ; propriété des ressources non vérifiée ; (3) le propriétaire d'un point agit par **propriété**, pas par affectation de rôle (aucun propriétaire
> existant n'est bloqué) ; (4) le défaut `chk_offline_op_type` / `MARKET_COMMAND` est **corrigé** (D-232, changeset `tnt-sync-003`). Détail :
> `docs/decisions/registre-decisions.md` D-229 à D-232, `docs/architecture/chantiers/market-utilisateur-final.md`, et les documents
> `roles-et-permissions-pour-le-kernel.md` et `catalogue-des-roles.md` mis à jour (16 rôles).
>
## Table des matières

0. [Mission en dix lignes](#0-mission-en-dix-lignes)
1. [Règles d'exécution : ne rien inventer, quand s'arrêter](#1-règles-dexécution--ne-rien-inventer-quand-sarrêter)
2. [Dépôts, branche, point de départ](#2-dépôts-branche-point-de-départ)
3. [Règles obligatoires : git, commits, décisions, base de données](#3-règles-obligatoires--git-commits-décisions-base-de-données)
4. [Contexte vérifié (faits, avec leur emplacement)](#4-contexte-vérifié-faits-avec-leur-emplacement)
5. [Décisions du mainteneur du 2026-12-22](#5-décisions-du-mainteneur-du-2026-12-22)
6. [Les nouveaux rôles : spécification](#6-les-nouveaux-rôles--spécification)
7. [Les lots de travail, dans l'ordre](#7-les-lots-de-travail-dans-lordre)
8. [Règles de test et de vérification](#8-règles-de-test-et-de-vérification)
9. [Tableau « affirmation → commande de contrôle »](#9-tableau--affirmation--commande-de-contrôle-)
10. [Pièges connus](#10-pièges-connus)
11. [Points ouverts et valeur par défaut à prendre](#11-points-ouverts-et-valeur-par-défaut-à-prendre)
12. [Rapport final attendu et critères d'achèvement](#12-rapport-final-attendu-et-critères-dachèvement)
13. [Annexes](#13-annexes)

---

## 0. Mission en dix lignes

TiiBnTick est une plateforme de livraison en Afrique de l'Ouest et du Centre, bâtie sur le Core Spring Boot de ce dépôt et sur un
Kernel externe (Yowyob). Ses applications : **Go** (clients et livreurs indépendants), **POINT** (points relais), **Agency**
(agences), **Market** (place de marché de prestataires), l'administration, et une **application mobile** qui embarque Go et POINT.

Le catalogue des rôles du Core (11 rôles, décision D-218) est **propre mais incomplet** : il ne vérifie que « chaque permission
déclarée est exigée quelque part », jamais « chaque acteur de chaque plateforme a un rôle ». Constat du 2026-12-22 :

1. POINT n'a **aucun rôle** pour le propriétaire, le gestionnaire, ni les chauffeurs et livreurs d'un point.
2. Le Market n'a **aucun rôle** et presque aucune de ses routes n'exige une permission.
3. Les routes d'**approbation et de rejet** d'annonces du Market sont **ouvertes à tout utilisateur connecté** : c'est une faille.

**Ce chantier doit :**
(a) corriger la faille du Market en priorité ; (b) ajouter **cinq rôles** (`RELAY_POINT_OWNER`, `RELAY_POINT_MANAGER`,
`RELAY_POINT_DRIVER`, `MARKET_PROVIDER`, `MARKET_MODERATOR`) et leurs permissions ; (c) les attribuer automatiquement aux bons
moments ; (d) construire la gestion d'équipe d'un point relais ; (e) étendre le garde d'accès du point pour que le personnel
agisse ; (f) faire exiger des permissions par les routes du Market ; (g) adapter les interfaces POINT et Go et prévenir l'équipe
mobile ; (h) tout documenter, tout tester pour de vrai.

---

## 1. Règles d'exécution : ne rien inventer, quand s'arrêter

Ces règles existent pour que vous ne vous perdiez pas et que vous n'inventiez rien.

1. **Chaque fait de la section 4 est vérifié et daté du 2026-12-22**, avec l'endroit où le relire. Avant de vous appuyer sur un
   fait, **relancez la commande de contrôle** de la section 9. Si le résultat diffère (le dépôt a pu avancer), **le dépôt a raison,
   pas ce document** : notez l'écart dans le rapport et adaptez-vous.
2. **N'inventez aucun nom** de classe, de méthode, de route, de table, de colonne ou de permission que vous n'avez pas vu dans le
   code. Quand ce document propose un nom nouveau, il est marqué **« À CRÉER »** ; tout autre nom doit exister (vérifiez avec
   `grep`). Un nom introuvable signifie : arrêtez-vous sur ce point, cherchez, et écrivez dans le rapport ce que vous avez trouvé.
3. **Lisez le code avant de le modifier.** Pour chaque fichier à toucher : lisez-le entier, lisez ses tests, lisez qui l'appelle
   (`grep -rn "NomDeLaClasse" --include='*.java' .`).
4. **Ne confondez pas ce qui est prouvé et ce qui est supposé.** Ce document marque explicitement « **Non vérifié** » ce qui l'est.
   Votre rapport doit faire de même (section 12).
5. **Décisions non prises** (section 11) : prenez la **valeur par défaut recommandée**, implémentez-la, et **consignez-la** au
   registre des décisions. Ne bloquez pas le chantier, mais ne la présentez pas comme une décision du mainteneur.
6. **Ne touchez à rien en dehors du périmètre** (section 2). En particulier : pas de refactoring opportuniste, pas de
   reformatage de fichiers entiers, pas de changement de version de dépendance.
7. **Si un test échoue**, ne le désactivez pas, ne le supprimez pas, ne l'assouplissez pas pour le faire passer. Comparez d'abord
   avec la ligne de base mesurée au lot 0 : un échec qui existait déjà n'est pas une régression, mais vous le **dites**.
8. **Ne dites jamais « vérifié » sans l'avoir exécuté** (section 8). « Ça compile » n'est pas « ça marche ».

---

## 2. Dépôts, branche, point de départ

### 2.1 Dépôt principal : le Core

- **Chemin sur la machine du mainteneur :** `/home/nk/Documents/4GI/projets/tiibntick/TiiBnTick-org/tiibntick-core`
- **Remotes :** `origin` = GitHub `tiibntick-org/TiiBnTick-core` (celui des PR) ; `gitlab` = GitLab `tiibntick-org/tiibntick-core`.
- **Branche du chantier (à utiliser, un seul nom pour tout le chantier) :**

  ```
  feat/relay-point-roles-and-market-enforcement
  ```

  Elle a été créée en local le 2026-12-22 à partir de `origin/main` au commit `60e32397`
  (« Merge pull request #55 from tiibntick-org/feat/agency-kernel-agency-binding »), **sans aucun commit propre**. Vérifiez :

  ```bash
  git branch --show-current            # doit afficher la branche ci-dessus
  git log --oneline -1 origin/main     # peut avoir avancé depuis : c'est normal
  git status --short                   # doit être propre, sauf ce document (non suivi)
  ```

  Si la branche n'existe pas : `git fetch origin && git switch -c feat/relay-point-roles-and-market-enforcement origin/main`.
  **Jamais de commit direct sur `main`.** Une seule branche pour tout le chantier : n'en créez pas d'autres sans accord.
- **Ce document** est dans `docs/architecture/chantiers/roles-point-et-market-brief.md`. Il est **non suivi** par git au moment de
  sa rédaction : son premier commit est le lot 0 (section 7).

### 2.2 Dépôts voisins (même dossier parent `TiiBnTick-org/`)

| Dépôt | Rôle dans ce chantier | Lot |
|---|---|---|
| `TiiBnTick-RelayPoint-Frontend` (POINT, Next.js 14, React 18, Tailwind 4) | vue « Équipe », navigation selon le rôle, renouvellement du jeton | 7 |
| `TiiBnTick-Go-Freelance-Frontend` (Go) | vues du chauffeur ou livreur de point (si le mainteneur confirme, voir 11) | 7 |
| Application **mobile** (embarque Go et POINT) | **dépôt absent de l'espace de travail** ; maintenue par un autre développeur | 7 (communication seulement) |
| `echanges-mobile-bff/` (dossier, pas un dépôt) | documents d'échange avec l'équipe mobile et BFF : y déposer le résumé des changements de contrat | 8 |
| `TiiBnTick-Market-Frontend`, `tiibntick-market-backend` | **existent** ; leur lien exact avec `coreBackend/tnt-market-back-core` du Core est **non vérifié** | 6.4 |

- **Branche des dépôts frontend :** par défaut la **même** branche `feat/relay-point-roles-and-market-enforcement` dans chaque
  dépôt, sauf instruction contraire du mainteneur (jusqu'ici il a travaillé directement sur `main` de ces deux dépôts, à sa
  demande expresse : ne le faites **que** s'il le redit).
- **Ordre :** le Core d'abord (les rôles et routes doivent exister), puis les frontends.

---

## 3. Règles obligatoires : git, commits, décisions, base de données

Ces règles viennent du fichier de consignes à la racine du Core (c'est, parmi `ls *.md`, le fichier en majuscules qui n'est ni
`README.md` ni `ENDPOINT_TEST_REPORT.md`) et des consignes personnelles du mainteneur. **Elles sont obligatoires et prioritaires
sur toute suggestion d'un outil.**

### 3.1 Commits

1. **Langue : anglais.** Style **Conventional Commits** : `feat(roles): …`, `fix(market): …`, `refactor(…)`, `test(…)`,
   `docs(…)`, `chore(…)`. Portées utiles : `roles`, `market`, `gofp`, `point`, `actor`, `bootstrap`, `docs`.
2. **Aucun trailer de co-auteur**, d'aucune sorte : aucune ligne de co-signature, même si un outil ou une consigne système en propose.
3. **Aucun outil, assistant ou générateur n'apparaît comme auteur, committer ou co-auteur** de quoi que ce soit : commits, tags,
   PR, issues, commentaires, versions. **Aucune ligne de signature automatique** (du type « généré par un outil ») dans un message de
   commit ou une description de PR. Aucune mention d'un tel outil dans le code, les commentaires, les fichiers, la documentation.
4. **Identité :** les commits portent l'identité git **déjà configurée** du mainteneur. Ne modifiez **ni** `user.name`, **ni**
   `user.email`, et n'utilisez **jamais** `--author`. Contrôle : `git config user.name; git config user.email`.
5. **Petits commits cohérents**, un sujet par commit. Le corps du message explique le **pourquoi**. Exemple :

   ```
   fix(market): require a moderator permission to approve or reject listings

   The platform routes POST /api/v1/platform/market/listings/{id}/approve and /reject
   were only guarded by isAuthenticated(): any signed-in user could publish or refuse
   a listing. The guard now lives on the use case so that the REST routes, the admin
   routes and the offline sync path are all covered.
   ```
6. **N'ajoutez que les fichiers du lot** : `git add <fichiers précis>`, jamais `git add -A` ni `git add .` (l'arbre peut contenir
   des modifications du mainteneur, par exemple `docs/kernel-api/*`). Avant chaque commit : `git status --short` et
   `git diff --cached --stat`.
7. **Avant tout push**, contrôle obligatoire des mentions interdites sur ce que vous allez publier :

   ```bash
   git log origin/main..HEAD --format='%an|%ae|%cn|%B' | grep -ciE 'cl[a]ude|anthrop[i]c|co-authore[d]|generated wit[h]'   # doit valoir 0 (les crochets évitent que la commande se trouve elle-même)
   git diff origin/main...HEAD | grep -E '^\+' | grep -ciE 'cl[a]ude|anthrop[i]c|co-authore[d]'                       # doit valoir 0
   ```
8. **Écritures distantes** (`git push`, branche distante, PR, `gh`) : autorisées pour les dépôts de `TiiBnTick-org` **par le compte
   configuré du mainteneur**, mais **uniquement quand il le demande dans la séance en cours**. Par défaut : **ne poussez pas**,
   donnez-lui les commandes. **Force-push, suppression distante et merge** : toujours annoncés et demandés avant.
9. La **lecture** du distant (`git fetch`, `git log origin/main`, `git diff origin/main...HEAD`, `gh pr view`) est toujours permise.

### 3.2 Registre des décisions et documents (règle du 2026-11-26)

- **Toute question posée au mainteneur est consignée** dans `docs/decisions/registre-decisions.md` : la question, chaque option
  telle qu'affichée, la réponse **mot pour mot**. Ajout en fin de fichier, jamais de réécriture. Les décisions de ce chantier
  commencent au **prochain numéro libre** (au 2026-12-22 le dernier était `D-228` ; relancez
  `grep -oE '^### D-[0-9]+' docs/decisions/registre-decisions.md | sort -t- -k2 -n | tail -1`). Le texte à reporter est en
  [annexe A](#annexe-a--entrée-à-reporter-au-registre-des-décisions).
- **Tout besoin d'administrateur** (approbation, suspension, modération, relecture d'une file, rejouer un message) s'ajoute **dans
  le même lot** à `docs/plateforme-administration/specifications.md`.
- **Mettez les documents à jour tout de suite** (pas à la fin) : registre, ce document de chantier, spécification d'administration,
  catalogue des rôles (généré), documents de contrat avec le mobile et Agency, journal technique.
- Les documents de conception d'un chantier vivent sous `docs/architecture/chantiers/`.

### 3.3 Base de données (Liquibase) — règles impératives

- **Ne modifiez jamais un changeset déjà fusionné** (id, auteur, fichier, corps). Corrigez en avant par un **nouveau** changeset
  numéroté `NNN-<objet>.yaml` dans le changelog du module propriétaire, référencé dans son `*-master.yaml`.
- DDL **idempotent** autant que possible (`IF NOT EXISTS` ou `preConditions`).
- **Ne faites jamais `INSERT INTO tnt_roles` dans Liquibase** : `TntRole` est la source unique et `TntRoleInitializationService`
  réconcilie les rôles au démarrage (voir 4.3).
- Après tout changement de changelog, lancez le garde-fou `LiquibaseMasterChangelogIntegrationTest` (section 8).

### 3.4 Règles de conception du Core

- **Architecture hexagonale** par module (ports entrants et sortants, adaptateurs). Les contrôleurs n'ont pas de logique métier.
- **Aucun contrôle sur un code de rôle** (`hasRole`, `hasAnyRole`, comparaison de chaîne de rôle) : toutes les routes exigent une
  **permission** (`@RequirePermission`). Le test `NoRoleCodeCheckArchitectureTest` l'impose (voir 4.2 pour l'exception existante).
- Le **Kernel** est une dépendance **externe, en lecture seule** (HTTP uniquement) : ne modifiez rien de lui.
- Le Core est **réactif de bout en bout** (WebFlux, R2DBC) : jamais de blocage (`block()`), jamais de JDBC en compile scope.
- Les paramètres d'interface sont en **français et en anglais** (catalogues i18n du Core et des frontends, mêmes clés dans les deux
  langues).

---

## 4. Contexte vérifié (faits, avec leur emplacement)

> Tout ce qui suit a été lu dans le code le 2026-12-22 sur `origin/main` (`60e32397`). **« Non vérifié »** signale ce qui ne l'est pas.
> Les chemins sont relatifs à la racine du Core.

### 4.1 Les 11 rôles actuels

Source : `foundation/tnt-roles-core/src/main/java/com/yowyob/tiibntick/core/roles/domain/model/TntRole.java` (enum `TntRole`).
Document généré : `docs/architecture/catalogue-des-roles.md` (ne **jamais** l'éditer à la main).

| Rôle | Portée | Usage |
|---|---|---|
| `AGENCY_MANAGER` | AGENCY | gère une agence (produit Agency) |
| `BRANCH_MANAGER` | AGENCY | gère une succursale |
| `PERMANENT_DELIVERER` | AGENCY | livreur permanent **d'une agence du produit Agency** |
| `FREELANCER` | TENANT | livreur indépendant (Go) |
| `RELAY_OPERATOR` | AGENCY | personnel de comptoir d'un point relais : 11 permissions (voir 4.4) |
| `AGENCY_HUB_OPERATOR` | AGENCY | opérateur de hub **d'agence** (différent d'un point POINT) |
| `CLIENT` | TENANT | client, expéditeur |
| `SUPPORT_AGENT` | TENANT | support |
| `MEDIATOR` | TENANT | médiateur de litiges |
| `ORG_ADMIN` | ORGANIZATION | administrateur d'organisation |
| `TNT_ADMIN` | SYSTEM | administrateur de la plateforme TiiBnTick |

- **`TNT_ADMIN` n'est pas un rôle du Kernel** : il vient du registre du Core (`tnt_platform_role_grants`), les premiers
  administrateurs sont désignés par la variable `TNT_FIRST_ADMIN_USER_IDS` (décisions D-159 à D-179, D-215). Un jeton **ne peut
  pas** l'apporter : `PlatformAdminAuthorities.isForgeableAdminClaim` écarte tout rôle ou permission qui ferait de son porteur un
  administrateur (décision D-162).
- Le mot « agence » dans `AGENCY` est la **portée Kernel** (une agence Kernel), pas le produit « TiiBnTick Agency » (vocabulaire :
  D-221, `docs/architecture/agence-succursale-point-relais.md`).

### 4.2 Portées, affectations, évaluation des permissions

- `RoleScopeType` (même dossier que `TntRole`) : `SYSTEM`, `TENANT`, `ORGANIZATION`, `AGENCY`. **Un rôle a une portée fixe.**
- **Affectation** : `TntRoleAssignmentService.assignRole(UUID tenantId, UUID targetUserId, String roleCode, UUID scopeId)`
  (`foundation/tnt-roles-core/.../application/service/TntRoleAssignmentService.java`, ligne ~101). Comportement lu :
  - code inconnu → `TntRoleException.unknownRole` ;
  - `TNT_ADMIN` → redirigé vers le registre des administrateurs (jamais d'affectation locale) ;
  - portée `SYSTEM` → `scopeId` = tenant unique de la plateforme ;
  - autre portée sans `scopeId` → `TntRoleException.missingScopeId` ;
  - tenant absent → tenant unique (D-212/D-213) : **l'isolation entre espaces se fait par la portée** (identifiant d'organisation
    ou d'agence), jamais par le tenant.
  - **Un même utilisateur peut avoir le même rôle sur plusieurs portées** (plusieurs agences = plusieurs affectations).
- **Évaluation** : `TntPermissionEvaluator` (`.../application/service/TntPermissionEvaluator.java`). Les permissions d'une
  affectation `AGENCY` portent le suffixe `#AGENCY:<agencyId>`, celles d'une `ORGANIZATION` le suffixe `#ORGANIZATION:<orgId>`.
  Sa documentation indique que `"*"` donne tout (c'est le cas de `TNT_ADMIN`) : **à confirmer par un test** (voir lot 1).
- **Résolveur local** : `LocalReactivePermissionResolver` (`.../adapter/out/permission/`) calcule les permissions depuis les
  affectations locales et les définitions de rôles, avec repli sur `TntRoleDefinitionRegistry` si un rôle n'est pas encore
  persisté.
- **Aspect** `@RequirePermission` : `TntPermissionAspect` (`.../adapter/in/web/TntPermissionAspect.java`), pointcuts
  `@annotation(...)` (méthode) et `@within(...)` (classe), **tout bean Spring**, pas seulement les contrôleurs. Les méthodes
  annotées **doivent retourner `Mono` ou `Flux`**, sinon `UnsupportedOperationException`. Conséquence directe pour ce chantier :
  **on peut (et on doit) placer la permission sur la couche service/cas d'usage**, comme le fait déjà le module Go
  (voir `docs/PROMPT_CODER_lotC16_role_freelancer_a_la_creation.md`), pour couvrir **toutes** les entrées (REST, administration,
  synchronisation hors ligne).
- **Conversion du jeton** : `TntSecurityConfig.tntJwtAuthenticationConverter()`
  (`tnt-bootstrap/src/main/java/com/yowyob/tiibntick/bootstrap/config/TntSecurityConfig.java`, ligne ~338) transforme les
  revendications `roles` et `permissions` du jeton en autorités Spring. Règles : D-162 (aucune revendication ne produit
  `TNT_ADMIN`), D-176 (les rôles **d'agence ou d'organisation** lus dans le jeton **attendent la confirmation du Core** via
  `ScopedRoleConfirmationService`, qui relit les affectations du Core par un cache court vidé à chaque événement
  `tnt.roles.permission-changed`).
- **Exception connue** à la règle « pas de contrôle sur un code de rôle » : `DeliveryStatusApplicationService.isStaff(ctx)`
  (`coreBackend/tnt-go-freelancer-point-back-core/.../application/service/DeliveryStatusApplicationService.java`, ligne ~810) et
  `RelayPointAccessGuard.isStaff` jugent « équipe de la plateforme = `TNT_ADMIN` ou `SUPPORT_AGENT` ». **Ne l'étendez pas** à
  d'autres rôles par un `if` sur le code : passez par une permission.

### 4.3 Où les rôles sont définis et envoyés au Kernel

- **Source unique : `TntRole`.** `TntRoleInitializationService`
  (`foundation/tnt-roles-core/.../application/service/TntRoleInitializationService.java`) réconcilie au démarrage : rôle absent →
  création locale **et** envoi au Kernel par l'outbox ; rôle présent avec permissions différentes → mise à jour et entrée
  `UPDATE_ROLE`. Déclenché quand le contexte est prêt si `tnt.roles.provision-on-startup` (variable `TNT_ROLES_PROVISION_ON_STARTUP`,
  `true` par défaut).
- **Envoi au Kernel :** outbox `tnt_role_sync_outbox`, traitée par `KernelRoleSyncWorker` ; opérations `PROVISION_ROLE`,
  `UPDATE_ROLE`, `ASSIGN_ROLE` (`RoleSyncOperation`). Un échec répété passe l'entrée à `DEAD`.
- **Santé :** `TntRoleSyncOutboxHealthIndicator` (`tnt-bootstrap/.../health/`) rend `/actuator/health` **`DEGRADED`** dès qu'une
  entrée est `DEAD`. API d'administration (droit `system:admin`) : `GET /api/v1/admin/role-sync-outbox/dead` et
  `POST /api/v1/admin/role-sync-outbox/dead/supersede` (corps `{"ids":[…], "reason":"…"}` ; jamais « tout clore »). **Ne supprimez
  jamais ces lignes en base.**
- **Deux autres registres de définitions existent** : `identity/tnt-administration-core/.../domain/service/TntRoleTemplateRegistry.java`
  (avec `TntRoleTemplateRegistryTest`) et `tnt-bootstrap/src/main/java/com/yowyob/tiibntick/bootstrap/registry/TntRoleDefinition.java`.
  **Non vérifié :** s'ils doivent connaître les nouveaux rôles. **À faire au lot 2 :** lire ces deux fichiers, leurs tests et leurs
  appelants, décider et **consigner** (D-213 a posé « une seule définition » : n'en créez pas une seconde divergente).
- **Tests à adapter** quand le nombre de rôles change : `RoleCatalogueDocumentTest` (`tnt-bootstrap/src/test/.../catalogue/`)
  contient `assertThat(TntRole.values()).as("D-218: eleven TiiBnTick roles").hasSize(11)` ; `TntRoleDefinitionRegistryTest`
  (`foundation/tnt-roles-core/src/test/.../application/service/`) compare à `TntRole.values().length` **et** énumère des codes
  (ligne ~32). Le générateur `RoleCatalogueGenerator` écrit « onze » dans son en-tête (ligne ~82).
- **Contrôle « permission déclarée = permission exigée » :** `RoleCatalogueGenerator.unresolvedGaps()` doit être **vide**.
  Conséquence : **toute permission nouvelle doit être exigée par au moins une route ou un service**, sinon le test échoue.

### 4.4 POINT : modèle, garde, flotte, personnel

- **Correspondance Kernel (D-225)** : le **réseau d'un propriétaire** = une **organisation Kernel** ; **chaque point relais** = une
  **agence Kernel**. Le jeton porte `oid` (organisation) et `aid` (agence). Un propriétaire de plusieurs agences a plusieurs points.
  Voir `docs/architecture/agence-succursale-point-relais.md` § 6 et les décisions D-224, D-225.
- **Création d'un point** : `GofpRelayPointProfileController` (`coreBackend/tnt-go-freelancer-point-back-core/.../adapter/in/web/`),
  route `PUT /api/v1/gofp/relay-point-profiles/mine` (méthode `upsertMine`, ligne ~86) → `RelayPointAccessGuard.prepareMine`.
  Auto-approbation d'un nouveau point : décision D-158 (propriété d'activation dans `GofpFreelancerService`, ligne ~47 ; à relire).
- **Garde d'accès** : `RelayPointAccessGuard` (`.../application/service/RelayPointAccessGuard.java`). Lien de propriété : le
  `userId` du jeton est le `coreUserId` d'un `GofpFreelancer` ; un point appartient au freelancer dont il porte
  `coreFreelancerId`. Méthodes : `requireOwnerOrStaff`, `myRelayPoints`, `currentRelayPoint(ctx)` (D-225 : le point de l'`aid` du
  jeton, sinon le plus récent), `prepareMine`, `prepareWrite`, `requireStaff`. **Le garde ne connaît que le propriétaire et
  l'équipe plateforme** : le personnel d'un point n'a aucun accès.
- **Flotte (D-228, déjà livrée)** : `RelayFleetController` (`/api/v1/gofp/relay-point-profiles/mine/fleet/**`),
  `RelayFleetService`, `RelayFleetException`, port `AgencyFleetUseCase` dans
  `business/tnt-resource-core/.../application/port/in/`. Il n'exige **aucun rôle** `resource:*` : l'appartenance du véhicule à
  l'agence du point est prouvée dans le port. Un véhicule d'une autre agence répond 404 `VEHICLE_NOT_FOUND`. Un conducteur doit être
  un livreur `APPROVED` et actif (422 `DRIVER_NOT_ELIGIBLE` sinon). Test d'intégration de référence : `RelayFleetFullStackIT`.
- **Annonces du propriétaire** : `GET /api/announcements/mine`.
- **Personnel : manque réel.** `RelayOperatorController` (`identity/tnt-actor-core/.../adapter/in/web/RelayOperatorController.java`,
  `@RequestMapping("/api/v1/relay-operators")`) : `POST` est protégé par `@RequirePermission(resource = "actor", action = "write")`
  et **crée le profil d'opérateur de l'appelant lui-même** (`currentUser.userId()`, avec `hubId`, créneaux, capacité) ;
  `GET /me` lit le sien. **Il n'existe aucune route « mon équipe »** (inviter, affecter, retirer, lister) et le propriétaire n'a pas
  `actor:write`.
- **Permissions de `RELAY_OPERATOR` (11)** : `HUB_SEARCH`, `HUB_OCCUPANCY`, `DELIVERY_RELAY_HANDOFF`, `DELIVERY_CONFIRM`,
  `TRUST_READ`, `TRUST_VERIFY`, `TRUST_ANCHOR`, `DISPUTE_CREATE`, `INCIDENT_CREATE`, `INCIDENT_READ`,
  `ORGANIZATION_DELIVERY_SETTINGS_READ`. **Rien** sur le stock, les horaires, les frais, la flotte, les envois, l'équipe.
- **Réponse du propriétaire à un colis non retiré, envois, etc.** : voir `docs/architecture/chantiers/` et D-228.

### 4.5 Market : état actuel des routes

Module : `coreBackend/tnt-market-back-core`, paquet `com.yowyob.tiibntick.core.marketback`.

| Contrôleur (`adapter/in/web/`) | Préfixe | Garde actuel |
|---|---|---|
| `MarketListingController` | `/api/v1/platform/market/listings` | `@PreAuthorize("isAuthenticated()")` sur `POST`, `PUT /{id}`, `POST /{id}/publish`, `POST /{id}/approve`, `POST /{id}/reject`, … |
| `MarketServiceOfferController` | `/api/v1/platform/market/service-offers` | `isAuthenticated()` (create, update, activate, deactivate) |
| `MarketCampaignController` | `/api/v1/platform/market/campaigns` | `isAuthenticated()` (create, activate, pause, end) |
| `MerchantContractController` | `/api/v1/platform/market/contracts` | `isAuthenticated()` (create, sign, countersign, renew) |
| `QuoteRequestController` | `/api/v1/platform/market/quote-requests` | `isAuthenticated()` (create, responses, select, reject) |
| `MarketOrderController` | `/api/v1/platform/market/orders` | `isAuthenticated()` ; seule `POST /{id}/payment` ajoute `@RequirePermission(resource="payment", action="process")` |
| `ProviderReviewController` | `/api/v1/platform/market/reviews` | `isAuthenticated()` (submit, **approve, reject, flag**) |
| `AdminMarketModerationController` | `/api/v1/admin/market` | **protégé** : `@RequirePermission(resource="market-moderation-admin", action="read|manage")` |
| `AdminMarketCommerceController`, `AdminMarketProviderListController` | `/api/v1/admin/market/**` | permissions `market-commerce-admin:*`, `market-provider-admin:read` (à relire) |
| `MarketSearchController`, `MarketStatsController` | — | **Non vérifié** (à auditer au lot 1) |

- **Faille (vérifiée dans le contrôleur et dans le service)** : `MarketListingController.approve` et `.reject` portent la
  description « Admin: » mais n'exigent que `isAuthenticated()`. Le service
  (`application/service/MarketListingApplicationService.approveListing`, ligne ~193) ne contrôle **aucun droit d'appelant** : il
  charge l'annonce du tenant, génère l'URL (slug) et appelle `listing.approve(adminId)`. **Tout utilisateur connecté peut donc
  approuver ou rejeter une annonce de n'importe quel prestataire.** Même défaut sur `ProviderReviewController` (`approve`,
  `reject`, `flag`). **Non exécuté :** la faille n'a pas été reproduite en direct ; le lot 1 commence par la reproduire par un test.
- **Seconde entrée de la même faille** : `adapter/in/sync/MarketOfflineOperationApplier.java` exécute les commandes hors ligne
  `APPROVE_LISTING` et `REJECT_LISTING` avec des champs **`actorId` et `tenantId` lus dans le JSON envoyé par le client**
  (`IdActorTenantRequest`), sans contrôle d'appelant dans cette classe. **Non vérifié :** comment la route de synchronisation
  (`logistics/tnt-sync-core`) authentifie et autorise l'appelant avant d'appeler les applicateurs.
- **Le contrôle d'objet manque aussi** (à vérifier au lot 6) : les routes de modification d'une annonce, d'une offre, d'une
  campagne, d'un contrat reçoivent un identifiant d'objet ; rien lu ne prouve que l'appelant en soit le propriétaire.
- `ProviderType` (domaine Market) : `AGENCY`, `FREELANCER`, `RELAY_POINT`. `ServiceType` : `STANDARD_DELIVERY`,
  `EXPRESS_DELIVERY`, `SAME_DAY_DELIVERY`, `FRAGILE_DELIVERY`, `HEAVY_CARGO`, `RELAY_PICKUP`, `DOOR_TO_DOOR`,
  `SCHEDULED_DELIVERY`, `BULK_DELIVERY`.
- **Permissions Market existantes** (dans `TntPermission`) : `market-commerce-admin:read|manage`,
  `market-moderation-admin:read|manage`, `market-provider-admin:read`. **Aucune** permission Market côté prestataire ou acheteur.
  **Aucune** de ces permissions n'est attribuée à un rôle de `TntRole` : seul `TNT_ADMIN` (permission globale) les satisfait.

### 4.6 Création des profils et des rôles à la première connexion (rappel vérifié)

- Compte créé sur le portail **Yowyob One ID** (`auth-dev.yowyob.com` : authentification **uniquement**). Les **espaces,
  organisations, agences et services abonnés** se créent sur **`dev.yowyob.com`** (portail distinct) ; le jeton retourné décrit ce
  qui a été créé ou choisi (`oid`, `aid`).
- **Go** : après connexion, `lib/server/profile.ts` (`GET /api/v1/clients/me` ou `/freelancers/me`, puis `POST /api/v1/clients` ou
  `/freelancers` sur 404). Le Core crée le profil **puis attribue** `CLIENT` ou `FREELANCER` en « au mieux » :
  `ClientProfileService.grantClientRole` et `FreelancerService` (`identity/tnt-actor-core/.../application/service/`) appellent
  `assignRoleUseCase.assignRole(tenantId, userId, "CLIENT" | "FREELANCER", tenantId)` ; si l'attribution échoue, **le profil est
  quand même renvoyé** (modèle à reprendre pour les nouveaux rôles).
- **POINT** : `src/app/api/relay-points/apply/route.ts` (frontend) enchaîne `POST /api/addresses`,
  `POST /api/v1/gofp/freelancer-profiles`, `POST /api/v1/gofp/relay-point-profiles`. **Aucun rôle TiiBnTick n'est attribué par ce
  chemin dans le code lu** : le propriétaire agit par propriété du point.
- Le rôle ajouté n'apparaît dans le **jeton suivant** (le Kernel l'y met) ; le Core, lui, le voit tout de suite dans ses
  affectations locales. Les frontends doivent **renouveler le jeton** après une attribution.

### 4.7 Interfaces et environnements

- **POINT** (`TiiBnTick-RelayPoint-Frontend`) : console du propriétaire sous `src/app/rp-manager/` (`layout.tsx`, `page.tsx`),
  vues listées dans `src/lib/managerViews.ts`, appels au Core par des routes serveur (BFF) sous `src/app/api/**` qui utilisent
  `coreFetch`/`forwardedAuth`/`coreErrorResponse` de `src/lib/bff/coreBackend.ts`, propriété du point vérifiée par
  `src/lib/bff/mine.ts`. Catalogues `src/i18n/fr.json` et `src/i18n/en.json` (clés plates triées, contrôle
  `python3 scripts/i18n-sync.py check`, paramètres écrits `{{nom}}`). Tests : `npx vitest run`, `npx tsc --noEmit`, `npx next build`.
- **Go** (`TiiBnTick-Go-Freelance-Frontend`) : profil `lib/server/profile.ts`, contexte `context/AuthContext.tsx`.
- **Environnements de développement** (état du 2026-12-22) : Core `https://tiibntick-core-dev.yowyob.com` (redéployé le
  2026-12-21 à 12:23 UTC avec la fusion de la PR #53 ; santé agrégée **`DEGRADED`** à cause d'entrées `DEAD` de l'outbox des
  rôles), Go `https://tiigo-dev.yowyob.com`, POINT `https://tiipoint-dev.yowyob.com`.
- **État de la synchronisation des rôles (constat du 2026-12-15, `docs/plateforme-administration/specifications.md` § 7.5 bis) :**
  entrées `ASSIGN_ROLE` en échec (`401 GET /api/roles` sur d'anciens tenants, un `Connection refused` pendant un redémarrage du
  Kernel). Cause probable : le compte de service du Core n'a pas les droits de plateforme dans le Kernel. **Chaque nouveau rôle est
  un `POST /api/roles` vers le Kernel** : tant que ce n'est pas réglé, les nouveaux rôles peuvent produire de nouvelles entrées
  `DEAD` sur les environnements réels (les tests d'intégration, eux, désactivent l'envoi : voir 8.3).

---

## 5. Décisions du mainteneur du 2026-12-22

Réponses données en séance (à reporter au registre, annexe A) :

1. **Qui travaille où :** chauffeurs et livreurs travaillent sur les interfaces de **Go**, de **POINT** et du **mobile** (qui
   embarque Go et POINT).
2. **Faille Market :** **la corriger** (approbation et rejet).
3. **Chauffeurs et livreurs de point :** **un seul rôle `RELAY_POINT_DRIVER`**, le **type de contrat** (permanent ou indépendant)
   étant une **donnée**, pas un rôle.
4. **Market :** **un prestataire unique** et **un modérateur**. (Pas de rôle acheteur : le `CLIENT` existant suffit. Pas de rôle
   « commerçant » : **non décidé**, voir 11.)
5. **Rôles POINT demandés :** `RELAY_POINT_OWNER` (propriétaire d'un point **ou d'un réseau** de points), un **gestionnaire** de
   point, des **chauffeurs** (permanents ou indépendants, éventuellement **entre plusieurs points**), des **livreurs permanents**
   de point (« rien à voir avec `PERMANENT_DELIVERER` côté Agency »).
6. **Constats à traiter** (section 3 du bilan du 2026-12-22) : tout est à traiter dans ce chantier, voir lots 1 à 7.
7. **Le travail peut être confié à un autre outil** : ce document doit donc être complet et vérifiable (c'est son objet).

---

## 6. Les nouveaux rôles : spécification

**Total après chantier : 16 rôles** (11 existants + 5 nouveaux).

### 6.1 Principes

- Un **rôle** dit **ce que l'on peut faire** ; une **donnée** dit **qui l'on est** (contrat, statut). C'est pourquoi permanent ou
  indépendant n'est **pas** un rôle (décision 3).
- Deux couches de contrôle, **toutes deux nécessaires** : (1) la **permission** (`@RequirePermission`) répond « le rôle de
  l'appelant autorise-t-il cette fonction ? » ; (2) le **contrôle d'objet** répond « cet objet est-il à moi / à mon point ? »
  (garde d'appartenance). Ne remplacez jamais l'un par l'autre.
- Les **noms de permission suivent le schéma `ressource:action`** (voir `TntPermission.java`).
  **Toute permission déclarée doit être exigée** quelque part (test du catalogue).

### 6.2 Les cinq rôles

| Code (**À CRÉER**) | Libellé | Portée | Pour qui | Qui l'attribue, quand |
|---|---|---|---|---|
| `RELAY_POINT_OWNER` | Relay Point Owner | `ORGANIZATION` (le réseau Kernel) | propriétaire d'**un** point ou d'**un réseau** de points | **automatiquement** à la création du premier point du propriétaire (portée = son organisation Kernel `oid`) |
| `RELAY_POINT_MANAGER` | Relay Point Manager | `AGENCY` (un point) | gestionnaire délégué d'**un** point | le propriétaire, via la gestion d'équipe (lot 4) ; un gestionnaire de 3 points sur 10 reçoit **3 affectations** |
| `RELAY_OPERATOR` (**existant**, inchangé) | Relay Point Operator | `AGENCY` (un point) | personnel de comptoir | le propriétaire ou le gestionnaire (lot 4) |
| `RELAY_POINT_DRIVER` | Relay Point Driver | `AGENCY` (un point) ; **plusieurs affectations possibles** | chauffeurs et livreurs d'un point, **permanents ou indépendants** | le propriétaire ou le gestionnaire, **ou automatiquement** à l'affectation d'un véhicule du point (lot 3) |
| `MARKET_PROVIDER` | Market Provider | `TENANT` + contrôle d'objet | tout prestataire du Market (`AGENCY`, `FREELANCER` ou `RELAY_POINT`) | automatiquement à la création de sa vitrine (lot 3) |
| `MARKET_MODERATOR` | Market Moderator | `TENANT` (comme `SUPPORT_AGENT`, `MEDIATOR`) | modération des annonces et des avis | un administrateur (`TNT_ADMIN`) par `TntRoleAssignmentAdminController` |

Notes :

- **Pourquoi `ORGANIZATION` pour le propriétaire** : un point = une agence Kernel, un réseau = une organisation Kernel (D-225). Un
  propriétaire d'un seul point est une organisation à une agence : le même rôle convient.
- **Pourquoi `AGENCY` pour le personnel** : pour POINT, « agence Kernel » **égale** « point ». `RELAY_OPERATOR` (portée AGENCY) est
  donc déjà correct au niveau d'un point. Le seul malentendu est le **vocabulaire** (le produit Agency utilise aussi
  « AGENCY ») : **ne renommez rien**, mettez la remarque dans le catalogue (D-221).
- **Livreur permanent de point** et **chauffeur** : même rôle `RELAY_POINT_DRIVER`. Le nom est volontairement **différent** de
  `PERMANENT_DELIVERER` (Agency) pour ne pas les confondre.
- **Un indépendant garde `FREELANCER`** (portée TENANT) **et** reçoit `RELAY_POINT_DRIVER` sur chaque point qu'il sert.
- Le **type de contrat** est une donnée de l'**appartenance à l'équipe** (lot 4) : `PERMANENT` ou `INDEPENDENT`.

### 6.3 Matrice d'actions POINT (valeurs par défaut à confirmer, voir 11, P-2)

✔ = autorisé, ✖ = refusé, (propre) = seulement ses propres éléments.

| Action | OWNER | MANAGER | OPERATOR | DRIVER |
|---|---|---|---|---|
| Créer un point supplémentaire (réseau) | ✔ | ✖ | ✖ | ✖ |
| Voir stock, colis attendus, non retirés, horaires, frais | ✔ | ✔ | ✔ | ✖ |
| Enregistrer un dépôt, remettre un colis | ✔ | ✔ | ✔ | ✖ |
| Modifier horaires, mettre en pause / réactiver, capacité, stockage | ✔ | ✔ | ✖ | ✖ |
| Modifier les **frais** du point | ✔ | ✖ | ✖ | ✖ |
| Voir la flotte | ✔ | ✔ | ✔ | (propre) |
| Écrire la flotte (ajouter, affecter, maintenance) | ✔ | ✔ | ✖ | ✖ |
| Mettre un véhicule hors service | ✔ | ✖ | ✖ | ✖ |
| Créer un envoi au guichet | ✔ | ✔ | ✔ | ✖ |
| Choisir et payer un livreur pour un envoi | ✔ | ✔ | ✖ | ✖ |
| Voir l'équipe | ✔ | ✔ | ✖ | ✖ |
| Gérer l'équipe | ✔ (tous les rôles du point) | ✔ (opérateurs et chauffeurs seulement) | ✖ | ✖ |
| Facturation, portefeuille | ✔ | ✖ | ✖ | ✖ |
| Missions et livraisons assignées, confirmation, échec, position | ✖ | ✖ | ✖ | ✔ (propre) |

### 6.4 Permissions

**Existantes à réutiliser** (noms vérifiés dans `TntPermission.java` ; relisez le fichier : il est plus long que cette liste) :
`hub:search`, `hub:occupancy`, `hub:read`, `hub:manage`, `delivery:relay-handoff`, `delivery:confirm`, `delivery:fail`,
`delivery:list-courier`, `delivery:view-ops`, `trust:read`, `trust:verify`, `trust:anchor`, `dispute:create`, `incident:create`,
`incident:read`, `organization:delivery-settings:read`, `organization:delivery-settings:write`, `announcement:respond`,
`announcement:elect`, `location:update`, `geofence:check`, `deliverer:read`, `resource:read`, `resource:write`, `resource:reserve`,
`actor:read`, `billing:read`, `wallet:read`, `market-moderation-admin:read`, `market-moderation-admin:manage`.

**Nouvelles permissions POINT — À CRÉER** (noms proposés ; l'exécutant peut ajuster en gardant le schéma `ressource:action`, puis
**consigne** le choix) :

| Permission | Sert à |
|---|---|
| `relay-point:read` | lire le point : stock, attendus, non retirés, horaires, frais |
| `relay-point:manage` | horaires, pause/réactivation, capacité, stockage |
| `relay-point:pricing` | modifier les frais du point |
| `relay-point-fleet:read` | lire la flotte |
| `relay-point-fleet:write` | ajouter, affecter, libérer, maintenance |
| `relay-point-fleet:retire` | mise hors service |
| `relay-point-shipment:create` | créer un envoi au guichet |
| `relay-point-shipment:select` | choisir et payer un livreur |
| `relay-point-team:read` | lire l'équipe |
| `relay-point-team:manage` | inviter, affecter, retirer |

**Nouvelles permissions Market — À CRÉER** (même remarque) : `market-listing:write` (créer, modifier, soumettre **ses**
annonces), `market-offer:write`, `market-campaign:write`, `market-contract:write`, `market-quote:respond` (répondre à une
demande de devis), `market-order:manage` (traiter une commande reçue). Les permissions **de l'acheteur** (`market-order:create`,
`market-quote:create`, `market-review:create`) vont au **`CLIENT`** existant. Les routes de **modération** réutilisent
**`market-moderation-admin:*`**, que **`MARKET_MODERATOR`** reçoit.

> **Construisez la matrice route par route à partir du code, pas de ce tableau.** Commande d'inventaire :
> `grep -nE "@(Get|Post|Put|Patch|Delete)Mapping|@PreAuthorize|@RequirePermission" coreBackend/tnt-market-back-core/src/main/java/com/yowyob/tiibntick/core/marketback/adapter/in/web/*.java`.
> Règle : **créer/modifier/publier un objet de prestataire** → permission prestataire **+ contrôle d'objet** ; **modérer** →
> `market-moderation-admin:*` ; **routes d'acheteur** → permissions du `CLIENT` ; **lectures publiques** → inchangées.

---

## 7. Les lots de travail, dans l'ordre

Chaque lot : **objectif, fichiers, étapes, critères d'acceptation, tests, exemple de commit.** Faites-les **dans cet ordre**.
Le lot 1 est **indépendant et prioritaire** (faille de sécurité).

### Lot 0 — Préparation, ligne de base, prérequis

**Objectif :** partir d'un état connu et ne pas confondre vos erreurs avec l'existant.

1. Vérifiez la branche et l'état git (section 2.1). Lisez le fichier de consignes du dépôt et `docs/decisions/registre-decisions.md`
   (au moins D-158, D-162, D-171, D-176, D-179, D-211 à D-218, D-221 à D-228).
2. **Compilez** : `mvn -o -q test-compile` (JDK 21 obligatoire ; sur la machine du mainteneur : SDKMAN `21.0.9-tem`).
3. **Mesurez la ligne de base** des tests des modules touchés **avant** de coder, et **écrivez le résultat** (nombre de tests,
   échecs existants) dans le rapport :

   ```bash
   mvn -o test -pl foundation/tnt-roles-core,business/tnt-resource-core,coreBackend/tnt-go-freelancer-point-back-core,coreBackend/tnt-market-back-core,identity/tnt-actor-core
   mvn -o -q -pl tnt-bootstrap test -Dtest='RoleCatalogueDocumentTest,NoRoleCodeCheckArchitectureTest'
   ```
   Échecs **déjà connus** (indépendants de ce chantier, d'après le mainteneur) : tests liés à Redis, ArchUnit, ITs de l'outbox,
   test de notification instable. Ne les « réparez » pas ici.
4. **Prérequis Kernel (action humaine, hors code) :** le compte de service du Core doit avoir les droits de créer et lire des rôles
   dans le Kernel (voir 4.7). Tant que ce n'est pas fait, **ne déployez pas** ce chantier sur un environnement réel sans
   prévenir : de nouvelles entrées `DEAD` apparaîtront. Rédigez dans le rapport la liste des appels Kernel concernés
   (`POST /api/roles` ×5 rôles).
5. **Document destiné au Kernel** : lisez `docs/architecture/roles-et-permissions-pour-le-kernel.md`. Sa section 4 est la **proposition** des
   cinq rôles et des permissions nouvelles ; ses sections 1 à 3 décrivent l'existant au 2026-12-22.
6. **Premier commit du chantier** : ce document et celui du Kernel, déjà commités avant le lot 0 (`git log --oneline origin/main..HEAD`).

**Acceptation :** branche propre, compilation OK, ligne de base écrite, document commité.

### Lot 1 — Corriger la faille du Market (priorité 1)

**Objectif :** seuls les porteurs de `market-moderation-admin:manage` peuvent approuver, rejeter ou signaler.

**Étapes :**

1. **Écrire d'abord le test qui échoue** (reproduction) : un utilisateur connecté **sans** permission appelle
   `POST /api/v1/platform/market/listings/{id}/approve` et obtient aujourd'hui **200** (ou l'erreur métier) au lieu de **403**.
   Même chose pour `/reject`, et pour `POST /api/v1/platform/market/reviews/{id}/approve|reject|flag`.
2. **Où mettre la garde.** Recommandation : **sur la méthode du cas d'usage** (`MarketListingApplicationService.approveListing`,
   `rejectListing`, et l'équivalent pour les avis dans le service des avis, **à localiser**) avec
   `@RequirePermission(resource = "market-moderation-admin", action = "manage")`, car l'aspect s'applique à tout bean Spring (4.2) et
   couvre **toutes** les entrées : routes plateforme, routes `/api/v1/admin/market/**` (déjà protégées : la double garde est sans
   effet) et **synchronisation hors ligne**. **Vérifiez** que l'annotation sur l'implémentation est bien interceptée (appel par
   l'interface, mandataire Spring) par un test.
   Si vous préférez les contrôleurs, protégez **aussi** l'entrée hors ligne : **n'acceptez aucun `actorId` ni `tenantId` venu du
   JSON** pour ces opérations, prenez-les du contexte de sécurité courant.
3. **Entrée hors ligne** (`MarketOfflineOperationApplier`, `APPROVE_LISTING`, `REJECT_LISTING`, et de façon générale **toute
   commande** qui lit `actorId`/`tenantId` du JSON) : montrez par un test qu'un jeton sans permission ne peut pas approuver par
   cette voie ; remplacez les identifiants du JSON par ceux du contexte courant.
4. **Décider du sort des routes plateforme `approve`/`reject`** : les **supprimer** (la route d'administration existe, avec audit
   via `change(...)` dans `AdminMarketModerationController`) ou les **garder protégées**. Par défaut : **les garder protégées**
   (changement de contrat minimal) et **le consigner** ; signaler dans les documents de contrat si un client les appelait
   (Market frontend : **non vérifié**).
5. **Auditer tout le Market** (lot 6 en détaille la suite) : produire, dans le rapport, le tableau « route → garde avant → garde
   après » pour **chaque** route de tous les contrôleurs de 4.5, y compris `MarketSearchController` et `MarketStatsController`.
6. **Administration :** les files de modération et décisions sont déjà dans `AdminMarketModerationController` ; ajoutez la
   mention dans `docs/plateforme-administration/specifications.md` si une entrée manque.

**Tests (obligatoires) :** unitaire de l'aspect sur le cas d'usage (403 sans permission, succès avec) ; **test d'intégration**
sur l'application complète avec un jeton sans droit (403) et un jeton `TNT_ADMIN` (succès) ; test de l'entrée hors ligne ;
**mutation** : retirez l'annotation, le test doit devenir rouge (notez-le dans le rapport). Modèle d'IT : `RelayFleetFullStackIT`
(8.3).

**Acceptation :** aucun utilisateur connecté sans droit ne peut approuver, rejeter ou signaler par aucune des entrées ; tests verts ;
documents mis à jour. Commit : `fix(market): require moderation permission to approve, reject or flag listings and reviews`.

### Lot 2 — Les cinq rôles et leurs permissions

**Objectif :** les rôles existent dans le code, dans le catalogue et dans les tests, **sans** être encore attribués.

**Étapes :**

1. `TntRole.java` : ajoutez `RELAY_POINT_OWNER`, `RELAY_POINT_MANAGER`, `RELAY_POINT_DRIVER`, `MARKET_PROVIDER`, `MARKET_MODERATOR`
   (code, libellé, **portée de 6.2**, `true` pour « rôle système », jeu de permissions). **Copiez le style des constantes
   existantes** (lisez `RELAY_OPERATOR` et `PERMANENT_DELIVERER` en entier).
2. `TntPermission.java` : ajoutez les permissions **À CRÉER** de 6.4 **et rien d'autre**.
3. Composez les jeux de permissions d'après la matrice 6.3 (OWNER = MANAGER + frais + mise hors service + gestion complète de
   l'équipe + facturation ; MANAGER = OPERATOR + horaires/pause + flotte en écriture + choix du livreur + équipe restreinte ;
   DRIVER = permissions de livreur : `delivery:confirm`, `delivery:fail`, `delivery:list-courier`, `delivery:view-ops`,
   `delivery:relay-handoff`, `location:update`, `geofence:check`, `incident:create`, `incident:read`, `dispute:create`, plus la
   lecture de **sa** flotte ; `MARKET_PROVIDER` = permissions prestataire de 6.4 ; `MARKET_MODERATOR` =
   `market-moderation-admin:read|manage`).
4. **Lisez et décidez** pour `TntRoleTemplateRegistry` et `bootstrap/registry/TntRoleDefinition` (4.3) ; **consignez**.
5. Adaptez les tests : `RoleCatalogueDocumentTest` (`hasSize(11)` → **16**, message « sixteen »), l'en-tête « onze » du
   `RoleCatalogueGenerator`, `TntRoleDefinitionRegistryTest` (liste de codes), tout autre test qui énumère les rôles
   (`grep -rn "RELAY_OPERATOR" --include='*Test.java' .`).
6. **Régénérez le catalogue** : `mvn -o -q -pl tnt-bootstrap test -Dtest=RoleCatalogueDocumentTest -Dcatalogue.update=true`,
   relancez **sans** l'option, puis commitez `docs/architecture/catalogue-des-roles.md`.
7. **Chaque permission nouvelle doit être exigée** (test `unresolvedGaps`) : les lots 3 à 6 les exigent. **Pour que le test passe
   à la fin du lot 2**, soit vous enchaînez les lots 4 à 6 dans le même état de la branche **avant** d'exécuter ce test global,
   soit vous exigez provisoirement chaque permission dans un cas d'usage réel du lot suivant : **ne contournez pas le test**.
   Recommandation : implémentez les lots 2, 4, 5, 6 **puis** exécutez le test du catalogue.

8. **Mettez à jour `docs/architecture/roles-et-permissions-pour-le-kernel.md`** avec les noms **réellement retenus** : déplacez les cinq rôles et
   les permissions de la section 4 vers les sections 1 à 3 (même format `TiiBnTick : ressource : action` + description courte, une ligne par
   permission, une description par rôle), corrigez les totaux (16 rôles) et la date. Ce document ne se génère pas : relisez-le contre
   `TntPermission.java` (chaque constante y figure une fois) avec la commande de la section 9.

**Acceptation :** `TntRole.values().length == 16`, catalogue régénéré et à jour, document du Kernel à jour, tests d'énumération verts.
Commit : `feat(roles): add relay point owner, manager, driver and market provider, moderator roles`.

### Lot 3 — Attribution automatique et révocation

**Objectif :** les bons rôles arrivent au bon moment, sans intervention humaine, **« au mieux »** (le profil est renvoyé même si
l'attribution échoue, comme `ClientProfileService.grantClientRole`).

1. **Propriétaire.** Dans le chemin de création d'un point (`GofpRelayPointProfileController.upsertMine` → services du module
   `tnt-go-freelancer-point-back-core`, **lisez la chaîne complète d'appel**), après la création du **premier** point d'un
   propriétaire : `assignRole(tenantId, userId, "RELAY_POINT_OWNER", <organisation Kernel du point>)`. **Vérifiez d'où vient
   l'identifiant d'organisation** (`kernelOrganizationId` du point, D-225 ; `kernelOrganizationId`/`kernelAgencyId` sur le profil).
   Idempotent : une seconde création ne duplique pas.
2. **Chauffeur.** Dans `RelayFleetService.assignDriver` (et `releaseDriver`, `retire`) : à l'affectation d'un conducteur à un
   véhicule du point, attribuer `RELAY_POINT_DRIVER` sur la portée = **agence Kernel du point** ; à la libération, **révoquer
   seulement si le conducteur n'a plus aucun véhicule de ce point** et n'est pas membre permanent de l'équipe (lot 4). Si aucune
   appartenance n'existe, **créer** une appartenance `INDEPENDENT` (valeur par défaut, voir 11, P-4).
3. **Prestataire Market.** À la création de la vitrine / du profil prestataire (**localisez l'endroit exact** : voir
   `MarketListingApplicationService.createListing` et la commande `CreateMarketListingCommand`), attribuer `MARKET_PROVIDER`
   (portée `TENANT`).
4. **Révocation** : `TntRoleRevocationService` existe (`foundation/tnt-roles-core/.../application/service/`) : **lisez-le** et
   réutilisez-le ; jamais d'écriture directe en base.
5. **Cache :** après chaque attribution ou révocation, l'événement `tnt.roles.permission-changed` doit partir (voir
   `ScopedRoleConfirmationService`) : **vérifiez** que votre chemin le déclenche (la logique d'affectation le fait normalement).
6. **Jeton :** documentez, pour les frontends (lot 7), que le rôle n'apparaît dans le jeton qu'au renouvellement.

**Tests :** IT : créer un point → l'affectation `RELAY_POINT_OWNER` existe avec la bonne portée ; affecter un chauffeur →
`RELAY_POINT_DRIVER` sur **ce** point et pas sur un autre ; libérer → révoqué ; deuxième point du même propriétaire → pas de
doublon ; échec simulé de l'attribution → **le profil est quand même renvoyé**. Commit : `feat(gofp): grant owner and driver roles at point creation and vehicle assignment`.

### Lot 4 — Gestion d'équipe d'un point relais

**Objectif :** le propriétaire (et le gestionnaire, dans ses limites) invite, affecte, retire, liste l'équipe de **son** point.

**Modèle de données (À CRÉER, proposition) :** table `gofp_relay_point_team_members` — `id`, `relay_point_id` (clé du point,
`gofp_relay_points`), `user_id`, `role_code` (`RELAY_POINT_MANAGER` | `RELAY_OPERATOR` | `RELAY_POINT_DRIVER`), `contract_type`
(`PERMANENT` | `INDEPENDENT`, **seulement pour `RELAY_POINT_DRIVER`**), `status` (`ACTIVE` | `REVOKED`), `invited_by`,
`created_at`, `revoked_at`. Contrainte d'unicité sur (`relay_point_id`, `user_id`, `role_code`) pour les lignes actives.
**Nouveau changeset Liquibase** dans le module `tnt-go-freelancer-point-back-core` (lisez ses changelogs existants pour le numéro
et le master ; règles 3.3) et exécutez `LiquibaseMasterChangelogIntegrationTest`.

**Routes (À CRÉER, proposition) :** sous `/api/v1/gofp/relay-point-profiles/mine/team` (même style que `…/mine/fleet`) :
`GET` (liste), `POST` (ajoute un membre : `userId`, `roleCode`, `contractType`), `POST /{memberId}/revoke`,
`POST /{memberId}/role` (changer de rôle). Permissions : `relay-point-team:read|manage` **sur le cas d'usage**.
**Règles métier :** le propriétaire peut tout ; le gestionnaire ne peut **ni** créer ni retirer un gestionnaire, **ni** toucher au
propriétaire ; on ne peut pas se retirer le dernier propriétaire ; un chauffeur **indépendant** doit être un livreur `APPROVED`
et actif (même règle que `RelayFleetService.eligibleDriver`) ; un membre ne peut pas être ajouté deux fois au même rôle sur le même
point. À l'ajout : **créer l'appartenance puis attribuer le rôle** (portée = agence Kernel du point) par `assignRole` ; au retrait :
**révoquer**.
**Erreurs typées** sur le modèle de `RelayFleetException` (codes JSON et statuts HTTP, traduits côté frontend par
`codedErrorText`).
**Point à clarifier avec le Kernel (P-1, voir 11)** : une personne **non rattachée** à l'agence Kernel du point n'obtient pas de
jeton avec cet `aid` (le Kernel ne propose à une personne que les agences auxquelles elle est rattachée). Le Core ne peut **pas**
créer ce rattachement. Par défaut : documenter que **le propriétaire rattache la personne à l'agence sur `dev.yowyob.com`**, puis
l'ajoute à l'équipe dans POINT ; **ne simulez pas** ce rattachement dans le Core.
**Remplacer ou compléter `RelayOperatorController`** : il crée le profil de l'**appelant** pour lui-même. Ne le cassez pas
(contrat existant) ; **ajoutez** la route d'équipe, et **liez** l'opérateur au point via `hubId` = identifiant géographique du
point (`coreRelayPointId`) si le modèle d'opérateur est conservé : **lisez** `ICreateRelayOperatorProfileUseCase` et son service.
**Administration :** consignez dans la spécification d'administration la **supervision des équipes de points** (liste par point,
retrait forcé avec motif au journal immuable).

**Tests :** unitaires du service (matrice des règles ci-dessus), contrôleur, **IT** complet (propriétaire ajoute un opérateur →
affectation créée ; gestionnaire essaie d'ajouter un gestionnaire → 403 ; autre propriétaire → 404 ; retrait → révocation ;
dernier propriétaire → refus), isolation entre deux points d'un même réseau, **changeset** validé.
Commit : `feat(gofp): team management for relay points (members, roles, contract type)`.

### Lot 5 — Étendre le garde d'accès au personnel

**Objectif :** le gestionnaire, l'opérateur et le chauffeur agissent sur **leur** point selon la matrice 6.3 ; le propriétaire
continue de tout pouvoir.

1. `RelayPointAccessGuard` : ajouter la notion de **« point auquel l'appelant appartient »** (propriétaire **ou** membre actif de
   l'équipe), via la table du lot 4. **Ne comparez jamais un code de rôle** : décidez par **permission** (`@RequirePermission`
   sur le cas d'usage) **et** par appartenance (le point demandé est celui de l'appelant : propriétaire ou membre actif).
2. `currentRelayPoint(ctx)` (D-225) : pour un membre, le point de l'`aid` du jeton dont il est membre ; **jamais** un point choisi
   par le corps de la requête.
3. Pour chaque route POINT existante (liste dans `GofpRelayPointProfileController`, `RelayPointMineDetailsController`,
   `RelayPointPricingController`, `RelayFleetController`, routes de dépôts `RelayDepositService`, colis attendus, envois) :
   décider la permission requise selon 6.3 et l'ajouter **sur le cas d'usage**. Produire dans le rapport le tableau
   « route → permission → rôles qui l'ont ».
4. **Flotte :** le port `AgencyFleetUseCase` (D-228) reste **sans rôle** `resource:*` ; **ajoutez** la permission
   `relay-point-fleet:*` sur `RelayFleetService` **avant** d'appeler le port, de sorte que les deux couches s'additionnent.
5. Le chauffeur n'accède qu'à **ses** véhicules et missions : ajoutez le filtre par `userId` du jeton dans les lectures
   concernées.

**Tests :** IT par rôle : pour **chaque** action de 6.3, un test positif et un test négatif ; un membre du point A ne voit rien du
point B ; un propriétaire de deux points agit sur les deux ; mutation : retirez l'annotation d'une route, le test négatif devient
rouge. Commit : `feat(gofp): relay point staff may act on their point according to their role`.

### Lot 6 — Faire exiger des permissions par tout le Market

1. À partir de l'inventaire du lot 1 et de la règle de 6.4 : ajoutez `@RequirePermission` **sur les cas d'usage** pour toutes les
   routes de prestataire, d'acheteur et de modération, selon la matrice **que vous construisez** et que vous **consignez** au
   registre.
2. **Contrôle d'objet :** pour chaque route qui reçoit un identifiant d'objet (annonce, offre, campagne, contrat, devis, commande),
   vérifiez que l'appelant en est **partie** (propriétaire, acheteur, prestataire visé). **Le `providerId` ne doit jamais venir du
   corps** : dérivez-le du jeton et du profil (`AGENCY` → organisation, `FREELANCER` → l'utilisateur, `RELAY_POINT` → le point).
   **Non vérifié :** comment `providerId` est fourni aujourd'hui (`CreateMarketListingCommand`) : **lisez-le d'abord**.
3. Attribuez aux rôles les permissions correspondantes (`MARKET_PROVIDER`, `CLIENT`, `MARKET_MODERATOR`) : **mettez à jour
   `TntRole`**, régénérez le catalogue **et** mettez à jour le document du Kernel (sections 3 et 4.3).
4. **Contrats B2B** (`MerchantContractController` : `create`, `sign`, `countersign`) : le « commerçant » n'est **pas** un rôle
   (non décidé). Par défaut : le prestataire crée et contresigne, le **client** (`CLIENT`) signe ; consignez (11, P-3).
5. **Frontend Market** (`TiiBnTick-Market-Frontend`) et `tiibntick-market-backend` : **vérifiez** s'ils appellent le Core
   (`grep -rn "platform/market" .` dans ces dépôts) et **listez** dans le rapport les appels dont le comportement change
   (401/403 nouveaux). **Ne modifiez pas ces dépôts** sans accord.

**Tests :** IT par groupe de routes : jeton sans droit → 403 ; prestataire A sur l'objet de B → 403/404 ; modérateur → succès sur
la modération ; acheteur (`CLIENT`) sur ses commandes. Commit : `feat(market): enforce permissions and object ownership on every market route`.

### Lot 7 — Interfaces POINT, Go et mobile

**Règles communes :** aucune clé en dur dans l'interface (catalogues fr et en, mêmes clés, paramètres `{{nom}}`), tous les états
(chargement, erreur avec « Réessayer », vide, « aucun résultat », succès), écritures avec bouton occupé et erreur dans la fenêtre,
**jamais de réécriture automatique d'une écriture**, clavier complet, contraste AA, mode sombre, mobile.

**POINT (`TiiBnTick-RelayPoint-Frontend`) :**

1. **Rôle courant** : ajoutez, côté BFF, une route qui expose les rôles/permissions utiles de l'appelant sur le point courant
   (le Core doit la fournir : **si elle n'existe pas, ajoutez-la au Core au lot 5**, petite route en lecture, exigeant seulement
   d'être connecté, qui renvoie le rôle de l'appelant sur le point courant). **Ne déduisez jamais le rôle en lisant le jeton côté
   navigateur.**
2. **Navigation selon le rôle** : `src/lib/managerViews.ts`, `src/app/rp-manager/layout.tsx`, `page.tsx` : masquer les vues
   interdites (le serveur reste l'autorité : un 403 s'affiche proprement).
3. **Nouvelle vue « Équipe »** : liste, ajout (recherche du livreur par nom, jamais de saisie d'identifiant à la main), type de
   contrat, retrait avec confirmation et motif. Composants dans `src/components/console/` sur le modèle de `FleetPanel.tsx`.
4. **Renouvellement du jeton** après une attribution (voir `src/components/shell/WorkspaceDialog.tsx` et `src/lib/sessionRefresh.ts`).
5. Lien « Créer ou gérer mes espaces, organisations et agences » (déjà en place) : montrer aussi, dans l'écran d'ajout d'un
   membre, la consigne de rattachement à l'agence sur `dev.yowyob.com` (P-1).
6. Tests : `npx vitest run` (tests du BFF : propriété, rôle refusé, liste blanche), `npx tsc --noEmit`, `python3 scripts/i18n-sync.py
   check`, `npx next build`, puis **captures d'écran regardées** (normal, lent, panne, vide, refus, clair/sombre, mobile, fr/en).

**Go (`TiiBnTick-Go-Freelance-Frontend`) :** le chauffeur ou livreur de point y travaille. **Ne construisez des écrans que si le
mainteneur le demande** (11, P-5) ; sinon, vérifiez seulement que `lib/server/profile.ts` n'est pas cassé par les nouveaux rôles
(profil `FREELANCER` inchangé).

**Mobile :** dépôt **absent** de l'espace de travail, maintenu par un autre développeur. **Ne le modifiez pas.** Écrivez un
**résumé de changement de contrat** (nouvelles routes d'équipe, nouveaux rôles et leur portée, comportement 403 du Market,
renouvellement du jeton, vues par rôle) et déposez-le dans `docs/` **et** dans `../echanges-mobile-bff/`.

### Lot 8 — Documentation, registre, administration

1. **Registre des décisions** : entrée de l'annexe A, au prochain numéro libre ; ajoutez les décisions que **vous** prenez (noms
   de permissions, matrice Market, valeurs par défaut de la section 11).
2. **Spécification d'administration** (`docs/plateforme-administration/specifications.md`) : supervision des équipes de points,
   modération du Market (si manquant), attribution du rôle `MARKET_MODERATOR`, retrait forcé d'un membre.
3. **Catalogue** régénéré ; `docs/architecture/permissions-retirees-et-ajoutees.md` : ajoutez les permissions créées.
4. **Architecture** : `docs/architecture/agence-succursale-point-relais.md` (nouvelle sous-section sur l'équipe du point) ;
   ce document de chantier : cochez ce qui est fait, notez ce qui ne l'est pas.
5. **Journal technique** : `docs/audits/remediation/evenements/journal-technique.md`, une entrée de lot avec les preuves.
6. **Contrat mobile et Agency** : voir lot 7.

---

## 8. Règles de test et de vérification

### 8.1 Principes (non négociables)

1. **Écrire ET exécuter des tests d'intégration** avant de dire « vérifié » : unitaire seul ne suffit pas. L'IT `RelayFleetFullStackIT`
   a trouvé un défaut (403 sur `resource:write`) que les tests unitaires ne voyaient pas.
2. **Chaque garde de sécurité a un test positif et un test négatif**, et une **mutation** : retirez la garde, le test négatif doit
   devenir rouge ; remettez-la. Notez-le dans le rapport.
3. **Aucun test désactivé, supprimé ou assoupli** pour faire passer la suite.
4. **Testez l'isolation** : un acteur d'un point ou d'un prestataire A ne voit ni ne modifie rien de B.
5. **Testez les états d'échec** (attribution de rôle qui échoue, Kernel indisponible) : le profil est renvoyé, rien ne casse.

### 8.2 Tests unitaires (modules touchés)

```bash
export JAVA_HOME=$HOME/.sdkman/candidates/java/21.0.9-tem PATH=$JAVA_HOME/bin:$PATH     # chemin du mainteneur ; sinon tout JDK 21
mvn -o -q -pl <module> install -DskipITs -Dtest=<Classe> -Dsurefire.failIfNoSpecifiedTests=false
mvn -o test -pl foundation/tnt-roles-core,business/tnt-resource-core,coreBackend/tnt-go-freelancer-point-back-core,coreBackend/tnt-market-back-core,identity/tnt-actor-core
```

(`-pl` accepte plusieurs modules séparés par des virgules ; ajoutez `-am` si des modules dépendants doivent être reconstruits.)

### 8.3 Tests d'intégration (application complète)

- **Modèle à imiter :** `tnt-bootstrap/src/test/java/com/yowyob/tiibntick/bootstrap/RelayFleetFullStackIT.java`.
  Éléments à reprendre : `@SpringBootTest(webEnvironment = RANDOM_PORT)`, `@AutoConfigureWebTestClient`,
  `@EnabledIfEnvironmentVariable(named = "TNT_IT_KAFKA_BOOTSTRAP", matches = ".+")`, `@MockitoBean ReactiveJwtDecoder` qui renvoie
  des `Jwt` fabriqués (revendications `tid`, `oid`, `aid`, `permissions`, `roles`), `@DynamicPropertySource` qui fixe la base,
  Redis, Kafka et désactive Elasticsearch.
- **Important :** cet IT fixe `TNT_ROLES_PROVISION_ON_STARTUP=false` et un Kernel factice (`tnt.kernel.base-url=http://localhost:9`) :
  **l'envoi des rôles au Kernel n'est donc pas testé par les ITs.** Testez cet envoi par des tests unitaires sur le modèle de
  `KernelRoleProvisioningAdapterTest`, et **dites** dans le rapport que le Kernel réel n'a pas été exercé.
- **Infrastructure :** soit `cd tnt-bootstrap && docker compose up -d` (PostgreSQL/PostGIS, Redis, Kafka ; ports par défaut du
  fichier de consignes : 5432, 6379, 9092), soit les conteneurs que vous avez déjà. L'IT lit `TNT_IT_DB_HOST`, `TNT_IT_DB_PORT`
  (défaut 5433), `TNT_IT_DB_NAME`, `TNT_IT_DB_USER`, `TNT_IT_DB_PASSWORD`, `TNT_IT_REDIS_HOST`, `TNT_IT_REDIS_PORT`,
  `TNT_IT_KAFKA_BOOTSTRAP`. **Réglez-les pour votre infrastructure** (relisez le `docker-compose.yml`).
- **Commande :**

  ```bash
  cd tiibntick-core
  export TNT_IT_KAFKA_BOOTSTRAP=localhost:9092 TNT_IT_DB_PORT=5432 TNT_IT_DB_PASSWORD=<mot de passe de votre base>
  mvn -o verify -Pintegration-tests -pl tnt-bootstrap -am -Dtest=NoSuchTest -Dsurefire.failIfNoSpecifiedTests=false \
      -Dit.test=<NomDeLIT> -Dfailsafe.failIfNoSpecifiedTests=false > /tmp/it.log 2>&1
  ```
  `-am` est **nécessaire**. Les rapports sont dans `tnt-bootstrap/target/failsafe-reports/`. **Ne modifiez pas les sources pendant
  la compilation.** Lancez en arrière-plan si l'outil le permet : un IT dure plusieurs minutes.
- **Après tout changelog Liquibase :**
  `mvn -o verify -Pintegration-tests -pl tnt-bootstrap -am -Dtest=NoSuchTest -Dsurefire.failIfNoSpecifiedTests=false -Dit.test=LiquibaseMasterChangelogIntegrationTest -Dfailsafe.failIfNoSpecifiedTests=false`.

### 8.4 Tests d'architecture et de catalogue (à relancer à chaque lot touchant aux rôles)

```bash
mvn -o -q -pl tnt-bootstrap test -Dtest='RoleCatalogueDocumentTest,NoRoleCodeCheckArchitectureTest' -Dsurefire.failIfNoSpecifiedTests=false
```
`RoleCatalogueDocumentTest` doit passer **sans** `-Dcatalogue.update=true` à la fin du chantier (le document est commité à jour).

### 8.5 Frontends

```bash
cd TiiBnTick-RelayPoint-Frontend
npx tsc --noEmit
npx vitest run
python3 scripts/i18n-sync.py check
npx next build
```
Puis **lancez l'application** contre un Core (local ou un faux Core qui peut être lent, vide ou en panne), **regardez les captures
d'écran**, vérifiez la console du navigateur (aucune erreur), les deux langues, clair et sombre, mobile.

### 8.6 Honnêteté du rapport

Séparez **Vérifié (exécuté, avec le résultat)**, **Non vérifié**, **Écarts avec ce document**. Ne dites pas « testé » pour ce qui
ne l'est que par lecture.

---

## 9. Tableau « affirmation → commande de contrôle »

Relancez ces commandes **avant** de vous appuyer sur l'affirmation.

| Affirmation de ce document | Commande de contrôle (depuis la racine du Core) |
|---|---|
| Il y a 11 rôles | `grep -cE '^\s+[A-Z_]+\(\s*$' foundation/tnt-roles-core/src/main/java/com/yowyob/tiibntick/core/roles/domain/model/TntRole.java` puis lire l'enum |
| Portées possibles | `cat foundation/tnt-roles-core/src/main/java/com/yowyob/tiibntick/core/roles/domain/model/RoleScopeType.java` |
| Signature de l'affectation | `grep -n "assignRole" foundation/tnt-roles-core/src/main/java/com/yowyob/tiibntick/core/roles/application/service/TntRoleAssignmentService.java` |
| L'aspect couvre tout bean | `grep -nE "@Around" foundation/tnt-roles-core/src/main/java/com/yowyob/tiibntick/core/roles/adapter/in/web/TntPermissionAspect.java` |
| Le test du catalogue compte 11 | `grep -n "hasSize" tnt-bootstrap/src/test/java/com/yowyob/tiibntick/bootstrap/catalogue/RoleCatalogueDocumentTest.java` |
| Routes Market sans permission | `grep -nE "@PreAuthorize\|@RequirePermission" coreBackend/tnt-market-back-core/src/main/java/com/yowyob/tiibntick/core/marketback/adapter/in/web/*.java` |
| `approveListing` sans contrôle | `grep -n "approveListing" -A15 coreBackend/tnt-market-back-core/src/main/java/com/yowyob/tiibntick/core/marketback/application/service/MarketListingApplicationService.java` |
| Entrée hors ligne qui lit `actorId` | `grep -n "APPROVE_LISTING" -A4 coreBackend/tnt-market-back-core/src/main/java/com/yowyob/tiibntick/core/marketback/adapter/in/sync/MarketOfflineOperationApplier.java` |
| Garde du point = propriétaire seulement | `grep -nE "public " coreBackend/tnt-go-freelancer-point-back-core/src/main/java/com/yowyob/tiibntick/core/gofreelancer/application/service/RelayPointAccessGuard.java` |
| Pas de route « mon équipe » | `grep -rn "team" --include='*Controller.java' coreBackend/tnt-go-freelancer-point-back-core identity/tnt-actor-core` (doit ne rien trouver d'utile) |
| `RelayOperatorController` crée le profil de l'appelant | `sed -n 70,102p identity/tnt-actor-core/src/main/java/com/yowyob/tiibntick/core/actor/adapter/in/web/RelayOperatorController.java` |
| Permissions Market existantes | `grep -n "MARKET_" foundation/tnt-roles-core/src/main/java/com/yowyob/tiibntick/core/roles/domain/model/TntPermission.java` |
| `TNT_ADMIN` vient du registre | `grep -n "TNT_ADMIN" foundation/tnt-roles-core/src/main/java/com/yowyob/tiibntick/core/roles/application/service/TntRoleAssignmentService.java` |
| Le document du Kernel couvre toutes les permissions | `grep -oE 'public static final String [A-Z_0-9]+ *= *"[^"]+"' foundation/tnt-roles-core/src/main/java/com/yowyob/tiibntick/core/roles/domain/model/TntPermission.java \| wc -l` (attendu au 2026-12-22 : 124) puis comparer au total annoncé en fin de section 2 du document du Kernel |
| Dernier numéro de décision | `grep -oE '^### D-[0-9]+' docs/decisions/registre-decisions.md \| sort -t- -k2 -n \| tail -1` |
| Santé du Core de dev | `curl -s https://tiibntick-core-dev.yowyob.com/actuator/health` (attendu : `DEGRADED` tant que les entrées `DEAD` existent) |
| Routes déployées sur le Core de dev | `curl -s https://tiibntick-core-dev.yowyob.com/v3/api-docs` (document public, **long à générer** : laissez 2 minutes) |

---

## 10. Pièges connus

1. **Le test du catalogue** échoue si une permission est déclarée sans être exigée, ou si le document n'est pas régénéré.
2. **Un changeset fusionné ne se modifie jamais** ; une base de production refuserait de démarrer.
3. **Pas d'`INSERT` de rôle dans Liquibase** ; `TntRole` fait foi.
4. **`@RequirePermission` ne marche que sur `Mono`/`Flux`** ; sur une autre valeur de retour : `UnsupportedOperationException`.
5. **Les ITs n'envoient rien au Kernel** (envoi désactivé) : ne concluez rien sur le Kernel réel.
6. **Jackson est strict** sur les champs inconnus des corps de requête (400) : n'ajoutez pas de champ côté frontend sans l'ajouter au
   record de requête du Core.
7. **Un rôle d'agence ou d'organisation lu dans le jeton attend la confirmation du Core** (D-176) ; une affectation locale
   fraîche n'est visible dans le jeton qu'après renouvellement.
8. **Portées :** ne pensez pas « tenant » pour isoler : le tenant est unique, l'isolation est par `oid`/`aid`.
9. **Le Kernel ne se modifie pas** ; il décide du rattachement d'une personne à une agence (P-1).
10. **Next.js 14 met en cache `fetch`** côté serveur : le client BFF doit passer `cache: "no-store"` (déjà fait dans `coreFetch`).
11. **Paramètres de traduction** : `{{nom}}` (double accolade) ; une simple accolade n'est jamais remplacée (un test le garde).
12. **Ne tuez jamais un processus par motif** (`pkill -f motif`) depuis un script : le motif peut figurer dans votre propre commande
    et tuer votre shell. Utilisez l'identifiant du processus.
13. **Les routes protégées répondent 401 même quand elles n'existent pas** (le filtre de sécurité passe d'abord) : pour savoir si une
    route est déployée, lisez la documentation OpenAPI, pas le code HTTP.
14. **`/actuator/health` `DEGRADED` ne veut pas dire « arrêté »** : liveness et readiness restent `UP`.

---

## 11. Points ouverts et valeur par défaut à prendre

À consigner au registre comme **décisions de l'exécutant**, pas du mainteneur, tant que celui-ci ne les a pas tranchées.

| # | Question | Valeur par défaut recommandée |
|---|---|---|
| **P-1** | Comment une personne est-elle rattachée à l'agence Kernel d'un point ? Le Core ne peut pas le faire. | Le propriétaire rattache la personne sur `dev.yowyob.com` ; POINT l'affiche comme consigne ; le Core n'ajoute à l'équipe que des utilisateurs existants. |
| **P-2** | La matrice d'actions 6.3 | Celle de 6.3 (gestionnaire sans frais, sans mise hors service, sans facturation). |
| **P-3** | Rôle « commerçant » du Market (contrats B2B) | Pas de rôle ; le prestataire crée et contresigne, le `CLIENT` signe. |
| **P-4** | Type de contrat d'un chauffeur affecté sans appartenance préalable | `INDEPENDENT`. |
| **P-5** | Écrans de chauffeur dans Go | Aucun écran nouveau sans demande du mainteneur ; vérifier seulement l'absence de régression. |
| **P-6** | Le port sans rôle `AgencyFleetUseCase` reste-t-il ? | Oui, avec la permission `relay-point-fleet:*` ajoutée devant (lot 5). |
| **P-7** | Routes plateforme `approve`/`reject` du Market : supprimer ou garder | Garder, protégées par `market-moderation-admin:manage`. |
| **P-8** | Nom exact des nouvelles permissions | Ceux de 6.4, ajustables en gardant `ressource:action`. |
| **P-9** | Branche des dépôts frontend | La même branche que le Core, sauf instruction contraire. |

---

## 12. Rapport final attendu et critères d'achèvement

### 12.1 Plan du rapport (en français, un seul message final)

1. **Ce qui a été fait**, lot par lot, avec les commits (`git log --oneline origin/main..HEAD`).
2. **Ligne de base** mesurée au lot 0 et **résultat final** des mêmes commandes.
3. **Vérifié** : chaque test exécuté, la commande, le résultat (nombre de tests, échecs), les mutations faites.
4. **Non vérifié** : tout ce qui ne l'est pas (Kernel réel, Market frontend, mobile, déploiement…).
5. **Écarts avec ce document** : faits qui se sont révélés faux ou périmés, avec la commande qui le prouve.
6. **Décisions prises seul** (section 11 et autres), numéro de registre.
7. **Tableau route → garde avant → garde après** pour le Market ; **tableau route → permission → rôles** pour POINT.
8. **Risques et actions humaines** : droits du compte de service dans le Kernel, entrées `DEAD` attendues, rattachement à l'agence
   (P-1), message à l'équipe mobile.
9. **Commandes de push** à lancer par le mainteneur (vous ne poussez pas sans demande).

### 12.2 Critères d'achèvement (tous obligatoires)

- [ ] Aucun utilisateur connecté sans droit ne peut approuver, rejeter ou signaler une annonce ou un avis par **aucune** entrée.
- [ ] `TntRole` compte 16 rôles ; catalogue régénéré et à jour ; `RoleCatalogueDocumentTest` et `NoRoleCodeCheckArchitectureTest` verts.
- [ ] Création d'un point → `RELAY_POINT_OWNER` ; affectation d'un conducteur → `RELAY_POINT_DRIVER` ; création de vitrine →
      `MARKET_PROVIDER` ; tous en « au mieux ».
- [ ] Routes d'équipe, changeset Liquibase validé, IT d'équipe vert (rôles, isolation, règles métier).
- [ ] Garde du point étendu ; test positif et négatif pour **chaque** ligne de la matrice 6.3.
- [ ] Toutes les routes du Market exigent une permission et, quand c'est pertinent, un contrôle d'objet ; IT verts.
- [ ] POINT : vue « Équipe », navigation par rôle, tests, build, captures regardées, deux langues.
- [ ] Documentation : registre, spécification d'administration, catalogue, **document du Kernel**, architecture, journal, contrat mobile.
- [ ] Contrôle des mentions interdites (3.1, point 7) : **0** ; identité git inchangée ; aucun trailer.
- [ ] Rapport honnête (12.1).

---

## 13. Annexes

### Annexe A — Entrée à reporter au registre des décisions

> À ajouter en fin de `docs/decisions/registre-decisions.md`, au prochain numéro libre, **sans modifier les entrées existantes**.

```
### D-2NN · Rôles POINT et Market, équipe d'un point relais, sécurité du Market · 2026-12-22

**Constat du mainteneur (texte libre) :** « ne vois tu pas qu'il manque certains [rôles] dans TiiBnTick concernant toutes les
plateformes de TiiBnTick et particulièrement POINT ? »

**Proposition de l'assistant de séance (bilan) :** RELAY_POINT_OWNER (portée organisation), gestionnaire de point (portée agence),
RELAY_OPERATOR conservé, chauffeur de point (portée agence), MARKET_PROVIDER, MARKET_MODERATOR ; limites : pas de route « mon
équipe », garde du point = propriétaire seulement, routes du Market sans permission, routes approve/reject du Market ouvertes à tout
utilisateur connecté, synchronisation des rôles vers le Kernel DEGRADED, rôle visible au jeton suivant.

**Questions posées et réponses :**
1. Un seul rôle de chauffeur avec le type de contrat en donnée (recommandé) ou deux rôles ? → « Un seul rôle RELAY_POINT_DRIVER,
   avec le type de contrat en donnée (ma recommandation) »
2. Dans quelle application travaillent chauffeurs et livreurs ? → « sur les interfaces de Go, POINT et le mobile (dans lequel est
   présent Go et POINT) »
3. Market : prestataire unique, modérateur, rôle « commerçant » ? → « Market oui prestataire unique, modérateur »
4. Corriger tout de suite la faille approve/reject du Market ? → « corriger la faille approve/reject du Market »
5. Compléments du mainteneur : « Il faudrait aussi des rôles pour les chauffeurs permanent ou indépendant (entre plusieurs point
   relais POINT), livreurs permanents (rien à voir avec le livreur permanent côté AGENCY), un gestionnaire (sachant que […]
   RELAY_OPERATOR actuel a pour portée Agency) d'un point relais POINT […] en plus du rôle RELAY_POINT_OWNER pour le propriétaire
   d'un point relais ou d'un réseau de points relais POINT. » Et : « Consigne aussi tout ce que tu as cité dans 3. Ce que ces rôles
   ne régleront pas seuls dans les tâches à faire ainsi que tous les nouveaux rôles à ajouter. »

**Décisions prises pour l'appliquer :** voir `docs/architecture/chantiers/roles-point-et-market-brief.md` (sections 6 et 7) ;
valeurs par défaut de la section 11 consignées comme décisions de l'exécutant.
```

### Annexe B — Matrice des routes POINT à protéger (point de départ, à compléter par l'inventaire du code)

Contrôleurs à inventorier (même dossier : `coreBackend/tnt-go-freelancer-point-back-core/src/main/java/com/yowyob/tiibntick/core/gofreelancer/adapter/in/web/`) :
`GofpRelayPointProfileController`, `RelayPointMineDetailsController`, `RelayPointPricingController`, `RelayFleetController`,
contrôleurs de dépôts (`RelayDeposit…`), de colis attendus, d'annonces (`AnnouncementController`, `GET /mine`) et de besoins de livraison.
Commande d'inventaire :

```bash
grep -nE "@(Get|Post|Put|Patch|Delete)Mapping|@RequestMapping|@PreAuthorize|@RequirePermission|CurrentUser" \
  coreBackend/tnt-go-freelancer-point-back-core/src/main/java/com/yowyob/tiibntick/core/gofreelancer/adapter/in/web/{GofpRelayPointProfileController,RelayPointMineDetailsController,RelayPointPricingController,RelayFleetController}.java
```

### Annexe C — Glossaire

| Terme | Sens |
|---|---|
| **Espace / tenant** | ensemble d'organisations dans le Kernel ; **le tenant du Core est unique** (`11111111-…`), l'isolation se fait par organisation et agence |
| **Organisation Kernel** | l'entreprise ou le réseau (pour POINT : le réseau du propriétaire) — claim `oid` |
| **Agence Kernel** | un site de terrain (pour POINT : **un point relais**) — claim `aid` |
| **Portée (scope)** | le niveau où un rôle s'applique : `SYSTEM`, `TENANT`, `ORGANIZATION`, `AGENCY` |
| **Affectation** | le triplet (utilisateur, rôle, identifiant de portée) |
| **Garde d'accès** | contrôle d'**objet** : « cet objet est-il à moi ? » (`RelayPointAccessGuard`) |
| **Permission** | contrôle de **fonction** : « mon rôle permet-il cette action ? » (`@RequirePermission`) |
| **Outbox de synchronisation des rôles** | file des envois de rôles vers le Kernel ; entrée `DEAD` = échec définitif |
| **`dev.yowyob.com`** | portail Yowyob : espaces, organisations, agences, services abonnés |
| **`auth-dev.yowyob.com`** | portail Yowyob One ID : **authentification seulement** |
| **POINT / Go / Agency / Market** | applications TiiBnTick : points relais / clients et livreurs indépendants / agences / place de marché |

### Annexe D — Fichiers à connaître (index)

| Sujet | Fichier (depuis la racine du Core) |
|---|---|
| Rôles et permissions par rôle | `foundation/tnt-roles-core/src/main/java/com/yowyob/tiibntick/core/roles/domain/model/TntRole.java` |
| Constantes de permissions | `foundation/tnt-roles-core/src/main/java/com/yowyob/tiibntick/core/roles/domain/model/TntPermission.java` |
| Affectation et révocation | `…/roles/application/service/TntRoleAssignmentService.java`, `TntRoleRevocationService.java` |
| Évaluation | `…/roles/application/service/TntPermissionEvaluator.java`, `…/roles/adapter/out/permission/LocalReactivePermissionResolver.java` |
| Aspect | `…/roles/adapter/in/web/TntPermissionAspect.java`, `RequirePermission.java` |
| Initialisation, envoi Kernel | `…/roles/application/service/TntRoleInitializationService.java`, `KernelRoleSyncWorker.java` |
| Santé des rôles | `tnt-bootstrap/src/main/java/com/yowyob/tiibntick/bootstrap/health/TntRoleSyncOutboxHealthIndicator.java` |
| Sécurité HTTP et jeton | `tnt-bootstrap/src/main/java/com/yowyob/tiibntick/bootstrap/config/TntSecurityConfig.java` |
| Rôles et permissions pour le Kernel | `docs/architecture/roles-et-permissions-pour-le-kernel.md` |
| Catalogue et ses tests | `docs/architecture/catalogue-des-roles.md`, `tnt-bootstrap/src/test/java/com/yowyob/tiibntick/bootstrap/catalogue/` |
| Point relais : garde | `coreBackend/tnt-go-freelancer-point-back-core/.../application/service/RelayPointAccessGuard.java` |
| Point relais : flotte | `…/application/service/RelayFleetService.java`, `…/adapter/in/web/RelayFleetController.java` |
| Port de flotte sans rôle | `business/tnt-resource-core/.../application/port/in/AgencyFleetUseCase.java` |
| Opérateurs de point | `identity/tnt-actor-core/.../adapter/in/web/RelayOperatorController.java` |
| Profils client et livreur, attribution « au mieux » | `identity/tnt-actor-core/.../application/service/ClientProfileService.java`, `FreelancerService.java` |
| Market | `coreBackend/tnt-market-back-core/src/main/java/com/yowyob/tiibntick/core/marketback/` |
| IT de référence | `tnt-bootstrap/src/test/java/com/yowyob/tiibntick/bootstrap/RelayFleetFullStackIT.java` |
| Décisions | `docs/decisions/registre-decisions.md` (D-158, D-162, D-171, D-176, D-179, D-211 à D-218, D-221 à D-228) |
| Chantier tenant unique | `docs/architecture/chantiers/tenant-unique-et-catalogue-des-roles.md` |
| Agence, succursale, point relais | `docs/architecture/agence-succursale-point-relais.md` |
| Administration | `docs/plateforme-administration/specifications.md` |
| Exemple de lot d'exécution précédent | `docs/PROMPT_CODER_lotC16_role_freelancer_a_la_creation.md` |
