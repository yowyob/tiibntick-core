# Permissions retirées, ajoutées et renommées (D-179, D-219, D-220, 2026-12-20)

> Journal de ce que le traitement des écarts du catalogue des rôles a changé. Le catalogue lui-même (`catalogue-des-roles.md`) est généré ; ce fichier garde la **trace des suppressions** pour pouvoir les rétablir (`git log -S"<permission>"`).

## 1. Permissions retirées (16)

Critère : déclarée dans `TntPermission` et portée par des rôles, mais **exigée par aucune route, aucun service, aucun contrôle par code** (`hasPermission`), et absente des gabarits de rôles du catalogue d'administration. Les retirer ne change l'accès à aucune route. Elles disparaissent de `TntPermission`, des définitions de `TntRole` (le Kernel est resynchronisé au démarrage par `TntRoleInitializationService`) et, pour trois d'entre elles, du `TntPermissionCatalog`.

| Permission | Constante | Rôles qui la portaient | Retirée aussi du catalogue d'administration |
|---|---|---|---|
| `admin:govern` | `ADMIN_GOVERN` | `ORG_ADMIN` | non (absente) |
| `announcement:delete` | `ANNOUNCEMENT_DELETE` | `CLIENT` | non (absente) |
| `delivery:return` | `DELIVERY_RETURN` | `AGENCY_MANAGER` | non (absente) |
| `inventory:read` | `INVENTORY_READ` | `AGENCY_MANAGER`, `ORG_ADMIN` | non (absente) |
| `inventory:write` | `INVENTORY_WRITE` | `AGENCY_MANAGER`, `ORG_ADMIN` | non (absente) |
| `mission:cancel` | `MISSION_CANCEL` | `AGENCY_MANAGER`, `BRANCH_MANAGER` | non (absente) |
| `mission:dispute` | `MISSION_DISPUTE` | — (aucun) | non (absente) |
| `mission:read` | `MISSION_READ` | `AGENCY_MANAGER`, `BRANCH_MANAGER`, `PERMANENT_DELIVERER`, `FREELANCER`, `RELAY_OPERATOR`, `AGENCY_HUB_OPERATOR`, `SUPPORT_AGENT`, `MEDIATOR`, `ORG_ADMIN` | non (absente) |
| `mission:reassign` | `MISSION_REASSIGN` | `AGENCY_MANAGER`, `BRANCH_MANAGER` | non (absente) |
| `product:read` | `PRODUCT_READ` | `AGENCY_MANAGER`, `ORG_ADMIN` | non (absente) |
| `product:write` | `PRODUCT_WRITE` | `AGENCY_MANAGER`, `ORG_ADMIN` | non (absente) |
| `settings:read` | `SETTINGS_READ` | `AGENCY_MANAGER`, `ORG_ADMIN` | non (absente) |
| `settings:write` | `SETTINGS_WRITE` | `AGENCY_MANAGER`, `ORG_ADMIN` | non (absente) |
| `billing:post` | `BILLING_POST` | `AGENCY_MANAGER` | oui |
| `media:delete` | `MEDIA_DELETE` | — (aucun) | oui |
| `payment:refund` | `PAYMENT_REFUND` | — (aucun) | oui |

Pour en rétablir une : réajouter la constante dans `TntPermission`, la remettre dans les rôles voulus de `TntRole`, et **l'exiger quelque part** (sinon `RoleCatalogueDocumentTest` échoue : il interdit toute permission déclarée mais jamais vérifiée).

## 1 bis. Permissions retirées par D-220 (18)

Retirées partout (`TntPermission`, `TntRole`, catalogue d'administration `TntPermissionCatalog`, gabarits `TntRoleTemplateRegistry`, registre `bootstrap` déprécié, tests qui les figeaient) parce que **aucun code ne les vérifiait**. Les appliquer sur des routes ouvertes à tout compte authentifié aurait exclu les comptes sans rôle TiiBnTick (un compte neuf n'en a pas avant la création de son profil). Aucun frontend du dossier n'en lit : le seul contrat qui cite `delivery:read` (Yowlink Fleetman, « planned ») parle de portées de clients de plateforme, un système distinct qui n'utilise pas `TntPermission`.

| Permission | Anciens titulaires |
|---|---|
| `actor:suspend` | `AGENCY_MANAGER`, `ORG_ADMIN` |
| `admin:audit` | `AGENCY_MANAGER`, `SUPPORT_AGENT`, `ORG_ADMIN` |
| `admin:roles` | `AGENCY_MANAGER`, `ORG_ADMIN` |
| `admin:users` | `AGENCY_MANAGER`, `ORG_ADMIN` |
| `announcement:read` | `AGENCY_MANAGER`, `BRANCH_MANAGER`, `FREELANCER`, `CLIENT` |
| `delivery:proof` | `PERMANENT_DELIVERER`, `FREELANCER`, `RELAY_OPERATOR`, `AGENCY_HUB_OPERATOR` |
| `delivery:read` | `AGENCY_MANAGER`, `BRANCH_MANAGER`, `PERMANENT_DELIVERER`, `FREELANCER`, `RELAY_OPERATOR`, `AGENCY_HUB_OPERATOR`, `CLIENT`, `SUPPORT_AGENT`, `MEDIATOR`, `ORG_ADMIN` |
| `delivery:track` | mêmes dix rôles que `delivery:read` |
| `freelancer:read` | `FREELANCER` |
| `geo:read` | `AGENCY_MANAGER`, `BRANCH_MANAGER`, `PERMANENT_DELIVERER`, `FREELANCER`, `RELAY_OPERATOR`, `AGENCY_HUB_OPERATOR`, `CLIENT` |
| `media:read` | `AGENCY_MANAGER`, `BRANCH_MANAGER`, `PERMANENT_DELIVERER`, `FREELANCER`, `RELAY_OPERATOR`, `AGENCY_HUB_OPERATOR`, `CLIENT`, `SUPPORT_AGENT`, `MEDIATOR` |
| `media:upload` | `AGENCY_MANAGER`, `BRANCH_MANAGER`, `PERMANENT_DELIVERER`, `FREELANCER`, `RELAY_OPERATOR`, `AGENCY_HUB_OPERATOR`, `CLIENT`, `MEDIATOR` |
| `mission:create` | `AGENCY_MANAGER`, `BRANCH_MANAGER` |
| `org:admin` | `ORG_ADMIN` |
| `route:read` | `AGENCY_MANAGER`, `PERMANENT_DELIVERER`, `FREELANCER`, `CLIENT` |
| `relay:read`, `relay:write`, `relay:operate` | `RELAY_OPERATOR`, `AGENCY_HUB_OPERATOR` (devenues non vérifiées quand `HubRelaisService` s'est aligné sur `hub:*`, section 6) |

Effet sur les comptes : **aucune route n'est concernée** (aucune ne les exigeait). Les rôles recopiés dans le Kernel sont réconciliés au démarrage (`TntRoleInitializationService`) : les permissions retirées disparaissent des copies. Le catalogue d'administration passe de 89 à 73 permissions attribuables.

Les tests qui figeaient `geo:read`, `route:read`, `freelancer:read`, `media:*` et `delivery:*` dans `TntProfileRolePermissionsTest` (« ce dont les écrans ont besoin ») ont été retirés avec elles ; `delivery:cancel` est conservée (la route `delivery:cancel-order` est distincte, section 2).

## 2. Permissions examinées puis conservées

- `geo:read` et `route:read` : conservées un temps parce que `TntProfileRolePermissionsTest` les figeait ; retirées ensuite avec les autres par D-220 (section 1 bis).
- `delivery:cancel` : reste portée par `FREELANCER` (même test). La route d'annulation d'une livraison (client ou agence) n'utilise donc pas `delivery:cancel` mais la nouvelle permission `delivery:cancel-order` (portée par `CLIENT` et `AGENCY_MANAGER`) : réutiliser `delivery:cancel` aurait laissé un livreur annuler n'importe quelle livraison.

## 3. Permissions ajoutées

### 3.1 Permissions de routes (remplacent les anciens `hasRole`)

Chacune est portée par les rôles qui pouvaient appeler la route (le rôle `TNT_ADMIN` les porte toutes par `*`). Les rôles `FREELANCER_OWNER` et `FREELANCER_SUB` n'étaient pas des rôles TiiBnTick et aucun jeton ne les portait : ils ne sont plus cités nulle part.

| Permission | Rôles qui la portent |
|---|---|
| `deliverer:read` | `AGENCY_MANAGER`, `BRANCH_MANAGER` |
| `delivery:cancel-order` | `AGENCY_MANAGER`, `CLIENT` |
| `delivery:fail` | `AGENCY_MANAGER`, `PERMANENT_DELIVERER`, `FREELANCER` |
| `delivery:list-courier` | `AGENCY_MANAGER`, `PERMANENT_DELIVERER`, `FREELANCER` |
| `delivery:list-sender` | `AGENCY_MANAGER`, `CLIENT`, `SUPPORT_AGENT` |
| `delivery:list-status` | `AGENCY_MANAGER`, `BRANCH_MANAGER` |
| `delivery:relay-handoff` | `PERMANENT_DELIVERER`, `FREELANCER`, `RELAY_OPERATOR` |
| `delivery:view-ops` | `AGENCY_MANAGER`, `BRANCH_MANAGER`, `PERMANENT_DELIVERER`, `FREELANCER` |
| `freelancer-org:assign` | `AGENCY_MANAGER` |
| `freelancer-org:join` | `FREELANCER` |
| `freelancer-org:moderate` | aucun (administrateur seulement) |
| `freelancer-org:owner` | aucun (administrateur seulement) |
| `freelancer-org:read` | `AGENCY_MANAGER` |
| `freelancer-org:search` | `AGENCY_MANAGER`, `CLIENT` |
| `freelancer:associate` | `FREELANCER` |
| `freelancer:list` | `AGENCY_MANAGER` |
| `geofence:check` | `AGENCY_MANAGER`, `PERMANENT_DELIVERER`, `FREELANCER` |
| `hub:manage` | `AGENCY_MANAGER` |
| `hub:occupancy` | `AGENCY_MANAGER`, `RELAY_OPERATOR` |
| `hub:read` | `AGENCY_MANAGER`, `BRANCH_MANAGER`, `RELAY_OPERATOR`, `AGENCY_HUB_OPERATOR` |
| `hub:search` | `AGENCY_MANAGER`, `PERMANENT_DELIVERER`, `FREELANCER`, `RELAY_OPERATOR` |
| `kyc:validate` | aucun (administrateur seulement) |
| `location:update` | `PERMANENT_DELIVERER`, `FREELANCER` |
| `mission:release` | `AGENCY_MANAGER`, `BRANCH_MANAGER`, `PERMANENT_DELIVERER` |
| `notification:preferences` | `PERMANENT_DELIVERER`, `FREELANCER`, `CLIENT` |
| `notification:read` | `PERMANENT_DELIVERER`, `FREELANCER`, `CLIENT`, `SUPPORT_AGENT` |
| `notification:send` | `AGENCY_MANAGER`, `BRANCH_MANAGER`, `SUPPORT_AGENT` |
| `notification:support` | `SUPPORT_AGENT` |
| `poi:manage` | `AGENCY_MANAGER` |

### 3.2 Écrans d'administration `<domaine>-admin:read|manage`

Portées par aucun rôle : seul `TNT_ADMIN` (`*`) les satisfait. Cela inclut `gofp-admin:read` et `gofp-admin:manage`, qui étaient exigées par 7 contrôleurs Go-Freelancer mais jamais déclarées (analyse : ni inutiles ni redondantes — c'est l'instance Go du même modèle ; `manage` n'implique pas `read`, un rôle délégué doit porter les deux ou `gofp-admin:*`).

`agency-admin:read`, `announcement-admin:manage`, `announcement-admin:read`, `audit-admin:read`, `billing-template-admin:manage`, `billing-template-admin:read`, `chat-admin:manage`, `chat-admin:read`, `delivery-admin:manage`, `delivery-admin:read`, `dispute-admin:read`, `escrow-admin:manage`, `escrow-admin:read`, `freelancer-org-admin:manage`, `freelancer-org-admin:read`, `geo-admin:read`, `gofp-admin:manage`, `gofp-admin:read`, `i18n-admin:manage`, `incident-admin:read`, `market-commerce-admin:manage`, `market-commerce-admin:read`, `market-moderation-admin:manage`, `market-moderation-admin:read`, `market-provider-admin:read`, `notify-admin:manage`, `notify-admin:read`, `parcel-admin:manage`, `parcel-admin:read`, `rating-admin:manage`, `rating-admin:read`, `selection-admin:read`, `tp-admin:read`

### 3.3 Permissions déjà exigées par des services mais jamais déclarées

- `administration:permissions:read`, `administration:roles:read`, `administration:roles:write`, `administration:settings:read`, `administration:settings:write` (autorités fines de l'administrateur, `PlatformAdminAuthorities`) : déclarées ; conséquence voulue : un jeton qui les porterait sans être administrateur est désormais rejeté comme falsifié.
- `invoice:cancel` (`InvoiceService#cancel`) : déclarée, portée par aucun rôle (administrateur seulement, comme avant).

## 4. Vocabulaire non appliqué : réglé par D-220

Les 15 permissions qui restaient déclarées sans être vérifiées (`actor:suspend`, `admin:audit`, `admin:roles`, `admin:users`, `announcement:read`, `delivery:proof`, `delivery:read`, `delivery:track`, `freelancer:read`, `geo:read`, `media:read`, `media:upload`, `mission:create`, `org:admin`, `route:read`) sont **retirées** (section 1 bis), avec le catalogue et les gabarits. `RoleCatalogueGenerator.LEGACY_CATALOGUE_VOCABULARY` est vide : une permission déclarée mais jamais vérifiée fait de nouveau échouer `RoleCatalogueDocumentTest`.

Hors périmètre, constaté : les gabarits de rôles du catalogue d'administration (`TntRoleTemplateRegistry`) citent encore des permissions qui n'existent pas dans `TntPermission` (`delivery:write`, `delivery:dispatch`, `freelancer:mission:take`, `announcement:write`…). Elles ne sont vérifiées nulle part ; non traité ici.

## 5. Gardes de services renommés (même effet qu'avant)

| Ancienne exigence (jamais déclarée) | Nouvelle exigence | Effet |
|---|---|---|
| `freelancer_org:write` (inscription, soumission, invitations, capacités, zones, nom commercial, acceptation) | `freelancer-org:owner` | inchangé : administrateur seulement |
| `freelancer_org:admin` (suspension, réactivation) | `freelancer-org:moderate` | inchangé : administrateur seulement |
| `freelancer_org:admin` (vérification, mise sur liste noire, activation) | `freelancer-org-admin:manage` | inchangé |
| `freelancer_org:write` (KYC basique / complet) | `freelancer-org:moderate` | inchangé |
| `freelancer:approve`, `freelancer:write` (`FreelancerOrgAdminService`) | `freelancer-org:moderate` | inchangé |
| `administration:govern:organizations` | `freelancer-org-admin:read` | inchangé |
| `freelancer_org:read` (lectures, recherche) | `freelancer-org:read`, `freelancer-org:search` | **ouvert** : `AGENCY_MANAGER` (lecture) et `CLIENT` + `AGENCY_MANAGER` (recherche dans une zone), comme les routes le prévoyaient |

## 6. Changements de comportement à connaître

- Contrôles `hasRole` → permissions : un rôle qui portait déjà la permission passe comme avant ; **élargissements voulus par la définition des rôles** : `agency:read` / `branch:read` aussi pour `SUPPORT_AGENT` et `ORG_ADMIN` (lecture), `actor:write` / `agency:write` / `agency:manage` aussi pour `ORG_ADMIN`.
- **Routes du propriétaire d'une organisation de livreurs** (inscription, soumission, zone, invitation, révocation) : ouvertes à `FREELANCER` (`freelancer-org:owner`, `freelancer-org:read`), avec **contrôle de propriété** (`FreelancerOrgAccessPolicy`, D-220) : l'appelant doit être le propriétaire (identifiant d'acteur ou d'utilisateur Kernel), sauf l'administrateur. Un autre livreur reçoit 403. L'acceptation d'une invitation exige `freelancer-org:join` et que l'appelant soit le livreur invité. Les lectures (`freelancer-org:read`) restent ouvertes à tout porteur : elles ne modifient rien.
- **Validation KYC et modération des organisations de livreurs** : `SUPPORT_AGENT` porte maintenant `kyc:validate`, `freelancer-org:moderate` et `freelancer-org:read`, ce que les routes annonçaient. La route `unsuspend` s'aligne sur son service (`freelancer-org:moderate`). `verify`, `activate` et `blacklist` restent réservées à l'administrateur (`freelancer-org-admin:manage`).
- **Hubs relais** : `HubRelaisService` exige maintenant `hub:read` (lecture), `hub:search` (zone, capacité) et `hub:manage` (création, capacité, opérateur, suspension, reprise), comme les routes. Avant, le gestionnaire d'agence passait la route (`hub:*`) mais échouait au service (`relay:*`, porté par les seuls opérateurs) : seul l'administrateur créait un hub. Les opérateurs de hub perdent le droit d'écriture du service (que les routes ne leur ouvraient pas, `hub:manage` étant propre à `AGENCY_MANAGER`) ; ils gardent la lecture et la recherche.
- **`RELAY_OPERATOR` (point relais POINT) perd `hub:read`** (D-222) : ce droit ne garde que les points relais d'agence. Il garde `hub:search` et `hub:occupancy`, que le réseau de hubs de `tnt-geo-core` exige aussi (voir [agence-succursale-point-relais.md](agence-succursale-point-relais.md)).
- `AdminMarketModerationControllerTest` et le test de sécurité des routes marché vérifient maintenant `@RequirePermission` sur une ressource `*-admin` que seul `TNT_ADMIN` porte.


## 7. Rôles POINT et Market (D-229, 2026-12-22)

Cinq rôles ajoutés (le catalogue passe de onze à seize rôles) : `RELAY_POINT_OWNER` (portée organisation), `RELAY_POINT_MANAGER`, `RELAY_POINT_DRIVER` (portée agence), `MARKET_PROVIDER`, `MARKET_MODERATOR` (portée espace).

| Permission ajoutée | Exigée par | Rôles |
|---|---|---|
| `relay-point:read` | profil du point, colis attendus, horaires et visuels, tarifs (lecture), dépôts | propriétaire, gestionnaire, `RELAY_OPERATOR` |
| `relay-point:manage` | ouverture / pause, stockage, remplacement des horaires | propriétaire, gestionnaire |
| `relay-point:pricing` | écriture des frais du point | propriétaire |
| `relay-point-fleet:read` | véhicules (un chauffeur ne voit que les siens), conducteurs de la flotte | propriétaire, gestionnaire, chauffeur |
| `relay-point-fleet:write` | enregistrer un véhicule, confier / libérer, maintenance, candidats conducteurs | propriétaire, gestionnaire |
| `relay-point-fleet:retire` | mise hors service définitive | propriétaire |
| `relay-point-team:read` | liste de l'équipe | propriétaire, gestionnaire |
| `relay-point-team:manage` | ajouter, changer le rôle, retirer un membre (jamais un gestionnaire, pour un gestionnaire) | propriétaire, gestionnaire |

- `market-moderation-admin:read|manage` : désormais portées aussi par `MARKET_MODERATOR` (elles restent exigées par les cas d'usage de modération et par les routes d'administration). Elles ne sont donc plus « réservées à TNT_ADMIN » dans le document pour le Kernel.
- **Ajoutées le 2026-12-23 (D-230, D-231)** : `relay-point-shipment:create` (opérateur, gestionnaire, propriétaire), `relay-point-shipment:select` (gestionnaire, propriétaire) ; côté prestataire `market-listing:write`, `market-offer:write`, `market-campaign:write`, `market-contract:write`, `market-quote:respond`, `market-order:manage` (`MARKET_PROVIDER`) ; côté acheteur `market-order:create`, `market-quote:create`, `market-review:create`, `market-contract:sign` (`CLIENT`). Les permissions du Market s'évaluent sur la personne transmise par le backend Market (mode `log` par défaut).
- **Changement de comportement :** les routes du point relais ne se contentent plus de « propriétaire ou personnel de la plateforme » ; un membre actif de l'équipe y accède selon les permissions de son rôle, un propriétaire reste servi par sa propriété (sans affectation de rôle nécessaire). `GET /api/v1/gofp/relay-point-profiles/mine` répond 403 (et non plus 404) à un chauffeur, qui n'a pas `relay-point:read`.
