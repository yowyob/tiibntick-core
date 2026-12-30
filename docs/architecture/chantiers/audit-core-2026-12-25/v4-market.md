# Lot V4-B — Market : séquestre, commission, remboursement, réception, recherche, expiration, codes promo

Décisions : D-372 (séquestre, commission, remboursement), D-383 (réception confirmée, recherche, expiration des devis),
D-360 (codes promo de l'administrateur et des prestataires). Annexes : LMA-M-001, LMA-M-002, LMA-M-003, LMA-M-004,
LMA-M-005, LMA-M-006, LMA-M-007, LMA-016, BIL-010. Hors périmètre par décision : LMA-M-008 (retour et réexpédition).

## Ce qui est construit

### 1. Séquestre à la validation du devis (D-372)

La commande Market est payée par séquestre du Kernel, via le port `IEscrowUseCase` du wallet (non réécrit). Le sujet du
séquestre est l'identifiant de la commande.

| Étape | Route (préfixe `/api/v1/platform/market/orders`) | Qui | Effet |
|---|---|---|---|
| 1 | `POST /{id}/escrow/challenge` | client | commande `CONFIRMED` ; le Kernel envoie un code au client ; la répartition (commission / prestataire) est figée dans la commande |
| 2 | `POST /{id}/escrow/hold` `{challengeToken, code}` | client | le Kernel retient le prix ; commande `PAID` ; rejouable sans effet |

`POST /{id}/payment` refuse désormais `WALLET` (409) : un paiement wallet passe par le séquestre. Les autres modes
(Mobile Money, carte, espèces) gardent la confirmation existante, avec la commission due enregistrée au taux réglé.

### 2. Commission de plateforme réglable (D-372)

* Taux 10 % par défaut ; délai d'expiration des devis 7 jours par défaut ; tous deux dans `administration.tnt_platform_options`
  (changeset administration `015-market-rules`), `GET|PUT /api/v1/admin/market-rules`, permission `market-commerce-admin:manage`
  existante, motif obligatoire (3 à 500 caractères), journal d'administration `PLATFORM_MARKET_RULES_CHANGED`.
  Bornes : taux de 0 à 0,5, délai de 1 à 90 jours.
* La commission se calcule sur le prix **avant remise** (`MarketCommissionPolicy`), arrondie à l'unité (half-up) ; le
  prestataire garde toujours au moins 1 unité.
* Remise d'un prestataire : à sa charge, commission non réduite. Remise de la plateforme : prélevée sur la commission
  (jamais en dessous de 0), le prestataire n'est pas débité au-delà.

### 3. Confirmation de réception et versement (D-383, LMA-M-003)

`POST /{id}/reception` `{photoRef?}` (client, commande `DELIVERED`) : le séquestre est libéré (`RELEASE`), la commande passe
`COMPLETED`, le prestataire est notifié du montant net. Si le Kernel refuse, la commande reste `DELIVERED` et le client réessaie.
Le prestataire ne peut plus clôturer lui-même une commande dont le prix est sous séquestre (409). Le règlement est inscrit
par le wallet à la libération (type `DELIVERY`, mode séquestre), avec la part exacte de la plateforme.

### 4. Remboursement avant livraison (D-372, LMA-M-004)

* Demande : `POST /{id}/refund-request` `{reason}` (client ; commande `PAID`, `DISPATCHED` ou `IN_TRANSIT`) → `REFUND_REQUESTED`.
  L'annulation d'une commande payée par le client équivaut à cette demande.
* Décision du prestataire : `POST /{id}/refund-decision` `{accept, note}` — accepté : séquestre remboursé, `REFUNDED`,
  évènement `tnt.market.order.refunded` ; refusé : un litige `MARKET_CLAIM` du module commun est ouvert quand l'identité de l'appelant le permet (`dispute:create`,
  que le rôle `MARKET_PROVIDER` n'a pas : sinon le refus tient sans litige et l'administrateur tranche depuis la liste), le wallet
  gèle alors le séquestre ; la commande reste `REFUND_REQUESTED`, donc sans versement possible.
* Arbitrage : `GET /api/v1/admin/market/orders/refund-requests`, `POST /api/v1/admin/market/orders/{id}/refund-ruling`
  `{grant, reason}` (`market-commerce-admin`) — accordé : remboursement ; refusé : la commande reprend son état, le prix
  reste retenu ; le litige est clos (`ADMINISTRATIVE_CLOSURE`). Journal `MARKET_REFUND_GRANT|DENY`.
* Un litige retiré ou expiré met fin à la demande (`MarketDisputeConsumer`).
* Le prestataire qui annule une commande payée rend le prix au client.
* Une commande payée hors séquestre (Mobile Money…) : le remboursement est inscrit au registre des exceptions du wallet
  (`MARKET_REFUND_TO_PAY_BY_HAND`) pour être rendu à la main.
* **Pas de retour ni de réexpédition** (LMA-M-008).

### 5. Recherche d'offres (D-383, LMA-M-005)

`GET /api/v1/platform/market/search/offers?tenantId&serviceType&city&minPriceXaf&maxPriceXaf&minRating&weightKg&distanceKm&sort&page&size`
— offres actives des fiches publiées ; zone = ville couverte ; prix estimé pour le poids et la distance ; tri stable
`PRICE_ASC` (défaut), `PRICE_DESC`, `RATING_DESC` (égalités départagées par identifiant) ; pagination (20 par défaut, 100
maximum) avec le total. `offers/by-type`, `offers/by-price` et `compare` ne lèvent plus `UnsupportedOperationException` ;
la comparaison donne, par fiche publiée, l'offre adaptée la moins chère (durée indicative = distance à 30 km/h). La
recherche par note est triée de façon stable.

### 6. Expiration automatique des devis (D-383, LMA-M-006)

`QuoteExpiryScheduler` : toutes les heures (`tnt.market.quote-expiry.cron`), un seul exemplaire à la fois (ShedLock
`market-quote-expiry`). Les devis `PENDING` et `RESPONDED` dont la date est passée passent `EXPIRED` ; client et prestataire
sont notifiés (`QUOTE_EXPIRED`). Durée d'un devis = délai réglé (7 jours par défaut). Un devis `SELECTED` n'expire pas.

### 7. Codes promo (D-360, BIL-010, LMA-M-007)

* Création (`POST /api/v1/platform/market/campaigns`) : administrateur → campagne de la plateforme (remise à sa charge) ;
  tout autre appelant → campagne du prestataire qu'il représente (`adminId` = ce prestataire), limitée à ses offres,
  remise à sa charge, ses fiches seulement.
* Le code se saisit à la commande (`promoCode` de `POST /orders` ; paramètre `promoCode` de `POST /orders/from-quote`),
  insensible à la casse.
* Compteur atomique : une seule instruction SQL incrémente `usage_count` tant que `max_usage` n'est pas atteint et inscrit
  l'usage du client (clé `campaign_id + client_id`) ; un usage par client ; remise plafonnée au prix moins 1 unité ;
  l'usage est rendu si la commande non payée est annulée. Erreur 422 pour un code inconnu, inactif, épuisé, déjà utilisé,
  hors périmètre ou sous le minimum de commande.

## Correctif de sécurité d'accès (en passant)

L'aspect `MarketPermissionAspect` liait l'annotation en argument de conseil : avec un `@Transactional` réactif, Spring ne
pouvait plus la lier (« Required to bind 2 arguments, but only bound 1 ») et toute méthode portant les deux annotations
échouait (placeOrder, completeOrder, createQuoteRequest…). L'annotation est maintenant lue sur la méthode.

## Tables

`tnt_market` (changeset `011-market-money-refund-reception-promo`) : colonnes sur `market_orders` (campagne, commission,
séquestre, remboursement, réception, litige) ; `market_campaigns.provider_id`, `funded_by` ; table `market_campaign_usages`.
`administration.tnt_platform_options` : `market_commission_rate`, `market_quote_expiry_days` (changeset `admin-015-market-rules`).

## Limites connues

* Pas de confirmation automatique de réception : tant que le client ne confirme pas, le prix reste sous séquestre (le
  support peut régler par l'administration du wallet).
* Le Kernel exige le code du client pour retenir le prix ; il n'y a pas de débit sans code.
* L'annulation d'une commande payée n'annule pas la mission de livraison déjà créée.
* Remboursement d'un paiement hors séquestre : à la main (registre des exceptions du wallet).
* Pas de retour ni de réexpédition.
* Les recherches prennent `tenantId` en paramètre (comportement existant, non changé).
