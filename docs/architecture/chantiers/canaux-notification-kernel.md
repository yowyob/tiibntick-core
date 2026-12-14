# Canaux de notification du Kernel — étude et règles d'usage (2026-12-14)

Directive du mainteneur (2026-12-14) : « utiliser efficacement tous les canaux de notification du Kernel », puis
« ajouter aussi PUSH intelligemment », « étudie aussi bien les canaux WEBSOCKET et SMS pour partout où pertinent »,
« et même WHATSAPP ». Ce document fait foi pour le choix des canaux ; le code est `tnt-notify-core`
(`INotifyUserUseCase`, `ChannelPlan`, `UserNotifier`).

## 1. Les six canaux (spec OpenAPI du Kernel)

| Canal | Ce que c'est | Adresse requise | Conservé | Coût / contrainte |
|---|---|---|---|---|
| `IN_APP` | boîte persistante, lu / non lu (la cloche) | non (`recipientUserId`) | oui | nul ; écrit avec le compte de service (D-157) |
| `WEBSOCKET` | temps réel vers une session ouverte | non | **non** (perdu si personne n'écoute) | nul |
| `PUSH` | notification mobile (Firebase) | non (appareils déduits du compte) | non | nul ; visible écran verrouillé |
| `EMAIL` | courriel (SMTP) | **oui** (`recipientAddress`) | historique Kernel | nul ; lu plus tard |
| `SMS` | SMS (Twilio) | **oui** (téléphone) | historique Kernel | **payant**, fonctionne sans internet |
| `WHATSAPP` | WhatsApp (Meta) | **oui** (téléphone) | historique Kernel | quasi gratuit ; exige un compte WhatsApp et un gabarit approuvé |

Le Kernel applique les préférences de la personne par canal (`/api/notifications/preferences`) : un canal coupé par
elle n'est pas servi. Le Core ne contourne jamais cela.

Contrainte structurante prouvée sur kernel-core-dev : **le Kernel ne donne l'adresse de personne d'autre que
l'appelant** (courriel et téléphone). Le Core ne joint donc par courriel / SMS / WhatsApp que (a) l'appelant, (b) une
personne dont il détient le téléphone (miroir Go `GofpUser.phone`), (c) une adresse donnée dans la requête (le
destinataire d'un colis).

## 2. Règles d'usage par canal

- **IN_APP** — tout ce qui doit rester consultable : états, candidatures, codes, paiements. C'est ce que montre la
  cloche. Jusqu'ici la plupart des notifications n'allaient que sur `WEBSOCKET` + `PUSH` et n'apparaissaient donc jamais
  dans la cloche.
- **WEBSOCKET** — le canal du *vivant* : message de chat, offre qui arrive, changement d'état pendant que l'écran est
  ouvert. Il n'est jamais seul pour une information à conserver (il se perd). Pour un message de chat il est le canal
  principal (genre `LIVE`) : pas de ligne dans la boîte à chaque message.
- **PUSH** — ce qui demande une action quand la personne n'est pas dans l'app. *Intelligent* : (1) sauté pour
  `LIVE`, `INFO` et `IMPORTANT` quand la présence temps réel montre la personne active depuis moins de 2 minutes (elle le
  voit déjà) ; (2) priorité `HIGH` sauf `INFO` ; (3) toujours envoyé pour `CRITICAL` et `SECRET` ; (4) pour un secret le
  texte du push est **neutre** (`notify.gofp.handover.codes_ready`, jamais les codes) car il s'affiche écran verrouillé ;
  (5) présence illisible = on envoie.
- **EMAIL** — la trace : codes, paiement, litige. Adressé au `recoveryEmail` du compte (D-… du 2026-12-12), jamais à
  l'alias `@yowyob.com` ni à l'adresse fictive `@gofp.provisioned`.
- **SMS** — le canal de la joignabilité : pas d'internet, pas d'app, pas de compte. Il sert (a) de **repli de WhatsApp**
  pour les messages `CRITICAL` (SMS seulement si WhatsApp n'est pas passé : on ne paie pas deux fois) et (b) pour les
  **secrets**, en plus de WhatsApp (un code doit arriver). Cas décisif : le **destinataire du colis n'a pas de compte** ;
  son numéro est dans l'annonce, et c'est lui qui doit donner le code de livraison au livreur : il le reçoit par WhatsApp
  et SMS (code de livraison seul, jamais le code de retrait).
- **WHATSAPP** — préféré au SMS quand le numéro est joignable : plus riche, moins cher. Même règle d'adresse que le SMS.

## 3. Genres de messages et canaux (`INotifyUserUseCase.Kind`)

| Genre | Quand | Canaux par défaut |
|---|---|---|
| `LIVE` | chat, offre en direct, présence | WEBSOCKET, PUSH si absent |
| `INFO` | état à lire plus tard | IN_APP, WEBSOCKET |
| `IMPORTANT` | action attendue (candidature, livreur choisi, arrivée au relais) | IN_APP, WEBSOCKET, PUSH (si absent) |
| `CRITICAL` | argent, incident, retard, échec, annulation, pause | IN_APP, WEBSOCKET, PUSH, EMAIL, WHATSAPP, SMS en repli |
| `SECRET` | codes de remise | IN_APP, WEBSOCKET, PUSH (texte neutre), EMAIL, WHATSAPP **et** SMS |

Réglable sans code : `tnt.notify.channels.<GENRE>=IN_APP,WEBSOCKET,EMAIL` (noms de canaux du Kernel). Un canal qui exige
une adresse est écarté quand l'appelant n'en a pas.

## 4. Matrice événement → genre (état du code)

| Événement | Genre | Qui | État |
|---|---|---|---|
| Codes de remise à l'élection | `SECRET` | propriétaire de la demande (courriel + téléphone de son compte) | **fait** |
| Code de livraison seul | `SECRET` (adresse) | destinataire du colis (téléphone de l'annonce) : WhatsApp + SMS | **fait** |
| Message de chat de négociation | `LIVE` | l'autre partie | **fait** |
| Colis annulé / en pause incident / échec / en retard | `CRITICAL` | client et livreur (téléphone du miroir Go) | **fait** |
| Colis récupéré, en transit, livré, au relais | `IMPORTANT` | client | existant (ex-`sendLocalized`, désormais aussi IN_APP) |
| Candidature, livreur assigné, invitation | `IMPORTANT` | via `InAppEvents` (IN_APP déjà) | existant ; passage à `notifyUser` à faire |
| Séquestre sécurisé | `IMPORTANT` | livreur seul (le payeur vient de confirmer dans l'app) | **fait** (`IEscrowNotificationPort`, 2026-12-14) |
| Séquestre libéré | `CRITICAL` livreur, `INFO` payeur | les deux | **fait** |
| Séquestre remboursé | `CRITICAL` payeur, `IMPORTANT` livreur | les deux | **fait** |
| Séquestre gelé (incident ou litige) | `CRITICAL` | les deux | **fait** |
| Incident (types `INCIDENT_ESCALATED`, `INCIDENT_AUTO_FAILED`, `HANDOVER_CONFIRMED`, `INTERAGENCY_COOP_REQUESTED`, `INCIDENT_CREATED`) | `CRITICAL`, les autres `IMPORTANT` | acteurs ciblés | **fait** : boîte + live + push (avant : WebSocket seul, rien dans la cloche) ; la diffusion à une agence (`agency:{id}`) reste un sujet WebSocket, pas une personne |
| Litige ouvert | `CRITICAL` | défendeur (personne : livreur, opérateur) | **fait** (avant : journal seulement, personne n'était prévenu) |
| Médiateur désigné | `IMPORTANT` médiateur, `INFO` demandeur | | **fait** |
| Décision rendue | `CRITICAL` | demandeur et défendeur | **fait** |
| Indemnisation versée | `CRITICAL` demandeur, `INFO` défendeur | | **fait** |
| Litige clos | `INFO` | les deux | **fait** |
| Délai de traitement dépassé | `CRITICAL` | médiateur | **fait** |
| Bienvenue de profil | `INFO` + courriel | la personne | fait (courriel au `recoveryEmail`) |
| Alerte TNT_ADMIN attribué / révoqué | `CRITICAL` | bénéficiaire et propriétaire | **fait** : un seul message critique par personne (boîte, live, push, courriel si l'adresse est connue). **WhatsApp/SMS impossibles** : le Kernel ne donne le téléphone de personne d'autre que l'appelant |
| Nouvelle course près du livreur (matching) | `IMPORTANT` | livreurs éligibles | **fait** : boîte + live + push si absent ; **plus de courriel** (un courriel par livreur éligible et par annonce était un envoi de masse) ; l'événement Kafka du flux temps réel reste |
| Demande d'évaluation | `IMPORTANT` | client / livreur | **fait** (courriel supprimé : simple relance) |

## 5. Limites connues

- Gabarits : WhatsApp (Meta) n'envoie hors fenêtre de 24 h que des gabarits approuvés ; le Kernel porte ce choix
  (`templateCode`). Les textes `notify.gofp.handover.*` doivent être enregistrés comme gabarits WhatsApp côté Kernel.
- Un message WhatsApp *accepté* peut échouer plus tard : le repli SMS ne se déclenche que sur un refus immédiat.
  Le suivi du statut final est dans l'historique des envois du Kernel (`/api/notifications/deliveries`).
- Le téléphone d'un tiers vient du miroir Go ; sans lui, seuls IN_APP / WEBSOCKET / PUSH servent.
- Le Kernel n'expose pas de statut « la personne a WhatsApp » : le repli SMS est la seule détection.

## 6. Sobriété : ce qui évite de gaspiller des appels et de l'argent (2026-12-14)

- **Dédoublonnage** : le même message au même destinataire n'est envoyé qu'une fois pendant `tnt.notify.dedupe-seconds`
  (30 s par défaut, 0 = désactivé) : redélivrance Kafka, deux événements pour un même fait. Mémoire bornée, par instance.
- **Pas de courriel de masse** : le matching et les demandes d'évaluation n'envoient plus de courriel.
- **Payant en dernier** : SMS seulement en repli de WhatsApp pour le critique (les deux seulement pour un secret) ; WhatsApp
  et SMS uniquement pour `CRITICAL` et `SECRET`, et seulement quand un téléphone est connu.
- **Push intelligent** : sauté tant que la personne est active (hors critique et secret).
- **On ne se notifie pas soi-même** : le payeur qui vient de confirmer le paiement ne reçoit rien ; l'auteur d'une action n'est
  pas écho.
- **Pas de recherche vaine** : un défendeur qui est une organisation, un réseau ou la plateforme n'est pas notifié comme une personne.
- **Réduction des appels Kernel** : les messages sans adresse n'appellent ni courriel, ni WhatsApp, ni SMS ; une personne dont
  le téléphone est inconnu reste sur boîte + live + push.
