# Lot V4-C — livraison, relais et colis (vague 4)

Décisions : D-371 (preuve de livraison), D-374 (horaires des relais, plafond de notifications), D-379 (relais plein),
D-368 (valeur déclarée). Non fait ici : D-380 (boîte d'envoi transactionnelle), D-376 (journal des lectures sensibles,
autre lot).

## 1. Réglages de l'administrateur (D-371, D-374, D-368)

Colonnes ajoutées à `administration.tnt_platform_options` (changeset `admin-v4c-001-delivery-ops-rules`) :

| Réglage | Colonne | Défaut |
|---|---|---|
| Preuve de livraison obligatoire | `proof_required` | `false` |
| Livreurs notifiés par offre | `matching_max_notified` | 10 (1 à 200) |
| Plafond d'indemnité | `compensation_cap` | 50 000 |
| Seuil de valeur déclarée exigeant une identité vérifiée | `declared_value_identity_threshold` | 100 000 |
| Devise des deux montants | `delivery_ops_currency` | `XAF` |

Routes : `GET` et `PUT /api/v1/admin/delivery-ops-rules` (motif obligatoire 3 à 500 caractères, journal d'administration
`PLATFORM_DELIVERY_OPS_RULES_CHANGED`). Permission réutilisée : `platform-options:parcel-rules-manage` (aucun rôle, administrateur
de la plateforme seulement). Aucune nouvelle permission.

## 2. Preuve de livraison (D-371)

- Table `tnt_delivery_proofs` (module delivery-core, changeset `v4c-001-delivery-proofs`) : une ligne par livraison, la
  première clôture gagne. Photo et signature (URL, identifiant du fichier, empreinte), position GPS du livreur à la remise,
  auteur, source (`CORE` pour l'API du Core et Agency, `GO` pour Go / Freelancer / Point relais, `RELAY_CODE` pour un retrait
  au comptoir certifié par le code), instant, état gelé.
- Alimentée par `DeliveryLifecycleService.completeDelivery` : toute clôture, quel que soit le produit. Agency passe par
  `POST …/deliveries/{id}/complete` (paramètres facultatifs `photoFileId`, `signatureUrl`, `signatureFileId`). Go transmet
  photo, signature et position (`latitude`, `longitude` ajoutés à la mise à jour de statut Go) par `DeliveryLifecyclePortAdapter`.
- Lecture : `GET /api/v1/tenants/{tenantId}/deliveries/{deliveryId}/proof` — expéditeur, livreur, destinataire (via
  `DeliveryRecipientPort`, implémenté par Go : `recipientUserId` du besoin), personnel litiges/support
  (`dispute:resolve`, `dispute:read`, `dispute-admin:read`, `delivery-admin:read`, `delivery-admin:manage`). 403 sinon, 404 sans preuve.
  Côté Go, la liste des preuves `GofpDeliveryProofController` s'ouvre au destinataire et au personnel.
- Gel : l'ouverture d'un litige gèle les preuves du colis ; la décision les libère. Un fichier d'une preuve gelée n'est
  pas purgé (`IMediaRetentionHold` implémenté par delivery-core, lu par `MediaFileCleanupScheduler`) ; la purge des preuves
  (7 ans, D-359, `tnt.delivery.proof.retention-days`) ne touche jamais une preuve gelée.
- Interrupteur « preuve obligatoire » : refus 422 `PROOF_REQUIRED` d'une clôture sans photo ni signature, avant tout changement.
  Un retrait au comptoir certifié par le code du destinataire (`source = RELAY_CODE`) n'est jamais refusé.

## 3. Plafond de notifications (D-374)

`MatchingUseCase.publishAndNotify` ne notifie que les `matchingMaxNotified` livreurs au meilleur score TOPSIS (10 par
défaut, valeur illisible = 10). Le classement complet reste publié.

## 4. Horaires, fermetures et jours fériés des relais (D-374)

Module geo-core, tables `tnt_relay_schedule` (fuseau horaire), `tnt_relay_opening_hours` (minutes après minuit local),
`tnt_relay_closures` (jours entiers ; `relay_id` nul = jour férié de la plateforme) et `tnt_relay_overrides` (journal des
dérogations). Le relais est identifié par un simple UUID (id du hub côté Agency, `coreRelayPointId` côté Go).

- Un relais sans horaires déclarés est toujours ouvert, hors ses propres fermetures. Un jour férié de la plateforme ne ferme que
  les relais qui ont déclaré des horaires.
- Appliqué au dépôt et au retrait : Agency (`HubParcelService.deposit` / `withdraw`), Go (`RelayDepositService.reserveDeposit` et
  `markAsRetrieved`). Fermé : 409 `RELAY_CLOSED` avec `nextOpening`, `closedBecause` (`OUTSIDE_HOURS`, `CLOSURE`, `HOLIDAY`).
- Dérogation du personnel au comptoir : champ `overrideReason` (3 à 500 caractères) du corps du dépôt/retrait Agency et du
  retrait Go ; journalisé avec l'auteur dans `tnt_relay_overrides`. Pas de dérogation côté dépôt Go : le dépôt est fait par le
  livreur, avec le code du comptoir.
- Gestion : administrateur `GET|PUT /api/v1/geo/relays/{relayId}/schedule`, `GET|POST /api/v1/geo/relay-closures`,
  `DELETE /api/v1/geo/relay-closures/{id}` (permission existante `relay:approve`) ; opérateur d'un point relais Go
  `GET|PUT /api/v1/gofp/relay-point-profiles/mine/schedule`, `POST|DELETE …/mine/closures` (`relay-point:manage`).
  Les anciens `…/mine/opening-hours` restent descriptifs : ils ne sont pas appliqués (pas de fuseau horaire).

## 5. Relais plein (D-379)

- Agency : `HubParcelService.deposit` prend la place par `reserveOccupancy` (une instruction conditionnelle : jamais
  au-delà de la capacité déclarée, même à deux dépôts simultanés). Plein : 409 `RELAY_FULL`, `capacity`, `nearby` (jusqu'à 5
  relais du même locataire à moins de 15 km avec de la place). Le personnel force avec `overrideReason`, journalisé ; le compteur
  reste alors à la capacité. Alerte à 90 % et à 100 % : événement `RelayHubCapacityAlert` sur `tnt.agency.events`.
  Une capacité nulle = pas de limite.
- Go : le hub de geo-core refusait déjà un dépôt plein (D-189) ; le refus devient 409 `RELAY_FULL` avec `nearby` (points relais
  Go approuvés à moins de 15 km avec de la place). Pas de forçage côté Go ; l'alerte « relais plein » du lot C-59 existe déjà.

## 6. Valeur déclarée (D-368)

- Champ facultatif `declaredValue` du colis (`tnt_parcels.declared_value`, changeset `v4c-002-parcel-declared-value`) : annonce
  (`CreateAnnouncementRequest`), livraison directe (`CreateDirectDeliveryRequest`), besoin Go (`packet.declaredValue`), événements
  du colis. Pas d'annonce directe Go avec valeur (`PublishAnnouncementPortCommand` inchangé).
- Indemnité : `CompensationService.payDisputeCompensation` refuse (409 `COMPENSATION_ABOVE_CEILING`) un montant supérieur à
  min(valeur déclarée, plafond) ; le litige reste en attente. Contrôle ignoré si la devise de l'indemnité n'est pas celle des
  règles.
- Identité : au-dessus du seuil, 403 `IDENTITY_REQUIRED` avec `scope = DECLARED_VALUE` (`IIdentityRequirementPolicy`, D-262 ;
  non pilotée par un interrupteur : le seuil décide).

## 7. Limites connues

- Forçage d'un dépôt Go sur relais plein : non fait (dérive du compteur à la libération).
- Alerte à 90 % : Agency seulement.
- Les horaires Go existants (`opening_hours`) ne sont pas migrés vers les nouvelles tables ; chaque relais doit déclarer son
  fuseau et ses horaires par `…/mine/schedule`.
- Lecture de la preuve non journalisée (D-376, autre lot).
