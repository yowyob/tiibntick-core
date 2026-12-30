# Notifications de TiiBnTick : vérification, câblage et système d'envoi automatique — plan de travail

> **Statut : plan du 2026-12-24. Aucune modification de code** (consigne du mainteneur). Rattaché à D-202, D-206,
> D-264, D-265 et à `canaux-notification-kernel.md`. Ce document sert de liste de travail ; il se complète au fil de
> l'inventaire.

## 1. Ce que demande le mainteneur (texte dans le registre, section 1)

1. Vérifier le bon fonctionnement des notifications et tout le câblage.
2. Déterminer, avec la confirmation de Savio, quels endpoints de notification du Kernel **ne demandent ni
   organisation ni espace spécifique**, et les utiliser là où c'est nécessaire.
3. Rendre l'envoi **pleinement fonctionnel sur tous les canaux retenus**.
4. Rendre fonctionnelles les **notifications automatiques** envoyées par TiiBnTick.
5. **Tout workflow métier qui nécessite une notification doit réellement l'envoyer.**
6. Mettre en place **un très bon et puissant système d'envoi automatique** de notifications.

## 2. Ce que l'on sait déjà (sources : `canaux-notification-kernel.md`, spec OpenAPI du Kernel du 2026-12-13, sondes du 2026-12-15)

- **Six canaux** côté Kernel : `IN_APP`, `WEBSOCKET`, `PUSH` (sans adresse), `EMAIL`, `SMS`, `WHATSAPP` (adresse
  requise). Le Core a une couche multi-canal `INotifyUserUseCase` (genres LIVE / INFO / IMPORTANT / CRITICAL /
  SECRET, plan de canaux, dédoublonnage 30 s). Les séquestres, litiges, incidents, matching et alertes
  d'administrateur y sont déjà migrés (D-206).
- **Sondes du 2026-12-15 (Kernel de production)** : `POST /api/notifications/deliveries` avec la clé d'API seule →
  403 `ACCESS_DENIED` ; sans organisation → 400 `ORGANIZATION_CONTEXT_REQUIRED` ; sans espace → 400
  `TENANT_CONTEXT_REQUIRED` ; avec le compte de service `tnt-service` → 401 (espace du jeton ≠ espace demandé). Les
  courriels en ligne ne partaient donc pas.
- **Contrainte structurante** : le Kernel ne donne l'adresse d'aucune autre personne que l'appelant : le Core ne
  joint par courriel/SMS/WhatsApp que l'appelant, une personne dont il détient le téléphone (miroir Go), ou une
  adresse fournie dans la requête.

## 3. Endpoints de notification du Kernel — candidats « sans organisation ni espace »

La spec OpenAPI **ne déclare ni en-tête d'espace ni d'organisation** pour aucun endpoint : elle ne permet donc pas de
trancher. Candidats à sonder (par ordre de probabilité) :

| Endpoint | Corps | Pourquoi candidat | Limite connue |
|---|---|---|---|
| `POST /api/v1/newsletter/emails/send` | `emailDestinataire`, `sujet`, `contenuEmail` | envoi de courriel libre, aucune notion d'espace dans le corps | e-mail seulement ; à confirmer par Savio (service « newsletter ») |
| `POST /api/auth/otp` | `channel`, `recipient`, `purpose` | utilisé avant connexion, donc sans contexte d'espace | contenu imposé (code à usage unique), `purpose` réservés (D-K20) : inutilisable pour des messages libres |
| `POST /api/auth/email-verification/request` | — | idem | vérification d'adresse seulement |
| `POST /api/notify-unauthorized` | `message`, `endpoint` | alerte interne | service caisse, hors périmètre |
| `POST /api/cashier/notifications/test` | `channel`, `subject`, `recipient` | envoi de test | service caisse, hors périmètre |

À confirmer par une **sonde en lecture/écriture contrôlée** (voir 5.1) et par la réponse de Savio.

## 4. Travail à faire

### 4.1 Vérifier (état réel de bout en bout)
1. Sonder le Kernel (dev puis production) : pour chaque canal, quel jeu d'en-têtes est accepté (clé d'API seule ;
   clé + espace ; clé + espace + organisation ; compte de service ; jeton utilisateur). Résultat : une matrice
   canal × identité × contexte, consignée dans l'étude des canaux.
2. Lire les journaux et l'historique d'envois (`GET /api/notifications/deliveries`) pour voir ce qui est réellement
   parti et ce qui a échoué.
3. Vérifier la configuration d'exécution du Core (compte de service `tnt-service`, espace, organisation, clés) et
   les variables d'environnement attendues sur le serveur.

### 4.2 Inventaire des workflows qui doivent notifier
Pour chaque module (colis/livraison, séquestre et paiement, litiges, incidents, matching/annonces, candidatures et
élections, retraits d'argent, KYC et agréments, relais POINT, Market, Link, Agency, administration, sanctions et
identité `tnt_user` à venir) : **événement métier → qui doit être prévenu → genre → canaux → gabarit → état**.
Livrable : la matrice de la section 4 de `canaux-notification-kernel.md`, complétée et, pour chaque ligne, une preuve
d'envoi (test d'intégration, pas seulement la lecture du code). Les lignes marquées « à faire » dans cette matrice
sont les premières à fermer (candidature, livreur assigné, invitation : passage à `notifyUser`).

### 4.3 Câbler les endpoints sans organisation ni espace
Là où l'envoi échoue aujourd'hui faute de contexte (courriels en ligne), passer par l'endpoint qui n'exige ni espace ni
organisation, derrière **un port unique** (`IKernelMailPort`) avec repli : endpoint contextuel → endpoint sans
contexte. Le choix se fait par configuration, pas dans le code appelant.

### 4.4 Le système d'envoi automatique (proposition à concevoir et faire valider)
Objectif : qu'un événement métier produise un message **fiable, traçable, sobre et multilingue**, sans que le code
métier connaisse les canaux.

| Brique | Rôle |
|---|---|
| **Catalogue d'événements → règles** | une table lisible : événement, destinataires, genre, canaux, gabarit, délai, dédoublonnage. Modifiable sans redéploiement. |
| **Boîte d'envoi (outbox) transactionnelle** | l'événement métier et la demande de notification sont enregistrés ensemble ; un travailleur envoie ensuite. Plus de message perdu si le Kernel est indisponible. |
| **Reprises et file des échecs** | reprise avec temporisation croissante, abandon motivé, file consultable et rejouable par l'administration. |
| **Gabarits multilingues** | texte par langue de la personne (kernel i18n), variables validées ; gabarits WhatsApp approuvés enregistrés côté Kernel. |
| **Préférences et sobriété** | respecter les préférences de canal du Kernel, plages calmes, regroupement (résumé) des messages en rafale, plafond par personne et par heure, dédoublonnage. |
| **Repli de canal** | WhatsApp → SMS pour le critique ; courriel seulement quand l'adresse est connue ; temps réel → boîte si personne n'écoute. |
| **Suivi de livraison** | statut final (remis / échec) relu depuis l'historique du Kernel ; message critique non remis → repli. |
| **Messages programmés** | rappels et échéances (délai d'un litige, retrait d'un colis au relais, fin d'une suspension) par le planificateur du Kernel (`/api/notifications/reminders`) ou un travail planifié du Core. |
| **Observabilité** | métriques par canal et par événement (envoyés, échoués, repliés, retardés), tableau de bord d'administration, alerte quand le taux d'échec dépasse un seuil. |
| **Garde-fous** | jamais de secret dans les journaux ; messages d'administration journalisés ; interrupteur global et par canal. |

### 4.5 Tests exigés (règle du dépôt : écrire **et exécuter**)
Tests d'intégration avec un faux Kernel (MockWebServer) : chaque ligne de la matrice produit l'appel attendu ; panne
du Kernel → reprise → succès ; plafond et dédoublonnage ; repli de canal ; langue de la personne. Une sonde réelle
contrôlée (4.1) complète, avec envoi vers le compte du mainteneur seulement.

### 4.6 PUSH et IN_APP (directive du 2026-12-24, D-273)
- **IN_APP** : écriture par le compte de service dans la boîte du Kernel (`POST /api/notifications/deliveries`, bloquée
  tant que l'organisation n'est pas abonnée) ; **lecture** par `GET /api/notifications/inbox` avec le jeton de la
  personne : **seule route qui répond sans espace ni organisation** (sonde du 2026-12-24). À vérifier : marquage lu,
  non-lu par application, cloche de Go et de POINT, repli vers la boîte quand le temps réel n'a pas d'écouteur.
- **PUSH** : la spec OpenAPI du Kernel **ne contient aucune route d'enregistrement d'appareil**, et ni Go ni POINT n'ont
  de code de jeton d'appareil. À établir avec Savio : comment le Kernel connaît les appareils d'une personne (jeton
  Firebase) et quel appel les enregistre ; puis côté frontaux : service worker, autorisation du navigateur, enregistrement
  à la connexion, retrait à la déconnexion. Tant que ce point n'est pas clair, PUSH reste « non éprouvé ».
- Tests : un envoi IN_APP lu puis marqué lu ; un envoi PUSH accepté par le Kernel ; absence d'appareil → repli sur la
  boîte, sans erreur pour la personne.

## 5. Décisions prises (D-273, 2026-12-24)
- **Premier lot : tout le système d'envoi d'un coup** (les dix briques de 4.4).
- **Sobriété par défaut** : plages calmes 22 h–6 h (heure de la personne, seuls critiques et secrets passent),
  plafond de 20 messages par heure et par personne hors critiques, regroupement des rafales de même type ; codes
  et messages critiques jamais retardés ni regroupés ; tout est réglable par l'administrateur.
- **Essais réels** après déblocage du Kernel : e-mail à l'adresse du mainteneur, un SMS et un WhatsApp (numéro à donner),
  boîte intégrée, temps réel, notification mobile.
- **Reste à obtenir** : réponse de Savio (abonnement NOTIFICATION, permissions, appareils PUSH).

## 5 bis. Questions initiales (traitées ci-dessus)
- Compte et contexte utilisés par le Core pour envoyer (compte de service, espace, organisation) ; qui l'a autorisé
  côté Kernel (Savio).
- Envoi de **sondes réelles** : destinataires autorisés (le compte du mainteneur), canaux payants (SMS) autorisés ?
- Niveau de sobriété : plafonds, plages calmes, regroupement.
- Périmètre du premier lot (proposition : fermer les lignes « à faire » de la matrice + rendre le courriel en ligne
  fonctionnel, puis seulement la boîte d'envoi et l'administration).

## 5 ter. État de la matrice (LA-2 « matrice », 2026-12-24)
Fermé avec preuve exécutée : candidature, course proposée, livreur assigné, invitation déclinée/expirée, relais (attendu, plein, reçu), colis
récupéré/remis (`InAppEvents` passe par `notifyUser`, genres IMPORTANT/INFO, textes fr + en `notify.gofp.inbox.*`, métadonnées de la boîte
conservées) ; Market (8 événements) ; retrait d'argent ; bienvenue en deux messages (Q6) ; sanctions, levées, fin de suspension ; identité
décidée. Détail et épreuves : section 4 de `canaux-notification-kernel.md`.
**Écarts signalés, non traités** : le courriel d'accès d'agence envoie en direct, hors moteur (`FreelancerOrgKafkaEventConsumer` et la diffusion d'administration passent par le moteur depuis le 2026-12-25, D-334) ; fin de recharge et virement reçu non notifiables (rien d'exposé par le Kernel) ; préavis d'obligation d'identité à brancher à la mise en
service ; consommateurs `tnt.user.*` ; Décisions par défaut : D-280 à D-287 du registre.

## 6. Dépendances avec l'étude `tnt_user`
Les notifications de sanction, de levée, de vérification d'identité, de préavis d'obligation d'identité et de
bienvenue (deux messages, Q6) passeront par ce système : **ce plan doit exister avant la mise en service des
sanctions** (lot L3 de `tnt-user-architecture-cible.md`).

**État (2026-12-24, D-290)** : sanction, levée et décision d'identité sont faites (consommateur Kafka `UserAccountEventConsumer`
de `tnt-notify-core`, gabarits `notify.user.*`). Restent le préavis d'obligation d'identité et la bienvenue en deux messages.
