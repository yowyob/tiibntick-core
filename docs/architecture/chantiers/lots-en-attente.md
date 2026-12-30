# Lots de travail à réaliser (en attente)

> Liste tenue à jour par le registre des décisions. Dernière mise à jour : 2026-12-24 (D-269 à D-273, D-310 à D-312).
>
> **Ordre décidé (D-271) : LA-3 `tnt_user` d'abord**, puis LA-1bis, LA-1 ; LA-2 dès que le Kernel est réglé. Rien n'est poussé. Un lot n'est retiré
> d'ici qu'une fois construit **et** éprouvé par des tests exécutés.

## En attente de démarrage

### LA-1 · Envoi d'un code de dépôt ou de retrait d'un acteur à l'autre, dans la plateforme (Go et POINT) — D-266, D-270, D-271
**Construit côté Core le 2026-12-24, testé, non poussé. Reste : écrans Go et POINT (agents lancés, voir D-274).**
- **Chat commun** (`tnt-chat-core`) : nouveau type de message `CODE` (migration `002-allow-code-messages.sql`). Son contenu est un jeton
  scellé (AES-GCM, clé du `HandoverCodeCipher`) ; toute vue, liste, fil, boîte, événement temps réel et aperçu de notification
  affiche `[code]` ; il n'est **jamais** envoyé au service de chat externe ; il ne s'édite pas ; seul un participant de la
  conversation lit le jeton (`ChatUseCase.sealedCode`).
- **Contexte `PARCEL`** (Go, `ParcelParticipationPolicy`) : identifiant = id de la livraison ; **un fil par paire** de parties (propriétaire,
  livreur, destinataire avec compte — retrouvé par l'e-mail saisi —, guichet = point relais avec son équipe) pour qu'un code adressé au
  livreur ne soit jamais lisible du destinataire. Interlocuteurs et id de livraison : `GET /api/v1/parcel-codes/{parcelId}/parties`.
- **Envois** (`/api/v1/parcel-codes/*`, `ParcelCodeService`) : propriétaire → livreur (code de retrait) ; propriétaire → destinataire (code de
  livraison, jamais au livreur : 403 `DELIVERY_CODE_ONLY_FOR_RECIPIENT`) ; destinataire → livreur ou **point relais de destination
  seulement** (transfert du code reçu) ; guichet → livreur (dépôt) ou livreur suivant (sortie), identité vérifiée exigée comme pour la lecture.
  Avertissement d'envoi à distance obligatoire (`remoteAcknowledged`, sinon 409), trace « Code … transmis par la plateforme » sans le
  code, code révélable tant que l'étape n'est pas faite puis `DONE` (masqué), et un code remplacé ou consommé est masqué.
- Tests : 54 (chat commun, dont 4 sur vraie base), 6 (politique), 16 (service), 4 (web) ; **flux relais de bout en bout** sur l'application
  assemblée (`RelayDepositRetrievalFullStackIT`, 6/6 avec les codes de dépôt) — qui a révélé et fait corriger 5 défauts de câblage des lots
  précédents (voir ci-dessous).
- **Vérifié de bout en bout sur l'application assemblée le 2026-12-24 (`ParcelCodeChatFullStackIT`, 3/3, D-300 à D-302)** : le propriétaire et le
  livreur échangent par `/api/v1/chat/PARCEL/{livraison}/messages?with=` ; le propriétaire envoie le code de retrait
  (`POST /api/v1/parcel-codes/{colis}/send`), le livreur le révèle (`GET …/messages/{id}`, `Cache-Control: no-store`) et l'utilise pour passer le
  colis en `PICKED_UP`, après quoi le code n'est plus révélé (`DONE`) ; le code n'apparaît **jamais en clair** dans une liste, dans la base
  ni dans la vue de modération de l'administrateur (`[code]`) ; un étranger au colis est refusé (403) partout ; l'envoi à distance sans
  avertissement donne 409 ; cinq codes faux bloquent l'étape (429 `HANDOVER_CODE_BLOCKED`, `retryAfterSeconds` et `Retry-After`) même pour
  le bon code ; le destinataire (compte retrouvé par l'e-mail du besoin, saisi en majuscules) reçoit le code de livraison, jamais le livreur
  (403 `DELIVERY_CODE_ONLY_FOR_RECIPIENT`), le transfère au guichet de destination (un autre point relais est refusé), et le guichet
  clôt le colis avec (`DELIVERED`).
- **Défaut du Core trouvé par ce flux et corrigé** : l'e-mail du destinataire était un champ transitoire que **aucune route** ne
  renseignait (le besoin de livraison ne l'acceptait pas) ; un destinataire ne pouvait donc jamais être retrouvé. Le besoin accepte
  désormais `recipientEmail` (colonne `delivery_needs.recipient_email`, changeset `la1-002`) ; il n'est pas ajouté à la réponse du besoin
  (le livreur élu lit cette réponse : l'e-mail d'un tiers n'y est pas diffusé). **À savoir pour les écrans** : sans e-mail saisi, ou sans compte pour cet e-mail,
  l'envoi du code de livraison donne 409 `RECIPIENT_HAS_NO_ACCOUNT` (« donnez-lui le code vous-même »).
- Limite : les livraisons nées d'une annonce (sans besoin de livraison) n'ont pas de messagerie de colis (409 `PARCEL_WITHOUT_NEED`).

**Défauts de câblage trouvés en lançant l'application assemblée (2026-12-24, corrigés)** : deux `UserController` de même nom de bean
(actor-core renommé `tntUserController`), trois services à deux constructeurs sans `@Autowired`, et la route `/api/v1/admin/users` prise
deux fois (le registre des personnes passe à `/api/v1/admin/persons`, la liste de sélection garde `/api/v1/admin/users`).

### LA-1bis · Codes de dépôt et de sortie au point relais, limite d'essais — D-268, D-269, D-271
**Construit côté Core le 2026-12-24, testé, non poussé. Reste : écrans Go et POINT.**
- Table `gofp_relay_step_codes` (code de dépôt ou de sortie tenu par le guichet : haché + chiffré, fermé une fois l'étape faite) et
  `gofp_handover_attempts` (compteurs d'échecs par colis et étape, jamais un code).
- `HandoverCodeVerifier` : point unique de vérification (collecte, livraison, dépôt, sortie, retrait au relais) ; 5 faux de suite = blocage
  15 min (429), alerte à 10 cumulés, réglages d'administration `/api/v1/admin/handover-code-rules`, supervision et déblocage
  `/api/v1/admin/handover-alerts`.
- Dépôt : le livreur saisit le code du guichet (`confirmationCode`) avant toute réservation ; le paiement ne suit plus sa seule déclaration.
  Reprise depuis un relais de passage : code de sortie. Retrait : le code du destinataire n'est accepté qu'au relais de destination.
- Guichet : `GET /api/relay-handovers/codes` ; interrupteur d'identité « opérations de relais » branché sur cette lecture et sur le retrait.
- Tests : 15 sur vraie base (compteurs, blocage, alerte, simultanéité, déblocage, codes du guichet), 11 du flux de statut, 4 du retrait,
  4+3+1 web. Flux complet livreur + guichet vérifié de bout en bout sur l'application assemblée (`RelayDepositRetrievalFullStackIT`, 6/6).
- **Rupture de contrat** : sans code, un dépôt ou une reprise depuis un relais est désormais refusé (400). Les clients Go et POINT sont
  à mettre à jour ; l'application mobile et son BFF aussi.

### LA-1ter · Le destinataire retrouve ses colis — D-310, D-311, D-312
**Construit côté Core le 2026-12-24, testé, non poussé. Reste : écran Go du destinataire (liste puis messagerie du colis), et l'envoi de `recipientEmail` à la création d'un besoin.**

**Défaut trouvé en construisant** : `DeliveryNeed.recipientEmail` était un champ `@Transient` que rien ne remplissait (la requête de création n'avait pas le champ, le front Go
n'envoyait l'e-mail du destinataire que pour une *annonce*). Résultat : `ParcelParties.recipientUser` ne trouvait jamais de compte destinataire, donc ni chat de colis ni
envoi du code de livraison à un destinataire (`409 RECIPIENT_HAS_NO_ACCOUNT` toujours). Corrigé : colonne `delivery_needs.recipient_email` (changeset `la1ter-001`), champ
`recipientEmail` dans `POST /api/delivery-needs` (rogné ; une valeur qui n'a pas la forme d'une adresse est ignorée, jamais une erreur). L'e-mail n'est **ni** relu par
les vues du besoin (le livreur les voit) **ni** copié dans l'annonce du Core (visible des livreurs candidats).

**Route** : `GET /api/v1/parcel-codes/incoming?page=0&size=20` (même famille que `/{parcelId}/parties`). JWT obligatoire (401 sinon), aucune permission de rôle : la
personne est celle du jeton (`sub`). Réponse `200`, `Cache-Control: no-store`, **jamais** de code, de téléphone ni d'e-mail :
```json
{ "items": [ { "deliveryId": "uuid", "needId": "uuid", "state": "AT_RELAY", "title": "Livres", "trackingCode": "TNT-…",
               "arrival": { "type": "RELAY_POINT|ADDRESS", "relayPointId": "uuid|null", "label": "Chez Awa | Carrefour X, Bastos, Yaoundé" },
               "expectedAt": "2026-12-30T10:00:00Z", "ownerName": "Awa Mballa", "deliveryCode": "TO_EXPECT|USED|NOT_NEEDED" } ],
  "page": 0, "size": 20, "hasMore": false }
```
- `state` ∈ `PREPARING` (créé/assigné) · `ON_THE_WAY` (pris en charge, en route, dernière étape, tentative ratée, relève) · `AT_RELAY` · `DELIVERED` · `ON_HOLD` (incident) · `FAILED` · `CANCELLED`.
- `deliveryCode` : `TO_EXPECT` (le destinataire doit attendre/recevoir son code), `USED` (colis remis), `NOT_NEEDED` (échec ou annulation). Jamais le code : il se lit où il se lisait
  (chat de colis : `GET /api/v1/parcel-codes/messages/{id}`).
- `expectedAt` : fin de la fenêtre de remise convenue (sinon son début), `null` si non convenue. `ownerName` : nom du compte de l'expéditeur (sinon le nom saisi dans le besoin), `null` si inconnu.
- Tri : plus récent d'abord. `size` borné à 1–50 (20 par défaut, hors bornes ramené), `page` ≥ 0 (plafonnée à 10 000) ; `hasMore` dit si une page suit.
- Un compte sans colis (ou sans profil Go, ou sans e-mail) reçoit `200` avec `items: []`, jamais 404.
- Espace : chaque livraison est relue dans le Core **dans l'espace du jeton** ; une livraison que le Core ne connaît pas dans cet espace n'est jamais listée. Les tables Go n'ont pas de
  colonne d'espace : la page SQL est cherchée avant ce filtre, une page peut donc compter moins de `size` lignes sans être la dernière (suivre `hasMore`).
- Seules les livraisons nées d'un **besoin** (mode Go) sont listées : une annonce sans besoin n'a pas de messagerie de colis (409 `PARCEL_WITHOUT_NEED`) et le besoin doit déjà avoir une livraison (un livreur élu).
- **Ouvrir la messagerie** : `deliveryId` est l'identifiant du contexte `PARCEL` du chat commun ; `GET /api/v1/parcel-codes/{deliveryId}/parties` donne les interlocuteurs (`key` = `with`) et `myRoles` (`RECIPIENT`).
- Correspondance d'e-mail : le compte du destinataire est celui dont l'e-mail Go (`gofp_users.email`) est égal, sans casse ni espaces, à l'e-mail saisi (index d'expression, changeset `la1ter-001`). Limite connue : l'e-mail du compte
  n'est pas prouvé par cette route ; il l'est à l'inscription (Kernel). Quelqu'un qui s'inscrirait avec l'adresse d'autrui sans la confirmer verrait ses colis : à surveiller avec l'identité vérifiée (LA-3).
- Tests : 26 (service, dont aucun-secret, espace étranger, pagination, casse), 4 (web), 2 (parties), 2 (e-mail du besoin), 5 sur vraie base (SQL, index, migration rejouée).
- Reste : écran Go (liste → messagerie), envoi de `recipientEmail` par le formulaire d'envoi en mode Go, notification « un colis vous est destiné » (Kernel, LA-2) et, si D-312 le décide, lecture de son propre code par le destinataire.

**Règle D-269 « le code de livraison est réservé au destinataire final » — état exact, question OUVERTE (rien changé)** — voir D-312.
Ce que le Core fait aujourd'hui du code de livraison :
1. `GET /api/delivery-needs/{id}/handover-codes` (`HandoverCodeService.forOwner`) renvoie au **propriétaire** les deux codes (retrait + livraison), tant que chacun est utile.
2. À l'élection du livreur, `HandoverCodeNotifier.announce` envoie au propriétaire une notification secrète (`notify.gofp.handover.codes`) qui contient les deux codes ; le code de livraison part aussi seul
   au téléphone du destinataire (`notify.gofp.handover.recipient_code`) quand le besoin donne ce numéro.
3. `ParcelCodeService` : le propriétaire peut *envoyer* le code de livraison au destinataire-compte par le chat (le serveur lit le code, le propriétaire ne le lit pas par ce chemin) ; jamais au livreur (403).
4. Réponse d'assignation d'une annonce : le code de livraison n'y figure qu'en mode aperçu (dev), jamais en production.
Donc la règle est tenue pour le **livreur** (jamais de lecture, jamais d'envoi) et pour les **relais traversés** (code de dépôt/sortie), mais le **propriétaire lit le code de livraison**, même quand le destinataire est une autre personne avec un compte.
- **Option A — garder** : le propriétaire garde la lecture (utile s'il remet le colis à quelqu'un sans compte ni téléphone, ou s'il est lui-même le destinataire). Aucun développement. Le code reste connu de deux personnes.
- **Option B — masquer au propriétaire quand un destinataire avec compte existe (et n'est pas le propriétaire)** : `handover-codes` renvoie `deliveryCode: null` + un drapeau (`deliveryCodeHeldByRecipient`), la notification d'élection n'inclut plus le code, et le propriétaire garde l'envoi par le chat (le serveur lit pour lui).
  Conséquence obligatoire : le destinataire doit pouvoir lire **son** code lui-même (nouvelle route de lecture réservée au destinataire, ou envoi automatique dans son fil de colis à l'élection), sinon il ne le reçoit jamais. Avant D-310 c'était sans effet (aucun
  destinataire n'était jamais reconnu) ; depuis, c'est faisable. Reste sans compte → comportement actuel inchangé.
- Défaut de l'agent en attendant : option A (comportement actuel), non modifiée.

### LA-2 · Notifications : vérification, câblage, système d'envoi automatique — D-264, D-265
Plan : `notifications-automatiques-plan.md` (inclut PUSH et IN_APP, D-273 ; premier lot = tout le système ; sobriété par défaut décidée). **Bloqué côté Kernel** (sonde du 2026-12-24, section 7 de
`canaux-notification-kernel.md`) : l'organisation par défaut doit être abonnée au service NOTIFICATION et autoriser
l'application ; permissions du compte de service. À relancer après réponse de Savio. Mainteneur : numéro de test SMS.

**Moteur d'envoi construit le 2026-12-24 (tout dans `tnt-notify-core`, testé, non poussé)** : migration `004-notify-engine.sql` (réglages, règles par
événement, boîte d'envoi durable) ; `NotificationEngine` (point d'entrée `@Primary` de `INotifyUserUseCase` : interrupteur global et règle, dédoublonnage par
empreinte, plages calmes / plafond / regroupement via `SendPolicy`, ligne durable puis envoi, nouvel essai à délai croissant puis abandon, secret jamais stocké,
programmation `IScheduleNotificationUseCase`) ; `OutboxProcessor` (un passage toutes les 10 s : reprises, messages retenus, programmés, résumé `notify.digest`
des rafales, suivi des critiques dans le journal du Kernel avec repli SMS unique, alarme d'échecs) ; supervision `/api/v1/admin/notification-engine` (permissions
`platform-options:notify-manage` et `notify:supervise`) ; textes `notify.digest` fr/en. Tests : `SendPolicyTest` (7), `NotificationEngineTest` (13), `NotifySupervisionServiceTest`
(4), IT Postgres des deux adaptateurs (10, dont réclamation concurrente `SKIP LOCKED`). Non vérifié : envoi réel par le Kernel (bloqué), écran d'administration.

**Matrice des notifications fermée le 2026-12-24 (branche `wt/notifications-matrix`, testé, non poussé, D-280 à D-287)** : candidature, course proposée, livreur assigné,
invitation, relais, colis récupéré/remis (`InAppEvents` → `notifyUser`), Market (8 événements), retrait d'argent, bienvenue en deux messages (Q6 : générique à la première venue,
puis un message par profil), sanctions / levées / fin de suspension, identité décidée ; migration `i18n-016` (37 clés fr + en) et `notify-005` (règle `notify.profile.created.*`) ;
clés `notify.link.*` ajoutées aux packs de repli. Preuves : tests traversant le vrai moteur (notify-core, Go, Market, bootstrap), `LiquibaseMasterChangelogIntegrationTest`.
**Reste de LA-2** : `FreelancerOrgKafkaEventConsumer` et la diffusion d'administration passent maintenant par le moteur (2026-12-25, D-334) ; reste le courriel d'accès d'agence (gouvernance Agency, non modifiable ici), fin de recharge / virement reçu (Kernel),
préavis d'obligation d'identité, PUSH (route d'enregistrement d'appareil absente de la spec Kernel : question à Savio), envoi réel (Kernel bloqué), numéro de test SMS/WhatsApp du mainteneur.

### LA-3 · Registre des personnes `tnt_user` (sanctions, identité vérifiée, interrupteurs d'administration) — D-257 à D-263
**En cours (2026-12-24)** : **L2a, L1, L3, L4 et L5 (événements et consommateurs) faits, testés, non poussés.**
- L2a (`2431ed35`) : table `tnt_actor.tnt_user` + historique, filtre `AccountGateWebFilter` (mode `OBSERVE` par défaut), `GET /api/v1/users/me`.
- L1 (`de3dee75`) : `userId()` est l'identité canonique partout, `actorId()` devient `kernelActorId()` (règle ArchUnit `IdentityArchitectureTest`).
- L3 (`eca9fb0d`) : sanctions, levée, messages au support (route jamais bloquée), routes d'administration `/api/v1/admin/persons`.
- L4 : identité vérifiée portée par la personne (miroir du KYC par profil, jamais retirée par le refus d'un profil), trois interrupteurs
  `/api/v1/admin/identity-rules` (aperçu du nombre de personnes touchées, activation immédiate ou datée, journal), garde `IDENTITY_REQUIRED`
  (403) branchée sur : accepter une invitation, répondre à une annonce (livraison), retrait du portefeuille (+ défi de retrait).
- L5 : événements `tnt.user.standing.changed` et `tnt.user.identity.changed` (outbox), journal d'administration des sanctions.
- Front Go : bannière de compte (restreint, suspendu, banni, motif, fin), fenêtre « écrire au support », invitation à vérifier l'identité,
  carte de vérification d'identité (dépôt privé puis soumission KYC), dernier statut daté gardé hors ligne.

**Consommateurs des événements `tnt.user.*` (construits le 2026-12-24, testés, non poussés ; D-290 à D-293)** :
- **notify** (`UserAccountEventConsumer`) : sanction (`CRITICAL` ban/suspension, `IMPORTANT` restriction), levée (`IMPORTANT`), identité vérifiée (`INFO`) ou refusée (`IMPORTANT`), à la personne seule, dans sa langue (fr/en, `i18n-017`), via le moteur d'envoi ; un événement rejoué n'envoie rien de plus (`notify_consumed_events`). Limite : ni courriel ni téléphone connus du consommateur, donc boîte + live + push.
- **temps réel** (`UserAccountEventConsumer`) : document `{type: ACCOUNT_STANDING|ACCOUNT_IDENTITY, state, previousState, reason, until, occurredAt}` sur le flux personnel `GET /api/v1/realtime/sse/notifications` (événement `notification`) ; pour les bandeaux sans rechargement.
- **Link** (`AccountStandingKafkaConsumer`) : une personne suspendue ou bannie quitte la carte, les recherches et les vues de membres (drapeau `hidden_by_standing`, migration `016`) ; remise à la levée ; la modération par administrateur n'est pas touchée.
- **Link : proposé en D-292, fait le 2026-12-25 (D-313 Q4 « Tout appliquer », D-320 à D-325, branche `wt/link-proposals`, testé, non poussé)** : une personne suspendue ou bannie est inscrite dans `tnt_link.person_standing_hold` (migration `017`) tant que la sanction dure. Toute lecture saute ce qu'elle possède : annonces du tableau (proches, prise, offres, enchères), alertes (carte, confirmation), covoiturage de colis (rien proposé à elle, elle n'est proposée à personne) et classements (général et par zone ou défi). Rien n'est supprimé ; la levée supprime la ligne et tout revient. Événements de retrait et de remise sur les tuiles geohash (`NODE_REMOVED`, `NODE_RESTORED`, `ALERT_REMOVED`, `ALERT_RESTORED`, relayés par le flux en direct sous les noms `removed` et `restored`, jamais au propriétaire), gérés par le front Link (retrait sans rechargement, fiche fermée, relecture de la zone à la remise). **Constat sur « annonces et covoiturage hors des suggestions et classements »** : dans le code, Link a son propre tableau d'annonces (D-245) et son propre covoiturage de colis (D-246) ; les « suggestions » sont les suggestions de covoiturage (`PoolingSuggestion`), les « classements » le classement général, par zone et par défi (aucun ne contient d'annonces) ; rien à retirer, la règle s'applique donc à la personne sanctionnée. **Limites** : (a) l'identifiant porté par l'événement est celui de la personne ; les nœuds projetés par identifiant de profil, et les livreurs de covoiturage identifiés par le profil de la livraison, ne sont atteints qu'une fois l'identité unifiée (étude `tnt_user`) ; (b) l'annonce du module livraison qui se trouve derrière une entrée de transport n'est pas touchée (elle vit côté Go) ; (c) un covoiturage déjà en cours avec une personne sanctionnée n'est pas annulé (il expire seul) ; (d) les événements de tuile sont au mieux (journalisés, sans reprise) : les lectures, elles, sont toujours correctes.
- **Filtre `AccountGateWebFilter`** : toujours `OBSERVE` ; le mode ne se règle qu'au redémarrage (`tnt.user.gate.mode`), **aucun interrupteur d'administration** — inscrit dans la spécification d'administration (D-293).

**Reste de LA-3** : garde `RELAY_OPS` (à brancher avec LA-1bis), message de bienvenue en deux messages (Q6, dépend de LA-2), passage du
filtre en `ENFORCE` (décision de mise en service), front POINT, Market,
Entry et Link (écrans). Non vérifié en réel : `oid`/`aid` avec un vrai jeton d'organisation, ordre du filtre dans l'application complète.

**Reste de LA-3** : garde `RELAY_OPS` (à brancher avec LA-1bis), passage du
filtre en `ENFORCE` (décision de mise en service), consommateurs des événements `tnt.user.*` (Link, notify, temps réel), front POINT, Market,
Entry et Link. Non vérifié en réel : `oid`/`aid` avec un vrai jeton d'organisation, ordre du filtre dans l'application complète.
Étude : `tnt-user-architecture-cible.md`. Réglé en D-272 : CGU « 2026-12 », identifiant d'acteur géré côté TiiBnTick, pas d'audit SQL.

## Restes connus d'anciens chantiers
- Link hors ligne (annonces, colis suivi, balise), paquets cartographiques MAAS hors ligne, identifiants de plateforme
  propres à Link dans `.env.local`, parcours (lot T) pour Go/POINT/Market, messages serveur du BFF en français.
- Link contre un Core en ligne réel et vues Kernel avec un jeton en contexte d'organisation : non vérifiés.
- Rien n'est poussé ; le mainteneur n'a pas encore répondu à « pousser les branches et ouvrir les PR ? ».

### Reprises de revue (2026-12-24)
- `PATCH /api/relay-deposits/{id}/retrieve` accepte désormais le code de retrait dans le **corps** (`{"otpCode":"…"}`) ; le paramètre d'URL `?otpCode=` reste accepté (déprécié : il finit dans les journaux d'accès et les proxys). Les applications (POINT, mobile/BFF) passent au corps ; le corps l'emporte.
- Ouverts (non faits, à décider) : **livreur suivant introuvable** pour envoyer un code de sortie (traité le 2026-12-25, D-344 : `GET /api/v1/parcel-codes/couriers/search`) ; **trace SYSTEM en français en dur** (traité le 2026-12-25, D-331 : champs `systemCode`/`systemParams`, le texte reste rempli) ; **code à 6 chiffres tapé dans un message texte** (traité le 2026-12-25, D-343 : masqué, `warning: CONTENT_MASKED`) ; format de `IDENTITY_REQUIRED` (traité le 2026-12-25, D-332 : `scope` et `code` à la racine dans tous les modules, et toujours sous `properties`) ; session Kernel d'un compte banni non révoquée après refus de connexion (à confirmer avec le Kernel).

### Changement de lieu après la collecte (D-342, 2026-12-25)
**Construit côté Core, testé, non poussé.** Demande de l'expéditeur, accord du livreur élu, frais dynamique (kilomètres en plus par MAAS × grille du livreur × état de la route), règles réglables par l'administrateur, expiration sans réponse, historique, notifications dans cinq langues. Détail : `destinataire-scenarios.md` §7bis. **Reste : écrans** (Go : devis, demande, annulation, historique ; Go livreur : boîte des demandes, accepter/refuser ; Entry : règles `destination-change-rules`, suppléments), et adoption du contrat par le mobile/BFF. **Non vérifié** : MAAS réel, trafic réel.
