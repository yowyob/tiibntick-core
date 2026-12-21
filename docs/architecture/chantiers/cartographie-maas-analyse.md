# Cartographie : intégrer Yowyob Location & Maps (MAAS) dans Go et POINT — analyse

Date : 2026-12-21. Statut : **analyse, rien n'est codé**. Sources : relevé du code des frontends (§ 4), guide `GUIDE_MAAS` (rédigé par le mainteneur et son équipe), spécification OpenAPI publique de `map.yowyob.com` (64 chemins), code des deux SDK du dépôt MAAS-Yowyob, code du Core et des frontends Go et POINT.

## 1. Ce que MAAS impose

| Fait | Source | Conséquence |
|---|---|---|
| Un seul jeton : le **jeton Kernel de l'utilisateur connecté**, avec le service `LOCATION_MAPS`. Il n'existe pas de jeton de serveur à serveur. | guide « Accès et sécurité » | Le compte de service du Core (`tnt-service`) **n'est pas utilisé** (consigne du mainteneur du 2026-12-21). Le Core relaie le jeton de la requête. |
| Les droits sont accordés **par client Kernel** (`maas.kernel.client-permissions`). Seul `tibntick-backend` est autorisé. | consigne du mainteneur ; guide | Les jetons des utilisateurs Go et POINT sont déjà émis au nom de `tibntick-backend` en production (le SSO Go réutilise ce client). **En local le client est `prod-platform-backend`** : à faire déclarer côté MAAS dev, sinon 403 en local. |
| Le jeton ne doit jamais être mis dans une page. Le guide dit que MAAS n'envoie pas de CORS. | guide | Mesure du 2026-12-21 sur `map.yowyob.com` : un GET avec `Origin` reçoit des en-têtes CORS, mais le **préflight (OPTIONS) répond 401 sans CORS**. Un navigateur qui enverrait `Authorization` est donc bloqué. À reconfirmer avec un jeton réel. |
| Quota : 1000 requêtes par minute **pour tout le client** `tibntick-backend`. Une carte demande des dizaines de tuiles. | guide « Cartes » | Relayer les tuiles par le Core consomme le quota de toute la plateforme. Prévoir les **sessions de tuiles** ou un cache, et demander un quota relevé (`maas.kernel.client-quotas`). |
| Tuiles **vectorielles** (`application/vnd.mapbox-vector-tile`), style JSON à adresses relatives. | guide « Cartes » | **Leaflet (raster) ne peut pas les afficher** : il faut MapLibre GL JS. Les deux frontends utilisent aujourd'hui Leaflet avec des tuiles CARTO. |
| Non fonctionnels aujourd'hui : images fixes de carte, tuiles de relief, géocodage sur le serveur de développement (Nominatim non déployé), trafic vide sans flotte, instructions d'itinéraire en anglais. | guide « État et limites » | Ne pas promettre ces fonctions ; prévoir un repli (voir § 5). |
| Pas vérifié par les auteurs : un vrai jeton Kernel, la configuration Spring dans une vraie application. | guide | Premier test à faire : un appel réel avec un jeton d'utilisateur Go. |

## 2. SDK : Java ou TypeScript ?

**Recommandation : aucun SDK dans les frontends ; dans le Core, soit le SDK Java publié, soit (révisé le 2026-12-21, voir § 6) un adaptateur `WebClient`.**

1. Le jeton de l'utilisateur est vérifié et porté par le Core ; tous les frontends parlent déjà au Core (passerelle `core-gateway`). Le Core est donc le seul endroit qui voit le jeton sans l'exposer au navigateur, et il sert aussi Mobile/BFF, Agency, Link et Market plus tard.
2. Le SDK TypeScript est conçu « backend vers backend » (Node, `fetch` global). Il serait utilisable dans une route serveur Next.js avec le jeton de l'utilisateur, mais cela contourne le Core : pas de permissions TiiBnTick, pas de cache commun, pas de journal, et deux frontends à maintenir.
3. Le Core est en Java 21 : un seul langage, un seul endroit à tester.

Réserves à connaître, toutes sur le SDK Java :

- **Il est synchrone** (client HTTP du JDK, fournisseur de jeton synchrone) alors que le Core est réactif (WebFlux). Chaque appel doit passer par `Mono.fromCallable(...).subscribeOn(Schedulers.boundedElastic())`. Le jeton change à chaque requête : construire un `MaasClient` par appel avec un fournisseur qui renvoie le jeton capturé, en **réutilisant un seul `HttpClient`** (`builder.httpClient(...)`).
- **Il n'est publié nulle part** (`com.yowyob.maas:maas-sdk-java:0.1.0-SNAPSHOT`, à installer depuis le dépôt MAAS). La CI et le déploiement automatique du Core ne le trouveront pas. À faire côté MAAS : le publier dans le registre de paquets GitLab déjà utilisé par le Core (profil `release`).
- Sa configuration Spring (`MaasClientAutoConfiguration`) ne s'active pas seule et vise Spring Boot 3.3 ; ses dépendances Spring sont facultatives. **Ne pas l'importer** : construire `MaasClient.builder()` à la main.
- Il type 47 des 70 endpoints. Le **style et les tuiles du fond de carte** font partie des 23 sans méthode : appels génériques `request` et `requestBinary`.
- Repli si la publication est impossible : un adaptateur `WebClient` natif (réactif) écrit à partir de `sdk/openapi/maas-openapi.json`, sur les seuls endpoints utilisés (une dizaine). C'est la convention du Core (voir `NominatimGeocodingAdapter`). Le port `IMapsPort` rend les deux interchangeables.

## 3. Quel module de `coreBackend` ?

**Recommandation : `tnt-go-freelancer-point-back-core`**, le seul module qui sert à la fois Go et POINT.

- `adapter/out/maps/` : `MaasMapsAdapter` (SDK, `boundedElastic`, jeton de la requête) implémentant `IMapsPort` (`application/port/out`).
- `application/service/MapsService` : cache court des suggestions, limites de taille, traduction des erreurs MAAS (401, 403, 429, 5xx) en réponses TiiBnTick.
- `adapter/in/web/MapsController` : `/api/v1/gofp/maps/**` — autocomplétion, recherche, géocodage direct et inverse, itinéraire, recalcul, fiche d'un lieu, style et tuiles.
- Configuration : `tnt.maas.base-url` (défaut `https://map.yowyob.com/maas-api/v1`), délais, taille du cache, activation.

Pourquoi pas `tnt-geo-core` (L3), qui porte déjà `/api/v1/geo/geocode` (Nominatim) : un module L3 ne dépend pas de `coreBackend`, et le besoin immédiat ne concerne que Go et POINT. Si Agency, Link ou Market utilisent un jour MAAS, on déplace le port et l'adaptateur vers `tnt-geo-core` sans toucher aux routes. Les deux modules existants (`/api/v1/geo`, `/api/addresses/search`) restent en place pendant la transition.

## 4. Inventaire des besoins des frontends (relevé le 2026-12-21 dans le code)

Méthode : lecture des écrans qui portent un besoin géographique dans `TiiBnTick-Go-Freelance-Frontend` (branche `main`) et `TiiBnTick-RelayPoint-Frontend` (branche `main`). Hors périmètre : les chaînes de traduction (`centralAfricaData.ts` donne des noms de pays et de régions, pas de géographie).

### 4.1 Go (Next.js 16, Leaflet, appels au Core par `core-gateway`)

| # | Besoin | Où | Aujourd'hui | Cible MAAS |
|---|---|---|---|---|
| G1 | Fond de carte | `components/MapLeaflet.tsx` (suivi de livraison, détail d'annonce) | tuiles raster CARTO | style `basemap` + tuiles vectorielles, MapLibre GL |
| G2 | Saisie d'adresse (retrait, livraison) avec propositions | `components/send/StreetSearch.tsx`, `PlaceFields.tsx` | `GET /api/addresses/search` (Core) ; la ville vient d'une liste figée | `places/autocomplete` puis `geocode/forward` si rien ; coordonnées envoyées au Core comme aujourd'hui (`coordinates.latitude/longitude`) |
| G3 | Estimation distance et durée avant l'envoi | `SendParcelWizard.tsx` (l. 107-118) + `ReviewStep.tsx` | OSRM public, depuis le navigateur | `routing/route`, via le Core |
| G4 | Tracé de l'itinéraire sur une annonce | `AnnouncementsBoard.tsx`, `app/user/page.tsx`, `AnnouncementDetails.tsx` | `services/routing.ts` (OSRM) | `routing/route` |
| G5 | Tracé et position en direct pendant la livraison | `app/delivery/[id]/tracking/page.tsx`, `lib/liveTracking.ts` | OSRM direct (`fetchOsrmRoute`) + flux SSE de position | tracé par `routing/route` ; recalcul `routing/reroute` quand le livreur s'écarte |
| G6 | Position du livreur | `components/LocationTracker.tsx` | `navigator.geolocation`, envoyée au Core | inchangé ; le suivi MAAS est facultatif (consentement obligatoire) |
| G7 | Proxy de routage serveur | `app/api/route/route.ts` | OSRM public | à supprimer |
| G8 | Choix d'un point relais | `services/relayDirectoryService.ts` (`active-approved`) | liste sans carte ni distance | carte des relais + tri par distance (voir 4.3) |
| G9 | Prix au kilomètre | `PoliciesPanel.tsx`, `lib/send/payload.ts` (`distanceKm`) | distance calculée par OSRM | même `distanceKm`, source MAAS |

### 4.2 POINT (Next.js 14, Leaflet, routes serveur Next.js qui appellent le Core)

| # | Besoin | Où | Aujourd'hui | Cible MAAS |
|---|---|---|---|---|
| P1 | Fond de carte | `components/MapLeaflet.tsx` (utilisé par 7 écrans) | tuiles raster | MapLibre GL |
| P2 | Géocodage direct et inverse | `services/geocoding.ts` | **Nominatim public, depuis le navigateur** | `geocode/forward`, `geocode/reverse` |
| P3 | Saisie de l'adresse du relais (candidature) | `RelayPointApplicationForm.tsx` | adresse libre, coordonnées par défaut Yaoundé (3.87, 11.52) choisies sur une carte | autocomplétion + clic sur la carte avec adresse inverse |
| P4 | Carte des relais autour d'un point, avec cercle de rayon | `relay/RelayPointMap.tsx`, `RelayPointModal.tsx`, `RelayPointDetailMap.tsx`, `app/client/page.tsx` | marqueurs + cercle ; distance en **haversine** calculée dans `/api/relay-points` | distance routière (`routing/matrix`) en plus de la distance à vol d'oiseau |
| P5 | Position de l'appareil | `lib/geocoding.ts` (`getDeviceLocation`), `SenderInfoStep.tsx`, `LocationTracker.tsx` | `navigator.geolocation` | inchangé, puis adresse inverse |
| P6 | Itinéraire d'expédition et prix de trajet | `expedition/RouteExpedition.tsx`, `emit-package/MapComponent.tsx` | OSRM public ; prix = base + km | `routing/route` |
| P7 | Itinéraire du livreur | `app/livreur/page.tsx`, `app/client/page.tsx` | `services/routing.ts` (OSRM) | `routing/route`, `routing/reroute` |
| P8 | Tout le relais (admin) | `app/admin/page.tsx` | `radiusKm=9999` pour tout lister | route de liste sans rayon |

### 4.3 Besoins communs et manques

- **Un seul service de cartographie par frontend** (`services/maps.ts`) remplacerait quatre fichiers par frontend qui appellent OSRM et Nominatim directement depuis le navigateur.
- **Appels externes à supprimer** : `router.project-osrm.org` (Go : 3 endroits, POINT : 1) et `nominatim.openstreetmap.org` (POINT : 2). Ils violent les conditions d'usage publiques et font fuiter les adresses des clients vers des tiers.
- **Le Core n'a aujourd'hui aucune route** « relais proches d'un point » côté `gofp` : POINT calcule la distance à la main dans sa route serveur. À fournir : `GET /api/v1/gofp/maps/relay-points/nearby` (liste filtrée, triée par distance routière ou à vol d'oiseau).
- **Deux styles d'appel** : Go appelle le Core depuis le navigateur (axios, `core-gateway`), POINT appelle le Core depuis ses routes serveur Next.js (`coreFetch`). Les mêmes routes `/api/v1/gofp/maps/**` servent les deux, mais le jeton de l'utilisateur doit être relayé de la même façon dans POINT (à vérifier : `coreFetch` doit transmettre le jeton de la session).
- **Mode hors ligne de Go** (`offlineQueue`, `OfflineBanner`) : sans réseau, plus de tuiles ni de recalcul. Prévoir le repli du § 5.6.
- **Non couvert aujourd'hui, à décider** : adresse du relais de POINT en hors-ligne, carte de chaleur de fréquentation, trafic, zones de sécurité. Rien dans le code actuel ne les demande.

### 4.4 Recoupement avec le recensement du front Go (reçu du mainteneur le 2026-12-21)

Le recensement fourni par le mainteneur (5 besoins : tuiles, itinéraire, recherche de lieux, position GPS du livreur, suivi en direct) **confirme** G1 à G7. Il apporte des éléments que le code du Core permet de vérifier :

| Point | Vérifié dans le Core | Conséquence |
|---|---|---|
| La distance et la durée envoyées à la création du besoin (`submit.ts` : `distanceKm`, `durationMinutes`) servent au **prix** | `DeliveryNeedApplicationService` lit `need.getDistance()` et la passe à `FreelancerPriceQuoteService` | **Le prix dépend d'une distance calculée par le navigateur et acceptée telle quelle par le Core.** Un client peut envoyer 0 km. À corriger : le Core calcule la distance par `routing/route` à partir des coordonnées des deux adresses et ignore (ou borne) la valeur du navigateur. C'est le meilleur argument pour passer le routage derrière le Core. |
| `/api/addresses/search` | `AddressApplicationService.searchAddresses` : adresses connues du Core d'abord ; **sinon un seul résultat** du géocodeur externe, avec pays **codé en dur « CM »** et ville par défaut **« Yaoundé »** | Pour la Côte d'Ivoire, une adresse non connue ressort avec le mauvais pays et la mauvaise ville. À remplacer par `places/autocomplete` puis `geocode/forward`, avec le pays déduit du résultat. |
| Routes du Core déjà exposées et non utilisées par le front : `GET /api/v1/geo/geocode`, `/reverse`, `/nearby/addresses`, `GET /api/announcements/nearby`, `POST /api/v1/routes/optimize`, `/api/v1/geo/tenants/{id}/hubs/nearby|nearest`, `pois/nearby`, `SSE /tile/{geohash}` | listées dans `GeoController` | « Relais proches » existe déjà dans `tnt-geo-core` (hubs) ; il manque seulement la jonction avec les profils de relais Go et la distance routière. `announcements/nearby` règle le tri par proximité du tableau livreur sans MAAS. |
| ETA et position en direct | calcul côté Core, flux SSE | Hors MAAS ; MAAS ne sert qu'au tracé et au recalcul. |
| Aucune CSP dans le dépôt | — | Si les tuiles sont servies par MAAS directement (sessions de tuiles), autoriser `map.yowyob.com` dans `connect-src` et `img-src`. |
| Fichier mort `app/api/route/route.ts` | — | À supprimer. |

**Couverture géographique : risque majeur.** Le parcours d'envoi de Go couvre le Cameroun **et la Côte d'Ivoire**. Le guide MAAS indique que tout ne répond que dans la région chargée : Yaoundé (développement léger), **Cameroun par défaut**, Afrique sur un très gros serveur « non essayé ». Sans extension de la zone, la recherche, le géocodage et l'itinéraire échouent en Côte d'Ivoire. À demander à l'équipe MAAS avant de retirer OSRM et Nominatim pour ce pays.

## 5. Plan proposé (non démarré)

1. **Vérifier avec un vrai jeton** : un appel `places/autocomplete` et un `tiles/styles/by-name/basemap` avec le jeton d'un utilisateur Go (client `tibntick-backend`). Confirmer le préflight CORS et le quota.
2. **Publier le SDK Java** (équipe MAAS) ou décider du repli `WebClient`.
3. **Core** : port, adaptateur, service, contrôleur, configuration, tests (MockWebServer) et un test d'intégration sur le Core réel ; documenter les routes.
4. **Frontend Go** : service `maps`, MapLibre, remplacement d'OSRM et de CARTO, états de chargement/erreur/vide.
5. **Frontend POINT** : même service, mêmes composants.
6. Repli à garder tant que MAAS dev est incomplet : géocodage vide → saisie libre (comme `StreetSearch`) ; itinéraire en échec → ligne droite pointillée (comme `MapLeaflet` aujourd'hui).

## 6. Questions ouvertes pour le mainteneur (réponses recommandées)

Les trois questions du recensement du front Go :

1. **Serveur de tuiles ou fournisseur** → MAAS (style `basemap`). Reste à décider le mode d'accès : relais par le Core ou sessions de tuiles (ci-dessous). Attribution OpenStreetMap à conserver.
2. **Service de routage** → MAAS `routing/route`, **derrière le Core**, pour que le prix ne dépende plus du navigateur. Profils : voiture, vélo, moto, piéton selon `TransportMode`.
3. **Recherche de lieux (Cameroun, Côte d'Ivoire)** → `places/autocomplete` de MAAS via le Core, remplaçant `/api/addresses/search` pour les propositions ; **conditionnée à la couverture Côte d'Ivoire** du serveur MAAS. D'ici là, garder `/api/addresses/search` et corriger son repli (pays et ville en dur).

Questions explicitées le 2026-12-21 :

- **Tuiles : relais par le Core ou sessions de tuiles ?** Recommandation : sessions de tuiles pour les tuiles seulement (le Core garde style, itinéraire, adresses). Conditions à faire confirmer par **Savio** (propriétaire du service et de ses quotas) : (1) les requêtes de tuiles avec jeton de session comptent-elles dans le quota de `tibntick-backend` ? (2) MAAS accepte-t-il les requêtes depuis les origines de Go, de POINT et du local (GET avec `?token=`) ? Si (1) est « oui », l'avantage disparaît et il faut un quota plus haut, accordé par Savio.
- **SDK Java publié ou adaptateur `WebClient` ?** Recommandation révisée : adaptateur `WebClient` pour la première version (SDK synchrone, client à créer par requête, dépendance à une publication extérieure), derrière `IMapsPort`. Le SDK reste possible s'il est publié dans le registre GitLab avec une version fixe.
- **Quota** : la limite par défaut (1000 requêtes par minute et par client) se change côté MAAS (`maas.kernel.client-quotas`) **par Savio**, pas par l'équipe MAAS. À lui demander en même temps : le relèvement du quota de `tibntick-backend`, la confirmation des deux points ci-dessus et l'extension de la zone à la Côte d'Ivoire.

## 7. Réalisation du premier lot dans le Core (2026-12-21, D-226)

Fait dans `tnt-go-freelancer-point-back-core`, sur la branche `feat/unique-tenant-no-system-tenant` :

| Élément | Où |
|---|---|
| Port sortant `IMapsPort` et modèles (`LatLon`, `PlaceSuggestion`, `GeocodeMatch`, `ReverseGeocode`, `RouteEstimate`, `MapTile`) | `application/port/out`, `domain/model/maps` |
| Adaptateur `WebClient` `MaasMapsAdapter` : jeton Kernel **de l'utilisateur connecté** (lu dans `JwtAuthenticationToken`), 401 sans appel à MAAS s'il n'y en a pas ; erreurs MAAS traduites (403, 429 conservés, 5xx → 502, injoignable → 503) | `adapter/out/maps` |
| Service `MapsService` : validation, caches (tuiles bornées en octets, style, suggestions, géocodage, itinéraires), style réécrit pour que les tuiles repassent par le Core | `application/service` |
| Routes `/api/v1/gofp/maps` : `GET autocomplete`, `GET geocode`, `GET reverse`, `POST route`, `GET style`, `GET tiles/{tileSet}/{z}/{x}/{y}` | `adapter/in/web/MapsController` |
| Configuration `tnt.maas.*` | `config/GofpMapsProperties`, `GofpMapsConfig` |

Tests : `MaasMapsAdapterTest` (9, faux serveur MAAS) et `MapsFullStackIT` (3, application réelle : le jeton de l'utilisateur arrive jusqu'à MAAS, le style est réécrit, une tuile de 120 Ko revient entière avec `Cache-Control` et n'est demandée qu'une fois, un appelant anonyme est refusé sans appel à MAAS).

À savoir :

- **Jackson** : Spring 7 décode avec Jackson 3 ; l'adaptateur lit donc les réponses en texte et les analyse avec le `ObjectMapper` (Jackson 2) du Core.
- **Corps des tuiles** : la limite de 256 Ko du codec par défaut aurait coupé des tuiles de 350 Ko ; elle est portée à 8 Mo pour ce client.
- **Caches** : ils ne gardent que des données de carte, jamais rien de propre à un utilisateur ; le calcul d'une entrée manquante est lancé avec le contexte (donc le jeton) du premier appelant.
- **Pas encore fait** : calcul de la distance du prix côté Core (§ 4.4, à faire ensuite), route « relais proches » (§ 4.3), vérification avec un vrai jeton (§ 5.1), frontends Go et POINT (MapLibre, service `maps`), `Retry-After` du 429, session de tuiles (non retenue, D-226).

## 8. Distance du prix, relais proches, adresses (2026-12-21, D-227)

- `RouteMetricsService` (module Go) : itinéraire MAAS entre les deux adresses, jeton de l'utilisateur, mode selon le moyen de transport ; plancher à la ligne droite ; secours sur les chiffres du navigateur ; branché sur `createDeliveryNeed` et `createAnnouncement` (injection optionnelle, comme les autres collaborateurs de ces services).
- `GET /api/v1/gofp/relay-point-profiles/nearby` (voir D-227 pour les bornes).
- `GET /api/addresses/search?query&city&country` : pays de repli paramétrable.
- Tests : `RouteMetricsServiceTest` (5), `DeliveryNeedCoreDistanceTest` (2), `NearbyRelayPointsTest` (3), `MapsFullStackIT` (+1 cas) ; suite du module : 763 tests verts.
- Non fait : tarification fine par tronçon (aller-retour, relais intermédiaire) ; pas de test avec un vrai jeton contre `map.yowyob.com` (permission du client local `prod-platform-backend` à déclarer chez Savio).

