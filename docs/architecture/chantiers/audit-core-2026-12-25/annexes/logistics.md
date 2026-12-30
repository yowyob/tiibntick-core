# logistics — audit des modules `logistics/` (delivery, dispute, incident, realtime, sync, notify, media, chat, geo, route)

Préfixe LOG. Lecture seule : aucun fichier du dépôt modifié, aucun build lancé. Chemins relatifs à `logistics/<module>/src/main/java/com/yowyob/tiibntick/core/...` sauf mention contraire. Les numéros de ligne précédés de `~` sont approximatifs (±5 lignes).

## Résumé
- État général : le noyau métier (machine d'états, Outbox, consommateurs Kafka, moteur de notifications) est solide et bien testé ; les points faibles sont la périphérie HTTP/WebSocket, où l'autorisation et l'identité reposent trop souvent sur des paramètres fournis par le client.
- Risque 1 : la remise (`/complete`, `/pickup`) ne vérifie ni code OTP ni preuve dans delivery-core, et la libération du séquestre part de l'événement `DeliveryDelivered`.
- Risque 2 : le WebSocket `/ws/**` est public, sans authentification de handshake ni autorisation de topic, et accepte des positions GPS forgées ; plusieurs lectures inter-locataires (téléchargement média, POI voisins, livraisons par organisation freelance).
- Risque 3 : endpoints sans contrôle d'accès ou d'appartenance (`DeliveryPersonController`, sélection d'offre d'annonce, coopérations inter-agences) et perte silencieuse de données dans le delta de synchronisation (> 500 changements).

## Constats

### LOG-001 · La remise et la prise en charge ne vérifient ni OTP ni preuve · bloquant · sécurité / métier · confiance haute
- Où : `delivery/adapter/in/web/DeliveryController.java:225-242` (`POST /{deliveryId}/complete`, permission `mission:complete`, paramètres de preuve `proofPhotoUrl/photoHash/signatureHash/gpsLat/gpsLng` tous optionnels) → `delivery/application/service/DeliveryLifecycleService.java:246-273` ; idem `confirmPickup` (`DeliveryController.java:140-151` → service `:65-77`).
- Constat : `completeDelivery` passe l'état à DELIVERED sans aucun code (OTP destinataire, code de retrait relais) ni preuve obligatoire. La table de la machine d'états dit « OTP valide » / « code de retrait valide » « vérifié par l'appelant » (`DeliveryStateMachine.java` lignes D4 et D11 ; javadoc `Delivery.java:~482`). Dans le Core, seule la couche Go vérifie le code (`coreBackend/tnt-go-freelancer-point-back-core/.../DeliveryStatusApplicationService.java:371-392`) ; un appel direct à l'endpoint de delivery-core la contourne.
- Pourquoi c'est grave : le livreur (ou quiconque a `mission:complete`) peut déclarer une livraison faite sans le destinataire ; `DeliveryDelivered` déclenche la libération du séquestre (`billing/.../WalletPaymentLifecycleConsumer.java:81`, `EscrowOutcomePolicy.java:37`) → perte d'argent possible pour le client.
- Correctif proposé : faire de la vérification du code/OTP et de la preuve une précondition de `completeDelivery`/`confirmPickup` (le code transmis dans la commande, comparé en temps constant à un hash stocké), ou réserver ces endpoints au seul appelant interne de la couche Go. Test d'intégration « complete sans code → 4xx ». (effort : M)

### LOG-002 · WebSocket STOMP public : pas d'authentification, pas d'autorisation de topic, GPS forgeable · bloquant · sécurité · confiance haute
- Où : `tnt-bootstrap/.../TntSecurityConfig.java:~84` (`/ws/**` dans BASE_PUBLIC_PATHS, `permitAll`) ; `realtime/adapter/in/websocket/TntStompWebSocketHandler.java:147-148` (`userId`/`tenantId` lus dans les attributs de session avec défauts `"anonymous"`/`"default"`), `handleSubscribe` → `SessionApplicationService.subscribeToTopic:~106-112` → `WebSocketSessionManager.subscribe:~89`, `processGpsPingFrame:~210-240`.
- Constat : aucun code ne renseigne ces attributs de session (grep : lectures seulement ; la javadoc de `config/WebSocketConfig.java` suppose un filtre de sécurité qui n'existe pas). Toute personne non authentifiée peut s'abonner à `/topic/delivery/{mission}`, `/topic/tracking/…`, `/topic/fleet/{org}`, `/topic/user/{id}`, `/topic/presence/{tenant}`, et publier des pings GPS dont `delivererId`/`missionId`/`freelancerOrgId` viennent du corps du message (tenant « default »). Aucun test sur `TntStompWebSocketHandler`.
- Pourquoi c'est grave : fuite de position des livreurs et des missions, injection de fausses positions (ETA Kalman, géorepérage, événement Kafka `GpsPositionUpdatedEvent` → alertes de livraison). L'équivalent REST (`adapter/in/rest/GpsPingRestController.java:~55-95`) est correctement durci : l'écart est net.
- Correctif proposé : `HandshakeWebSocketService` qui valide le JWT, renseigne userId/tenantId, refuse sinon ; autorisation par destination (tenant + appartenance mission/organisation) à l'abonnement ; ignorer `delivererId` du corps (utiliser l'identité de session) ; retirer `/ws/**` des chemins publics. (effort : M)

### LOG-003 · Téléchargement média : accès par identifiant sans contrôle de locataire ni de propriétaire · bloquant · sécurité (BOLA) · confiance haute
- Où : `media/adapter/in/rest/MediaRestController.java:~75-80` (`GET /api/v1/media/{mediaId}/download-url?ttlSeconds=`) → `media/service/StorageService.java` `generatePresignedUrl` (`mediaRepository.findById(fileId)` sans filtre de locataire).
- Constat : ni `@RequirePermission`, ni vérification du locataire/propriétaire ; la durée de vie de l'URL est choisie par le client sans plafond. Les fichiers incluent des documents KYC, des preuves de livraison et des signatures. `StorageService.delete(fileId, tenantId)` ignore aussi `tenantId`.
- Pourquoi c'est grave : tout utilisateur authentifié qui obtient/devine un UUID récupère une URL signée du document d'un autre locataire.
- Correctif proposé : charger le média par `(tenantId, id)`, vérifier propriétaire ou rôle, `@RequirePermission`, plafonner `ttlSeconds` (ex. 300 s) ; corriger `delete`. (effort : S)

### LOG-004 · `DeliveryPersonController` : inscription, approbation, suspension sans aucun contrôle d'accès · bloquant · sécurité · confiance haute
- Où : `delivery/adapter/in/web/DeliveryPersonController.java` (`@RequestMapping(".../delivery-persons")`, méthodes `register ~33`, `approve ~57`, `suspend`, `updateLocation`, `getById`).
- Constat : aucune annotation `@RequirePermission`, logique dans le contrôleur qui appelle directement `deliveryPersonRepository` ; `DeliveryPerson.register(... req.actorId() ...)` reçoit l'`actorId` du corps (usurpation) ; `dp.approve()` est appelable par tout utilisateur authentifié du locataire.
- Pourquoi c'est grave : auto-approbation d'un livreur, suspension d'un autre, déplacement de la position d'un autre livreur → contourne le circuit d'approbation métier.
- Correctif proposé : déplacer la logique dans un service avec `@RequirePermission` (`delivery-person:approve/suspend/...`), identité de l'appelant issue du JWT, jamais du corps. (effort : M)

### LOG-005 · Annonces : sélection d'offre sans contrôle du propriétaire, identité client prise dans l'en-tête `X-Client-Id` et dans le corps · bloquant · sécurité (BOLA) · confiance haute
- Où : `delivery/application/service/DeliveryAnnouncementService.java:~107-135` (`selectResponse`), `delivery/adapter/in/web/DeliveryAnnouncementController.java:~114-140` (`resolveClientId`), `.../request/CreateAnnouncementRequest.java:27`.
- Constat : `selectResponse` ne compare jamais `cmd.clientId()` à `announcement.getClientId()` (l'agrégat `DeliveryAnnouncement.selectResponse(UUID)` ligne 269 ne reçoit que l'id de la réponse), alors que `cancelAnnouncement` et `updateAnnouncement` le font. `resolveClientId` retient l'en-tête `X-Client-Id` s'il est un UUID, avant l'identité authentifiée (comportement figé par `DeliveryAnnouncementControllerClientIdTest` ; ce test valide le contournement). `publish` prend `clientId` du corps, `respond` prend `deliveryPersonId` du corps (se faire passer pour un livreur et fixer un prix), `listByClient(clientId)` liste les annonces de n'importe quel client.
- Pourquoi c'est grave : un utilisateur peut choisir le livreur d'une annonce qui n'est pas la sienne (déclenche l'ouverture du séquestre) et contourner le contrôle de propriété à l'annulation en forgeant l'en-tête.
- Correctif proposé : utiliser exclusivement l'identité du JWT (le cas d'un client plateforme se traite par le filtre de transmission d'utilisateur existant, pas par l'en-tête), ajouter le contrôle de propriété dans `selectResponse`, retirer `clientId`/`deliveryPersonId` des corps de requête. (effort : M)

### LOG-006 · `GET /by-freelancer?orgId=` et `assign-freelancer` : lecture/affectation inter-locataires sans contrôle d'appartenance · bloquant · sécurité (isolation locataire) · confiance haute
- Où : `delivery/adapter/in/web/DeliveryController.java:307-317` et `:289-300` ; `delivery/application/service/DeliveryQueryService.java:~153-156` ; `delivery/adapter/out/persistence/DeliveryRepositoryAdapter.java:226-232` ; `.../R2dbcDeliveryRepository.java:84` (`SELECT * FROM tnt_deliveries WHERE assigned_freelancer_org_id = :freelancerOrgId ORDER BY created_at DESC`).
- Constat : le locataire du chemin n'est pas appliqué à la requête, l'organisation passée en paramètre n'est pas rattachée à l'appelant, résultat non borné. `assign-freelancer` (`AssignFreelancerOrgCommand`) ne vérifie pas non plus l'organisation.
- Pourquoi c'est grave : fuite de livraisons (adresses, colis) entre locataires ; affectation d'une livraison à une organisation tierce.
- Correctif proposé : ajouter `tenant_id = :tenantId` à la requête, vérifier que `orgId` appartient à l'appelant (ou rôle admin), paginer. (effort : S)

### LOG-007 · `GET /nearby/addresses` : sans `tenantId` renvoie les POI de tous les locataires · bloquant · sécurité (isolation locataire) · confiance haute
- Où : `geo/adapter/in/web/GeoController.java:~57-66` ; `geo/application/service/GeocodingService.java:61-67` ; `geo/adapter/out/persistence/R2dbcPointOfInterestRepository.java:73-85` (`WHERE 1=1 %s`, filtre locataire ajouté seulement s'il est non nul).
- Constat : `tenantId` est un paramètre de requête optionnel fourni par le client ; omis → aucun filtre. Rayon non plafonné ; `UUID.fromString(tenantId)` donne un 500 sur valeur invalide ; l'appel au fournisseur externe `searchNearby` n'a pas de délai d'attente (seulement `onErrorResume`). Contrôle limité à `@PreAuthorize("isAuthenticated()")`.
- Pourquoi c'est grave : lecture inter-locataires de points d'intérêt (adresses, relais) et possibilité de balayage complet.
- Correctif proposé : tenant issu du jeton (jamais du paramètre), rayon maximal, `timeout` sur le fournisseur. (effort : S)

### LOG-008 · Delta de synchronisation : perte silencieuse au-delà de 500 changements · important · données / hors-ligne · confiance haute (bug avéré)
- Où : `sync/domain/service/DeltaSyncDomainService.java:48-70` ; `sync/adapter/out/persistence/R2dbcEntityVersionRepository.java:64-77` (`Query.query(base).limit(limit)` sans `ORDER BY`) ; `sync/application/service/DeltaComputeApplicationService.java` `toResponse` (`hasMore` fixé à `false`).
- Constat : `maxRecordsPerDelta` (500) tronque une liste non ordonnée, le jeton suivant vaut « maintenant » ; les changements non renvoyés ne le seront jamais. Vaut aussi pour l'amorçage initial d'un appareil.
- Pourquoi c'est grave : un livreur reconnecté après une longue période hors-ligne obtient un état incomplet sans le savoir.
- Correctif proposé : `ORDER BY updated_at, id`, jeton = dernier élément renvoyé, `hasMore=true` tant qu'il reste des lignes ; test avec 501 lignes. (effort : M)

### LOG-009 · Position du livreur jamais persistée : adaptateur de mise à jour d'acteur sans effet · important · métier / architecture · confiance haute
- Où : `realtime/adapter/out/actor/ActorLocationUpdaterAdapter.java` (`updateLocation` journalise « dispatched » et retourne `Mono.fromRunnable(log.debug)`) ; injection par `realtime/config/RealtimeCoreConfig.java:61` (`gpsPingProcessor(IActorLocationUpdater ...)`).
- Constat : le `WebClient` est construit avec le littéral non résolu `"${tnt.realtime.actor-core.base-url:http://localhost:8080}"`, aucune implémentation réelle n'est câblée (la javadoc évoque `RealtimeCoreConfig.actorLocationUpdater()`, introuvable).
- Pourquoi c'est grave : « dernière position connue » de l'acteur jamais mise à jour par le flux GPS ; l'échec est invisible (aucune erreur).
- Correctif proposé : implémenter l'appel (port interne vers delivery/identity, pas HTTP vers soi-même) ou retirer le port ; ajouter un test qui échoue si l'implémentation est un no-op. (effort : M)

### LOG-010 · Job d'alerte SLA des litiges : n'enregistre rien et renotifie en boucle · important · métier / réactif · confiance haute (bug avéré)
- Où : `dispute/application/service/DisputeSLAScheduler.java:74-90` (`checkResponseSlaBreaches`) ; `dispute/domain/model/Dispute.java:452-454` (`markSlaBreached` ne fait que `recordEvent`) ; `.../DisputeR2dbcRepository.java:~47-50` (`findExpiredByStatusBefore(OPEN, now)` sur la colonne `deadline`).
- Constat : (1) aucun `repository.save` après `markSlaBreached` → l'événement est perdu ; (2) la requête est la même que celle du job d'expiration horaire (échéance de résolution, pas SLA de réponse) → la notification repart toutes les 30 min jusqu'à expiration ; (3) les deux jobs utilisent `.subscribe()` sans attente ni délai (l.66, 90) et sans verrou de fin de traitement.
- Pourquoi c'est grave : l'alerte de dépassement de SLA est à la fois fausse (mauvaise échéance) et répétitive ; l'état « SLA dépassé » n'est jamais persisté.
- Correctif proposé : requête sur `filed_at + sla_response_hours`, marqueur persistant « alerte envoyée », `save`, et `ReactiveListenerSupport.awaitBounded` comme les autres planificateurs. (effort : M)

### LOG-011 · Coopération inter-agences : paramètres d'identité forgeables et coopération non rattachée à l'incident du chemin · important · sécurité / données · confiance moyenne
- Où : `incident/adapter/web/IncidentCooperationController.java:~30-94` ; `incident/application/service/IncidentInterAgencyService.java:~60-130` (`accept`, `reject`).
- Constat : `respondingAgencyId`, `respondedByActorId`, `completedByActorId`, `requestedByActorId` viennent de paramètres de requête/corps ; le contrôleur vérifie l'accès à l'incident du chemin, mais le service charge la coopération par `cooperationId` seul, sans vérifier qu'elle appartient à cet incident ni que l'agence qui répond est celle de l'appelant. `accept` et `reject` enchaînent trois écritures sans `@Transactional` (alors que `request` et `complete` l'ont).
- Pourquoi c'est grave : un gestionnaire d'incident peut accepter/refuser/clôturer la coopération d'un autre incident ; une panne entre deux écritures laisse coopération et incident incohérents.
- Correctif proposé : vérifier `coop.incidentId == incidentId` et l'agence de l'appelant, déduire l'acteur du JWT, ajouter `@Transactional`. (effort : S)

### LOG-012 · Annulation et validation du livreur : l'appelant n'est pas contrôlé · important · sécurité / métier · confiance haute
- Où : `delivery/application/service/DeliveryLifecycleService.java:329-339` (`cancelDelivery`), `:434-440` (`validateDeliveryPerson`), `:428-432` (`resolveDeliveryPersonId`) ; `delivery/domain/model/Delivery.java` `cancel` (acteur toujours SENDER).
- Constat : quiconque a `delivery:cancel-order` dans le locataire annule n'importe quelle livraison, y compris PICKED_UP (D3 l'autorise) ; l'événement attribue toujours l'annulation à l'expéditeur. `validateDeliveryPerson` laisse passer si `delivery.getDeliveryPersonId()==null`, et `resolveDeliveryPersonId` retombe sur l'identifiant brut quand aucun acteur ne correspond. `redirect`, `assignToFreelancerOrg`, `recordAgreedTerms` n'ont pas de `@RequirePermission`.
- Pourquoi c'est grave : annulation d'une livraison en cours par un tiers ; journal d'audit trompeur.
- Correctif proposé : passer l'identité et le rôle réels à `cancel`, vérifier expéditeur ou rôle de gestion, refuser quand le livreur n'est pas résolu. (effort : M)

### LOG-013 · Incidents : pagination factice et filtre `q` appliqué après chargement · important · données / performance · confiance haute
- Où : `incident/adapter/web/IncidentController.java:~175-200` (`listByAgency`, `matches`) ; `incident/application/service/IncidentQueryService.java:~71-120` et `getAgencyKpi:~142-150`.
- Constat : `page`/`size` sont acceptés puis jamais appliqués (aucun usage de `getPage/getSize`) ; fenêtre de 30 jours par défaut sans statut, sinon liste complète (`findByAgencyIdAndStatus`, `findByTenantIdAndStatus`) ; le filtre `q` est appliqué au contrôleur sur le résultat ; les KPI chargent les listes entières pour les compter.
- Pourquoi c'est grave : réponse non bornée, recherche incorrecte au-delà de la fenêtre, coût mémoire croissant.
- Correctif proposé : pagination et `q` en base (`LIMIT/OFFSET`, `COUNT(*)` pour les KPI). (effort : M)

### LOG-014 · Planificateurs d'incidents : verrou ShedLock inefficace avec `fixedDelay` + `.subscribe()` · important · réactif / fiabilité · confiance moyenne
- Où : `incident/adapter/scheduler/IncidentSlaMonitorScheduler.java:35-60` et `IncidentAutoEscalationScheduler.java:35-70` (`@Scheduled(fixedDelayString=...)`, `@SchedulerLock(lockAtLeastFor 30 s/1 min)`, pipeline lancé par `.subscribe(...)`).
- Constat : le verrou est relâché au retour de la méthode alors que le traitement continue en arrière-plan ; avec `fixedDelay`, les instances ne sont pas alignées et plusieurs peuvent traiter les mêmes incidents ; `findByStatusIn(..., null)` charge tous les incidents actifs ; une erreur sur un incident annule le reste du flux (pas de `onErrorResume` par élément). Les planificateurs `cron` + `awaitBounded` (delivery, `IncidentLifecycleScheduler`) n'ont pas ce défaut.
- Pourquoi c'est grave : escalades/notifications en double, incidents non traités après une seule erreur.
- Correctif proposé : aligner sur le motif cron + `awaitBounded`, `onErrorResume` par incident, requête bornée. (effort : S)

### LOG-015 · Téléversement média : tout en mémoire, pas de limite de taille appliquée, type MIME et propriétaire fournis par le client · important · sécurité / consommation · confiance haute
- Où : `media/adapter/in/rest/MediaRestController.java` (`upload`, `DataBufferUtils.join`) ; `media/config/MediaCoreProperties.java:25` (`maxUploadBytes`, 20 Mo, jamais lu) ; `StorageService.buildObjectKey` (extension du nom client).
- Constat : le fichier entier est assemblé en mémoire avant contrôle ; le propriétaire vient de `X-User-Id` ; aucune liste blanche de types ni vérification de signature binaire ; la déduplication par hash renvoie l'enregistrement d'un autre utilisateur du locataire.
- Pourquoi c'est grave : épuisement mémoire (téléversements volumineux), fichiers hébergés avec un type trompeur, attribution à un autre utilisateur.
- Correctif proposé : limite via `maxPartSize`/`maxInMemorySize` et `maxUploadBytes`, propriétaire = JWT, liste blanche + détection de contenu. (effort : M)

### LOG-016 · `POST /api/v1/routes/optimize` : sans permission, sans validation, CPU non borné ; solveur VRP qui avale l'exception · important · sécurité / réactif · confiance haute
- Où : `route/adapter/in/web/RouteOptimizeController.java:20-94` ; `route/application/service/VrpSolverService.java` (`new RoutingIndexManager(n,1,0)`, `catch (Exception e)` ~118-121, `buildFallbackSolution`, `publishVrpFallback(...).subscribe()` ~206-208) ; `.../VrpRequest.java:24` (`timeoutSeconds`) ; `ReroutingService.java:~43`.
- Constat : ni `@RequirePermission` ni `@Valid`, nombre d'arrêts non borné pour un plus-proche-voisin en O(n²) calculé dans le contrôleur ; `coreMissionId/agencyId/vehicleId` ignorés ; le contrôleur « optimize » n'utilise pas OR-Tools. Le solveur : 1 véhicule fixé, `timeoutSeconds` sans plafond, exception capturée sans journal puis solution de repli aux unités de coût mélangées ; `UUID.fromString(request.tenantId())` peut lever ; publications `.subscribe()` sans gestionnaire d'erreur.
- Pourquoi c'est grave : déni de service par un utilisateur authentifié ; échecs du solveur invisibles et itinéraires dégradés servis comme optimaux.
- Correctif proposé : `@RequirePermission` + `@Valid` (taille maximale des arrêts), journaliser et exposer le repli, plafonner `timeoutSeconds`. (effort : M)

### LOG-017 · Synchronisation hors-ligne : repli « journal seul » qui sert la charge client aux autres, résolution par horloge client, aucun plafond d'opérations · important · données / sécurité · confiance moyenne
- Où : `sync/domain/service/OfflineQueueDomainService.java:~190-257` ; `sync/adapter/in/rest/dto/SyncPushRequest` ; `sync/application/service/SyncBatchApplicationService.java:~67`.
- Constat : sans `IOfflineOperationApplier` pour l'`aggregateType` (chaîne libre), la charge brute est écrite dans `entity_version` puis servie aux autres appareils du locataire ; `isConflicting` compare `updatedAt` serveur à `localTimestamp` fourni par le client, la résolution « dernier gagnant » utilise donc l'horloge de l'appareil ; `VectorClock` et `enableVectorClocks` existent mais ne sont pas utilisés ; l'idempotence `isAlreadyApplied(opId)` n'existe que s'il y a un applier et repose sur l'id seul ; pas de limite du nombre d'opérations par requête ; `recordPushStats(ops, applied, conflicts, conflicts)` passe deux fois les conflits (détectés = résolus).
- Pourquoi c'est grave : un appareil peut injecter des données arbitraires visibles par les autres et écraser des versions plus récentes en reculant son horloge.
- Correctif proposé : refuser les `aggregateType` sans applier, comparer des versions serveur (pas des horodatages client), plafonner la taille du lot, corriger les statistiques. (effort : M)

### LOG-018 · Delta de synchronisation : étendue locataire entière, pas de `@RequirePermission` · important · sécurité · confiance moyenne
- Où : `sync/adapter/out/persistence/R2dbcEntityVersionRepository.java:64-77` (`findChangedSince(tenantId, since, filterAggregates, max)`) ; `sync/adapter/in/rest/SyncController.java`.
- Constat : tout appareil authentifié reçoit les versions de toutes les entités du locataire ; aucun filtre par utilisateur/organisation/mission. Comportement de la couche Go (locataire plateforme) non vérifié (hors tranche).
- Pourquoi c'est grave : un livreur reçoit livraisons, litiges et incidents d'autres organisations du même locataire.
- Correctif proposé : filtrer par périmètre de l'utilisateur dans la requête (organisation, mission affectée) et poser `@RequirePermission`. (effort : L)

### LOG-019 · Litiges : port de participation « tout vrai » par défaut (fail-open) · important · sécurité / architecture · confiance moyenne
- Où : `dispute/infrastructure/...` `IDisputeParticipationPort` par défaut `(tenant, mission, actor, org) -> Mono.just(true)` (~l.64).
- Constat : tant que l'adaptateur de la couche Go (`CoreDisputeParticipationAdapter`) n'est pas présent, n'importe quel utilisateur autorisé à créer un litige peut le faire pour n'importe quelle mission. `IDisputeParcelPort` est également optionnel.
- Pourquoi c'est grave : en cas de câblage manquant (profil, module absent), la protection disparaît sans signal.
- Correctif proposé : défaut « refus » (ou échec au démarrage), comme `UnavailableDisputeCompensationAdapter` qui répond 503. (effort : S)

### LOG-020 · Paiement de compensation à l'intérieur d'une transaction base de données · important · transactions / argent · confiance moyenne
- Où : `dispute/application/service/DisputeCommandService.java` (`pay`, `ruleDispute`, commentaire ~l.230 : permission seulement au contrôleur).
- Constat : `pay()` est un effet externe (portefeuille) dans un `@Transactional` ; toute exception autre que `DisputeCompensationException` annule la décision alors que le paiement a pu partir. L'idempotence côté portefeuille (`billing/.../CompensationService.java:57-61`, recherche du miroir par `disputeId`) limite le risque de double paiement, pas l'incohérence litige/paiement.
- Pourquoi c'est grave : litige non réglé côté Core mais indemnisé côté portefeuille.
- Correctif proposé : enregistrer la décision, publier via Outbox, payer en consommateur idempotent, ou capturer toute erreur après paiement. (effort : M)

### LOG-021 · Géo : zone d'organisation et occupation de relais sans contrôle d'appartenance ; entrées invalides → 500 · important · sécurité · confiance moyenne
- Où : `geo/adapter/in/web/GeoController.java:~243-252` (`freelancer-orgs/{orgId}/zone`, permission `freelancer-org:owner`), `hubs/{hubId}/occupancy` (`hub:occupancy`, `RelayHubService.updateHubOccupancy:59-66`), `PoiType.valueOf(request.type())`.
- Constat : toute personne titulaire de la permission dans le locataire modifie la zone d'une autre organisation ou l'occupation d'un autre relais ; types inconnus → 500. Le contrôleur renvoie des modèles de domaine (`RelayHub`, `PointOfInterest`, `ServiceZonePolygon`).
- Pourquoi c'est grave : altération des zones de service et du taux d'occupation d'organisations tierces.
- Correctif proposé : vérifier que l'organisation/le relais appartient à l'appelant ; DTO dédiés ; 400 sur type invalide. (effort : M)

### LOG-022 · Livraisons : listes non bornées avec N+1, suppression sans locataire · important · performance / isolation · confiance haute
- Où : `delivery/adapter/out/persistence/DeliveryRepositoryAdapter.java:~170-195` (`findBySenderId/findByDeliveryPersonId/findByStatus`, un `parcelRepo.findById` par ligne) ; `DeliveryController` `/sender/{id}`, `/delivery-person/{id}`, `/status/{status}` ; `DeliveryRepositoryAdapter.delete(tenantId, id)` appelle `deleteById`.
- Constat : aucune pagination ; toute personne autorisée liste les livraisons de n'importe quel expéditeur/livreur du locataire ; la suppression ignore le locataire.
- Pourquoi c'est grave : consommation de ressources et exposition de données dans un même locataire ; suppression inter-locataires si l'identifiant est connu.
- Correctif proposé : pagination, jointure unique pour le colis, `WHERE tenant_id = :tenantId` sur `delete`. (effort : M)

### LOG-023 · REST GPS : contrôle de mission fail-open ; état en mémoire jamais purgé · important · sécurité / fiabilité · confiance haute
- Où : `realtime/adapter/in/rest/GpsPingRestController.java:~55-95` ; `realtime/domain/service/GpsPingProcessor.java:69-80,~104,111`.
- Constat : `assertMissionBelongsToCaller` est ignoré quand le bean `IDeliveryAssignmentPort` est absent ou que `missionId` est vide ; `lastPositions` et `stopStartTimes` (ConcurrentHashMap par livreur) ne sont purgés que par `terminateSession` (WebSocket), donc jamais avec le chemin REST ; l'état est local à l'instance (détection d'anomalie/arrêt prolongé non cohérente en multi-instances) et perdu au redémarrage.
- Pourquoi c'est grave : croissance mémoire sans borne ; un ping sans mission est accepté pour tout livreur.
- Correctif proposé : refuser `missionId` vide, échec au démarrage sans le port, TTL (Caffeine) sur les maps. (effort : S)

### LOG-024 · Trous de test sur les chemins critiques · important · tests · confiance haute
- Où : `realtime` (aucun test de `TntStompWebSocketHandler`), `route` (aucun test de `VrpSolverService`, `TourPlannerService`, `EtaComputeService`, `RouteOptimizeController` ; 6 fichiers de test), `incident` (10 tests pour 140 fichiers ; services de résolution automatique, escalade, transfert, inter-agences, gestion d'agence non testés par nom), `dispute` (pas de test du planificateur SLA), `delivery` (pas de test RBAC de `DeliveryPersonController` ni de `/complete` sans preuve), `media` (5 tests).
- Constat : les défauts LOG-001, 002, 004, 010, 016 sont dans ces zones.
- Pourquoi c'est grave : ils auraient été détectés par un test de contrat de sécurité de base (« sans jeton → 401, sans permission → 403, objet d'un autre locataire → 404 »).
- Correctif proposé : un test d'intégration WebFlux par contrôleur listant ces trois cas (le motif de `IncidentControllersSecurityTest` et `DisputeControllersSecurityTest` existe déjà). (effort : M)

### LOG-025 · `updateLocation` du livreur : écritures non atomiques et un événement par ping · important · transactions / Kafka · confiance moyenne
- Où : `delivery/application/service/DeliveryLifecycleService.java:215-244`.
- Constat : sans `@Transactional`, la sauvegarde du livreur et celle de la livraison peuvent diverger ; chaque ping passe par `saveAndPublish` (un événement Outbox par position).
- Pourquoi c'est grave : volume d'outbox proportionnel au trafic GPS ; état partiel en cas d'erreur.
- Correctif proposé : transaction unique et événement limité aux changements significatifs (le flux GPS dispose déjà de son propre canal temps réel). (effort : M)

### LOG-026 · Limiteur de débit du suivi public contournable par `X-Forwarded-For` · amélioration · sécurité · confiance haute
- Où : `delivery/application/tracking/PublicTrackingRateLimiter.java` (`clientIp`).
- Constat : première valeur de `X-Forwarded-For` (contrôlée par le client) ; fenêtre en mémoire par instance (Caffeine, 100 000 entrées). La réponse publique est bien masquée (`PublicTrackingResponse` : villes, états, heures).
- Correctif proposé : n'utiliser que l'adresse ajoutée par le proxy de confiance, limiteur partagé (Redis). (effort : S)

### LOG-027 · Classes volumineuses et logique d'autorisation dans les adaptateurs · amélioration · qualité / architecture · confiance haute
- Où : `delivery/domain/model/Delivery.java` (1 068 lignes), `dispute/domain/model/Dispute.java` (686), `dispute/infrastructure/adapter/in/rest/DisputeController.java` (489 lignes, règles de propriété et de partie dans le contrôleur), `chat/application/service/ChatService.java` (581), `route/adapter/in/web/RouteOptimizeController.java`, `DeliveryPersonController`.
- Constat : au-delà du seuil de 600 lignes ; règles d'accès dans les contrôleurs (non réutilisables ni testables hors HTTP, voir règle ArchUnit déjà connue côté applicatif).
- Correctif proposé : découper `Delivery` (transitions / adresses / tarif), remonter les règles dans des services. (effort : L)

### LOG-028 · Ports optionnels injectés par setter (échec silencieux) · amélioration · architecture · confiance moyenne
- Où : `delivery/application/service/DeliveryQueryService.java` (`@Autowired(required=false) parcelRepository` avec repli `Mono.empty()`), setters `required=false` pour `hubDepositGuard` et `adminJournal`.
- Constat : l'absence d'un collaborateur change silencieusement le comportement (garde de dépôt ignorée, journal admin non écrit).
- Correctif proposé : injection par constructeur et bean « no-op explicite » journalisé au démarrage. (effort : S)

### LOG-029 · `notify_outbox` sans purge ni rétention · amélioration · données / conformité · confiance moyenne
- Où : `notify/infrastructure/adapter/persistence/R2dbcNotifyOutboxStore.java` (aucune suppression des lignes terminées) ; schéma `db/changelog/changes/004-notify-engine.sql`.
- Constat : les charges JSON (nom, téléphone, adresses) s'accumulent indéfiniment.
- Correctif proposé : planificateur (ShedLock) de purge des lignes envoyées/mortes au-delà d'une durée configurable. (effort : S)

### LOG-030 · Chat : références de fichier libres, diffusion locale à l'instance, listes non bornées · amélioration · sécurité / réactif · confiance moyenne
- Où : `chat/application/service/ChatService.java` (pièces jointes `fileRef` « clé ou URL » fournie par le client), `chat/application/service/ChatHub.java` (sinks en mémoire), `list()` et `sealedCodes`.
- Constat : une URL arbitraire ou la clé média d'un tiers peut être jointe à un message ; la diffusion en direct ne couvre que l'instance locale ; `list()` charge tout l'historique.
- Correctif proposé : valider `fileRef` contre le stockage média du locataire, relais Redis/Kafka pour le direct, pagination. (effort : M)

### LOG-031 · QR : comparaison HMAC non constante, secret par défaut · amélioration · sécurité · confiance haute
- Où : `media/service/QrCodeService.java:87` ; `media/config/MediaCoreProperties.java` (valeur par défaut du secret, protégée en production par `TntProdSecretsGuard`).
- Correctif proposé : `MessageDigest.isEqual`. (effort : S)

### LOG-032 · `.subscribe()` sans gestion d'erreur ni attente · amélioration · réactif · confiance haute
- Où : `dispute/application/service/DisputeSLAScheduler.java:66,90` ; `route/application/service/VrpSolverService.java:~206-208` ; `route/application/service/ReroutingService.java:~43` (`onErrorResume` renvoie silencieusement KEEP_CURRENT).
- Constat : erreurs perdues et traitement hors du cycle de vie du planificateur.
- Correctif proposé : `awaitBounded`, journalisation à l'erreur. (effort : S)

### LOG-033 · Coordonnées de repli codées en dur et montants en `double` · amélioration · métier / données · confiance moyenne
- Où : `delivery/application/service/DeliveryAnnouncementService.java:~335` (`resolveCoords` : Yaoundé 3.8480, 11.5021 si pas de GPS ; `routeKm = max(1.0, haversine)` utilisé pour la tarification) ; `delivery/domain/policy/DeliveryCostPolicy.java:82-86` (composantes en `double` puis `BigDecimal`) ; `route` `TourEntity.totalCost` (`double`).
- Constat : un prix peut être calculé pour une position inventée sans le signaler ; les arrondis de `double` s'ajoutent avant conversion (la base est bien en `NUMERIC(15,2)`).
- Correctif proposé : refuser/signaler l'absence de position, calculer en `BigDecimal`. (effort : S)

### LOG-034 · Journaux : position GPS complète au niveau WARN ; heures en fuseau système · amélioration · observabilité / vie privée · confiance moyenne
- Où : `realtime/domain/service/GpsPingProcessor.java:~104,111` ; `LocalDateTime.ofInstant(..., ZoneId.systemDefault())`.
- Correctif proposé : n'écrire que l'identifiant de mission et le motif de rejet ; utiliser `Instant`/UTC. (effort : S)

### LOG-035 · SSE : permission `route:compute` détournée pour autoriser les flux de mission · amélioration · sécurité / lisibilité · confiance moyenne
- Où : `realtime/adapter/in/sse/SseController.java` (`currentUser.hasPermission("route","compute")`) ; le flux de tuiles n'est pas filtré par locataire (alimenté par Link, hors tranche).
- Correctif proposé : permissions dédiées (`tracking:read`) et filtre locataire. (effort : S)

### LOG-036 · Litiges : entrées non validées (500 sur valeur invalide) · amélioration · qualité · confiance haute
- Où : `dispute/infrastructure/adapter/in/rest/DisputeController.java:~245-260` (`DisputeStatus.valueOf`, `LocalDateTime.parse`), requêtes sans `@Valid` ; `ListDisputesQuery.java:62-63` (taille ramenée à 20 si > 100).
- Correctif proposé : `@Valid`, conversion avec 400, plafond explicite. (effort : S)

### LOG-037 · Consommateur sync : locataire « default » en repli et `block` sur le thread d'écoute · amélioration · données / réactif · confiance moyenne
- Où : `sync/adapter/in/kafka/EntityChangedEventConsumer.java:~148,179` (`extractField(node,"tenantId","default")`, `.block(Duration.ofSeconds(30))`).
- Constat : les événements non agrégés sans `tenantId` sont indexés sous le locataire « default » (visibles par ce locataire littéral) ; le blocage borné est cohérent avec le motif du projet.
- Correctif proposé : rejeter (DLQ) un événement sans locataire plutôt que le rattacher à « default ». (effort : S)

## Fonctions métiers manquantes ou incomplètes

### LOG-M-001 · Preuve de livraison non exigée ni conservée avec la livraison · important · métier · confiance moyenne
- Où : `delivery/adapter/in/web/DeliveryController.java:225-242` (paramètres de preuve optionnels) ; `delivery/application/port/in/command/CompleteDeliveryCommand.java` ; ancrage par `DeliveryProofAnchorPort` (implémenté dans trust, `NoOpDeliveryProofAnchorPort` côté bootstrap) ; `docs/architecture/chantiers/cible-evenements-colis-livraison.md` ligne D11 (« trust : preuve de livraison »).
- Constat : la cible documentée prévoit une preuve et un code ; le code n'en impose aucun. Recherche faite dans le code et dans `docs/` : pas de règle « preuve obligatoire selon le mode de remise ».
- Correctif proposé : règle explicite par mode de remise (OTP, signature, photo, code de retrait) vérifiée à `completeDelivery`, reliée à LOG-001. (effort : M)

### LOG-M-002 · Conservation et effacement des données personnelles (GPS, notifications, médias) · important · métier / conformité · confiance faible
- Où : absent ; seuls existent la purge des preuves expirées (`media/.../MediaFileCleanupScheduler`) et le journal d'administration immuable.
- Constat : aucune politique de rétention des positions GPS, de `notify_outbox`, ni d'export/effacement par personne dans les modules de la tranche ; recherche dans `docs/` sans résultat (« 2024/017 », « effacement », « rétention »), donc à confirmer avec le propriétaire du produit avant d'y voir un manque.
- Correctif proposé : décision à enregistrer au registre, puis planificateurs de purge par type de donnée. (effort : L)

### LOG-M-003 · Gel des preuves lié aux litiges ouverts · amélioration · métier · confiance faible
- Où : `media/.../MediaFileCleanupScheduler` supprime les preuves expirées (7 ans) sans consulter les litiges/incidents ouverts.
- Constat : cas rare (litige de plus de 7 ans) ; non vérifié dans le code d'ancrage.
- Correctif proposé : vérifier l'absence de litige ouvert avant suppression. (effort : S)

## Vérifié et sain
- Machine d'états de livraison (`DeliveryStateMachine.TABLE`, D1–D21) et `Delivery` : transitions testées (`DeliveryStateMachineTest`, `TransitionTablesTest`, `DeliveryAggregateTransitionsTest`).
- Écriture Outbox : `DeliveryTransitionExecutor.saveAndPublish` dans la même transaction que la sauvegarde ; enveloppe d'événement d'agrégat avec clé = identifiant d'agrégat, masquage des charges, `previousState`.
- Consommateurs Kafka de delivery (`FreelancerVehicleEventConsumer`, `DeliveryWatchConsumer`, `DeliveryThresholdsChangedConsumer`) et de litige (`DisputeEventConsumer`) : attente bornée, erreurs relancées vers le conteneur (réessai puis `tnt.dlq`), accusé de réception après succès.
- Planificateurs à `cron` + ShedLock + `awaitBounded` (delivery `DeliveryLateScheduler`, `RelayStorageScheduler`, `IncidentLifecycleScheduler`, nettoyage média) : corrects.
- Liquibase delivery/dispute/sync : montants en `NUMERIC(15,2)` avec devise, index sur locataire/statut/expéditeur/livreur/colis/organisation, contraintes `CHECK` sur statuts et types, `--rollback` présents.
- Suivi public : réponse `PublicTrackingResponse` masquée (villes, états, heures), testée (`PublicTrackingResponseParcelOnlyTest`).
- Moteur de notifications : réservation `FOR UPDATE SKIP LOCKED`, reprise des réservations abandonnées, digests, heures calmes, réessais/état mort, repli SMS ; `RecipientAccessGuard` ; tous les contrôleurs ont `@RequirePermission` ; 39 fichiers de test.
- Réservation de créneau de relais : une seule instruction conditionnelle (D-189) ; index GiST PostGIS sur POI et réseau routier.
- Litiges : `@RequirePermission` sur les services (`dispute:create/resolve/read`) ; paiement de compensation restreint (`isPrivileged` + `dispute:resolve`) ; idempotence côté portefeuille par `disputeId`.
- REST GPS : `delivererId` = sub du JWT, appartenance de mission testée (`GpsPingMissionOwnershipTest`).
- SQL dynamique de `MarketAdminQueryAdapter` : noms de colonnes issus d'une liste blanche, valeurs liées, `LIKE` échappé ; SQL du chat lié par paramètres (pas d'injection constatée).
- Aucun `TODO/FIXME`, aucun `Thread.sleep` ; `.block(` seulement dans le consommateur sync (borné par délai).
- Téléversement de preuves (`EvidenceUploadController`) : délégation au service de fichiers du Kernel avec l'autorisation de l'appelant.

## Non examiné / limites
- Lecture statique uniquement : rien exécuté, aucun test lancé, aucune requête HTTP/WebSocket réelle ; les constats sont déduits du code et des greps croisés (LOG-002 et LOG-009 reposent sur l'absence de câblage trouvée par recherche textuelle dans tout le dépôt).
- Couche Go (`coreBackend/`), `billing/` et `trust/` lus seulement là où ils recoupent la tranche (vérification OTP, consommateur de séquestre, idempotence de compensation).
- Non lus en détail : `ParcelAdminController`, `ReturnDeliveryService`, `ReturnGuaranteeService`, `UserNotificationSseController`, consommateurs Kafka de notify (`FreelancerOrgKafkaEventConsumer`, `UserAccountEventConsumer`), contenu des gabarits de notification, rendu PDF/QR (`ManifestPdfService`, JRXML), algorithmes A*/Kalman de `route`.
- Seuils de performance (taille réelle des tables, volume GPS) non mesurés ; les risques de croissance sont des projections.
- Limites d'infrastructure (taille maximale de corps de requête côté passerelle/proxy) non vérifiées : elles peuvent atténuer LOG-015 et LOG-016.
