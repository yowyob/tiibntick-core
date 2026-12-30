# link-market-agency — audit tnt-link-back-core, tnt-market-back-core, tnt-agency-back-core (14 sous-modules)

Abréviations de chemins : `M/` = `coreBackend/tnt-market-back-core/src/main/java/com/yowyob/tiibntick/core/marketback/`, `L/` = `coreBackend/tnt-link-back-core/src/main/java/com/yowyob/tiibntick/core/linkback/`, `A/` = `coreBackend/tnt-agency-back-core/`.

## Résumé

- Lecture seule, rien exécuté (ni build ni test) : tout est établi par lecture du code ; les constats non rejoués portent « confiance moyenne ».
- **Link** est le module le plus mûr (46 fichiers de test, ITs Testcontainers, verrouillage optimiste déjà corrigé). **Market** est le plus fragile : 198 fichiers pour 14 tests unitaires et aucun test sur le flux commande/paiement. **Agency** est propre côté réactif (aucun `.block()`) mais 7 sous-modules sur 14 n'ont aucun test, dont la facturation.
- Risques majeurs : (1) Market perd son verrouillage optimiste (la version n'est jamais recopiée) : tout second `save` d'un même agrégat échoue ; (2) Market prend tenant, client et auteur dans le corps de la requête et ne contrôle pas la propriété en lecture (commandes, devis, contrats, avis), avec un contournement du contrôle de propriété des offres ; (3) le paiement Market est auto-déclaré (montant, référence, moyen) sans vérification ni remboursement.

Décompte : 6 bloquants, 23 importants, 7 améliorations, 8 fonctions manquantes (LMA-M).

## Constats

### LMA-001 · Verrouillage optimiste Market cassé : la version n'est jamais recopiée · bloquant · données/concurrence · confiance moyenne
- Où : `M/adapter/out/persistence/entity/MarketOrderEntity.java:221` (idem `MarketCampaignEntity:102`, `MerchantContractEntity:91`, `ProviderReviewEntity:90`, `ServiceOfferEntity:144`) ; `M/adapter/out/persistence/mapper/MarketOrderMapper` (`toEntity`) et `MarketCampaignMapper.java:48` ; changeset `008-align-market-schema-with-entities.yaml:162-178`.
- Constat : cinq entités portent un `@Version long` primitif ; les mappers construisent une entité neuve (version 0) à chaque `save` et ne relisent jamais la version stockée. Le changeset 008 pose `version BIGINT NOT NULL DEFAULT 1`. Spring Data R2DBC émet alors `UPDATE … WHERE version = 0` sur une ligne en version ≥ 1 : 0 ligne touchée, `OptimisticLockingFailureException`. Aucune occurrence de `version` dans `adapter/out/persistence` hors des entités. Corroboration : Link a corrigé exactement ce défaut (`L/adapter/out/persistence/NetworkAlertPersistenceAdapter.java:27-33`, `DaoZonePersistenceAdapter.java:25-30` : « every second update of the same row fails with an optimistic-locking error », relecture de la version stockée) et les mappers Agency recopient la version (`BillingMapper:30,58`, `MissionMapper:56`). L'IT Market `MarketSchemaAlignmentIntegrationTest` n'éprouve que `R2dbcEntityTemplate`, pas les adaptateurs.
- Pourquoi c'est grave : `placeOrder` puis `confirmOrder` (qui fait lui-même 2 `save`), `processPayment`, `dispatch`… échouent dès la deuxième écriture d'une commande : le flux commande/paiement entier est probablement inutilisable en base réelle, ou, si la version est contournée ailleurs, sans protection contre les écritures concurrentes.
- Correctif proposé : recopier la version relue comme Link (`findById` puis `setVersion`/`setNew(false)`), ou porter la version dans le domaine ; ajouter un IT par adaptateur qui enchaîne deux `save` du même agrégat (effort : M).

### LMA-002 · Tenant, client et auteur lus dans le corps de la requête (affectation de masse, usurpation inter-tenant) · bloquant · sécurité · confiance haute
- Où : `M/adapter/in/web/MarketOrderController.java:58` + `M/application/port/in/command/PlaceMarketOrderCommand.java` (`tenantId`, `clientId` `@NotNull` dans le corps) ; `MarketCampaignController.java:48` (`CreateCampaignCommand.tenantId/adminId`) ; `MerchantContractController.java:49` (`InitContractNegotiationCommand.tenantId/merchantId`) ; `ProviderReviewController.java:48` (`SubmitReviewCommand.tenantId/clientId/providerId`) ; `M/adapter/in/sync/MarketOfflineOperationApplier` (`r.tenantId()` pris du JSON client, ~490 lignes).
- Constat : le tenant et l'identité de l'acteur viennent du corps, jamais du JWT (contraste : `MarketServiceOfferController.create` impose le tenant du jeton). Dans `placeOrder` (`MarketOrderApplicationService.java:134-141`), `actorPort.exists(clientId)` vérifie seulement l'existence ; `offerRepository.findById(ServiceOfferId)` n'a pas de filtre de tenant.
- Pourquoi c'est grave : un utilisateur authentifié passe une commande, un avis ou un contrat au nom d'un autre acteur ou d'un autre tenant ; le canal hors-ligne (`sync`) ouvre le même trou par lots.
- Correctif proposé : dériver tenant et acteur du `MarketIdentity` du JWT, retirer ces champs des commandes (ou les comparer et refuser en cas d'écart), filtrer toutes les recherches par tenant (effort : M).

### LMA-003 · Lectures sans contrôle de propriété (BOLA) : commandes, devis, contrats, avis, statistiques · bloquant · sécurité · confiance haute
- Où : `M/adapter/in/web/MarketOrderController.java` (`GET /{id}`, `/by-client/{clientId}`, `/by-provider/{providerId}`, `/by-status/{status}`) ; `QuoteRequestController` (`get`, `by-client`, `by-provider`) ; `MerchantContractController` (get, by-merchant, by-provider) ; `ProviderReviewController` (`get`, `by-client`, avis PENDING/REJECTED inclus) ; `MarketCampaignApplicationService.getCampaign` (`findById(CampaignId)` sans tenant) ; `MarketStatsController` (`/stats/overview`, `/stats/provider/{providerId}` : chiffre d'affaires par prestataire, aucune permission).
- Constat : tout utilisateur authentifié du tenant lit n'importe quelle commande (adresses, destinataire, montants), devis, contrat ou statistique en passant l'identifiant ; l'identifiant client/prestataire du chemin n'est pas rapproché de l'appelant.
- Pourquoi c'est grave : fuite de données personnelles et commerciales (loi 2024/017) ; énumération des chiffres d'affaires des concurrents.
- Correctif proposé : `ownership.requireActor/requireAny` sur chaque lecture par identifiant, filtrer les listes sur l'acteur de l'appelant (sauf rôle admin/modération), protéger `MarketStatsController` par `@RequirePermission` (effort : M).

### LMA-004 · Paiement auto-déclaré, sans contrôle d'intégrité ni idempotence · bloquant · argent · confiance haute
- Où : `M/application/service/MarketOrderApplicationService.java:225-256` (`processPayment`), `M/domain/model/MarketOrder.java:151-160` (`markAsPaid`), `recordSettlement` (même service, ~l.260).
- Constat : le client fournit `paymentMethod`, `transactionRef` et `paidAmountXaf` ; `markAsPaid` vérifie seulement `status == CONFIRMED`, ni montant ≥ `pricing.total()`, ni devise. Le règlement est enregistré `PAID` avec commission 0, sans appel au mobile money (la limite R3 documentée ne couvre que le portefeuille). Pas d'idempotence sur `transactionRef` (règlement écrit avant le `save` de la commande). `dispatchOrder` (l.331) accepte n'importe quel UUID de mission (`UUID.fromString` lève avant la vérification delivery-core, qui ne fait que journaliser). Le prestataire seul enchaîne dispatch → en transit → livré → terminé (`markInTransit`/`markDelivered`/`completeOrder`, l.378-400) sans preuve de livraison ni confirmation du client.
- Pourquoi c'est grave : un client déclare payer 1 XAF et obtient le service ; un prestataire peut clore une commande sans livrer ; le même paiement peut être enregistré deux fois.
- Correctif proposé : vérifier le paiement auprès du Kernel/wallet (ou refuser tout statut PAID non confirmé par événement), comparer montant et devise, clé d'idempotence unique sur `transactionRef`, exiger la preuve de livraison ou la confirmation client avant `COMPLETED` (effort : L).

### LMA-005 · Contournement du contrôle de propriété des offres, écriture inter-tenant · bloquant · sécurité · confiance haute
- Où : `M/application/service/MarketServiceOfferApplicationService.java:343-347` (`requireOfferOwner`), appelé aux l.108, 154, 167, 180 ; `offerRepository.findById(new ServiceOfferId(...))` sans tenant (l.106, 152, 165, 178, 190, 209).
- Constat : `listingRepository.findById(offer.getListingId(), tenantId).flatMap(requireOwner).thenReturn(offer)` : si l'annonce n'est pas trouvée dans le tenant de l'appelant, le `flatMap` est sauté et l'offre est renvoyée comme autorisée. Combiné à la recherche d'offre sans tenant, un utilisateur du tenant A modifie, active ou archive l'offre d'un tenant B (id connu). `getOffer`, `simulatePrice`, `getOffersByListing` n'ont pas non plus de filtre de tenant.
- Pourquoi c'est grave : contournement d'autorisation inter-tenant sur les tarifs.
- Correctif proposé : `switchIfEmpty(error)` avant le contrôle, recherche d'offre filtrée par tenant (effort : S).

### LMA-006 · Résolution d'identité d'un acteur ouverte à tout utilisateur authentifié, sans borne · bloquant · sécurité/données personnelles · confiance moyenne
- Où : `L/adapter/in/web/ActorIdentityController.java:41` (`GET /{actorId}/identity`) et `:50` (`POST /identities/batch`) ; `identity/tnt-actor-core/.../ActorIdentityResolutionService.resolve` (~l.39, simple `kernelActorPort.findById`) ; `L/adapter/in/web/NetworkNodeController` (`/by-ref/batch`).
- Constat : nom d'affichage, téléphone et e-mail de n'importe quel acteur sont renvoyés sans autorisation ni filtre de tenant ; le lot prend un `List<UUID>` sans plafond avec un `flatMap` non borné vers le Kernel. La partie résolveur n'a été lue que superficiellement.
- Pourquoi c'est grave : annuaire de données personnelles accessible à tout compte ; amplification vers le Kernel (déni de service).
- Correctif proposé : limiter à l'acteur lui-même et à ses contreparties légitimes (mission, nœud voisin), masquer téléphone et e-mail par défaut, plafonner le lot (par ex. 50) et la concurrence (effort : M).

### LMA-007 · `placeOrder` ne vérifie pas l'éligibilité de l'offre · important · métier · confiance haute
- Où : `M/application/service/MarketOrderApplicationService.java:141-153` ; `M/domain/model/DeliveryRequest.java:19` (`distanceKm()`).
- Constat : `offer.isAvailableFor(...)` (statut ACTIVE, poids, taille, distance max, express) n'est utilisé que dans `simulatePrice` ; `placeOrder` passe directement à `offer.estimatePrice`. `distanceKm()` renvoie 0.0 si les coordonnées manquent : en les omettant, on obtient le prix minimal et on saute `maxDistanceKm`. Le statut PUBLISHED de l'annonce n'est pas vérifié.
- Pourquoi c'est grave : commande sur une offre archivée, hors contraintes, à prix minimal.
- Correctif proposé : appeler `isAvailableFor`, exiger les coordonnées, vérifier l'annonce publiée (effort : S).

### LMA-008 · Devis : réponse d'un prestataire non invité, sélection sans contrôle de validité · important · sécurité/métier · confiance haute
- Où : `M/application/service/QuoteRequestApplicationService.java:92-95` (`submitQuoteResponse`), `:224` (`selectResponse`), `MarketOrder.fromQuote`.
- Constat : `ownership.requireActor(cmd.providerId())` utilise le `providerId` du corps, pas `quote.getProviderId()` ; `QuoteNegotiationService.assertProviderMayRespond` existe mais n'est jamais appelé. `fromQuote` reprend le prestataire d'origine avec le prix de la réponse sélectionnée (celle d'un tiers). `selectResponse` ne contrôle ni `isExpired` ni `QuoteResponse.isValid()` (`validUntil`). Aucun ordonnanceur d'expiration (`findPendingExpired` et `QuoteRequest.expire` jamais utilisés). Repli de prix : un prix ≤ 0 avec moteur en échec est enregistré tel quel (`resolveProposedPrice`).
- Pourquoi c'est grave : commande pour le prestataire B au prix du prestataire A, prix nul ou négatif.
- Correctif proposé : brancher `assertProviderMayRespond`, refuser expiré/invalide, rejeter prix ≤ 0, planifier l'expiration (effort : M).

### LMA-009 · Contrat marchand : les signatures ne sont pas persistées, le contrat ne peut jamais devenir ACTIVE · important · bug avéré · confiance haute
- Où : `M/domain/model/MerchantContract.java:32-33` (`merchantSigned`, `providerSigned`), `:72` (`reconstitute`), `:105-130` ; `M/adapter/out/persistence/mapper/MerchantContractMapper`.
- Constat : les deux indicateurs n'ont ni colonne, ni paramètre de `reconstitute`, ni champ de mapper. Après la signature du marchand (AWAITING_SIGNATURES), la contre-signature recharge `merchantSigned=false` et le contrat reste AWAITING_SIGNATURES. `signByMerchant(merchantId)` ignore son argument (n'importe qui signe) ; `terminate(reason)` (l.127) ignore la raison et n'a pas de garde d'état. `recordExecution`/`currentTier` (remises de volume) ne sont jamais utilisés par les commandes. Les erreurs JSON du mapper sont avalées (`toJson` et `fromJsonTiers` renvoient `"[]"`).
- Pourquoi c'est grave : fonctionnalité contractuelle inopérante ; paliers de remise silencieusement perdus.
- Correctif proposé : persister les signatures (ou les déduire d'une table de signatures horodatées avec l'identité), vérifier l'identité du signataire, ne plus avaler les erreurs (effort : M).

### LMA-010 · Campagnes : le code promo est effacé au rechargement, jamais appliqué · important · bug avéré · confiance haute
- Où : `M/domain/model/MarketCampaign.java:66` (`reconstitute`), `M/adapter/out/persistence/mapper/MarketCampaignMapper.java:29-34,57` ; `M/application/port/in/command/PlaceMarketOrderCommand.promoCode`.
- Constat : `reconstitute` ne restaure ni `promoCode`, ni `adminId`, ni `maxUsage`, ni `usageCount` (l'entité n'a pas de colonnes `max_usage`/`usage_count`) ; `toEntity` écrit `campaign.getPromoCode()` = null après tout rechargement. `activateCampaign` (relecture puis `save`) efface donc le code en base et `validatePromoCode` échoue. Le `promoCode` de la commande est ignoré ; `CampaignEligibilityService` n'est jamais appelé ; `recordUsage` jamais ; `MarketOrder.applyDiscount` inutilisé. Colonnes détournées (`scope_provider_ids` contient des ids d'annonce, `scope_cities` des types de prestataire). `createCampaign` porte `market-campaign:write`, accordée au prestataire (`MarketEnrollment.PROVIDER_PERMISSIONS`) alors que le contrôleur est dit « géré par l'admin » ; `getCampaign`/`activate` sans filtre de tenant.
- Pourquoi c'est grave : les promotions n'ont aucun effet et un prestataire peut créer des campagnes réservées à l'administration.
- Correctif proposé : colonnes et mapper complets, appliquer la remise côté serveur dans `placeOrder`, restreindre la permission (effort : M).

### LMA-011 · Avis : création possible sans commande valide, modération sans filtre de tenant · important · bug avéré · confiance haute
- Où : `M/application/service/ProviderReviewApplicationService.java:58-60` (`submitReview`), `approveReview`/`rejectReview`/`flagReview`.
- Constat : `orderRepository.findById(...).flatMap(requireAny).then(defer(findByOrderId))` : commande introuvable (y compris d'un autre tenant) ⇒ le contrôle de propriété est sauté et l'avis est créé avec `clientId`/`providerId`/`listingId` du corps, sans rapprochement avec la commande ni vérification qu'elle est `COMPLETED`. Ces avis alimentent la note (`updateListingRating`, `syncProviderRating` vers `rateActor`). La modération utilise `reviewRepository.findById(ReviewId)` sans tenant ; `submitReview` sans `@Transactional`.
- Pourquoi c'est grave : faux avis, manipulation de la réputation d'un prestataire, modération inter-tenant.
- Correctif proposé : `switchIfEmpty(error)`, déduire client/prestataire/annonce de la commande, exiger `COMPLETED` et un avis unique, filtrer par tenant (effort : S).

### LMA-012 · Squattage de prestataire à la création d'annonce · important · sécurité · confiance haute
- Où : `M/application/service/MarketListingApplicationService.java:68-71,117` (`createListing`, `validateProviderExists`).
- Constat : pas de `@MarketPermission` ; `providerId` vient du corps et seule l'existence de l'acteur est vérifiée, pas l'identité de l'appelant. Le créateur devient propriétaire (D-233) et le vrai prestataire reçoit « a déjà une annonce ».
- Pourquoi c'est grave : usurpation de l'annonce d'un tiers, blocage du vrai prestataire.
- Correctif proposé : imposer `providerId = acteur de l'appelant` (sauf administrateur) (effort : S).

### LMA-013 · Mises à jour perdues sur l'annonce · important · concurrence · confiance moyenne
- Où : `M/application/service/MarketListingApplicationService.java:307` (`trackView`) ; `MarketListingEntity` (pas de `@Version`) ; `getListingsByProvider`.
- Constat : `trackView` charge l'agrégat entier puis le réécrit : une suspension ou approbation concurrente peut être écrasée. Ouvert à tout utilisateur authentifié sans limitation. `getListingsByProvider` charge toutes les annonces du tenant et filtre en mémoire ; pas de pagination sur les listes.
- Correctif proposé : `UPDATE … SET views = views + 1` atomique, filtre SQL, pagination (effort : S).

### LMA-014 · Recherche de proximité : SQL probablement invalide · important · bug probable · confiance moyenne
- Où : `M/adapter/out/persistence/repository/R2dbcMarketListingRepository.java:49` (`HAVING distance < :radiusKm`).
- Constat : `HAVING` sur un alias de sortie sans `GROUP BY` n'est pas accepté par PostgreSQL ; `/search/nearby` échouerait. La distance est calculée par trigonométrie sphérique manuelle alors que PostGIS est disponible. Non exécuté.
- Correctif proposé : sous-requête ou `WHERE` sur l'expression, `ST_DWithin` ; ajouter un IT (effort : S).

### LMA-015 · Recherche : tenant en paramètre, annonces non publiées exposées, indexation incomplète · important · sécurité/qualité · confiance moyenne
- Où : `M/adapter/in/web/MarketSearchController` (`top-by-city`, `qr/{qr}`, `MarketSearchQuery.tenantId`) ; `getTopListingsByCity` (`findByTenantId`) ; `M/adapter/out/search/MarketSearchIndexAdapter` ; `M/application/service/MarketSearchApplicationService.java:92,99,106`.
- Constat : le tenant vient d'un paramètre de requête ; le « top par ville » renvoie les annonces de tout statut (brouillon, rejetée, suspendue) avec leurs contacts. `MarketListingDocument.serviceTypes` n'est jamais renseigné : le filtre par type de service ne correspond à rien. `searchListings` sans pagination (taille par défaut ES = 10) et sans filtre de tenant dans la requête ES ; l'enchaînement `.and().or().or()` a une précédence ambiguë (confiance faible) ; la note ES n'est jamais mise à jour (`updateRating` inutilisé) ; `searchByRating` pagine en mémoire. `searchOffersByServiceType`, `searchByPriceRange` et `compareProviders` lèvent `UnsupportedOperationException` alors que `findByServiceType`/`findByPriceRange` existent dans le dépôt d'offres.
- Correctif proposé : tenant du JWT, filtre `PUBLISHED`, renseigner et tester l'index (effort : M).

### LMA-016 · Annulation après paiement sans remboursement ni litige tracé · important · argent · confiance haute
- Où : `M/domain/model/MarketOrder.java:196-216` (`cancel`, `requestRefund`, `markRefunded`) ; `MarketOrderApplicationService.java:511` (`cancelOrder`), `openDisputeIfCommitted`.
- Constat : les statuts REFUND_REQUESTED/REFUNDED existent mais `requestRefund`/`markRefunded` ne sont jamais appelés ; `cancelOrder` après PAID ne déclenche aucun remboursement, seulement un litige « au mieux » dont les erreurs sont avalées. Aucun flux de résolution de litige.
- Pourquoi c'est grave : argent encaissé et non restituable par le système.
- Correctif proposé : voir LMA-M-001 (effort : L).

### LMA-017 · Aucun test sur le flux critique Market · important · tests · confiance haute
- Où : `coreBackend/tnt-market-back-core/src/test` (14 fichiers dont 1 utilitaire `EngineKit`) ; `tnt-bootstrap/src/test/.../MarketEndUserFullStackIT`, `MarketOwnershipFullStackIT`, `MarketEnforcementFullStackIT`, `MarketSchemaAlignmentIntegrationTest`.
- Constat : aucun test sur la machine d'états `MarketOrder`, `MarketOrderApplicationService` (610 lignes, 8 collaborateurs), le devis et la tarification, le contrat, les campagnes, les mappers de persistance ; aucun IT n'appelle `/orders`, `/payment` ou `/confirm`. C'est ce qui a laissé passer LMA-001, 009, 010.
- Correctif proposé : IT de bout en bout commande → confirmation → paiement → livraison → avis sur conteneurs ; tests de mappers aller-retour (effort : L).

### LMA-018 · Vote DAO : compteurs non atomiques, désynchronisés du registre des votes · important · intégrité · confiance moyenne
- Où : `L/application/service/DaoProposalApplicationService.java:40-51` ; `L/adapter/out/persistence/DaoProposalPersistenceAdapter.save`.
- Constat : `hasVoted`, puis `recordVote`, puis `save(proposal)` avec les compteurs incrémentés en mémoire. `save` relit la version stockée juste avant d'écrire (même mécanisme que LMA-001), ce qui neutralise le verrouillage optimiste : deux votes concurrents de votants différents perdent un incrément ; les compteurs divergent des lignes de `dao_proposal_votes`. Pas de transaction entre `recordVote` et `save`. La contrainte `uq_dao_proposal_votes_member` (migration 004:42) empêche bien le double vote.
- Correctif proposé : `UPDATE … SET votes_for = votes_for + 1`, ou calcul du décompte depuis la table des votes à la clôture (effort : S).

### LMA-019 · Gouvernance DAO : pas d'appartenance, pas de quorum, zone non vérifiée · important · sécurité/métier · confiance moyenne
- Où : `L/application/service/DaoProposalApplicationService.java` (`propose`, `close`), `DaoProposal.vote`, `DaoZoneRule.fromApproved`.
- Constat : tout utilisateur authentifié propose et vote dans toute zone (Sybil possible : rien ne lie le vote à une appartenance à la zone) ; `propose` ne vérifie ni l'existence, ni l'activité, ni le tenant de la zone (seule la clé étrangère protège) ; aucun quorum (`close()` = `votesFor > votesAgainst`, une seule voix suffit) ; `DaoProposal.vote` n'est pas idempotent. Atténuation : la règle approuvée démarre en mode WARN et un administrateur l'applique.
- Correctif proposé : exiger une appartenance ou une réputation minimale, un quorum, la vérification de zone (effort : M).

### LMA-020 · Récompense de réputation perdue en cas d'échec après enregistrement · important · intégrité · confiance moyenne
- Où : `L/application/service/ReputationApplicationService.java:90-99` (`judge`, `recordOnce` puis `award`).
- Constat : `recordOnce` est écrit d'abord ; si `award` échoue après ses 3 essais, la relance Kafka obtient `first == false` ⇒ `NOT_RECORDED`, et la récompense est perdue définitivement. La récompense du défi est distincte de `markCompleted`.
- Correctif proposé : inverser l'ordre ou rendre l'ensemble transactionnel / relançable via un statut (effort : M).

### LMA-021 · Agency : contrôleurs sans garde et service qui ne vérifie pas l'appartenance à l'agence · important · sécurité · confiance moyenne
- Où : `A/tnt-agency-compliance-core/.../ComplianceController` (5 routes), `A/tnt-agency-analytics-core/.../AnalyticsController` (4), `TrackingController`, `IntakeController` (`getContext`, `submit`, `listPending`), lectures de `BillingController`, `CommissionController`, `HubParcelController`, `AgencySyncController` (garde partielle).
- Constat : beaucoup de routes n'ont que `@PreAuthorize("isAuthenticated()")` ou rien. La correspondance chemin/JWT sur le tenant est assurée par `TenantPathGuardWebFilter` (saine), mais `requireAgency` dans les services vérifie seulement que l'agence existe dans le tenant, pas que l'appelant en fait partie : tout utilisateur du tenant lit litiges, réclamations, tableaux de bord, factures, politiques de facturation de n'importe quelle agence. Constat de sécurité de code, hors gouvernance. Lecture partielle : les routes ont été listées par grep, pas toutes ouvertes.
- Correctif proposé : `@RequirePermission` par route et contrôle d'appartenance à l'agence côté service (effort : M).

### LMA-022 · Agency conformité : litige et incident lus par identifiant seul (BOLA entre agences) · important · sécurité · confiance moyenne
- Où : `A/tnt-agency-compliance-core/.../ComplianceController` (`getDispute`, `getIncident`), `queryService.getDispute(tenantId, disputeId)`, `getIncident(incidentId)`.
- Constat : le paramètre `agencyId` du chemin est ignoré ; `getIncident` n'a même pas le tenant. `submitClaim` accepte `contactEmail` et `missionId` sans validation.
- Correctif proposé : filtrer par `(tenantId, agencyId, id)` (effort : S).

### LMA-023 · Agency facturation : erreurs du Core avalées, facture locale fabriquée, non idempotente · important · argent · confiance haute
- Où : `A/tnt-agency-billing-core/.../application/service/BillingService.java:70,83` (`activatePolicy`/`archivePolicy`), `:131-` (`generateInvoice`), `adapter/out/clients/InvoiceCoreClient.java:50,67` ; migration `002_create_billing_policies_and_invoices.sql`.
- Constat : `onErrorResume(e -> Mono.empty())` sur l'activation/archivage du Core puis enregistrement local : la politique locale et celle du Core divergent. `createPolicy` retombe sur une vue « DRAFT » sans identifiant. `generateInvoice` fabrique un numéro `"INV-" + 8 caractères de missionId` et un statut « GENERATED » si le Core ne répond pas ; l'appel n'est pas idempotent (aucun contrôle de facture existante) et la table `invoice_records` n'a pas de contrainte d'unicité sur `mission_id` ni sur `reference` (seuls des index). `agencyId` vient du corps et n'est rapproché que de la mission ; `estimate` accepte `distanceKm`/`weightKg` négatifs ; pas de `@Valid`.
- Pourquoi c'est grave : doublons de factures, numéros non séquentiels et pouvant entrer en collision, politique locale active alors que celle du Core ne l'est pas.
- Correctif proposé : propager l'erreur, index unique `(tenant_id, mission_id)` et `(tenant_id, reference)`, vérification d'existence avant génération, validation des entrées (effort : M).

### LMA-024 · Agency : sept sous-modules sans aucun test, dont facturation · important · tests · confiance haute
- Où : `tnt-agency-billing-core` (20 fichiers), `-onboarding-core` (16, `OnboardingService` 431 lignes), `-fleet-local-core` (17), `-intake-core` (11), `-staff-core` (16), `-inbox-core` (8), `-analytics-core` (3).
- Constat : 0 test. `tnt-agency-assignment-core` (2 280 lignes) n'a que 2 tests, `commission` 1, `eventing` 1.
- Correctif proposé : au minimum des tests de service pour facturation, intake et onboarding (effort : L).

### LMA-025 · Agency : référence de demande d'intake à 4 chiffres, collision et énumération · important · bug probable/sécurité · confiance moyenne
- Où : `A/tnt-agency-intake-core/.../domain/IntakeReferenceGenerator.java` ; `IntakeController.getByReference` (route `/api/v1/agency-registry/intake-requests/{reference}`, sans tenant ni garde) ; migration `002_create_client_intake_requests.sql:10` (`reference_code UNIQUE`).
- Constat : `REF-yyyyMMdd-NNNN` n'offre que 9 000 valeurs par jour. La contrainte `UNIQUE` fait échouer l'insertion en cas de collision (environ 40 % de risque dès 100 demandes par jour, calcul des anniversaires) sans reprise. La consultation par référence est devinable et renvoie noms, adresse de livraison, code de suivi et identifiant de mission. Je n'ai pas vérifié si cette route est publique dans la configuration de sécurité.
- Correctif proposé : référence aléatoire de forte entropie avec reprise sur collision, limiter les champs renvoyés en consultation publique (effort : S).

### LMA-026 · Agency : commission fixe de 5 000 XAF créée à chaque livraison · important · métier/argent · confiance moyenne
- Où : `A/tnt-agency-assignment-core/.../MissionService.java:78` (`DEFAULT_COMMISSION`), `:683` (`createAutoCommission`) ; `commission_records` sans unicité sur `(mission_id, deliverer_id)` (migration `002_create_commission_records.sql`).
- Constat : toute mission livrée génère une commission de 5 000 XAF quel que soit le prix, sans règle de calcul ni garde contre un doublon si `deliver` est rejoué ; le paiement est désactivé (renvoie 501, documenté R1).
- Correctif proposé : calcul depuis la politique de l'agence et contrainte d'unicité (effort : M).

### LMA-027 · Agency : client HTTP vers le Core sans délai d'attente · important · résilience · confiance moyenne
- Où : `A/tnt-agency-org-core/.../config/AgencyPlatformClientConfig.java:38-85`.
- Constat : le `WebClient` `agencyPlatformWebClient`, partagé par tous les clients Agency (facturation, livraison, conformité, flotte, inventaire…), n'a ni délai de connexion ni délai de réponse (contrairement au relais cartographique de Link, 3 s/30 s, et à `TrustClientConfig`). Les appels Core peuvent rester suspendus.
- Correctif proposé : `responseTimeout` et `ReadTimeoutHandler` + disjoncteur sur les chemins critiques (effort : S).

### LMA-028 · Market : aucun contrôle de disponibilité du rôle admin sur les campagnes et le canal hors-ligne contourne les gardes · important · sécurité · confiance faible
- Où : `M/adapter/in/sync/MarketOfflineOperationApplier` ; `MarketAccess` (mode `log`).
- Constat : en mode `log`, `MarketAccess` ne refuse jamais (documenté), et un appel interne sans utilisateur n'est jamais refusé ; l'applicateur hors-ligne s'appuie sur ce comportement. Je n'ai pas confirmé quel mode est actif en production ni si `MarketOfflinePushGuard` couvre tous les types d'opération.
- Correctif proposé : confirmer le mode `identified` en production et tester un refus par type d'opération (effort : S).

### LMA-029 · Link : IP cliente prise de `X-Forwarded-For` (contournement de limitation) · important · sécurité · confiance moyenne
- Où : `L/adapter/in/web/ParcelTrackingController.java:45`, `L/adapter/in/web/security/LinkPlatformKeyWebFilter.java:132`, `L/adapter/in/web/PublicLinkMapController.java:101`.
- Constat : première valeur de `X-Forwarded-For`, contrôlée par le client si le proxy ne l'écrase pas : une limitation par IP se contourne en changeant l'en-tête. Dans `NearbyRateLimiter.tryAcquire`, `INCR` puis `EXPIRE` ne sont pas atomiques (clé sans TTL si le processus s'arrête entre les deux) et la limitation échoue fermée (500) si Redis est indisponible.
- Correctif proposé : dernière valeur ajoutée par le proxy de confiance (ou `ForwardedHeaderTransformer`), script Lua `INCR`+`EXPIRE`, comportement de repli explicite (effort : S).

### LMA-030 · Market : montants en `long` côté domaine, colonnes DECIMAL(15,2) · amélioration · qualité · confiance moyenne
- Où : `M/domain` (`Money`), colonnes des entités ; `Money.multiply(double)`.
- Constat : conversions entre `long` XAF et décimaux, `multiply(double)` introduit des arrondis ; devise « XAF » codée en dur et identifiants `Xaf` (déjà connu : P-23 de `docs/audits/raw/audit-4-yow-i18n-kernel.md`).
- Correctif proposé : `BigDecimal` + devise portée par la commande (effort : M).

### LMA-031 · Market : service applicatif trop gros, dépendances concrètes inter-modules · amélioration · architecture · confiance haute
- Où : `M/application/service/MarketOrderApplicationService.java` (610 lignes, 8 collaborateurs ; injecte le `LoyaltyService` et le `TntClientProfileService` concrets de tp-core).
- Constat : service Dieu, enchaînements « au mieux » (`enrichOnCompletion`, génération de facture dans `confirmOrder`, non transactionnel avec 2 `save`) qui avalent les erreurs dans des flux `@Transactional`. Ports sortants à introduire pour les modules voisins (règle hexagonale).
- Correctif proposé : découper (commande, paiement, clôture) et passer par des ports (effort : L).

### LMA-032 · Market : code dupliqué et TODO périmés · amélioration · qualité · confiance haute
- Où : `QuoteRequestApplicationService` et `MarketServiceOfferApplicationService` (`toMarketMoney`, `toPricingContext`, `toDeliveryPriority`, `parseTenantIdOrNull` dupliqués) ; « TODO(market-migration) » dans `markInTransit`, `MarketSearchApplicationService`, `ProviderReviewApplicationService` ; javadoc dupliquée sur `MarketKafkaConsumer`.
- Correctif proposé : extraire un mapper partagé, supprimer ou traiter les TODO (effort : S).

### LMA-033 · Market : propriété enregistrée « au mieux » et identité en double · amélioration · sécurité · confiance moyenne
- Où : `M/application/security/MarketOwnership.recordOwner` ; `MarketIdentity.fromToken` (ajoute `ctx.userId()` deux fois).
- Constat : un échec d'enregistrement laisse la ressource sans propriétaire et la renvoie sur le chemin hérité (permissif). Le double ajout est sans effet fonctionnel mais révèle une relecture insuffisante.
- Correctif proposé : échouer la création si la propriété n'est pas enregistrée (effort : S).

### LMA-034 · Agency : `MissionService` de 770 lignes et `catch (Exception)` à revoir · amélioration · qualité · confiance moyenne
- Où : `A/tnt-agency-assignment-core/.../MissionService.java` (770 lignes, seuil 600) ; `catch (Exception e)` à `HubHandoffService.java:234`, `KafkaAgencyEventPublisher.java:125` (légitime : sérialisation), `AgencySyncService.java:165`, `AgencyOfflinePushGuard.java:146`, `AgencyMissionOfflineOperationApplier.java:143`, `AgencyOfflineOpContracts.java:159`, `InvoiceCoreClient.java:87` (non ouverts, à relire).
- Correctif proposé : extraire les orchestrations (création, livraison, synchro Core) ; vérifier que chaque `catch` journalise ou propage (effort : M).

### LMA-035 · Link : réglages Kafka et horodatages · amélioration · qualité · confiance moyenne
- Où : `L/config/LinkKafkaConsumerConfig` ; `parseOccurredAt`, `seenAt`.
- Constat : `linkKafkaTemplate` et la fabrique de consommateurs sont construits avec `new` dans des `@Bean` (cycle de vie du producteur non géré explicitement) ; une erreur non réessayable (JSON mal formé) est réessayée 3 fois avant la DLQ ; les horodatages sont lus en `LocalDateTime` UTC, fragile.
- Correctif proposé : classer les exceptions non réessayables, utiliser `Instant` (effort : S).

### LMA-036 · Market : consommateur de paiement confirmé sans producteur · amélioration · architecture · confiance moyenne
- Où : `M/adapter/in/messaging/MarketKafkaConsumer.onPaymentConfirmed` ; `docs/audits/remediation/evenements/journal-technique.md:95`.
- Constat : la branche existe mais aucun producteur ne l'alimente ; la transition statut de mission → commande n'a pas de clôture automatique (`onMissionStatusChanged`).
- Correctif proposé : lier à LMA-004 (événement de paiement du wallet) (effort : M).

## Fonctions métiers manquantes ou incomplètes

Recherche faite dans le code et dans `docs/` (registre des décisions, chantiers Market, audits) : aucune décision ne les écarte pour le Market ; les audits d'éléments voisins citent les remboursements pour le wallet, pas pour le Market.

### LMA-M-001 · Remboursement d'une commande payée · important · confiance haute
- Où : `M/domain/model/MarketOrder.java:207-216` (méthodes existantes, jamais appelées).
- Constat : voir LMA-016. Manque : demande de remboursement, décision (prestataire/administrateur), restitution par le wallet, statut REFUNDED, événement, notification.
- Correctif proposé : service de remboursement + saga avec le wallet Kernel (effort : L).

### LMA-M-002 · Séquestre, versement au prestataire et politique de commission · important · confiance haute
- Où : `MarketOrderApplicationService.recordSettlement` (taux 0, « the market has no commission policy of its own »).
- Constat : aucun séquestre pendant la livraison, aucun versement au prestataire, aucune commission de plateforme, aucun rapprochement. Le décideur doit trancher (le Kernel ne crédite pas sans code, limite R1).
- Correctif proposé : décision à consigner au registre, puis séquestre/versement (effort : L).

### LMA-M-003 · Preuve de livraison et confirmation de réception par le client · important · confiance haute
- Où : `MarketOrderApplicationService.java:378-400`.
- Constat : le prestataire clôt seul ; aucun code de remise, aucune signature, aucune confirmation client dans le flux Market (le Core de livraison en a, non relié).
- Correctif proposé : exiger l'événement de livraison confirmée du Core avant `COMPLETED` (effort : M).

### LMA-M-004 · Résolution des litiges Market · important · confiance moyenne
- Où : `openDisputeIfCommitted` (litige « au mieux » de type `MARKET_CLAIM`).
- Constat : ouverture seulement ; pas de suivi ni de conséquence sur la commande ou le règlement.
- Correctif proposé : relier au module dispute-core et à LMA-M-001 (effort : M).

### LMA-M-005 · Comparaison de prix et recherche d'offres · important · confiance haute
- Où : `MarketSearchApplicationService.java:92,99,106` (`UnsupportedOperationException`).
- Constat : fonction centrale d'une place de marché non livrée alors que les dépôts existent.
- Correctif proposé : implémenter avec pagination et filtre de tenant/statut (effort : M).

### LMA-M-006 · Expiration automatique des devis · amélioration · confiance haute
- Où : `QuoteRequest.expire`, `findPendingExpired` (jamais appelés).
- Correctif proposé : ordonnanceur idempotent sur le modèle de `LinkExpiryScheduler` (effort : S).

### LMA-M-007 · Application des codes promo et des remises de volume · important · confiance haute
- Où : voir LMA-009 et LMA-010 (`CampaignEligibilityService`, `recordUsage`, `applyDiscount`, `recordExecution`, `currentTier` jamais appelés).
- Correctif proposé : appliquer côté serveur dans `placeOrder` après correction de la persistance (effort : M).

### LMA-M-008 · Retour/réexpédition d'une commande Market et réattribution après refus · amélioration · confiance faible
- Constat : aucun flux de retour ni de réattribution du prestataire n'a été trouvé dans le Market ; non confirmé dans les chantiers Go/colis (la chaîne d'échec existe côté livraison). À valider avant de planifier.

## Vérifié et sain

- Propriété Market : `MarketOwnership`/`MarketAccess` avec repli hérité et contournement de l'administrateur de plateforme, couverts par `MarketOwnershipTest` et `MarketOwnershipFullStackIT` ; routes de modération protégées par `@RequirePermission(market-moderation-admin)` ; routes admin avec motif et journal immuable (`AdminMarketSupport`).
- Market : prix de commande calculé côté serveur (le client ne le fixe pas) ; `placeFromQuote` protège la double conversion (`markConvertedToOrder`) ; publication par Outbox (`PublishEventUseCase`, un topic par classe d'événement, clé = identifiant de l'agrégat) ; `MarketKafkaConsumer` idempotent (`advance()`/`reached()` + `ReactiveListenerSupport.await`) ; rejet du canal hors-ligne via `OfflineOperationRejectedException` ; `MarketSchemaAlignmentIntegrationTest` (Testcontainers) vérifie que chaque colonne mappée existe.
- Link : routes `/api/v1/platform/link/**` authentifiées par Client-Id/Api-Key + JWT (`LinkSecurityConfig`), seules `health`, `parcels/track/*` et `public/**` publiques ; enregistrement de nœud (`refId == appelant`, types du catalogue refusés), `findOwned` sur statut/position/balise ; requêtes de proximité plafonnées à 100 avec index GIST ; routes d'administration DAO sous `@RequirePermission(gofp-admin:manage)`.
- Link : `BoardListingService` solide (`claim` atomique, `isOwnedBy`, blocages de sanction, `expireDue` avec compensation, entrée de transport annulée si l'annonce n'est pas enregistrée) ; `LinkExpiryScheduler` idempotent avec `.subscribe()` protégé ; relais MAAS sans SSRF (chemin et requête en variables d'URI), délais 3 s/30 s, flux sans tampon mémoire ; suivi public masqué et limité par IP ; réputation : idempotence `recordOnce`, rayon et âge de position (500 m, 1 800 s), `Retry.max(3)` optimiste sur `award`, `clamp(limit)`, classement de zone masquant les livreurs sanctionnés ; Kafka : `FixedBackOff(1000, 3)` + `DeadLetterPublishingRecoverer` vers `TntTopics.DLQ`, acquittement manuel ; 46 fichiers de test dont ITs de persistance.
- Agency : aucun `.block()`, `.subscribe(`, `Thread.sleep` ni `RestTemplate` dans tout `tnt-agency-back-core` ; montants de facturation en `BigDecimal` ; mappeurs Agency qui recopient la version ; `DeliveryStatusConsumer` attend son travail (`awaitBounded` 30 s) avant l'acquittement et laisse l'erreur remonter vers retry/DLQ ; `KafkaAgencyEventPublisher` publie par Outbox ; `TenantPathGuardWebFilter` rapproche tenant du chemin et du JWT ; paiement des commissions désactivé proprement avant tout changement d'état (501) ; client plateforme sans clé journalisée (4 derniers caractères seulement).

## Non examiné / limites

- Rien n'a été exécuté (pas de build, pas de test, pas de base) : LMA-001, LMA-014 et LMA-018 sont déduits du code et de la mécanique de Spring Data R2DBC ; à confirmer par un IT court.
- Agency lu partiellement : `MissionService` (méthodes d'affectation, livraison, persistance), `CommissionService`, `IntakeService`, `BillingService`, `DeliveryStatusConsumer`, `KafkaAgencyEventPublisher`, `AgencyPlatformClientConfig`. Non lus en détail : `OnboardingService` (431 lignes), `AgencySyncService`, `AgencyOfflinePushGuard`, `HubHandoffService`, `StaffMemberService`, `AgencyRegistryService`, `TrackingService`, workforce, inbox, fleet-local, analytics, et la plupart des migrations Agency (index, colonnes de tenant, politiques RLS : `ENABLE ROW LEVEL SECURITY` est présent mais je n'ai pas vérifié l'existence de politiques).
- Link : `NetworkAlertController`, `LinkPoolingController`, `LinkNotificationController`, `LinkLiveController`, `LinkMapController`, `LeaderboardController`, `NetworkNodeProfileApplicationService`, `TrustLinkApplicationService`, `NetworkAlertApplicationService` et les migrations 005-017 non lus en détail.
- Market : `MarketNotificationAdapter`, `AdminMarketCommerceController` et les migrations hors 008 non relus ; la configuration effective du mode `MarketAccess` (`identified` ou `log`) en production n'a pas été vérifiée.
- Exclus par consigne : gouvernance Agency, `tnt-trust-core`, `GpsPositionKafkaConsumer` et les échecs de tests préexistants listés dans la consigne, décisions D-1 à D-353.
