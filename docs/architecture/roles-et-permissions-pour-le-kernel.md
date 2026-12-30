# Rôles et permissions TiiBnTick — liste à destination du Kernel

> Document établi le 2026-12-22 et mis à jour le 2026-12-23 pour Savio, au format demandé : **nom de la permission + description courte**, par exemple : **Les lignes marquées ⛔ NE PAS DÉCLARER ne se saisissent pas sur la plateforme technique Yowyob** (voir la remarque sous le total de la section 2).
>
> **Vérifié le 2026-12-24 :** depuis la déclaration du 2026-12-23 (99 permissions, 15 rôles), aucun rôle ni aucune permission n'a été ajouté, retiré ou renommé ; seules des routes ont été rattachées à des permissions déjà déclarées (`delivery:relay-handoff` : présence au relais, attentes du relais, dépôt et reprise ; `gofp-admin:manage`, réservée aux administrateurs : relais d'administration MAAS de Link). Rien de nouveau à saisir sur la plateforme technique.
>
> **Revérifié le 2026-12-25** (comparaison du catalogue régénéré avec l'état de la dernière saisie : 0 permission et 0 rôle à ajouter) : les nouvelles routes (changement de lieu après collecte, recherche du livreur suivant, vue d'administration des demandes de changement de lieu, règles `destination-change-rules`) réutilisent des permissions déjà déclarées (`platform-options:parcel-rules-manage` et `parcel-supplement:manage`, réservées aux administrateurs, non déclarées) ou ne demandent que l'identité de l'utilisateur ; la recherche de livreurs exige `delivery:relay-handoff` sur le point relais.
>
> `TiiBnTick : delivery : confirm` — pour confirmer la remise d'un colis

Toutes les permissions sont écrites **`TiiBnTick : <ressource> : <action>`**. Dans le code et dans les jetons, la même permission s'écrit `ressource:action` (par exemple `delivery:confirm`) : le préfixe `TiiBnTick` n'est que le nom de l'application. Quelques permissions ont un niveau de plus (`administration:roles:read`, `tnt:platform:admin`, `organization:delivery-settings:read`) : le dernier mot est toujours l'action.

Source : le code du Core (`TntRole`, `TntPermission`), via le catalogue généré `docs/architecture/catalogue-des-roles.md`. Les sections 1 à 3 décrivent **ce qui existe dans le code** (chantier « rôles POINT et Market » livré le 2026-12-23, décision D-229, branche `feat/relay-point-roles-and-market-enforcement`) ; la section 4 liste **ce qui reste à décider** et n'existe pas.

## 1. Les 16 rôles

Un rôle a une **portée fixe** : `SYSTEM`, `TENANT` (tout l'espace), `ORGANIZATION` (une organisation) ou `AGENCY` (une agence). L'affectation est le triplet (utilisateur, rôle, identifiant de portée).

| Rôle | Libellé | Portée | Description courte | Permissions |
|---|---|---|---|---|
| `AGENCY_MANAGER` | Agency Manager | AGENCY | gère une agence : équipe, flotte, livraisons, tarifs, facturation | 55 |
| `BRANCH_MANAGER` | Branch Manager | AGENCY | gère une succursale d'une agence | 28 |
| `PERMANENT_DELIVERER` | Permanent Deliverer | AGENCY | livreur salarié d'une agence (produit Agency) | 22 |
| `FREELANCER` | Freelancer Deliverer | TENANT | livreur indépendant (Go) : répond aux annonces, livre, suit ses gains | 33 |
| `RELAY_OPERATOR` | Relay Point Operator | AGENCY | personnel de comptoir d'un point relais : dépôts, remises, occupation | 13 |
| `AGENCY_HUB_OPERATOR` | Agency Hub Operator | AGENCY | opérateur d'un hub d'agence (différent d'un point relais POINT) | 11 |
| `CLIENT` | Client / Sender | TENANT | client expéditeur : publie des annonces, suit et paie ses livraisons | 25 |
| `SUPPORT_AGENT` | Support Agent | TENANT | support TiiBnTick : lit, accompagne, valide les identités (KYC), notifie, tranche des litiges | 20 |
| `MEDIATOR` | Dispute Mediator | TENANT | médiateur : instruit et tranche les litiges et incidents | 11 |
| `ORG_ADMIN` | Organization Administrator | ORGANIZATION | administrateur d'une organisation cliente ou partenaire | 26 |
| `RELAY_POINT_OWNER` | Relay Point Owner | ORGANIZATION | propriétaire d'un point relais ou d'un réseau de points POINT : tout gérer, y compris équipe, frais et facturation | 33 |
| `RELAY_POINT_MANAGER` | Relay Point Manager | AGENCY | gestionnaire délégué d'un point relais POINT : exploitation, flotte, équipe (sauf gestionnaires) ; ni frais ni facturation | 20 |
| `RELAY_POINT_DRIVER` | Relay Point Driver | AGENCY | chauffeur ou livreur d'un point relais POINT, permanent ou indépendant (le type de contrat est une donnée, pas un rôle) ; distinct de `PERMANENT_DELIVERER` (Agency) | 15 |
| `MARKET_PROVIDER` | Market Provider | TENANT | prestataire du Market (agence, livreur indépendant ou point relais) ; attribué automatiquement à la création d'une première annonce ; aux prestataires existants par un administrateur (D-231) | 9 |
| `MARKET_MODERATOR` | Market Moderator | TENANT | modérateur du Market : approuve, rejette ou suspend annonces et avis | 2 |
| `TNT_ADMIN` | TiiBnTick System Administrator | SYSTEM | administrateur de la plateforme TiiBnTick (désigné dans le registre du Core, pas par le Kernel) — ⛔ NE PAS DÉCLARER sur la plateforme Yowyob | 1 |

`TNT_ADMIN` ne doit **pas** être créé ni attribué par le Kernel : il vient du registre du Core et porte la permission `*`.

## 2. Les permissions existantes, avec leur description

### Missions

```
TiiBnTick : mission : assign     affecter une mission à un livreur
TiiBnTick : mission : start      démarrer une mission affectée
TiiBnTick : mission : complete   terminer une mission
TiiBnTick : mission : release    libérer une mission que l'on avait prise
TiiBnTick : route : compute      calculer un itinéraire
```

### Livraisons

```
TiiBnTick : delivery : confirm         confirmer la remise d'un colis (code de retrait ou de livraison)
TiiBnTick : delivery : cancel          annuler une livraison (expéditeur, livreur affecté ou responsable d'agence)
TiiBnTick : delivery : create-direct   créer une livraison sans passer par une annonce (flux agence)
TiiBnTick : delivery : fail            déclarer l'échec d'une livraison avec son motif
TiiBnTick : delivery : list-courier    lister les livraisons d'un livreur
TiiBnTick : delivery : list-sender     lister les livraisons d'un expéditeur
TiiBnTick : delivery : list-status     lister les livraisons par statut
TiiBnTick : delivery : relay-handoff   passer ou recevoir un colis dans un point relais
TiiBnTick : delivery : cancel-order    annuler une commande de livraison
TiiBnTick : delivery : view-ops        voir la vue opérationnelle des livraisons
```

### Annonces

```
TiiBnTick : announcement : create    publier une annonce de livraison
TiiBnTick : announcement : update    modifier une annonce de livraison
TiiBnTick : announcement : respond   répondre à une annonce (se proposer comme livreur)
TiiBnTick : announcement : elect     choisir le livreur qui répond à une annonce
```

### Agences et succursales

```
TiiBnTick : agency : read     lire les informations d'une agence
TiiBnTick : agency : write    créer ou modifier une agence
TiiBnTick : agency : manage   administrer une agence (paramètres, validations)
TiiBnTick : branch : read     lire les informations d'une succursale
TiiBnTick : branch : write    créer ou modifier une succursale
TiiBnTick : branch : manage   administrer une succursale
```

### Acteurs et profils

```
TiiBnTick : actor : read                lire les profils d'acteurs (livreurs, clients)
TiiBnTick : actor : write               créer ou modifier des profils d'acteurs
TiiBnTick : actor : approve             approuver ou rejeter un profil d'acteur
TiiBnTick : deliverer : read            lire les profils de livreurs
TiiBnTick : freelancer : list           lister les livreurs indépendants
TiiBnTick : freelancer : associate      associer un livreur indépendant à une organisation
TiiBnTick : kyc : validate              valider les pièces d'identité (KYC)
TiiBnTick : freelancer-org : assign     affecter un livreur à une organisation de livreurs
TiiBnTick : freelancer-org : join       rejoindre une organisation de livreurs
TiiBnTick : freelancer-org : moderate   modérer les membres d'une organisation de livreurs
TiiBnTick : freelancer-org : owner      gérer l'organisation de livreurs dont on est propriétaire
TiiBnTick : freelancer-org : read       lire une organisation de livreurs
TiiBnTick : freelancer-org : search     rechercher des organisations de livreurs
```

### Évaluations et fidélité

```
TiiBnTick : rating : create   noter un livreur ou un point relais
TiiBnTick : rating : read     lire les notes
TiiBnTick : loyalty : read    lire ses points de fidélité
```

### Points relais et hubs

```
TiiBnTick : relay : revoke    retirer l'agrément d'un point relais (routes d'administration)   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : relay : approve   approuver, rejeter, suspendre ou réactiver un point relais   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : hub : read        lire un hub ou un point relais
TiiBnTick : hub : manage      gérer un hub ou un point relais
TiiBnTick : hub : occupancy   voir et mettre à jour l'occupation d'un hub
TiiBnTick : hub : search      rechercher des hubs et points relais proches
```

### Point relais POINT (exploitation et équipe)

```
TiiBnTick : relay-point : read              lire un point relais : stock, colis attendus, dépôts, horaires, frais
TiiBnTick : relay-point : manage            ouvrir ou mettre en pause un point relais, modifier ses horaires et son stockage
TiiBnTick : relay-point : pricing           modifier les frais d'un point relais
TiiBnTick : relay-point-fleet : read        lire la flotte d'un point relais (un chauffeur ne voit que ses véhicules)
TiiBnTick : relay-point-fleet : write       ajouter un véhicule, le confier ou le libérer, déclarer une maintenance
TiiBnTick : relay-point-fleet : retire      mettre un véhicule hors service définitivement
TiiBnTick : relay-point-team : read         voir l'équipe d'un point relais
TiiBnTick : relay-point-team : manage       ajouter, changer le rôle ou retirer un membre de l'équipe (un gestionnaire ne touche pas aux gestionnaires)
TiiBnTick : relay-point-shipment : create   créer un envoi au guichet, au nom du point (le client et payeur est le propriétaire du point)
TiiBnTick : relay-point-shipment : select   choisir et payer le livreur d'un envoi du guichet (gestionnaire, propriétaire)
```

### Facturation et paiements

```
TiiBnTick : billing : read      lire la facturation (tarifs, coûts)
TiiBnTick : billing : write     modifier la facturation
TiiBnTick : invoice : read      lire les factures
TiiBnTick : invoice : issue     émettre une facture
TiiBnTick : invoice : cancel    annuler une facture (administrateur seulement)   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : wallet : read       lire son portefeuille
TiiBnTick : wallet : write      faire des opérations sur son portefeuille
TiiBnTick : wallet : admin      administrer les portefeuilles   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : payment : process   effectuer un paiement
```

### Rapports

```
TiiBnTick : report : read     lire les rapports de gestion
TiiBnTick : report : export   exporter les rapports
TiiBnTick : report : own      lire les rapports de ses propres factures (livreurs)
```

### Confiance (preuves)

```
TiiBnTick : trust : read     lire les preuves d'événements
TiiBnTick : trust : verify   vérifier une preuve
TiiBnTick : trust : anchor   ancrer une preuve
```

### Litiges et incidents

```
TiiBnTick : dispute : create    ouvrir un litige
TiiBnTick : dispute : read      lire les litiges
TiiBnTick : dispute : resolve   trancher un litige (médiateur)
TiiBnTick : incident : create   déclarer un incident
TiiBnTick : incident : read     lire les incidents
TiiBnTick : incident : manage   traiter et clore les incidents
```

### Ressources (véhicules, matériel)

```
TiiBnTick : resource : read      lire les ressources (véhicules, matériel)
TiiBnTick : resource : write     créer ou modifier une ressource
TiiBnTick : resource : reserve   réserver une ressource
```

### Position et géographie

```
TiiBnTick : location : update   envoyer sa position en direct
TiiBnTick : geofence : check    vérifier la présence dans une zone
TiiBnTick : poi : manage        gérer les points d'intérêt de la carte
```

### Notifications

```
TiiBnTick : notification : preferences   gérer ses préférences de notification
TiiBnTick : notification : read          lire ses notifications
TiiBnTick : notification : send          envoyer une notification
TiiBnTick : notification : support       envoyer une notification en tant que support
```

### Paramètres de livraison

```
TiiBnTick : organization : delivery-settings : read    lire les paramètres de livraison d'une organisation
TiiBnTick : organization : delivery-settings : write   modifier les paramètres de livraison d'une organisation
```

### Plateforme et administration

```
TiiBnTick : admin : settings                      modifier les paramètres généraux
TiiBnTick : platform : clients                    gérer les clients plateformes (identifiant et clé d'API)   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : tnt : platform : admin                administrer la plateforme TiiBnTick   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : administration : permissions : read   lire le catalogue des permissions   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : administration : roles : read         lire les rôles   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : administration : roles : write        créer ou modifier des rôles   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : administration : settings : read      lire les paramètres d'administration   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : administration : settings : write     modifier les paramètres d'administration   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : system : admin                        administrer le système (désigner les administrateurs, traiter la file d'envoi des rôles)   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : tenant : admin                        réservée : aucun rôle ne la détient, le Core rejette tout jeton qui la porterait   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : *                                     toutes les permissions (rôle TNT_ADMIN seulement)   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
```

### Console d'administration (lecture et gestion par domaine)

```
TiiBnTick : agency-admin : read               voir les agences dans la console d'administration   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : announcement-admin : read         voir les annonces dans la console   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : announcement-admin : manage       modérer les annonces dans la console   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : audit-admin : read                lire le journal d'audit   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : billing-template-admin : read     voir les modèles de facturation   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : billing-template-admin : manage   gérer les modèles de facturation   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : chat-admin : read                 voir les conversations   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : chat-admin : manage               modérer les conversations   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : delivery-admin : read             voir les livraisons dans la console   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : delivery-admin : manage           intervenir sur les livraisons dans la console   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : dispute-admin : read              voir les litiges dans la console   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : escrow-admin : read               voir les séquestres   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : escrow-admin : manage             gérer les séquestres   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : freelancer-org-admin : read       voir les organisations de livreurs   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : freelancer-org-admin : manage     gérer les organisations de livreurs   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : geo-admin : read                  voir les données géographiques   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : gofp-admin : read                 voir les profils Go, Freelancer et points relais   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : gofp-admin : manage               gérer les profils Go, Freelancer et points relais   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : i18n-admin : manage               gérer les traductions   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : incident-admin : read             voir les incidents dans la console   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : notify-admin : read               voir les envois de notifications   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : notify-admin : manage             gérer les modèles et envois de notifications   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : parcel-admin : read               voir les colis dans la console   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : parcel-admin : manage             intervenir sur les colis dans la console   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : rating-admin : read               voir les évaluations   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : rating-admin : manage             modérer les évaluations   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : selection-admin : read            voir les sélections de livreurs   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : tp-admin : read                   voir les tiers dans la console   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
```

### Market (fonctions du prestataire et de l'acheteur, D-231)

```
TiiBnTick : market-listing : write      modifier, soumettre, retirer ou supprimer son annonce (rôle MARKET_PROVIDER)
TiiBnTick : market-offer : write        créer et gérer ses offres de service (rôle MARKET_PROVIDER)
TiiBnTick : market-campaign : write     créer et gérer ses campagnes et codes promo (rôle MARKET_PROVIDER)
TiiBnTick : market-contract : write     négocier, contresigner, résilier ou renouveler un contrat marchand (rôle MARKET_PROVIDER)
TiiBnTick : market-quote : respond      répondre à une demande de devis (rôle MARKET_PROVIDER)
TiiBnTick : market-order : manage       traiter une commande reçue : confirmer, expédier, livrer, terminer (rôle MARKET_PROVIDER)
TiiBnTick : market-order : create       passer, payer ou annuler une commande (rôle CLIENT)
TiiBnTick : market-quote : create       demander un devis, choisir ou refuser une réponse (rôle CLIENT)
TiiBnTick : market-review : create      laisser un avis sur un prestataire (rôle CLIENT)
TiiBnTick : market-contract : sign      signer un contrat marchand (rôle CLIENT)
```

### Market (console)

```
TiiBnTick : market-commerce-admin : read       voir les offres de service et les campagnes du Market   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : market-commerce-admin : manage     désactiver, archiver ou suspendre offres de service et campagnes du Market   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
TiiBnTick : market-moderation-admin : read     voir les files de modération du Market (rôle MARKET_MODERATOR)
TiiBnTick : market-moderation-admin : manage   approuver, rejeter ou suspendre annonces et avis du Market (rôle MARKET_MODERATOR)
TiiBnTick : market-provider-admin : read       voir les prestataires du Market   ⛔ NE PAS DÉCLARER (réservée à TNT_ADMIN)
```

Total : **144 permissions** (dont `*`). Les **45 lignes marquées ⛔** (dont `*`) sont réservées à `TNT_ADMIN` : le Core les accorde lui-même et rejette tout jeton qui les porterait (`PlatformAdminAuthorities`). Il reste **89 permissions à déclarer**. Exception à venir : `market-moderation-admin:read` et `:manage` devront être déclarées quand le rôle `MARKET_MODERATOR` existera.

## 3. Permissions de chaque rôle

### AGENCY_MANAGER — Agency Manager (portée AGENCY, 55 permissions)

`actor:approve`, `actor:read`, `actor:write`, `agency:manage`, `agency:read`, `agency:write`, `announcement:elect`, `announcement:respond`, `billing:read`, `billing:write`, `branch:manage`, `branch:read`, `branch:write`, `deliverer:read`, `delivery:cancel`, `delivery:cancel-order`, `delivery:create-direct`, `delivery:fail`, `delivery:list-courier`, `delivery:list-sender`, `delivery:list-status`, `delivery:view-ops`, `dispute:read`, `dispute:resolve`, `freelancer-org:assign`, `freelancer-org:read`, `freelancer-org:search`, `freelancer:list`, `geofence:check`, `hub:manage`, `hub:occupancy`, `hub:read`, `hub:search`, `incident:manage`, `incident:read`, `invoice:issue`, `invoice:read`, `loyalty:read`, `mission:assign`, `mission:release`, `notification:send`, `organization:delivery-settings:read`, `organization:delivery-settings:write`, `poi:manage`, `rating:create`, `rating:read`, `report:export`, `report:read`, `resource:read`, `resource:reserve`, `resource:write`, `route:compute`, `trust:read`, `trust:verify`, `wallet:read`

### BRANCH_MANAGER — Branch Manager (portée AGENCY, 28 permissions)

`actor:read`, `actor:write`, `agency:read`, `announcement:respond`, `billing:read`, `branch:manage`, `branch:read`, `branch:write`, `deliverer:read`, `delivery:cancel`, `delivery:create-direct`, `delivery:list-status`, `delivery:view-ops`, `dispute:read`, `hub:read`, `incident:manage`, `incident:read`, `invoice:read`, `loyalty:read`, `mission:assign`, `mission:release`, `notification:send`, `organization:delivery-settings:read`, `rating:create`, `rating:read`, `report:read`, `resource:read`, `trust:read`

### PERMANENT_DELIVERER — Permanent Deliverer (portée AGENCY, 22 permissions)

`actor:read`, `delivery:confirm`, `delivery:fail`, `delivery:list-courier`, `delivery:relay-handoff`, `delivery:view-ops`, `dispute:create`, `geofence:check`, `hub:search`, `incident:create`, `incident:read`, `location:update`, `mission:complete`, `mission:release`, `mission:start`, `notification:preferences`, `notification:read`, `organization:delivery-settings:read`, `rating:read`, `trust:read`, `trust:verify`, `wallet:read`

### FREELANCER — Freelancer Deliverer (portée TENANT, 33 permissions)

`actor:read`, `announcement:elect`, `announcement:respond`, `delivery:cancel`, `delivery:confirm`, `delivery:fail`, `delivery:list-courier`, `delivery:relay-handoff`, `delivery:view-ops`, `dispute:create`, `dispute:read`, `freelancer-org:join`, `freelancer-org:owner`, `freelancer-org:read`, `freelancer:associate`, `geofence:check`, `hub:search`, `incident:create`, `incident:read`, `invoice:read`, `location:update`, `mission:complete`, `mission:start`, `notification:preferences`, `notification:read`, `payment:process`, `rating:create`, `rating:read`, `report:own`, `trust:read`, `trust:verify`, `wallet:read`, `wallet:write`

### RELAY_OPERATOR — Relay Point Operator (portée AGENCY, 13 permissions)

`delivery:confirm`, `delivery:relay-handoff`, `dispute:create`, `hub:occupancy`, `hub:search`, `incident:create`, `incident:read`, `organization:delivery-settings:read`, `relay-point-shipment:create`, `relay-point:read`, `trust:anchor`, `trust:read`, `trust:verify`.

### AGENCY_HUB_OPERATOR — Agency Hub Operator (portée AGENCY, 11 permissions)

`actor:read`, `delivery:confirm`, `dispute:create`, `hub:read`, `incident:create`, `incident:read`, `organization:delivery-settings:read`, `rating:read`, `trust:anchor`, `trust:read`, `trust:verify`

### CLIENT — Client / Sender (portée TENANT, 25 permissions)

`announcement:create`, `announcement:elect`, `announcement:update`, `billing:read`, `delivery:cancel`, `delivery:cancel-order`, `delivery:list-sender`, `dispute:create`, `dispute:read`, `freelancer-org:search`, `invoice:read`, `loyalty:read`, `market-contract:sign`, `market-order:create`, `market-quote:create`, `market-review:create`, `notification:preferences`, `notification:read`, `payment:process`, `rating:create`, `rating:read`, `trust:read`, `trust:verify`, `wallet:read`, `wallet:write`.

### SUPPORT_AGENT — Support Agent (portée TENANT, 20 permissions)

`actor:read`, `agency:read`, `billing:read`, `delivery:list-sender`, `dispute:read`, `dispute:resolve`, `freelancer-org:moderate`, `freelancer-org:read`, `incident:manage`, `incident:read`, `invoice:read`, `kyc:validate`, `loyalty:read`, `notification:read`, `notification:send`, `notification:support`, `rating:read`, `report:read`, `trust:read`, `trust:verify`

### MEDIATOR — Dispute Mediator (portée TENANT, 11 permissions)

`actor:read`, `billing:read`, `dispute:read`, `dispute:resolve`, `incident:manage`, `incident:read`, `invoice:read`, `loyalty:read`, `rating:read`, `trust:read`, `trust:verify`

### ORG_ADMIN — Organization Administrator (portée ORGANIZATION, 26 permissions)

`actor:approve`, `actor:read`, `actor:write`, `admin:settings`, `agency:manage`, `agency:read`, `agency:write`, `billing:read`, `billing:write`, `branch:read`, `dispute:read`, `dispute:resolve`, `incident:manage`, `incident:read`, `invoice:read`, `loyalty:read`, `organization:delivery-settings:read`, `organization:delivery-settings:write`, `rating:create`, `rating:read`, `report:export`, `report:read`, `resource:read`, `resource:write`, `trust:read`, `trust:verify`

### RELAY_POINT_OWNER — Relay Point Owner (portée ORGANIZATION, 33 permissions)

`announcement:create`, `announcement:elect`, `announcement:update`, `billing:read`, `delivery:cancel-order`, `delivery:confirm`, `delivery:list-sender`, `delivery:relay-handoff`, `dispute:create`, `dispute:read`, `hub:occupancy`, `hub:read`, `hub:search`, `incident:create`, `incident:read`, `invoice:read`, `organization:delivery-settings:read`, `payment:process`, `relay-point-fleet:read`, `relay-point-fleet:retire`, `relay-point-fleet:write`, `relay-point-shipment:create`, `relay-point-shipment:select`, `relay-point-team:manage`, `relay-point-team:read`, `relay-point:manage`, `relay-point:pricing`, `relay-point:read`, `trust:anchor`, `trust:read`, `trust:verify`, `wallet:read`, `wallet:write`.

### RELAY_POINT_MANAGER — Relay Point Manager (portée AGENCY, 20 permissions)

`delivery:confirm`, `delivery:relay-handoff`, `dispute:create`, `hub:occupancy`, `hub:read`, `hub:search`, `incident:create`, `incident:read`, `organization:delivery-settings:read`, `relay-point-fleet:read`, `relay-point-fleet:write`, `relay-point-shipment:create`, `relay-point-shipment:select`, `relay-point-team:manage`, `relay-point-team:read`, `relay-point:manage`, `relay-point:read`, `trust:anchor`, `trust:read`, `trust:verify`.

### RELAY_POINT_DRIVER — Relay Point Driver (portée AGENCY, 15 permissions)

`delivery:confirm`, `delivery:fail`, `delivery:list-courier`, `delivery:relay-handoff`, `delivery:view-ops`, `dispute:create`, `geofence:check`, `incident:create`, `incident:read`, `location:update`, `mission:complete`, `mission:start`, `notification:preferences`, `notification:read`, `relay-point-fleet:read`

### MARKET_PROVIDER — Market Provider (portée TENANT, 9 permissions)

`market-campaign:write`, `market-contract:write`, `market-listing:write`, `market-offer:write`, `market-order:manage`, `market-quote:respond`, `notification:preferences`, `notification:read`, `rating:read`.

### MARKET_MODERATOR — Market Moderator (portée TENANT, 2 permissions)

`market-moderation-admin:manage`, `market-moderation-admin:read`

### TNT_ADMIN — TiiBnTick System Administrator (portée SYSTEM, 1 permission)

`*`

## 4. Ce qui n'est pas fait (à décider)

- **Propriété des ressources du Market** : un détenteur de `market-listing:write` (etc.) n'est pas limité à ses propres annonces, offres ou campagnes. À traiter plus tard (le Kernel ne relie pas un acteur à un compte utilisateur).
- **Prestataires du Market existants (D-233)** : pas d'attribution de masse. `MARKET_PROVIDER` est attribué à la première action d'un prestataire **connu** (annonce déjà au registre de propriété, ou annonce dont le `providerId` est son identité) ; `CLIENT` l'est à la première action d'acheteur. Un prestataire que le Core ne reconnaît pas est rattaché par un administrateur, compte par compte (`POST /api/v1/admin/roles/assignments`). Les permissions du Market sont vérifiées en mode `identified` par défaut.
- **Préfixe** : la plateforme technique Yowyob doit accepter le préfixe `TiiBnTick` (à confirmer avec Savio, comme pour les permissions existantes).

## 5. Ce qu'il faut savoir côté Kernel

- Chaque rôle est **fixe** : sa portée ne change pas. Un utilisateur peut recevoir le **même rôle sur plusieurs portées** (plusieurs agences = plusieurs affectations).
- Une permission d'agence ou d'organisation voyage dans le jeton avec un suffixe de portée : `delivery:confirm#AGENCY:<identifiant>` ou `…#ORGANIZATION:<identifiant>`.
- `TNT_ADMIN` et la permission `*` ne doivent venir **que** du registre du Core : le Core rejette tout jeton qui les porterait.
- Le Core enverra les rôles par `POST /api/roles` (outbox). Le compte de service du Core doit avoir les droits de plateforme dans le Kernel : tant que ce n'est pas le cas, ces envois échouent (constat du 2026-12-15 : `401` sur `GET /api/roles` pour d'anciens tenants).
- Cette liste reflète le code au **2026-12-23** ; la source de vérité reste `docs/architecture/catalogue-des-roles.md`, régénéré à chaque changement de rôle.
