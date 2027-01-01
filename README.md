# TiiBnTick Core

**Le cœur métier de la plateforme logistique TiiBnTick** : livraison, relais, agences, facturation et portefeuille,
pour les marchés africains, au-dessus du Kernel Yowyob.

Monolithe modulaire réactif, architecture hexagonale, un seul module exécutable.
Java 21 · Spring Boot 4 · WebFlux · R2DBC · PostgreSQL/PostGIS · Kafka · Redis · MinIO

[![Java](https://img.shields.io/badge/Java-21-007396?logo=openjdk)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.6-6DB33F?logo=springboot)](https://spring.io/projects/spring-boot)
[![Licence](https://img.shields.io/badge/Licence-Propriétaire-red)](#auteurs-et-propriété)
[![Version](https://img.shields.io/badge/version-0.0.1-blue)](pom.xml)

---

## Sommaire

1. [Ce que fait le Core](#1-ce-que-fait-le-core)
2. [Démarrage rapide](#2-démarrage-rapide)
3. [Architecture](#3-architecture)
4. [Identité, rôles et sécurité](#4-identité-rôles-et-sécurité)
5. [API REST](#5-api-rest)
6. [Événements Kafka](#6-événements-kafka)
7. [Base de données et Liquibase](#7-base-de-données-et-liquibase)
8. [Configuration](#8-configuration)
9. [Build et tests](#9-build-et-tests)
10. [Observabilité](#10-observabilité)
11. [Livraison et déploiement](#11-livraison-et-déploiement)
12. [Documentation du dépôt](#12-documentation-du-dépôt)
13. [Règles de travail](#13-règles-de-travail)
14. [Dépannage](#14-dépannage)
15. [Auteurs et propriété](#auteurs-et-propriété)

---

## 1. Ce que fait le Core

`tiibntick-core` est un dépôt Maven multi-modules. Toute la logique métier y vit ; les applications des produits
(interfaces web et mobiles, BFF) ne font qu'appeler son API. Un seul module est exécutable :
[`tnt-bootstrap`](tnt-bootstrap/README.md), qui assemble tous les autres.

### Les produits servis

| Produit | Rôle | Module principal |
|---|---|---|
| **TiiBnTick GO / Freelance** | Client qui envoie un colis, livreur qui le transporte, mise en relation par annonces, offres et appariement TOPSIS/AHP | `coreBackend/tnt-go-freelancer-point-back-core` |
| **TiiBnTick POINT** (point relais) | Mini-organisation d'un commerçant : flotte, guichet, dépôt et retrait de colis, annonces, équipe, envois au guichet | `coreBackend/tnt-go-freelancer-point-back-core` |
| **TiiBnTick Agency** | ERP d'agence de livraison : antennes, personnel, affectations, commissions, conformité | `coreBackend/tnt-agency-back-core` (14 sous-modules) |
| **TiiBnTick Link** | Réseau de nœuds, tableau d'annonces, zones DAO, gamification | `coreBackend/tnt-link-back-core` |
| **TiiBnTick Market** | Découverte de prestataires, devis, commandes | `coreBackend/tnt-market-back-core` |
| **Plateforme d'administration** | Supervision, validations, arbitrage, règles monétaires (spécification en cours) | `docs/plateforme-administration/specifications.md` |

### Capacités transversales

- **Livraison de bout en bout** : annonce, offres, affectation, suivi d'état du colis, preuves, incidents, litiges.
- **Codes de remise** : code de retrait et de livraison, cinq essais maximum, plusieurs modes de destinataire,
  changement de lieu de livraison avec supplément.
- **Point relais** : dépôt, retrait, capacité, rappels de fin de garde, envois au guichet, affectation directe à un
  chauffeur du point, images des objets (stockage MinIO).
- **Argent** : portefeuille Kernel de l'utilisateur, paiement d'une livraison par transfert, séquestre, prélèvement
  de la plateforme, encaissements en espèces, règlements impayés avec relances, relevés mensuels (CSV).
- **Facturation** : langage de règles de tarification propre (DSL), coût opérationnel, factures multi-pays, rapports.
- **Cartographie** : MAAS Yowyob comme seul fournisseur (géocodage, itinéraires, relais de tuiles en flux avec cache).
- **Temps réel** : flux SSE et GPS, présence, discussion commune (`tnt-chat-core`).
- **Hors ligne** : synchronisation différentielle pour les applications mobiles.
- **Notifications** : pont vers le moteur du Kernel (e-mail, SMS, WhatsApp, push, in-app), gabarits fr/en.
- **Multilingue** : français et anglais (autres langues prévues), langue choisie par compte.
- **Preuve** : ancrage blockchain transversal (`tnt-trust-core`), désactivé par défaut (`TNT_TRUST_ENABLED=false`).

---

## 2. Démarrage rapide

### Prérequis

- **JDK 21** (Eclipse Temurin recommandé, par exemple via SDKMAN)
- Maven 3.9+
- Docker et Docker Compose v2

### Infrastructure locale

```bash
cd tnt-bootstrap
docker compose up -d
```

Lance PostgreSQL/PostGIS 17, Redis, Kafka (KRaft, sans ZooKeeper), MinIO, Elasticsearch, Prometheus, Grafana, Zipkin
et un serveur de tuiles.

| Service | Port hôte |
|---|---|
| PostgreSQL | **5433** (variable `DB_PORT`) |
| Redis | 6379 |
| Kafka | 9092 et 9094 |
| MinIO | 9000 (S3), 9001 (console) |
| Elasticsearch | 9200 |
| Prometheus | 9090 |
| Grafana | 3100 |
| Zipkin | 9411 |

### Compilation

```bash
# Tous les modules
mvn clean install -DskipTests

# tnt-bootstrap et ce dont il dépend
mvn -pl tnt-bootstrap -am clean package -DskipTests
```

> **Toujours `-am`** quand on construit un module seul : sans lui, Maven lit des JAR périmés dans `~/.m2`.

### Lancement

```bash
mvn -pl tnt-bootstrap spring-boot:run
# ou
java -jar tnt-bootstrap/target/tnt-bootstrap-0.0.1.jar
```

Les valeurs par défaut de `application.yml` visent l'infrastructure locale ci-dessus. Les secrets (clés du Kernel,
jeton de signature) se fournissent par variables d'environnement, jamais dans le dépôt.

### Lancement complet en conteneur

```bash
cd tnt-bootstrap
docker compose --profile app up -d
```

| Service | URL locale |
|---|---|
| API REST | http://localhost:8080 |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Santé | http://localhost:8080/actuator/health |
| Métriques | http://localhost:8080/actuator/prometheus |
| Console MinIO | http://localhost:9001 |
| Grafana | http://localhost:3100 |
| Zipkin | http://localhost:9411 |

---

## 3. Architecture

### Couches

`pom.xml` liste les modules **dans l'ordre de construction, qui est aussi l'ordre des dépendances**. 41 modules à la
racine, plus 14 sous-modules sous l'agrégateur Agency.

```
L0   foundation/   yow-event-kernel          Bus Kafka, motif Outbox, idempotence des consommateurs
                   yow-i18n-kernel           i18n (fr, en, pidgin), devises
L1   foundation/   tnt-common-core           Types partagés, PermissionMatcher
                   tnt-auth-core             Pont JWT Kernel → TntSecurityContext
                   tnt-roles-core            TntRole, @RequirePermission, cache RBAC
                   tnt-platform-gateway-core Clients plateforme (Client-ID / clé d'API), proxy auth et SSO du Kernel
                   tnt-i18n-core             Textes et langue par compte
L2   identity/     tnt-actor-core            Livreurs, freelances, position GPS, KYC
                   tnt-organization-core     Organisations, agences, antennes, hubs
                   tnt-tp-core               Tiers, fidélité, évaluations
                   tnt-administration-core   Gouvernance, registre des administrateurs, RGPD, onboarding d'agence
L3   logistics/    tnt-geo-core              PostGIS, géocodage MAAS, points relais, zones
                   tnt-route-core            A*, tournées OR-Tools, ETA
                   tnt-delivery-core         Missions, colis, annonces, offres, codes de remise
                   tnt-dispute-core          Litiges, preuves, médiation
                   tnt-incident-core         Incidents, escalades
                   tnt-realtime-core         SSE, GPS en flux, présence
                   tnt-sync-core             Synchronisation hors ligne
                   tnt-notify-core           Notifications via le Kernel
                   tnt-media-core            QR code, PDF, fichiers MinIO
                   tnt-chat-core             Discussion commune
L4   business/     tnt-resource-core         Véhicules, équipements
                   tnt-product-core          Catalogue
                   tnt-inventory-core        Stock des hubs
                   tnt-sales-core            Commandes, dispatch
                   tnt-accounting-core       Comptabilité OHADA
                   tnt-hrm-core              Ressources humaines
                   tnt-legacy-documents-core Documents hérités
L5   billing/      tnt-billing-dsl           Langage de règles (analyseur maison, sans ANTLR)
                   tnt-billing-pricing       Prix de vente, commissions
                   tnt-billing-cost          Coût opérationnel
                   tnt-billing-invoice       Factures, TVA multi-pays
                   tnt-billing-wallet        Portefeuille, séquestre, règlements, relevés
                   tnt-billing-report        Revenus, KPI, export CSV
                   tnt-billing-templates     Gabarits de politique tarifaire
L6   trust/        tnt-trust-core            Ancrage blockchain transversal (dépend vers le bas, jamais l'inverse)
L6b  coreBackend/  tnt-go-freelancer-point-back-core   GO, Freelance et POINT
                   tnt-agency-back-core      Agency (agrégateur de 14 sous-modules)
                   tnt-link-back-core        Link
                   tnt-market-back-core      Market
L7   tnt-bootstrap                           Seul module exécutable, port 8080
```

Sous-modules Agency : `eventing`, `org`, `staff`, `workforce`, `assignment`, `commission`, `billing`, `onboarding`,
`intake`, `inbox`, `fleet-local`, `compliance`, `analytics`, `sync` (tous préfixés `tnt-agency-` et suffixés `-core`).

**Règle de couche stricte** : un module ne déclare jamais de dépendance Maven vers une couche plus haute. Quand un module
bas a besoin d'une capacité plus haute, il possède un **port sortant** et c'est le module haut qui fournit l'adaptateur.
Les tests ArchUnit de `tnt-bootstrap` surveillent ces règles.

### Forme d'un module (hexagonale)

```
adapter/in/{web,kafka}         Contrôleurs REST, consommateurs Kafka
adapter/out/{persistence,...}  Dépôts R2DBC, entités, publieurs, clients HTTP
application/port/in            Cas d'usage (interfaces)
application/port/out           Ports sortants (souvent préfixés I)
application/service            Implémentations des cas d'usage
domain/{model,event,exception,policy}
config                         @Configuration du module, importée par tnt-bootstrap
```

Les appels entre modules passent par des **ports**, jamais par des classes importées d'un autre module
(hors types partagés de `tnt-common-core`).

### Le rôle de `tnt-bootstrap`

Il ne contient aucune logique métier. Il importe la configuration de chaque module (`TntCoreConfig`), fournit les beans
partagés (`tntKafkaTemplate`, `tntObjectMapper`), enregistre rôles et réglages, expose les points d'actuator
`tnt-modules` et `tnt-kernel`, et porte **tous les tests d'intégration de bout en bout** (Testcontainers) ainsi que les
tests d'architecture.

### La frontière avec le Kernel Yowyob

Les artefacts `yowyob.comops.api:RT-comops-*` sont une **dépendance externe en lecture seule**, propriété de l'équipe
Kernel : ne jamais les modifier ni les copier dans ce dépôt. Le Kernel possède l'authentification, les comptes, les
organisations, le portefeuille, les notifications et le stockage. Le Core l'appelle en relayant le jeton de
l'utilisateur. **Règle : aucune nouvelle fonction ne s'appuie sur un compte de service Kernel.**

---

## 4. Identité, rôles et sécurité

### Un seul tenant, l'isolation par portée

Tout utilisateur vit dans l'unique tenant du Kernel (`tid` identique pour tous). Les **espaces** (ce que le Core appelait
« tenant ») sont isolés entre eux **par portée** : identifiants d'organisation, d'agence ou d'espace. Toute règle qui
protège une donnée « par tenant » se lit donc « par portée ». Il n'y a plus de tenant système. Détail :
`docs/architecture/chantiers/tenant-unique-et-catalogue-des-roles.md`.

### Deux sortes d'appelants

| Appelant | Authentification | Chaîne de sécurité |
|---|---|---|
| **Utilisateur** (application GO, POINT, etc.) | `Authorization: Bearer <JWT du Kernel>` | catch-all JWT |
| **Backend de plateforme** (BFF d'un produit) | `X-Client-Id` + `X-Api-Key` sur `/api/v1/auth/**`, `/api/v1/sso/**`, `/api/v1/onboarding/**`, `/api/v1/platform/**` | chaîne dédiée, prioritaire |

Un client de plateforme authentifie **le backend appelant**, pas l'utilisateur final. Ses droits sont des portées
`ressource:action` (jokers `ressource:*` et `*`), évaluées par `PermissionMatcher` et jamais par `hasAuthority()`.
Administration : `/api/v1/admin/platform-clients/**` (réservé à `TNT_ADMIN`). Guides :
`docs/auth/platform-client-management-design.md` et `docs/auth/platform-client-onboarding-guide.md`.

La passerelle relaie l'essentiel de l'API d'authentification du Kernel (connexion, OTP, sessions, MFA, SSO) et un test
vérifie que chaque opération du contrat Kernel est couverte.

### Rôles

Seize rôles TiiBnTick, provisionnés au démarrage dans le Kernel (`tnt.roles.provision-on-startup`). La source de vérité
pour l'évaluation des droits est l'énumération `TntRole`.

| Portée | Rôles |
|---|---|
| Système | `TNT_ADMIN` |
| Organisation | `ORG_ADMIN`, `RELAY_POINT_OWNER` |
| Agence | `AGENCY_MANAGER`, `BRANCH_MANAGER`, `PERMANENT_DELIVERER`, `RELAY_OPERATOR`, `AGENCY_HUB_OPERATOR`, `RELAY_POINT_MANAGER`, `RELAY_POINT_DRIVER` |
| Espace | `FREELANCER`, `CLIENT`, `SUPPORT_AGENT`, `MEDIATOR`, `MARKET_PROVIDER`, `MARKET_MODERATOR` |

- **`TNT_ADMIN` ne vient pas du Kernel** : il est tenu par le registre du Core (`tnt_platform_role_grants`). Les premiers
  administrateurs se désignent par `TNT_FIRST_ADMIN_USER_IDS`.
- Le **catalogue complet** (rôles, permissions, routes qui les exigent) est **généré** depuis le code :
  [`docs/architecture/catalogue-des-roles.md`](docs/architecture/catalogue-des-roles.md). Ne pas l'éditer à la main :
  `RoleCatalogueDocumentTest` échoue s'il est périmé. Pour le régénérer :
  ```bash
  mvn -o -q -pl tnt-bootstrap -am test -Dtest=RoleCatalogueDocumentTest -Dcatalogue.update=true
  ```
- Contrôle d'accès : annotation `@RequirePermission` (aspect `TntPermissionAspect`), cache Redis
  (`tnt.roles.cache-ttl`).

### Profils d'un compte

Un même compte peut porter un profil **livreur** et un profil **client**. GO et Freelance ne sont pas des rôles mais
deux **modes de mise en relation** ; les rôles métier sont livreur et client.

---

## 5. API REST

- **Swagger UI** : `/swagger-ui.html` · **contrat** : `/v3/api-docs` (activés par profil, voir `springdoc.*`).
- Environ **270 classes de contrôleurs**. Le contrat complet fait foi dans Swagger ; les docs `docs/api/rest.md` et
  `ENDPOINT_TEST_REPORT.md` en donnent un état plus ancien.

### Cartographie par domaine

| Domaine | Préfixes principaux |
|---|---|
| Authentification et SSO (passerelle du Kernel) | `/api/v1/auth/**`, `/api/v1/sso/**` |
| Onboarding d'agence | `/api/v1/onboarding/agency` |
| Profils et acteurs | `/api/v1/actors/me`, `/api/v1/users`, `/api/v1/me/language`, `/api/v1/kyc`, `/api/v1/deliverers`, `/api/v1/freelancers`, `/api/v1/freelancer-orgs` |
| GO, Freelance, POINT | `/api/v1/gofp/**` (`freelancer-profiles`, `relay-point-profiles`, `clients`, `users`, `cash-collections`, `maps`, `files`, `notifications`), `/api/announcements`, `/api/delivery-needs`, `/api/freelancers` |
| Livraison, colis, codes | `/api/v1/deliveries/**`, `/api/v1/parcel-codes/**`, `/api/v1/contacts` |
| Incidents, litiges | `/api/v1/incidents/**`, `/api/v1/disputes/**` |
| Géographie, itinéraires | `/api/v1/geo/**`, `/api/v1/routes/**` |
| Temps réel et discussion | `/api/v1/realtime/sse`, `/api/v1/realtime/gps`, `/api/v1/chat/**` |
| Hors ligne | `/api/v1/sync/**` |
| Notifications, i18n, médias | `/api/v1/notifications`, `/api/v1/i18n`, `/api/v1/media/**` |
| Facturation et portefeuille | `/api/v1/billing/{policies,pricing,invoices,dsl,reports,debts}`, `/billing/kernel-wallet`, `/billing/cost` |
| Agency | routes des sous-modules `tnt-agency-*` |
| Link et Market (backends de plateforme) | `/api/v1/platform/link/**`, `/api/v1/platform/market/**` |
| Administration | `/api/v1/admin/**` (`platform-clients`, `platform-admins`, `roles`, `persons`, `parcels`, `parcel-rules`, `money-rules`, `market-rules`, `settings`, `terms`, `ratings`, `notifications`, `media`, `role-sync-outbox`, …) |
| Preuve | `/tnt/trust` |

### Exemple : tester le DSL de tarification

```
# Conditions
weight <= 5 AND distance <= 10
packageType IN [FRAGILE, ELECTRONICS] AND distance BETWEEN 5 AND 20

# Actions
SET_BASE 1000 XAF

# Validation
POST /api/v1/billing/dsl/validate   {"expression":"..."}
```

---

## 6. Événements Kafka

- Kafka en mode KRaft. **Motif Outbox** : les événements de domaine sont écrits en base dans la même transaction, puis
  relayés (`yow.event.relay.*`), avec **idempotence côté consommateur** (`yow.event.idempotency.*`, conservation 35 jours).
- Un sujet par **agrégat** (par exemple `tnt.delivery.events`, `tnt.actor.*`, `tnt.route.*`, `gofp.*`).
- Les écouteurs doivent attendre leur travail et ne jamais avaler une erreur (règle surveillée par les tests d'architecture).
- Réglage fin : `tnt.kafka.*` (concurrence, temps d'attente, reprises, rétention).
- Carte complète producteurs et consommateurs : [`docs/infrastructure/kafka.md`](docs/infrastructure/kafka.md) ; guide
  illustré : `docs/kafka/guide-kafka-tiibntick.html`.

---

## 7. Base de données et Liquibase

- PostgreSQL + PostGIS, accès **réactif** (R2DBC). Le pilote JDBC ne sert qu'à Liquibase et reste en portée `runtime`
  (l'`enforcer` l'impose).
- Un schéma par domaine (`tnt_actor`, `tnt_geography`, `tnt_link`, `tnt_market`, `tnt_media`, `tnt_route`, `tnt_trust`,
  `billing`, `accounting`, `administration`, `sales`, `pricing`, `event_bus`, `agency_*`, …). 45 journaux maîtres.
- Le journal `tnt-core-master.yaml` assemble les changelogs de tous les modules.

### Règles Liquibase (obligatoires)

- **Ne jamais modifier un changeset déjà fusionné** (identifiant, auteur, fichier, corps) : les bases de production
  en gardent la somme de contrôle et l'application refuserait de démarrer. On corrige **en avant**, par un nouveau
  changeset numéroté `NNN-<quoi>.yaml`, déclaré dans le `*-master.yaml` du module.
- Préférer les DDL idempotents (`IF NOT EXISTS`, préconditions). Toute suppression exige une décision explicite du
  mainteneur, écrite dans le commentaire du changeset.
- Porte de production : `LiquibaseMasterChangelogIntegrationTest` applique le vrai journal maître sur PostGIS
  (validation, rejeu idempotent, mise à niveau d'une base peuplée). À lancer après toute modification de changelog :
  ```bash
  mvn -o verify -Pintegration-tests -pl tnt-bootstrap -am -Dtest=NoSuchTest \
      -Dsurefire.failIfNoSpecifiedTests=false -Dit.test=LiquibaseMasterChangelogIntegrationTest \
      -Dfailsafe.failIfNoSpecifiedTests=false
  ```

---

## 8. Configuration

Tout se règle par variables d'environnement, lues dans `tnt-bootstrap/src/main/resources/application.yml`.
Les valeurs ci-dessous sont les défauts de développement.

### Socle

| Variable | Défaut | Rôle |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | — | `test`, `staging`, `prod` (voir plus bas) |
| `SERVER_PORT` | `8080` | Port HTTP |
| `SERVER_MAX_HTTP_HEADER_SIZE` | `48KB` | Les jetons des propriétaires d'organisation dépassent 8 Ko |
| `DB_HOST` · `DB_PORT` · `DB_NAME` · `DB_USER` · `DB_PASSWORD` | `localhost` · `5433` · `tiibntick_core` · `tiibntick` · (à fournir) | PostgreSQL |
| `DB_SSL_MODE` | `disable` | Mode SSL de la base |
| `REDIS_HOST` · `REDIS_PORT` · `REDIS_PASSWORD` | `localhost` · `6379` · vide | Redis |
| `KAFKA_BOOTSTRAP` | `localhost:9092` | Kafka |
| `KAFKA_PARTITIONS` · `KAFKA_REPLICATION` | `3` · `1` | Création des sujets |
| `MINIO_ENDPOINT` · `MINIO_PUBLIC_ENDPOINT` | `http://localhost:9000` | MinIO |
| `MINIO_ACCESS_KEY` · `MINIO_SECRET_KEY` | (à fournir) | Clés MinIO |
| `CORS_ALLOWED_ORIGINS` | ports locaux des frontends | Origines autorisées (un refus renvoie un 403 vide) |
| `QR_HMAC_SECRET` | valeur factice | **À changer en production** |
| `ELASTICSEARCH_ENABLED` | `false` | Recherche Elasticsearch (désactivée par défaut) |

### Kernel et authentification

| Variable | Rôle |
|---|---|
| `TNT_KERNEL_BASE_URL` | Adresse de l'API du Kernel |
| `TNT_KERNEL_CLIENT_ID` · `TNT_KERNEL_API_KEY` | Identifiants de plateforme du Core auprès du Kernel |
| `JWT_ISSUER_URI` · `JWT_JWK_SET_URI` | Émetteur et clés publiques des jetons |
| `TNT_AUTH_ALLOW_ANONYMOUS` | `false` : refuse tout contexte sans jeton (ne l'ouvrir qu'en test) |
| `TNT_ROLES_AOP_ENABLED` · `TNT_ROLES_PERMISSION_MODE` · `TNT_ROLES_CACHE_TTL` | Contrôle des droits |
| `TNT_ROLES_PROVISION_ON_STARTUP` | Provisionne les rôles dans le Kernel au démarrage |
| `TNT_FIRST_ADMIN_USER_IDS` | Premiers administrateurs de la plateforme (liste blanche) |
| `TNT_PLATFORM_TENANT_ID` | Tenant unique (vide : valeur intégrée) |

### Métier

| Variable | Rôle |
|---|---|
| `TNT_GEO_PROVIDER` | `maas` : MAAS Yowyob est le seul fournisseur cartographique |
| `TNT_MAAS_CLIENT_ID` · `TNT_MAAS_API_KEY` | Identifiants MAAS (par défaut ceux du Kernel) |
| `TNT_MAAS_RELAY_CACHE_ENABLED` · `TNT_MAAS_RELAY_CACHE_MB` | Cache du relais de tuiles |
| `TNT_GOFP_FREELANCER_AUTO_APPROVE` · `TNT_GOFP_RELAY_AUTO_APPROVE` | Approbation automatique des livreurs et des points relais |
| `TNT_GOFP_RELAY_DEFAULT_PARCEL_CAPACITY` | Capacité par défaut d'un point relais |
| `TNT_GOFP_DELIVERY_OTP_PREVIEW` | Aperçu du code de livraison (test seulement) |
| `TNT_PAYMENTS_PLATFORM_WALLET_ID` | Portefeuille de la plateforme (prélèvement) |
| `TNT_WALLET_AUTO_PROVISION_ENABLED` | Création automatique du portefeuille |
| `TNT_NOTIFY_KERNEL_TEMPLATES_ENABLED` | Gabarits de notification du Kernel |
| `TNT_SENTIMENT_ENABLED` | Analyse de sentiment (modèle téléchargé au premier lancement, environ 400 Mo) |
| `TNT_TRUST_ENABLED` | Ancrage blockchain (désactivé par défaut) |
| `TNT_AGENCY_KAFKA_CONSUMERS_ENABLED` | Consommateurs Kafka du module Agency |

### Profils Spring

| Profil | Usage | Authentification | Rôles et droits |
|---|---|---|---|
| `test` | Tests locaux | contexte anonyme autorisé | aspect désactivé, pas de provisionnement |
| (aucun) | Développement | JWT requis | aspect actif |
| `staging` | Pré-production | JWT requis | aspect actif |
| `prod` | Production | JWT requis | aspect actif ; Swagger ouvert à la demande du mainteneur |

---

## 9. Build et tests

```bash
mvn clean install                                   # tout construire
mvn -pl billing/tnt-billing-dsl -am install         # un module et ses dépendances
mvn -pl logistics/tnt-delivery-core -am test        # tests unitaires d'un module
mvn -pl <module> test -Dtest=UneClasseTest          # une classe
mvn -pl <module> test -Dtest=UneClasseTest#methode  # une méthode
```

### Tests d'intégration

Ce sont des tests Spring complets (`*FullStackIT`, `*IntegrationTest`) sur PostgreSQL, Kafka et Redis réels. Ils sont
exclus de `test` et s'activent avec le profil `integration-tests` :

```bash
TNT_IT_KAFKA_BOOTSTRAP=localhost:19793 \
mvn -pl tnt-bootstrap -am verify -Pintegration-tests \
    -Dtest=NoSuchTest -Dit.test=MonTestFullStackIT \
    -Dsurefire.failIfNoSpecifiedTests=false -Dfailsafe.failIfNoSpecifiedTests=false
```

- `-am` est **obligatoire** (sinon JAR périmés de `~/.m2`).
- Ne pas lancer deux `mvn` en parallèle sur la même base.
- Pour toute la suite, **une JVM par classe** (`-Dfailsafe.reuseForks=false`) : une seule JVM épuise les connexions de
  PostgreSQL.
- Quelques tests appellent le vrai service de cartes : un échec réseau passager est possible.

### Garde-fous

- **Tests d'architecture** (ArchUnit) dans `tnt-bootstrap` : couches, identité, écouteurs Kafka. Certaines règles sont
  déjà en échec sur `main` (dette connue, voir `docs/DETTE_ARCHITECTURE.md`) ; ne pas l'aggraver.
- **Maven `enforcer`** : interdit `commons-logging`, `log4j` et `org.postgresql` en portée `compile`.
- **JaCoCo** s'exécute à `verify` (le seuil est présent mais désactivé).
- `spring-boot-maven-plugin` est désactivé partout sauf dans `tnt-bootstrap`.
- Règle de l'équipe : **écrire et exécuter** un test d'intégration avant d'affirmer qu'une fonction est vérifiée.

---

## 10. Observabilité

| Point | Rôle |
|---|---|
| `GET /actuator/health` | État global. `DEGRADED` (HTTP 200) signale des entrées mortes dans la file de synchronisation des rôles vers le Kernel |
| `GET /actuator/health/liveness` · `/readiness` | Sondes Kubernetes / Docker |
| `GET /actuator/info` | Version, heure de construction, modules |
| `GET /actuator/tnt-modules` · `/actuator/tnt-kernel` | Modules enregistrés, état du lien Kernel |
| `GET /actuator/prometheus` | Métriques |
| `POST /actuator/loggers/com.yowyob.tiibntick` | Niveau de journal à chaud, corps `{"configuredLevel":"DEBUG"}` |

Traces : Zipkin (`ZIPKIN_ENDPOINT`, échantillonnage `TRACING_SAMPLING`). Tableaux de bord : Grafana.
Un indicateur de santé existe par dépendance (base, Kafka, Redis, MinIO, OR-Tools, Kernel, rôles).

---

## 11. Livraison et déploiement

Le dépôt de référence est GitHub : `tiibntick-org/TiiBnTick-core` (remote `origin`). Un miroir GitLab existe (remote `gitlab`).

**Chaîne de déploiement du serveur de développement** : une poussée sur `main` déclenche
`.github/workflows/notify-yowyob.yml`, qui prévient le miroir `yowyob/tiibntick-core`. Le miroir se recopie, un crochet
appelle le receveur GitLab Yowyob, et le pipeline (`.gitlab-ci.yml`, modèle partagé de l'équipe DevOps) construit
l'image, la publie et la déploie sur le serveur de développement. **Toute poussée sur `main` redéploie donc le Core en
développement**, y compris un changement de documentation.

- Le passage en **production** est une opération séparée et manuelle (jamais déclenchée par le pipeline).
- Le `.env` réel vit sur le serveur, jamais dans le dépôt.
- Deux Dockerfile coexistent : celui de la racine construit le JAR lui-même (pipeline) ; celui de `tnt-bootstrap/` attend
  un JAR déjà construit (usage local).
- L'image s'appuie sur **Debian** (`eclipse-temurin:21-jre`) : les bibliothèques JNI d'OR-Tools exigent `glibc`,
  **Alpine n'est pas supporté**.
- Mode d'emploi détaillé : [`docs/deploiement/LISEZ-MOI.md`](docs/deploiement/LISEZ-MOI.md).

Les profils Maven `gitlab-ci` (actif sur `CI_JOB_TOKEN`) et `release` (sources et javadoc pour le registre de paquets)
existent aussi.

---

## 12. Documentation du dépôt

| Besoin | Document |
|---|---|
| Vue d'ensemble, par où commencer | [`docs/_index.md`](docs/_index.md), [`docs/architecture/overview.md`](docs/architecture/overview.md) |
| Tous les modules, une ligne chacun | [`docs/architecture/modules.md`](docs/architecture/modules.md) |
| Où trouver quoi dans le code | [`docs/knowledge/project-map.md`](docs/knowledge/project-map.md) |
| Rôles et permissions (généré) | [`docs/architecture/catalogue-des-roles.md`](docs/architecture/catalogue-des-roles.md) |
| **Registre des décisions** | [`docs/decisions/registre-decisions.md`](docs/decisions/registre-decisions.md) |
| **Spécification de la plateforme d'administration** | [`docs/plateforme-administration/specifications.md`](docs/plateforme-administration/specifications.md) |
| Chantiers (conception, décisions, cibles) | [`docs/architecture/chantiers/`](docs/architecture/chantiers) |
| Contrat du Kernel (copie locale) | [`docs/kernel-api/`](docs/kernel-api) (mise à jour : `scripts/fetch-kernel-openapi.sh`) |
| Clients de plateforme | [`docs/auth/`](docs/auth) |
| Kafka, base, Docker, supervision | [`docs/infrastructure/`](docs/infrastructure) |
| Domaine : agrégats, événements, flux | [`docs/domain/`](docs/domain) |
| Conventions, style, tests | [`docs/development/`](docs/development) |
| Audits et remédiations | [`docs/audits/`](docs/audits) |
| Diagrammes (PlantUML, PNG, SVG) | [`docs/diagrams/`](docs/diagrams) |
| État courant et problèmes connus | [`docs/memory/current-state.md`](docs/memory/current-state.md), [`docs/memory/known-problems.md`](docs/memory/known-problems.md) |
| Dette d'architecture | [`docs/DETTE_ARCHITECTURE.md`](docs/DETTE_ARCHITECTURE.md) |

Autres READMEs : [`tnt-bootstrap/README.md`](tnt-bootstrap/README.md), [`coreBackend/README.md`](coreBackend/README.md),
`coreBackend/tnt-agency-back-core/README.md` et `MODULES.md`.

---

## 13. Règles de travail

### Décisions et administration

- **Toute question posée au mainteneur est consignée** dans `docs/decisions/registre-decisions.md` : la question, les
  options telles qu'affichées, la réponse telle que donnée. Registre en ajout seulement, numérotation `D-NNN` continue ;
  on n'édite jamais une entrée passée, une décision renversée est une nouvelle entrée qui cite l'ancienne.
- **Tout besoin d'un administrateur** (validation, suspension, arbitrage, rejeu manuel, décision sur l'argent, réglage)
  est ajouté dans `docs/plateforme-administration/specifications.md`, dans le même commit que le code.
- Les documents de conception d'un chantier vivent versionnés sous `docs/architecture/chantiers/`.

### Git

- **Une branche dédiée par chantier** (`feat/...`, `fix/...`), fusionnée par pull request. Exception : une consigne
  explicite du mainteneur.
- **Commits en anglais**, style Conventional Commits (`feat(wallet): ...`, `fix(...)`, `docs(...)`), **sans
  coauteur**. Un commit porte l'identité de la personne qui l'écrit.
- Ne stager que les fichiers du chantier.
- Jamais de secret, jeton, mot de passe ou clé dans le dépôt, les journaux ou les commits.

### Code

- Tout est **réactif** (`Mono`/`Flux`) de bout en bout ; aucun appel bloquant en dehors de Liquibase.
- Préfixe `Tnt` pour les classes propres au Core, afin de ne pas les confondre avec celles du Kernel.
- Liquibase : **additif seulement** (voir §7).
- Le Kernel est en **lecture seule** ; les interfaces des produits ne vivent pas ici (chaque produit a son dépôt).

---

## 14. Dépannage

| Symptôme | Piste |
|---|---|
| `mvn` compile une ancienne version d'un module | Ajouter `-am` : les JAR de `~/.m2` sont périmés |
| Erreur PostgreSQL au démarrage | `docker compose exec postgres pg_isready -U tiibntick -d tiibntick_core` ; vérifier `DB_PORT` (**5433** en local) |
| Conflit Liquibase | Ne jamais éditer un changeset fusionné ; corriger en avant. En local seulement : `docker compose down -v` |
| Sujets Kafka manquants | `docker compose exec kafka kafka-topics --bootstrap-server localhost:9092 --list` |
| `too many clients already` pendant les tests | Une JVM par classe (`-Dfailsafe.reuseForks=false`) |
| 403 avec un corps vide depuis un navigateur | Origine absente de `CORS_ALLOWED_ORIGINS` |
| 431 sur une route authentifiée | Jeton volumineux : relever `SERVER_MAX_HTTP_HEADER_SIZE` |
| OR-Tools ne se charge pas | Non bloquant en développement (tournées désactivées) ; en production, utiliser l'image Debian |
| `/actuator/health` affiche `DEGRADED` | Entrées mortes dans la synchronisation des rôles vers le Kernel ; détail réservé aux administrateurs |
| Port 8080 occupé | `lsof -ti:8080` puis arrêter uniquement le processus concerné |

---

## Auteurs et propriété

| Couches | Auteur |
|---|---|
| L0 bus d'événements · L3 logistique · L5 facturation · L6 confiance · L7 bootstrap | **MANFOUO Braun** (responsable TiiBnTick) |
| L0 i18n · L2 organisation · L3 logistique · L4 comptabilité · L5 facturation | **PAFE Dilane** (voir `pom.xml`) |
| L2 tiers et administration · L4 métier | **FRANCOIS** (voir `pom.xml`) |

Les modules `coreBackend/` ont plusieurs contributeurs (le module Agency a été migré depuis l'ancien monolithe Agency). La passerelle, le déploiement et
l'infrastructure sont suivis par l'équipe DevOps Yowyob.

La bibliothèque Yowyob Kernel (`yowyob.comops.api`) est une dépendance externe, propriété de l'équipe Kernel :
ne pas la modifier ni la copier ici. Logiciel propriétaire, tous droits réservés.

---

*TiiBnTick : la logistique de confiance pour l'Afrique. Propulsé par Yowyob.*
