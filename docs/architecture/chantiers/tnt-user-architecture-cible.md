# `tnt_user` — la personne TiiBnTick : architecture cible

> **Statut : étude du 2026-12-24, décisions prises, aucun code modifié.** Ce document propose ; les
> décisions sont en section 14 : **toutes tranchées le 2026-12-24** (Q13 : identifiant d'acteur géré côté TiiBnTick, D-272, voir section 18). Quand elles seront tranchées, elles iront dans le registre
> (`docs/decisions/registre-decisions.md`, à partir de D-257).

## 1. Objet

Aujourd'hui la personne n'existe dans TiiBnTick que **à travers ses profils** (client, freelancer, livreur
d'agence, opérateur de relais). Rien ne représente la personne elle-même : pas de statut global, pas de KYC
d'identité unique, pas de date de première venue, pas de consentement. Et la clé qui identifie la personne n'est
pas la même partout (section 2). Cette étude pose une **table et un agrégat `tnt_user`**, clé primaire `user_id`
(= `sub` du jeton Kernel), et tout ce qui s'organise autour.

## 2. Constat vérifié dans le code

| # | Fait | Source |
|---|------|--------|
| F1 | La clé de personne dans les données est le `sub` : création des profils (`CreateClientProfileCommand(tenantId, userId)`), `findMine`, `GET /actors/me/profiles`, dépôt de KYC, langue (`i18n.user_language_preference.user_id`), droits d'administrateur (`tnt_platform_role_grants.user_id`), négociation (`thread_user_id`). La colonne s'appelle `actor_id`. | `ClientController`, `MyProfilesController`, `ActorKycController`, SQL i18n / roles |
| F2 | Le contexte de sécurité lit le claim **`actor`**, pas `sub` : `TntSecurityConfig` (chaîne `@Order(20)`, `oauth2ResourceServer.jwt`) transforme `actor`, `tid`, `aid`, `oid` en autorités `ACTOR_/TENANT_/AGENCY_/ORG_` ; `TntUserIdentity.actorId()` en sort. | `TntSecurityConfig` l. 385-393, `TntSecurityContextService` l. 113-116 |
| F3 | **Jeton réel du 2026-12-24** (Kernel de dev, compte de test, via la connexion du frontend Go) : claims `actor, sub, aud, permissions, iss, mfa, adm, exp, iat, jti, tid`. `sub` ≠ `actor`. **Ni `oid`, ni `aid`, ni `roles`** ; **`permissions` est maintenant présent** (il n'y était pas en octobre). Aucun des claims en snake_case que lit `TntJwtValidator` (`tenant_id`, `actor_id`, `organization_id`, `agency_id`). La liste de contextes du Kernel donne pour chaque contexte `userId` = `sub` et `actorId` = claim `actor` (jamais égaux). Preuve plus ancienne : `docs/e2e/c20/README.md` (2026-10-02), même constat `sub` ≠ `actor`. | vérification du 2026-12-24 (D-258) |
| F3b | `GET /api/v1/freelancers/me` et `/clients/me` renvoient 200 avec, dans le corps, à la fois le `sub` et le claim `actor`. Le corps a un `actorId` de premier niveau (= `profile.actor_id`) et un bloc `identity.actorId` qui vient de l'acteur Kernel (`findCurrent`). Le `sub` ne peut donc se trouver que dans `actorId` de premier niveau : **les profils sont bien enregistrés avec le `sub`** (déduction à partir du code et des booléens, valeurs non affichées). | vérification du 2026-12-24 ; `ClientProfileResponse`, `ActorIdentityResolutionService` |
| F4 | ~21 sites font `actorId() != null ? actorId() : userId()` (livraison ×8, Market ×4, Link ×4, facturation, trust) et ~19 lisent `actorId()` seul (incidents, litiges). Ils manipulent donc l'id du claim `actor`, pas celui des profils. | recensement `grep` du 2026-12-24 |
| F5 | Link : `NetworkNode.refId` = `actor_id` du profil (= `sub`) ; `LinkCaller.actorId()` renvoie le claim `actor` s'il existe. | `NetworkNodeProjectionService`, `LinkCaller` |
| F6 | Le drapeau `freelancer` du contexte appelle `isFreelancer(claim actor, tenant)` qui compare à `actor_id = sub` : faux pour tout jeton réel. Aucun lecteur trouvé. | `TntSecurityContextService.enrichWithActorData` |
| F7 | Statut et KYC sont **par profil** (`ActorStatus` ACTIVE/INACTIVE/SUSPENDED/BANNED, `KycStatus` PENDING/UNDER_REVIEW/VERIFIED/REJECTED/FLAGGED). Le dépôt de KYC se fait par type d'acteur ; `ActorKycService` ne traite que livreur, freelancer et opérateur de relais, pas le client. | `ActorKycService`, `ActorKycController` |
| F8 | Le Kernel garde déjà : `status`, `emailVerified`, `phoneVerified`, `mfaEnabled`, `governanceStatus`, nom, e-mail, téléphone, photo. | `docs/kernel-api/schemas.md` |
| F9 | Points d'extension qui existent déjà : port d'inversion `IYowAuthTntAdapter` (défini dans auth-core, implémenté dans actor-core) ; `AuthenticatedSessionPublisher/Listener` (tnt-common-core : jeton émis, profil créé) ; `ProfileCreationHooks` (bienvenue) ; `IActorEventPublisher` ; `TntAggregateEvent` (enveloppe Kafka). | code |
| F10 | Couches strictes L0-L6 contrôlées par `LayeringArchitectureTest` ; `tnt-auth-core` (fondation) ne peut pas dépendre d'`tnt-actor-core` (L2). | `tnt-bootstrap/.../architecture` |

**Levé le 2026-12-24 :** les claims d'un jeton d'aujourd'hui (F3), la clé enregistrée dans les profils (F3b), et le
fait que le `sub` est le `userId` du Kernel (liste de contextes). **Reste non vérifié :** (1) si des lignes déjà
écrites dans la livraison, les litiges, les incidents, Market, la facturation ou Link portent l'id du claim `actor`
(audit SQL, lot L0) ; (2) si un compte placé dans un **contexte d'organisation ou d'agence** reçoit `oid`/`aid`
(le compte de test n'a aucun contexte d'organisation : les trois contextes ont `organizationId` nul) ; (3) la lecture
directe du compte au Kernel (`/api/users/me`, `/api/actors/me` répondent 401 avec ce jeton depuis l'extérieur : le
Core passe par ses propres en-têtes de plateforme).

## 3. Principes

- **P1 — Une seule clé de personne : le `sub` Kernel.** Le Core n'invente pas d'identifiant de personne.
- **P2 — Le Kernel reste propriétaire de l'identité** (nom, e-mail, téléphone, photo, mot de passe, MFA, statut
  de compte Kernel). `tnt_user` ne les copie jamais (règle déjà posée dans `KernelUserAccount`).
- **P3 — `tnt_user` ne porte que ce qui est propre à TiiBnTick et propre à la personne**, pas à un rôle :
  présence, sanction TiiBnTick, identité vérifiée, consentement.
- **P4 — Le profil garde ce qui est propre au rôle** (agrément, véhicule, notation, position). Aucune donnée de
  rôle ne remonte dans `tnt_user`.
- **P5 — Toute décision d'accès combine les deux niveaux** par une règle unique et testée (section 8), jamais
  par des `if` dispersés.
- **P6 — Tout changement de statut est historisé** (qui, quand, pourquoi), en ajout seul, et publié en événement.
- **P7 — Mise en route sans risque** : le blocage a un interrupteur et un mode « observation » (il journalise
  sans bloquer) avant d'être activé.
- **P8 — Pas de clé étrangère entre schémas de modules** : les autres modules gardent un `uuid` par convention.

## 4. Modèle de domaine

Agrégat **`TntUser`** dans `tnt-actor-core` (L2), package `…actor.domain.model`.

```
TntUser
 ├─ UserId            (UUID = sub)
 ├─ Presence          firstSeenAt · firstSeenTenantId · firstSeenPlatform? · lastSeenAt
 ├─ KernelLink        kernelActorId?   (correspondance sub → id d'acteur Kernel, D-260)
 ├─ Standing          status · reason · since · until? · decidedBy
 ├─ IdentityKyc       status · verifiedAt? · reviewedBy? · rejectionReason?
 ├─ TermsAcceptance   version · acceptedAt            (0..1)
 └─ version (verrou optimiste) · createdAt · updatedAt
```

**`UserStatus`** : `ACTIVE`, `RESTRICTED` (lecture seule : consulter, pas créer ni transiger), `SUSPENDED`
(temporaire, `until` renseigné), `BANNED` (définitif). Le statut **effectif** se calcule à la lecture : un
`SUSPENDED` dont `until` est passé redevient `ACTIVE` (un travail planifié enregistre et publie la levée).

**`IdentityKyc`** réutilise l'énumération `KycStatus` existante (PENDING, UNDER_REVIEW, VERIFIED, REJECTED).
`FLAGGED` (fraude) reste au niveau du profil dans un premier temps ; voir question Q8.

**Transitions** (invariants portés par l'agrégat, pas par les services) :
- `ACTIVE → RESTRICTED | SUSPENDED | BANNED` ; `RESTRICTED → ACTIVE | SUSPENDED | BANNED` ;
  `SUSPENDED → ACTIVE | BANNED` ; `BANNED → ACTIVE` seulement par une décision d'administrateur motivée.
- Toute sanction exige un motif non vide ; `SUSPENDED` exige `until` dans le futur.
- `IdentityKyc` : `PENDING → UNDER_REVIEW → VERIFIED | REJECTED` ; `REJECTED → UNDER_REVIEW` (nouveau dépôt) ;
  `VERIFIED` ne se retire que par une décision d'administrateur motivée.
- Une personne ne modifie jamais son propre statut ni sa propre vérification d'identité.

## 5. Données

Schéma `tnt_actor` (celui d'actor-core). Nouveau fichier numéroté dans `migrations/` (jamais de modification des
anciens), changeset Liquibase, retour arrière écrit.

```sql
CREATE TABLE tnt_actor.tnt_user (
  user_id              UUID PRIMARY KEY,                 -- = sub du jeton Kernel
  first_seen_at        TIMESTAMPTZ NOT NULL,
  first_seen_tenant_id UUID        NOT NULL,
  first_seen_platform  VARCHAR(40),                      -- GO, POINT, LINK, MARKET, AGENCY… ; nul si inconnu
  last_seen_at         TIMESTAMPTZ NOT NULL,
  kernel_actor_id      UUID,                             -- id d'acteur du Kernel (claim `actor`), nul tant qu'inconnu
  status               VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
  status_reason        VARCHAR(500),
  status_since         TIMESTAMPTZ NOT NULL,
  status_until         TIMESTAMPTZ,
  status_decided_by    UUID,                             -- userId de l'administrateur
  identity_kyc_status  VARCHAR(16) NOT NULL DEFAULT 'PENDING',
  identity_verified_at TIMESTAMPTZ,
  identity_reviewed_by UUID,
  identity_rejection   VARCHAR(500),
  terms_version        VARCHAR(20),
  terms_accepted_at    TIMESTAMPTZ,
  version              BIGINT      NOT NULL DEFAULT 0,
  created_at           TIMESTAMPTZ NOT NULL,
  updated_at           TIMESTAMPTZ NOT NULL,
  CONSTRAINT ck_tnt_user_status CHECK (status IN ('ACTIVE','RESTRICTED','SUSPENDED','BANNED')),
  CONSTRAINT ck_tnt_user_suspended_until CHECK (status <> 'SUSPENDED' OR status_until IS NOT NULL)
);
CREATE UNIQUE INDEX ux_tnt_user_kernel_actor ON tnt_actor.tnt_user (kernel_actor_id) WHERE kernel_actor_id IS NOT NULL;
CREATE INDEX ix_tnt_user_status ON tnt_actor.tnt_user (status) WHERE status <> 'ACTIVE';
CREATE INDEX ix_tnt_user_kyc    ON tnt_actor.tnt_user (identity_kyc_status) WHERE identity_kyc_status = 'UNDER_REVIEW';

CREATE TABLE tnt_actor.tnt_user_history (               -- ajout seul : ni UPDATE ni DELETE
  id UUID PRIMARY KEY, user_id UUID NOT NULL,
  kind VARCHAR(16) NOT NULL,                             -- STATUS | IDENTITY_KYC | TERMS
  from_value VARCHAR(16), to_value VARCHAR(16) NOT NULL,
  reason VARCHAR(500), decided_by UUID, correlation_id UUID, at TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_tnt_user_history_user ON tnt_actor.tnt_user_history (user_id, at DESC);
```

- **Aucune donnée d'identité** (nom, e-mail, téléphone) : seulement des identifiants, des statuts et des dates.
- **`kernel_actor_id` (D-260)** : le Kernel identifie une *personne* par un `actorId` différent du `sub`, et ses
  routes de lecture d'acteur (`GET /api/actors/{id}`) attendent cet id. Le Core n'en gardait aucune trace : lire le
  nom ou le téléphone d'*une autre personne* à partir de son `actor_id` (= `sub`) appelait donc le Kernel avec le
  mauvais id. La colonne mémorise la correspondance. C'est un identifiant de liaison, pas une donnée d'identité :
  P2 est respecté (le nom, l'e-mail et la photo restent au Kernel). Elle est **remplie par `touch()`** depuis le
  claim `actor` du jeton de la personne elle-même ; si une valeur différente arrive plus tard, on garde la
  nouvelle, on journalise un avertissement et on n'écrase jamais par une valeur nulle. Unicité : un id d'acteur
  Kernel ne peut appartenir qu'à une personne.
- **Personnes jamais revenues** : après le remplissage de la migration, `kernel_actor_id` reste nul pour toutes les
  personnes qui ne se sont pas reconnectées. Résoudre leur identité renvoie alors une identité **dégradée**
  (identifiant seul, sans nom) plutôt qu'une erreur, et le manque est compté (`tnt.user.kernel_actor.missing`).
  Une lecture du Kernel *par id de compte* qui permettrait de le remplir à l'avance **n'est pas connue** ; à
  demander à l'équipe du Kernel (question Q13).
- **Pas de `tenant_id` sur `tnt_user`** : la personne est globale, comme sa langue. Sa présence par espace se lit
  dans ses profils.
- **Rattachement des profils** : la colonne `actor_id` des quatre tables de profils **garde son nom** (la renommer
  touche des dizaines de fichiers pour un gain faible) ; elle reçoit un commentaire SQL « = `tnt_user.user_id` »
  et, après remplissage, une clé étrangère créée `NOT VALID` puis validée. La création d'un profil garantit que
  la ligne `tnt_user` existe d'abord (insertion « si absente », section 6).
- **Autres modules** (livraison, litiges, Market, Link…) : leurs colonnes `actor_id`/`client_id` restent des `uuid`
  sans clé étrangère (P8) ; seule leur sémantique est fixée : c'est un `user_id`.

## 6. Architecture hexagonale

```
tnt-auth-core (fondation)                       tnt-actor-core (L2)
 ├─ port out  ITntAccountDirectory  ◄────────── adapter out  ActorCoreAccountDirectory  (implémente)
 │    touch(userId, tenantId, platform) → AccountSnapshot
 ├─ AccountGateWebFilter  (WebFilter, après l'authentification)        application
 └─ TntSecurityContext + accountStatus                                  ├─ TntUserService (use cases)
                                                                        ├─ UserStandingService (sanctions)
                                                                        ├─ IdentityKycService
                                                                        ├─ EligibilityPolicy (règle pure)
                                                                        └─ UserBackfill / UserStatusExpiryJob
                                                                       adapter in  : UserController (/users/me),
                                                                                     AdminUserController
                                                                       adapter out : R2dbcTntUserRepository,
                                                                                     UserEventPublisher
```

- **Port dans auth-core, implémentation dans actor-core** : même mécanisme que `IYowAuthTntAdapter`, donc aucune
  dépendance montante (F10). Sans implémentation, un adaptateur « neutre » laisse tout passer (tests de modules).
- **Création à la première requête** : `touch()` fait `INSERT … ON CONFLICT DO NOTHING` (avec `kernel_actor_id` pris du claim `actor`), complète `kernel_actor_id` s'il est nul ou différent, puis lit la ligne ;
  `last_seen_at` ne se met à jour que si l'ancienne valeur a plus d'une heure (un `UPDATE … WHERE` conditionnel,
  sans cache en écriture). Une insertion concurrente est sans effet.
- **Pourquoi pas au login** : le Core ne voit pas le login des frontends en SSO (le jeton vient du Kernel
  directement). `AuthenticatedSessionPublisher.tokenIssued` n'est déclenché que sur le chemin du proxy de login.
  La première requête authentifiée est donc le seul point garanti ; la création de profil reste une garantie
  supplémentaire.
- **Plateforme d'entrée** : renseignée seulement quand l'appel passe par la passerelle des plateformes
  (`/api/v1/platform/**`, où le client de plateforme est connu) ; sinon `NULL`. On n'invente pas.
- **Le filtre doit passer après** `ForwardedEndUserWebFilter` (qui remplace l'authentification par celle de
  l'utilisateur final pour Market et Link, D-231), sinon il verrait le client de plateforme. L'ordre sera couvert
  par un test d'intégration.
- **Le filtre n'enrichit pas `TntSecurityContext` à chaque appel de contrôleur** : il lit un instantané en cache
  (section 9) et le met dans l'attribut d'échange ; `TntSecurityContextService` le reprend.

## 7. Identité canonique : `sub` (décisions D-259 et D-260)

Corrige F2-F6 et conditionne tout le reste. **Le mainteneur a choisi l'étape B directement** (pas d'alias
intermédiaire).

- **Méthode guidée par le compilateur :** supprimer l'accesseur `actorId()` de `TntUserIdentity` et de
  `TntSecurityContext` ; ajouter `kernelActorId()` (claim `actor`) ; supprimer ce qui perd son sens
  (`isFullyLinked`, `hasActorProfile`, `requireActorId`, le drapeau `freelancer`). Chaque site, tests compris,
  devient une erreur de compilation à traiter : `userId()` quand il s'agit de la personne.
- Les ternaires `actorId() != null ? actorId() : userId()` deviennent `userId()`.
- Hors périmètre du remplacement : `profile.actorId()` (déjà le `sub`) et `ActorIdentitySummary.actorId` (id
  d'acteur Kernel).
- **Un commit par module**, relisable et annulable module par module ; règle ArchUnit : `kernelActorId()`
  réservé aux adaptateurs Kernel et au service qui renseigne `tnt_user.kernel_actor_id`.
- **Prérequis** : audit SQL en lecture seule de toutes les colonnes « acteur » de livraison, litiges, incidents,
  Market, facturation et Link : combien de lignes portent une valeur absente de `*_profiles.actor_id` ? Si oui,
  correspondance `claim actor → sub` puis script de rattrapage numéroté et testé.
- **Résolution de l'identité d'une autre personne** (nom, téléphone, photo pour Link, chat, litiges) : elle passe
  par `tnt_user.kernel_actor_id` ; sans valeur, identité dégradée (section 5). Aujourd'hui ce chemin appelle le
  Kernel avec le `sub`, ce qui est un défaut déjà présent (non vérifié en réel).

## 8. Règle d'éligibilité (deux niveaux, un seul endroit)

Service de domaine pur `EligibilityPolicy` (pas d'accès base, testable en table) :

```
canAct(action, user, profile?) =
      user.effectiveStatus  permet l'action          -- RESTRICTED : lecture seule ; SUSPENDED/BANNED : rien
  AND profile.actorStatus   permet l'action          -- si l'action vise un rôle
  AND exigences(action) satisfaites par user.identityKyc et profile.kycStatus
```

**Exigences décidées le 2026-12-24 (Q4a-Q4c, Q15, Q17-Q19 : D-262, D-263)**

| Action | Statut de la personne | Identité vérifiée | Agrément du rôle | Réglage |
|---|---|---|---|---|
| Répondre à une annonce, prendre une mission, mettre à jour une livraison (livreur) | ACTIVE | **exigée seulement si l'interrupteur « identité pour livrer » est activé** (défaut : **désactivé**) | oui | interrupteur global, tous les profils livreurs d'un coup |
| Publier une annonce, commander, payer (client) | ACTIVE | non | — | fixe |
| Retirer de l'argent du portefeuille | ACTIVE | exigée (défaut : **activé**) | oui, si profil de rôle | interrupteur « identité pour retirer de l'argent » |
| Opérer un point relais ou gérer une organisation | ACTIVE | exigée (défaut : **activé**) | oui | interrupteur « identité pour opérer un relais ou une organisation » |
| Consulter, voir sa carte, lire ses notifications, contacter le support | tout sauf `BANNED` (le support reste ouvert même banni) | non | non | fixe |

- `RESTRICTED` = lecture seule ; `SUSPENDED` et `BANNED` = aucune action, sauf contacter le support (Q7).
- **Missions en cours (Q16)** : la sanction interdit toute nouvelle mission ou annonce ; la personne peut **terminer,
  et seulement terminer**, les livraisons déjà commencées. Une sanction peut être marquée **« immédiate »** par
  l'administrateur (fraude) : les missions en cours sont alors arrêtées et signalées pour réaffectation manuelle.

### 8.1 Interrupteurs d'administration (décision D-263)

Trois réglages **globaux** (pas par livreur) dans les options de plateforme existantes
(`administration.tnt_platform_options`, qui porte déjà `require_freelancer_approval`) :

```sql
ALTER TABLE administration.tnt_platform_options
  ADD COLUMN require_identity_for_delivery       BOOLEAN     NOT NULL DEFAULT FALSE,
  ADD COLUMN identity_for_delivery_effective_at  TIMESTAMPTZ,            -- nul = immédiat
  ADD COLUMN require_identity_for_withdrawal     BOOLEAN     NOT NULL DEFAULT TRUE,
  ADD COLUMN require_identity_for_relay_ops      BOOLEAN     NOT NULL DEFAULT TRUE;
```

- **Désactivé par défaut pour livrer** : aucun livreur n'est obligé de faire vérifier son identité à sa première
  connexion avec un profil livreur. L'administrateur l'active **depuis la plateforme d'administration**, pour **tous
  les profils livreurs à la fois**.
- **À l'activation** (Q18) : un **aperçu** donne le nombre de livreurs qui seraient refusés ; l'administrateur choisit
  « immédiatement » ou « à partir du JJ/MM ». Avec une date : notification + bandeau dans l'application aux livreurs
  concernés (« vérifiez votre identité avant le JJ/MM ») ; rien n'est bloqué avant la date ; ensuite plus de nouvelle
  mission (les missions en cours se terminent, Q16). Désactiver l'interrupteur lève l'exigence immédiatement.
- Chaque changement est inscrit dans le journal immuable de l'administration (qui, quand, ancienne et nouvelle valeur,
  date d'effet) et publié (`platform.options.changed`).
- **La vérification d'identité est ouverte à tout livreur dès le départ, sans obligation** (Q19) ; une fois validée,
  un **badge « Identité vérifiée »** (un booléen, jamais la pièce) est visible des clients sur le profil du livreur.
- Le réglage est lu par `EligibilityPolicy` depuis un instantané mis en cache comme `AccountSnapshot` (60 s, Q3b).

La table des exigences est une **configuration lisible et versionnée**, pas des conditions éparpillées dans les
contrôleurs. Les endpoints qui ne dépendent pas du statut restent toujours accessibles : `/users/me`, `/auth/*`,
la lecture publique, la contestation d'une sanction (Q7).

**Réponse du serveur** : `403` avec un code stable `ACCOUNT_RESTRICTED | ACCOUNT_SUSPENDED | ACCOUNT_BANNED`, le
motif (celui que l'administrateur a choisi d'exposer), la date de fin éventuelle. Les frontends affichent le
message, jamais une erreur générique.

## 9. Lecture rapide et panne

- Instantané `AccountSnapshot(userId, effectiveStatus, until, identityKyc, termsVersion)` en **cache mémoire du
  nœud, 60 s**, invalidé immédiatement sur le nœud qui change le statut.
- Les autres nœuds rattrapent au plus 60 s plus tard. Pour une sanction « immédiate partout », option Redis
  (déjà présent) avec invalidation par message : plus lourd, à ne faire que si Q3 l'exige.
- **Panne du registre** (base illisible) — *décidé, Q3 : laisser passer* — avec l'instantané périmé s'il existe,
  sinon passer et journaliser (métrique). Contraste voulu avec le registre des administrateurs qui bloque, car il
  protège des droits d'administration alors qu'ici un bannissement n'est pas un droit à protéger au prix de la
  disponibilité. **Cache local de 60 s** (Q3b) ; Redis écarté.
- Mode **observation** : `tnt.user.gate.mode = OFF | OBSERVE | ENFORCE`. `OBSERVE` compte et journalise ce qui
  aurait été refusé (métrique `tnt.user.gate.would_block`) sans rien bloquer.

## 10. Événements

Agrégat Kafka **`user`** (une rubrique par agrégat, décision D-parcours), enveloppe `TntAggregateEvent`, clé de
partition = `user_id` pour l'ordre, publication par l'outbox existante.

| Événement | Déclencheur | Consommateurs prévus |
|---|---|---|
| `user.registered` | première ligne créée | notify (bienvenue, voir ci-dessous), administration |
| `user.status.changed` | sanction ou levée (y compris expiration) | Link (nœud masqué), notify, realtime (fermeture de session côté UI), administration |
| `user.identity.verified` / `.rejected` | décision d'un agent KYC | notify, trust (ancrage possible, mis de côté) |
| `user.terms.accepted` | acceptation | audit |

- Les événements de profil existants (`ActorStatusChangedEvent`, `KycValidatedEvent`…) restent, et portent déjà
  l'identifiant de personne.
- **Bienvenue — décidé (Q6) : deux messages distincts.** (1) un message **générique et très court** à la première
  venue de la personne, une seule fois (événement `user.registered`) ; (2) le message **propre à chaque profil créé**
  (`ProfileCreationHooks`, inchangé). Le premier précède en pratique le second (la première venue a lieu à la
  première requête, la création d'un profil vient après) ; à éviter : deux messages dans la même minute, donc le
  générique ne répète pas ce que dit le message du profil.
- **Statut hors ligne (Q9)** : copie de lecture du statut et de l'identité vérifiée, **datée et informative**,
  jamais source de droit ; le serveur revalide chaque action au retour du réseau.
- **Link** : le statut du nœud d'une personne `SUSPENDED/BANNED` devient « masqué par sanction », sur le modèle de
  `hiddenByAdmin` déjà en place.

## 11. API

Utilisateur (`isAuthenticated()`, jamais d'id dans l'URL) :
- `GET /api/v1/users/me` → présence, statut effectif et motif, identité vérifiée, CGU, **liste de ses profils**
  (remplace avec avantage `GET /actors/me/profiles`, qui reste).
- `POST /api/v1/users/me/terms` {version} ; `POST /api/v1/users/me/identity-kyc` {documents} (ouvert à tout livreur,
  Q19) ; `POST /api/v1/users/me/support-message` {texte} (**exempté du blocage**, même `BANNED`, Q7).

Administration (nouvelles permissions, administrateurs seulement ; à ajouter au catalogue **et** au delta Yowyob) :
- `GET /api/v1/admin/persons?status&kyc&q` (pagination) ; `GET /api/v1/admin/persons/{userId}` (+ historique, profils).
- `POST /api/v1/admin/persons/{userId}/sanctions` {status, reason, until?} ; `DELETE …/sanctions` {reason}.
- `PUT /api/v1/admin/persons/{userId}/identity-kyc` {decision, reason?}.
- `GET/PUT /api/v1/admin/platform-options/identity` (les trois interrupteurs, la date d'effet) ;
  `GET …/identity/preview` (nombre de livreurs concernés avant activation).
- Permissions : `user:read`, `user:sanction`, `user-kyc:validate`, `platform-options:identity-manage`. Chaque action administrateur est inscrite dans le
  journal immuable de la plateforme d'administration, en plus de `tnt_user_history`.
- Contenu des écrans à ajouter à `docs/plateforme-administration/specifications.md` : liste, fiche personne,
  sanction avec motif et confirmation, file de revue KYC.

## 12. Impact par module

| Module | Changement |
|---|---|
| `tnt-auth-core` | port `ITntAccountDirectory` ; `AccountGateWebFilter` ; `accountStatus` dans le contexte ; `kernelActorId` ; `actorId()` supprimé au profit de `userId()` |
| `tnt-bootstrap` | converter de jeton (`actorId` supprimé du contexte, étape B directe, D-259) ; ordre des filtres ; règle ArchUnit ; propriétés `tnt.user.gate.*` |
| `tnt-actor-core` | agrégat, dépôt, services, contrôleurs, `EligibilityPolicy`, remplissage, travail d'expiration ; KYC d'identité ; client dans le flux KYC ; création de profil → ligne `tnt_user` ; clé étrangère `NOT VALID` |
| `tnt-roles-core` / catalogue | 3 permissions, régénération du catalogue et du delta Yowyob |
| `tnt-administration-core` | endpoints, journal des actions, **trois interrupteurs d'identité** dans `tnt_platform_options` avec aperçu et date d'effet |
| `tnt-delivery`, `tnt-dispute`, `tnt-incident`, Market, billing access policies, trust | passer sur `userId()` (étape B) ; appliquer `EligibilityPolicy` aux actions sensibles |
| `tnt-link-back-core` | `LinkCaller` sur le `sub` ; nœud masqué si sanction ; D-255 à revérifier avec `oid`/`aid` réels |
| `tnt-notify-core` | consomme `user.status.changed` (message à la personne, dans sa langue) |
| `tnt-sync-core` | indexation delta de `tnt_user` pour l'hors-ligne si on veut afficher le statut sans réseau (Q9) |
| Frontends | `GET /users/me` au démarrage ; bandeau « compte restreint/suspendu » ; page KYC d'identité unique ; messages des codes `ACCOUNT_*` ; écrans d'administration |

## 13. Sécurité, vie privée, audit

- Un utilisateur ne peut lire que sa propre ligne ; les endpoints d'administration exigent une permission
  d'administrateur de la plateforme, jamais déduite d'un claim du jeton (même règle que D-162).
- Le motif d'une sanction peut contenir des données personnelles : champ borné, jamais dans les logs applicatifs,
  jamais dans l'événement Kafka (l'événement porte un code de motif, pas le texte).
- `tnt_user_history` est en ajout seul (droits `INSERT/SELECT`, pas d'`UPDATE/DELETE`).
- **Effacement** (demande d'une personne) : le Kernel supprime l'identité ; côté Core on conserve `user_id`, les
  statuts et dates (obligation d'audit) et on **vide les champs de motif** ; à confirmer juridiquement.
- Aucune table de `tnt_user` ne contient de secret.

## 14. Décisions

**Toutes tranchées le 2026-12-24** (D-257, D-259, D-260, D-261, D-262, D-263), sauf Q13 (question à l'équipe du Kernel).

| # | Question | Réponse | Entrée |
|---|---|---|---|
| Q1 | Clé canonique `sub`, claim `actor` à part | **Oui** | D-261 |
| Q2 | Portée de la sanction | **Globale à la personne** | D-262 |
| Q3 | Panne du registre | **Laisser passer** (instantané périmé, journalisé) | D-262 |
| Q3b | Effet d'une sanction sur toutes les instances | **Jusqu'à 60 s, cache local** | D-262 |
| Q4a | Exigences pour livrer | statut ACTIVE + agrément ; **identité via interrupteur d'administration, désactivé par défaut** | D-262, D-263 |
| Q4b | Exigences pour le client | **Statut ACTIVE seulement** | D-262 |
| Q4c | Argent et relais | **Identité exigée** (interrupteurs, défaut activé) | D-262, D-263 |
| Q5 | Nom | **`tnt_user`** | D-261 |
| Q6 | Bienvenue | **Deux messages distincts** (générique court + par profil) | D-262 |
| Q7 | Contestation | **Message au support**, endpoint exempté du blocage | D-262 |
| Q8 | Fraude (`FLAGGED`) | **Sanction de personne** (`RESTRICTED`) | D-262 |
| Q9 | Statut hors ligne | **Oui, lecture seule datée** | D-262 |
| Q10 | Migration du KYC | **Non** : tout le monde à `PENDING` | D-261 |
| Q11 | CGU | **Oui**, colonnes utilisées dès le départ ; valeur de départ **« 2026-12 »**, à remplacer par le juridique (configuration, sans migration) | D-261, D-272 |
| Q12 | Étape A puis B | **B directement** | D-259 |
| Q13 | Id d'acteur Kernel lisible par compte ? | **Tranchée : pas de demande au Kernel** ; TiiBnTick enregistre l'identifiant à la connexion (section 18) | D-260, D-272 |
| Q14 | `kernel_actor_id` dès le départ | **Oui** | D-260 |
| Q15 | Livreurs existants et exigence d'identité | **Texte libre** : interrupteur global d'administration, tous les livreurs d'un coup, **désactivé par défaut** | D-263 |
| Q16 | Missions en cours d'une personne sanctionnée | **Terminer les missions en cours** (exception « immédiat » pour fraude) | D-262 |
| Q17 | Autres exigences en interrupteurs | **3 interrupteurs** : livrer (désactivé), argent (activé), relais/organisation (activé) | D-263 |
| Q18 | Mise en application | **Immédiate ou à une date d'effet**, au choix, avec aperçu du nombre de livreurs | D-263 |
| Q19 | Vérification volontaire | **Oui, avec badge « Identité vérifiée » visible des clients** | D-263 |

## 15. Plan de livraison par lots

| Lot | Contenu | Preuve attendue |
|---|---|---|
| **L0** (lecture seule) | claims d'un jeton réel d'aujourd'hui (**fait le 2026-12-24, D-258**) ; audit SQL des colonnes « acteur » ; test d'un compte en contexte d'organisation | rapport chiffré : combien de lignes sur un autre id que le `sub` |
| **L2a** | `tnt_user` + historique **avec `kernel_actor_id`**, remplissage, création à la première requête (renseigne `kernel_actor_id`), `GET /users/me`, mode `OBSERVE` | IT PostGIS (concurrence, idempotence, remplissage, unicité de `kernel_actor_id`) ; métrique `would_block` |
| **L1** | suppression de `actorId()` du contexte au profit de `userId()` (compilateur, un commit par module) + `kernelActorId()` ; correspondance des données si l'audit l'exige ; résolution de l'identité d'un tiers via `kernel_actor_id` ; Link et livraison revérifiés avec un jeton à `sub ≠ actor` | tests d'intégration avec ce jeton ; Link `/nodes/me` en réel ; identité d'un tiers lue au Kernel avec le bon id |
| **L3** | sanctions, filtre `ENFORCE`, `EligibilityPolicy`, administration, permissions et catalogue | IT bout en bout : sanction → 403 `ACCOUNT_*` → levée ; ordre des filtres sur `/platform/**` |
| **L4** | KYC d'identité (+ client), **ouvert à tous les livreurs dès le départ** (Q19), badge ; interrupteurs d'identité et aperçu côté administration (Q17-Q18) | IT du cycle complet ; file de revue ; activation avec date d'effet testée |
| **L5** | événements, consommateurs (Link, notify, realtime), frontends, hors-ligne | e2e avec le vrai Kafka de test |

Retour arrière à chaque lot : interrupteur `tnt.user.gate.mode=OFF` ; les tables s'ajoutent sans toucher aux
anciennes ; les anciens fichiers de migration ne sont jamais modifiés.

## 16. Risques

- **Sur chaque requête** : une lecture de plus. Atténué par le cache 60 s et l'insertion « si absente » seulement
  au premier passage du cache.
- **Données déjà écrites avec l'id du claim `actor`** : c'est le risque principal de L1 ; il n'existe pas de
  jugement possible avant l'audit.
- **Double vérité KYC** (identité vs agrément) : écartée par P4 et la règle de la section 8 ; aucun champ de l'un
  n'est déduit de l'autre.
- **Bannissement contourné par un autre compte Kernel** : `tnt_user` ne sait pas que deux comptes sont la même
  personne ; seule une pièce d'identité rapprochée le saurait (hors périmètre, à signaler à l'administration).
- **Rejet par un frontend** qui affiche « erreur » au lieu du motif : à traiter dans L5 avec le code `ACCOUNT_*`.

## 17. Hors périmètre

Fusion de comptes Kernel, ancrage blockchain du DID de personne (mis de côté), score de réputation global,
renommage de la colonne `actor_id`, tout ce qui touche à l'identité fournie par le Kernel.

## 18. Identifiant d'acteur Kernel géré côté TiiBnTick : mécanismes (D-272, analyse sans code)

**Directive du mainteneur (2026-12-24)** : on ne travaille qu'avec des personnes qui utilisent TiiBnTick, donc déjà connectées ; TiiBnTick garde leur identifiant Kernel et gère cela de son côté ; aucune demande au Kernel. **Audit SQL écarté** (« pas d'audit », D-272, risque accepté). `oid`/`aid` : prouvés par un faux Kernel, **non vérifiés en réel** tant qu'aucun compte en organisation n'est disponible.

### 18.1 Capture : trois points, un seul écrivain
| Point | Quand | Rôle |
|---|---|---|
| `AuthenticatedSessionPublisher.tokenIssued` | à la connexion (BFF et passerelle plateforme) | premier enregistrement, avant toute requête métier |
| `AccountGateWebFilter.touch()` | à chaque requête authentifiée | rattrape les connexions qui n'ont pas passé par le publieur (jeton déjà émis, session ancienne) ; le claim `actor` est présent dans tout jeton réel |
| `ForwardedEndUserWebFilter` (D-231) | requêtes de la passerelle plateforme au nom d'une personne | même chemin : le jeton transmis porte le même claim |

Tous appellent **un seul port**, `ITntAccountDirectory.link(userId, kernelActorId)` : `INSERT … ON CONFLICT (user_id) DO NOTHING`, puis remplissage de `kernel_actor_id` seulement s'il est nul (`UPDATE … WHERE kernel_actor_id IS NULL`). Aucune lecture avant écriture, donc aucune course entre instances.

### 18.2 Cohérence
- **Jamais d'écrasement** : si une valeur différente arrive pour le même `user_id`, on garde la première, on journalise et on compte (`tnt_user_link_conflict_total`), sans bloquer la requête.
- `kernel_actor_id` unique : si la même valeur apparaît pour deux `user_id`, l'écriture est refusée (violation d'unicité capturée) et l'incident est alerté à l'administration (corruption ou compte fusionné côté Kernel).
- Claim `actor` absent ou non UUID : la ligne est créée sans lien, avec un compteur ; la personne reste utilisable.

### 18.3 Personnes déjà connues avant la mise en service
Pas de requête vers le Kernel. Une **migration unique** crée une ligne `tnt_user` par `actor_id` présent dans les tables de profils (qui est le `sub`, fait vérifié) avec `first_seen_at` = date du plus ancien profil et `kernel_actor_id` nul. Le lien se remplit à la **prochaine connexion** de la personne (18.1). Une personne qui ne se reconnecte jamais reste sans lien, **ce que la directive accepte**.

### 18.4 Résolution d'une personne tierce
Le port `ITntAccountDirectory.kernelActorIdOf(userId)` renvoie un `Mono` vide quand le lien est inconnu. Les appelants qui interrogent le Kernel par acteur (`ActorIdentityController` de Link, `MarketIdentity`, `MarketListingApplicationService`, `MarketOrderApplicationService`, via `IKernelActorPort`) donnent un `userId` ; l'adaptateur traduit en `kernelActorId` puis appelle le Kernel. Lien inconnu → erreur typée « personne pas encore vue » (404 métier), **jamais d'appel Kernel avec un identifiant erroné** (défaut latent actuel : `actor_id` du profil = `sub` envoyé là où le Kernel attend son id d'acteur).

### 18.5 Tests à écrire avec le lot L2a/L1 (faux Kernel, jetons au format réel)
1. jeton avec `sub ≠ actor` : le lien est enregistré à la connexion et à la première requête ;
2. deux connexions simultanées : une seule ligne, lien rempli une fois ;
3. valeur d'acteur différente pour le même compte : première valeur conservée, conflit compté ;
4. même acteur pour deux comptes : refus + alerte ;
5. migration depuis des profils existants : lignes créées, liens vides, rien appelé côté Kernel ;
6. résolution d'une personne jamais connectée : erreur typée, aucun appel Kernel ;
7. `ActorIdentityController` et Market résolvent via le registre ;
8. jeton avec `oid`/`aid` (faux Kernel) : contexte d'organisation et d'agence correctement lus.
