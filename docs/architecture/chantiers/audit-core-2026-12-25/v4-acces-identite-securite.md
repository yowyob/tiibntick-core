# Lot V4-D — accès, identité, sécurité

Décisions : D-362, D-363, D-364, D-378, D-382, D-385 et SEC-012. Aucune nouvelle permission, aucun nouveau rôle.

## D-362 — delta de synchronisation filtré (LOG-018)

- Chaque version d'entité porte des **clés de portée** (`entity_version.scope_keys TEXT[]`, index GIN) calculées à
  l'indexation par `SyncScopeKeys` : `u:<personne>` (parties), `o:<organisation>` / `a:<agence>` (membres),
  `s:<TYPE>:o|a:<id>` (personnel habilité, litiges et incidents), `perm:announcement:respond`, `*` (public : point
  relais, alerte géographique, annonce/avis du Market).
- `SyncViewerFactory` construit, depuis le jeton, ce que l'appelant peut voir. Le delta (`pull`, `bootstrap`, `push`)
  ne renvoie que les lignes dont les clés rencontrent celles de l'appelant. Un administrateur de la plateforme voit tout.
- Personnel habilité : `dispute:resolve` (litiges), `incident:manage` (incidents), rôle `SUPPORT_AGENT` (livraisons et
  colis). Un jeton sans organisation ni agence est « habilité sur tout le locataire » ; sinon la portée est celle de
  son organisation ou de son agence.
- Une ligne sans clé n'est visible que du personnel habilité du locataire. `SyncScopeBackfill` (tâche planifiée
  ShedLock `sync-scope-backfill`, `tnt.sync.scope-backfill-initial-delay` / `-interval`) remplit les lignes
  indexées avant le changement, sans toucher à la date ni à la version (trigger du changeset 005).
- Changesets : `004_entity_version_scope_keys`, `005_entity_version_keep_date_on_scope_update`.
- Le delta propre à Agency (`AgencySyncService`) applique le même filtre.

## D-363 — Agency : permission par route et appartenance (LMA-021, LMA-022)

- `AgencyAccessGuard` (module org) : l'appelant appartient à l'agence s'il est administrateur plateforme, si
  l'organisation du jeton est l'organisation propriétaire, ou si l'agence du jeton est l'agence elle-même ou l'un de
  ses sites (antenne ou point relais, via `kernel_agency_id`). Agence inconnue du locataire : 404 ; agence qui n'est pas
  celle de l'appelant : 403.
- Permissions existantes sur chaque route : conformité (`dispute:read`, `incident:read`, `dispute:create`), analyse
  (`report:read`), facturation (`billing:read|write`, `invoice:read|issue`), suivi (`delivery:view-ops`), intake
  (`announcement:create` côté client ; `delivery:view-ops`, `mission:assign`, `delivery:create-direct` côté personnel),
  points relais (`hub:read`, `hub:occupancy`, `hub:manage`, `delivery:confirm`), commissions (`billing:read|write`).
- Litiges et incidents trouvés par (locataire, agence, id) : celui d'une autre agence est un 404.
  `incident-core` reçoit l'en-tête locataire ; `agencyId` et `respondentId` sont lus pour comparer.
- `submitClaim` : `missionId`, `contactEmail` (format, 254 car.), `description` (≤ 4000), `claimType` (≤ 40) validés
  (400) ; l'agence doit exister (404). Réclamation faite par le client : pas de test d'appartenance.
- La gouvernance d'Agency (registre, antennes, points relais, personnel, intégration) n'est pas modifiée.

## D-364 — identité portée par la personne (IDF-M-004, IDF-001, SEC-009)

- Port `IPersonIdentity` (auth-core), implémenté par `PersonIdentityService`. Le dépôt de profil tiers (`TpKycService`)
  l'alimente comme le dépôt acteur le faisait déjà : dépôt → personne « en revue », décision → identité de la personne.
  Une personne déjà vérifiée n'est jamais dé-vérifiée par le rejet d'un fichier de profil.
- Le valideur doit différer de la personne : refus (400) dans `decide` et `onProfileDecided` ; déjà refusé sur les deux
  dépôts de profil.
- Les interrupteurs D-263 et le refus `IDENTITY_REQUIRED` lisent la personne (`tnt_user`), pas le profil ; la
  vérification volontaire passe par la route de dépôt existante.

## D-378 — journal d'administration en panne (IDF-010)

- `IAdminActionRecorder.recordRequired` : l'écriture du journal est obligatoire, sinon 503 (`JournalUnavailableException`).
  `record` reste tolérant. Actions sensibles : sanction/levée (`UserStandingService`, hook `beforeStandingChange`),
  décision d'identité, résolution d'un cas d'argent (`WalletExceptionService`), avoir (`InvoiceService`).
  La ligne est écrite **avant** l'effet (avoir : dans la transaction, avant le changement de la facture et l'événement).

## D-382 — proxys RH et documents hérités (BOOT-011, BIL-025)

- Aucune permission `hrm:*`. Les deux adaptateurs refusent tout appel sans `Authorization: Bearer <jeton>` (401), tout
  chemin hors `[A-Za-z0-9._~:/-]` ou avec `..`, `//`, `%`, `?`, `#` (400), tout corps > `tnt.kernel.proxy.max-body-bytes`
  (1 Mio, 413), et coupent l'appel après `tnt.kernel.proxy.timeout-ms` (20 s, 504).

## SEC-012 — émetteur et audience du jeton Kernel

- `TntJwtValidator` : `tnt.auth.jwt.enforce-issuer-audience` (défaut **false**), `tnt.auth.jwt.expected-issuer`
  (défaut `kernel-core`), `tnt.auth.jwt.expected-audience` (défaut vide = non contrôlée). À activer par environnement
  après avoir confirmé les revendications émises par le Kernel.

## D-385 — déconnexion Go (IDF-M-002)

- `POST /api/auth/logout` (Go) appelle la déconnexion du Kernel (`/api/v1/auth/logout` avec le jeton d'accès et, s'il
  est fourni, `{"refreshToken": "…"}`) et vide les caches de permissions de la personne sur toutes les instances. Si le
  Kernel refuse : 502. Les clés de backend des plateformes ne changent pas.
