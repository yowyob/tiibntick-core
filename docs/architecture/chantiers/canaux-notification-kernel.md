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

## 4. Matrice événement → genre (état du code, mise à jour du 2026-12-24, lot LA-2 « matrice »)

Légende de l'état : **fait** = passe par `INotifyUserUseCase` (donc par le moteur `NotificationEngine` : règle, dédoublonnage,
sobriété, boîte d'envoi durable) **et** a une preuve exécutée ; **hors moteur** = envoie, mais en direct, sans passer par le
moteur (écart signalé, non modifié) ; **manque** = événement important qui ne prévient personne ; **bloqué** = dépend du Kernel.
Preuve « moteur » = test qui traverse le vrai `NotificationEngine` avec un faux `UserNotifier` : `NotificationMatrixThroughEngineTest`
(notify-core), `InAppEventsThroughEngineTest` (Go), `MarketNotificationAdapterTest` (Market), `WalletNotificationBridgeTest` (bootstrap).

### 4.1 Colis et livraison

| Événement | Genre | Qui | Canaux (sans adresse) | Gabarit | État / preuve |
|---|---|---|---|---|---|
| Codes de remise à l'élection | `SECRET` | propriétaire de la demande | in-app, live, push neutre + courriel/WhatsApp/SMS | `notify.gofp.handover.*` | **fait** (existant) |
| Code de livraison seul | `SECRET` (adresse) | destinataire (téléphone de l'annonce) | WhatsApp + SMS | idem | **fait** (existant) |
| Message de chat de négociation | `LIVE` | l'autre partie | live, push si absent | `tnt-chat-core` | **fait** (existant) |
| Colis annulé / en pause incident / échec / en retard | `CRITICAL` | client et livreur | tous, SMS en repli | `DeliveryEventNotifier` | **fait** (existant) |
| Colis récupéré, en transit, livré, au relais | `IMPORTANT` | client | in-app, live, push | existant | existant |
| **Candidature reçue** | `IMPORTANT` | propriétaire de la demande | in-app, live, push | `notify.gofp.inbox.candidate.applied[_price|_anon|_anon_price]` | **fait** (`InAppEventsThroughEngineTest.candidateApplied`, `…InAppNotificationsTest`) |
| **Course proposée** (invitation) | `IMPORTANT` | livreur invité | in-app, live, push | `notify.gofp.inbox.course.offered[_price]` | **fait** (`…invitation`) |
| **Livreur assigné / élu** | `IMPORTANT` | expéditeur (« a accepté ») et livreur (« tu es choisi ») | in-app, live, push | `notify.gofp.inbox.course.accepted[_anon]`, `course.selected` | **fait** (`…courierAssigned`) |
| **Invitation déclinée / expirée** | `IMPORTANT` | expéditeur | in-app, live, push | `notify.gofp.inbox.invitation.declined[_anon]`, `invitation.expired` | **fait** (`…invitation`) |
| Relais choisi : colis attendu | `IMPORTANT` | exploitant du relais | in-app, live, push | `notify.gofp.inbox.relay.incoming` | **fait** (`…relayOwner`) |
| Relais plein / relais choisi plein | `IMPORTANT` | exploitant / expéditeur | in-app, live, push | `notify.gofp.inbox.relay.full[_capacity]`, `relay.chosen_full[_anon]` | **fait** (`RelayCapacityTest`) |
| Colis déposé au relais | `INFO` expéditeur, `IMPORTANT` exploitant | les deux | in-app, live (+ push exploitant) | `parcel.at_relay[_anon]`, `relay.parcel_received` | **fait** (`…relayOwner`) |
| Colis récupéré (inbox), colis remis | `INFO` | expéditeur ; livreur et relais pour la remise | in-app, live (pas de push : `DeliveryEventNotifier` pousse déjà l'état) | `parcel.picked_up`, `parcel.handed_over` | **fait** (`…parcelStatusIsInfoOnly`) |

### 4.2 Séquestre, paiement, retraits

| Événement | Genre | Qui | État / preuve |
|---|---|---|---|
| Séquestre sécurisé | `IMPORTANT` | livreur seul | **fait** (`IEscrowNotificationPort`) |
| Séquestre libéré | `CRITICAL` livreur, `INFO` payeur | les deux | **fait** |
| Séquestre remboursé | `CRITICAL` payeur, `IMPORTANT` livreur | les deux | **fait** |
| Séquestre gelé (incident, litige) | `CRITICAL` | les deux | **fait** |
| **Retrait d'argent demandé** | `CRITICAL` | la personne, sur **son compte** (jamais au numéro mobile-money tapé ; numéro masqué `••••123`) | **fait** : `WalletNotificationBridge`, `notify.wallet.withdrawal.done` ; preuve `WalletNotificationBridgeTest` (moteur + contrôleur : dit après acceptation du Kernel, jamais sur refus, jamais bloquant) |
| Fin de recharge / virement reçu | — | — | **bloqué** : le Kernel n'expose ni événement ni identifiant du destinataire |

### 4.3 Litiges et incidents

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
| Compte banni ou suspendu (`tnt.user.standing.changed`) | `CRITICAL` | la personne sanctionnée (motif et date de fin dans le texte, dans sa langue) | **fait** (LA-3, D-290) : boîte, live, push, courriel/WhatsApp/SMS **si une adresse est connue — le consommateur n'en a aucune** (le Kernel ne donne le contact de personne d'autre que l'appelant), donc en pratique boîte + live + push (toujours poussé : `CRITICAL`) |
| Compte restreint | `IMPORTANT` | la personne | **fait** (LA-3) : boîte + live + push si absente ; retenu la nuit par la sobriété |
| Sanction levée (par l'administrateur ou à la date de fin) | `IMPORTANT` | la personne | **fait** (LA-3) : le motif de la levée est une note interne, jamais envoyé |
| Identité vérifiée | `INFO` | la personne | **fait** (LA-3) : boîte + live |
| Identité refusée | `IMPORTANT` | la personne | **fait** (LA-3) : le texte renvoie à l'application pour la raison (l'événement n'en porte pas) ; `UNDER_REVIEW` et `PENDING` ne disent rien |

| Incident (`INCIDENT_ESCALATED`, `INCIDENT_AUTO_FAILED`, `HANDOVER_CONFIRMED`, `INTERAGENCY_COOP_REQUESTED`, `INCIDENT_CREATED`) | `CRITICAL`, autres `IMPORTANT` | acteurs ciblés | **fait** (existant) ; la diffusion à une agence (`agency:{id}`) reste un sujet WebSocket |
| Litige ouvert / médiateur désigné / décision / indemnisation / clos / délai dépassé | `CRITICAL` … `INFO` (voir `DisputeNotificationAdapter`) | parties et médiateur | **fait** (existant) |

### 4.4 Matching, annonces, Market, Link

| Événement | Genre | Qui | État |
|---|---|---|---|
| Nouvelle course près du livreur | `IMPORTANT` | livreurs éligibles | **fait** (existant) |
| Demande d'évaluation | `IMPORTANT` | client / livreur | **fait** (existant) |
| **Market** : devis reçu, nouvelle demande de devis, commande confirmée, annonce approuvée / refusée | `IMPORTANT` | client ou prestataire concerné | **fait** : `MarketNotificationAdapter` sur `notifyUser` (avant : WebSocket seul, perdu si personne n'écoute) ; preuve `MarketNotificationAdapterTest` |
| **Market** : commande payée | `CRITICAL` | prestataire | **fait** (idem) |
| **Market** : commande terminée, avis publié | `INFO` | client / prestataire | **fait** (idem) |
| Link (`LinkNotifierAdapter`) | `IMPORTANT` si action attendue, `INFO` sinon | personne concernée | **fait** (existant) ; clés `notify.link.*` ajoutées aux 5 packs de repli (l'échec de `TemplateKeyI18nRegressionTest` est résolu) |

### 4.5 Profils, identité, sanctions (`tnt_user`)

| Événement | Genre | Qui | État / preuve |
|---|---|---|---|
| **Bienvenue générique (message 1)** | `INFO` | personne vue pour la première fois (création de la ligne `tnt_user`), une seule fois, sans courriel | **fait** : `AccountWelcomeHook` + `AccountWelcomeNotificationAdapter`, `notify.user.welcome` ; jamais pour une personne qui a déjà un profil ; preuves `AccountWelcomeHookTest`, `R2dbcTntUserRepositoryIntegrationTest` (une seule création parmi 30 requêtes simultanées), `NotificationMatrixThroughEngineTest` |
| **Bienvenue du profil (message 2)** | `INFO` + courriel | la personne, à chaque profil créé | **fait** : un seul `notifyUser` ; règle seedée `notify.profile.created.*` (`006-seed-matrix-rules.sql`) ; `ProfileWelcomeNotificationAdapterTest`, `NotificationMatrixThroughEngineTest` |
| **Sanction** (restreint, suspendu, banni) | `CRITICAL` (motif, date de fin) | la personne | **fait** : un seul chemin, le consommateur de l'événement `tnt.user.standing.changed` (`UserAccountEventConsumer`, `UserAccountMessages`, idempotent par `notify_consumed_events`), `notify.user.standing.*` ; preuves `UserAccountMessagesTest`, `UserAccountEventConsumerTest` |
| **Levée de sanction** / **fin de suspension automatique** | `IMPORTANT` | la personne | **fait** (idem ; fin automatique sans motif) |
| **Identité vérifiée / refusée / remise à zéro** | `IMPORTANT` | la personne | **fait** : un seul chemin, le consommateur de `tnt.user.identity.changed` (même classe) ; `notify.user.identity.*` ; la personne n'est prévenue que d'un vrai changement (`from` ≠ `to`), les étapes `UNDER_REVIEW` ne disent rien ; le motif de refus n'est pas dans l'événement |
| Préavis d'obligation d'identité | — | — | **manque** : les interrupteurs `identity-rules` n'envoient pas de préavis ; à brancher à la mise en service |
| Consommateurs des événements `tnt.user.*` (Link, temps réel) | — | — | **manque** (lot LA-3) |

### 4.6 Agréments, KYC, administration, Agency, relais POINT

| Événement | Genre | Qui | État |
|---|---|---|---|
| Agrément / refus / suspension / révocation d'un relais (`notify.gofp.relay_status.*`) | `IMPORTANT`/`CRITICAL` selon le cas | exploitant du relais | **fait** (existant, `AdminRelayPointApplicationService`) |
| Alerte TNT_ADMIN attribué / révoqué | `CRITICAL` | bénéficiaire et propriétaire | **fait** (existant, `PlatformAdminAlerts`) |
| KYC / vérification / suspension / levée d'une **organisation freelance**, livraison attribuée, modèle tarifaire appliqué (`FreelancerOrgKafkaEventConsumer`) | `IMPORTANT` (vérifiée, levée, attribuée), `CRITICAL` (refus KYC, suspension), `INFO` (modèle tarifaire) | **propriétaire** de l'organisation (OWNER), ou le sous-livreur ; la personne est retrouvée par le registre `tnt_user` | **fait (D-334)** : passe par `INotifyUserUseCase` (moteur : règles, dédoublonnage, sobriété, boîte d'envoi) ; plus d'envoi direct PUSH + SMS + EMAIL ; sans propriétaire trouvé, rien n'est envoyé et le consommateur journalise |
| Courriel d'accès d'un membre d'agence (`AgencyCredentialsProvisioningService`) | — | nouveau membre | **hors moteur** : envoi direct ; la gouvernance Agency n'est pas modifiable ici (lecture seule) |
| Boîte de notifications d'agence (`tnt-agency-inbox-core`) | — | agence | hors périmètre : l'envoi (SSE, notify-core) reste dans le BFF |
| Diffusion d'administration (`AdminBroadcastService`) | `INFO`…`CRITICAL` au choix de l'administrateur | cible choisie par l'administrateur | **fait (D-334)** : passait déjà par le moteur (le port `PushNotificationPort.notifyUser` appelle `INotifyUserUseCase`) ; l'ancienne mention « ancien service » était périmée ; prouvé par `AdminBroadcastThroughEngineTest` |

## 5. Limites connues

- Gabarits : WhatsApp (Meta) n'envoie hors fenêtre de 24 h que des gabarits approuvés ; le Kernel porte ce choix
  (`templateCode`). Les textes `notify.gofp.handover.*` doivent être enregistrés comme gabarits WhatsApp côté Kernel.
- Un message WhatsApp *accepté* peut échouer plus tard : le repli SMS ne se déclenche que sur un refus immédiat.
  Le suivi du statut final est dans l'historique des envois du Kernel (`/api/notifications/deliveries`).
- Le téléphone d'un tiers vient du miroir Go ; sans lui, seuls IN_APP / WEBSOCKET / PUSH servent.
- Les messages `tnt.user.*` (sanction, levée, identité) sont envoyés par un consommateur Kafka qui n'a aucun contexte de
  requête : il ne connaît ni courriel ni téléphone de la personne. Un banni sans l'application ouverte n'est donc prévenu
  que par la boîte et le push ; l'ajout d'un courriel demande une lecture de l'adresse côté Kernel (compte de service),
  non faite. Un événement rejoué n'envoie rien de plus : son identifiant est consigné (`notify_consumed_events`) une fois
  le message remis, au-delà de la fenêtre de 30 s du moteur.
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

## 7. Sonde ciblée du 2026-12-24 (Kernel de dev, accord du mainteneur — D-264)

Identifiants : ceux de la plateforme (clé d'API + compte de service `tnt-service`). Aucun envoi n'est parti : le Kernel
refuse **avant** le service de notification. Aucune valeur secrète n'est consignée.

| Contexte envoyé | Réponse du Kernel |
|---|---|
| clé seule | 400 `TENANT_CONTEXT_REQUIRED` |
| clé + espace | 400 `ORGANIZATION_CONTEXT_REQUIRED` |
| clé + espace par défaut + organisation par défaut | 403 `APPLICATION_GRANT_REQUIRED` : « cette organisation n'a pas autorisé l'application » |
| clé + espace de la plateforme ou du compte de service + organisation par défaut | 403 « l'organisation n'est pas abonnée au service NOTIFICATION » |
| jeton du compte de service + espace par défaut ou plateforme | 401 (l'espace du jeton est celui du compte de service) |
| jeton du compte de service + son espace + organisation par défaut | 403 « non abonnée au service NOTIFICATION » |
| `POST /api/v1/newsletter/emails/send` (tout contexte) | 403 `CLIENT_APPLICATION_SERVICE_NOT_ALLOWED` : l'application cliente n'a pas accès au service NEWSLETTER |

Conclusions :
1. **La barrière est une configuration du Kernel, pas du Core** : l'organisation utilisée doit être *abonnée au service
   NOTIFICATION* et avoir *autorisé l'application* (grant). Aucun en-tête ne la contourne.
2. Le jeton du compte de service ne porte que 4 permissions, aucune de notification, et pas d'organisation (`oid`).
3. **Seul endpoint de notification qui répond sans espace ni organisation :** `GET /api/notifications/inbox` (jeton +
   clé, 200). `preferences/me`, `deliveries`, `templates`, `providers`, `reminders` exigent tous une organisation.
4. La newsletter n'est pas ouverte à l'application cliente de TiiBnTick : même avec accord, elle exige une
   autorisation du Kernel.
5. Les canaux SMS, WhatsApp, PUSH, WEBSOCKET, IN_APP et EMAIL n'ont donc **pas pu être éprouvés** : ils passent tous par
   `POST /api/notifications/deliveries`, bloqué de la même façon.

À obtenir de l'équipe du Kernel : (a) abonner l'organisation par défaut du Core au service NOTIFICATION et lui faire
autoriser l'application ; (b) accorder à l'application cliente l'accès au service NEWSLETTER (optionnel) ; (c) donner
au compte de service les permissions d'envoi ; (d) confirmer la liste des endpoints réellement sans organisation.
