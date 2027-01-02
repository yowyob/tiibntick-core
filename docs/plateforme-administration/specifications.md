# Spécifications de la future plateforme d'administration de TiiBnTick

> **Règle permanente (utilisateur, 2026-11-26).** Tout ce qui, dans le Core, demande l'intervention d'un administrateur
> (validation, réglage, arbitrage, surveillance, relance manuelle) est ajouté ici **automatiquement**, dans le même
> commit que le travail qui le crée. Les décisions correspondantes sont tracées dans
> [le registre des décisions](../decisions/registre-decisions.md).


> **Pour l'équipe qui construira la plateforme d'administration.** Ce document recense, dans le Core, chaque
> étape métier où une personne habilitée doit approuver, refuser, suspendre ou réactiver quelque chose. Il est
> tenu à jour par tous les chantiers (d'abord le dédoublonnage Go-Freelancer).
>
> Relevé dans le code de la branche `feat/single-system-tenant` le 2026-11-26. Les routes sont celles exposées
> par `tnt-bootstrap`.

## 1. Décision du 2026-11-26 : un nouveau livreur doit être agréé par un administrateur

**Avant :** un livreur projeté dans le cœur (`tnt_delivery_persons`) était marqué `APPROVED` automatiquement
(`DeliveryPerson`, `GofpFreelancerProjectionService`). Il pouvait donc recevoir des courses dès son inscription.

**Désormais :**
- un nouveau livreur reste `PENDING` tant qu'un administrateur ne l'a pas validé ;
- le cœur (`tnt-delivery-core`, `DeliveryPersonStatus`) fait foi pour l'agrément ;
- les livreurs déjà actifs gardent leur statut : la migration ne rétrograde personne ;
- tant qu'il est `PENDING`, le livreur ne reçoit pas de course (matching) ;
- cycle d'états : `PENDING → APPROVED`, `PENDING → REJECTED`, `APPROVED → SUSPENDED → APPROVED`, et
  `REVOKED`, qui est définitif.

**Ce que la plateforme d'administration doit offrir :**
1. une file des livreurs `PENDING`, avec les éléments à contrôler (identité/KYC, véhicule déclaré et sa capacité en kg,
   pièces, photos) ;
2. les actions approuver, refuser (avec un motif), suspendre, réactiver et révoquer ;
3. une notification au livreur à chaque décision, dans la langue de son compte (catalogue i18n `notify.*`) ;
4. un historique : qui a décidé, quand et pourquoi.

**Ce que le Mobile et le BFF doivent afficher :** un écran « compte en cours de validation » après l'inscription d'un livreur, au lieu d'un accès
direct aux courses.

**Routes actuelles :**
- côté Go-Freelancer : `PUT /api/v1/admin/tnt-go-freelancer/freelancers/{id}/validate`, `.../suspend`, `.../revoke` ;
- côté cœur : `POST /api/v1/tenants/{tenantId}/delivery-persons/{deliveryPersonId}/approve` et `.../suspend`.

Lot L3 (fait) : le refus (`reject`), la levée de suspension et la révocation existent dans le cœur (`DeliveryPerson`,
`DeliveryPersonStatus.canTransitionTo`). Les routes Go ci-dessus appliquent toutes la transition sur le livreur du cœur
(`GofpFreelancerService.updateStatus` → `DeliveryPerson.transitionTo`) : `validate` avec `approved=false` refuse,
`.../activate` lève une suspension. La projection et la création Go créent le livreur `PENDING` (plus d'agrément d'office).

> **2026-11-28 (D-181)** : agrément manuel suspendu provisoirement, comme pour les relais — le livreur est créé
> `APPROVED` tant que `tnt.gofp.freelancer.auto-approve` est vrai. Voir §6.8.

## 2. Inventaire des validations par un administrateur

Garde = contrôle d'accès vu dans le code. « ⚠ » signale une garde trop faible, à corriger avant d'exposer la route à
une plateforme d'administration.

### 2.1 Livreurs, clients et points relais (Go-Freelancer, cœur)

| Étape | Route | Garde |
|---|---|---|
| Agréer, suspendre ou révoquer un livreur Go-Freelancer | `PUT /api/v1/admin/tnt-go-freelancer/freelancers/{id}/validate`, `/suspend`, `/revoke` | `@RequirePermission(gofp-admin, manage)` |
| Fixer le prix d'un livreur | `PUT /api/v1/admin/tnt-go-freelancer/freelancers/{id}/price` | idem |
| Agréer ou suspendre un livreur (cœur) | `POST /api/v1/tenants/{tenantId}/delivery-persons/{id}/approve`, `/suspend` | à vérifier |
| Suspendre (`APPROVED` → `SUSPENDED`) ou réactiver (`SUSPENDED` → `APPROVED`) un point relais, comme un livreur (D-139) | `PUT /api/v1/admin/tnt-go-freelancer/relay-points/{id}/suspend`, `/activate` (200, aussi quand le relais a déjà ce statut ; 404 ; 409 pour tout autre statut ou si le hub du cœur refuse ; un relais `PENDING` se valide, il ne s'active pas). Le changement est fait d'abord sur l'agrément du hub du cœur, puis recopié sur le relais (D-138) | `gofp-admin:manage` |
| Révoquer définitivement un point relais Go-Freelancer, motif obligatoire (D-129, § 6.1) | `PUT /api/v1/admin/tnt-go-freelancer/relay-points/{id}/revoke`, corps `{"reason": "..."}` | `relay:revoke` (administrateur de la plateforme seulement) |
| Révoquer définitivement un hub relais du cœur, motif obligatoire (D-129, § 6.1) | `POST /api/v1/geo/tenants/{tenantId}/hubs/{hubId}/revoke`, corps `{"reason": "..."}` | `relay:revoke` (gardée pour la révocation, D-141 ; administrateur seulement) |
| Approuver, refuser (motif obligatoire), suspendre (motif facultatif), réactiver un hub relais du cœur (D-141) | `POST /api/v1/geo/tenants/{tenantId}/hubs/{hubId}/approve`, `/reject` (corps `{"reason": "..."}`), `/suspend` (corps `{"reason": "..."}` facultatif), `/reactivate` ; 200 avec `approvalStatus` et `operatingStatus` (aussi quand le hub a déjà ce statut), 400 motif de refus absent, 403 sans la permission, 404 hub inconnu, 409 transition refusée. Le relais Go-Freelancer adossé au hub recopie le changement et son opérateur est notifié | `relay:approve` (donnée à aucun rôle : administrateur de TiiBnTick seulement) |
| Suspendre ou révoquer la ligne geo-core d'un **point relais d'agence** (D-224) : elle est créée `APPROVED` avec le point, sa gestion reste dans Agency ; mêmes routes que ci-dessus | `POST /api/v1/geo/tenants/{tenantId}/hubs/{hubId}/suspend`, `/revoke` (l'identifiant du hub est le `coreHubId` du point d'agence) | `relay:approve` (suspendre) ou `relay:revoke` (révoquer) : administrateur de TiiBnTick seulement |
| Approuver ou rejeter un point relais (`PENDING` → `APPROVED` / `REJECTED` seulement, D-138) | `PATCH /api/v1/gofp/relay-point-profiles/{id}/status?status=APPROVED\|REJECTED\|SUSPENDED[&reason=…][&loginUrl=…]` (D-199 : `reason` = motif dit à l'exploitant lors d'un `REJECTED`, `loginUrl` = lien du courriel, tous deux facultatifs ; c'est la seule route d'approbation, les routes `/pending`, liste filtrée, détail et `/validate` ajoutées par la PR #32 ont été retirées comme redondantes, D-198) : passe par la même machine et par le hub du cœur (`APPROVED` sur un relais suspendu = réactivation ; `PENDING` → 409 ; `REVOKED` → 400, voir la route de révocation). 200 avec le relais, 404, 409. L'approbation crée le hub du cœur s'il manque (relais avec coordonnées GPS) puis l'approuve. Notification `notify.gofp.relay_status.*` | `gofp-admin:manage` (D-142) |
| Consulter ou fixer le tarif de stockage d'un point relais (D-196) | `GET` / `PUT /api/v1/gofp/relay-point-profiles/{id}/pricing` (table `logistics_pricing`, celle que lit le calculateur `POST /api/pricing/calculate/logistics/{id}`) : prix par jour / kg / m³, franchise, pénalité, suppléments, frais de base. Réservé au propriétaire du relais ou au personnel (403 sinon, 404 relais inconnu) ; un champ absent du PUT garde sa valeur | propriétaire du relais, `TNT_ADMIN` ou `SUPPORT_AGENT` |
| Activer, suspendre ou révoquer un client | `PUT /api/v1/admin/tnt-go-freelancer/clients/{id}/activate`, `/suspend`, `/revoke` | `gofp-admin:manage` |
| Suspendre ou reprendre un hub relais | `PATCH /api/v1/tenants/{tenantId}/hubs/{hubId}/suspend`, `/resume` | rôles `AGENCY_MANAGER`, `TNT_ADMIN` |

### 2.2 Identité et KYC

| Étape | Route | Garde |
|---|---|---|
| Valider le KYC d'un acteur | `PUT /api/v1/kyc/{actorId}/validate` | rôles `SUPPORT_AGENT`, `TNT_ADMIN` |
| Approuver ou rejeter un dossier KYC de tiers | `POST /api/v1/tnt-tp/kyc/{kycRecordId}/approve`, `/reject` | `actor:approve` |
| Approuver le KYC de base d'une organisation de freelancers | `POST /api/v1/admin/freelancer-orgs/{orgId}/kyc/basic/approve` | administration |
| KYC de base ou complet, vérification, suspension et levée de suspension d'une organisation de freelancers | `POST /api/v1/freelancer-orgs/{orgId}/kyc/basic`, `/kyc/full`, `/verify`, `/suspend`, `/unsuspend`, `/activate` | rôles `TNT_ADMIN`, `SUPPORT_AGENT` (KYC) |

Le concept d'organisation de freelancers (« 3 indépendants + un chef ») pourrait être retiré : décision attendue,
voir `agency-et-modules.md`.

### 2.3 Agences (onboarding et registre)

> Inventaire complet des routes d'administration d'Agency, de Point et de Market : **7.3 quater** (et 7.3 ter pour Market).

| Étape | Route | Garde |
|---|---|---|
| Approuver une candidature d'agence (plateforme) | `POST /api/v1/onboarding/agency/applications/{agencyRef}/approve` (+ `/kernel-identity`, `/provision`, `/assign-owner-role`) | chaîne client de plateforme (`X-Client-Id`/`X-Api-Key`) |
| Approuver ou rejeter une demande d'onboarding d'agence | `PATCH /api/v1/tenants/{tenantId}/agency-registry/admin/onboarding/requests/{agencyId}/approve`, `/reject` | ⚠ `isAuthenticated()` seulement |
| Activer ou suspendre une agence | `PATCH /api/v1/tenants/{tenantId}/agency-registry/agencies/{agencyId}/activate`, `/suspend` | ⚠ `isAuthenticated()` seulement |
| Approuver ou rejeter une demande d'intégration (intake) | `POST /api/v1/tenants/{tenantId}/agency-registry/intake-requests/{intakeId}/approve`, `/reject` | ⚠ `isAuthenticated()` seulement |
| Suspendre ou réactiver un livreur d'agence | `PATCH /api/v1/tenants/{tenantId}/agency-registry/deliverers/{delivererId}/suspend`, `/reactivate` | ⚠ `isAuthenticated()` seulement |
| Suspendre ou réactiver un membre du personnel | `PATCH /api/v1/tenants/{tenantId}/agency-registry/staff/{memberId}/suspend`, `/reactivate` | ⚠ `isAuthenticated()` seulement |

⚠ Avec `isAuthenticated()` seul, tout utilisateur connecté peut approuver ou suspendre. Il est possible qu'un contrôle
soit fait plus bas, dans le service : ce n'est pas vérifié. À corriger avant la plateforme d'administration, par une
permission explicite (`@RequirePermission`) testée.

### 2.4 Litiges, incidents, marketplace, plateforme

| Étape | Route | Garde |
|---|---|---|
| Médiation d'un litige : démarrer, trancher, escalader en arbitrage | `POST /api/v1/disputes/{disputeId}/mediation/start`, `/rule`, `/escalate` | `dispute:resolve` |
| Vérifier une preuve de litige | `PUT .../evidence/{evidenceId}/verify` | à vérifier |
| Résoudre ou escalader un incident | `POST .../incidents/{id}/resolve`, `/escalate` | à vérifier |
| Approuver, rejeter, suspendre, retirer du site ou archiver une annonce de la marketplace | `POST /api/v1/admin/market/listings/{id}/approve`, `/reject?reason=`, `/suspend?reason=`, `/unpublish?reason=` ; `DELETE /api/v1/admin/market/listings/{id}?reason=` | `TNT_ADMIN` (session de l'administrateur, **faite le 2026-12-15**, 7.3 ter). Les routes `POST /api/v1/platform/market/listings/{id}/approve…` restent pour le **client de plateforme** (BFF Market) : la chaîne `/api/v1/platform/**` ignore le jeton d'un administrateur, d'où le 500 constaté depuis la console |
| Modérer un avis sur un prestataire | `POST /api/v1/admin/market/reviews/{id}/approve`, `/reject?reason=`, `/flag?reason=` | `TNT_ADMIN` (**fait le 2026-12-15**, 7.3 ter) ; routes `/api/v1/platform/market/reviews/**` pour le client de plateforme |
| Activer ou désactiver une politique de facturation ou un modèle de politique | `PATCH .../billing-policies/{policyId}/activate`, `/deactivate` ; `POST .../templates/admin/{code}/activate` | à vérifier |
| Vérifier un point d'intérêt géographique | `POST /api/v1/geo/tenants/{tenantId}/pois/{poiId}/verify` | à vérifier |
| Faire tourner ou révoquer la clé API d'un client de plateforme | `POST /api/v1/admin/api-keys/{keyId}/rotate`, `/revoke` | `platform:clients` (`TNT_ADMIN`) |

Les validations RH (congés, notes de frais, avances, feuilles de temps, formations : `tnt-hrm-core`) relèvent du
manager de l'organisation et non de la plateforme. Elles ne sont donc pas listées ici.

## 3. Validations attendues et pas encore dans le code

| Étape | Origine | État |
|---|---|---|
| Véhicule déclaré par un livreur (type, plaque, capacité en kg obligatoire, photos) | décision du 2026-11-26 (lot L3, délégation à `tnt-resource-core`) | à prévoir : le véhicule est contrôlé avec l'agrément du livreur. Les véhicules migrés sans capacité restent en attente jusqu'à ce que le livreur la saisisse (décision H10) : la plateforme doit lister ces livreurs. |
| Prix d'un livreur différent de la grille par défaut | grille plateforme par type de véhicule appliquée (D-058, `tarifs-par-vehicule.md` §1, 8 grilles), que chaque livreur peut redéfinir champ par champ | **pas de validation dans le code** : un livreur modifie sa grille sans contrôle (seul `@Min(0)`). Décision à prendre : faut-il une validation, ou des bornes (par exemple 50 % à 300 % de la grille plateforme) ? La plateforme doit au minimum **lister les grilles qui s'écartent fortement** de la grille plateforme. |
| Grille plateforme par type de véhicule | D-058 | **paramètre plateforme** (aujourd'hui `tnt.gofp.courier.grids` dans `application.yml`, 8 clés : `velo`, `moto`, `scooter`, `tricycle`, `taxi`, `camionnette`, `camion`, `bus` ; colonnes base, /km, /kg, minimum, /m³, fragile, périssable, attente/min). À rendre modifiable par un administrateur, avec historique (§4 bis) ; un changement ne touche pas les grilles déjà enregistrées par les livreurs, seulement les nouveaux devis « prix plateforme » et la première grille d'un livreur. |
| Rétrogradation de fidélité après la migration vers les seuils du cœur | lot L3 (H3) | à suivre : aucune validation, mais un support doit pouvoir expliquer le nouveau palier |

## 4. Règles communes recommandées pour la plateforme d'administration

1. Chaque décision passe par une **permission explicite** (`@RequirePermission`), jamais par `isAuthenticated()` seul.
2. Chaque décision **notifie** la personne concernée, dans la langue de son compte.
3. Chaque refus, suspension ou révocation **porte un motif**, conservé et visible par la personne.
4. Chaque décision est **journalisée de façon immuable** : voir la règle obligatoire 4 bis ci-dessous.
5. Les états terminaux (`REVOKED`) ne sont pas réversibles depuis l'interface.

### 4 bis. Journal immuable de toutes les actions d'administrateur (OBLIGATOIRE, décision du 2026-11-26)

> Décision de l'utilisateur : « toutes les actions d'administrateurs doivent être journaliser et persister en immuable
> pour que l'on puisse retrouver qui a fait quoi et que rien ne puisse être modifié une fois journalisé. Nous sommes ici
> hors blockchain. »

**Portée.** Toute action d'administrateur, sans exception : validations, refus, suspensions, réactivations,
révocations, réglages (plateforme et organisation), arbitrages et décisions d'argent (séquestre, remboursement,
indemnisation, dette), relances manuelles (outbox, file des messages morts), gestion des accès (clés API, rôles,
permissions), suppressions et corrections de données, y compris une action **refusée** (tentative sans droit) et une
action **échouée**.

**Contenu de chaque entrée.** Qui (acteur du cœur, rôle et organisation au moment de l'action, client de plateforme
s'il y en a un), quand (horodatage serveur UTC), quoi (type d'action, ressource visée et son id, route/cas d'usage),
pourquoi (motif saisi), avant/après (valeurs modifiées), résultat (réussi, refusé, échoué et sa cause), contexte
technique (id de corrélation, adresse IP, agent utilisateur), tenant.

**Immuabilité, hors blockchain.** La preuve repose uniquement sur la base de données et le code, sans
`tnt-trust-core` ni ancrage blockchain :
- table en **ajout seul** : aucune route, aucun cas d'usage ni aucune requête ne modifie ou ne supprime une entrée ;
- protection **en base** : un déclencheur refuse tout `UPDATE`, `DELETE` et `TRUNCATE` sur la table, et le rôle
  applicatif n'a que les droits `INSERT` et `SELECT` (révocation des autres droits) ;
- **chaînage par empreinte** : chaque entrée porte l'empreinte (SHA-256) de son contenu et de l'entrée précédente ;
  une vérification planifiée recalcule la chaîne et lève une alerte si une entrée a été altérée ou retirée ;
- écriture dans la **même transaction** que l'action quand c'est possible ; sinon, l'action n'est pas considérée
  comme faite tant que l'entrée n'est pas écrite (pas d'action d'administrateur sans trace) ;
- une correction se fait par une **nouvelle entrée** qui cite l'entrée corrigée, jamais par modification ;
- aucune purge automatique ; toute politique de conservation ou d'archivage sera une décision explicite de
  l'utilisateur.

**Consultation.** La plateforme d'administration offre la recherche (par acteur, ressource, type d'action,
période, résultat) en **lecture seule**, sous une permission dédiée, et l'export ; la consultation du journal est
elle-même journalisée.

**À faire dans le Core.** Un module de fondation commun (journal d'audit administrateur), branché sur toutes les
routes d'administration existantes (inventaire des sections 2, 5 et 6) et futures. Les journaux d'audit déjà
présents (par exemple `client_audit_logs` de `tnt-platform-gateway-core`) devront être alignés sur cette règle ou
reliés à ce journal.

## 5. Chantier « cycle du colis, livraison, incidents, litiges, séquestre » (décisions du 2026-11-26)

Source : [décisions](../architecture/chantiers/decisions-evenements-colis-livraison.md),
[spécification cible](../architecture/chantiers/cible-evenements-colis-livraison.md) §5, et le
[registre](../decisions/registre-decisions.md) (QO-1 à QO-31). Les routes exactes seront fixées par les lots
d'implémentation (`evt-*`) ; cette section sera complétée à chaque fusion.

### 5.1 Seuils de livraison et de garde

| Réglage | Défaut | Qui règle |
|---|---|---|
| Nombre maximal de tentatives de remise avant retour du colis | 3 | **Administrateur de TiiBnTick** (réglage plateforme, pas par tenant) |
| Durée de garde au point relais (au-delà : retour du colis) | `storageDays` du relais, 7 jours par défaut | idem |
| Rappel au destinataire avant la fin de garde | J-1 | idem |
| Nombre de retours échoués avant stockage et signalement au support | 3 | idem |
| Alertes de retard (QO-18) : enlèvement en retard (fin de fenêtre + 15 min), livraison en retard (fin de fenêtre, à défaut délai selon l'urgence), ETA dépassée (+ 30 min), GPS perdu (10 min), arrêt prolongé (20 min) | valeurs indiquées | idem, surcharge possible par organisation Agency |
| Bornes de la durée de garde qu'un point relais indépendant peut fixer lui-même (QO-29) | 3 à 30 jours (D-130) | administrateur de TiiBnTick (minimum et maximum) |
| Délai de livraison quand l'annonce n'a pas de fenêtre horaire (alerte « livraison en retard ») | 48 h standard, 24 h express, 8 h jour même (D-132) ; une livraison programmée a toujours une fenêtre | idem, surcharge possible par organisation Agency |
| Surcharge des seuils pour une organisation TiiBnTick Agency (id d'organisation unique) | — | le **responsable de l'agence** décide qui, dans son organisation, a le droit de les régler, selon le fonctionnement de sa plateforme |

Plages de saisie acceptées (garde-fous, D-131) : tentatives 1–10, retours échoués 1–10, garde 1–60 jours, alertes 0 ou
1–1 440 minutes, délais 1–720 heures. Surcharge par une agence **libre, sans autorisation préalable de
l'administrateur** (D-133) : tous les seuils, selon la permission que délègue le responsable de l'agence ; l'administrateur
voit toutes les surcharges et peut en supprimer une.

La plateforme d'administration doit permettre : modifier ces valeurs ; voir, accorder ou retirer la surcharge d'une
agence ; afficher les valeurs effectives d'une organisation et leur source (plateforme ou organisation).

**Lot L3 (2026-11-26) — alertes branchées sur ces seuils.** La surveillance des livraisons (`DeliveryWatchService`,
toutes les 5 minutes) lit les seuils d'alerte **effectifs de l'organisation de la livraison** (plateforme, ou surcharge
de l'agence) : enlèvement en retard, livraison en retard (fin de fenêtre + grâce, à défaut création + délai de
l'urgence), ETA dépassée, GPS perdu. Une modification prend effet sous 60 s (cache invalidé par
`DeliveryThresholdsChanged`). Si l'administration ne répond pas, les valeurs par défaut de la plateforme s'appliquent
(journalisé). Seule exception : l'**arrêt prolongé** est détecté par le flux GPS temps réel avec son propre seuil ; la
valeur réglée ici n'est que reportée dans l'alerte (à brancher sur le flux temps réel).

À afficher au support : les **alertes actives** d'une livraison (`activeAlerts`) et leur historique
(`DeliveryAlertRaised` / `DeliveryAlertCleared`), filtrables par type ; elles n'ouvrent jamais d'incident (QO-25).
Réglages techniques du job (fichier de configuration, pas d'écran) : `tnt.delivery.alerts.enabled`, `.cron`,
`.batch-size`.

#### 5.1.1 Implémentation (lot `evt-l1`, module `tnt-administration-core`)

Stockage : `administration.tnt_delivery_thresholds` (une seule ligne `PLATFORM`, créée avec les valeurs ci-dessous) et
`administration.tnt_organization_delivery_thresholds` (une ligne par organisation Agency, colonne vide = valeur de la
plateforme). Chaque écriture contrôle la version (verrou optimiste) et publie `DeliveryThresholdsChanged` dans la même
transaction (outbox).

| Champ JSON | Défaut | Plage acceptée | Sens |
|---|---|---|---|
| `maxDeliveryAttempts` | 3 | 1–10 | tentatives de remise avant retour |
| `relayStorageDays` | 7 | 1–60 | garde au relais (relais d'agence et défaut d'un relais indépendant) |
| `relayStorageReminderDaysBefore` | 1 | 0–59, < garde | rappel avant fin de garde (0 = pas de rappel) |
| `maxFailedReturns` | 3 | 1–10 | retours échoués avant stockage et signalement au support (QO-8) |
| `pickupLateGraceMinutes` | 15 | 0–1440 | enlèvement en retard = fin de fenêtre + cette marge |
| `deliveryLateGraceMinutes` | 0 | 0–1440 | livraison en retard = fin de fenêtre + cette marge |
| `deliveryLateFallbackHoursStandard` / `Express` / `SameDay` | 48 / 24 / 8 | 1–720 | délai de livraison selon l'urgence quand il n'y a pas de fenêtre (`SCHEDULED` a toujours une fenêtre) |
| `etaExceededGraceMinutes` | 30 | 0–1440 | ETA dépassée |
| `gpsSignalLostMinutes` | 10 | 1–1440 | GPS perdu |
| `prolongedStopMinutes` | 20 | 1–1440 | arrêt prolongé |
| `independentRelayStorageMinDays` / `MaxDays` | 3 / 30 (D-130) | 1–60, min ≤ max, toujours renseignées | bornes QO-29 (plateforme seulement) |

Décisions du mainteneur (registre) :
- **D-130** : un relais indépendant fixe sa durée de garde entre **3 et 30 jours** par défaut ; l'administrateur
  règle ces bornes. Elles sont toujours renseignées (changeset `evt-l1-003`) ; la plage 1–60 n'est plus qu'une plage
  de saisie, jamais une valeur de bornes par défaut.
- **D-131** : les plages de saisie ci-dessus sont retenues (tentatives 1–10, retours échoués 1–10, garde 1–60 jours,
  minutes 0 ou 1 à 1440, heures 1–720).
- **D-132** : délais de livraison sans fenêtre retenus (48 h standard, 24 h express, 8 h jour même), réglables par
  l'administrateur et surchargeables par une agence.

| Route | Permission | Effet |
|---|---|---|
| `GET /api/v1/admin/settings/delivery-thresholds` | `tnt:platform:admin` (seul `TNT_ADMIN`, via `*`) | valeurs plateforme + `version` |
| `PUT /api/v1/admin/settings/delivery-thresholds` | `tnt:platform:admin` | remplace toutes les valeurs (tous les champs requis + `version` lue) ; 409 si la version a changé, 422 si une valeur sort de sa plage |
| `GET /api/v1/admin/settings/delivery-thresholds/organizations` | `tnt:platform:admin` | liste des surcharges d'agence |
| `GET /api/v1/organizations/{organizationId}/settings/delivery-thresholds` | `organization:delivery-settings:write` | surcharge de l'organisation (vide si aucune) |
| `PUT /api/v1/organizations/{organizationId}/settings/delivery-thresholds` | `organization:delivery-settings:write` | crée (sans `version`) ou remplace (avec la `version` lue) la surcharge ; champ absent = valeur plateforme ; 422 `ORGANIZATION_NOT_AGENCY` si l'organisation n'est pas une Agency |
| `DELETE /api/v1/organizations/{organizationId}/settings/delivery-thresholds` | `organization:delivery-settings:write` | retire la surcharge (204, 404 si aucune) |
| `GET /api/v1/organizations/{organizationId}/settings/delivery-thresholds/effective` | `organization:delivery-settings:read` | valeurs effectives, chacune avec sa source `PLATFORM` / `ORGANIZATION` |

Routes d'organisation : l'appelant doit appartenir à l'organisation du chemin, sauf l'administrateur de TiiBnTick
(`tnt:platform:admin`) qui agit sur toutes. Par défaut `AGENCY_MANAGER` et `ORG_ADMIN` ont `write` ; `BRANCH_MANAGER`,
`PERMANENT_DELIVERER`, `RELAY_OPERATOR` et `AGENCY_HUB_OPERATOR` ont `read`. Les deux permissions sont assignables :
le responsable de l'agence les donne à qui il veut via les rôles de son organisation.

Codes d'erreur : `DELIVERY_THRESHOLDS_INVALID` (422, liste `violations`), `DELIVERY_THRESHOLDS_EMPTY_OVERRIDE` (422),
`ORGANIZATION_NOT_AGENCY` (422), `DELIVERY_THRESHOLDS_VERSION_CONFLICT` (409), `RELAY_STORAGE_DAYS_OUT_OF_BOUNDS`
(422, contrôle offert au module relais).

Événement `DeliveryThresholdsChanged` sur `tnt.administration.events` (module `administration`, clé = tenant de
l'auteur) : `scope` (`PLATFORM`/`ORGANIZATION`), `change` (`UPDATED`/`DELETED`), `organizationId`, `version`,
`updatedBy`, `updatedAt`, `thresholds`, `previousThresholds` et, pour la plateforme, les bornes relais.

Échéance de garde (QO-30) : `ResolveDeliveryThresholdsUseCase.relayStorageDeadline` = dépôt + min(jours demandés par
le client, durée du relais), rappel J-`relayStorageReminderDaysBefore`. L'ordonnanceur de garde est livré par le lot L2.

Surcharge par une agence (**D-133**) : libre, sans autorisation de l'administrateur. Toute organisation Agency peut
surcharger tous les seuils, selon la permission que son responsable délègue ; l'administrateur voit les surcharges
(`GET .../organizations`, valeurs effectives) et peut en supprimer une. Pas d'interrupteur « cette agence a le droit
de surcharger ».

### 5.2 Argent (séquestre et espèces Kernel)

1. **Livreur trop débiteur en espèces** : consulter les reversements en attente d'un livreur (encaissements Kernel
   non reversés) et **décider** de le suspendre. Aucun blocage automatique : c'est une décision de l'administrateur,
   avec un seuil d'alerte qu'il règle.
2. **Dette d'un livreur responsable d'un retour** (QO-22) : le retour est payé par le fonds d'indemnisation, puis la
   dette du livreur est suivie comme un impayé d'espèces ; même seuil et même décision de suspension.
3. **Fonds d'indemnisation** : suivre son solde, les litiges bloqués faute de fonds (`PENDING_COMPENSATION`) et le
   réapprovisionner.
4. **Recouvrement d'une indemnité auprès du responsable** (QO-26) : l'indemnité payée par le fonds devient une dette
   du responsable (livreur, relais ou agence), suivie et recouvrée par reversement depuis son wallet ; l'administrateur
   voit ces dettes et décide d'une suspension.

5. **Séquestres sans issue automatique** (lot L5) : journal `ESCROW_OUTCOME_UNDECIDED` quand la faute d'un relais ou
   d'une agence (non tranchée) ou une partie absente empêche de choisir entre libération et remboursement ; le
   support décide (libérer ou rembourser) depuis la liste des séquestres `HELD`/`FROZEN` d'une livraison close.
6. **Sélection payée non annulée** : journal `SELECTION_PAYMENT_NOT_UNDONE` — l'élection a échoué mais le
   remboursement du séquestre (ou l'annulation de l'encaissement) aussi ; à rembourser à la main.
7. **Mouvements non enregistrés** : `PAYMENT_UNRECORDED` (séquestre libéré, règlement non écrit),
   `CASH_SETTLEMENT_UNRECORDED`, `CASH_COMMISSION_UNRECORDED` ; rapprochement manuel avec le Kernel.
8. **Reversements espèces en attente par livreur** (miroir `billing.wallet_cash_collections`, statut `COLLECTED`) :
   écran de suivi, base de la décision de suspension (point 1).
9. **Wallet plateforme** : réglage `tnt.payments.platform-wallet-id` (wallet Kernel qui reçoit la part PLATFORM) ;
   non réglé → tout paiement de livraison répond 503 `PLATFORM_WALLET_NOT_CONFIGURED`. À exposer comme réglage
   plateforme de l'administrateur.
10. **Avoir sur remboursement** : la facture est émise au blocage du séquestre ; un séquestre remboursé demande un
    avoir, émis à la main pour le moment.
11. **Dettes envers le fonds** (lot L5 partie 3, QO-22, QO-26 ; registre `billing.wallet_debts`) — API livrée
    (permission `wallet:admin`), écrans à construire :
    - liste `GET /api/v1/billing/debts?status=&limit=` (statuts `PENDING`, `OPEN`, `REPAID`, `CANCELLED`) ;
    - **désigner le débiteur** d'une dette de relais ou d'agence (créée sans débiteur) :
      `POST /api/v1/billing/debts/{id}/assign {debtorId}` (organisation débitrice), qui ouvre le recouvrement ;
    - **relancer le recouvrement** quand il n'a pas pu s'ouvrir (journal `DEBT_RECOVERY_NOT_OPENED`, débiteur sans
      wallet, Kernel indisponible) : `POST /api/v1/billing/debts/{id}/recovery` ;
    - **abandonner** une dette (insolvabilité, geste commercial) : `POST /api/v1/billing/debts/{id}/write-off {note}`,
      qui annule l'encaissement Kernel ; la note est gardée (`WRITTEN_OFF: …`) ;
    - décider d'une **suspension** du débiteur (points 1, 2 et 4) : aucune suspension ni retenue automatique.
12. **Retour payé par le fonds non versé** : journal `RETURN_FUND_PAYMENT_FAILED` (fonds insuffisant, livreur du
    retour sans wallet) — le livreur du retour n'est pas payé et la dette du livreur fautif reste `PENDING` ; à payer
    à la main. Journal `RETURN_DEBT_UNRECORDED` : le fonds paiera mais la dette du livreur fautif n'a pas été écrite ;
    à créer à la main.
13. **Retour élu sans sélection payée** (attribution historique) d'un retour à la charge de la plateforme ou du
    livreur : aucune intention `FUND`, donc aucun paiement automatique ; à régler par l'administrateur.
14. **Livreur remplacé en cours de route** (QO-11 / D-153, 2026-11-27) : à la libération du séquestre, le fonds paie
    chaque remplaçant au prorata de la distance et le livreur d'origine doit la même somme (dette `COURIER_REPLACEMENT`,
    référence `REPLACEMENT:<livraison>:<rang>`, visible dans la liste des dettes du point 11). À traiter à la main :
    - journal `REPLACEMENT_PRORATA_UNDECIDED` (raison `DISTANCE_UNKNOWN` : point de remise ou adresse sans
      coordonnées ; `LEGS_NOT_CHAINED`, `PAYEE_NOT_FIRST_COURIER`, `NO_DISTANCE`) : aucun paiement automatique,
      l'administrateur fixe la part de chaque livreur (étapes dans `billing.wallet_courier_legs`) et la paie ;
    - journal `REPLACEMENT_FUND_PAYMENT_FAILED` (fonds insuffisant, remplaçant sans wallet, refus du Kernel) : le
      remplaçant n'est pas payé et aucune dette n'est ouverte ; à payer à la main ;
    - une livraison payée en espèces (intention `CASH`) avec remplacement n'a aucun partage automatique : le livreur
      qui encaisse reverse ; partage à régler par l'administrateur.

#### 5.2.1 Garantie de retour d'un colis livré au relais (décisions D-147, D-151, 2026-11-26)

- À surveiller : garanties de retour gelées (montant = somme de la livraison au relais, avec ses parts), dégelées au
  retrait, débitées à la fin de la garde ; échecs de gel ou de débit (solde insuffisant).
- **Cas non traités pour le moment** (expéditeur ne payant pas par wallet : espèces, organisation…) : liste à afficher
  à l'administrateur, qui décide au cas par cas ; chaque décision est journalisée (règle 4 bis).
- Le relais n'est jamais payeur d'un retour.
- **Livré (lot L5 partie 3, D-152, 2026-11-27)** : la garantie est un second séquestre Kernel (`RETURN_GUARANTEE`,
  au profit du fonds) confirmé par un second code à la sélection. Une livraison élue sans ce code (élection sans le
  client, paiement après coup) est `NOT_HANDLED` avec la raison `GUARANTEE_NOT_CONFIRMED`, listée ici. Une garantie
  capturée finance le retour par le fonds. Remboursement manuel d'une garantie restée `HELD` : journal
  `SELECTION_PAYMENT_NOT_UNDONE` quand l'annulation d'une sélection n'a pas pu la rembourser.

### 5.3 Incidents (traitement par un gestionnaire)

1. Seul le livreur déclare un incident. Les détections automatiques (retard, perte GPS, arrêt prolongé, types
   `SYSTEM_*`/`AUTOMATION_*`) arrivent au support sous forme d'**alertes**, jamais d'incident (QO-25).
2. Le gestionnaire trie l'incident, organise le remplacement (matching automatique, ou choix de l'agence pour ses
   livreurs), propose une résolution que le livreur confirme ou conteste (`PENDING_CONFIRMATION`, QO-14), escalade.
3. Livraison en échec définitif après un incident sans issue (QO-5) : le gestionnaire peut remplacer le choix par
   défaut (retour si le colis a été enlevé, sinon nouvelle annonce) par une nouvelle livraison ou un retour.
4. Colis dont 3 retours ont échoué (QO-8) : stocké au relais ou par la plateforme, signalé au support, qui décide
   (destruction, don, déclaration de perte).

#### 5.3.1 Lot L3 `evt-incidents` — ce qui demande un administrateur (2026-11-26)

| Besoin | Détail | État |
|---|---|---|
| **File du support TiiBnTick** | un incident bloquant d'une livraison **sans agence** dont l'auto-résolution échoue (aucun remplaçant, aucun relais à portée, reroutage impossible) passe `PENDING_AGENCY_ASSIGNMENT` sans destinataire : la plateforme d'administration doit lister ces incidents (filtre `status = PENDING_AGENCY_ASSIGNMENT`, `agencyId` vide), permettre la prise en charge par un agent support (`agency/handle`, enregistre `IncidentHandlerAssigned`), la désignation d'un remplaçant (`handover/assign-driver`), la proposition puis la résolution | API existante ; écran à faire |
| Résolution d'un incident bloquant | le gestionnaire choisit l'issue de la livraison (`RESUMED`, `FAILED`, `DISPUTE`) et la partie responsable ; `FAILED` met la livraison en échec et le colis en retour ; le paiement est dégelé sauf `DISPUTE` | API existante |
| Lister la file du support | `GET /api/v1/incidents?tenantId=…&status=PENDING_AGENCY_ASSIGNMENT` (sans `agencyId`) : avec le droit `incident:manage`, renvoie tous les incidents du tenant dans ce statut (avant : seulement ceux signalés par l'appelant, la file était donc invisible pour un administrateur) ; `tenantId` est obligatoire et doit être celui de la session | implémenté (`IncidentQueryService.listByAgency`, tests `IncidentQueryServiceTest`) ; consommé par les cartes « Incidents » de la console d'administration |
| Incident `TRANSFERRING_TO_HUB` | aucun signal « colis déposé au relais » ne termine l'incident : le support le résout à la main après le dépôt | à brancher (réception du dépôt par l'inventaire) |
| Contestations | un livreur qui conteste la résolution proposée renvoie l'incident en `AGENCY_HANDLING` : à afficher en priorité au gestionnaire | API existante |
| Délai de confirmation automatique d'une résolution (QO-14) | 24 h (`tnt.incident.lifecycle.confirmation-delay`) | propriété de l'application ; à rendre réglable par l'administrateur |
| Délai de passation entre livreurs | 2 h (`tnt.incident.lifecycle.handover-timeout`) : au-delà, la passation est abandonnée et un autre remplaçant est cherché | idem |
| Distance maximale d'un relais pour le transfert (QO-13) | 5 km (`tnt.incident.lifecycle.hub-transfer-max-km`) | idem |
| Surcharge de ces trois délais par une agence | non prévue | à décider |
| Types d'incident déclarables par un livreur (QO-12) | liste servie par `GET /api/v1/incidents/declarable-types` ; types bloquants (QO-2) fixés dans `IncidentBlockingPolicy` | dans le code ; écran de consultation à prévoir, modification = décision |
| Surveillance | incidents bloqués dans un état d'attente (`PENDING_AGENCY_ASSIGNMENT`, `AWAITING_HANDOVER`, `PENDING_CONFIRMATION`) au-delà des délais ; enregistrements de `tnt.incident.events` en DLQ | à faire |

### 5.4 Litiges

- Ouverts par l'expéditeur, le destinataire, le livreur, le point relais ou le support (au nom d'un client).
- Médiation, arbitrage et issue décidés par un gestionnaire habilité ; l'issue fait évoluer automatiquement le colis
  (état d'avant, `LOST`, `DAMAGED`, nouvelle livraison, retour) et l'argent (remboursement ou libération du séquestre,
  indemnisation depuis le fonds) selon la partie responsable (QO-23, QO-24).

#### 5.4.1 Lot L4 `evt-litiges` — ce qui demande un administrateur (2026-11-26)

| Besoin | Détail | État |
|---|---|---|
| **Indemnités en attente** | un litige jugé avec indemnisation (LT7) dont le paiement par le fonds a échoué reste `PENDING_COMPENSATION` (colis toujours `UNDER_DISPUTE`) : liste à afficher, avec le motif (503 `COMPENSATION_UNAVAILABLE`, 409 `COMPENSATION_FUND_INSUFFICIENT`) et un bouton « relancer le paiement » (`POST /api/v1/disputes/{id}/compensation/pay`, `dispute:resolve`) | API existante ; le fonds Kernel est branché au lot L5 (d'ici là, toujours 503) |
| Paiement constaté hors plateforme | enregistrer une référence de paiement versé autrement (`POST /api/v1/disputes/{id}/compensation`, `paymentReference`) : LT9 et issue du colis | API existante ; à réserver à l'administrateur et à tracer |
| Clôture administrative (LT12) | doublon, litige abusif, demande hors champ : type `ADMINISTRATIVE_CLOSURE` et **motif obligatoire** ; refusée en `PENDING_COMPENSATION` ; le colis revient à son état d'avant | API existante |
| Partie responsable | le juge choisit `responsibleParty` (`SENDER`, `RECIPIENT`, `COURIER`, `PLATFORM`, `RELAY`, `AGENCY`, `NONE`) avec l'issue ; elle dira qui paie le retour ou la nouvelle livraison (QO-23, lot L5) | API existante |
| Délai de dépôt d'un litige | option `disputeFilingWindowDays` (7 jours par défaut) : après la clôture du colis, au-delà, l'ouverture est refusée (409) ; réglage du tenant, à défaut du tenant système | option existante ; écran à prévoir |
| Ouverture au nom d'un destinataire | le destinataire n'est pas encore identifié comme acteur sur le colis : le support ouvre le litige pour lui (`SYSTEM` ou gestionnaire) | contournement documenté |
| Fonds d'indemnisation (lot L5) | solde du fonds Kernel (`GET /api/payments/compensation-fund`) à afficher, avec l'historique des indemnités versées (miroir `billing.wallet_compensations` : litige, bénéficiaire, montant, référence Kernel) ; alerte quand un paiement est refusé faute de solde | à faire (lecture des données existantes) |
| Indemnité non enregistrée | marqueur `COMPENSATION_UNRECORDED` : le Kernel a payé mais le miroir n'a pas pu être écrit ; à rapprocher à la main | journal applicatif ; écran à prévoir |
| Bénéficiaire sans wallet | 409 `BENEFICIARY_WALLET_MISSING` : le bénéficiaire doit ouvrir son wallet (connexion à l'application) avant la relance | message au support |
| Surveillance | litiges `PENDING_COMPENSATION` anciens ; litiges expirés automatiquement (LT11) ; enregistrements de `tnt.dispute.events` en DLQ ; consommateur de litiges en échec (les erreurs ne sont plus avalées : relances puis DLQ) | à faire |

### 5.5 Exploitation Kafka

- Consulter la file des messages morts (outbox `DEAD` et file commune des consommateurs) et relancer un message après
  correction.
- Gérer les accès en lecture seule (ACL) des plateformes externes au cluster Kafka partagé.

**Lot L0 `evt-socle-evenements` (socle des événements, 2026-11-26) — ce qui existe dans le Core :**

| Besoin d'administration | Où, dans le Core | État |
|---|---|---|
| **Surveiller** les messages des consommateurs en échec définitif | topic Kafka **`tnt.dlq`** : un enregistrement dont le listener échoue encore après `tnt.kafka.retry.max-attempts` tentatives (4 par défaut, attente 1 s puis ×2) y est publié avec sa clé, sa valeur, ses en-têtes d'origine et les en-têtes `kafka_dlt-original-topic`, `-partition`, `-offset`, `-original-consumer-group`, `-exception-fqcn`, `-exception-message`, `-exception-stacktrace` ; log `ERROR KAFKA_RECORD_DEAD_LETTERED` ; compteur Micrometer `yow.event.consumer.dead_lettered.total{topic,group}` (Prometheus `yow_event_consumer_dead_lettered_total`) | en place (L0) |
| **Relancer** un message de `tnt.dlq` après correction | aucune route d'API à ce jour ; à construire. Effet attendu : republier l'enregistrement sur son topic d'origine (`kafka_dlt-original-topic`) avec l'en-tête `X-Yow-Replay: true` (seul cas où le filtre anti-doublon `event_bus.processed_events` laisse repasser un événement déjà traité). Procédure manuelle décrite par le guide Kafka (lot L9) ; permission à définir (réservée à `TNT_ADMIN`/support technique) | **à construire** |
| Surveiller / relancer les enveloppes **outbox** `DEAD` (côté producteur) | table `event_bus.dead_letter_entries`, log `OUTBOX_ENVELOPE_DEAD`, compteur `yow_event_outbox_dead_total` ; cas d'usage `ProcessDeadLetterUseCase` / `ReplayEventUseCase` (yow-event-kernel) sans route exposée (`kafka-async-wiring.md` §8.2) | cas d'usage en place, **route à construire** |
| Réglages techniques (non métier) | propriétés de déploiement, pas des réglages d'administration : `tnt.kafka.retry.max-attempts`, `tnt.kafka.listener.timeout` (30 s), `tnt.kafka.aggregate-retention-ms` (30 jours), `tnt.kafka.masking.coordinate-decimals` (2, décision QO-17 ; refusé hors 1–3) | en place (L0) |

**Lot L7 `evt-consommateurs-bloquants` (2026-11-26) — nouveaux messages pouvant arriver dans `tnt.dlq` :** ces
consommateurs perdaient silencieusement leurs échecs ; ils les envoient désormais en file morte après 4 tentatives. À
surveiller et relancer depuis la plateforme d'administration (relance = action journalisée, règle 4 bis) :

| Groupe (`kafka_dlt-original-consumer-group`) | Topic d'origine | Effet non appliqué |
|---|---|---|
| `tnt-agency-erp-billing-consumer` | `tnt.billing.wallet.payment.confirmed` | commission d'agence non marquée payée |
| `tnt-agency-erp-actor-consumer` | `tnt.actor.kyc.validated` | livreur d'agence non réactivé après KYC |
| `tnt-market-group` | `tnt.billing.wallet.payment.confirmed`, `tnt.delivery.mission.status_changed` | commande Market non confirmée / non avancée |
| `tnt-actor-freelancer-org-consumer` | `tnt.freelancer_org.*` | rattachement livreur ↔ organisation freelance non appliqué |
| `tnt-delivery-vehicle-consumer` | `tnt.vehicle.assigned_to_mission` | véhicule non enregistré sur la livraison |
| `tnt-notify-core` | `tnt.admin.freelancer_org.*`, `tnt.delivery.freelancer_org.assigned`, `tnt.billing.template.applied` | notification non envoyée (la relance repasse par le moteur, qui dédoublonne) |
| `tnt-go-freelancer-core-subscription-group` | `gofp.subscription.attempts` | inscription d'un livreur à une annonce non enregistrée |

~~Le planificateur Agency d'expiration des colis en garde (`HubParcelExpiryJob`) attend désormais la fin de son
traitement dans sa fenêtre de verrou.~~ Lot L8 : ce planificateur est **supprimé**. Un colis en garde d'agence passe
`EXPIRED` à la réception de l'événement de colis « non retiré à l'échéance commune » (`tnt.parcel.events`,
`AT_RELAY_HUB → RETURN_REQUESTED`, `returnCause = NOT_COLLECTED_AT_RELAY`, groupe
`tnt-agency-erp-inventory-consumer`) ; un échec arrive dans `tnt.dlq` (à relancer comme les autres). L'échéance se règle
au §5.1 (durée de garde commune), plus dans les propriétés Agency. L'endpoint manuel
`POST /api/v1/tenants/{tenantId}/agency-registry/hubs/expired/process` reste disponible pour un rattrapage.

**Lot L8 `evt-branchement-total` (2026-11-27) — ce qui demande un administrateur :**

| Besoin | Où | État |
|---|---|---|
| **Supprimer les anciens topics** d'un cluster existant (Spring Kafka ne supprime rien au démarrage) : les 42 topics migrés vers les topics d'agrégat (`tnt.delivery.mission.*`, `tnt.delivery.package.*`, `tnt.delivery.hub-deposit.*`, `tnt.delivery.announcement.*`, `gofp.announcement.published`, `tnt.delivery.freelancer_org.assigned`, `tnt.incident.*` sauf `tnt.incident.events`, `tnt.dispute.*` sauf `tnt.dispute.events`, `tnt.inventory.hub.package.*`, `tnt.sync.entity-changed.dlq`) et les 22 topics sans producteur ni consommateur (liste : journal technique du chantier, lot L8). Vérifier d'abord qu'aucune plateforme externe ne les lit encore (§3.7 « lecture externe ») et que leurs consommateurs internes sont à l'offset de fin | `kafka-topics --delete --topic <nom>` par l'exploitation ; liste de référence = `TntTopics` (101 noms) : tout topic `tnt.*` absent de cette liste et des `tnt.trust.*` est un ancien topic | procédure manuelle ; écran « topics orphelins » à construire |
| **Ancienne file morte sync** `tnt.sync.entity-changed.dlq` : la vider (relancer ce qui doit l'être) avant de la supprimer ; les nouveaux échecs sync arrivent dans `tnt.dlq` | cluster Kafka | procédure manuelle |
| **Schéma Market** : les changesets `008-align-*` (label `market-schema-008`) ajoutent 82 colonnes et 5 colonnes de version absentes ; une base existante reprend `delivery_mission_id` → `mission_id` et `transaction_id` → `transaction_ref`. Les anciennes colonnes restent : leur suppression demande une décision (changeset destructif) | Liquibase, `tnt-market-back-core` | migration automatique ; suppression des anciennes colonnes **à décider** |
| **Gabarits de notification renommés** (changeset `i18n-006`) : `notify.freelancer_org.delivery_assigned`, `notify.sub_deliverer.delivery_assigned`, `notify.gofp.delivery.at_relay_hub` remplacent les clés `…mission_assigned` / `…at_relay_point` ; une modification d'administrateur de l'ancienne clé est reportée automatiquement. L'écran d'édition des gabarits doit montrer les nouvelles clés | catalogue `i18n.message` | migration automatique |

Exploitation : sur un cluster où `tnt.delivery.events` existait déjà, sa rétention n'est **pas** modifiée par le
démarrage (Spring Kafka ne change pas la configuration d'un topic existant) ; l'appliquer une fois
(`kafka-configs --alter --entity-type topics --entity-name tnt.delivery.events --add-config retention.ms=2592000000`).

#### 5.5.1 Lot L2 `evt-etats-colis-livraison` — ce qui demande un administrateur (2026-11-26)

| Besoin | Où, dans le Core | État |
|---|---|---|
| **Mise à jour d'une base** qui contient encore des livraisons `TIMED_OUT` ou `SLA_BREACHED` | le changeset `evt-l2-005` arrête la migration (précondition HALT) : un exploitant doit d'abord décider de l'état de ces lignes (aucune règle automatique, ces états n'existent plus) | procédure manuelle |
| **Colis qui avaient plusieurs codes de suivi** (anciennes livraisons) | journal `WARN` « D-136: N parcel(s) carried several distinct delivery codes » au démarrage ; ces colis reçoivent un code neuf, les anciens restent valables | surveillance (journal) ; écran à construire |
| **Retours bloqués après la limite de retours échoués** (QO-8) | journal `WARN` « reached N failed returns … support to be notified » ; le colis reste `RETURN_REQUESTED` en stockage, aucun brouillon n'est ouvert | **file du support à construire** (décision : destruction, don, déclaration de perte, §5.3 point 4) |
| **Garantie de retour non traitée ou en échec** (D-147, D-151, §5.2.1) : livraisons vers un relais dont `return_guarantee_status` vaut `NOT_HANDLED` ou `FAILED`, avec la raison (`SENDER_NOT_PAYING_BY_WALLET`, `PAYMENT_METHOD_UNKNOWN`, `NO_GUARANTEE_HELD`, `WALLET_GUARANTEE_NOT_CONNECTED`, `WALLET_OPERATION_FAILED`) ; l'administrateur décide au cas par cas | `tnt_deliveries.return_guarantee_status` / `return_guarantee_reason` (index partiel), log `RETURN_GUARANTEE_NOT_HANDLED` | liste et décision **à construire** ; appel wallet réel livré au lot L5 partie 3 (raison supplémentaire `GUARANTEE_NOT_CONFIRMED`) |
| **Brouillons de retour** (annonces `kind = RETURN`, statut `DRAFT`, toujours au nom de l'expéditeur, D-147) jamais publiés par leur payeur ; brouillons sans destinataire (livraison sans annonce, contact de l'expéditeur inconnu) | `tnt_delivery_announcements` (`kind`, `creator_role`) | liste et relance du payeur **à construire** |
| **Garde au relais** : rappels envoyés, livraisons échouées pour colis non retiré (D12, `NOT_COLLECTED_AT_RELAY`) | ordonnanceur `RelayStorageScheduler` (toutes les heures, `tnt.delivery.relay-storage.cron`, verrou ShedLock `delivery-relay-storage`) ; événements `DeliveryAlertRaised` (`RELAY_STORAGE_EXPIRING`) et `DeliveryFailed` | automatique ; tableau de suivi à construire |
| **Colis d'un relais révoqué** (D-129) | liste des livraisons en garde : `DeliveryRepository.findAtRelayHub(hubId)` ; la décision retour ou transfert appartient au lot de révocation | point d'accroche en place |
| Durée de garde d'un **relais indépendant** (GOFP `storageDays`) | refusée hors bornes (422 `RELAY_STORAGE_DAYS_OUT_OF_BOUNDS`, D-130) ; les bornes sont réglées au §5.1 | en place |
| Réglage technique | `tnt.delivery.tracking.public-rate-limit-per-minute` (30, suivi public par IP, D-137), `tnt.delivery.tracking-code-backfill.enabled` | propriétés de déploiement |

**À journaliser** (journal immuable §4 bis, le module n'existe pas encore) : la décision prise sur les lignes
`TIMED_OUT`/`SLA_BREACHED` avant migration ; l'issue d'un litige appliquée au colis (`ParcelDisputeUseCase.applyDisputeOutcome` :
retour, nouvelle livraison, perte, avarie, état d'avant — acteur, motif, montant) ; la décision du support sur un colis
bloqué après la limite de retours ; la publication ou l'abandon d'un brouillon de retour par le support au nom du
payeur ; toute modification de la durée de garde d'un relais par un administrateur ; toute décision de l'administrateur
sur une garantie de retour non traitée ou en échec (montant, payeur, motif).

### 5.6 Comptabilité tenue dans le Kernel (lot L6, 2026-11-27)

1. **Réglage du livre plateforme** : `tnt.accounting.kernel.platform-organization-id`
   (`TNT_ACCOUNTING_PLATFORM_ORGANIZATION_ID`), l'organisation Kernel qui porte les comptes de la plateforme. Non
   réglé → commissions, indemnités et retours payés par le fonds restent `FAILED`
   (`PLATFORM_ORGANIZATION_NOT_CONFIGURED`). À exposer comme réglage plateforme.
2. **Faits non écrits** : `GET /api/v1/accounting/kernel-entries?status=FAILED` (permission `accounting:admin`) —
   raisons `PLATFORM_ORGANIZATION_NOT_CONFIGURED`, `KERNEL_REFUSED: <code>`, `KERNEL_UNAVAILABLE: …` ; journal
   `ACCOUNTING_NOT_BOOKED`. **Rejouer** après correction : `POST /api/v1/accounting/kernel-entries/{id}/retry` (une
   écriture déjà créée dans le Kernel est retrouvée par sa référence, jamais dupliquée). Écran à construire.
3. **Faits ignorés** (`SKIPPED`) : commission encore `DUE`, facture sans organisation émettrice
   (`NO_ISSUER_ORGANIZATION`), montant nul ; consultables par le même endpoint, pour contrôle.
4. **Plan de comptes** (QO-20) : 4671, 4672, 706, 6788, 411 créés à la demande dans chaque livre ; correspondances
   dans `accounting.kernel_account_links` / `kernel_journal_links`.
5. **Journal local** (QO-21) : en lecture seule ; sa **suppression** demande l'accord explicite du mainteneur
   (changeset destructif), à proposer depuis la plateforme d'administration une fois la reprise validée.

## 6. Points relevés lors de l'intégration des lots Go-Freelancer (2026-11-26)

- Points relais : ajout du statut `REVOKED` (décision D-129) — l'administrateur peut révoquer définitivement un relais,
  avec un motif et une notification ; les colis en garde sont retournés ou transférés. Action non réversible depuis
  l'interface. Implémenté, voir § 6.1.
- Adresses migrées : conversion vers l'acteur du cœur décidée (D-128), faite par le changeset
  `gdd-l4-417-legacy-owners-to-actor-ids`. **Adresses orphelines : supprimées (décision D-134)** par le changeset
  `gdd-l4-420-delete-orphan-address-links` (liens sans correspondance sûre vers un acteur, ambigus ou qui auraient
  doublé un lien de l'acteur ; nombre supprimé en `NOTICE`). Aucun outil de rattachement n'est à prévoir pour les
  adresses.
- Dépôts relais hérités orphelins (`tnt_hub_package_entries` venues de `relay_deposits` dont le propriétaire ou le
  retireur est resté un ancien id) : **gardés**, comptés en `NOTICE` par `gdd-l4-420`. L'administrateur doit pouvoir
  **les lister et les rattacher à la main à un acteur** (outil à prévoir, aucune route aujourd'hui).
- `PUT /api/v1/admin/tnt-go-freelancer/relay-points/{id}/suspend` et `/activate` sont branchés sur le service
  (statut local, profil d'opérateur relais du cœur, notification) ; ils répondaient 200 sans effet jusqu'ici.
- `scripts/e2e/e2e-freelancer-courier.sh` inclut désormais l'étape d'agrément par un administrateur
  (`PATCH /api/v1/gofp/freelancer-profiles/{id}/status?status=APPROVED`, `gofp-admin:manage`).

### 6.1 Révocation d'un point relais (D-129)

Mise en œuvre de l'agrément (D-138 à D-140) dans le cœur : `HubApprovalStatus`, `IManageHubApprovalUseCase`
(approuver, rejeter, suspendre, réactiver ; redemander l'état courant ne fait rien), `ICheckHubAcceptsDepositsUseCase`
(garde de dépôt de l'inventaire). Routes du cœur (D-141) : voir § 2.1, permission `relay:approve` ; la révocation
garde `relay:revoke`. Les routes Go-Freelancer délèguent au cœur ; un changement fait par une route du cœur est
recopié sur le relais Go par `GofpRelayApprovalApplier` (écouteur `IRelayHubApprovalListener`, une seule
notification). Un hub neuf naît `PENDING`. Agrément initial des hubs existants (`gdd-l4-421`, `gdd-l4-422`) : statut du
relais Go qui s'appuie sur le hub ; sinon `APPROVED` (hubs non liés à un relais Go, qui fonctionnaient sans agrément) ;
`REVOKED` pour les hubs déjà révoqués (`gdd-l4-418`, état d'exploitation passé à `PERMANENTLY_CLOSED`) ; cas
ambigus (relais aux statuts différents ou inconnus) comptés dans les journaux de migration et laissés `APPROVED`.
Effet D-140 : un hub non `APPROVED` n'apparaît plus dans les recherches de hubs proches et refuse tout nouveau dépôt
dans l'inventaire (409). Destination d'un besoin Go (D-144), vérifiée dans le registre des hubs du cœur à la création
du besoin : inconnue (ou relais Go sans hub dans le cœur) → 404 ; hub non agréé ou fermé, relais Go non agréé ou mis
en pause (D-145) → 409 ; un hub plein (état `FULL` ou plus aucune place libre) → 409 aussi (D-146), le dépôt
restant vérifié à l'arrivée du colis. Les listes de relais suggérés (`/active-approved`, `/available`) ne gardent
que les relais dont le hub du cœur est agréé, `ACTIVE` et a au moins une place libre. Hubs d'Agency : hors de ce registre, non concernés (D-143) ;
les retraits restent possibles. Le retour des colis en fin de garde n'est pas branché ici (lot L2 des événements :
point d'accroche `FindOverduePackagesUseCase.findOverduePackages`).


| Élément | Contenu |
|---|---|
| Où vit le statut | Cœur, module géo : statut d'agrément `relay_hubs.approval_status` (`PENDING`, `APPROVED`, `SUSPENDED`, `REJECTED`, `REVOKED`, D-138, changeset `gdd-l4-421`), séparé de l'état d'exploitation `relay_hubs.status` (`ACTIVE`, `FULL`, `TEMPORARILY_CLOSED`, `PERMANENTLY_CLOSED`) ; la révocation porte `revocation_reason`, `revoked_at`, `revoked_by_actor_id` (`gdd-l4-418`). La base refuse un agrément `REVOKED` sans date ; le motif est imposé par le domaine pour toute nouvelle révocation (il peut manquer sur un relais révoqué avant D-129). Le relais Go-Freelancer recopie l'agrément du hub. |
| Route du cœur | `POST /api/v1/geo/tenants/{tenantId}/hubs/{hubId}/revoke`, corps `{"reason": "..."}` (1 à 1 000 caractères). |
| Route Go-Freelancer | `PUT /api/v1/admin/tnt-go-freelancer/relay-points/{id}/revoke`, corps `{"reason": "..."}`, `?loginUrl=` facultatif (lien du courriel). Délègue au cœur quand le relais a un hub ; sinon révocation locale avec les mêmes effets. |
| Permission | `relay:revoke`, donnée à aucun rôle : seul `TNT_ADMIN` (`*`) la porte. |
| Transitions | Machine d'agrément du hub, la même que celle des livreurs (D-135, D-138) : `PENDING` → `APPROVED` / `REJECTED` ; `APPROVED` ↔ `SUSPENDED` ; `APPROVED` ou `SUSPENDED` → `REVOKED` ; `REJECTED` et `REVOKED` sont finals ; tout le reste répond 409 (`HubApprovalStatus`, testé sur les 25 couples). Le relais Go-Freelancer suit la même machine et le hub du cœur fait foi : si le cœur refuse, la route Go répond 409 sans rien écrire. Sur un hub `REVOKED`, rouvrir, fermer ou déposer un colis est refusé (409). |
| Effets | Hub fermé aux dépôts, comme tout hub non `APPROVED` (D-140 : plus proposé, plus de nouveau dépôt ; l'occupation ne rouvre jamais un hub fermé) ; relais Go-Freelancer `REVOKED` et inactif ; profil d'opérateur relais désactivé ; notification in-app à l'opérateur dans la langue de son compte (`notify.gofp.relay_status.revoked_reason`, paramètre `reason`) et courriel « compte révoqué ». |
| Réponses | 200 avec la révocation : statut (route du cœur : `approvalStatus` et `operatingStatus` ; route Go : `status`), motif, date, administrateur, `custodyKnown`, `parcelsInCustody` (entrée, colis, code de suivi, propriétaire, date de dépôt). 400 motif absent, 401 non authentifié, 403 sans `relay:revoke`, 404 relais inconnu, 409 transition refusée. |
| Colis en garde | **Non décidé ici** : la révocation ne déplace ni ne retourne aucun colis. Elle publie la liste dans la réponse et la trace dans les journaux (`WARN`). Les colis peuvent encore sortir du hub révoqué (retrait, transfert). |

**À brancher avec le cycle de vie du colis (lot L2 du chantier événements)** : déclencher pour chaque colis de
`parcelsInCustody` un retour à l'expéditeur ou un transfert vers un autre relais (D-129 : « retour ou transfert ») ;
publier un événement Kafka de révocation (aucun topic ajouté ici : `TntTopics` appartient au lot L0) ; prévenir les
propriétaires des colis. L'administrateur devra pouvoir **suivre ces colis jusqu'à leur sortie** et choisir le relais
de transfert si la règle ne le fixe pas.

### 6.2 Agrément et suspension des points relais (décisions D-138 à D-140, 2026-11-26)

- **Statut d'agrément du hub dans le cœur (D-138)** : le hub du cœur porte un statut d'agrément distinct
  (`PENDING`, `APPROVED`, `SUSPENDED`, `REJECTED`, `REVOKED`), qui fait foi pour les hubs relais du cœur (Go-Freelancer, relais indépendants ; pas pour Agency, D-143) ; l'état
  d'exploitation (ouvert, plein, fermé temporairement) reste séparé. Le relais Go recopie l'agrément du cœur. La
  révocation (D-135) se décide sur ce statut : seulement depuis `APPROVED` ou `SUSPENDED`.
- **Suspension / réactivation (D-139)** : suspendre seulement un relais `APPROVED`, réactiver seulement un relais
  `SUSPENDED` ; tout autre cas répond 409 ; redemander l'état courant ne fait rien ; un relais en attente ne s'active
  qu'en passant par la validation (KYC).
- **Effet d'une suspension (D-140)** : le relais ne peut plus être choisi comme destination et refuse tout nouveau
  dépôt ; les colis déjà en garde restent retirables jusqu'à la fin de leur garde, puis repartent en retour selon les
  règles habituelles.
- À journaliser (règle 4 bis) : agrément, refus, suspension, réactivation, révocation, avec motif.

### 6.3 Routes d'agrément des points relais dans le cœur (décisions D-141, D-142, D-144, 2026-11-26)

- **D-141** : le cœur expose les routes d'agrément de tout hub relais (approuver, refuser, suspendre, réactiver,
  révoquer) sous une permission `relay:approve` réservée à l'administrateur de TiiBnTick ; les routes d'administration
  Go-Freelancer restent et délèguent au cœur. La plateforme d'administration s'appuie sur les routes du cœur.
- **D-142** : `PATCH /api/v1/gofp/relay-point-profiles/{id}/status` exige la même permission d'administrateur que
  suspendre/activer (plus seulement « personnel ») ; action journalisée (règle 4 bis).
- **D-144** : toute destination relais d'un besoin Go-Freelancer est vérifiée dans le registre du cœur : inconnue ou
  non agréée → besoin refusé.
- **D-143 (Agency)** : les relais/hubs enregistrés côté Agency restent gérés par la plateforme Agency ; une « agence »
  est une organisation commerciale à antennes (siège, agences de ville ou de quartier) et **ne dispose pas de point
  relais**. Aucune règle d'agrément des relais ne leur est appliquée par le Core.
- **D-145** : un relais agréé mais mis en pause par son propriétaire n'est pas proposé et un besoin qui le vise est
  refusé (409) ; les colis déjà en route vers lui restent gérés normalement.
- **D-146** : un relais agréé mais **plein** (capacité atteinte) n'est pas proposé et un besoin qui le vise est refusé.

### 6.4 Clôture `gdd-final` : lignes héritées sans contrepartie (décision D-154, 2026-11-27)

La migration de clôture du chantier de dédoublonnage Go-Freelancer s'arrête (HALT) avant toute suppression si une
ligne héritée n'a pas de contrepartie dans le cœur. Le démarrage de l'application échoue alors, volontairement.
La plateforme d'administration doit offrir :

- **Rapport de clôture** : lecture du recensement `SELECT * FROM public.gdd_final_uncovered() WHERE uncovered > 0`
  (une ligne par élément : annonces, réponses, colis, évaluations, paiements payés, dépôts relais, adresses, liens
  d'adresse, grilles tarifaires, colonnes héritées des livraisons et des besoins, personnes, clients, livreurs,
  véhicules, utilisateurs, références vivantes vers ces tables), avec le détail des lignes concernées.
- **Décision manuelle par ligne** (journalisée, section 4 bis) : rattacher la ligne à son acteur ou à son objet du
  cœur, la recopier dans le cœur, ou la supprimer avec un rapport signé. Une fois le recensement à zéro, la clôture
  passe au démarrage suivant.
- Aucune contrepartie n'est exigée, par décision, pour les mots de passe locaux et jetons de réinitialisation
  (authentification Kernel, D-054) ni pour l'ancien fil de notifications local (sans lecteur, lot L4-2) ; les
  données de démonstration du changelog 040, le client invité et l'ancien administrateur local sont ignorés.
- La table `notifications` remplie par la boîte in-app du lot C-36 de `main` est elle aussi supprimée par la
  clôture (gdd-final-907) : la boîte in-app vit désormais dans le Kernel (D-157, §6.6).

### 6.5 Approbation automatique des points relais (lot C-57 de `main`, décision D-158, 2026-11-27)

- Tant que la plateforme d'administration n'existe pas, un point relais enregistré par son propriétaire est approuvé
  aussitôt (`tnt.gofp.relay.auto-approve`, `TNT_GOFP_RELAY_AUTO_APPROVE`, **vrai par défaut**), et les relais encore
  `PENDING` sont rattrapés au démarrage. L'approbation suit le chemin de l'administrateur (D-138) : hub du cœur
  provisionné puis agréé d'abord, le relais recopie ; KYC `VERIFIED` ; aucun e-mail ni push. Les relais `REJECTED`,
  `SUSPENDED` ou `REVOKED` ne sont jamais touchés.
- La plateforme d'administration doit offrir : **le réglage** (réactiver l'approbation manuelle en passant
  l'interrupteur à faux), **la liste des relais approuvés automatiquement** (motif KYC « auto-approve ») pour une
  revue a posteriori, et les actions habituelles sur chacun (suspendre, révoquer, §6.2) ; action journalisée
  (section 4 bis).

### 6.6 Boîte de notifications in-app (lot C-36 de `main`, décision D-157, 2026-11-27)

- La boîte des trois rôles (expéditeur, livreur, propriétaire de relais) est tenue par le Kernel (canal `IN_APP`,
  application `tiibntick-go`) ; le Core ne garde aucune copie. La rétention et la suppression relèvent du Kernel
  (K17, K18 : aucune route de suppression aujourd'hui).
- La plateforme d'administration doit pouvoir **consulter** les messages in-app d'un utilisateur (support) et la
  **trace d'idempotence** (`event_bus.processed_events`, groupe `gofp-in-app`), et **renvoyer** un message perdu
  (action journalisée, section 4 bis).

### 6.7 Administrateurs de la plateforme — TNT_ADMIN (décisions D-159 à D-175, 2026-11-27 ; révisé le 2026-12-20, D-211 et D-215)

Conception : [registre-administrateurs-plateforme.md](../architecture/chantiers/registre-administrateurs-plateforme.md).

- **Écran « Administrateurs »** : liste des TNT_ADMIN actifs et de l'historique (`GET /api/v1/admin/platform-admins`) :
  bénéficiaire, type (FIRST_ADMIN / ASSIGNED), attributeur, **tenant d'obtention** (audit), indicateur « protégé »,
  dates, auteur et motif de révocation.
- **Exemption MFA d'un compte** (`POST /api/v1/auth/users/{userId}/mfa-exemption`, relayée au Kernel avec le jeton de
  l'administrateur ; ajoutée au Core le 2026-12-13 avec les autres routes `/api/auth/*`) : écran « Comptes » avec accorder
  ou lever l'exemption ; les droits sont jugés par le Kernel. La réinitialisation du mot de passe d'un compte
  (`/users/{userId}/reset-password`) s'y trouve déjà.
- **Attribuer** TNT_ADMIN à un compte Kernel, sans condition d'appartenance (tout TNT_ADMIN).
  Le formulaire propose un champ **adresse e-mail du bénéficiaire** (facultatif, `targetEmail`, contrôle de forme
  seulement) : le Core ne garde aucune adresse et le Kernel ne sait pas en retrouver une à partir d'un identifiant de
  compte (K20 prouvé négatif le 2026-12-12). L'adresse sert uniquement à l'alerte de cette attribution, elle n'est jamais
  stockée. Sans elle, le bénéficiaire ne reçoit que le message dans l'application.
- **Révoquer** un ASSIGNED (tout TNT_ADMIN, motif). L'entrée d'un **premier administrateur** (compte de la liste
  `TNT_FIRST_ADMIN_USER_IDS`, protégée tant qu'il y figure) n'a **pas** de bouton de révocation (409 côté Core).
- ~~Révocation de masse par tenant d'obtention~~ et ~~Réclamer la propriété~~ : **supprimées** le 2026-12-20 (plus de
  tenant système ; le premier administrateur est enregistré automatiquement à sa première connexion).
- **Alertes** : chaque attribution ou révocation dépose un message in-app à **tous les premiers administrateurs** et au bénéficiaire, et
  envoie un courriel à ceux dont le Core a une adresse (bénéficiaire : adresse saisie à l'attribution ; propriétaire :
  sa propre adresse quand c'est lui qui fait la demande) ; chacun le reçoit dans la langue de son compte. Textes modifiables dans le
  catalogue i18n (`notify.roles.platform_admin.granted|revoked`, variantes objet, corps, in-app).
- **Transfert de propriété** (D-177) : quand un nouveau propriétaire Kernel du tenant système se connecte, l'écran
  montre l'ancien propriétaire passé en ASSIGNED (révocable) avec le motif du transfert.
- **Journal des lectures inter-tenant** (D-178) : vue du journal `tnt.audit.cross-tenant` (quel TNT_ADMIN a lu quel
  tenant, quand, quelle route) pour l'audit.
- **Annulation d'une livraison de n'importe quel tenant** (D-201, 2026-12-14) : `POST /api/v1/admin/deliveries/{id}/cancel?reason=`
  réservé à `ROLE_TNT_ADMIN`, motif obligatoire, mêmes règles d'état que l'annulation du tenant ; l'administrateur et le
  tenant de la livraison sont écrits dans le journal `tnt.audit.cross-tenant`. L'écran doit proposer l'action sur la fiche
  d'une livraison, avec confirmation et motif, et la lister dans le journal immuable des actions d'administrateur (§4 bis).
  Une livraison déjà payée en séquestre n'est pas remboursée par cette action : le remboursement reste une décision
  manuelle sur l'argent (§5.2).
- **Portefeuille de la plateforme** : tant que `TNT_PAYMENTS_PLATFORM_WALLET_ID` est vide, tout paiement de livraison répond
  503 `PLATFORM_WALLET_NOT_CONFIGURED` ; l'écran doit montrer l'état (configuré / absent) et le solde de ce portefeuille.
- **Rôles d'agence/organisation** (D-176) : un rôle d'agence attribué ailleurs que par le Core n'est plus reconnu ;
  l'écran des attributions par tenant doit permettre de (ré)attribuer ces rôles via le Core.
- Changement de `TNT_SYSTEM_TENANT_ID` : l'écran doit signaler les entrées dont le tenant d'obtention n'est plus le
  tenant système et proposer la révocation de masse.

### 6.8 Retours du développeur Mobile/BFF (décisions D-180 à D-187, 2026-11-28)

- **Approbation automatique des livreurs (D-181).** Comme pour les relais (§6.5), tant que la plateforme
  d'administration n'existe pas, un nouveau livreur est créé `APPROVED` (jamais par le corps de la requête) et les
  livreurs encore `PENDING` sont approuvés une fois au démarrage, par la machine à états du cœur. Réglage
  `tnt.gofp.freelancer.auto-approve` (`TNT_GOFP_FREELANCER_AUTO_APPROVE`, **vrai par défaut**). Chaque approbation
  automatique est écrite dans le journal `tnt.audit.freelancer-approval`. Cela suspend provisoirement la décision du
  §1 (agrément manuel), qui reprend dès que l'interrupteur passe à faux. La plateforme d'administration doit offrir :
  **le réglage**, **la liste des livreurs approuvés automatiquement** (journal ci-dessus) pour une revue a posteriori,
  et les actions du §1 sur chacun (suspendre, révoquer…) ; action journalisée (section 4 bis).
- **Agrément d'un livreur depuis n'importe quel tenant (D-182).** Un TNT_ADMIN connecté dans un autre tenant que celui
  du livreur le trouve (`PATCH /api/v1/gofp/freelancer-profiles/{id}/status`) ; la transition s'applique dans le
  tenant du livreur et l'accès est écrit dans `tnt.audit.freelancer-approval`. L'écran des livreurs doit donc lister
  tous les tenants pour un TNT_ADMIN, et montrer ce journal. Un non-TNT_ADMIN d'un autre tenant reçoit 404.
- **Capacité d'un point relais (D-185).** Le relayeur déclare et modifie lui-même `parcelCapacity` (colis présents en
  même temps) ; elle fixe la capacité du hub du cœur, jamais en dessous des colis présents (409). Sans valeur
  déclarée, la capacité du hub à l'approbation est un **réglage de plateforme** : `tnt.gofp.relay.default-parcel-capacity`
  (`TNT_GOFP_RELAY_DEFAULT_PARCEL_CAPACITY`, 10 par défaut), à reprendre dans l'écran des réglages. L'écran d'un relais
  doit afficher la capacité déclarée, la capacité du hub et le nombre de colis présents.
- **À revoir plus tard : le quota d'abonnement des relais** (`max_deposits`, forfaits BASIC 50, STANDARD 200,
  PREMIUM illimité). Consigne du mainteneur (D-185) : « en temps normal on ne devrait pas avoir à s'abonner pour
  pouvoir utiliser tout l'espace disponible de son point relais ». Le quota ne limite plus la place du hub, mais il
  existe toujours comme limite commerciale de dépôts ; son principe est à réexaminer (supprimer, ou le réserver à des
  services en plus) avant que la plateforme d'administration n'expose la gestion des abonnements.

## 7. Plateforme d'administration — catalogue des capacités du TNT_ADMIN (audit du 2026-12-14)

Directive du mainteneur (2026-12-14, section 1 du registre) : auditer tous les endpoints du TNT_ADMIN, ajouter et
implémenter ce qui manque, et tenir ce fichier à jour comme base de construction du frontend d'administration. Cette
section est le **catalogue de référence** : 7.1 les principes, 7.2 les routes qui existent dans le code (générées par
balayage des contrôleurs, 231 routes sous un chemin `/admin`), 7.3 les routes ajoutées par ce lot (annonces, livraisons, tableau de bord et annuaire Go), 7.4 les lacunes et
les contrats proposés (non implémentés), 7.5 le réglage des notifications, 7.6 le paiement externe yy-pay.

### 7.1 Principes (décisions D-178, D-179, D-201, D-204)

- Toute route de cette section exige `ROLE_TNT_ADMIN` (calculé depuis le registre, jamais depuis le jeton : D-160, D-162) ;
  les routes Go sont gardées par `@RequirePermission(gofp-admin, …)`, que l'évaluateur accorde au TNT_ADMIN.
- **Hors organisation** (annonces, livraisons, colis, profils clients et livreurs, notifications) : l'administrateur lit
  et agit quel que soit le tenant, par une route `/api/v1/admin/**` explicite, journalisée (`tnt.audit.cross-tenant` :
  administrateur, objet, tenant de l'objet, motif). Il n'y a pas de contournement du garde de tenant.
- **Organisation** (agence, point relais, leur personnel et leur stock) : D-178 reste la règle (lecture inter-tenant,
  écriture dans le tenant du jeton) ; les actions inter-tenants sont des routes nommées (agrément, révocation, annulation).
- Chaque action qui change un état exige un **motif** et alimente le journal immuable de la section 4 bis.
- Les listes sont paginées (`page` à partir de 0, `size` ≤ 100) et filtrables ; les réponses d'écran sont des projections
  compactes (identifiants, états, montants), le détail se lit par `GET …/{id}`.

**Périmètre marché Go-Freelancer (D-208) :** les données Go vivent dans un seul tenant (le tenant système), quel que soit
le tenant du jeton. Un administrateur n'a donc plus à choisir un tenant pour agir sur le marché Go ; l'écran d'une
livraison ou d'un livreur n'a pas de sélecteur de tenant pour ces objets. Les objets d'agence gardent leur tenant.

### 7.2 Routes existantes dans le code (état au 2026-12-14)


#### 7.2.1 Registre des administrateurs TNT_ADMIN (§6.7)

Module `tnt-roles-core`, contrôleur `PlatformAdminController` — 7 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| GET | `/api/v1/admin/platform-admins` | TNT_ADMIN |
| POST | `/api/v1/admin/platform-admins` | TNT_ADMIN |
| POST | `/api/v1/admin/platform-admins/claim-ownership` | system:admin |
| POST | `/api/v1/admin/platform-admins/revocations/foreign-tenant` | TNT_ADMIN |
| POST | `/api/v1/admin/platform-admins/revocations/foreign-tenant/preview` | TNT_ADMIN |
| DELETE | `/api/v1/admin/platform-admins/{grantId}` | TNT_ADMIN |
| GET | `/api/v1/admin/platform-admins/{grantId}` | TNT_ADMIN |

#### 7.2.2 Rôles (catalogue)

Module `tnt-roles-core`, contrôleur `TntRoleAdminController` — 12 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| GET | `/api/v1/admin/roles` | system:admin |
| POST | `/api/v1/admin/roles` | system:admin |
| DELETE | `/api/v1/admin/roles/{roleId}` | system:admin |
| PATCH | `/api/v1/admin/roles/{roleId}` | system:admin |

#### 7.2.3 Attribution de rôles

Module `tnt-roles-core`, contrôleur `TntRoleAssignmentAdminController` — 6 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| POST | `/api/v1/admin/roles/assignments` | TNT_ADMIN |
| DELETE | `/api/v1/admin/roles/assignments/{assignmentId}` | system:admin |

#### 7.2.4 Rôles, permissions, options et provisionnement du tenant

Module `tnt-administration-core`, contrôleur `TntAdministrationController` — 75 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| POST | `/api/v1/admin/freelancer-orgs/{orgId}/blacklist` | TNT_ADMIN |
| POST | `/api/v1/admin/freelancer-orgs/{orgId}/kyc/basic/approve` | TNT_ADMIN |
| POST | `/api/v1/admin/freelancer-orgs/{orgId}/kyc/full/approve` | TNT_ADMIN |
| POST | `/api/v1/admin/freelancer-orgs/{orgId}/kyc/reject` | TNT_ADMIN |
| POST | `/api/v1/admin/freelancer-orgs/{orgId}/suspend` | TNT_ADMIN |
| POST | `/api/v1/admin/freelancer-orgs/{orgId}/unsuspend` | TNT_ADMIN |
| GET | `/api/v1/admin/permissions` | contrôle propre à la méthode (rôle ou permission du module) |
| GET | `/api/v1/admin/permissions/{code}/kernel-resolve` | contrôle propre à la méthode (rôle ou permission du module) |
| GET | `/api/v1/admin/role-definitions` | contrôle propre à la méthode (rôle ou permission du module) |
| GET | `/api/v1/admin/role-definitions/{definitionId}` | contrôle propre à la méthode (rôle ou permission du module) |
| GET | `/api/v1/admin/role-templates` | contrôle propre à la méthode (rôle ou permission du module) |
| POST | `/api/v1/admin/role-templates/provision` | contrôle propre à la méthode (rôle ou permission du module) |
| GET | `/api/v1/admin/settings/tnt-platform-options` | contrôle propre à la méthode (rôle ou permission du module) |
| PUT | `/api/v1/admin/settings/tnt-platform-options` | contrôle propre à la méthode (rôle ou permission du module) |
| POST | `/api/v1/admin/settings/tnt-platform-options/initialize` | contrôle propre à la méthode (rôle ou permission du module) |

#### 7.2.5 Seuils de livraison de la plateforme (§5.1)

Module `tnt-administration-core`, contrôleur `PlatformDeliveryThresholdsController` — 3 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| GET | `/api/v1/admin/settings/delivery-thresholds` | tnt:platform:admin |
| PUT | `/api/v1/admin/settings/delivery-thresholds` | tnt:platform:admin |
| GET | `/api/v1/admin/settings/delivery-thresholds/organizations` | tnt:platform:admin |

#### 7.2.6 Outbox de synchronisation des rôles (entrées DEAD)

Module `tnt-roles-core`, contrôleur `RoleSyncOutboxAdminController` — 2 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| GET | `/api/v1/admin/role-sync-outbox/dead` | system:admin |
| POST | `/api/v1/admin/role-sync-outbox/dead/supersede` | system:admin |

#### 7.2.7 Clients de plateforme (X-Client-Id)

Module `tnt-platform-gateway-core`, contrôleur `PlatformClientAdminController` — 50 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| GET | `/api/v1/admin/platform-clients` | platform:clients |
| POST | `/api/v1/admin/platform-clients` | platform:clients |
| DELETE | `/api/v1/admin/platform-clients/{id}` | platform:clients |
| GET | `/api/v1/admin/platform-clients/{id}` | platform:clients |
| PATCH | `/api/v1/admin/platform-clients/{id}` | platform:clients |
| GET | `/api/v1/admin/platform-clients/{id}/api-keys` | platform:clients |
| POST | `/api/v1/admin/platform-clients/{id}/api-keys` | platform:clients |
| GET | `/api/v1/admin/platform-clients/{id}/audit-logs` | platform:clients |
| GET | `/api/v1/admin/platform-clients/{id}/permissions` | platform:clients |
| PUT | `/api/v1/admin/platform-clients/{id}/permissions` | platform:clients |

#### 7.2.8 Clés d'API des clients de plateforme

Module `tnt-platform-gateway-core`, contrôleur `ApiKeyAdminController` — 10 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| POST | `/api/v1/admin/api-keys/{keyId}/revoke` | platform:clients |
| POST | `/api/v1/admin/api-keys/{keyId}/rotate` | platform:clients |

#### 7.2.9 Registre des portées (scopes)

Module `tnt-platform-gateway-core`, contrôleur `ScopeRegistryController` — 5 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| GET | `/api/v1/admin/scope-registry` | platform:clients |

#### 7.2.10 Messages i18n (catalogue en base)

Module `tnt-i18n-core`, contrôleur `I18nAdminController` — 6 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| POST | `/api/v1/admin/i18n/cache/reload` | TNT_ADMIN |
| GET | `/api/v1/admin/i18n/messages` | TNT_ADMIN |
| PUT | `/api/v1/admin/i18n/messages` | TNT_ADMIN |
| GET | `/api/v1/admin/i18n/messages/history` | TNT_ADMIN |
| GET | `/api/v1/admin/i18n/messages/missing` | TNT_ADMIN |
| POST | `/api/v1/admin/i18n/messages/publish` | TNT_ADMIN |

#### 7.2.11 Gabarits de politiques de facturation

Module `tnt-billing-templates`, contrôleur `PolicyTemplateController` — 20 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| GET | `/api/v1/billing/templates/admin/all` | TNT_ADMIN |
| POST | `/api/v1/billing/templates/admin/{templateCode}/activate` | TNT_ADMIN |
| POST | `/api/v1/billing/templates/admin/{templateCode}/deactivate` | TNT_ADMIN |
| PATCH | `/api/v1/billing/templates/admin/{templateCode}/defaults` | TNT_ADMIN |

#### 7.2.12 Agrément des agences (§2.3)

Module `tnt-agency-onboarding-core`, contrôleur `OnboardingAdminController` — 12 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| GET | `/api/v1/tenants/{tenantId}/agency-registry/admin/onboarding/requests` | contrôle propre à la méthode (rôle ou permission du module) |
| GET | `/api/v1/tenants/{tenantId}/agency-registry/admin/onboarding/requests/{agencyId}` | contrôle propre à la méthode (rôle ou permission du module) |
| PATCH | `/api/v1/tenants/{tenantId}/agency-registry/admin/onboarding/requests/{agencyId}/approve` | contrôle propre à la méthode (rôle ou permission du module) |
| PATCH | `/api/v1/tenants/{tenantId}/agency-registry/admin/onboarding/requests/{agencyId}/reject` | contrôle propre à la méthode (rôle ou permission du module) |

#### 7.2.13 Livreurs : agrément, suspension, révocation, tarif d'abonnement (§2.1)

Module `Go`, contrôleur `AdminFreelancerController` — 8 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| PUT | `/api/v1/admin/tnt-go-freelancer/freelancers/{id}/price` | gofp-admin:manage |
| PUT | `/api/v1/admin/tnt-go-freelancer/freelancers/{id}/revoke` | gofp-admin:manage |
| PUT | `/api/v1/admin/tnt-go-freelancer/freelancers/{id}/suspend` | gofp-admin:manage |
| PUT | `/api/v1/admin/tnt-go-freelancer/freelancers/{id}/validate` | gofp-admin:manage |

#### 7.2.14 Clients : suspension, révocation, réactivation (§2.1)

Module `Go`, contrôleur `AdminClientController` — 6 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| PUT | `/api/v1/admin/tnt-go-freelancer/clients/{id}/activate` | gofp-admin:manage |
| PUT | `/api/v1/admin/tnt-go-freelancer/clients/{id}/revoke` | gofp-admin:manage |
| PUT | `/api/v1/admin/tnt-go-freelancer/clients/{id}/suspend` | gofp-admin:manage |

#### 7.2.15 Points relais : agrément, suspension, révocation (§6.1–6.3)

Module `Go`, contrôleur `AdminRelayPointController` — 6 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| PUT | `/api/v1/admin/tnt-go-freelancer/relay-points/{id}/activate` | gofp-admin:manage |
| PUT | `/api/v1/admin/tnt-go-freelancer/relay-points/{id}/revoke` | relay:revoke |
| PUT | `/api/v1/admin/tnt-go-freelancer/relay-points/{id}/suspend` | gofp-admin:manage |

#### 7.2.16 Tableau de bord Go (stub avant ce lot)

Module `Go`, contrôleur `AdminController` — 2 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| GET | `/api/v1/admin/tnt-go-freelancer/dashboard/stats` | gofp-admin:read |

#### 7.2.17 Livraisons de tous les tenants (D-201, D-204)

Module `tnt-delivery-core`, contrôleur `DeliveryAdminController` — 1 route(s).

| Méthode | Chemin | Droit exigé |
|---|---|---|
| POST | `/api/v1/admin/deliveries/{deliveryId}/cancel` | TNT_ADMIN |

Autres capacités où le TNT_ADMIN est **l'un des rôles autorisés** (pas des routes réservées) : 387 routes de 11 contrôleurs
(notifications 85, organisations/freelancers 80, géo 60, livraisons 37, hubs relais 33, livreurs 25, agences 20,
succursales 20, freelancers 20, KYC 5, opérateurs relais 2). Un écran d'administration les appelle avec le jeton de
l'administrateur sans route dédiée ; pour un objet d'un autre tenant la lecture passe, l'écriture est refusée (D-178).

### 7.3 Routes ajoutées par ce lot (implémentées et testées, 2026-12-14, D-204)

Module `tnt-delivery-core`. Rôle exigé : `ROLE_TNT_ADMIN`. Lecture sans tenant (toutes les lignes), écriture auditée.

| Méthode | Chemin | Rôle | Paramètres | Réponse |
|---|---|---|---|---|
| GET | `/api/v1/admin/announcements` | liste de toutes les annonces, plus récentes d'abord | `status`, `tenantId`, `clientId`, `page`, `size` (≤ 100) | tableau de `{id, tenant_id, client_id, title, status, urgency, offered_amount, currency, pricing_mode, pickup_city, delivery_city, required_vehicle_type, payment_method, parcel_id, created_at}` |
| GET | `/api/v1/admin/announcements/{announcementId}` | une annonce | — | même objet ; 404 si inconnue |
| POST | `/api/v1/admin/announcements/{announcementId}/cancel?reason=` | annule une annonce de n'importe quel tenant | `reason` obligatoire | 204 ; mêmes règles d'état que l'annulation par le client (409 si l'annonce n'est plus annulable) ; journalisée |
| GET | `/api/v1/admin/deliveries` | liste de toutes les livraisons | `status`, `tenantId`, `senderId`, `deliveryPersonId`, `trackingCode`, `page`, `size` | tableau de `{id, tenant_id, announcement_id, parcel_id, sender_id, delivery_person_id, tracking_code, status, urgency, pickup_city, delivery_city, agreed_amount, agreed_currency, recipient_name, recipient_phone, created_at}` |
| GET | `/api/v1/admin/deliveries/{deliveryId}` | une livraison | — | même objet ; 404 si inconnue |
| GET | `/api/v1/admin/deliveries/stats` | tableau de bord du marché | — | `{announcementsByStatus, announcementsTotal, deliveriesByStatus, deliveriesTotal}` |
| POST | `/api/v1/admin/deliveries/{deliveryId}/cancel?reason=` | (D-201, déjà livrée) annule une livraison de n'importe quel tenant | `reason` | 204 ; 409 si la livraison a dépassé l'état annulable |

Module `tnt-go-freelancer-point-back-core` (permission `gofp-admin:read`, lecture seule, sans tenant) :

| Méthode | Chemin | Paramètres | Réponse |
|---|---|---|---|
| GET | `/api/v1/admin/tnt-go-freelancer/dashboard/stats` | — | `{freelancersByStatus, freelancersTotal, clientsByStatus, clientsTotal, relayPointsByStatus, relayPointsTotal}` (remplace l'ancien stub vide) |
| GET | `/api/v1/admin/tnt-go-freelancer/freelancers` | `status` (`PENDING`, `APPROVED`, `SUSPENDED`, `REJECTED`, `REVOKED`), `page`, `size` | tableau de `{id, coreFreelancerId, coreUserId, commercialName, status, active, availabilityStatus, rating, totalDeliveries, failedDeliveries, remainingDeliveries, subscriptionId, createdAt}` |
| GET | `/api/v1/admin/tnt-go-freelancer/freelancers/{id}` | — | même objet ; 404 si inconnu |
| GET | `/api/v1/admin/tnt-go-freelancer/clients` | `status` (`ACTIVE`, `SUSPENDED`, `REVOKED`), `page`, `size` | tableau de `{id, coreClientId, coreUserId, status, loyaltyStatus, totalOrders, rating, createdAt}` |
| GET | `/api/v1/admin/tnt-go-freelancer/clients/{id}` | — | même objet ; 404 |
| GET | `/api/v1/admin/tnt-go-freelancer/relay-points` | `status`, `page`, `size` | tableau de `{id, coreRelayPointId, coreFreelancerId, name, status, active, rating, totalDeposits, parcelCapacity, parcelsHeld, freePlaces, subscriptionId, createdAt}` |
| GET | `/api/v1/admin/tnt-go-freelancer/relay-points/{id}` | — | même objet ; 404 |

Les lignes ne portent ni adresse, ni courriel, ni téléphone (la fiche complète d'une personne passe par les routes
d'acteur). Tri : plus récent d'abord ; pagination en mémoire après lecture (la population est petite ; une pagination SQL
viendra avec le volume).

Preuves : `AdminDirectoryServiceTest` (comptes par statut, filtre, tri, pagination, 404, aucune coordonnée), `MarketAdminServiceTest` (pagination bornée, statut normalisé, 404, totaux) et `MarketAdminQueryIntegrationTest`
(Postgres réel, changelog réel : liste inter-tenant, filtres, ordre, pagination, comptages).

Écrans suggérés pour le frontend : « Marché » (cartes de `stats`, deux tableaux annonces / livraisons filtrables), fiche
livraison (détail + bouton « Annuler » avec motif), fiche annonce (idem).

### 7.3 bis Routes ajoutées pour les lacunes L3 à L10 (implémentées et testées, 2026-12-14, D-207)

Toutes exigent `ROLE_TNT_ADMIN` (ou la permission `gofp-admin:manage` pour le module Go). Chaque action qui change un état
exige un **motif** (`reason`, 400 sinon) et est écrite au **journal immuable** (L7).

| # | Méthode | Chemin | Effet / réponse |
|---|---|---|---|
| L7 | GET | `/api/v1/admin/audit?actor&action&objectType&objectId&from&to&page&size` | journal des actions d'administrateur, plus récent d'abord, 200 par page ; `[{id, occurred_at, actor_user_id, action, object_type, object_id, object_tenant_id, reason, details}]`. Aucune route ne modifie ni n'efface : un déclencheur Postgres refuse `UPDATE` et `DELETE` |
| L5 | GET | `/api/v1/admin/escrows?status&page&size` | séquestres de tous les tenants (`HELD`, `FROZEN`, `RELEASED`, `REFUNDED`…), 100 par page |
| L5 | GET | `/api/v1/admin/escrows/{deliveryId}` | un séquestre avec payeur, livreur, mode ; 404 |
| L5 | POST | `/api/v1/admin/escrows/{deliveryId}/release?reason=` | paie le livreur (séquestre gelé : dégelé d'abord) ; 409 `ESCROW_ALREADY_SETTLED` si déjà libéré ou remboursé |
| L5 | POST | `/api/v1/admin/escrows/{deliveryId}/refund?reason=` | rend l'argent au payeur ; mêmes règles |
| L6 | GET | `/api/v1/admin/payments/platform-wallet` | `{configured, walletId, valid, found, balance, ownerType, hint}` ; jamais de secret ; `hint` nomme `TNT_PAYMENTS_PLATFORM_WALLET_ID` quand il manque |
| L6 | POST | `/api/v1/admin/payments/platform-wallet` | D-421 : le portefeuille Kernel **de l'administrateur connecté** devient le portefeuille plateforme (créé s'il n'en a pas) ; jeton de l'administrateur, jamais un compte de service ; 409 si `TNT_PAYMENTS_PLATFORM_WALLET_ID` est réglé ; le GET ci-dessus répond aussi `source` = `CONFIGURED`, `CHOSEN` ou `NONE` |
| L9 | GET | `/api/v1/admin/notifications/channel-plan` | `{kinds: {LIVE…SECRET: {channels, withoutAddress, smsOnlyIfWhatsappFailed, overridden}}, dedupeSeconds, platformSender: {mode: OFF\|AUTO\|ON, state: ACCEPTED\|REFUSED\|UNKNOWN, retryAt?}}` — D-429 : `platformSender` dit si les messages partent comme expéditeur de plateforme (route `platform-deliveries` du Kernel) ou par le compte de service ; en `AUTO` la bascule est automatique dès que le Kernel accepte le Core |
| L9 bis | POST | `/api/v1/admin/notifications/probe` `{userId, email?, channels?}` | résultat réel par canal (`IN_APP`, `EMAIL`, …) : `{status, error}` — les flux métier avalent les échecs de canal (une diffusion compte « envoyée » même si le Kernel refuse), la sonde non ; sert à vérifier qu'un e-mail / une notification part vraiment ; avec `matrix: true` et `email`, envoie 7 e-mails (clé d'API seule ou compte de service × en-têtes tenant+organisation / tenant / aucun, plus D-428 : `PLATFORM / tenant` = route `platform-deliveries` du Kernel, clé d'API seule sans jeton) et rend la réponse brute du Kernel pour chacun ; le 7e dit si le Kernel accepte le Core comme expéditeur de plateforme, avant de régler `TNT_NOTIFY_KERNEL_PLATFORM_SENDER=true` |
| L8 | POST | `/api/v1/admin/tnt-go-freelancer/broadcast` | `{audience: FREELANCERS\|CLIENTS\|ALL\|USERS, userIds?, kind: INFO\|IMPORTANT\|CRITICAL, title (≤120), message (≤1000)}` → `{audience, kind, recipients, sent, failed}` ; comptes actifs seulement, une personne présente dans deux groupes n'est écrite qu'une fois, 2000 destinataires au plus (400 au-delà), 8 envois en parallèle ; CRITICAL joint le courriel et le téléphone connus |
| L3 | DELETE | `/api/v1/admin/tnt-go-freelancer/freelancers/{id}?reason=` | suppression **logique** : profil `REVOKED` et inactif, données personnelles du miroir Go (nom, courriel, téléphone, CNI, NUI, photo) remplacées par des valeurs neutres ; 409 tant que le livreur a une livraison non terminée ; lignes financières conservées |
| L3 | DELETE | `/api/v1/admin/tnt-go-freelancer/clients/{id}?reason=` | idem pour un client ; 409 tant qu'il a un besoin de livraison ouvert |
| L3 | PUT | `/api/v1/admin/tnt-go-freelancer/clients/{id}/suspend\|revoke\|activate?reason=` | ces trois routes répondaient 200 **sans rien changer** ; elles changent maintenant le statut du client et de son miroir utilisateur |
| L10 | GET | `/api/v1/admin/ratings/{id}` | un avis de n'importe quel tenant, avec son éventuelle modération |
| L10 | DELETE | `/api/v1/admin/ratings/{id}?reason=` | l'avis est conservé mais ne compte plus (colonnes `moderated_*`), moyenne et nombre du profil recalculés ; 409 si déjà retiré |
| L10 | GET | `/api/v1/admin/tnt-go-freelancer/chats/{announcementId}/{threadUserId}?reason=` | lecture **auditée** d'un fil de négociation (motif obligatoire) |
| L10 | DELETE | `/api/v1/admin/tnt-go-freelancer/chat-messages/{id}?reason=` | le texte est remplacé, la ligne (auteur, date) reste ; le texte d'origine est conservé dans le journal immuable comme preuve ; 409 si déjà retiré |

Actions journalisées (`action`) : `DELIVERY_CANCEL`, `ANNOUNCEMENT_CANCEL`, `ESCROW_RELEASE`, `ESCROW_REFUND`,
`FREELANCER_DELETE`, `CLIENT_DELETE`, `CLIENT_SUSPENDED|REVOKED|ACTIVE`, `BROADCAST`, `RATING_REMOVE`, `CHAT_READ`,
`CHAT_MESSAGE_REMOVE`, `MARKET_LISTING_*` (`APPROVE`, `REJECT`, `SUSPEND`, `UNPUBLISH`, `ARCHIVE`), `MARKET_REVIEW_*` (`APPROVE`, `REJECT`, `FLAG`),
`MARKET_OFFER_*`, `MARKET_CAMPAIGN_*`, `MARKET_ORDER_CANCEL`, `MARKET_CONTRACT_TERMINATE`, `MARKET_QUOTE_CANCEL` (7.3 ter). Une écriture au journal qui échoue est tracée (`ADMIN_ACTION_UNRECORDED`) sans annuler l'action déjà faite.

Preuves : `AdminActionJournalIntegrationTest` (Postgres réel : ajout, recherche, ordre, pagination, refus de `UPDATE`/`DELETE`),
`EscrowAdminServiceTest`, `NotifyAdminControllerTest`, `AdminAccountServiceTest`, `AdminBroadcastServiceTest`,
`ChatModerationServiceTest` (ex-`AdminChatModerationServiceTest`), `RatingModerationIntegrationTest` (Postgres réel : moyenne recalculée, double retrait refusé),
`DeliveryLifecycleServiceTest` (annulation journalisée).

Écrans suggérés : « Journal » (filtres acteur / objet / période), « Argent » (séquestres filtrés par statut, boutons
Libérer / Rembourser avec motif, carte d'état du portefeuille plateforme), « Diffusion », « Modération » (avis, fils de chat).

### 7.3 ter Place de marché Market : routes d'administration avec la session de l'administrateur (implémentées et testées, 2026-12-15)

Constat : les routes `/api/v1/platform/market/**` sont derrière la chaîne de sécurité du **client de plateforme**
(`X-Client-Id`/`X-Api-Key`), qui ignore le jeton d'un administrateur ; depuis la console d'administration elles répondaient
500 (aucune identité d'utilisateur). Les routes ci-dessous sont sous la chaîne JWT, réservées à `TNT_ADMIN`
(`AdminMarketModerationController`, `AdminMarketCommerceController`) et appellent les mêmes cas d'usage.

Règles communes : toutes acceptent `tenantId` (optionnel ; par défaut le tenant de la session, sinon le tenant visé : action
inter-tenant étroite et auditée, comme D-201/D-207). Tout changement d'état exige `reason` (400 sinon, rien n'est modifié) et
l'objet doit exister (l'état précédent est lu d'abord). Chaque changement est écrit au journal immuable (4 bis) avec le motif
et `{previousStatus, newStatus}`, `object_tenant_id` = le tenant visé ; un journal en panne n'annule pas l'action.

| Domaine | Méthode | Route | Effet |
|---|---|---|---|
| Annonces | GET | `/api/v1/admin/market/listings/pending-moderation` | file de modération du tenant |
| Annonces | GET | `/api/v1/admin/market/listings/{id}` · `/listings/by-provider/{providerId}` | une annonce quel que soit son statut ; annonces d'un prestataire |
| Annonces | POST | `/api/v1/admin/market/listings/{id}/approve` | approuve et publie (slug SEO) — `MARKET_LISTING_APPROVE` |
| Annonces | POST | `.../listings/{id}/reject?reason=` · `/suspend?reason=` · `/unpublish?reason=` | `MARKET_LISTING_REJECT` · `_SUSPEND` · `_UNPUBLISH` |
| Annonces | DELETE | `/api/v1/admin/market/listings/{id}?reason=` | archive et retire de l'index de recherche — `MARKET_LISTING_ARCHIVE` |
| Avis | GET | `/api/v1/admin/market/reviews/pending` · `/reviews/{id}` | file de modération ; un avis |
| Avis | POST | `.../reviews/{id}/approve` · `/reject?reason=` · `/flag?reason=` | `MARKET_REVIEW_APPROVE` · `_REJECT` · `_FLAG` (remise en modération d'un avis publié) |
| Offres de service | GET | `/api/v1/admin/market/service-offers/{id}` · `/listings/{listingId}/service-offers` | une offre ; les offres d'une annonce |
| Offres de service | POST | `.../service-offers/{id}/deactivate?reason=` · `/archive?reason=` | `MARKET_OFFER_DEACTIVATE` · `_ARCHIVE` |
| Campagnes | GET | `/api/v1/admin/market/campaigns` · `/campaigns/active` · `/campaigns/{id}` | toutes ; actives ; une |
| Campagnes | POST | `.../campaigns/{id}/pause?reason=` · `/end?reason=` | `MARKET_CAMPAIGN_PAUSE` · `_END` |
| Commandes | GET | `/api/v1/admin/market/orders/{id}` · `/orders/by-status/{status}` · `/orders/by-client/{clientId}` · `/orders/by-provider/{providerId}` | lectures |
| Commandes | POST | `/api/v1/admin/market/orders/{id}/cancel?reason=` | annule une commande — `MARKET_ORDER_CANCEL` (décision sur de l'argent : motif obligatoire) |
| Contrats marchands | GET | `/api/v1/admin/market/contracts/{id}` · `/contracts/by-merchant/{merchantId}` · `/contracts/by-provider/{providerId}` | lectures |
| Contrats marchands | POST | `/api/v1/admin/market/contracts/{id}/terminate?reason=` | `MARKET_CONTRACT_TERMINATE` |
| Demandes de devis | GET | `/api/v1/admin/market/quote-requests/{id}` · `/by-client/{clientId}` · `/by-provider/{providerId}` | lectures |
| Demandes de devis | POST | `/api/v1/admin/market/quote-requests/{id}/cancel?reason=` | annule pour le compte de son client — `MARKET_QUOTE_CANCEL` |
| Indicateurs | GET | `/api/v1/admin/market/stats/overview` · `/stats/provider/{providerId}` | annonces, commandes, commandes terminées ; commandes et chiffre d'affaires d'un prestataire |

Preuves : `AdminMarketModerationControllerTest` et `AdminMarketCommerceControllerTest` (tenant par défaut ou explicite, motif
obligatoire sans effet de bord, journal avec statut précédent et nouveau, journal en panne sans conséquence, **chaque route
gardée par `hasRole('TNT_ADMIN')`**, 13 + 24 routes).

Écrans suggérés : « Marketplace » (file de modération des annonces et des avis avec boutons Approuver / Rejeter / Suspendre +
motif ; fiche annonce avec offres et avis ; onglets Commandes par statut, Campagnes, Contrats, Devis ; cartes d'indicateurs).

### 7.3 quater Plateformes Agency, Point et Market : inventaire complet des routes d'administration (audit du code, 2026-12-15)

Inventaire fait **depuis le code** (tous les contrôleurs des modules `tnt-agency-*`, `tnt-go-freelancer-point-back-core`,
`tnt-geo-core`, `tnt-market-back-core`, `tnt-administration-core`), pas depuis la mémoire : sont retenues toutes les routes
qui **décident** (approuver, rejeter, suspendre, réactiver, révoquer, activer, archiver, clore, valider, payer, contester,
annuler, résilier, renouveler, régler, rattacher, rejouer) ou qui **supervisent** (listes, tableaux de bord, rapports).
Sont exclues les routes de libre-service d'un utilisateur final et les routes opérationnelles (dépôt / retrait de colis,
position du livreur, synchronisation hors ligne, suivi public, boîte de notifications d'agence, soumission d'une demande de
client). La colonne « Garde » dit ce que le code impose **réellement** aujourd'hui.

#### Agency (`/api/v1/tenants/{tenantId}/agency-registry`, noté `~` ci-dessous)

> **Observation sur les gardes (2026-12-15, nuancée le 2026-12-16)** : les routes d'Agency décrites ci-dessous portent
> `@PreAuthorize("isAuthenticated()")` en écriture et aucune garde de méthode en lecture, et le `tenantId` du chemin n'est
> pas comparé au jeton. Ce n'est **pas** présenté ici comme un défaut avéré : la décision revient au développeur
> responsable d'Agency (consigne du mainteneur du 2026-12-16), qui sait si cette garde est voulue (contrôle fait en amont,
> par le BFF d'Agency) ou à renforcer. Le cœur n'y touche pas. La colonne « Garde du code » reste un simple relevé.

**Candidature, agrément et vie de l'agence**

| Méthode | Route | Effet | Garde du code |
|---|---|---|---|
| GET | `~/admin/onboarding/requests`, `~/admin/onboarding/requests/{agencyId}` · variante sans tenant dans le chemin : `/api/v1/agency-registry/admin/onboarding/requests[/{agencyId}]` (tenant par `X-Tenant-Id`) | file des candidatures en attente ; détail | `isAuthenticated()` ⚠ |
| PATCH | `~/admin/onboarding/requests/{agencyId}/approve`, `/reject` (même variante `X-Tenant-Id`) | approuve (active l'agence, enregistre le gérant) ou rejette | `isAuthenticated()` ⚠ |
| POST | `/api/v1/onboarding/agency/applications/{agencyRef}/approve` (orchestration en un appel) · étapes : `…/kernel-identity`, `…/provision`, `…/assign-owner-role` | crée et approuve l'organisation Kernel, abonne aux services, attribue le rôle propriétaire | chaîne **client de plateforme** (`X-Client-Id`/`X-Api-Key`) ; appelle le Kernel avec le compte de service (voir « Compte de service » ci-dessous) |
| GET | `~/agencies`, `~/agencies/{agencyId}`, `~/agencies/{agencyId}/settings` | registre des agences ; fiche ; réglages | aucune garde de méthode |
| POST | `~/agencies` | enregistre une agence | `isAuthenticated()` ⚠ |
| PATCH | `~/agencies/{agencyId}/activate`, `/suspend` | active / suspend l'agence | `isAuthenticated()` ⚠ |
| PATCH | `~/agencies/{agencyId}/profile`, `/settings` | profil ; réglages | `isAuthenticated()` ⚠ |
| POST | `~/agencies/{agencyId}/sync-platform-core`, `/ensure-kernel-organization` | rattache l'agence au cœur de plateforme ; garantit le lien avec l'organisation Kernel avant une opération sensible | `isAuthenticated()` ⚠ |

**Antennes, hubs relais d'agence et personnel**

| Méthode | Route | Effet | Garde du code |
|---|---|---|---|
| GET | `~/agencies/{agencyId}/branches`, `~/branches/{branchId}` | antennes | aucune |
| POST · PATCH · DELETE | `~/agencies/{agencyId}/branches` · `~/branches/{branchId}` · `~/branches/{branchId}/manager` (PATCH assigne, DELETE retire) · `~/branches/{branchId}/status` · `DELETE ~/branches/{branchId}` (ferme) | crée, modifie, affecte le responsable, change le statut, ferme une antenne | `isAuthenticated()` ⚠ |
| GET | `~/agencies/{agencyId}/hubs`, `~/hubs/{hubId}`, `~/hubs/{hubId}/occupancy`, `~/hubs/{hubId}/parcels`, `~/hub-operators/{operatorUserId}/hub` (hub d'un gérant) | hubs relais de l'agence, occupation, colis présents | aucune (la dernière : `isAuthenticated()`) |
| POST · PATCH | `~/agencies/{agencyId}/hubs` · `~/hubs/{hubId}` · `~/hubs/{hubId}/branch` · `~/hubs/{hubId}/status` (ouvre / ferme) · `~/hubs/{hubId}/operator` | crée, configure, rattache à une antenne, ouvre ou ferme, désigne le gérant | `isAuthenticated()` ⚠ |
| POST | `~/hub-handoffs/{handoffId}/approve`, `/reject` ; `GET ~/hubs/{hubId}/handoffs`, `/handoffs/pending` | le gérant du hub valide ou refuse un transfert ; file des transferts | `isAuthenticated()` ⚠ |
| POST | `~/hubs/expired/process` | rattrape les colis expirés d'un tenant | `isAuthenticated()` ⚠ |
| POST | `~/agencies/{agencyId}/hubs/{hubId}/operators` | crée le compte du gérant de hub, envoie ses accès | `isAuthenticated()` ⚠ |
| GET · POST · PATCH | `~/agencies/{agencyId}/staff` (liste, enregistre un membre : crée son accès Kernel et lui écrit) · `~/staff/{memberId}` (modifie) · `~/staff/{memberId}/suspend`, `/reactivate` | personnel administratif | écritures `isAuthenticated()` ⚠ |

**Livreurs, contrats, freelances et flotte**

| Méthode | Route | Effet | Garde du code |
|---|---|---|---|
| GET | `~/agencies/{agencyId}/deliverers`, `~/deliverers/{delivererId}`, `~/agencies/{agencyId}/contracts`, `~/deliverers/{delivererId}/contracts[/active]`, `~/agencies/{agencyId}/freelancers` | annuaire des livreurs, contrats, freelances de l'agence | aucune |
| POST · PATCH | `~/agencies/{agencyId}/deliverers` (enregistre, crée l'accès Kernel) · `~/deliverers/{delivererId}/branch` · `~/deliverers/{delivererId}/suspend`, `/reactivate` | livreurs d'agence | `isAuthenticated()` ⚠ |
| POST · PATCH · DELETE | `~/deliverers/{delivererId}/contracts` · `~/contracts/{contractId}/remuneration` · `~/contracts/{contractId}/renew` · `DELETE ~/deliverers/{delivererId}/contracts/active` (met fin) | contrats de livreur | `isAuthenticated()` ⚠ |
| POST · PATCH | `~/agencies/{agencyId}/freelancers` (associe un freelance) · `~/freelancers/associations/{associationId}/end`, `/pause`, `/cancel` | association agence ↔ freelance | `isAuthenticated()` ⚠ |
| POST · PATCH · PUT | `~/agencies/{agencyId}/vehicles` · `~/vehicles/{vehicleId}/assign`, `/unassign`, `/maintenance`, `/maintenance/return`, `/retire` · `…/core-link`, `…/fleetman-link` · `PUT ~/agencies/{agencyId}/fleetman-link` | flotte locale et liens avec le cœur et FleetMan ; GET `~/vehicles/{vehicleId}`, `~/agencies/{agencyId}/vehicles`, `~/agencies/{agencyId}/fleetman-link` sans garde | écritures `isAuthenticated()` ⚠ |

**Demandes clients, missions, argent, conformité et supervision**

| Méthode | Route | Effet | Garde du code |
|---|---|---|---|
| GET | `~/agencies/{agencyId}/intake-requests` | demandes en attente pour le personnel | aucune |
| POST | `~/intake-requests/{intakeId}/approve`, `/reject` ; `~/agencies/{agencyId}/intake-requests/walk-in` (dépose et approuve en un appel, au guichet) | approuve (crée la mission, affecte, dépose au hub) ou rejette une demande client | `isAuthenticated()` ⚠ |
| GET · POST · PATCH | `~/agencies/{agencyId}/missions` (liste ; crée) · `~/missions/{missionId}` · `~/missions/{missionId}/assign`, `/reassign`, `/cancel`, `/reschedule` | missions d'agence | écritures `isAuthenticated()` ⚠ |
| POST · PATCH | `~/agencies/{agencyId}/billing-policies` · `~/billing-policies/{policyId}/activate`, `/archive` ; GET `~/agencies/{agencyId}/billing-policies`, `~/billing-policies/{policyId}` | politiques de facturation de l'agence | écritures `isAuthenticated()` ⚠ |
| POST · GET | `~/missions/{missionId}/invoice` (émet) · `~/agencies/{agencyId}/invoices`, `~/invoices/{invoiceId}`, `/download` | factures de mission | émission `isAuthenticated()` ⚠ |
| POST · PATCH · GET | `~/commissions` (crée) · `~/commissions/{commissionId}/validate` (`CALCULATED` → `VALIDATED`), `/pay` (**déclenche le paiement depuis le portefeuille**), `/dispute` ; GET `~/agencies/{agencyId}/commissions`, `~/deliverers/{delivererId}/commissions`, `~/commissions/{commissionId}` | commissions : décision sur de l'argent | écritures `isAuthenticated()` ⚠ ; **`/pay` mérite un motif et une entrée au journal (4 bis)** |
| GET | `~/agencies/{agencyId}/disputes[/{disputeId}]`, `~/agencies/{agencyId}/incidents[/{incidentId}]` | litiges clients et incidents de livraison de l'agence | aucune |
| GET | `~/agencies/{agencyId}/dashboard`, `~/branches/{branchId}/dashboard`, `~/agencies/{agencyId}/reports`, `~/hubs/{hubId}/reports` | tableaux de bord et rapports | aucune |

**Routes d'Agency volontairement exclues** (libre-service ou opérationnelles, aucune décision d'administration) :
`~/onboarding/applications` (dépôt, `/kernel-identity`, `/me`), `~/tracking/{code}` et `~/hubs/{hubId}/tracking/{code}`,
`~/agencies/{agencyId}/sync/*` et `~/sync/schema/duckdb`, `~/agencies/{agencyId}/intake-context`, `~/intake-requests` (soumission) et
`/api/v1/agency-registry/intake-requests/{reference}`, `~/billing/estimate`, `~/agencies/{agencyId}/claims`,
`~/agencies/{agencyId}/notifications*` et `~/notifications/{id}/read`, `~/deliverers/{id}/location` et `/availability`,
`~/missions/{id}/pickup`, `/deliver`, `/deposit-hub`, `/anomaly` (gestes du livreur), `~/hubs/{hubId}/handoffs` (création),
`/handoffs/claim-client-withdraw`, `~/hub-handoffs/{id}/confirm-client`, `~/hubs/{hubId}/parcels/deposit`,
`~/hub-parcels/{code}/withdraw`.

Compte de service : l'approbation d'agence appelle le Kernel avec le compte de service (`tnt-service`), pas avec le jeton de
l'administrateur (le Kernel refuse `organizations.create` à un jeton d'administrateur). Tant que ce compte n'a pas les droits,
`organizations.create` répond `ACCESS_DENIED` ; voir 7.5 bis.

#### Point (points relais Go-Freelancer et hubs relais du cœur)

Les routes réservées à l'administrateur sont déjà décrites en 2.1 / 2.4 (suspension, réactivation, révocation, approbation,
tarif). Compléments relevés dans le code :

| Méthode | Route | Effet | Garde du code |
|---|---|---|---|
| GET | `/api/v1/admin/tnt-go-freelancer/relay-points`, `/relay-points/{id}` | liste et fiche (statut, capacité, colis tenus, places libres) | `gofp-admin:read` |
| PUT | `/api/v1/admin/tnt-go-freelancer/relay-points/{id}/suspend`, `/activate`, `/revoke` | suspend, réactive, révoque (motif obligatoire) | `gofp-admin:manage` ; `relay:revoke` pour `/revoke` |
| PATCH | `/api/v1/gofp/relay-point-profiles/{id}/status?status=APPROVED\|REJECTED\|SUSPENDED` | approbation d'un relais en attente (seule route d'approbation) | `gofp-admin:manage` |
| GET | `/api/v1/gofp/relay-point-profiles`, `/by-status/{status}` | liste complète ; liste par statut (ex. `PENDING`) | personnel (`TNT_ADMIN`, `SUPPORT_AGENT`) |
| GET | `/api/v1/gofp/relay-point-profiles/{id}`, `/by-core-relay-point/{coreRelayPointId}` | fiche du relais | propriétaire ou personnel |
| DELETE | `/api/v1/gofp/relay-point-profiles/{id}` | suppression d'un profil de relais | personnel |
| PATCH | `/api/v1/gofp/relay-point-profiles/{id}/storage` · `/active` | dimensions du local ; ouvrir / mettre en pause | propriétaire ou personnel |
| POST | `/api/v1/gofp/relay-point-profiles/by-core-relay-point/{coreRelayPointId}/sync-owner-contact` | recopie téléphone, courriel, nom du propriétaire dans le profil | propriétaire ou personnel |
| GET · PUT | `/api/v1/gofp/relay-point-profiles/{id}/pricing` | tarif de stockage (D-196) | propriétaire, `TNT_ADMIN` ou `SUPPORT_AGENT` |
| GET · POST · DELETE | `/api/relay-points/{relayPointId}/subscription` (lecture ; **abonne : personnel seulement** ; résilie : propriétaire ou personnel), `/subscription/eligible` | abonnement du relais aux services | voir colonne Effet |
| GET | `/api/v1/geo/tenants/{tenantId}/hubs/{hubId}` | fiche d'un hub du cœur | rôles livreur, relais, `AGENCY_MANAGER`, `TNT_ADMIN` |
| PATCH | `/api/v1/geo/tenants/{tenantId}/hubs/{hubId}/occupancy` | correction manuelle de l'occupation | `RELAY_OPERATOR`, `AGENCY_MANAGER`, `TNT_ADMIN` |
| POST | `/api/v1/geo/tenants/{tenantId}/hubs/{hubId}/approve`, `/reject`, `/suspend`, `/reactivate`, `/revoke` | agrément du hub du cœur (D-141) | `relay:approve` ; `relay:revoke` |

Les hubs relais **d'une agence** (créés par `~/agencies/{agencyId}/hubs`) se pilotent par les routes Agency ci-dessus ; leur
agrément de plateforme passe par les routes `geo` de ce tableau.

#### Market

Toutes les routes d'administration de la place de marché (annonces, avis, offres de service, campagnes, commandes, contrats
marchands, demandes de devis, indicateurs) sont en **7.3 ter** (37 routes, `TNT_ADMIN`, avec la session de l'administrateur).
Les routes `/api/v1/platform/market/**` restent celles du **client de plateforme** (le BFF Market) : elles ne servent pas la
console d'administration.

#### 7.5 bis État du compte de service et du role-sync (constat du 2026-12-15)

Quatre entrées `DEAD` du role-sync (`ASSIGN_ROLE`, lisibles par `GET /api/v1/admin/role-sync-outbox/dead`) tiennent l'état de
santé du Core à `DEGRADED` : trois `401 GET /api/roles` (tenants `af1f5fb6…`, `fbd90da6…`) et une `Connection refused`
(redémarrage du Kernel). Même cause probable que le blocage de l'approbation d'agence (`ACCESS_DENIED` sur
`organizations.create`) et des e-mails (401 sur `/api/notifications/deliveries`) : le compte de service se connecte dans le
tenant `0000…0001` et n'a pas les droits de plateforme. Action côté Kernel (Savio) : voir le registre des décisions du
2026-12-15. Après correction, rejouer ou clore les entrées : `POST /api/v1/admin/role-sync-outbox/dead/supersede`.

### 7.3 quinquies Demande du 2026-12-16 : colis, recherche, listes de sélection, vues tous espaces, chat (implémentées et testées)

Règles communes de toutes les routes ci-dessous : préfixe `/api/v1/admin/**`, rôle `TNT_ADMIN`, **tous les espaces** avec un
filtre `tenantId` facultatif, pagination `page` (0) / `size` (20, **100 au plus**), clés en `snake_case`, total derrière
les filtres dans l'en-tête **`X-Total-Count`**, texte libre `q` insensible à la casse, partiel, `%` et `_` cherchés comme
des caractères. Une écriture exige un `reason` et est inscrite au journal (4 bis). Réponse au développeur de la console :
`echanges-core-admin/reponse-core-admin-2026-12-16.md`.

**Colis (D-136 : le code de suivi appartient au colis)** — module `tnt-delivery-core`, `ParcelAdminController`

| Méthode | Chemin | Effet |
|---|---|---|
| GET | `/api/v1/admin/parcels?status&trackingCode&q&tenantId&custodyHubId&disputed&page&size` | liste des colis de tous les espaces, total en `X-Total-Count` |
| GET | `/api/v1/admin/parcels/{parcelId}` | fiche : colis, livraisons, **incidents**, **litiges**, `allowed_actions` |
| GET | `/api/v1/admin/parcels/stats` | compteurs par statut |
| GET | `/api/v1/admin/parcels/support-queue?type=` | file du support : `RETURN_BLOCKED` (retours échoués au plafond), `RETURN_GUARANTEE` (garantie non traitée ou échouée ; total approximatif), `UNPUBLISHED_RETURN_DRAFT` (5.5.1) |
| POST | `/api/v1/admin/parcels/{parcelId}/actions/{action}` (corps `{"reason"}`, motif obligatoire) | `order_return`, `declare_lost`, `declare_damaged` : ce sont les décisions de l'arbitrage d'un litige, la route répond donc **409 `RESOLVE_THROUGH_DISPUTE`** avec le litige à trancher ; `allowed_actions` de la fiche dit ce qui est permis |

Les livraisons et annonces d'administration lisent le code de suivi **par le colis** (filtre `trackingCode` insensible à la casse).
Point resté ouvert : les retours **bloqués** (destruction, don) n'ont aucun statut de colis ; décision produit à prendre (réponse du 2026-12-16).

**Listes de sélection (tous espaces)**

| Chemin | Filtres | Contenu |
|---|---|---|
| `GET /api/v1/admin/roles/assignments` | `userId`, `roleCode`, `tenantId` | attributions de rôles |
| `GET /api/v1/admin/freelancer-orgs` | `q`, `status`, `kycStatus`, `tenantId` | organisations de freelances |
| `GET /api/v1/admin/tenants` | `q` | espaces |
| `GET /api/v1/admin/users` | `q` | utilisateurs (noms lisibles) |
| `GET /api/v1/tnt-tp/kyc` | `status`, `tenantId`, `thirdPartyId`, `q` | dossiers KYC (clé de stockage jamais exposée) |
| `GET /api/v1/admin/ratings` | `q`, `tenantId`, `ratedId`, `subjectKind` | avis |
| `GET /api/v1/admin/geo/hubs` · `/pois` | `q`, `tenantId`, `status` (hubs) · `verified` (points d'intérêt) | hubs et points d'intérêt |
| `GET /api/v1/admin/market/providers` | `q`, `status`, `providerType`, `tenantId` | prestataires de la place de marché |

**Vues tous espaces** : `GET /api/v1/admin/agencies` (registre des agences ; `q`, `status`, `type`, `tenantId`), `GET /api/v1/admin/disputes` (filtres `status`,
`priority`, `category`, `tenantId`, `q` = référence ou code de suivi), `GET /api/v1/admin/incidents` (`status`, `severity`, `tenantId`, `agencyId`, `q`). Les listes Go
(`freelancers`, `clients`, `relay-points`) gagnent `q` et `X-Total-Count` ; **les clés des listes Go déjà publiées restent en
`camelCase`**, la ville n'y est pas cherchable. Le registre des clients de plateforme (`/api/v1/admin/platform-clients`) gagne `q`.

**Go-Freelancer hors multi-tenant (2026-12-16)** : les fonctions métier Go (annonces, réponses, livraisons) retrouvent
leur ligne **par son identifiant**, sans tenant dans la requête ; le tenant de la ligne est celui du périmètre marché
(décision D-208, `TenantContextHolder.marketTenant()`). Aucune route nouvelle ; un administrateur voit ces objets dans les
listes tous espaces ci-dessus.

**Litiges et incidents sans tenant pour Go (D-210)** : un litige ou un incident est **enregistré sous le tenant de la livraison**
(trouvé par l'identifiant de la livraison seule) ; ses parties (demandeur et défendeur d'un litige, déclarant d'un incident)
le lisent et agissent dessus **quel que soit le tenant de leur jeton** (le tenant du corps de la requête n'a plus d'effet).
Un gestionnaire (`dispute:resolve`, `incident:manage`) reste limité au tenant de son jeton. **Un administrateur de
plateforme (`tnt:platform:admin`) lit et agit sur tous les tenants** : détail d'un litige ou d'un incident, médiation, arbitrage,
clôture, preuves ; les routes `GET /api/v1/admin/disputes` et `/incidents` listent déjà tous les espaces. La liste « mes litiges »
et « mes incidents » (sans `tenantId`) couvre tous les tenants de la personne ; `GET /api/v1/incidents` accepte désormais
`tenantId` facultatif pour un participant, obligatoire pour une liste d'agence ou une file de support.

**Chat — module `tnt-chat-core` (nouveau, couche L3)** — conversations rattachées à un contexte métier
(`contextType` + `contextId`), fil (`threadId`), messages texte et pièces jointes (références, jamais d'octets), réponses,
modification (15 min), réactions, épingles, accusés de lecture, « en train d'écrire », temps réel SSE, muet, archivage,
blocage, signalement, limite de débit (30 messages par minute), messages système, filtre de contenu, recherche et pagination
d'historique. Le produit (Go, plus tard Agency, Point relais…) fournit seulement qui peut participer
(`ChatParticipationPolicy`), les noms (`ChatAuthorDirectory`), la notification (`ChatNotifier`) ; un **service de chat externe**
se branche derrière `ChatProviderPort` (et `ChatStore`) sans changer les coreBackends. Réglages `tnt.chat.*`.
Les anciens messages de négociation Go sont **copiés** (mêmes identifiants) dans les tables du chat par le changeset
`cc1-migrate-negotiation-messages-to-chat` ; la table `gofp_negotiation_messages` est **conservée** (suppression = décision du mainteneur).

| Méthode | Chemin | Effet |
|---|---|---|
| GET | `/api/v1/admin/chat/stats` | compteurs : conversations (ouvertes, closes), messages (24 h, retirés), signalements ouverts |
| GET | `/api/v1/admin/chat/conversations?status&contextType&contextId&userId&q&page&size` | conversations de tous les contextes ; `q` cherche les identifiants, **jamais le texte des messages** |
| GET | `/api/v1/admin/chat/conversations/{id}/messages?reason=` | lecture **auditée** (`CHAT_READ`) |
| POST | `/api/v1/admin/chat/conversations/{id}/close?reason=` · `/reopen?reason=` | clore (plus d'écriture) ou rouvrir ; `CHAT_CLOSE`, `CHAT_REOPEN` |
| DELETE | `/api/v1/admin/chat/messages/{id}?reason=` | retire le texte, la ligne reste ; texte d'origine au journal (`CHAT_MESSAGE_REMOVE`) |
| GET | `/api/v1/admin/chat/reports?status&reporterId&q` | signalements de messages, ouverts d'abord |
| POST | `/api/v1/admin/chat/reports/{id}/resolve?removeMessage=&reason=` | statuer : retirer le message (RESOLVED) ou rejeter (DISMISSED) ; `CHAT_REPORT_RESOLVE` |

Les routes Go d'origine restent : `GET /api/v1/admin/tnt-go-freelancer/chats/{announcementId}/{threadUserId}?reason=` et
`DELETE /api/v1/admin/tnt-go-freelancer/chat-messages/{id}?reason=` (mêmes codes de journal, même forme de ligne).
Preuves : `ChatServiceTest`, `ChatModerationServiceTest`, `ChatHubTest`, `ChatControllerTest`, `ChatCoreWiringTest`,
`ChatPostgresIntegrationTest` (Postgres réel), `NegotiationChatMigrationIntegrationTest`, `NegotiationParticipationPolicyTest`.

### 7.4 Lacunes restantes

| # | Capacité | État |
|---|---|---|
| L1, L2 | tableau de bord et listes Go | faits (7.3) ; recherche texte `q` et total `X-Total-Count` faits le 2026-12-16 (7.3 quinquies) ; reste : abonnements actifs, revenus de commission |
| L3, L5–L10 | suppression logique, argent, portefeuille plateforme, journal, diffusion, plan des canaux, modération | **faits le 2026-12-14** (7.3 bis) |
| L4 | arbitrage des litiges et incidents | routes dans `tnt-dispute-core` et `tnt-incident-core` (5.3 / 5.4) |
| L11 | suppression d'une annonce | pas de route : l'état `CANCELLED` est le terme (traçabilité comptable) |
| — | **Agency** : gardes des routes (`isAuthenticated()` ou rien), vérification du tenant du jeton, journal et motif sur `commissions/{id}/pay` | **laissé au développeur responsable d'Agency** (le cœur n'y touche pas, 2026-12-16) ; relevé en 7.3 quater |
| — | place de marché Market : routes d'administration avec la session de l'administrateur | **faites le 2026-12-15** (7.3 ter) ; reste : lecture croisée de tous les tenants en une requête (aujourd'hui un `tenantId` à la fois) |
| — | suppression d'un **point relais** par l'administrateur | non faite : `revoke` existe (`/relay-points/{id}/revoke`) ; sa suppression logique reste à décider |
| — | modération des avis du module Go (`IRateActorUseCase`, acteur) | non faite : seul le registre d'avis de `tnt-tp-core` est modérable ; le module acteur garde ses propres moyennes |

### 7.5 Notifications : ce que l'administrateur règle et observe (D-202)

- Réglage de déploiement `tnt.notify.channels.<GENRE>` (genres `LIVE`, `INFO`, `IMPORTANT`, `CRITICAL`, `SECRET`) : liste de
  canaux Kernel séparés par des virgules, pour changer la politique sans code. Exemple : `TNT_NOTIFY_CHANNELS_CRITICAL=IN_APP,PUSH,EMAIL`.
- Les préférences par canal de chaque personne sont appliquées par le Kernel ; l'administrateur ne les contourne pas.
- Le repli SMS ne coûte qu'en cas d'échec de WhatsApp pour un message critique ; surveiller les envois SMS/WhatsApp dans
  l'historique du Kernel (`/api/notifications/deliveries`).
- Les gabarits WhatsApp (`notify.gofp.handover.*`) doivent être approuvés côté Meta par l'équipe Kernel.

**Matrice des notifications (2026-12-24, D-280 à D-287).** Les gabarits ajoutés (`notify.gofp.inbox.*`, `notify.user.*`, `notify.wallet.withdrawal.done`) sont éditables dans le catalogue i18n comme les autres ; la règle `notify.profile.created.*` (genre `INFO`, canaux `IN_APP, WEBSOCKET, EMAIL`) est modifiable et désactivable via `/api/v1/admin/notification-engine` (permission `platform-options:notify-manage`). L'écran doit montrer ces clés. Besoin d'administrateur nouveau : aucune route ni permission ajoutée.

**Émetteurs ramenés dans le moteur (2026-12-25, D-334).** Les messages aux organisations freelance (vérification, refus KYC, suspension, levée, livraison attribuée, modèle tarifaire appliqué) sont écrits à la **personne propriétaire** de l'organisation (profil OWNER, puis registre `tnt_user`), plus à l'identifiant d'organisation : ils apparaissent donc dans la boîte d'envoi (`/api/v1/admin/notification-engine`), obéissent à l'interrupteur global, aux règles par clé (`notify.freelancer_org.*`, `notify.billing.template_applied`) et au dédoublonnage. Les gabarits `fr`/`en` existants sont réutilisés (aucune clé nouvelle). Le refus KYC et la suspension sont `CRITICAL` (passent la nuit), les autres `IMPORTANT`/`INFO` ; une règle peut changer ce genre. Une organisation sans propriétaire connu ne reçoit rien (journal du consommateur). La diffusion d'administration (`/api/v1/admin/gofp/broadcast`) passait déjà par le moteur. Besoin d'administrateur nouveau : aucun.

### 7.6 Paiement externe yy-pay (`external-payment-integration.md`) — décision D-205

Lu intégralement. **Non intégré pour l'instant** (raisons dans D-205). Le jour où une agence ou un point relais vend un
article payable par la popup, le contrat à implémenter côté TiiBnTick, tel que décrit par le document, est :

1. **API article** `GET {apiBaseUrl}/{orgId}/{articleId}` : renvoie l'article (montant, devise, `planCode` ou `serviceCode`
   éventuels, URLs des deux webhooks). Le **montant ne vient jamais du front** : il est recalculé ici.
2. **Webhooks** succès et échec : en-têtes de signature de yy-pay à vérifier, **idempotence** par identifiant de paiement,
   réponse 2xx rapide, effet métier (activation du plan, crédit du portefeuille de l'organisation) rejouable sans doublon.
3. Mode `for_org` (l'organisation achète un plan/service) ou `of_org` (un client paie un service de l'organisation : yy-pay
   crédite le portefeuille de l'organisation, `ownerId = organizationId`, route Kernel `/credit` « si exposée »).
4. Section 16 du document : devis serveur, étape MFA de confirmation (step-up), `idempotency-key`.

Prérequis avant de coder : organisation enregistrée chez yy-pay, liste des articles vendus, confirmation que la route de crédit
du Kernel est exposée. Administration à prévoir : écran « Articles et ventes » (liste des paiements reçus, rejeu manuel d'un webhook).

### 7.3 sexies Diagnostic des erreurs de base de données (2026-12-19)

Besoin d'exploitation, pas une route : sur un serveur dont la base et les journaux ne sont pas accessibles, une erreur
de base répondait seulement « executeMany; bad SQL grammar [INSERT …] », sans cause. Une colonne absente (42703), une
valeur trop longue pour sa colonne (22001) et une contrainte de domaine produisent le même texte ; seul un droit
d'écriture manquant (42501) s'en distingue (« executeMany; SQL […] »).

| Réglage de plateforme | Où | Effet |
|---|---|---|
| `TNT_DIAGNOSTICS_EXPOSE_DATABASE_CAUSE` (`tnt.diagnostics.expose-database-cause`, faux par défaut) | variable d'environnement du serveur, décision de l'administrateur de la plateforme | `true` : la réponse 500 d'une erreur de base ajoute le message PostgreSQL (il nomme colonnes et tables). Réservé à un serveur de développement ; à remettre à `false` après le diagnostic. |

Toute erreur de base est désormais journalisée avec sa cause (`[Database] … SQLSTATE …`) et la réponse 500 porte toujours le
SQLSTATE (` [SQLSTATE 22001]`). À prévoir pour la console : un écran « Santé du schéma » (colonnes attendues par les
entités contre `information_schema`, changesets exécutés) pour un administrateur sans accès à la base.

### 7.3 septies Tenant unique, premier administrateur et catalogue des rôles (2026-12-19)

Besoins d'administration créés par D-211 à D-218 (plan : `architecture/chantiers/tenant-unique-et-catalogue-des-roles.md`) :

| Besoin | Qui | Détail |
|---|---|---|
| Désigner les premiers administrateurs | administrateur du déploiement | variable `TNT_FIRST_ADMIN_USER_IDS` (identifiants de comptes Kernel, deux comptes au 2026-12-20, à augmenter) ; remplace le propriétaire du tenant système ; ne se modifie que par déploiement ; la liste n'est jamais dans le dépôt |
| Entrée protégée « premier administrateur » | console, lecture seule | affichée dans le registre des administrateurs ; irrévocable par un autre administrateur ; reçoit les alertes d'attribution et de révocation (D-172) |
| Catalogue des rôles | console, lecture seule | rôle, portée, permissions, routes ; rôles propres au Kernel listés à part ; généré depuis le code, pas de route dédiée (D-218) |
| Tenant d'accueil `tnt.platform.tenant-id` (`TNT_PLATFORM_TENANT_ID`) | administrateur du déploiement | valeur de repli, aucun droit ; remplace `TNT_SYSTEM_TENANT_ID`, supprimée (2026-12-20). La changer exigerait une migration des données : aucune n'est prévue |

Pas d'écran d'abonnement : le Core ne contrôle pas l'abonnement (D-217).

### 7.x Permissions des écrans d'administration (D-179 soldée, D-219 — 2026-12-20)

Chaque route d'administration exige désormais une **permission** (`@RequirePermission`), plus un code de rôle. Elles suivent le modèle `<domaine>-admin:read` (lectures) / `<domaine>-admin:manage` (actions) et ne sont portées par **aucun rôle** : seul `TNT_ADMIN` les satisfait (le Core l'ajoute depuis le registre, jamais depuis le jeton). Domaines : `agency-admin`, `announcement-admin`, `audit-admin`, `billing-template-admin`, `chat-admin`, `delivery-admin`, `dispute-admin`, `escrow-admin`, `freelancer-org-admin`, `geo-admin`, `gofp-admin`, `i18n-admin`, `incident-admin`, `market-commerce-admin`, `market-moderation-admin`, `market-provider-admin`, `notify-admin`, `parcel-admin`, `rating-admin`, `selection-admin`, `tp-admin`. Liste exacte et porteurs : [catalogue des rôles](../architecture/catalogue-des-roles.md). Pour déléguer un écran à un autre rôle (par exemple la modération KYC au support), ajouter la permission correspondante à ce rôle dans `TntRole` : aucune route à modifier.

### 7.y Validation KYC, modération et propriété des organisations de livreurs (D-220 — 2026-12-20)

| Besoin | Qui | Écran / action | Garde |
|---|---|---|---|
| Valider les documents KYC d'un acteur | agent de support (`SUPPORT_AGENT`) ou administrateur | file KYC : valider / rejeter | `kyc:validate` |
| Relever le niveau KYC d'une organisation de livreurs (BASIC, FULL), la suspendre ou lever la suspension | agent de support ou administrateur | fiche organisation de livreurs | `freelancer-org:moderate` |
| Vérifier, activer, mettre sur liste noire une organisation de livreurs | administrateur seulement | fiche organisation de livreurs | `freelancer-org-admin:manage` |
| Agir pour le compte du propriétaire d'une organisation de livreurs (inscription, zone, invitations) | administrateur seulement | fiche organisation de livreurs | `freelancer-org-admin:manage` contourne le contrôle de propriété |

**Dépôt d'un document KYC : la convention `documentUrl = evidence:<fileId>` (2026-12-25, D-335).** `POST /api/v1/kyc/submit?actorType=…` (`ActorKycController`) exige `{documentUrl, documentType}` (deux textes non vides). Lu dans le code d'aujourd'hui (`ActorKycService.submitKyc`) : **le Core ne lit, ne valide et ne stocke ni `documentUrl` ni `documentType`** ; l'appel fait seulement passer le profil de l'acteur à `UNDER_REVIEW` (refus `KycAlreadyVerifiedException` s'il est déjà vérifié), met la personne en revue d'identité (`PersonIdentityService.onSubmitted`) et publie « KYC_SUBMITTED ». La forme `evidence:<fileId>` (`fileId` = identifiant d'un fichier déposé au Kernel, lisible par `/api/files/{fileId}`) est donc une **convention de l'appelant, non vérifiée par le Core** : le préfixe n'est ni exigé ni analysé et un `fileId` inexistant n'est pas détecté. Conséquence pour l'écran de revue : **aucune route du Core ne rend le document soumis**, l'agent ne voit que le statut ; tant que le Core ne conserve pas la référence (besoin signalé, rien construit), le fichier doit être retrouvé côté Kernel par la personne ou l'application qui l'a déposé.

Un livreur qui agit sur l'organisation d'un autre reçoit 403 : l'appelant doit être le propriétaire nommé par la requête (`FreelancerOrgAccessPolicy`). L'écran d'administration doit donc afficher le propriétaire et signaler qu'une action faite par l'administrateur l'est « pour le compte de ».

### 7.z Cartographie Yowyob Location & Maps : ce que l'administrateur règle et observe (D-226 — 2026-12-21)

| Besoin | Réglage ou signal | Où |
|---|---|---|
| Adresse du service, délais | `tnt.maas.base-url` (défaut `https://map.yowyob.com/maas-api/v1`), `connect-timeout-ms`, `read-timeout-seconds` | configuration du Core (variables `TNT_MAAS_*`) |
| Protection du quota partagé | taille du cache de tuiles (`tile-cache-mb`, 64 par défaut), durées de conservation (`tile-cache-minutes`, `style-cache-minutes`) | configuration du Core |
| Jeux de tuiles et styles relayés | listes `tile-sets` et `styles` (`basemap` seulement) ; les couches qui dépendent de l'organisation (trafic, zones de sécurité) ne sont pas offertes | configuration du Core |
| Droits du client `tibntick-backend` chez MAAS | permissions `maps:*` et quota par client : modifiés **par Savio** côté MAAS (`maas.kernel.client-permissions`, `client-quotas`) ; relèvement du quota à demander plus tard | MAAS |
| Surveillance | un 403 de MAAS (`FORBIDDEN_PERMISSION`) = permission manquante pour le client ; un 429 = quota partagé épuisé ; un 502/503 = MAAS en panne ; la référence `correlationId` est dans le message et dans le journal du Core | journal du Core |
| Distance du prix (D-227) | le Core calcule la route avec MAAS ; si MAAS est en panne, la distance est le maximum entre le chiffre du navigateur et la ligne droite (le journal porte « Route computation failed ») ; à surveiller : une hausse de ces avertissements = prix calculés sur la ligne droite | journal du Core |
| Pays et ville de repli des adresses (D-227) | `tnt.gofp.addresses.default-country` (CM), `default-city` (Yaoundé) ; l'écran peut aussi passer `country` | configuration du Core |

## Flotte, envois et colis non retirés d'un point relais POINT (D-228)

Besoins d'administration créés par ce lot (rien n'existe encore côté plateforme d'administration) :

- **Supervision des flottes de points relais** : liste des véhicules par point relais, leur état (disponible, affecté, en maintenance, hors service), leur conducteur ; mise hors service forcée d'un véhicule (litige, sinistre) avec motif tracé au journal immuable.
- **Agrément des conducteurs** : un livreur n'est conducteur d'un véhicule de point que s'il est `APPROVED` et actif ; la suspension d'un livreur devrait retirer ses affectations de véhicule (non automatique aujourd'hui : à ajouter côté Core).
- **Échéance de garde officielle des colis non retirés** : le Core connaît `relayStorageExpiresAt` par livraison mais ne l'expose pas au point relais ; à ajouter (lecture par dépôt) pour que l'écran montre l'échéance réelle et non une estimation à partir des jours gratuits de la politique de frais.
- **Contrôle d'accès des routes génériques de flotte et de `GET /api/announcements/client/{id}`** (voir D-228, points 4 et 5) : arbitrage du mainteneur à prévoir.

## Rôles POINT et Market : équipe d'un point relais, modération du Market (D-229)

Besoins d'administration créés par ce lot (rien n'existe encore côté plateforme d'administration) :

- **Supervision des équipes de points relais** : liste, par point relais, de ses membres (gestionnaires, opérateurs de guichet, chauffeurs), leur rôle, leur type de contrat (chauffeur permanent ou indépendant) et l'origine de leur appartenance (équipe ou flotte) ; retrait forcé d'un membre (litige, départ non déclaré) avec motif et trace dans le journal immuable. Aujourd'hui seuls le propriétaire et ses gestionnaires agissent, par `/api/v1/gofp/relay-point-profiles/mine/team`.
- **Désignation des modérateurs du Market** : attribuer et retirer le rôle `MARKET_MODERATOR` à un compte (permissions `market-moderation-admin:read|manage`, qui servent déjà les routes `/api/v1/admin/market/**`). Aujourd'hui l'attribution passe par `/api/v1/admin/roles/assignments`, sans écran dédié.
- **Réconciliation des rôles d'un point** : lister les membres dont l'affectation de rôle n'a pas été accordée (le Kernel injoignable au moment de l'ajout, accord « au mieux ») et la rejouer ; voir les entrées `DEAD` de la file de synchronisation des rôles que la création d'un rôle POINT a pu produire tant que le Kernel ne déclare pas les cinq nouveaux rôles.
- **Permissions propres du Market (D-231) et propriété (D-233), faites : à piloter depuis l'administration.** (a) **Mode** `tnt.market.permissions.mode` : défaut `identified` (refus réel) ; afficher, avant tout retour à `log`, ce que cela désactive. (b) **Aucune attribution de masse n'est nécessaire** : l'enrôlement se fait à la première action (prestataire connu → `MARKET_PROVIDER`, acheteur → `CLIENT`) ; prévoir toutefois, pour le cas d'un prestataire non reconnu, l'attribution compte par compte (`POST /api/v1/admin/roles/assignments`) avec une recherche de compte à partir du prestataire affiché (le Kernel ne relie pas acteur et compte : à demander). (c) **Journal des refus** : lister, par personne, les permissions refusées et les ressources d'autrui visées (aujourd'hui seulement dans les journaux du Core). (d) **Rattacher un propriétaire** à une ressource historique (annonce créée avant D-233) et **réaffecter** une ressource quand une équipe change. (e) **Administrateur du Market** : `market-commerce-admin:manage` contourne la propriété ; l'attribuer depuis l'administration. (f) **Vue des clients plateforme** (Market, Link) indiquant s'ils transmettent la personne.
- **Envois au guichet (D-230) : supervision.** Liste des envois pris au guichet par point, qui les a créés et qui a choisi/payé le livreur (aujourd'hui l'employé n'apparaît pas : le client est le propriétaire) ; **seuil de paiement** à définir (au-delà, seul le propriétaire confirme) ; journal des paiements lancés par un gestionnaire.
- **File hors ligne (D-232) :** surveillance des opérations hors ligne en échec ou en conflit (aucune vue n'existe) ; le défaut `chk_offline_op_type` est corrigé.


## Cartographie : opérations d'administration de Yowyob Location & Maps (D-236)

Disponibles pour les administrateurs de la plateforme (permission `gofp-admin:manage`) sur `/api/v1/platform/link/maas-admin/<chemin MAAS>` ; la liste exacte est sur `GET /api/v1/platform/link/maas-admin`. Aucun écran n'existe encore : à construire avec l'écran de modération.

| Besoin d'écran | Opérations MAAS |
|---|---|
| Modérer avis, photos, horaires proposés | `places/moderation/reviews/flagged`, `places/moderation/photos/pending`, `places/moderation/opening-hours/pending` et leurs `decision` |
| Valider les lieux proposés par les utilisateurs | `places/contributions/{id}/approve`, `.../reject` |
| Modérer les incidents de trafic | `moderation/pending`, `moderation/{id}/review`, `moderation/ingest` |
| Données géographiques | `geo-data/regions/{region}/ingestions`, `.../releases/latest`, `geo-data/jobs/{id}` |
| Statistiques de mobilité | `analytics/fleet/summary`, `analytics/flows`, `analytics/matrix`, `analytics/zones/{id}/frequency` |
| Zones, profils de routage, paquets hors-ligne | `geofence/zones` (POST), `routing/profiles` (POST, PUT), `offline/packages` (POST) |

## Link : défis géographiques, covoiturage de colis et réputation (D-246, D-247)

| Besoin d'administration | Où / quoi |
|---|---|
| Créer, lister et annuler un défi par zone DAO (cible de livraisons vérifiées, points, fenêtre d'au plus un an) | `POST /api/v1/platform/link/challenges`, `POST .../challenges/{id}/cancel` (permission `gofp-admin:manage`) |
| Régler le covoiturage de colis par zone : détour maximal (km, %), durée de validité d'une suggestion | règles DAO de type paramètre `POOLING_MAX_DETOUR_KM`, `POOLING_MAX_DETOUR_PERCENT`, `POOLING_VALIDITY_MINUTES` (vote des membres de la zone) |
| Seuil des colis « de valeur » exclus du covoiturage | `tnt.link-back.pooling.high-value-amount` (configuration ; montant convenu en l'absence de valeur déclarée) |
| Rayon de validation d'une remise, rayon de surveillance d'un relais | `tnt.link-back.reputation.validation-radius-meters` (500), `tnt.link-back.geofence.hub-radius-meters` (150) |
| Suivre les livraisons non vérifiées (livreur loin de l'adresse à la confirmation) | table `delivery_reputation_events` (`verified = false`) ; **écran à prévoir** : liste des remises non vérifiées par livreur |
| Voir qui est présent dans un relais | `GET .../hubs/{hubId}/presence` (permission `delivery:relay-handoff`) |

## Personnes de la plateforme : sanctions, identité vérifiée (D-257 à D-263, **décidé le 2026-12-24 ; registre, sanctions et messages au support construits côté Core le 2026-12-24, écrans à faire**)

Besoins d'administration qui naîtront de la table `tnt_user` si l'étude `docs/architecture/chantiers/tnt-user-architecture-cible.md` est validée (rien n'existe encore) :

- **Liste et recherche des personnes** (statut, identité vérifiée, date de première venue) ; fiche d'une personne avec son historique et la liste de ses profils.
- **Sanction d'une personne** : restreindre, suspendre (avec date de fin) ou bannir, avec motif obligatoire et confirmation ; levée motivée. Permissions prévues : `user:read`, `user:sanction`.
- **Revue de l'identité** : file des identités en cours de revue, décision approuver/rejeter avec motif. Permission prévue : `user-kyc:validate`.
- **Observation** : métrique des refus qui auraient eu lieu en mode « observation » avant l'activation du blocage ; interrupteur `tnt.user.gate.mode` (OFF / OBSERVE / ENFORCE).
- **Journal** : chaque action est inscrite dans le journal immuable de la plateforme d'administration et dans `tnt_user_history`.

**Routes Core disponibles (2026-12-24)**, toutes réservées à l'administrateur de la plateforme (`user:read` / `user:sanction`, accordées à aucun rôle) :
- `GET /api/v1/admin/persons?status=&identityStatus=&userId=&limit=&offset=` : liste des personnes.
- `GET /api/v1/admin/persons/{userId}` : fiche + 100 dernières lignes d'historique (le Core refuse une double action simultanée avec 409 ; la fiche porte `version`).
- `POST /api/v1/admin/persons/{userId}/sanction` `{status: RESTRICTED|SUSPENDED|BANNED, reason (3–500 car.), until (suspension, obligatoire, futur), immediate}` ; 400 (motif/date/statut), 404 (inconnue), 409 (déjà dans cet état ou modifiée entre-temps).
- `POST /api/v1/admin/persons/{userId}/lift` `{reason}` ; 409 si la personne n'est pas sanctionnée.
- `GET /api/v1/admin/persons/support-messages?onlyOpen=true` et `POST .../support-messages/{id}/handled` : boîte des messages des personnes sanctionnées (5 messages/heure/personne maximum).
- Côté personne : `GET /api/v1/users/me` (200 ; la première fois, si le filtre est à OFF, la personne est inscrite à cet appel ; **404 `PERSON_NOT_REGISTERED` seulement quand le jeton n'a pas de tenant**, ce n'est ni une sanction ni un blocage : l'application ne doit pas bloquer la personne, D-333), `POST /api/v1/users/me/support-message` (jamais bloqué). Refus du blocage : `403 {code: ACCOUNT_BANNED|ACCOUNT_SUSPENDED|ACCOUNT_RESTRICTED, reason, until, support}`.
- **Identité vérifiée (construit le 2026-12-24)** : `POST /api/v1/admin/persons/{userId}/identity` `{decision: VERIFIED|REJECTED|PENDING, reason}` (permission `user-kyc:validate`, motif obligatoire sauf pour VERIFIED ; PENDING retire une vérification) ; la file de revue se lit avec `GET /api/v1/admin/persons?identityStatus=UNDER_REVIEW`. Les validations de profil existantes (`PUT /api/v1/kyc/{actorId}/validate`) alimentent la même vérification de personne : un profil approuvé vérifie la personne, le rejet d'un autre profil ne retire jamais une vérification acquise.
- **Interrupteurs d'identité (construits le 2026-12-24)** : `GET|PUT /api/v1/admin/identity-rules` (permission `platform-options:identity-manage`), `{requireIdentityForDelivery (défaut false), deliveryEffectiveAt (optionnel, futur), requireIdentityForWithdrawal (défaut true), requireIdentityForRelayOps (défaut true), reason}` ; `GET /api/v1/admin/identity-rules/preview` donne combien de livreurs et d'opérateurs de relais seraient arrêtés aujourd'hui (à afficher avant d'activer). Chaque changement est inscrit au journal immuable (`PLATFORM_IDENTITY_RULES_CHANGED`) ; les sanctions et décisions d'identité aussi (`USER_SANCTION`, `USER_LIFT`, `USER_IDENTITY_DECISION`). Refus côté personne : `403 {code: IDENTITY_REQUIRED, scope}` sur l'acceptation d'une invitation ou d'une annonce (livrer) et sur les retraits d'argent.
- **Identité vérifiée exigée — réponse unique (D-332)** : tout refus `IDENTITY_REQUIRED` est un `403` dont le corps porte `code` et `scope` (`DELIVERY`, `WITHDRAWAL`, `RELAY_OPS`) **à la racine**, avec `message`, `path`, `status`, `error`, `timestamp` ; les deux mêmes valeurs restent sous `properties` pour les clients écrits sur l'ancienne forme. Les écrans d'administration qui montrent ce refus (journal, support) lisent la racine.
- **Interrupteur du mode du filtre de compte (construit le 2026-12-24, D-313 Q2, D-330)** : `GET|PUT /api/v1/admin/account-gate` (permission `platform-options:account-gate-manage`, aucun rôle : administrateur de la plateforme seul). `GET` rend `{mode, deploymentDefault, chosenByAdministrator, updatedAt, updatedBy, wouldBlock, blocked, registryFailures}` : le mode en vigueur (OFF / OBSERVE / ENFORCE), la valeur de déploiement `tnt.user.gate.mode` (défaut OBSERVE, qui s'applique tant qu'aucun choix n'est fait), et les compteurs **de l'instance interrogée** (refus qu'ENFORCE aurait prononcés, refus prononcés, lectures du registre en échec). `PUT {mode, reason}` : motif obligatoire (3 à 500 caractères), `400` sinon ou si le mode manque ou est inconnu ; la demande d'un mode déjà en vigueur ne change rien et n'écrit rien au journal. Chaque vrai changement est inscrit au journal immuable (`PLATFORM_ACCOUNT_GATE_MODE_CHANGED`, objet `PLATFORM_OPTIONS/account-gate`, avant/après, qui, quand, motif). Effet : immédiat sur l'instance qui reçoit le changement, au plus **15 secondes** sur les autres (le filtre lit une valeur en mémoire, jamais la base à chaque requête) ; si la base est illisible, le dernier mode connu reste en vigueur. L'écran doit demander une confirmation avant ENFORCE et avant OFF et rappeler que les refus ne frappent que les personnes restreintes, suspendues ou bannies. Réglage global au déploiement (table `administration.tnt_account_gate_setting`, une seule ligne), pas par organisation.
- **Messages envoyés aux personnes (construit le 2026-12-24, D-290)** : sanction, levée et décision d'identité préviennent la personne (boîte, live, push) et ses sessions ouvertes (flux temps réel, type `ACCOUNT_STANDING` / `ACCOUNT_IDENTITY`). Réglables dans l'écran « Notifications » existant (règles par gabarit `notify.user.standing.*` et `notify.user.identity.*` : activer, genre, canaux). Besoin ouvert : écrire au courriel d'un banni (lecture de l'adresse par compte de service).
- **Link (construit les 2026-12-24 et 2026-12-25, D-292, D-320 à D-325)** : une personne suspendue ou bannie disparaît de la carte, des recherches, des classements et des cartes déjà ouvertes (événements de retrait en direct) ; ses annonces du tableau et ses alertes en cours sont masquées (jamais supprimées), on ne lui propose ni annonce ni covoiturage et on ne la propose à personne. La levée remet tout et prévient les cartes ouvertes. Rien à faire côté administrateur. La modération de la carte (`hidden_by_admin`) reste un réglage distinct. **Besoin d'administration (non construit)** : une vue « Retenues dans Link » (table `tnt_link.person_standing_hold` : personne, niveau, depuis quand, nombre d'annonces et d'alertes masquées) pour répondre à « pourquoi ne vois-je plus cette annonce ? » sans lire la base.
- Une suspension échue est considérée active par le blocage immédiatement ; la tâche `tnt.user.suspension-lifting` (1 min) en inscrit la fin dans l'historique.

**Décidé (D-262, D-263) :**
- **Interrupteurs d'identité** (écran « Options de la plateforme ») : « identité obligatoire pour livrer » (**désactivé par défaut**, tous les profils livreurs d'un coup), « identité obligatoire pour retirer de l'argent » et « pour opérer un relais ou une organisation » (activés par défaut). Activation de « livrer » : **aperçu du nombre de livreurs concernés**, puis choix **immédiat** ou **date d'effet** ; la désactivation lève l'exigence tout de suite. Permission prévue : `platform-options:identity-manage`.
- **Sanction** : portée globale à la personne ; champ « **immédiate** » (arrêt des missions en cours, avec réaffectation manuelle signalée) ; par défaut les missions en cours se terminent.
- **Fraude** : un signalement devient une restriction de personne, levée par l'administrateur après enquête.
- **Messages au support** des personnes sanctionnées : boîte dédiée dans l'administration.
- **File de revue d'identité** ouverte à tous les livreurs dès le départ ; le badge « Identité vérifiée » est visible des clients.
- **Observation** : compteur des refus qui auraient eu lieu avant d'activer le blocage.

## Codes de remise du point relais et limite d'essais (D-269, **construit côté Core le 2026-12-24, écrans à faire**)

- **Réglages** : `GET|PUT /api/v1/admin/handover-code-rules` (permission `platform-options:handover-manage`, aucun rôle) :
  `{maxAttempts (défaut 5, de 3 à 10), blockMinutes (défaut 15, de 5 à 1440), alertThreshold (défaut 10, de 5 à 100, pas sous les
  essais), reason}`. Chaque changement est inscrit au journal immuable (`PLATFORM_HANDOVER_RULES_CHANGED`).
- **Limite d'essais** sur **toutes** les étapes à code : collecte (code de l'expéditeur), livraison directe et retrait au relais de
  destination (code du destinataire), dépôt et sortie au relais (codes du guichet). Compté par colis et par étape ; `maxAttempts`
  codes faux de suite bloquent l'étape `blockMinutes` minutes (même le bon code est alors refusé : `429 HANDOVER_CODE_BLOCKED`).
  Un bon code remet la série à zéro ; le total cumulé reste. Un code absent n'est pas compté.
- **Alerte d'administration** quand le total cumulé d'une étape atteint `alertThreshold` : une seule fois par étape ; la liste est
  `GET /api/v1/admin/handover-alerts?limit=` (permission `handover:supervise`, aucun rôle) : `{deliveryId, step, failures,
  cumulative, blockedUntil, alertedAt, lastFailureAt}` — jamais de code. Un marqueur `HANDOVER_CODE_SUSPICION` est aussi écrit
  dans les journaux du serveur.
- **Déblocage manuel** : `POST /api/v1/admin/handover-alerts/{deliveryId}/{step}/unblock` `{reason}` (`step` ∈ `PICKUP`, `DELIVERY`,
  `RELAY_DEPOSIT`, `RELAY_EXIT`, `RELAY_RETRIEVAL`) ; motif obligatoire de 3 à 500 caractères ; journalisé (`HANDOVER_UNBLOCK`) ;
  404 si aucun échec n'est enregistré pour cette étape.
- **Journal détaillé de chaque tentative (D-352, construit côté Core le 2026-12-25, écran à faire)** : une ligne immuable (la base refuse
  toute modification ou suppression) par vérification d'un code, sur les cinq étapes : `{id, occurredAt, deliveryId, tenantId, step,
  outcome (OK | WRONG_CODE | BLOCKED), actorUserId}` — **jamais** le code saisi ni le code attendu. Lecture :
  `GET /api/v1/admin/handover-alerts/journal?deliveryId=&step=&outcome=&actorUserId=&from=&to=&limit=&offset=` (permission
  `handover:supervise`, aucun rôle ; 200 lignes au plus par appel, les plus récentes d'abord). Écran à faire : fiche « supervision des
  remises » (filtres colis / étape / résultat / personne / période, lien vers le déblocage). Un code absent n'est pas une tentative.
  L'historique « code transmis par la plateforme » (D-270) est la trace `CODE_SENT` du chat du colis.
- **Codes du guichet** : `GET /api/relay-handovers/codes?relayPointId=&packetId=` (permission `delivery:relay-handoff` sur ce point,
  identité vérifiée si l'interrupteur « opérations de relais » est actif) donne au guichet le code de **dépôt** d'un colis en route
  vers ce relais (celui que l'expéditeur a choisi) et le code de **sortie** d'un colis tenu ici qui n'est pas à destination.
  La première lecture **crée** le code (D-351) : le `GET` le déclare (`issuedNow`), `GET …&issue=false` est une lecture pure et
  `POST /api/relay-handovers/codes` l'émission explicite. Le livreur ne les lit jamais : il se les fait dire et les saisit (`confirmationCode` du changement de statut). Une fois l'étape
  faite, le code est fermé et illisible. Le code de livraison du destinataire n'est plus accepté à un relais de passage
  (`409 NOT_DESTINATION_RELAY`).
- Les codes de dépôt et de sortie sont détenus par le guichet du relais ; un guichet absent laisse le dépôt en attente : file
  « dépôts en attente de guichet » visible de l'administration du point relais (écran à faire ; la liste des colis attendus
  existe : `GET /api/relay-points/mine/expected-parcels`).

**Envoi d'un code dans la messagerie du colis (LA-1, construit le 2026-12-24).** Aucune action d'administration nouvelle : l'administrateur ne lit jamais
un code (les messages « code » sont masqués partout, y compris pour la modération du chat) ; il voit seulement, dans le journal du colis, la trace
« code transmis par la plateforme » (qui, à qui, quand), et les alertes/déblocages déjà décrits ci-dessus restent sa seule intervention.
La trace est un message `SYSTEM` **structuré** (D-331) : `systemCode = CODE_SENT`, `systemParams = {kind: PICKUP|DELIVERY|DEPOSIT|EXIT}` ; le texte
français historique reste dans `content`. Les écrans d'administration (journal du colis, modération du chat) traduisent le code et ne lisent plus la phrase.

## Notifications : sobriété et supervision (D-273, construit le 2026-12-24 — API prête, écran à faire)

Permissions réservées à l'administrateur de la plateforme (aucun rôle ne les porte) : `platform-options:notify-manage` (réglages et règles),
`notify:supervise` (boîte d'envoi, rejeu, annulation, statistiques). Toute modification exige un **motif** (3 à 500 signes) et est écrite au journal
d'administration (`NOTIFY_SETTINGS_CHANGED`, `NOTIFY_RULE_CHANGED`, `NOTIFY_RULE_DELETED`, `NOTIFY_REPLAY`, `NOTIFY_CANCEL`, avec l'avant/après).
Routes sous `/api/v1/admin/notification-engine` :

- **Réglages** (`GET`/`PUT /settings`) : interrupteur global ; canaux coupés (`IN_APP`, `WEBSOCKET`, `PUSH`, `EMAIL`, `SMS`, `WHATSAPP`) ;
  plages calmes (début, fin, fuseau ; défaut 22 h–6 h, `Africa/Douala`) ; plafond par personne et par heure hors critiques (défaut 20 ; 0 = sans
  plafond) ; regroupement des rafales (seuil 3 messages du même type dans 300 s ; 0 = sans regroupement) ; fenêtre de dédoublonnage (30 s) ;
  essais maximum (6) et délai de base entre essais (30 s, doublé à chaque essai, au plus 1 h) ; alerte d'échecs (30 % sur au moins 10 messages
  en 15 min). Les messages **critiques** et les **secrets** (codes) ne sont jamais retardés, plafonnés ni regroupés.
- **Règles par événement** (`GET`/`PUT`/`DELETE /rules`) : clé exacte d'un message (`notify.gofp.chat.new_message`) ou préfixe terminé par `*`
  (`notify.link.*`) ; la plus précise l'emporte. Une règle peut couper l'événement, changer sa gravité (`LIVE`, `INFO`, `IMPORTANT`, `CRITICAL`,
  `SECRET`), remplacer ses canaux, l'autoriser pendant les plages calmes, ou fixer sa fenêtre de dédoublonnage.
- **Boîte d'envoi** (`GET /outbox?status=&limit=&offset=`) : chaque message avec son état (en attente, en cours, nouvel essai, retenu, regroupé,
  programmé, envoyé, abandonné, annulé, coupé par une règle, fusionné), le nombre d'essais, la dernière erreur, les canaux ayant accepté. **Rejeu**
  (`POST /outbox/{id}/replay`) d'un message abandonné qui a encore son contenu ; **annulation** (`POST /outbox/{id}/cancel`) d'un message pas encore
  parti. Un secret n'est **jamais stocké** : sa ligne ne porte que l'issue, il ne peut ni être consulté ni rejoué.
- **Statistiques** (`GET /stats?hours=`) : nombre par état, messages les plus fréquents, taux d'échec, dernière alarme (journal `NOTIFICATION_FAILURE_ALARM`
  et métrique `tnt.notify.failure.alarm`). Métriques `tnt.notify.outbox{outcome,kind}`.
- **Suivi des messages critiques** : au bout de 2 minutes, le journal d'envoi du Kernel est relu ; si un canal a échoué après acceptation, le message est
  renvoyé **une fois** par SMS (jamais pour un secret, qui n'a pas de contenu conservé).
- Ce qui reste à l'administrateur côté Kernel (hors Core) : abonner l'organisation par défaut au service NOTIFICATION et autoriser l'application
  (voir `canaux-notification-kernel.md`, section 7).

## Colis : frais de changement de destinataire et suppléments à régler (D-315 Q7, D-340 — **construit côté Core le 2026-12-25, écrans à faire**)

- **Réglage** : `GET|PUT /api/v1/admin/parcel-rules` (permission `platform-options:parcel-rules-manage`, aucun rôle : administrateur de la plateforme seul). `GET` rend `{recipientChangeFee, currency}` (défaut 500 XAF). `PUT {recipientChangeFee, currency, reason}` : frais de 0 à 1 000 000, devise de 3 à 8 lettres, motif obligatoire (3 à 500 caractères), `400` sinon ; journal immuable `PLATFORM_PARCEL_RULES_CHANGED` (avant/après, qui, quand, motif). Effet sous 20 secondes au plus (cache court).
- **Suppléments à régler** : `GET /api/v1/admin/recipient-change-supplements?limit=&offset=` liste les changements de destinataire faits **après la collecte** dont le frais est encore `DUE` (id, colis, besoin d'envoi, montant, devise, qui, quand, contacts avant/après **masqués**). `POST …/{id}/settle {outcome: PAID | WAIVED, reason}` : décision manuelle sur l'argent, motif obligatoire, une seule fois (`409` ensuite), journal `RECIPIENT_SUPPLEMENT_SETTLED`. Permission `parcel-supplement:manage`, aucun rôle. **Le séquestre du Kernel n'est pas utilisé** : l'écran doit dire « encaissé hors plateforme » (PAID) ou « abandonné » (WAIVED).
- **À afficher** : l'historique d'un colis (`GET /api/delivery-needs/{id}/recipient-changes`, propriétaire) est une vue du propriétaire ; l'administrateur voit la ligne dans la liste ci-dessus. Aucune vue d'ensemble des changements gratuits (avant collecte) n'est construite.
- **Tentatives et conservation** : le nombre de tentatives (défaut **2**) et la durée de conservation au relais (défaut **7 jours**, rappel la veille) se règlent déjà dans les seuils de livraison de la plateforme (`/api/v1/admin/delivery-thresholds`) ; seul le défaut a changé.
- **Rappels au destinataire d'un colis gardé au relais (D-341)** : en plus du rappel de la veille de l'échéance (seuil existant), le cœur envoie un rappel à J+1 puis J+4 après le dépôt. Les deux jours se règlent dans `GET|PUT /api/v1/admin/parcel-rules` (`firstEarlyReminderDay`, `secondEarlyReminderDay` ; défaut 1 et 4 ; 0 = aucun rappel ; 0 à 59, le premier avant le second ; champs absents = inchangés ; motif obligatoire, journal `PLATFORM_PARCEL_RULES_CHANGED`). Réglage **de la plateforme** seulement (pas de surcharge par organisation). Un changement ne déplace pas les rappels déjà planifiés (figés au dépôt). À afficher : deux champs numériques dans l'écran « règles colis ».
- **Règles du changement de lieu après la collecte (D-342)** : `GET|PUT /api/v1/admin/destination-change-rules` (permission `platform-options:parcel-rules-manage`, administrateur seul). `GET` rend `{referenceSpeedKmh, maxRoadFactor, minimumFee, consentMinutes}` (défaut 30 km/h, 2,0, 200 XAF, 30 min). `PUT` : vitesse 5 à 120, plafond 1 à 5, frais minimum 0 à 1 000 000, délai de réponse du livreur 5 à 1440 minutes, motif obligatoire (3 à 500 caractères), `400` sinon ; journal immuable `PLATFORM_DESTINATION_CHANGE_RULES_CHANGED`. Effet sous 20 secondes. Le frais est calculé par colis (km en plus × grille du livreur × état de la route) ; **la liste des suppléments à régler (ci-dessus) contient aussi ces changements de lieu** (type `ADDRESS` / `RELAY_TARGET`) : même décision manuelle `PAID` / `WAIVED`. À afficher : un écran « changement de lieu » à côté de « règles colis ». Vue d'administration en lecture seule des demandes (construite le 2026-12-25) : `GET /api/v1/admin/destination-changes?status=PENDING|ACCEPTED|REFUSED|EXPIRED|CANCELLED&limit=&offset=` (permission `parcel-supplement:manage`, administrateur seul ; plus récentes d'abord ; `400 STATUS_INVALID`).

## Corrections de l'audit du 2026-12-25 : ce que l'administrateur voit et décide (D-355 à D-357 — **construit côté Core le 2026-12-25, écrans à faire**)

Source : `docs/architecture/chantiers/audit-core-2026-12-25/` (journal des corrections : `journal-corrections.md`).

### Opérations d'administration ajoutées
| Accepter les conditions d'utilisation (MET-011) | `POST /api/v1/users/me/terms` | connecté | Réservé à la personne : version (1 à 16 caractères sans espace) et date, ligne `TERMS` dans l'historique de la personne ; la même version envoyée deux fois n'écrit rien. L'obligation d'accepter la dernière version avant une action sensible reste à décider. |

| Opération | Route Core | Permission | Remarque |
|---|---|---|---|
| Réécrire les règlements que le Kernel a libérés sans que le miroir du Core les enregistre (BIL-006) | `POST /api/v1/admin/escrows/reconcile-settlements` | `escrow-admin:manage` | Renvoie le nombre de règlements réécrits ; l'action est écrite au journal immuable (`SETTLEMENT_RECONCILE`). Une tâche périodique verrouillée (toutes les 30 min) fait la même chose seule ; le message `SETTLEMENT_RECONCILED` / `PAYMENT_UNRECORDED` est dans les journaux. |
| Voir le dossier KYC soumis par un acteur (type de pièce, référence du fichier, date, décision) (IDF-008) | `GET /api/v1/kyc/{actorId}/submissions` | `kyc:validate` | Avant, rien n'était conservé : le valideur ne voyait aucune pièce. |
| Décider un dossier KYC | `PUT /api/v1/kyc/{actorId}/validate` | `kyc:validate` | Nouvelles règles : un dossier « en examen » est vérifié ou rejeté ; un profil sans dossier ne peut pas être vérifié ; un valideur ne décide pas son propre dossier. L'écran doit montrer les pièces avant les boutons. |
| Noter un acteur par arbitrage (IDF-007) | `POST /api/v1/freelancers/{id}/rate`, `POST /api/v1/deliverers/{id}/rate` | `delivery-admin:manage` | Réservé à l'arbitrage ; le noteur est celui du jeton. Les notes des participants passent par les évaluations Go et les avis Market, qui exigent une livraison terminée. |
| Retrait d'un colis de point relais par le personnel (SEC-008) | `POST /api/v1/inventory/...` | `hub:manage` / `hub:occupancy` / `hub:read` | Le retrait n'est plus possible avec le seul code de suivi : l'acteur est celui du jeton. |
| Fournir le code de remise à la place du client (F4) | `PUT /api/v1/deliveries/{id}/pickup`, `.../complete` | `delivery-admin:manage` | Le personnel de la plateforme peut passer outre le code de remise ; l'action devrait être journalisée par l'écran. |
| Voir les cas d'argent à traiter à la main : paiement libéré sans règlement, fonds de remplacement non payé, retour non payé, dette non ouverte, séquestre sans décision, collecte en espèces non enregistrée (MET-006) | `GET /api/v1/admin/wallet-exceptions?status=OPEN` | `escrow-admin:read` | Une ligne durable par cas (type + référence : un rejeu ne la duplique pas), au lieu d'une simple ligne de journal applicatif. Écran « argent à traiter » à construire. |
| Clore un cas d'argent une fois réglé à la main | `POST /api/v1/admin/wallet-exceptions/{id}/resolve?note=…` | `escrow-admin:manage` | La note est obligatoire ; l'action est écrite au journal immuable (`WALLET_EXCEPTION_RESOLVE`) ; 404 si le cas n'existe pas ou est déjà clos. |

### Réglages et vérifications pour le DevOps (Savio) — exclus de ce chantier (D-355)

Ces points relèvent du déploiement ; le Core est prêt, la valeur se règle à l'installation.

1. **Profil Spring de production** : le document `prod` de `application.yml` n'est actif que si le profil `prod` l'est (BOOT-002, BOOT-004, BOOT-024). Vérifier `SPRING_PROFILES_ACTIVE=prod` (un seul profil) ; sinon les gardes « anonyme » et « secrets » sont muettes.
2. **Nombre de proxys de confiance** : `TNT_NETWORK_TRUSTED_PROXIES` (défaut 1). L'adresse du client est lue dans `X-Forwarded-For` en comptant depuis la droite ; mettre `0` si l'application n'est derrière aucun proxy (l'en-tête est alors ignoré), `2` derrière deux proxys. Concerne les limites de débit du suivi public, de la carte publique Link et des clés de plateforme (SEC-013, BOOT-005, REA-015).
3. **Secrets par défaut** : le secret des codes de remise (GOFPM-010, BOOT-021), le mot de passe administrateur Go par défaut (SEC-020), les identifiants par défaut de `application.yml` et le compte de démonstration inséré par migration (BOOT-028) doivent être remplacés ou supprimés avant la production.
4. **CI** : aucune CI ne lance de test et le Dockerfile affirme le contraire (BOOT-008, BOOT-026) ; hors périmètre du Core, à traiter par le DevOps.
5. **Réglages à connaître** : `tnt.billing.wallet.reconciliation-interval-ms` (30 min) et `…-initial-delay-ms` (5 min) pour le rapprochement des règlements ; limite de taille des envois média `tnt.media.max-upload-bytes` (10 Mio) ; durée maximale d'un lien de téléchargement média et des PDF de factures : 15 min.
6. **Index uniques créés seulement si les données le permettent** (BIL-009, REA-010) : les changesets `tnt-billing-invoice:004` et `agency-org:009_unique_hub_parcel_tracking_code` créent l'index unique « une facture vivante par livraison » et « un code de suivi par tenant » seulement s'il n'y a pas de doublon ; sinon ils émettent un avertissement PostgreSQL et laissent l'index absent. Après la mise à jour, vérifier que les deux index existent (`uq_tnt_invoices_delivery`, `uq_hub_parcel_tenant_tracking`) et, sinon, régler les doublons à la main puis les créer.

### Anciennes routes retirées

`/api/clients/**` et `/api/users/**` du backend Go (première génération) répondent désormais `410 Gone` : aucun écran de l'administration ne doit les appeler.

### Risque accepté : clés plateforme portant `*` (D-365)

Une clé de backend créée avec la portée `*` (défaut décidé le 2026-07-09) satisfait tout contrôle de permission des chaînes plateforme (auth, SSO, inscription, plateforme, litiges, ventes), sans utilisateur transmis. Le mainteneur a choisi de ne pas changer ce comportement le 2026-12-25 : l'écran des clients plateforme devra montrer clairement quelles clés portent `*`, pour que l'administrateur puisse les réduire à la main.

## Vague 4 de l'audit : fonctions décidées, ce que l'administrateur voit et règle (D-358 à D-385 — **en cours de construction côté Core, écrans à faire**)

Chaque ligne renvoie à la décision du registre. « Réglage » = une valeur modifiable sans déploiement, avec une ligne au journal d'administration immuable. Les routes exactes sont ajoutées ici quand chaque lot est fusionné.

| Besoin d'administration | Décision | Ce que l'administrateur fait |
|---|---|---|
| Émettre l'avoir d'une facture payée | D-358 (**construit**) | `POST /api/v1/billing/invoices/{id}/credit-note?reason=…` : un seul avoir par facture, numéro `AV-<année>-<n>`, motif obligatoire, la facture passe à `CREDITED`, ligne `CREDIT_NOTE_ISSUE` au journal. Le remboursement du client et l'écriture comptable inverse se font à partir de l'événement `InvoiceCredited` et de la liste des cas d'argent. |
| Durées de conservation, purge, export, effacement | D-359, D-375 | Voir les demandes d'export et d'effacement des personnes, les valider ou les refuser avec motif (obligation de conservation, litige ouvert), suivre le délai de 30 jours (alerte), lancer l'export ; voir ce que la purge automatique a supprimé. |
| Codes promo : campagnes de plateforme | D-360 | Créer, suspendre et clore les campagnes de plateforme ; voir l'usage par campagne ; les prestataires créent les leurs sur leurs seules offres. |
| Caisse espèces | D-361 | Régler le seuil d'écart (500 XAF) et le délai de reversement (48 h) ; voir les clôtures, les écarts et les dettes créées ; traiter les alertes de retard. |
| Synchronisation hors ligne | D-362 | Aucune action ; permission de tirer un delta (voir la liste des permissions quand le lot est fusionné). |
| Gardes Agency | D-363 | Aucune action ; les accès refusés apparaissent comme 403/404. |
| Vérification d'identité portée par la personne | D-364 | La file de revue d'identité existante reste la seule ; le valideur doit être une autre personne que le demandeur. |
| Clés de backend portant `*` | D-365 | Voir quelles clés portent `*` (risque accepté). |
| Rémunération du relais et de l'agence | D-367 | Régler la part d'agence (défaut 10 %) ; voir les frais de garde et pénalités de retard dus aux relais et les règlements non payés. |
| Valeur déclarée et plafond d'indemnisation | D-368 | Régler le plafond d'indemnité (50 000 XAF) et le seuil de valeur déclarée exigeant une identité vérifiée (100 000 XAF). |
| Rapprochement Core ↔ Kernel, relevés | D-369 | Voir les écarts du contrôle quotidien (cas d'argent), télécharger les relevés mensuels par relais/agence/livreur, voir les relances de règlements non payés (7 jours). |
| Preuves de livraison | D-371 | Interrupteur « preuve obligatoire » (défaut désactivé) ; lire les preuves d'une livraison avec motif (chaque lecture est écrite au journal d'accès) ; les preuves d'un litige ouvert sont gelées. |
| Market : séquestre, commission, remboursement | D-372 | Régler le taux de commission (10 %) ; arbitrer un remboursement contesté ; voir les séquestres Market en cours. |
| Contre-remboursement et annulation | D-373 | Régler le plafond de contre-remboursement (200 000 XAF) et le taux de frais d'annulation (20 %). |
| Horaires des relais, notifications de matching | D-374 | Régler le plafond de livreurs notifiés par offre (10) ; le personnel d'un relais peut passer outre un horaire avec motif. |
| Droits des personnes, journal d'accès, registre des traitements | D-375, D-376 | File des demandes de droits ; journal immuable des lectures de pièces d'identité, de contacts et de preuves ; registre des traitements dans `docs/`. |
| Conditions d'utilisation | D-377 | Publier la version courante ; voir combien de personnes l'ont acceptée ; une action sensible sans acceptation répond 403 `TERMS_REQUIRED`. |
| Journal d'administration indisponible | D-378 | Les actions sensibles échouent en 503 tant que le journal ne peut pas être écrit : surveiller l'état du journal. |
| Relais plein | D-379 | Voir les relais à plus de 90 % ; le personnel peut forcer un dépôt avec motif. |
| Profils légaux par pays | D-381 | Créer et modifier le profil d'un pays (intitulé et format de l'identifiant fiscal, taux de TVA, décimales de la devise, mentions de pied de facture, devise par défaut) ; un pays sans profil facture sans TVA et le signale. |
| Indicateurs et exports comptables | D-384 | Tableau d'indicateurs par période et organisation ; exports CSV des factures, avoirs et règlements. |
| Version des conditions, jeton Kernel, proxy RH | D-382 | Aucune action ; le contrôle de l'émetteur et de l'audience du jeton est livré désactivé, à activer par le DevOps avec Savio. |


### Routes construites et fusionnées le 2026-12-25 (lots des agents, D-366)

Toutes journalisées dans le journal d'administration immuable ; **aucune permission ni aucun rôle nouveau** (les routes réutilisent des permissions existantes). Écrans à faire.

| Écran | Route(s) | Permission | Contenu |
|---|---|---|---|
| Règles d'argent | `GET\|PUT /api/v1/admin/money-rules` | `escrow-admin:read\|manage` | Six réglages : seuil d'écart de caisse (500), délai de remise (48 h), part d'agence (10 %), plafond du contre-remboursement (200 000), frais d'annulation (20 %), relance des impayés (7 j). Motif obligatoire ; journal `PLATFORM_MONEY_RULES_CHANGED`. |
| Caisses des livreurs | `GET /api/v1/admin/cash-closures`, `GET …/expected?courierActorId=`, `POST /api/v1/admin/cash-closures` | `escrow-admin:read\|manage` | Voir l'attendu, compter et clôturer pour un livreur ; écart sous le seuil = noté, au-dessus = dette au nom du livreur + cas `CASH_VARIANCE`, excédent = `CASH_SURPLUS`. |
| Règlements impayés | `GET /api/v1/admin/settlements/unpaid` (filtres `type`, `olderThanDays`), `POST /api/v1/admin/settlements/{id}/mark-paid?note=` | `escrow-admin:read\|manage` | Note obligatoire ; journal `SETTLEMENT_MARK_PAID`. |
| Relevés | `GET /api/v1/admin/statements`, `GET /api/v1/admin/statements.csv` (`partyId`, `month=YYYY-MM`) | `wallet:read` | Relevés mensuels par relais, agence ou livreur. |
| Contrôle Core ↔ Kernel | `POST /api/v1/admin/reconciliation/run` | `escrow-admin:manage` | Lancement manuel du contrôle quotidien (03:30). |
| Cas d'argent — nouveaux types | écran « cas d'argent » existant | `escrow-admin:read\|manage` | `CASH_VARIANCE`, `CASH_SURPLUS`, `CASH_REMIT_OVERDUE`, `RECONCILIATION_ESCROW\|CASH\|SETTLEMENT`, `UNPAID_SETTLEMENT`, `CANCELLATION_FEE_PAYOUT` (payer le livreur à la main), `COD_NOT_COLLECTED`. La résolution d'un cas demande le journal (503 sinon). |
| Dettes | `POST /api/v1/billing/debts/{id}/assign`, `POST /api/v1/billing/debts/{id}/write-off` | `wallet:admin` | Motif ≥ 10 caractères ; journal `DEBT_ASSIGN`, `DEBT_WRITE_OFF`. |
| Règlement manuel de séquestre | routes existantes d'administration du séquestre | `escrow-admin:manage` | Motif ≥ 10 caractères (400 `ADMIN_REASON_TOO_SHORT`) ; 503 `ADMIN_JOURNAL_UNAVAILABLE` sans journal. |
| Avoir | `POST /api/v1/billing/invoices/{id}/credit-note?reason=` | personnel | D-358 (voir ci-dessus). |
| Règles d'exploitation livraison | `GET\|PUT /api/v1/admin/delivery-ops-rules` | `platform-options:parcel-rules-manage` | `{proofRequired, matchingMaxNotified (1–200), compensationCap, declaredValueIdentityThreshold, currency, reason}`, motif 3–500 caractères. |
| Horaires et fermetures des relais (vue administrateur) | `GET\|PUT /api/v1/geo/relays/{relayId}/schedule`, `GET\|POST /api/v1/geo/relay-closures`, `DELETE /api/v1/geo/relay-closures/{id}` | `relay:approve` | Une fermeture sans `relayId` = jour férié de toute la plateforme. |
| Règles Market | `GET\|PUT /api/v1/admin/market-rules` | `market-commerce-admin:read\|manage` | Taux de commission (0 à 0,5, défaut 0,10), jours d'expiration des devis (1 à 90, défaut 7), motif 3–500 ; journal `PLATFORM_MARKET_RULES_CHANGED`. |
| Remboursements Market | `GET /api/v1/admin/market/orders/refund-requests`, `POST /api/v1/admin/market/orders/{id}/refund-ruling` (`{grant, reason}`) | `market-commerce-admin:read\|manage` | Arbitrer une demande refusée par le prestataire ou sans décision ; journal `MARKET_REFUND_GRANT\|DENY`. |
| Conditions d'utilisation | `GET\|PUT /api/v1/admin/terms` | `platform-options:account-gate-manage` | Version courante ; nombre de personnes l'ayant acceptée. |

**Journal des dérogations du personnel d'un relais (route ajoutée le 2026-12-30)** : `GET /api/v1/geo/relay-overrides?relayId=&limit=` (permission `relay:approve`, 200 lignes au plus, les plus récentes d'abord) ; chaque ligne : relais, type (`CLOSED` ou plein), opération (`DEPOSIT` / `WITHDRAWAL`), auteur, motif, date. Écran à faire dans l'administration.

**Actions journalisées nouvelles** (à lister dans l'écran du journal) : `PLATFORM_CLIENT_CREATE\|UPDATE`, `PLATFORM_KEY_ISSUE\|ROTATE\|REVOKE`, `PLATFORM_SCOPES_REPLACE`, `FREELANCER_ORG_VERIFY\|SUSPEND\|BLACKLIST` (l'administrateur est désormais celui du jeton), `DEBT_ASSIGN`, `DEBT_WRITE_OFF`, `SETTLEMENT_MARK_PAID`, `PLATFORM_MONEY_RULES_CHANGED`, `PLATFORM_MARKET_RULES_CHANGED`, `PLATFORM_TERMS_VERSION_CHANGED`, `MARKET_REFUND_GRANT\|DENY`, `CREDIT_NOTE_ISSUE`.

**Réglages d'exploitation hors écran** (DevOps) : `tnt.auth.jwt.enforce-issuer-audience` / `expected-issuer` / `expected-audience` (SEC-012, livré désactivé) ; `tnt.kernel.proxy.max-body-bytes` (1 Mio) et `tnt.kernel.proxy.timeout-ms` (20 000) ; `tnt.sync.scope-backfill-initial-delay` / `scope-backfill-interval` ; `tnt.rate-limit.store` (`auto\|redis\|memory`) ; `tnt.platform-gateway.rate-limit.*` ; `tnt.market.quote-expiry.cron` ; `tnt.delivery.proof.retention-days` ; règles d'alerte `tnt-bootstrap/docker/prometheus/alerts.yml` à brancher sur l'outil d'alerte réel (compteurs `tnt.wallet.exceptions.total{type,stored}`, `tnt.disputes.opened.total{cause}`).

**Encore à construire côté Core (lots suivants)** : D-359 (purges de conservation), D-375 (file des demandes d'export et d'effacement), D-376 (journal d'accès aux lectures sensibles), D-381 (profils légaux par pays), D-384 (indicateurs et exports CSV), D-380 (événements transactionnels).

### Profils légaux par pays (D-381, construit le 2026-12-30)

Écran « Facturation › Profils légaux » : liste des pays (`GET /api/v1/admin/legal-profiles`) avec, pour chacun, l'intitulé de l'identifiant fiscal (NIU, NIF, IFU…), le nom, le code et le taux de TVA, la devise par défaut, le pied de facture et le drapeau **confirmé**. Création ou changement par pays : `PUT /api/v1/admin/legal-profiles/{pays}` (permission `admin:settings`), avec un **motif de 10 caractères au moins** (journalisé). Seul le Cameroun est amorcé « confirmé » ; les autres pays amorcés (Gabon, Congo, Tchad, Centrafrique, Guinée équatoriale, Côte d'Ivoire, Sénégal, Mali, Burkina Faso, Bénin, Togo, Niger, Nigeria, Kenya) sont **à faire confirmer par la comptabilité** du pays avant la production : l'écran doit les montrer comme tels. Un pays sans profil est facturé **sans TVA** et la facture le dit.

### Indicateurs et exports comptables (D-384, construit le 2026-12-30)

- **Tableau d'indicateurs** : `GET /api/v1/admin/indicators?from&to&organizationId` (permission `report:read`, période de 366 jours au plus, 30 derniers jours par défaut). Livraisons (créées, livrées, échouées, annulées, taux d'échec, ponctualité = livrées au plus tard à la fin de fenêtre ou à l'heure estimée), chiffre d'affaires encaissé par devise (factures payées sur la période), dettes ouvertes, règlements impayés (nombre et montant) et cas d'argent ouverts. Les trois derniers sont l'état courant du locataire, pas limité à la période ni à l'organisation (le Core l'écrit dans le champ `note`). Les demandes d'effacement en attente s'ajouteront avec D-375.
- **Exports CSV** (permission `report:export`) : `GET /api/v1/admin/exports/{invoices|credit-notes|settlements}.csv?from&to`, 10 000 lignes au plus (`X-Has-More: true` si la période en contient davantage : la réduire), cellules protégées contre l'exécution comme formule par un tableur.

### Demandes de droits des personnes : export et effacement (D-375, construit le 2026-12-30)

- **La personne** : `POST /api/v1/users/me/data-requests {kind: EXPORT|ERASURE}` (une demande en attente par type, sinon 409), `GET /api/v1/users/me/data-requests`, `GET /api/v1/users/me/data-requests/{id}/export` (JSON, seulement pour sa propre demande d'export acceptée).
- **L'administrateur** (file « Droits des personnes ») : `GET /api/v1/admin/data-requests?status=` (permission `user:read`, échéance la plus proche d'abord, drapeau **en retard** après 30 jours), `POST /api/v1/admin/data-requests/{id}/decision {approve, note}` (permission `user:sanction`, **motif de 10 caractères au moins**, obligatoire aussi pour un refus : litige ouvert, obligation de conservation).
- **Ce que l'export contient** : compte, historique des décisions, messages au support, langue, appareils, fichiers (métadonnées), règlements. **Ce que l'effacement fait dans le Core** : supprime les messages au support, la langue et les appareils ; marque les fichiers pour retrait (leur expiration les fait purger, voir D-359). **Ce qu'il garde** (dit dans le résultat) : le journal des décisions (append-only), les factures, avoirs et règlements (comptabilité), le journal d'administration. **Ce qu'il ne fait pas** : le compte du Kernel (nom, e-mail, téléphone) doit être effacé côté Kernel ; les profils métier Go/Agency/Point relais et les adresses ne sont pas encore parcourus (à brancher par module).
- Les indicateurs (`/api/v1/admin/indicators`) donnent le nombre de demandes en attente et en retard.
- **Étendu le 2026-12-30 (D-401)** : l'export et l'effacement couvrent aussi le propriétaire de point relais et son équipe, la candidature d'agence, le personnel d'agence retrouvé par l'adresse ou le téléphone, et les carnets d'adresses. **Restent à faire par l'administrateur après un effacement accepté** : purger les pièces d'identité d'une candidature d'agence (objets stockés, le Core n'en supprime que le texte) et vérifier un éventuel personnel d'agence enregistré sous un autre contact. Le résultat de l'effacement liste ces étapes manuelles (`manualSteps`).

### Journal des lectures sensibles et registre des traitements (D-376, construit le 2026-12-30)

Le personnel qui ouvre une pièce sensible laisse une ligne dans le **journal d'administration immuable** déjà consultable (`GET /api/v1/admin/audit?action=…`, permission `audit-admin:read`) : `READ_KYC_SUBMISSIONS` (pièces d'identité d'une personne), `READ_DELIVERY_PROOF` (preuve d'une livraison lue par le personnel litiges ou support) et `READ_EVIDENCE_LINK` (lien d'un fichier de preuve obtenu par le personnel). L'écran du journal doit proposer ces trois actions comme filtre. Le registre des traitements pour le DPO est dans `docs/registre-des-traitements.md`. Restent à tracer avec leur écran : le téléphone du destinataire dans le détail d'une livraison et les profils métier.

### Conservation des données (D-359, construit le 2026-12-30)

Aucun écran : la purge tourne seule chaque jour à 04:15. Ce que l'administrateur doit savoir : les factures et avoirs de plus de 10 ans et les pièces d'identité décidées il y a plus de 5 ans sont supprimés ; chaque passage qui supprime quelque chose laisse une ligne `RETENTION_PURGE` dans le journal d'administration (filtre à proposer dans l'écran du journal). Le journal d'administration lui-même n'est jamais purgé par l'application. Les durées se règlent par la configuration du déploiement (`tnt.retention.invoices-years`, `tnt.retention.kyc-years`, `tnt.retention.cron`).

### Images des points relais et des véhicules d'agence (D-403, construit le 2026-12-31)

Les images d'un point relais (six au plus) sont montrées à tous les visiteurs par la recherche publique (D-402) : le personnel doit pouvoir **retirer une image inappropriée** d'un point relais. La route existe déjà et accepte le personnel : `DELETE /api/v1/gofp/files/relay-points/{id}/photos/{nomDuFichier}` (le personnel d'administration passe la garde « propriétaire ou personnel ») ; l'écran de fiche d'un point relais doit afficher les six images avec un bouton « Retirer » (motif conseillé, à journaliser côté administration : la route ne laisse pas encore de ligne dans le journal d'administration). Les images d'un véhicule d'agence ne sont vues que par les membres de l'agence : aucun écran d'administration requis pour l'instant.
