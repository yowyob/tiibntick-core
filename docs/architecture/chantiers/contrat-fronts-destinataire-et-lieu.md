# Contrat Core → plateformes : destinataire, échecs, changement de lieu (état au 2026-12-25)

Document de passation pour les écrans. Source de vérité : le code du Core (contrôleurs cités) et les documents liés. Rien n'est poussé ; les routes ci-dessous existent dans la branche locale `feat/maj-reseau-link-covoiturage-hors-ligne` du Core. Contexte et décisions : `destinataire-scenarios.md`, `lots-en-attente.md`, `docs/decisions/registre-decisions.md` (D-312 à D-346), `docs/plateforme-administration/specifications.md`.

## Go (expéditeur, destinataire, livreur)
| Besoin | Route (contrôleur) | Notes |
|---|---|---|
| Formulaire d'envoi : 5 modes | `POST /api/delivery-needs` (`recipientMode` SELF/ACCOUNT/EXTERNAL/SURPRISE_DISCREET/SURPRISE_SILENT/NO_CONTACT, `recipientUserId`, `recipientEmail`, `recipientPhone`, `recipientFirstName/LastName`, `revealAt`, `giftMessage`, `recipientLanguage`) | codes d'erreur 400 : `RECIPIENT_MODE_UNKNOWN`, `RECIPIENT_ACCOUNT_REQUIRED`, `RECIPIENT_ACCOUNT_UNKNOWN`, `RECIPIENT_IS_SENDER`, `RECIPIENT_CONTACT_REQUIRED`, `RECIPIENT_CONTACT_INVALID`, `REVEAL_AT_IN_THE_PAST` … |
| Colis à recevoir | `GET /api/v1/parcel-codes/incoming` | liste du destinataire |
| Code de livraison | `GET /api/delivery-needs/{id}/handover-codes` | `deliveryCodeHolder` (OWNER/RECIPIENT) : ne pas afficher le code à celui qui ne le détient pas |
| Renvoyer le code | `RecipientDeliveryCodeController` (voir contrôleur) | |
| Changer le destinataire | `GET …/{needId}/recipient-change/quote`, `PATCH …/{needId}/recipient` (+ `acceptSupplement`), `GET …/{needId}/recipient-changes` | `409 SUPPLEMENT_NOT_ACCEPTED` après la collecte ; frais fixe |
| Changer le LIEU (expéditeur) | `POST /api/delivery-needs/{id}/destination-change/quote`, `POST …/destination-change`, `GET …/destination-changes`, `POST /api/v1/destination-changes/{id}/cancel` | corps : `newDeliveryAddress` (avec coordonnées) **ou** `newTargetRelayPointId`, `acceptSupplement`. Réponse devis : `phase, extraKm, roadFactor, feeAmount, feeCurrency, breakdown, answerMinutes, supplementRequired`. Erreurs : `NO_COURIER_YET`, `PLACE_REQUIRED`, `PLACE_AMBIGUOUS`, `PLACE_WITHOUT_COORDINATES` (422), `ROUTE_UNAVAILABLE` (503), `SUPPLEMENT_NOT_ACCEPTED`, `DESTINATION_CHANGE_PENDING` |
| Changer le lieu (livreur) | `GET /api/v1/destination-changes/pending`, `POST /api/v1/destination-changes/{id}/accept|refuse` | afficher lieu, supplément, délai `expiresAt` |
| Chat du colis | `/api/v1/chat/PARCEL/{deliveryId}/messages` | un code à 6 chiffres tapé est masqué ; la réponse du POST porte `warning: "CONTENT_MASKED"` : avertir « utilisez Envoyer le code » |
| Contact du dernier tronçon | route de contact livreur (voir `LastLegContact…`) | contact via la plateforme |

Notifications (cloche) : clés `notify.parcel.*`, `notify.destination.change.*` (fr, en, pidgin).

## POINT (comptoir du point relais)
- Dépôt / sortie : codes (`/api/relay-handovers/codes`, `/api/v1/parcel-codes/{id}/send` avec `kind` DEPOSIT/EXIT).
  **Effet de bord déclaré (D-351)** : `GET /api/relay-handovers/codes?relayPointId=&packetId=` **crée** le code de dépôt/sortie à la première lecture (comportement historique, conservé par défaut : aucune app existante ne casse). La réponse porte désormais `issuedNow` (booléen ajouté, rien de retiré) : `true` quand cet appel vient de créer un code. À migrer côté POINT : **`POST /api/relay-handovers/codes?relayPointId=&packetId=`** pour obtenir/créer les codes (idempotent, mêmes gardes et même réponse), puis **`GET …&issue=false`** pour les relire sans aucune écriture (un code qui n'existe pas encore vaut `null`). Le défaut du `GET` passera à `issue=false` quand POINT aura migré (annonce préalable). `/api/v1/parcel-codes/{id}/send` (POST) émet toujours le code au besoin.
- **Choisir le livreur suivant** pour le code de sortie : `GET /api/v1/parcel-codes/couriers/search?relayPointId=&q=` (3 caractères mini ou numéro complet ; renvoie `userId, displayName, photoUrl, availability` (la note n'est pas stockée côté gofp : non fournie), jamais le téléphone) → le `userId` va dans `toUserId` de `send`. Erreur 400 `SEARCH_TOO_SHORT`.
- Le comptoir voit le mode et l'état du contact du destinataire dans `GET /api/v1/gofp/relay-point-profiles/mine/expected-parcels` (`recipientMode` = le mode complet du besoin : SELF, ACCOUNT, EXTERNAL, SURPRISE_DISCREET, SURPRISE_SILENT ou NO_CONTACT ; `recipientContact` = ACCOUNT / CONTACT / NONE ; le contact lui-même n'est jamais donné). Colis gardé au relais : rappels J+1, J+4, fin de garde 7 jours (réglables).
- **Fin de garde et rappels par colis déposé (D-350)** : `GET /api/relay-deposits/relay-point/{relayPointId}/storage` (un point) et `GET /api/relay-deposits/mine/storage` (tous les points de la personne). Même garde que les routes de dépôts existantes (`relay-point:read` sur le point : propriétaire ou personnel ; 403 sinon). Les routes `/api/relay-deposits/relay-point/{id}` et `/mine` ne changent pas (même JSON qu'avant) : la vue enrichie est une **route nouvelle**, pas des champs ajoutés, pour ne rien casser chez les fronts déjà branchés. Chaque élément :
  - `deposit` : le dépôt tel que les routes existantes le renvoient ;
  - `deliveryStatus` : statut de la livraison dans le Core (`AT_RELAY_HUB`, `FAILED`…) ou `null` si introuvable ;
  - `storageEndsAt` (date de fin de garde réelle, celle du Core), `storageDays` (jours accordés), `storageState` : `RUNNING` (garde en cours), `EXPIRED` (échéance passée, le Core n'a pas encore clos la livraison) ou `NONE` (pas d'échéance : simple étape, colis déjà retiré, livraison introuvable) ; dans ce dernier cas `storageEndsAt` et `storageDays` valent `null` ;
  - `reminders` : liste ordonnée, éventuellement vide, de `{kind, scheduledAt, sent, sentAt}` avec `kind` = `EARLY_1`, `EARLY_2` (rappels précoces, réglables par l'administrateur, D-341) puis `STORAGE_EXPIRING` (rappel avant la fin de garde). Un rappel supprimé par le Core (jour à 0, ou tombant après le rappel suivant) est absent de la liste. `sent` dit si le Core l'a déjà déclenché ; `sentAt` n'est connu que pour `STORAGE_EXPIRING` (le Core ne garde pas l'heure d'envoi des rappels précoces : `null`).
  - Dates au format des autres réponses du Core. Aucun contact (ni expéditeur, ni destinataire, ni livreur) ; un dépôt dont la livraison ne peut être lue reste listé, sans données de garde (`NONE`).

## Entry (administration)
- Journal des tentatives de codes de remise (D-352) : `GET /api/v1/admin/handover-alerts/journal?deliveryId=&step=&outcome=&actorUserId=&from=&to=&limit=&offset=` (`handover:supervise`) → `[{id, occurredAt, deliveryId, tenantId, step, outcome: OK|WRONG_CODE|BLOCKED, actorUserId}]`, jamais de code.
- `GET|PUT /api/v1/admin/parcel-rules` : `recipientChangeFee`, `currency`, `firstEarlyReminderDay`, `secondEarlyReminderDay` (+ motif).
- `GET|PUT /api/v1/admin/destination-change-rules` : `referenceSpeedKmh`, `maxRoadFactor`, `minimumFee`, `consentMinutes` (+ motif).
- `GET /api/v1/admin/destination-changes?status=&limit=&offset=` : vue en lecture seule de toutes les demandes de changement de lieu.
- `GET /api/v1/admin/recipient-change-supplements`, `POST …/{id}/settle {outcome PAID|WAIVED, reason}` : contient aussi les changements de lieu.
- Interrupteur du filtre de compte (OFF/OBSERVE/ENFORCE) et règles de remise (tentatives, garde) : voir la spécification d'administration.

## Règles pour les agents
Aucun jeton/clé dans le navigateur ; ne pas lancer `next build` ; ne pas arrêter de processus qui ne sont pas les vôtres ; ports 3021/3030/3050 réservés à l'utilisateur ; tout texte d'interface en fr et en (aucune chaîne en dur) ; états chargement/erreur avec Réessayer/vide/succès ; test avec faux serveur ; rien n'est poussé.
