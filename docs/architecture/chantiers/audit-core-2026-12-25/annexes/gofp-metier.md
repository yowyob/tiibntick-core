# gofp-metier — audit du module `tnt-go-freelancer-point-back-core` (sécurité par objet et fonctions métiers)

Préfixe de chemin utilisé ci-dessous : `GOFP/` = `coreBackend/tnt-go-freelancer-point-back-core/src/main/java/com/yowyob/tiibntick/core/gofreelancer/`. `WEB/` = `GOFP/adapter/in/web/`, `SVC/` = `GOFP/application/service/`.

## Résumé
- Les flux récents (livraison, paiement, codes de remise, relais, changement de destinataire/lieu) sont bien gardés et testés. Les routes plus anciennes (`/api/v1/gofp/users|clients|freelancer-profiles`, `/api/v1/contacts`, `/api/addresses`, `/api/clients`, `/api/v1/gofp/files/**`, `/reroute`) n'ont **aucun contrôle d'objet** : tout compte connecté peut lire, écraser ou supprimer les données d'un autre.
- Risques majeurs : (1) fuite et écrasement des identités (e-mail, téléphone, CNI, NUI) et prise de contrôle d'un profil livreur ; (2) PII des destinataires/expéditeurs et adresses exactes renvoyées à tout compte par les routes d'annonces ; (3) frais de garde du relais fixés par le corps de la requête du livreur, et frais numériques jamais versés.
- Côté métier : effacement des données partiel, pas d'export, pas de valeur déclarée, preuve de livraison facultative et non géolocalisée.
- Aucune route de ce module n'a de limite de débit sauf 3 cas locaux ; quasi aucune liste n'est paginée.

## Constats

### GOFPM-001 · Identités et clients Go : routes sans aucun contrôle (lecture, écrasement, statut, suppression) · bloquant · BOLA / autorisation par fonction · confiance haute
- Où : `WEB/GofpUserController.java:29,37,45,53,61,66,76` ; `WEB/GofpClientController.java:30,38,46,54,62,67,72,108` ; `SVC/GofpUserService.java:33,74,79` ; `SVC/GofpClientService.java:89,128,190,200`.
- Constat : aucune de ces routes n'a `@RequirePermission` ni `@CurrentUser`. N'importe quel compte authentifié peut : lister **tous** les `GofpUser` (e-mail, téléphone, `cniNumber`, `nui` — champs de `domain/model/GofpUser.java:75-84`), chercher par e-mail (`/by-email/{email}`), changer le statut d'un utilisateur ou d'un client (`PATCH …/status`, qui réactive un compte suspendu par l'administrateur), supprimer physiquement une ligne (`DELETE`), et `POST` un corps complet qui **écrase** la ligne existante portant le même `coreUserId`/`coreClientId` (`GofpUserService:35-41`, `GofpClientService:89-95` : `existing` n'est utilisé que pour reprendre l'id et la date).
- Pourquoi c'est grave : un client curieux aspire la base des identités du marché ; un utilisateur sanctionné se remet `ACTIVE` lui-même, contournant `AdminClientController` (qui exige `gofp-admin:manage`) ; un attaquant remplace l'e-mail/téléphone d'une victime (détournement des notifications, codes de remise envoyés au mauvais numéro).
- Correctif proposé : réserver ces routes à `gofp-admin` (`@RequirePermission(resource="gofp-admin", action="read|manage")`) ; pour l'usage mobile, ne garder que `/me` (déjà fait dans `GofpUserMeController`) ; sur `POST`, ignorer le corps pour toute ligne qui n'est pas celle de l'appelant et ne jamais accepter `status/isActive/role` du corps. (effort : S)

### GOFPM-002 · Prise de contrôle du profil livreur d'un autre et modification de son quota · bloquant · BOLA + mass assignment · confiance haute
- Où : `WEB/GofpFreelancerProfileController.java:61-70,99,104,109,147,155,163` ; `SVC/GofpFreelancerService.java:73-82,246,298`.
- Constat : `POST /api/v1/gofp/freelancer-profiles` pose `coreUserId` = appelant (ligne 68) puis `createOrUpdate` retrouve la ligne par `coreFreelancerId` **pris dans le corps** et la remplace (`freelancer.setId(existing.getId())`, ligne 79). Si le `coreFreelancerId` est celui d'un autre livreur, la ligne de la victime est réécrite et son `coreUserId` devient celui de l'attaquant. Le corps fixe aussi `remainingDeliveries` (quota lu par `FreelancerQuotaService.hasRemainingQuota`), `isActive`, `totalDeliveries`, `failedDeliveries`, `commissionRate`, `subscriptionId`. De plus `GET /` et `/active-approved`, `/by-status/{s}` listent tous les livreurs avec le `GofpUser` hydraté (téléphone, CNI) ; `record-delivery-success|failure` (lignes 147, 155) permettent à n'importe qui de gonfler ou de salir les statistiques d'un livreur et de décrémenter son quota ; `DELETE /{id}` (ligne 163) supprime physiquement un livreur.
- Pourquoi c'est grave : un livreur s'attribue un quota illimité (contournement de l'abonnement), reprend le profil d'un concurrent, ou réactive son `isActive` après une désactivation administrative. Réputation et facturation faussées.
- Correctif proposé : `createOrUpdate` doit résoudre la ligne par `coreUserId` de l'appelant (jamais par un id du corps) et copier seulement une liste blanche de champs (nom commercial, registre, adresses) ; les compteurs/quota/statut/`commissionRate`/`subscriptionId` ne sont modifiables que par le serveur ou `gofp-admin` ; `record-delivery-*` et `DELETE` en `gofp-admin` ou supprimés (le Core crédite déjà les livraisons). (effort : M)

### GOFPM-003 · Carnet de contacts : lecture, création, modification, suppression sur n'importe quel utilisateur · bloquant · BOLA · confiance haute
- Où : `WEB/ContactController.java:34,44,49,55,60` ; `SVC/ContactUseCaseImpl.java:26,39,44,56,70`.
- Constat : `userId` vient du chemin (`GET /user/{userId}`) ou du corps (`createContact`), jamais du jeton ; `findById`/`deleteById` n'ont pas de filtre propriétaire ; aucun `@CurrentUser`. Les contacts portent prénom, nom, e-mail, téléphone.
- Pourquoi c'est grave : un compte lit le carnet de n'importe quel autre, peut y injecter un faux numéro (le téléphone de destinataire est repris ailleurs pour envoyer des codes) ou effacer les contacts d'un tiers.
- Correctif proposé : dériver `userId` du jeton, vérifier `contact.userId == caller` sur `get/update/delete`, 404 sinon. (effort : S)

### GOFPM-004 · Annonces : téléphone/e-mail du destinataire et de l'expéditeur, adresses exactes et coordonnées du livreur affectés renvoyés à tout compte connecté · bloquant · fuite de données personnelles · confiance haute
- Où : `SVC/AnnouncementViews.java:62-105` (`recipientEmail/Phone`, `shipperEmail/Phone`, adresses de ramassage et de livraison) ; `SVC/AnnouncementApplicationService.java:773-790` (`assignedFreelancerEmail/Phone`) ; `WEB/AnnouncementController.java:54` (`GET /api/announcements`), `:96` (`GET /{id}`), `:91` (`GET /client/{clientId}`).
- Constat : la liste des annonces ouvertes, le détail et la liste « par client » renvoient le même DTO complet à tout appelant authentifié, sans autre condition. `/client/{clientId}` répond pour n'importe quel identifiant (faille déjà signalée en D-228 §5, **toujours ouverte**, aucun test). Or D-… (registre, ~l.1062 et ~l.1767) a décidé que les événements et le suivi public masquent téléphone et adresse exacte et que « le détail reste réservé aux personnes concernées » : l'API des annonces ne le respecte pas.
- Pourquoi c'est grave : un client ou un livreur candidat voit les téléphones/adresses de tous les envois ouverts (cambriolage ciblé, contournement de la plateforme, démarchage). Un harceleur peut cibler une personne via son numéro de destinataire.
- Correctif proposé : une vue « candidat » (ville/quartier, coordonnées arrondies, nom abrégé, sans téléphone/e-mail) pour `GET /` et `/nearby` ; détail complet seulement pour le propriétaire, le livreur retenu (après sélection) et le personnel ; contrôle propriétaire sur `/client/{id}` (ou le retirer au profit de `/mine`). Test d'accès par rôle. (effort : M)

### GOFPM-005 · Adresses : liste de toutes les adresses du tenant, modification et suppression de n'importe laquelle · bloquant · BOLA · confiance haute
- Où : `WEB/AddressController.java:33,40,52,60` ; `SVC/AddressApplicationService.java:68-72,74-80,83-86` ; requête `logistics/tnt-geo-core/.../R2dbcAddressRepository.java:69-73` (`findAll(tenantId)` sans limite).
- Constat : `getAllAddresses` renvoie toutes les adresses du tenant (et, depuis le tenant unique D-211, ce tenant est celui de toute la plateforme), sans pagination. `update`/`delete` ne filtrent que par tenant : le lien propriétaire (`tnt_address_links`) n'est consulté que pour l'étiquette de type. Une adresse de domicile saisie par un client est lisible et supprimable par tous (suppression en cascade des liens).
- Pourquoi c'est grave : fuite massive d'adresses de domicile ; un compte peut modifier l'adresse de livraison d'une commande en cours (détournement de colis) ou supprimer l'adresse d'un tiers.
- Correctif proposé : `getAll` limité aux adresses liées à l'appelant (ou paginé et réservé au personnel) ; `update/delete` refusés si l'appelant n'est pas propriétaire (lien `owner_id`) ou personnel ; plafond sur `/search`. (effort : M)

### GOFPM-006 · Dépôt de fichiers : pas de contrôle de propriétaire, extension choisie par le client, fichiers d'identité servis sans authentification · bloquant · BOLA + stockage · confiance haute
- Où : `WEB/GofpFileUploadController.java:41-125,201` (profile-photo, cni-recto/verso, nui-photo, photo-card, commercial-register, packets/…/cover-image : aucun garde ; seuls les véhicules et les photos de relais sont gardés) ; `SVC/GofpFileUploadService.java:47-80` ; `GOFP/adapter/out/storage/LocalFileStorageAdapter.java:87-99` ; `GOFP/config/GofpSecurityConfig.java:38-43` et `GOFP/config/WebConfig.java:23-24`.
- Constat : (a) n'importe quel compte peut déposer ou **remplacer** la CNI recto/verso, le NUI, la carte photo ou la photo de profil d'un autre livreur (`freelancerId`/`coreUserId` du chemin, jamais comparé au jeton) : fraude au KYC. (b) `saveFilePart` garde l'extension du nom de fichier envoyé (`.html`, `.svg`…), sans liste blanche de types, sans plafond de taille ni contrôle du contenu. (c) `/uploads/**` est servi **sans authentification** (`GofpSecurityConfig:38-43`) sur la même origine que l'API : un `.html`/`.svg` déposé s'exécute en XSS stocké, et les pièces d'identité ne sont protégées que par un UUID dans le nom. (d) en cas d'échec d'écriture, l'adapteur renvoie `""` (lignes 97-99) et le service enregistre une URL vide comme succès.
- Pourquoi c'est grave : remplacement des pièces justificatives d'un livreur avant validation par l'administrateur, XSS exécuté dans l'origine de l'API, fuite de CNI par partage d'URL, disque local non partagé entre instances (fichiers perdus au redéploiement).
- Correctif proposé : garde `requireSelfOrStaff` sur chaque route ; liste blanche d'extensions/type MIME (jpeg, png, pdf) déterminée côté serveur, taille maximale, nom généré sans l'extension client ; servir les pièces d'identité via une route authentifiée (ou le stockage média du Kernel, comme les preuves de livraison) ; remonter l'erreur d'écriture au lieu de `""`. (effort : M)

### GOFPM-007 · `POST /api/v1/deliveries/{id}/reroute` : n'importe quel compte peut rediriger un livreur en transit · bloquant · autorisation par fonction + BOLA · confiance haute
- Où : `WEB/FreelancerReroutingController.java:34-47` ; `SVC/FreelancerReroutingService.java:49-95`.
- Constat : aucune permission ni vérification de partie (ni propriétaire, ni personnel). Le service lit la livraison dans le tenant plateforme, puis diffuse une alerte temps réel et envoie une notification push au livreur avec un `reason` et un `newRouteId` libres, non bornés ni validés.
- Pourquoi c'est grave : un tiers envoie à un livreur en transit un message de redirection choisi (hameçonnage, détournement du colis, harcèlement) ; `reason` est inséré tel quel dans la notification.
- Correctif proposé : réserver à l'expéditeur de la livraison, au personnel ou à `gofp-admin`, valider `newRouteId` (appartient à la mission) et borner `reason`. (effort : S)

### GOFPM-008 · Frais de garde du relais saisis par le livreur dans le corps du statut · bloquant · mass assignment / argent · confiance haute
- Où : `GOFP/adapter/in/web/request/DeliveryStatusUpdateDTO.java:56` (`storageFee`) ; `SVC/DeliveryStatusApplicationService.java:474` ; `SVC/RelayDepositService.java:113-150,573-612`.
- Constat : au dépôt au relais, `dto.getStorageFee()` (Double, valeur du livreur) devient le `storageFee` de l'entrée d'inventaire, puis le montant du règlement (`settlements.record(...)`) et de la commission. La politique tarifaire du relais (`RelayPointPricingPolicy`, `RelayPointPricingController`) n'est lue que par la calculette (`PricingCalculatorApplicationService`), pas par le dépôt. Aucun plafond ni contrôle de signe.
- Pourquoi c'est grave : un livreur complice du relais (ou un livreur seul) fait payer un montant arbitraire ; à l'inverse un montant 0 prive le relais de sa rémunération. L'argent suit une valeur non vérifiée.
- Correctif proposé : calculer le frais côté serveur à partir de la politique du relais et de la durée/volume ; ignorer `storageFee` du corps (le garder pour compatibilité, sans effet) ; test de non-régression. (effort : M)

### GOFPM-009 · Ancien `/api/clients` et `/api/users` : réponses « succès » factices et création de profils orphelins · important · code mort trompeur / qualité · confiance haute
- Où : `SVC/ClientApplicationService.java:35-48` (création d'un acteur aléatoire à chaque appel), `:70-72`, `:75-82`, `:92-99`, `:102-116` ; `SVC/UserApplicationService.java:25-52` ; `WEB/ClientController.java`, `WEB/UserController.java`.
- Constat : `POST /api/clients` crée un profil client avec un acteur généré au hasard (jamais relié à un compte), sans plafond ; `PUT /api/clients/{id}`, `PATCH …/profile-photo`, `check-email`, `check-national-id`, `suspend/revoke/activate` répondent 200 sans rien faire ; `POST /api/users/register` renvoie un id fictif ; `GET /api/users` renvoie toujours vide.
- Pourquoi c'est grave : un front qui s'appuie dessus croit avoir enregistré une photo ou un statut ; création libre de lignes orphelines ; trompe les audits (« route existante » ≠ « fonction existante »).
- Correctif proposé : supprimer ces routes ou les faire répondre 410/501 après vérification des appels du front (clôture de Chesterton : regarder les journaux d'accès). (effort : S)

### GOFPM-010 · Clé de chiffrement des codes de remise dérivée d'un secret par défaut public, sans arrêt au démarrage · important · secrets / configuration · confiance moyenne
- Où : `SVC/HandoverCodeCipher.java:32,39-48` ; `tnt-bootstrap/src/main/resources/application.yml:413` (défaut `changeme-use-strong-random-256bit-value-in-production`) ; `tnt-bootstrap/docker-compose.yml:318` (défaut `dev-hmac-secret-change-in-staging-and-prod`, qui ne commence pas par `changeme` donc sans avertissement) ; `docker-compose.prod.yml` ne mentionne pas `QR_HMAC_SECRET`.
- Constat : si la variable manque en production, la clé AES-256-GCM des codes de remise (qui sont rechiffrés pour être relus par le propriétaire) découle d'une valeur connue de tous. Seul un `log.warn` est émis, contrairement au garde-fou existant pour `ownership-guard` (`GoFreelancerPointCoreConfig.java:60`). Le même secret signe aussi les QR.
- Pourquoi c'est grave : quiconque lit la base (sauvegarde, réplique) déchiffre tous les codes de remise actifs et peut valider des livraisons.
- Correctif proposé : refuser de démarrer en profil PROD si le secret est absent, court ou égal à une valeur par défaut ; séparer un secret propre aux codes de remise. Vérifier que l'environnement de production définit bien `QR_HMAC_SECRET` (je n'ai pas lu les fichiers d'environnement). (effort : S)

### GOFPM-011 · BCrypt exécuté sur les threads réactifs · important · réactif (I/O bloquant) · confiance haute
- Où : `SVC/OtpService.java:38-42,52-57` ; `SVC/DeliveryOtpService.java:71-72,96,105,125` ; `SVC/HandoverCodeVerifier.java:67` ; `SVC/DeliveryStatusApplicationService.java:169` ; `SVC/RelayDepositService.java:322` ; `SVC/RelayStepCodeService.java:154`.
- Constat : `hashOtp`/`verifyOtp` (BCrypt, coût par défaut) sont appelés directement dans les chaînes réactives, parfois en `Mono.just(otpService.verifyOtp(...))` donc évalués à l'assemblage, sans `subscribeOn(boundedElastic)`. La création d'une livraison calcule deux hachages d'affilée.
- Pourquoi c'est grave : chaque calcul bloque un thread Netty de quelques dizaines de millisecondes ; une salve de tentatives de code (même limitées par livraison) ou d'attributions simultanées dégrade tout le serveur.
- Correctif proposé : encapsuler dans `Mono.fromCallable(...).subscribeOn(Schedulers.boundedElastic())` dans `OtpService` (API réactive), avec un test BlockHound existant dans le module. (effort : S)

### GOFPM-012 · Compteur d'essais de codes : en cas de panne Redis, aucune limite n'est appliquée · important · authentification / résilience · confiance moyenne
- Où : `SVC/HandoverCodeVerifier.java:52-58,88-95`.
- Constat : si la lecture du blocage échoue, le code est vérifié « sans blocage » ; si l'écriture de l'échec échoue, la tentative n'est pas comptée. L'espace des codes est de 10^6 (`OtpService:19`).
- Pourquoi c'est grave : une panne (ou une saturation provoquée) du magasin d'essais ouvre la devinette à volonté sur le code de remise ou de retrait.
- Correctif proposé : échouer fermé (refuser la vérification, 503) quand le compteur est illisible, au moins pour les étapes de remise finale et de retrait au relais ; ajouter une alarme métrique sur `HANDOVER_ATTEMPTS_UNREADABLE`. (effort : S)

### GOFPM-013 · Authentification déléguée : appel sans délai maximal, e-mail dans les journaux, `logout` sans effet · important · authentification / observabilité · confiance haute
- Où : `SVC/AuthApplicationService.java:35-67,70-73,87` ; `WEB/AuthController.java:35-58`.
- Constat : `login` et `refresh` appellent `authBaseUrl` (défaut `http://localhost:8080`, c'est-à-dire le Core lui-même) avec un `WebClient` sans `timeout` ni limite de débit ; l'échec journalise l'e-mail saisi (donnée personnelle) ; `logout` valide seulement le jeton (`Mono.fromCallable(validateTokenUseCase.isValid)`) et répond 200 : rien n'est révoqué.
- Pourquoi c'est grave : un appel qui n'aboutit pas garde la connexion ouverte (épuisement) ; un utilisateur croit s'être déconnecté alors que son jeton reste valable ; traces d'e-mails dans les journaux.
- Correctif proposé : `timeout` + limiteur par IP/identifiant sur `/api/auth/login` et `/refresh` ; ne pas journaliser l'e-mail (hachage tronqué) ; faire de `logout` un appel de révocation du Kernel ou le documenter comme no-op. (effort : S)

### GOFPM-014 · Aucune limitation de débit ni pagination systématiques ; les limiteurs existants sont locaux, dupliqués et sans éviction · important · consommation de ressources · confiance haute
- Où : `SVC/PerUserRateLimiter.java:21,38` ; `SVC/RecipientSearchService.java:35,64` (copie du même algorithme) ; limiteurs seulement dans `RecipientChangeService:61`, `DestinationChangeService:96`, `RecipientNotificationService:355`, `RecipientSearchService`. Listes non bornées : `GET /api/announcements` (`SVC/AnnouncementApplicationService.java:169-173`), `GET /api/addresses`, `/api/v1/gofp/freelancer-profiles` et `/active-approved` (`SVC/GofpFreelancerService.java:279-292`), `/api/v1/gofp/clients`, `/api/v1/gofp/users`, `/api/relay-deposits/*` (`WEB/RelayDepositController.java:44-80`), `/api/v1/gofp/relay-point-profiles/nearby` (paramètre `limit` non plafonné dans le contrôleur, `WEB/GofpRelayPointProfileController.java` `getNearby`).
- Constat : ni `Pageable`/curseur/`limit` sur ces lectures, ni limite de débit sur la recherche de livreurs (`/api/v1/parcel-codes/couriers/search`), les cartes (`/api/v1/gofp/maps/**`, appels MAAS payants, seuls des plafonds de taille existent), l'envoi de codes (`send`, `forward`) ou le dépôt de fichiers. Les deux limiteurs mémoire gardent une entrée par utilisateur sans jamais la retirer, et leur compteur est par instance.
- Pourquoi c'est grave : une boucle d'un client suffit à saturer base et MAAS ; la recherche exacte e-mail/téléphone (10/min/utilisateur) devient contournable avec plusieurs comptes ou plusieurs instances.
- Correctif proposé : un filtre de débit commun (Redis, déjà utilisé pour les essais de codes) par utilisateur et par IP ; `limit` maximal + curseur sur toutes les listes ; supprimer la copie dans `RecipientSearchService` ; évincer les entrées vides. (effort : M)

### GOFPM-015 · Suivi en direct : un `Flux.interval(5 s)` avec requêtes en base par connexion, sans plafond ni durée maximale · important · consommation de ressources · confiance moyenne
- Où : `SVC/DeliveryApplicationService.java:187-201,222-232` ; `WEB/GofpDeliveryController.java:156-170,198-212`.
- Constat : chaque abonné SSE déclenche `buildTrackingDTO…` toutes les 5 s ; la garde n'est vérifiée qu'à l'ouverture, le flux ne se termine pas quand la livraison est close, et le nombre de flux simultanés par utilisateur n'est pas limité. (Je n'ai pas vérifié l'éventuel délai d'inactivité du serveur.)
- Pourquoi c'est grave : N onglets ouverts = N×(12 requêtes/min) ; accumulation de flux fantômes pour des livraisons terminées.
- Correctif proposé : fermer le flux à l'état terminal, plafonner à quelques flux par utilisateur, ou passer par l'événement (Kafka/Redis pub-sub) plutôt que l'interrogation. (effort : M)

### GOFPM-016 · Argent représenté en `Double` dans le modèle et les DTO · important · données / argent · confiance haute
- Où : `GOFP/domain/model/Delivery.java:111` (`tarif`), `RelayDeposit.java:29-30` (`storageFee`, `penaltyFee`), `Announcement.java:60,62`, `RelayPointPricingPolicy.java:31-37`, `GofpFreelancer.java:150`, DTO `AnnouncementResponseDTO.java:39,48`, `DeliveryResponseDTO.java:28`, `DeliveryUpdateDTO.java:16`, `DeliveryStatusUpdateDTO.java:56`.
- Constat : montants en `double`, reconvertis par `BigDecimal.valueOf(...)` aux frontières (`SVC/AnnouncementApplicationService.java:277-278`, `SVC/RelayDepositService.java:148,596`). Les comparaisons `delivery.getTarif() <= 0` (`SVC/DeliveryStatusApplicationService.java` `processDeliveryPayment`) se font sur des flottants.
- Pourquoi c'est grave : erreurs d'arrondi sur les montants et commissions, et le contrat d'API (JSON nombre flottant) est figé par la loi de Hyrum dès que les mobiles s'y accrochent.
- Correctif proposé : `BigDecimal` (ou entier en plus petite unité) + devise dans le domaine ; garder le `Double` en entrée/sortie d'API seulement via un mapper explicite. (effort : L)

### GOFPM-017 · Trou de tests sur les routes les plus exposées (règle de Beyoncé) · important · tests · confiance haute
- Où : `GOFP/../src/test` : pas de test pour `GofpUserController`, `GofpClientController`, `ContactController`, `AddressController`, `ClientController`, `UserController`, `GofpFileUploadController`, `FreelancerReroutingController`, `GofpFreelancerProfileController` (création/suppression), `EvaluationController`, `RelayPointSubscriptionController`, `FreelancerEligibilityController`, `FreelancerPricingPolicyController`. Il n'y a aucune règle d'architecture qui impose « toute route porte soit `@RequirePermission`, soit un contrôle d'objet testé ».
- Constat : les contrôleurs récents ont un `*AccessTest`/`*WebTest` (très bien), les anciens non ; c'est exactement l'ensemble touché par GOFPM-001 à 008. Les tests d'accès existants sont pour la plupart des tests « de contrôleur seul » avec doublures ; peu prouvent le comportement sur l'application complète (un `FullStackIT` existe pour ParcelCode, Maps, RelayDeposit).
- Pourquoi c'est grave : les régressions et les failles passent inaperçues.
- Correctif proposé : une règle ArchUnit « tout `@RequestMapping` du module est garde par `@RequirePermission` ou liste blanche explicite », plus un test paramétré qui appelle chaque route avec un second compte et attend 403/404. (effort : M)

### GOFPM-018 · Écriture de fichiers bloquante sur le thread réactif · amélioration · réactif · confiance haute
- Où : `GOFP/adapter/out/storage/LocalFileStorageAdapter.java:48-59` (`saveBase64Image` : `Files.write` dans `Mono.fromCallable` sans `subscribeOn`) et `:107-118` (`deleteFile`), et ligne 59 : l'échec est transformé en `""`.
- Constat : `saveBytes` utilise `boundedElastic`, pas les deux autres ; le décodage Base64 n'a pas de taille maximale.
- Pourquoi c'est grave : blocage de thread Netty sous charge, URL vide silencieuse.
- Correctif proposé : `subscribeOn(boundedElastic)` partout, limiter la taille décodée, propager l'erreur. (effort : S)

### GOFPM-019 · Très grosses classes de service · amélioration · qualité · confiance haute
- Où : `SVC/DeliveryNeedApplicationService.java` (1181 lignes), `DeliveryStatusApplicationService.java` (1009), `AnnouncementApplicationService.java` (846), `RelayDepositService.java` (661, `markAsRetrieved` ~100 lignes), `AdminRelayPointApplicationService.java` (503).
- Constat : trois classes dépassent le seuil de 600 lignes et mélangent garde d'accès, orchestration, projection et notifications ; des gardes d'accès statiques (`isStaff`, `assertCaller…`) vivent dans `DeliveryStatusApplicationService` et sont appelées par d'autres.
- Pourquoi c'est grave : difficile à relire pour la sécurité (les contrôles d'objet sont dispersés), source des oublis vus plus haut.
- Correctif proposé : extraire un `DeliveryAccessPolicy` (qui lit/annule/modifie une livraison) et un `NeedPricingService` ; règle de taille dans la CI. (effort : M)

### GOFPM-020 · `GET /api/freelancers/{id}` : CNI, téléphone et e-mail du livreur à tout compte ; `PUT` « mise à jour » qui n'écrit rien · important · fuite de données + contrat trompeur · confiance haute
- Où : `SVC/FreelancerProfileApplicationService.java:75-90` (`setNationalId(user.getCniNumber())`, `setEmail`, `setPhone`) ; `:47-49` (`updateProfile` ne fait que `updateValidator.validate(request)`) ; `WEB/GofpFreelancerController.java:38,45`.
- Constat : toute personne connectée obtient le numéro de CNI et les coordonnées de n'importe quel livreur ; `PUT /api/freelancers/{id}` répond 200 sans rien enregistrer ; `GET /{id}/subscription` n'a pas de garde dans le contrôleur (garde éventuelle non vérifiée dans `SubscriptionUseCaseImpl`).
- Pourquoi c'est grave : fuite d'un identifiant national ; un livreur croit avoir mis à jour son profil.
- Correctif proposé : réponse publique réduite (nom commercial, note, véhicule) ; CNI/téléphone/e-mail seulement pour soi-même ou le personnel ; faire échouer ou implémenter `PUT`. (effort : S)

## Fonctions métiers manquantes ou incomplètes

### GOFPM-M-001 · Protection des données (loi 2024/017) : effacement partiel, pas d'export, pas de conservation · important · données personnelles · confiance moyenne
- Où : `SVC/AdminAccountService.java:60-145` ; `docs/plateforme-administration/specifications.md:948,162` ; `docs/architecture/chantiers/tnt-user-architecture-cible.md:345`.
- Constat : l'effacement existe seulement côté administrateur et anonymise la seule ligne `gofp_users` (nom, e-mail, téléphone, CNI, NUI, photo). Ne sont pas traités : coordonnées de destinataire dans les besoins de livraison et annonces (`delivery_needs`, annonces du Core), contacts (`ContactController`), messages de chat, notifications, photos/CNI sur disque (`uploads/images`, jamais supprimées), preuves de livraison, événements. Il n'existe ni route d'export des données d'une personne, ni demande d'effacement par la personne elle-même, ni durée de conservation (la spec n'en fixe une que pour le journal d'administration, « aucune purge automatique »). Je n'ai trouvé aucune décision du registre sur l'export ou la conservation des données personnelles.
- Pourquoi c'est grave : une demande d'effacement ou d'accès légale ne peut pas être honorée complètement ; risque de non-conformité.
- Correctif proposé : une décision au registre (durées de conservation par type de donnée), un cas d'usage « effacement » qui orchestre toutes les tables et supprime les fichiers, et une route d'export JSON de l'utilisateur ; un journal d'accès aux données sensibles. (effort : L)

### GOFPM-M-002 · Rémunération des relais : frais numériques jamais versés, pénalité de retard jamais calculée · important · argent · confiance moyenne
- Où : `SVC/RelayDepositService.java:563-612` (le règlement numérique est enregistré `UNPAID` avec le seul journal `RELAY_FEE_NOT_TRANSFERRED`) ; `:529-534` (mode de paiement par défaut `ORANGE_MONEY` quand le besoin est introuvable) ; `penaltyPerDay`/`gracePeriodDays` configurables (`SVC/RelayPointPricingApplicationService.java:42`) mais `penaltyFee` n'est jamais calculé (`SVC/RelayDepositViews.java:22` le recopie seulement) ; `docs/audits/remediation/kernel-wallet-migration.md:41`.
- Constat : tant que le paiement numérique du frais de garde n'est pas pris en charge par le séquestre (D-… ~l.1499 le prévoit comme part du séquestre), le chemin ancien laisse des lignes `UNPAID` sans rapprochement ni alerte ; la pénalité de dépassement est un paramètre sans effet.
- Pourquoi c'est grave : le relais n'est pas payé pour la garde numérique ni pour les colis oubliés ; aucune vue de ce qui est dû.
- Correctif proposé : confirmer que la part « garde » du séquestre couvre ce flux et retirer l'ancien chemin, sinon l'implémenter ; calculer la pénalité (délai de grâce dépassé) ; tableau administrateur des règlements `UNPAID`. (effort : M)

### GOFPM-M-003 · Valeur déclarée, assurance et plafond d'indemnisation absents · important · fonction manquante · confiance moyenne
- Où : `logistics/tnt-delivery-core/.../AggregateEventPayloads.java:199` (`declaredValue` toujours `null`) ; seul `PriceCalculationRequest.java:33` accepte `declaredValueXaf` pour le prix ; aucune colonne ni champ sur l'annonce ou le besoin de livraison dans ce module. Les décisions du registre traitent la perte/le dommage (litiges, indemnisation) mais pas le montant plafond.
- Constat : une perte ou un dommage n'a pas de base chiffrée vérifiable fixée à la commande ; le seuil « identité au-delà d'un montant » (D-… ~l.3451) n'a pas de grandeur sur laquelle s'appuyer.
- Pourquoi c'est grave : litiges sans référence, impossibilité de proposer une assurance ou de limiter la responsabilité du livreur.
- Correctif proposé : champ `declaredValue` + devise à la création, frais d'assurance optionnels, plafond d'indemnité dans les règles de colis, repris par la décision de litige. (effort : M)

### GOFPM-M-004 · Preuve de livraison facultative, non géolocalisée, illisible par le personnel et le destinataire · important · fonction incomplète · confiance moyenne
- Où : `SVC/DeliveryProofService.java:56-110` ; `WEB/GofpDeliveryProofController.java:36-52` ; aucune référence aux preuves dans `SVC/DeliveryStatusApplicationService.java`.
- Constat : une preuve (photo, signature) est ajoutée à la discrétion du livreur ; le passage à `DELIVERED` ne l'exige pas (seul le code est exigé) ; la preuve n'a ni position GPS ni empreinte du fichier ; `capturedAt` vient de l'appareil (seul le futur est borné) ; la lecture est limitée au livreur et à l'expéditeur (`list` réutilise `assertCallerCanCancelDelivery`), donc ni le personnel (litige, support) ni le destinataire ne la voient ; le `fileId` n'est pas vérifié (existe, appartient à l'appelant).
- Pourquoi c'est grave : en cas de litige « non reçu », la plateforme ne dispose pas d'une preuve exploitable ; un livreur peut rattacher le fichier d'un autre.
- Correctif proposé : preuve obligatoire (ou signature/photo) pour la dernière étape selon la politique, position et empreinte du fichier enregistrées, lecture ouverte au personnel et au destinataire, contrôle du `fileId` auprès du stockage média. (effort : M)

### GOFPM-M-005 · Encaissement à la livraison : aucun plafond d'espèces détenues ni alerte de retard de reversement · amélioration · fonction manquante · confiance faible
- Où : `WEB/payment/CashCollectionController.java:33-60` (3 routes : `mine`, `remit/challenge`, `remit`) ; décision ouverte « un livreur qui doit trop pourrait être bloqué (à décider par l'administrateur) » dans `docs/decisions/registre-decisions.md` (~l.1280).
- Constat : le reversement par code existe ; je n'ai pas trouvé de seuil d'espèces détenues, de blocage automatique des nouvelles missions en espèces ni de rapprochement de caisse journalier pour l'administrateur dans ce module (le détail éventuel est peut-être dans `tnt-billing-wallet`, que je n'ai pas audité).
- Pourquoi c'est grave : risque de détournement d'espèces non détecté tant que le livreur ne reverse pas.
- Correctif proposé : paramètre de plafond par livreur, refus des missions en espèces au-delà, alerte de retard, état de caisse par livreur dans la plateforme d'administration. (effort : M)

## Vérifié et sain
- Livraisons : `GofpDeliveryController` applique des gardes d'objet partout (partie du colis ou personnel, livreur affecté pour le statut, expéditeur ou livreur pour l'annulation) ; le prix n'est modifiable que par le personnel et est gelé dès qu'un paiement démarre (`SVC/DeliveryStatusApplicationService.java:944-975`) ; tests dédiés.
- Besoins de livraison : propriétaire dérivé du jeton, jamais du corps (`SVC/DeliveryNeedApplicationService.java:379-392`), ordre 404 puis 403, garde désactivable refusée en PROD (`GoFreelancerPointCoreConfig.java:60`).
- Codes de remise : vérificateur unique avec compteur, blocage temporisé, journal immuable sans le code, 429 typé (`SVC/HandoverCodeVerifier.java`) ; codes jamais journalisés ; lecture en `no-store` ; contrôleurs relais gardés par `RelayPointAccessGuard` et identité vérifiée (`WEB/RelayDepositController.java`, `RelayHandoverController.java`).
- Paiement de livraison et encaissement : `@RequirePermission` + identité du jeton (`WEB/payment/*`), pas d'identifiant d'acteur dans le corps.
- Changement de destinataire et de lieu : propriétaire contrôlé, devis avec limite de débit, journal, supplément accepté explicitement (`SVC/RecipientChangeService.java`, `DestinationChangeService.java`).
- Relais : `GofpRelayPointProfileController`, `RelayPointPricingController`, abonnement, équipe, flotte : gardes par point et permission, tests ; `GET` publics limités à une vue publique.
- Cartes : plafonds de longueur, de rayon, de points et de suggestions, caches avec clé par tenant (`SVC/MapsService.java:44-47,94-141`).
- Recherche de destinataire : 10/min/utilisateur, réponse réduite à un nom abrégé (`SVC/RecipientSearchService.java`).
- Administration : classes `@RequirePermission(gofp-admin)`, motif obligatoire, suppression logique, journal immuable ; hachages de codes `@JsonIgnore` dans `Delivery`.
- Administration de fichiers de véhicule et de relais : `requireSelfOrStaff` / `requireOwnerOrStaff`.

## Non examiné / limites
- Je n'ai pas lancé le build ni les tests ; tout est lu dans le code (lecture seule).
- Non lus en détail : `NegotiationChatController` et la politique de chat (tests présents), `NeedInvitationService`, `CourierSearchService`, `ParcelCodeService`, `SubscriptionUseCaseImpl` (garde de `GET /api/freelancers/{id}/subscription`), `AdminRelayPointApplicationService`, les consommateurs Kafka du module et la sérialisation des événements (PII dans les événements, couvert par D-… « masquées » mais non revérifié ici), `GofpEscrowNotificationAdapter`.
- Les décisions D-… citées par numéro approximatif (lignes du registre) sont à confirmer ; j'ai cité les lignes plutôt que des numéros que je n'ai pas relus.
- Les environnements de production (secrets, `docker-compose.prod.yml` via `env_file`) n'ont pas été lus : GOFPM-010 est à vérifier côté déploiement.
- Le module de facturation (`tnt-billing-wallet`) et le module de litiges n'ont pas été audités : GOFPM-M-003 et M-005 sont donc de confiance moyenne/faible.
