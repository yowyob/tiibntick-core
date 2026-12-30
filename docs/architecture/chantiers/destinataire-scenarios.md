# Le destinataire d'un colis : scénarios, règles et contrat (D-313 à D-315)

Statut : en construction le 2026-12-24 (branche `feat/maj-reseau-link-covoiturage-hors-ligne`, rien de poussé). Décisions du mainteneur : D-313 Q1 à Q4, D-314, D-315 (registre). Recherche : FedEx (suivi destinataire activé par l'expéditeur, SMS ou e-mail avec lien sécurisé), Uber Direct et Bolt (code personnel donné au livreur à l'arrivée, remis par la plateforme au destinataire), cadeaux (suivi sans contenu, appel seulement à l'arrivée, révélation programmée), échecs (2 tentatives, conservation en point de retrait 5 à 8 jours, retour), Cameroun (SMS sortant seulement).

## 1. Les six situations (cinq modes, deux variantes de surprise)

Champ `recipientMode` du besoin de livraison (`POST /api/delivery-needs`, absent = déduit : un e-mail ou un téléphone saisi → `EXTERNAL`, sinon `NO_CONTACT`).

| Mode | Qui est le destinataire | Qui détient le code de livraison | Qui est prévenu, comment |
|---|---|---|---|
| `SELF` | l'expéditeur lui-même (autre adresse) | l'expéditeur | l'expéditeur, comme propriétaire |
| `ACCOUNT` | un compte TiiBnTick choisi (`recipientUserId`) | le destinataire seul (D-312 B) ; le propriétaire ne le lit plus | le destinataire : messagerie du colis, notification dans l'application, e-mail ; le code arrive dans la messagerie (message `CODE` scellé) |
| `EXTERNAL` | une personne sans compte, avec e-mail et/ou téléphone | le destinataire seul : le code part dans le message qui lui est adressé | e-mail + SMS (WhatsApp ensuite) : arrivée prévue, code, lien de suivi sans connexion |
| `SURPRISE_DISCREET` | quelqu'un qui ne doit rien savoir à l'avance | l'expéditeur | rien avant l'arrivée du livreur (ou la date de révélation) ; puis « un colis arrive » ; suivi public sans contenu ni prix ; livreur : « appeler seulement à l'arrivée » ; message cadeau et date de révélation facultatifs |
| `SURPRISE_SILENT` | idem, jamais prévenu par la plateforme | l'expéditeur | le destinataire n'est jamais prévenu ; le livreur appelle l'expéditeur |
| `NO_CONTACT` | une personne sans contact connu | l'expéditeur, qui le transmet lui-même | personne d'autre que l'expéditeur |

Un seul mode par envoi. Règles de validation : `ACCOUNT` exige `recipientUserId` d'un compte existant ; `EXTERNAL` exige au moins un contact valide (e-mail bien formé ou téléphone international) ; `SELF`, `SURPRISE_*` et `NO_CONTACT` n'exigent rien. Les envois sans mode (anciens, ou nés d'une annonce directe) gardent leur comportement d'avant.

## 2. Retrouver et rattacher le compte

- Choix d'un compte à la création : `GET /api/v1/parcel-recipients/search?email=` ou `?phone=` (correspondance exacte, connecté, limité en débit) répond `{userId, displayName}` (nom abrégé : « Awa M. »), jamais le téléphone ni l'e-mail en clair.
- Rattachement d'un compte créé plus tard (D-315 Q6) : dès que l'e-mail **ou** le téléphone du compte correspond, sans attendre de vérification. Risque assumé par le mainteneur : un faux compte portant l'e-mail d'un autre peut lire le code ; atténuation prévue : le Kernel vérifie l'e-mail à l'inscription (à confirmer avec le Kernel).
- Priorité de résolution : `recipientUserId` (mode `ACCOUNT`), sinon e-mail, sinon téléphone.

## 3. Qui lit le code (D-312 B, D-314 Q2)

`GET /api/delivery-needs/{id}/handover-codes` : le code de retrait est toujours lisible par le propriétaire ; le code de livraison l'est **seulement** pour `SELF`, `SURPRISE_*`, `NO_CONTACT` et pour les anciens envois sans mode dont le destinataire n'a pas de compte. Pour `ACCOUNT` et `EXTERNAL` joignable, la réponse porte `deliveryCode: null` et `deliveryCodeHolder: "RECIPIENT"`. Le propriétaire peut demander un **nouvel envoi** (`POST /api/v1/parcel-codes/{id}/resend-delivery`) sans lire le code. La notification d'élection n'inclut plus le code de livraison pour le propriétaire dans ces modes. Le livreur ne lit jamais le code de livraison (inchangé).

## 4. Contenu des messages au destinataire

Modèles fr/en dans l'i18n (`notify.parcel.recipient.*`) : `incoming` (« un colis arrive pour vous », expéditeur par prénom, point relais ou adresse, date prévue, lien de suivi), `code` (le code, jamais dans une notification d'écran verrouillé), `arrival` (le livreur est arrivé), `failed_attempt`, `held_at_relay` (colis conservé au point relais jusqu'au …), `reminder`, `returned`. Mode `ACCOUNT` : IN_APP + e-mail + message dans la messagerie du colis (le code est un message `CODE` scellé). Mode `EXTERNAL` : e-mail et SMS, lien de suivi `…/suivi/{code de suivi}` (suivi public masqué existant, D-136 et D-137 : états, villes, heures ; ni adresse de l'expéditeur ni contenu ni prix).

## 5. Le livreur et le contact (D-315 Q8)

La réponse du besoin au livreur élu ne porte plus le téléphone du destinataire avant la dernière étape. Le livreur joint le destinataire par la messagerie du colis (comptes) ; pour un destinataire sans compte la plateforme prévient à sa place. En `SURPRISE_*` le contact du livreur est l'expéditeur.

## 6. Injoignable, absent, refusé (D-315 Q5)

2 tentatives par défaut (`maxAttempts`, avant 3), l'expéditeur est prévenu après chaque échec ; ensuite le colis va au point relais de destination (ou le plus proche) et y reste 7 jours (rappels J+1, J+4, J+6 au destinataire et à l'expéditeur) ; passé ce délai, retour à l'expéditeur (machine d'états existante : lignes D9 à D12, P11, garantie de retour). Délai et nombre de tentatives réglables par l'administrateur.

**Construit le 2026-12-25 (D-341)** : le cœur des livraisons lève, pour un colis au relais de destination, un rappel à J+1 puis à J+4 après le dépôt (`Delivery.raiseEarlyStorageReminder`, colonne `storage_early_reminders`, tâche horaire existante), chacun une seule fois et seulement avant le rappel de fin de garde (jamais de chevauchement, jamais après l'échéance), en plus du rappel existant de la veille de l'échéance. Côté Go/Points : `RecipientDeliveryEventConsumer` (groupe `tnt-gofp-recipient-events`) écoute `tnt.delivery.events` : arrivée au relais de destination → « colis au relais jusqu'au… » (relais nommé), rappels → `notify.parcel.storage_reminder`, échec « garde expirée » → `notify.parcel.returned`. Destinataire et expéditeur sont prévenus ; SELF, SANS CONTACT et surprise silencieuse ne préviennent que l'expéditeur. Chaque événement n'est traité qu'une fois (mémoire des 5 000 derniers identifiants). Les échecs de tentative signalés par le livreur restent traités par leur appel direct existant (pas de doublon : le consommateur ignore l'échec hors garde expirée). Les jours des deux rappels (défaut 1 et 4) se règlent dans `GET|PUT /api/v1/admin/parcel-rules` ; les moments sont figés au dépôt (`early_reminder_1_at/2_at`).

## 7. Changer le destinataire après la création (D-315 Q7)

`PATCH /api/delivery-needs/{id}/recipient` (propriétaire seulement) : mode, contacts, compte, adresse de destination, point relais cible.
- **Avant la collecte** : libre et sans frais. Journalisé.
- **Après la collecte et jusqu'à la remise** : possible, avec **frais supplémentaires** ajoutés au prix de la livraison ; le changement d'adresse attend l'accord du livreur élu (`PENDING_COURIER` puis `ACCEPTED` ou `REFUSED`) ; le changement de simples contacts ou de mode ne dépend pas du livreur.
- Dans tous les cas : ancien code invalidé, nouveau code émis et envoyé au nouveau destinataire selon son mode, ancien destinataire prévenu (sauf `SURPRISE_*`), ligne de journal immuable (`gofp_recipient_changes` : qui, quand, avant, après, phase, frais, état).
- Frais (construit, D-340) : frais fixe réglable, 500 XAF par défaut (`GET|PUT /api/v1/admin/parcel-rules`), accepté par l'expéditeur avant le changement (`GET …/recipient-change/quote`, `acceptSupplement`). **Pas d'écart de prix recalculé** ; **changement d'adresse ou de point relais après la collecte : non construit**.
- Règlement des frais : enregistrés comme supplément `DUE` de la livraison, affichés dans l'état de paiement ; le règlement par séquestre supplémentaire n'est pas branché au Kernel (non vérifiable sans lui) : décision manuelle sur l'argent (`PAID` / `WAIVED`, motif, journal) via `/api/v1/admin/recipient-change-supplements`.

## 7bis. Changer le lieu après la collecte : accord du livreur, frais dynamique (D-342)

Construit et vérifié par `ParcelCodeChatFullStackIT#changingThePlace` (route MAAS simulée) et `DestinationChangePricingTest` (6 tests).

**Parcours** (propriétaire du besoin ; livreur élu) :
1. `POST /api/delivery-needs/{id}/destination-change/quote` `{newDeliveryAddress | newTargetRelayPointId}` : prix du changement maintenant (aucune écriture). Corps de réponse : `phase` (`BEFORE_PICKUP` / `AFTER_PICKUP`), `extraKm`, `roadFactor`, `feeAmount`, `feeCurrency`, `breakdown` (phrase lisible), `answerMinutes`, `supplementRequired`.
2. `POST /api/delivery-needs/{id}/destination-change` (mêmes champs + `acceptSupplement`) : crée la demande `PENDING` (`201`). Après la collecte sans `acceptSupplement: true` → `409 SUPPLEMENT_NOT_ACCEPTED`. Une seule demande en attente par besoin (`409 DESTINATION_CHANGE_PENDING`). Le livreur est prévenu (notification `notify.destination.change.requested`).
3. Le livreur : `GET /api/v1/destination-changes/pending`, puis `POST /api/v1/destination-changes/{id}/accept|refuse`. Seul le livreur élu répond (`403` sinon) ; une demande déjà close répond `409`.
4. L'expéditeur : `POST /api/v1/destination-changes/{id}/cancel` tant que le livreur n'a pas répondu ; `GET /api/delivery-needs/{id}/destination-changes` pour l'historique.
5. Sans réponse avant `expiresAt` (30 min par défaut, réglable), un balayage chaque minute passe la demande à `EXPIRED` et prévient l'expéditeur ; la destination ne change pas.

**Quand le livreur accepte** : le besoin d'envoi prend la nouvelle adresse (ou le nouveau point relais cible), la livraison du cœur est redirigée (`Delivery.redirectTo`, événement `DeliveryRedirected`, déclencheur `DESTINATION_CHANGED`, ville avant/après seulement, jamais la rue), une ligne immuable est écrite dans `gofp_recipient_changes` (type `ADDRESS` ou `RELAY_TARGET`, frais `DUE` si > 0, consentement du livreur `ACCEPTED`, donc visible dans la liste admin des suppléments), l'expéditeur et le destinataire sont prévenus (`notify.parcel.place_changed` ; pas le destinataire en `SELF`, `NO_CONTACT`, `SURPRISE_SILENT`).

**Frais** (jamais un montant fixe) :
- Avant la collecte : gratuit (l'accord du livreur est tout de même demandé).
- Après : `kilomètres en plus` = distance par la route (MAAS) position du livreur → **nouveau** lieu, moins position du livreur → **ancien** lieu, jamais négative ; `prix de ces kilomètres` = prix(km en plus) − prix(0 km) sur **la grille du livreur élu** (le fixe de la grille n'est pas facturé deux fois) ; `état de la route` = durée donnée par MAAS ÷ durée à la vitesse de référence, bornée entre 1 et le plafond de l'administrateur. Frais = prix × état de la route, au minimum le minimum de l'administrateur dès qu'il y a un détour, arrondi à 10 XAF ; 0 s'il n'y a aucun kilomètre en plus. Gelé dans la demande.
- Sans MAAS (ou itinéraire en erreur) : `503 ROUTE_UNAVAILABLE`, pas de montant deviné. Lieu sans coordonnées : `422 PLACE_WITHOUT_COORDINATES`.
- Mode de déplacement pris sur le véhicule du livreur : moto/tricycle → `MOTORCYCLE`, vélo → `BICYCLE`, voiture/taxi/camion → `CAR`.

**Modules** : orchestration et demandes dans gofp ; prix du kilomètre par `FreelancerPriceQuoteService` (billing-pricing) ; port `IRoadRouteEstimator` dans `tnt-geo-core`, implémenté par `MaasRoadRouteEstimator` dans `tnt-link-back-core` (MAAS, jeton de l'utilisateur) ; réglages dans `tnt-auth-core` (`DestinationChangeRules`, `IParcelRulesPolicy`) et `tnt-administration-core` (`GET|PUT /api/v1/admin/destination-change-rules`, migration 013) ; redirection dans `tnt-delivery-core`.

**Non vérifié** : MAAS réel (la route est simulée dans les tests) ; le trafic réel (MAAS « trafic vide sans flotte » : l'état de la route n'est que le rapport de durées) ; un vrai Kernel ; la grille d'un livreur sans politique propre retombe sur la grille de la plateforme.

## 8. Ce que chaque plateforme voit

Go : formulaire d'envoi (modes, recherche de compte, message cadeau, date de révélation), écran « Colis à recevoir » (déjà fait, à enrichir), détail avec le code selon le mode, changement de destinataire avec confirmation du supplément. POINT : le guichet voit le mode et le statut de contact, jamais un code qu'il ne détient pas. Market : formulaire d'envoi identique si Market crée des besoins. Entry : vue d'administration des changements de destinataire et des supplémentaires.

## 9. Ce qui reste hors périmètre

- Appel masqué (téléphonie) : n'existe pas ; remplacé par la messagerie du colis et l'appel par l'expéditeur.
- SMS entrant : n'existe pas au Cameroun ; le destinataire ne répond pas par SMS.
- Livraisons nées d'une annonce directe (mode freelancer) : gardent leurs champs de contact, sans modes (limite déjà documentée `PARCEL_WITHOUT_NEED`).

## Complément du 2026-12-25 (D-348, D-349)

- **Surprise discrète** : jusqu'à l'envoi du message de révélation (`recipientInformedAt` renseigné), le destinataire n'est prévenu ni de l'arrivée du colis au point relais, ni du changement de lieu, ni des rappels ; l'expéditeur l'est. Après la révélation il l'est comme les autres modes.
- **Plafond** : 30 devis de changement (destinataire ou lieu) et 30 renvois de code de livraison par minute et par utilisateur, au-delà 429 `RATE_LIMITED` ; chaque devis de lieu crée une adresse.
