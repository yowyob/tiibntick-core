# Registre des décisions de l'utilisateur

> **Règle permanente (décidée par l'utilisateur le 2026-11-26).** Ce fichier versionné consigne **toutes** les décisions
> prises par l'utilisateur (le mainteneur) sur le Core : pour chaque question posée, la question, les options telles
> qu'elles ont été présentées (libellé et détail) et la réponse choisie, **telle quelle, au moment de la sélection**.
> Toute nouvelle question posée à l'utilisateur, dans n'importe quel chantier, est ajoutée ici dans le même commit que
> le travail qui en découle (ou dans un commit dédié juste après), à la suite, sans jamais réécrire une entrée passée.
> Une décision qui en remplace une autre fait l'objet d'une nouvelle entrée qui cite l'ancienne.
>
> Tout ce qui demande l'intervention d'un administrateur est en outre reporté dans
> [la spécification de la plateforme d'administration](../plateforme-administration/specifications.md).

## Sommaire

1. [Directives données en message libre](#1-directives-données-en-message-libre)
2. [Décisions par questions-réponses (ordre chronologique)](#2-décisions-par-questions-réponses-ordre-chronologique)
3. [Documents de décisions détaillés par chantier](#3-documents-de-décisions-détaillés-par-chantier)

## 1. Directives données en message libre

Citations exactes des messages de l'utilisateur qui fixent une règle ou une décision (hors questions à options).

| Date | Directive (citation) |
|---|---|
| 2026-11-24 | « Afin de limiter tout impact sur les clients Mobile et le BFF, privilégiez la modification des mécanismes internes plutôt que des contrats d'interface. Conservez les endpoints existants en surface, mais déléguez le traitement en arrière-plan aux modules métier des couches inférieures déjà existants. » |
| 2026-11-24 | « Pour ce cas, on utilise les ids du coeur partout et on force tous les autres développeurs à faire pareil et c'est non négociable. » |
| 2026-11-24 | « Si nécessaire modifier les modules des couches inférieures par ajout pour qu'il soit le plus global possible et accessibles à tous les modules de corebackend. » |
| 2026-11-24 | « Assures toit aussi que tout ce qui concerne l'asynchrone et kafka dans le projet est bien fonctionnel et cabler. » |
| 2026-11-24 | « Et utilises plusieurs agents pour aller plus vite et être très éfficace avec un agent modérateur/censeur/architecte, pour les worktree donnes leur des noms congrès je ne veux pas des noms style : «worktree-agent-*» » |
| 2026-11-24 | « Pas de décisions d'après le code au piff par les agents d'implémentation, attendre l'architecte. » |
| 2026-11-25 | « Étant donné que un nouveau livreur doit être validé par un administrateur désormais, je veux que tu notes tout cela dans le rapport .md de ce travail afin qu'il soit pris en compte plus tard quand oon ferra la plateforme d'administration. Et fait le pour toutes étapes métiers nécessitants une validation d'un administrateur. » |
| 2026-11-26 | « Concernant les évènements de livraison arranges tout ce qui ne vas pas et connectes tout normalement. Résoudre toutes les incohérence trouvées le plus éfficement possile […] je veux que tu résolves cela en lui créant son propre cycle d'états (tous les états du colis déjà present dans le cycle de vie ancré sur blockchain sont reconduit sans débat et y intégrer avec homogénéité les litiges et retour) complet et fonctionnel de bout en bout et puis pour les évènements et topics kafka il faudra créer uniquement ce qui est nécessaire car sur cet aspect là beaucoup de chose se chevaucherons car un colis est rattaché à une livraison. De plus pour les états d'une livraison il faudra ajouté aussi les états complets liés à la gestion et suivis des incidents déclarés concernant une livraison(seul un livreur peu déclaré un incident) avec création des évènements associés et topics kafka. » |
| 2026-11-26 | « La création d'anonce dans Go&Freelancer et Point Relais est censé envoyer les différentes données dans un topic kafka pour que toutes les plateformes et éléments qui veulent lire et utiliser ces données consommeront. Et pour tous les évènements possible qui doivent être afficher(par d'autres consommateurs) directement après leur création/modification envoyer les modifications directement via Kafka pour que les autres puisse lire et actualiser de leur côté. Parmi les évènements nous avons tou ceux liées aux états d'un colis et d'une livraison, tout(états, traitement et autres) ce qui concerne les incidents et les litiges. De plus faire un fichier .html de guide pour l'utilisation de kafka(topics avec rôles et autres, producteurs et consommateurs déjà connus et branché dans le core) dans TiiBntick afin que les cosommateurs puissent utiliser éfficacement de leurs côtés. Concernant les topics kafka branche tous normalement(producteurs et consommateurs) sans exception et assures toi que tout soit fonctionnel de bout en bout en condition réelle. » |
| 2026-11-26 | « Et pour les états des colis et livraisons asssures toi de la cohérence(des transitions et autres) et de l'homogénéité des cycles d'états de ces entités. » |
| 2026-11-26 | Point relais (contexte métier, **ne pas implémenter sans demande**) : « le point relais c'est un peu comme une mini organisation quoi où le propriétaire peu disposer lui même de sa propre flotte de véhicule pour livraison qu'il utilise via des livreurs indépendants pour faire et il peu aussi gérer la livraison dès son début dans la mesure où un client viens au point relais avec son colis qu'il veut faire livrer, le point relai récupère le colis et puis par la suite le soutraites à un livreur indépendant pour livraison où via des livreurs utilisant sa propre flotte de véhicules. De plus un client peu directement venir retirer son colis à un point relai. On reste juste sur l'aspect de ce que fait Point relais, je ne te demande pas d'implémenter tout ceci. » |
| 2026-11-26 | « Ternir un fichier .md versionné git dans le dépôt qui mentionne toutes mes décisions prises(question posée + réponse prise avec tous les détails comme tel au moment de la sélection de l'option) fais ceci systématiquement dans tout le projet désormais et pour toutes les questions posés. De plus tout ce qui demande un intervention administrateur doit être automatiquement ajouté au document des spécifications de la future plateforme d'administration de TiiBntick. Appliques ceci systématiquement dans la suite du projet. […] Sans oublier toutes les décisions déjà enregistrer dans le fichier decisions-evenements-colis-livraison.md. Et je veux aussi que le fichier tarifs-par-vehicule.md soit bien conservé et versionné dans le core pour être retrouver dans toutes les circonstances. » |
| 2026-11-26 | « Je tiens aussi à ce que tu ajoutes dans la spécification de la plateformes d'administration que toutes les actions d'administrateurs doivent être journaliser et persister en immuable pour que l'on puisse retrouver qui a fit quoi et que rien de puisse être modifier une fois journaliser. Nous sommes ici hors blockchain. » |
| 2026-11-26 | « Toujours mettre à jour progressivement les documents concernés quand je répond aux questions conformément à ce qu'on c'est dit. » |
| 2026-11-26 | « Ne lances pas plus d'agents. » puis « Arrêtes celui que tu viens de lancer puis toi même fais le travail ici dans la conversation pendant que l'autre agent continue ce qu'il fait. » |
| 2026-11-26 | « Et je veux que absolument tout soit fait sans exception, ne t'arrêtes pas tant que ce n'est pas fini. » |
| 2026-11-26 | « Mais la blockchain de côté pour le moment » (lot L7 : `TrustCommittedEventConsumer` laissé tel quel) |
| 2026-11-27 | « Vérifie un peu si il y a de nouvelle nodification sur la branche main et si c'est le cas, récupères les intégres les et vérifie la compatibilité avec ma branche de travail actuelle et corriges ce qu'il faut si nécessaire pour que tout soit aligné sur ma branche actuelle. » |
| 2026-11-27 | « Ma branche doit rester la reférence et les modifications de main sont intégrerau au mieux tant que mon travail sur cette branche n'est pas casser. Si quelques choses de particulier poses problèmes pose moi cela. » |
| 2026-11-27 | « J'aimerais que l'on fasse des modifications, proposes moi tout ce qui te semble éfficace via des questions avec propositions et recommandations et agis comme un ingénieur très expérimenté et qualifié. De plus j'ai déjà une doliance j'aimerais que lorsque on assigne le role TNT_ADMIN à quelqu'un qu'il n'ait plus besoin obligatoirement de se connecter via le tenant système pour que son role TNT_ADMIN soit éffectif et aussi pas obliger que l'utilisateur soit dans le tenant système pour qu'on puisse lui assigner le role TNT_ADMIN. Règle aussi éfficacement le problème lié à : «il passe les contrôles par permission (@RequirePermission) mais pas ceux écrits @PreAuthorize("hasRole('TNT_ADMIN')")». Par contre je veux que l'option de delete du role TNT_ADMIN ne soit pas possible pour le propriétaire du tenant système. Le core doit aussi enregistrer qui à assigner le role à qui et pour le propriétaire du tenant système le marqué dans cette logique SYSTEM_OWNER. J'aimerais aussi que l'on mettes en place un mécanisme qui fera que quand le propriétaire du tenant système se connectes qu'il puisse lui même assigner le rôle TNT_ADMIN afin que même en se reconnectant plus tard avec un autre tenant(différent du tenant système) qu'il soit toujours reconnu comme TNT_ADMIN. On doit aussi enregistrer le tenant à partir duquel quelqu'un obtient le rôle TNT_ADMIN et la possibilité aussi de révoquer tout les roles TNT_ADMIN dont le tenant d'obtention est différent du tenant système. Structures bien tout ceci et n'oublie d'ajouter aussi tes proposition sachant que on veux une cohérence maximale. Aussi je veux savoir vu que les rôles sont provisionner dans le kernel au démarrage de l'application pourquoi est ce que celui-ci ne renvoie pas un jwt avec les rôles de TiiBnTick si c'est possible de résoudre cela fais le. » |
| 2026-11-27 | « Enregistres et versionnes toutes ces décisions dans un fichier dédié. » |
| 2026-11-27 | « L'attribution et la révocation doivent bien déclencher l'envoie d'un message automatique au OWNER du tenant système pour l'informer bien sans oublier le mail. et le message doit respecter les préférences linguistiques du OWNER en question. » |
| 2026-11-27 | « Parles en francais ici dans la conversation. » |
| 2026-11-28 | « On me modifies rien, voici le retour du dev du mobile/BFF et je veux que tu me produises une bonne réponse à cela ici dans le chat pour que je copie » |
| 2026-11-28 | « Pour toutes les modifications qui m'incombe de faire sur le core je veux que tu les lances et ne t'arrêtes que lorsque c'est fini et aussi pour toutes préocupations poses moi toutes tes questions avec propositions et recommandations bien pensé. » |
| 2026-11-28 | « À la fin donnes moi la dans unfichier .md la réponse finale et complète à envoyer au développeur du mobile/BFF » |
| 2026-11-28 | « N'oublie pas que nous somme sur notre branche single-* ici hors j'ai déjà push et fais un merge de pull request sur main donc si possible assures toi de la cohérence de cette branche à nouveau avec le main particulièrement avec le commit de marge » |
| 2026-11-28 | « Non si tu avais déjà crée une branche spécifique pour les modifs mobile bff maintient là et on abandonne single-* » |
| 2026-11-28 | « Je veux que tu fasses une vérification car Savio(compte github [masqué, D-186], devops et responsable kernel) m'a dit que le core boucle au démarrage et ne réussie jamais a démarré et que mon merge lié à la branche feat/single-* a ramené le problème alors qu'il l'avait corrigé dans son dernier commit sur main. » |
| 2026-11-28 | « Je viens de basculer sur main et elle avait 239 commits en retard par rapport à origin/main et je viens de faire le pull, est tu sur d'abord testé le démarrage avec le code le plus à jour ? Sinon fais le. » |
| 2026-11-30 | « Maintenant voici un nouveau fichier(questions-braun-2026-11-30.md) de questions problèmes que m'a envoyé Ulrich développeur de Mobile/BFF et je veux qu'on y réponde dans un fichier .md que je lui enverais pas de modification de code ici, il fera lui même les modifications nécessaire sur le core et donc dans le .md en fonction des décisions que nous aurons pris ici le fichier devra dire exactement quoi faire et quoi ne pas faire pour ce qui est de la modification du code de tiibntick-core. Pose moi toutes les questions nécessaires. » |
| 2026-11-30 | « Mets les fichiers de questions de de réponses dans un répertoire dédié. » |
| 2026-12-05 | « Je viens de récupérer le travail du responsable du Mobile/BFF suite à la réponse que je lui ai envoyé, vérifier tout cela et regardes aussi le dépôt distant sur origin/main car j'ai vu que quelqu'un a fait un merge donc controle aussi cela. » |
| 2026-12-05 | « Appliques les corrections liées aux ajouts de Ulrich et Pafe ici directement et assures toi que tout marches normalement et concernant la PR 32 supprime tout les apports redondant découvert. Tout ce qui est inutile enlèves » |
| 2026-12-05 | « Dis moi d'abord quels sont tous les correctifs à apporter » |
| 2026-12-05 | « Revérifie bien cette partie car je ne veux rien d'inutile ou de redondant et aussi le gofp-admin:manage est il bien configuré et fonctionnel dans le projet au vu du fait qu'il y a aura une seule plateforme d'administration prend tout cela en compte et reviens sur cette partie. » (réponse libre à la question D-198) |
| 2026-12-05 | « Regardes le contenu du dossier a-envoyer-tiibntick que je viens d'ajouter lis tous les fichiers du dossier. C'est de la part de Savio il veut que le dépôt de tiibntick core soit aligné là dessus en particulier le LISEZ-MOI.md » |
| 2026-12-05 | « Savio dit que le lisez moi indique aussi une erreur de migration liquidbase à corriger !! » |
| 2026-12-05 | « Elle passe sur base totalement vide hors la base de données en ligne n'est pas totalement vide elle a par exemple les données client id et api key des plateformes de TiiBnTick et certainement les données enregistrer du responsable de Mobile/BFF donc si possible retirer le garde fou de démarrage sur une base vide uniquement. » |
| 2026-12-05 | « Et retires le garde fou pour tout le monde !! » (annulée ensuite, voir D-200) |
| 2026-12-05 | « Lis ligne par ligne le fichier LISEZ-MOI.md pour faire absoulument tout ce qui est demandé » |
| 2026-12-05 | « Le retrait du garde fou crée t il des pertes ? » |
| 2026-12-05 | « Tu as retirer le garde fou mais je viens de demander à Savio de vider la base en production pour qu'on reparte de zéro, donc est ce que au final c'est bon comme ça ? » |
| 2026-12-05 | « Oui annule le garde fou et continue le reste du LISEZ-MOI » (réponse libre à la question D-200) |
| 2026-12-05 | « Conserve les variable de exemple.env de Savio et ajoutes tous les noms de variables avec le signe égal sans valeur dont le core en aura besoin en production. » |
| 2026-12-07 | « Le veux que tu ouvres ici dans le code du ou des fichiers de configuration le swagger pour la production afin que tiibntick-core.yowyob.com/swagger-ui/index.html soit fonctionnel en ligne. » (annule la fermeture de Swagger en production du 2026-11-27, audit n°7 · #10) |
| 2026-12-07 | « Direstement dans le fichier application.yml sans passer par le .env » |
| 2026-12-07 | « Fais le directement sur la main » |
| 2026-12-08 | « En te connectant avec mon compte [adresse retirée, dépôt miroir public], fais ceci : la BD a été vidé donc je veux que tu recrés les client id et api key des environnements dev et production pour les plateformes de TiiBnTick suivantes: Agency, Market, Link, App Mobile, Go & Freelancer, POINT, ainssi la plateforme d'administration TiiBnTick ADMINNISTRATOR » |
| 2026-12-08 | « Déjà connectes toi en passant par les endpoints de connexion exposé par le core tiibntick norh » |
| 2026-12-08 | « Éssaie à nouveau de te connecté sur le kernel-core voir » |
| 2026-12-08 | « Utilises alors les credentials de prod-platform-backend voir !! » |
| 2026-12-08 | « Éssaie un peu ceci: [identifiants Kernel retirés, dépôt miroir public] » |
| 2026-12-08 | « Et ceci: [identifiants Kernel retirés, dépôt miroir public] » |
| 2026-12-08 | « Utilises un peu ceci: [identifiants Kernel retirés, dépôt miroir public] » |
| 2026-12-08 | « Utilise plut tôt cette adressepour accéder au kernel-core: kernel-core-dev.yowyob.com/ » |
| 2026-12-08 | « Oui rattache ces deux modules à TNT_KERNEL_BASE_URL même la vérification des jetons on aligne et tout est modifier directement sur la main. » |
| 2026-12-08 | « Retire dans cette ligne  jwk-set-uri: ${JWT_JWK_SET_URI:${tnt.kernel.base-url:https://kernel-core.yowyob.com/kernel-api}/.well-known/jwks.json} si possible ceci: https://kernel-core.yowyob.com/kernel-api » |
| 2026-12-08 | « Par du principe que le Tenant id sur le serveur est le bon et vérifie si le problème ne viens pas d'ailleurs » |
| 2026-12-08 | « corrige et commite sur la main » (comparaison du tenant système dans la règle d'administrateur) |
| 2026-12-09 | « Voici comme ça le contenu du .env sur le serveur que Savio m'a donné, je veux que tu regardes et que tu changes tout ce qui n'est pas bon sauf TNT_KERNEL_BASE_URL » (contenu du fichier non reproduit : il porte des secrets) — constat : TNT_SYSTEM_TENANT_ID du serveur = 00000000-0000-0000-0000-000000000001, au lieu de fbd90da6-629d-4d78-9a36-8735ff1762cb |
| 2026-12-09 | « Par ce que Savio me dit que sur le kernel on peux envoyer des notifications et utiliser le services de notification global sans organisation donc je veux que tu vérifies cela directement sur le kernel-core-dev. Mais avant je veux que tu changes le lien du kernel-core pour le mettre à https://kernel-core-dev.yowyob.com dans les scripts de fetch de la doc du kernel dans tiibntick-core/scripts/{fetch-kernel-openapi.sh, gen_kernel_api_docs.py} » puis « Et ensuite exécute le sript !! » — constat : seul fetch-kernel-openapi.sh portait l'adresse ; sur kernel-core-dev, /api/notifications/* avec le tenant seul répond 400 ORGANIZATION_CONTEXT_REQUIRED |
| 2026-12-11 | « corrige et commite sur la main » (réponse à la proposition de corriger l'état `DEGRADED` permanent du Core, après « Vérifies voir, il a changé !! ») | **Constat** : `eventBusReachable` n'était mesuré qu'une fois, au démarrage (`TntStartupRunner`, étapes 3 et 4) ; le contrôle `kernel` ne relançait que `ping()`, qui rétablit `connected` mais jamais ces deux drapeaux. Une sonde lente au démarrage laissait donc `/actuator/health` à `DEGRADED` pour toute la vie du processus, Kernel joignable ou non. **Correction** : `YowyobKernelBridge.refreshKeyEndpointReachability()` (une requête sur `/.well-known/jwks.json` met les deux drapeaux à jour) appelée par `TntKernelHealthIndicator` à chaque évaluation ; test `TntKernelHealthIndicatorRecoveryTest` (reprise après échec au démarrage, retour à `DEGRADED` si les clés ne répondent plus, `DOWN` si le Kernel est injoignable). Commit direct sur `main` sur instruction explicite. |
| 2026-12-12 | « Je n'ai pas recu ma notification d'alerte dans ma boîte mail vérifie pourquoi ou bien le message est envoyé sur un autre canal ? » puis « Oui cherche la route et corrige l'alerte sur main. Faut savoir qu'il y a deux email(celui en @yowyob.com et celui en @gmail.com pour le même compte) et c'est sur celui en @gmail.com que l'on recoit les email. Analyse d'abord tout cela sans modifier le code et fais moi un rapport des options de corrections possible. » puis « Oui vas-y, fais les vérifications d'abord !! » | **Constats** (kernel-core-dev, 2026-12-12) : (1) un courriel envoyé par identifiant de compte seul est refusé (`FAILED`, « Email delivery requires a recipientAddress ») : K20 négatif ; (2) le compte du mainteneur porte `email = …@yowyob.com` et `recoveryEmail = …@gmail.com` (la boîte lue) ; (3) `GET /api/actors/{id}` répond 405, les contacts 403 avec la clé d'application, l'annuaire d'administration est vide, `userId` ≠ `actorId` : aucune lecture de l'adresse d'un tiers ; (4) aucune tentative du Core n'apparaît dans l'historique du Kernel (cause non établie, journaux du serveur nécessaires). Rapport d'options remis (A résoudre dans le Core : écartée ; E mémoriser : écartée ; 1 propriétaire, 2 bénéficiaire, 3 message in-app, 4 demande au Kernel). |
| 2026-12-13 | « Oui, mets en œuvre 1 + 2 + 3 sur main. » (avec, dans le même message, la question OTP SMS du développeur mobile : « Quel purpose une application cliente doit-elle utiliser pour la connexion par code SMS ? » et « Le 503 sans purpose : est-ce que l'envoi de SMS du noyau marche en ce moment ? ») | **Mise en œuvre** : courriel au bénéficiaire à l'adresse saisie par l'administrateur (`targetEmail`, facultative, contrôle de forme, jamais stockée) ; courriel au propriétaire à sa propre adresse quand il fait la demande (`recoveryEmail` d'abord, puis `email`, lus avec son jeton) ; message dans l'application au propriétaire et au bénéficiaire ; adresse absente journalisée, jamais d'envoi sans adresse. **OTP** (sondes du 2026-12-13, destination volontairement invalide) : le Kernel réserve les `purpose` `LOGIN`, `MFA`, `PHONE_VERIFICATION`, `LOGIN_OTP` (400 « This OTP purpose is reserved. », contrôle avant tout envoi) ; toute autre étiquette passe ce contrôle ; sans `purpose`, ou parfois avec une étiquette libre, le Kernel renvoie un 503 hors enveloppe que le Core traduit en `KERNEL_HTTP_503`. |
| 2026-12-13 | « Quand tu dis tu peux améliorer le message du core que veux tu dire ? » puis « Oui vas-y, fais-le avec un test sur main. Le script scripts/fetch-kernel-openapi.sh a un problème je veux que tu l'arranges et que tu l'exécutes pour voir si c'est bon et récupèrer les dernières modifications de plus ajouter au core absolument tous les endpoints de auth-controller(/api/auth/*) » | **Message du Core** : une réponse du Kernel qui n'est pas son enveloppe (page d'erreur `{"status":503,"error":"Service Unavailable","requestId":…}` par exemple, reproductible sur `POST /api/auth/otp` sans `purpose`) n'est plus remplacée par une phrase fixe : un extrait de 300 caractères revient à l'appelant, 1000 sont journalisés, le code reste `KERNEL_HTTP_<statut>` (`KERNEL_UNEXPECTED_RESPONSE` pour un 2xx inattendu). **Script** : téléchargement dans un fichier temporaire, `--fail`, reprises, contrôle du contenu, résumé des opérations ajoutées ou retirées avant remplacement (l'ancien écrivait directement dans `openapi.json` : un délai dépassé le laissait tronqué). **Spec rafraîchie** (Kernel dev) : 2179 → 2208 opérations (+29 : livreurs, livraisons). **auth-controller** : le Kernel expose 36 opérations `/api/auth/*`, le Core en relayait 26 ; les 10 manquantes sont ajoutées sous `/api/v1/auth/*` (`change-password`, `identity-migration/{challenge,confirm}`, `me/memberships`, `me/workspaces`, `me/spaces`, `me/spaces/{tenantId}` en DELETE, `…/deletion-challenge`, `mfa/disable/challenge`, `users/{userId}/mfa-exemption`), avec un test qui compare le contrôleur à `openapi.json`. |
| 2026-12-14 | « Je veux que tu corriges tous les 5 défauts sur la branche main puis que tu reprennes les flux restants quand le core redémare tout en vérifiant les nouveaux correctifs !! » (réponse à la liste des 5 défauts du test en conditions réelles) | **Corrigés** : (1) livreur d'un autre espace — `resolveActorIdForDeliveryPerson`, statut Go du livreur (`fromCore`), liste/livraisons actives/volume du livreur lus tous espaces confondus, liste du livreur réservée au livreur ou au personnel ; (2) `GET /api/v1/tenants/*/deliveries/track/*` rendu public (D-137) ; (3) `X-Client-Id` non UUID (identifiant de plateforme) ignoré sur `select`/cancel, le client est l'utilisateur du jeton ; (5) code de suivi dans la création/liste des annonces et la livraison Go, code saisi en minuscules accepté ; durcissement de `customToDomain`. **Non corrigé faute de preuve** : (4) cloche, `GET /api/notifications/inbox` du Kernel répond 401 au jeton utilisateur — voir le rapport. |
| 2026-12-14 | « Le core a redémarré(mais vérifie), reprends les flux restants tout en vérifiant ce qui a été corrigé et déployé. » (après le correctif des 5 défauts) | **Vérifié en ligne** : défauts 1, 2, 3 et 5 corrigés (liste du livreur, suivi public avec code en minuscules, `select` du Core, code de suivi dans les DTO, garde d'accès de la liste du livreur) ; défaut 4 (cloche) toujours en 502. **Nouveaux écarts corrigés** : chat de négociation inter-espaces (404 pour le livreur), validation `TntValidationException` en 422 au lieu de 500. **Constatés, non corrigés** : suivi `GET /api/v1/deliveries/tracking/announcement/{id}` en 400 « Id must not be null » pour une livraison d'annonce sans besoin et en 404 pour le livreur d'un autre espace ; `TNT_PAYMENTS_PLATFORM_WALLET_ID` absent du serveur (paiement 503) ; une livraison créée par la route `select` du Core n'a pas de ligne Go et ne peut être annulée que par un rôle CLIENT/AGENCY_MANAGER/TNT_ADMIN. |
| 2026-12-14 | « Oui corrige le suivi par annonce puis je push. Corriges absolument tout ce qui dérange sans rien laissés. Pour le wallet c'est quoi ce problème de PLATFORM_WALLET_NOT_CONFIGURED. précisément ? Il faut savoir que un compte kernel dispose de deux adresse mail (celle en @yowyob.com et un recoveryEmail du style @gmail.com ou @yahoo.fr et c'est lui le recoveryEmail qui reçoit éffectivement l'email dans la boîte de notification donc il faut arranger cela partout dans le core où il y a enovie de notifications mail). Du coup non je n'ai pas reçu les codes dans ma boîte mail, la cloche du frontend client ne montre rien du tout pourtant il est en local et démaré mais bien connecté au core en ligne. Vu que l'un de mes compte avec lequel tu es connecté est TNT_ADMIN utilise le pour supprimer la livraison A. » puis « Fais que les codes soient aussi envoyer par email !! » puis « Et les codes doivent aussi être envoyé par notification IN_APP aux personnes concernées. » | **Faits** : cloche en 502 = le Kernel répond 401 quand `X-Tenant-Id` (tenant système de notification) n'est pas le tenant du jeton de l'utilisateur (prouvé sur kernel-core-dev : 200 sans en-tête ou avec le tenant du jeton, 401 avec le tenant système) → la lecture et le marquage « lu » de l'inbox n'envoient plus d'en-tête de tenant. Courriels : l'adresse de lecture est le `recoveryEmail` du compte Kernel (`KernelUserAccount.mailbox()`) — accueil de profil, alerte TNT_ADMIN (déjà) et codes de remise l'utilisent ; une adresse provisoire `@gofp.provisioned` n'est jamais un destinataire ; le Kernel ne donne pas l'adresse d'un tiers, donc seul l'appelant est joignable. **Codes de remise** : à l'élection du livreur (annonce directe ou besoin Go), le propriétaire reçoit les deux codes en notification in-app (jamais en push) et par courriel (`notify.gofp.handover.codes`, fr/en, `i18n-008`). **Suivi par annonce** : une livraison d'annonce sans besoin Go lit les adresses de l'annonce, dans le tenant de l'annonce. **Annulation par un administrateur** : D-178 limite les écritures d'un TNT_ADMIN au tenant de son jeton ; une route dédiée, étroite et auditée `POST /api/v1/admin/deliveries/{id}/cancel?reason=` (D-201) permet d'annuler une livraison de n'importe quel tenant. **PLATFORM_WALLET_NOT_CONFIGURED** : configuration serveur `TNT_PAYMENTS_PLATFORM_WALLET_ID` (identifiant d'un portefeuille Kernel de la plateforme) absente. |
| 2026-12-14 | « D'abord concernant les notifications je veux que tu migres tout ce qui est «Pas encore migrés vers cette couche» que tu as cité, sachant bien sûr que l'on doit éviter au maximum le gaspillage de resources. Concernant « Administration TNT_ADMIN» je veux que tu implémentes et teste tout ce que tu as cité comme «Non implémenté, seulement spécifié». Maintenant concernant «Multi-tenant» je veux que l'on fasses toute la migration avec test complet pour la plateforme «Go-Freelancer» d'abord !! Aussi il faudra penser à mettre à jour le fichier secrets-plateformes/env-serveur-corrige.env avec la variable TNT_PAYMENTS_PLATFORM_WALLET_ID= vide pour que j'envoi le fichier actualisé à Savio, il mettre la valeur lui même. » | **Notifications** : séquestre, incidents, litiges, matching, évaluations et alertes TNT_ADMIN passent par la couche multi-canal, avec dédoublonnage et sans courriel de masse (D-206). **Admin** : lacunes L3–L11 implémentées (D-207). **Multi-tenant Go** : migration vers le périmètre marché (D-208). **Env** : `TNT_PAYMENTS_PLATFORM_WALLET_ID=` ajoutée vide, à renseigner par Savio. |
| 2026-12-14 | « Je veux que tu utilises éfficacement tous les canaux de notifications du kernel pour l'envoie de notifications [EMAIL/SMTP, SMS/TWILIO, WHATSAPP/META_WHATSAPP, PUSH/FIREBASE, WEBSOCKET, IN_APP] » ; « Aussi j'aimerais que l'on fasse une analyse sur la pertinence du multi-tenant par plateformes de TiiBnTick(Go-Freelancer, POINT, AGENCY). Car en effet je penses que le multi-tenant n'est pas pertinent pour Go-Freelancer(car ici tout est indépendant et sans organisation) mais l'est dans une certaine mesure pour AGENCY et POINT car chaque agence ou point relais est une organisation. analysons cela afin de voir ce qu'il en ressort. Maintenant pour l'administrateur je pense que pour tout ce qui reste hors organisation dans TiiBntick il doit pouvoir l'administrer et même supprimer peu importe le tenant. De plus je veux que l'on fasses un audit de tout les endpoints(capacités d'actions) de TNT_ADMIN existant afin de voir tout ce qui manque et l'ajouté puis l'implémenté, sans oublier d'utiliser et mettre à jour le fichier /docs/plateforme-administration/specifications.md avec tout ce qui concerne l'administrateur et donc pour la plateforme d'administration même ce qui a été oublier il faut tout ajouté car ce fichier sera utiliser comme base pour construire le frontend de la plateforme d'administration. Donc voyons encore cela !! Et puis concernant les paiements externes as tu lus le fichier external-payment-integration.md ? Et si pertinent pour TiiBntick il faudra l'intégrer en suivant scupuleusement le flux décrit dansle fichier dans ce cas. » puis « Ajouter aussi PUSH intelligement !! », « Étudie aussi bien les canaux WEBSOCKET et SMS pour partout où pertinent. », « Et même WHATSAPP !! » | **Canaux** : couche unique `INotifyUserUseCase` (genres LIVE/INFO/IMPORTANT/CRITICAL/SECRET, `ChannelPlan` réglable `tnt.notify.channels.*`), push intelligent (sauté si la personne est active, texte neutre pour un secret), WhatsApp avec repli SMS pour le critique, destinataire du colis sans compte joint par adresse seule — voir [canaux-notification-kernel.md](../architecture/chantiers/canaux-notification-kernel.md) (D-202). **Multi-tenant** : analyse versionnée, décisions à prendre listées — [analyse-multitenant-par-plateforme.md](../architecture/chantiers/analyse-multitenant-par-plateforme.md) (D-203). **Administration du marché** : routes `/api/v1/admin/**` inter-tenants pour tout ce qui est hors organisation (D-204), spec mise à jour. **yy-pay** : analysé, non intégré tant que les prérequis métier manquent (D-205). |
| 2026-12-15 | « Je veux que tu remettes le travail de la branche feat/incident-support-queue-listing sur main et que tu résolves la partie non résolues mentionnés dans le texte suivant directement sur main » (le texte : liste des incidents sans agence pour `incident:manage`, et lacune de la modération de la place de marché pour la session d'un administrateur) puis « Avec absolument tous les endpoints manquants et mets à jour la spécification de la plateforme d'administration quand nécessaire. » | **Faits** : la branche (2 commits) est remise sur `main` en avance rapide. Modération de la place de marché : routes `/api/v1/platform/market/**` derrière la chaîne du client de plateforme, qui ignore le jeton d'un administrateur (500). Livrés sous `/api/v1/admin/market/**` (`TNT_ADMIN`, chaîne JWT) : annonces, avis, offres, campagnes, commandes, contrats, devis, indicateurs (37 routes), `tenantId` optionnel (inter-tenant étroit et audité), motif obligatoire, journal immuable avec statut précédent/nouveau. Spec : 2.4, 7.3 ter, 7.4. Aucune question formelle posée. |
| 2026-12-15 | « Quand le core aura redémarré avec le correctifs vérifie directement !! » · « Pourquoi ne pas refaire comme avec le siccès du 21 novembre ? » · « sera difficile à mettre en place, regardes si une autre solution est possible car Savio me dit que je n'ai pas besoin d'organisation pour envoyer des notifications et aussimême la plateformes KSM réussi à m'envoyer des notifications email même lorsque je ne suis pas connecté !! » | **Faits** (sonde `POST /api/v1/admin/notifications/probe`, Kernel de production) : clé d'API + tenant + organisation → 403 `ACCESS_DENIED` (droits insuffisants) ; sans organisation → 400 `ORGANIZATION_CONTEXT_REQUIRED` ; sans tenant → 400 `TENANT_CONTEXT_REQUIRED` ; compte de service + `X-Tenant-Id` ≠ tenant de son jeton → 401. Le Kernel exige donc l'organisation. Reste à obtenir de Savio : la permission du client `tibntick-backend` ou l'organisation du compte de service. |
| 2026-12-16 | « Les codes de suivi c'est pour les colis où les livraisons ? » · « Est ce que un système de chat est implémenté dans le core ? » | Réponses données : le code de suivi appartient au **colis** (D-136) ; le chat n'existait que pour la négociation Go (`gofp_negotiation_messages`). |
| 2026-12-16 | « Je veux que tu fasses les modifications nécessaire conforme à ce qui est demandé dans le ficher demandes-core-admin-2026-12-16.md sauf la section «Hors Core» qui ne te concerne pas. » · « Ensuite que tu me produises le la réponse à cette demande !! » | P0-1, P0-2, P1-3, P1-4, P1-5, P2-6 faits ; réponse écrite dans `echanges-core-admin/reponse-core-admin-2026-12-16.md` ; spec : 7.3 quinquies. |
| 2026-12-16 | « Le défaut Agency il faut le laisser de côte c'est le dev responsable de Agency qui sait comment gérer cela et si c'est lui qui sait si c'est même un défaut réelemment !! » | P2-7 **non traité** ; aucun code d'Agency touché ; le « constat de sécurité » de la spec (7.3 quater, 7.4) est reformulé en simple relevé laissé au développeur d'Agency. |
| 2026-12-16 | « Tout sur la même branche dédié. » · « Ensuite voici aussi les deux autres tâches à analyser, réaliser puis tester éfficacement sur le core toujours sur la même branche que le travail de la demande au core(il faudra donc renommer la branche éfficacement suite à cet ajout de travail). Les tâches: -> Il faudra s'assurer que dans le core le multi-tenant ne concerne plus les fonctions métiers Go-Freelancer et donc que les livraisons se font problème de tenant. -> Je veux même que pour le chat(dans tnt-go-freelancer-point-back-core) que l'on déplace cela et crée tout un module tnt-chat-core complètement fonctionnel avec tout le métier possible lié à un système de chat et là les différents coreBackend utiliseront juste le chat en question en fonction de leur nécessité. De façon à ce que par la suite l'on puisse intégrer et utiliser un service de chat externe(quand disponible) sans problème » | Branche `feat/core-admin-requests-go-tenantless-chat-core-2026-12-16`. Go retrouve ses lignes par identifiant, sans tenant (D-208, `analyse-multitenant-par-plateforme.md` §9). Nouveau module `tnt-chat-core` (L3) ; le chat de Go en est un contexte (`NEGOTIATION`) ; service externe = `ChatProviderPort`/`ChatStore`. |
| 2026-12-16 | « Je veux système de chat ultra complet !! » · « Ne t'arrêtes pas avant la fin complète de toutes les tâches !! » | Chat : pièces jointes (références), réponses, modification, réactions, épingles, accusés de lecture, saisie en cours, SSE, muet, archivage, blocage, signalement + arbitrage, limite de débit, messages système, filtre de contenu, recherche, pagination, modération administrateur, statistiques. Spec 7.3 quinquies. |
| 2026-12-16 | « Tu as mis dans livré ceci: Go-Freelancer sans tenant : annonces, réponses, livraisons et litiges sont retrouvés par leur identifiant, sans dépendre du tenant de la requête (ef9cce04). quant est il des disputes ? » · « Et pour les incidents ? » | Constat honnête : `ef9cce04` n'avait rendu sans tenant que la **vérification de participation** de Go aux litiges ; les routes et le stockage de `tnt-dispute-core`, et tout `tnt-incident-core`, restaient limités au tenant du jeton. Question posée au mainteneur (D-210). |
| 2026-12-16 | « Oui, traite litiges et incidents ensemble je voudrais que du point de vu Go-Freelancer que ce soit gérer sans le moindre concept multi-tenant. » · « Toujours sur la même branche !! » | Réponse à D-210 : option 1, litiges et incidents ensemble, sur la même branche. Voir D-210. |
| 2026-12-19 | « Je veux que tu fasses ton maximum pour résoudre ceci sachant que nous n'avons pas accès à la base de données en ligne et aux logs du cre en ligne » (diagnostic de l'erreur 500 « executeMany; bad SQL grammar [INSERT INTO "tnt_parcels" …] » à la création d'un colis depuis le frontend Go) · « Sâches que désormais tu peux utiliser gh dans le respect de mes consignes […] » · « Ensuite nous reviendrons sur la pertinence du tenant système. » | Branche `fix/parcel-insert-schema-repair-and-db-diagnostics`. Cause démontrée en local : le pilote R2DBC traduit aussi une valeur trop longue (SQLSTATE 22001) en « bad SQL grammar » ; le frontend envoie la photo du colis en data URL dans `photo_url VARCHAR(1000)`. Correctifs : colonnes `photo_url` et `delivery_needs.signature_url` passées en TEXT, changeset de réparation idempotent des colonnes de `tnt_parcels`, SQLSTATE dans la réponse 500 et cause PostgreSQL journalisée (exposée au client seulement avec `tnt.diagnostics.expose-database-cause`). Voir `docs/deploy/diagnostic-creation-colis-500.md`. Le chantier « tenant système » (usages à retirer, ordre et effort) reste à décider : aucune option n'a encore été choisie. |
| 2026-12-19 | « […] hier j'ai causé avec Savio concernant l'architecture du système de Yowyob dans le kernel-core et il m'a dit que en réalité il y a un seul tenant qui est le « 11111111-1111-1111-1111-111111111111 » dans lequel doivent normalement se trouver tous les utilisateur après avoir créer leur compte sur Yowyob ONE ID ensuite seulement un utilisateur peut demander à avoir son propre espace […] dans lesquel il pourra créer ses organisations s'abonner à différents service pour ces organisations […]. De plus les applications comme (TiiBnTick, Fleetman, KSM, RidnGo) sont juste comme une couche au dessus pour fournir les services à la demande pour les utilisateurs en fonctions de leurs contexte d'abonnement. Donc lui et moi avons convenu que je doit ramener l'usage du tenant système à l'obtention du « Premier administrateur » uniquement et que on delà de ça le tenant système ne doit plus servir à absolument rien dans TiiBnTick. Je dois aussi construire le catalogue de tous les rôles utilisés par TiiBntick et pour chaque rôle donné toutes les permissions qu'il autorise. Analyses tout ceci et poses moi toutes tes questions […] Surtout n'oublie pas que l'on pars désormais du principe que tous les utilisateuir sont dans le tenant unique « 11111111-1111-1111-1111-111111111111 ». Et structures donc à la fin tout ce qui devra être fais sur le core !! » · « On veut retirer complètement le tenant système de l'application,donc agis dans ce sens là même pour le premier administrateur qui sera désormais identifier conformément à mon choix pour la question précédente. » (en réponse à D-212) | Questions D-211 à D-218 ; plan dans `docs/architecture/chantiers/tenant-unique-et-catalogue-des-roles.md`. Analyse et plan seulement : aucun code de ce chantier n'est écrit. |
| 2026-12-20 | « Le serveur utilise actuellement comme valeur tenant système(TNT_SYSTEM_TENANT_ID) : fbd90da6-* Pas besoin d'essayer de récupérer des données de fbd90da6 pour les migrer dans 11111111-... n'oublie pas que nous sommes toujours en test donc on se passer de ces donner là. Désormais le core doit démarer sans tenant système (TNT_SYSTEM_TENANT_ID qui est même à supprimer des .env car plus utile par contre garder une ancienne version .env du core dans secrets-plateformes avant de créer la version actualisé). Donc mets à jour tout ce qu'il faut ainsi que le plan de travail du chantier !! » · « Voici la liste de départs des UUIDs admin, ont pourras augmenté après mais maintenat restons d'abord sur ça » · « Les UUID à mettre comme admin dans le fichier .env actualisé à envoyer à Savio » · « C'est le fichier : env-serveur-tiibntick-core.env » | Clôt D-212 : valeur serveur connue (`fbd90da6-…`), **aucune migration de données** (données de test abandonnées) ; le lot L5 est supprimé du plan. Le Core doit démarrer **sans** `TNT_SYSTEM_TENANT_ID` (supprimée des fichiers d'environnement du serveur et du modèle remis à l'infra ; l'ancienne version du `.env` serveur est conservée datée dans `secrets-plateformes`). Variables du nouvel environnement : `TNT_PLATFORM_TENANT_ID` (D-216) et `TNT_FIRST_ADMIN_USER_IDS` (D-215, deux comptes ; la liste n'est écrite que dans les fichiers d'environnement, jamais dans le dépôt). Plan : `docs/architecture/chantiers/tenant-unique-et-catalogue-des-roles.md`. |
| 2026-12-20 | « Il faut savoir que les espaces sont isolés entre eux et qu'ils sont tous placés au même niveau côte à côte dans le tenant 11111111-1111-1111-1111-111111111111, donc ce tenant contient tous les espaces crées dans le kernel-core. Puis je veux que tu enchaines sur tous les lots du chantiers jusqu'à la fin complète de tous les lots du chantier avec tests complèt sans t'arrêtes et le tout sur une même branche prise sur la main à jour après vérification sur le dépôt distant. » | Conséquence : le `tid` du jeton est toujours le tenant unique ; l'isolation entre espaces ne passe plus par le tenant mais par la **portée** (identifiants d'organisation, d'agence ou d'espace). Détail dans `docs/architecture/chantiers/tenant-unique-et-catalogue-des-roles.md` § 1. Chantier exécuté sur la branche `feat/unique-tenant-no-system-tenant`. |
| 2026-12-20 | « J'aimerais que tu traites sur la même branche absolument tous les écarts constatés pour les rôles jusqu'à la fin complète. Puis mets à jour le fichier analyse-multitenant-par-plateforme.md avec ce que je viens de te dire concernant le tenant unique, les espaces et autres puis on reviendra sur la pertinence multi-tenant particulièrement pour la plateforme POINT RELAIS !! » |
| 2026-12-20 | « Analyses bien et traites les 2 permissions exigées mais non déclarées : gofp-admin:read et gofp-admin:manage. car ils peuvent même être inutile ou redondant !! » |
| 2026-12-20 | « Répertori bien toutes les permissions que tu supprimera dans un fichier !! » |
| 2026-12-20 | « Je veux que l'on traites aussi ceci et toujours sur la même branche : 1. 15 permissions déclarées mais appliquées nulle part : les retirer ou les appliquer sur les routes ouvertes. Je les ai gardées comme vocabulaire documenté, car les appliquer exclurait les comptes sans rôle TNT. 2. SUPPORT_AGENT : il n'a pas les routes KYC et modération, qui restent donc réservées à l'administrateur. 3. Routes des hubs relais : elles ne sont pas alignées avec relay:* dans HubRelaisService. 4. Routes freelancer-org réservées au propriétaire : il manque un contrôle de propriété. » |
| 2026-12-21 | « Voici un essaie de clarification à tes questions, analyse ceci et poses moi des questions où tu es perdu: Ici quand on parle d'agence c'est un peu comme une agence de voyage qui est en réalité une entreprise de voyage avec plusieurs surcursalles(communément dis agence de: Biyem-assi, Tongolo, Carrière, ....) donc c'est cette surcursalle qui représente un bien AGENCY_HUB qui est une instance fonctionnelle de l'entreprise de voyage elle n'a donc rien à voir avec un point relais(de la plateforme TiiBnTick POINT) vu que les agences fonctionnent autrement par rapport à un point relais de la plateforme TiiBnTick POINT. » |
| 2026-12-21 | « Le petiti problème c'est que je peux mettre le code sur la main qui déclenche un déploiement automatique mais par contre je n'ai pas accès au serveur pour changer le .env et de plus les anciens admins propriétaires système sont transformé en admins ordinaires(ASIGNED) mais pas supprimer onc j'aurais toujours un accès admin du coup je voudrais que l'on mette sur pieds un mécanisme pour que le démarrage suite à mon merge sur main n'échoue pas avec l'ancien .env encore sur le serveur notament toléré encore TNT_SYSTEM_TENANT_ID dans le .env du serveur même s'il n'est plus utilisé et mettre en dur TNT_PLATFORM_TENANT_ID dans le code (si c'est le code si c'est le seul moyen) sans compremettre la sécurité. Ne fais pas de push mais juste les modifications nécessaire sur la même branche !! » |
| 2026-12-21 | « On ne peux pas crée d'organisation kernel sans crée d'espace kernel, de même on ne peux crée agence kernel sans crée d'organisation kernel. Aussi on peux avoir plusieurs organisations kernel dans un même espace kernel et plusieurs agences kernel dans une même organisation kernel. Donc analyse cela et reviens sur la pertinence du multi-tenant de POINT afin que l'on trouve à quel concept kernel rattaché un point relais POINT de TiiBnTick. Pour TiiBnTick POINT on pourrais voir une organisation kernel comme le réseaux de point relais POINT appartenant à un utilisateur et une agence kernel comme chaque point relais POINT de cet utilisateur. // Concernant le lien jeton / succursale il faut résoudre ça éfficacement en gardant l'identifiant d'une agence kernel sur les lignes concernée côté TiiBnTick. // Et pour Séparer les permissions je préfère que l'on garde tout tel quel maintenant. Et la création d'un point relais d'agence doit aussi crée une ligne côté geo-core pour qu'il puisse être retrouvé mais la gestion de ces points relais d'agences reste toujours côté TiiBnTick agency. » |
| 2026-12-21 | « Nous devons intégrer pleinement les services cartographiques (Yowyob Location & Maps Platform, swagger: https://map.yowyob.com/swagger-ui/index.html, un guide se trouve dans /home/nk/Documents/4GI/STAGE-4GI/LOCATION-MAP/GUIDE_MAAS […]) dans le frontend de Go et de POINT partout où c'est nécessaire ou partout où c'est demandé. Analyes aussi Yowyob Location & Maps Platform pour voir ce qu'il en récupérer pour le frontend Go d'abord on analysera éfficacement afin de voir si dans la mesure où on doit utiliser un SDK c'est celui typescript ou celui en java on devra utiliser sachant que Yowyob Location & Maps Platform est un service Yowyob et que c'est le client-id kernel « tibntick-backend » de tiibntick-core qui est autorisé a utilisé ce service on analysera aussi dans quel module unique de la couche coreBackend devra t on mettre ce qu'il faut mettre dans le core pour que tout soit fonctionnel suite au choix entre LE sdk JAVA OU TYPESCRIPT. » · « On utilise pas le compte de service mais celui de l'utilisateur connecté !! » → analyse : [architecture/chantiers/cartographie-maas-analyse.md](../architecture/chantiers/cartographie-maas-analyse.md) |
| 2026-12-21 | « Expliques bien les questions suivantes: Tuiles relayées par le Core (le quota de 1000 requêtes par minute devient partagé) ou sessions de tuiles (le navigateur appelle MAAS avec un jeton de 5 minutes lié à l'origine) ? - Publier le SDK Java dans le registre GitLab, ou prendre un adaptateur WebClient ? Et pour le quota comme je l'ai dit c'est un service Yowyob, donc c'est savio qui modifie les quotas !! » → explications données ; quotas et confirmations à demander à Savio : [architecture/chantiers/cartographie-maas-analyse.md](../architecture/chantiers/cartographie-maas-analyse.md) § 6 |
| 2026-12-21 | « Dans la même branche de depuis là !! » · « Pour POINT je veux que tu retraivailles même le design de l'interface complète et de la landing page avec animations(caractérisant la logique méyier fourni par la plateforme POINT, animations de transition et de changements d'états de différente entité) avec Motion, informations descriptives et tous les reste comme pour le frontend de Go. Utiliser le skill d'interface de console construit en se basant sur Entry Frontend TiiBnTick pour éffectuer une refonte complète du Frontend de POINT afin que tout soit uniformiser même au niveau des couleurs de TiiBnTick pas de couleurs par plateforme mais un lot de couleurs unique pour TiiBnTick et toutes ces plateformes donc aligner aussi le frontend de POINT avec celui de Go côté couleur et ajouter ce manque ou corriger ce qui n'est pas compatible acr un veux aussi un très bon effet visuel. » | Pas de nouvelle branche : tout reste sur la branche en cours (Core `feat/unique-tenant-no-system-tenant`, frontends Go et POINT sur `main`), commits locaux, rien poussé. Refonte complète du frontend POINT sur le jeu de couleurs et les composants uniques de TiiBnTick (mêmes jetons que Go et Entry, clair et sombre, plus aucune couleur propre à une plateforme), landing animée avec Motion (états du colis, de la candidature et du point), console et états animés, textes descriptifs, français et anglais. Aucun besoin côté Core ni côté administration créé par cette directive. Détail : commit `4fb4e79` du dépôt TiiBnTick-RelayPoint-Frontend. |
| 2026-12-24 | « Je viens de lancer le frontend de POINT je je vois que en cliquant sur l'un des onglets de la sidebar de gauche la page correspondante ne s'ouvre pas et de plus tu n'as pas fais ceci: Un boutton de toggle pour les sidebar de gauche afin que l'on puisse tout masqué et ne voir que les icônes ou tout déroulé et voir aussi les noms des onglets pour tous les frontend sur lesquels je travaille(Go, POINT, Market, Link). Vérifies et arranges cela pour tous les frontend sauf LINK. » | D-255 : onglets de POINT réparés ; menu latéral repliable dans Go, POINT et Market. |
| 2026-12-24 | « Aussi assures ttoi d'abord réelement terminé tous les lots sans rien laisser !! » · « On continues toutes les modifications sur les mêmes branches !! » · « Sur la même branche de mise à jour !! » | Aucun nouvel écart laissé ouvert sans être écrit ; Core sur `feat/maj-reseau-link-covoiturage-hors-ligne`, frontends sur `main`. |
| 2026-12-24 | « Puis mets aussi à jour les deux fichiers des permissions et rôles avec les nouveaux suites aux mises à jour puis affiches aussi les scripts pour ajouter ajouter cela sur la plateforme technique comme nous avons fais hier !! » | D-255 : comparaison code ↔ 99 permissions / 15 rôles déclarés : rien de nouveau à saisir ; catalogue régénéré (routes seulement). |
| 2026-12-24 | « Si ce n'est pas déjà le cas, fais ceci: Pour LINK construire aussi des couches de vu par organisation kernel et par agence kernel ici tout le monde peut voir tout(les utilisateurs de ce contexte d'organisation où d'agences) le monde dans l'organisation ou l'agence kernel sur la carte !! » | D-255 : deux couches « Mon organisation » / « Mon agence » (Core + Link). |
| 2026-12-24 | « Les adresses de retour de LINK sont déjà sur le serveur. Traitons aussi le cas du chiffrement des preuves hors ligne poses moi les questions qu'il faut !! Et aussi concernant les onglets de la sidebar de gauche quand je clique dessus la page correspondante ne s'ouvre toujours pas !! » | D-256 : trois questions posées sur le chiffrement des preuves ; adresses de retour de Link considérées comme déclarées ; onglets de POINT : cas du compte sans point relais corrigé. |
| 2026-12-24 | « Pour les permissions et rôles je veux les scripts qui vont me permettre d'ajouter uniquement les nouvelles permissions et nouveaux rôles !! » | D-256 : générateur de delta `generer-delta.py` (hors dépôt, dossier `saisie-yowyob/`) ; delta du jour : vide. |
| 2026-12-24 | « Comment est représenter et identifier(par quoi ? et où ?) un utilisateur dans tiibntick-core et comment est il relié à ces différentes instances dans les plateformes de TiiBnTick ? » puis « …tout utilisateur kernel présent sur TiiBnTick doit avoir un identifiant unique indépendant de ces profils TiiBnTick ou bien le userId suffit ? » | D-257 : constat d'identité (clé de personne = `sub`, ambiguïté avec le claim `actor`). |
| 2026-12-24 | « Je veux que l'on pense et analyses éfficecement ceci et son impact dans le code pour une mise en place complète et fonctionnelle : […] une sorte de tnt_user pour centraliser tout cela avec user_id comme clé primaire. Tout ceci est a analysé, architecturé et bien structuré. Il y a aussi ceci que nous devons traiter et trancher si nécessaire : actorId […] Pas de modification de code pour le moment juste un étude et analyse !! » | D-257 : étude sans code ; document `tnt-user-architecture-cible.md`. |
| 2026-12-24 | « Bien penser tout cela afin que ce soit bien structuré et architecturé autour de tnt_user !! » | D-257 : architecture cible complète rédigée (modèle, données, hexagonal, éligibilité, événements, API, lots). |
| 2026-12-24 | « Utilises le mot de pase pour te connecter et tout voir directement !! » (après la remise d'un compte de test du Kernel de dev ; le mot de passe et le code MFA ne sont enregistrés nulle part) | D-258 : connexion réelle au Kernel de dev par le BFF de Go, lecture de la forme du jeton (noms de claims et égalités seulement, jamais de valeur). |
| 2026-12-24 | « Pour ceci dans le lot 1 : A2 — Environ 40 sites lisent l'id du claim actor […] Étape A (actorId = sub), puis étape B (remplacer par userId(), règle ArchUnit). L1 — je veux que tu remplaces directement par userId() quand on commenceras le travail. Qu'en penses tu ? » | D-259 : Q12 répondue dans le sens « étape B directement » ; avis de l'assistant donné (voir l'entrée). |
| 2026-12-24 | « Oui, ajoute kernel_actor_id dans tnt_user dès le départ. Pas de modification pour le moment. » | D-260 : `kernel_actor_id` inscrit dans le modèle de `tnt_user` dès la première version ; aucun code modifié. |
| 2026-12-24 | « Que reste t il décider ? » | D-261 : liste des décisions restantes de l'étude `tnt_user` (Q2, Q3, Q4, Q6, Q7, Q8, Q9 ; Q13 externe). |
| 2026-12-24 | « Q1 et Q5 oui, Q10 non, Q11 oui. Pour le reste je veux que l'on décide de tout tout de suite, poses moi les questions avec propositions de réponses et recommendations afin que je choisisse. Je veux des propositions bien détaillées. » | D-261 : Q1, Q5, Q10, Q11 tranchées ; les autres questions posées avec options détaillées. |
| 2026-12-24 | « Analyses bien ceci: Pour la demande de validation d'identité pour les livreurs avant de pouvoir commencer à faire des livraisons, fais cela de telle sorte que l'obligation activer(pour tous les profils livreurs d'un coup pas par livreur) par l'administrateur depuis la plateforme d'administration par contre je veux que l'obligation de validation d'identité pour pouvoir livrer ne soit pas obligatoire par défaut sur la plateforme pour tous les livreurs dès la première connexion avec profils livreurs. » (réponse libre à Q15, reçue aussi en cours de tour) | D-263 : l'identité pour livrer devient un interrupteur d'administration global, désactivé par défaut. |
| 2026-12-24 | « Vérifier le bon fonctionnement des notifications et tout le cablage qu'il faut autour de plus savio m'a confirmé que certains endpoints de notifications ne demandent pas d'organisation ni d'espace spécifique pour envoyer les notifications détermine les afin que l'on les utilise où c'est nécessaire car je veux que l'envoie de notifications dans TiiBnTick via les différents canaux retenus soit pleinement fonctionnnel. De plus pour les notifications automatique envoyer par TiiBnTick fais tout ce qui est nécessaire pour que ce soit fonctionnel. Aussi il faut savoir que tous les workflow métier de TiiBnTick qui nécessitent l'envoie de notification doivent réelement envoyer la notification. » | D-264 : chantier notifications ouvert (vérification, endpoints Kernel sans organisation ni espace, notifications automatiques, workflows métier). |
| 2026-12-24 | « je veux aussi que tu mettes en place un très bon et puissant système pour l'envoie de notifications automatique de TiiBnTick. Ajoutes ceci dans le travail à faire. Pas de modifications pour le moment !! » | D-265 : le système d'envoi automatique est ajouté au plan de travail ; aucun code modifié. |
| 2026-12-24 | « Maintenant concernant le nom de tnt_user quand dis tu ? » | D-265 : avis rendu sur le nom (Q5 déjà répondue « oui »). |
| 2026-12-24 | « Bon laissons d'abord ce problème de notifications de côté et avancons plus tôt sur ceci : Maintenant fais en sorte que pour les codes de retraits et dépôts d'un colis que l'utilisateur concerné par le colis et disposant de l'un des deux codes(un utilisateur qui intervient soit à un dépôt soit à un retrait) qui doit l'envoyer à l'autre personnes qui doit l'utiliser pour vérifier puisse ce faire(l'envoie du code d'un acteur à l'autre) directement dans la plateforme concerné par le système de chat et les codes de retraits, dépôts des colis. Il me semble que ceci concerne à la fois GO et POINT » puis « Ajpoutes cela dans les lots de travail en réaliser en attente !! » | D-266 : lot LA-1 ajouté à la liste des lots en attente ; notifications (LA-2) mises de côté ; aucun code modifié. |
| 2026-12-24 | « je ne demande pas d'asouplir les règles. En fait revenons plus en profondeur dans ce concept de code de retrait et de dépôt et dis moi ce que c'est concrètement et ce que cela fait !! » | D-267 : aucun assouplissement des règles de lecture des codes ; explication du concept donnée au mainteneur avant toute conception de LA-1. |
| 2026-12-24 | « Il faudra aussi  décider de la création d'un code de dépôt et de retrait au relais. » | D-268 : décision ajoutée aux lots en attente (LA-1bis), à trancher avant LA-1 ; aucun code modifié. |
| 2026-12-24 | « Peut on faire de telle sorte que le code de livraison soit uniquement pour le récepteur final qui doit récupérer le colis tant dis qu'un système  de code(retrait, dépôt) est mis en place pour les points relais où passe le colis. » (réponse libre à la question « Retrait relais ») | D-269 : code de livraison réservé au récepteur final ; codes de dépôt et de sortie pour les relais traversés (confirmé en D-271). |
| 2026-12-24 | « Non pour le moment ne pousse rien, le moment venu je te dirai quoi faire !! » (réponse à la question « Poussée ») | D-271 : rien n'est poussé ; le mainteneur donnera l'ordre. |
| 2026-12-24 | « On ne travaille qu'avec les personnes qui utilisent TiiBnTick et qui s'y sont donc déjà connecté de plus on c'est que lorsque quelqu'un utilise TiiBnTick, TiiBnTick garde son identifiant kernel donc on peux gérer cela côté TiiBnTick sans problème fais les analyses qu'il faut afin que tous les mécanismes nécessaires soient mis sur pieds quand on commencera l'implémentation. » (réponse libre à « Kernel Q13 ») | D-272 : pas de demande au Kernel ; l'identifiant d'acteur est géré côté TiiBnTick ; mécanismes analysés dans l'étude `tnt_user` (section 16). |
| 2026-12-24 | « Pour le notifications penses aussi aux notifications PUSH et IN_APP » | D-273 : PUSH et IN_APP explicitement dans le périmètre du chantier notifications (plan, section 4.6). |
| 2026-12-25 | « le frais de changement n'est pas statique mais dynamique en fonction de la distance augmenté et de l'etat de la route pour aller au nouveau lieu !! » | D-342 : le frais d'un changement de lieu (adresse ou point relais) après la collecte est calculé sur le détour réel (kilomètres en plus, état de la route), pas un montant fixe. |
| 2026-12-25 | « Garde Link en authentifié suffit, continue le reste » | D-347 : les routes Link (hors administration `gofp-admin:manage` et `delivery:relay-handoff`) restent protégées par l'authentification seule ; aucune permission ni aucun rôle propre à Link n'est créé. |
| 2026-12-25 | « Silence jusqu'à la révélation (Recommandé) » / « Oui, 30 par minute et par utilisateur (Recommandé) » | D-348 et D-349 : surprise discrète silencieuse pour le destinataire jusqu'à la révélation ; plafond de 30 devis et renvois de code par minute et par utilisateur. |
| 2026-12-25 | « je valide tout D-280 à D-352 » | D-353 : toutes les décisions par défaut de l'assistant des entrées D-280 à D-352 sont confirmées par le mainteneur. |
| 2026-12-25 | « Maintenant je veux en fait que tu fasses quelque chose, je veux que tu analyses tout le dépôt du core en profondeur afin d'en resortir tous les problème d'architecture, d'ingénieurie logicielle, de qualité de code car je veux que ce dépôt soit de très bonne qualité, mais aussi de fonctions métiers manquantes. Mais ne commences pas encore fais d'abord des recherches sur internet afin de déterminer ce que tu dois chercher plus tard dan le dépôt côté architecture, ingénieurie logicielle et fonction métiers manquantes. Soit éfficace dans les recherches puis fais moi le rapport ici ensuite je te donnerai le feu very si c'est bon. Penses aussi à cherher des technique comme celle de chez google via le livre «Software engineering at Google» » | Audit complet du Core (architecture, ingénierie logicielle, qualité, fonctions métiers manquantes) : d'abord recherches web et rapport de grille d'audit dans la conversation ; l'analyse du dépôt ne commence qu'après le feu vert du mainteneur. |
| 2026-12-25 | « Oui, lance l'analyse sur tout le Core avec les agents » | D-354 : feu vert à l'analyse complète du Core par agents en lecture seule ; rapport dans `docs/architecture/chantiers/audit-core-2026-12-25/`. |
| 2026-12-25 | « Traites toutes les vagues maintenant jusqu'à la fin totale d'elle toutes sans exception on reste sur les même branche de travail. Pour la CI dans la vague 2 laisse de côté pour le moment car tout ce qui est déploiement est à la charge du devops Savio. » | D-355 : exécution des vagues 0 à 4 de l'audit sur la branche en cours ; la CI et tout le déploiement sont exclus (DevOps Savio). |
| 2026-12-25 | « Ne peux t on pas pour la vérification d'identité la mettre au niveau de la personne (tnt_user) et faire que pour les profils TiiBnTick qui nécessite une vérification d'identité qu'on lui demande cela si ce n'est pas déjà le cas et que pour les profils qui ne nécessitent pas une vérification d'identité pour une meilleure expérience mettre cela juste dans les paramètres pour que l'utilisateur puisse quand même véirifier son identité. Tout en intégrant au mieux ce flux avec les décision déjà prises. » (réponse libre à la question KYC, vague 4) | D-364 : l'identité est portée par la personne (`tnt_user`), exigée par profil selon les interrupteurs D-263, volontaire dans les paramètres sinon. |
| 2026-12-25 | « Lances des agents pour terminer ce qui reste encore sur les vagues 0 à 3 et toi passes à la vague 4 - Vague 4 : fonctions manquantes et conformité, qui demanderont vos décisions. afin que l'on traite ici les manquants et que tu me poses d'abord toutes les questions concernant ces manques nécessitant mon intervention afin de pourvoir continuer une fois que tu auras tous les éléments et départager le travail afin de lancer d'autres agents pour aller plus vite !! » | D-366 : agents autorisés pour le reste des vagues 0 à 3 (worktrees isolés) ; je pose d'abord toutes les questions de la vague 4, puis je répartis l'implémentation entre agents. |
| 2026-12-25 | « Le petit problème est que TiiBnTick est à vocation Afrique minimum pas juste Cameroun donc tout figer sur le cameroun est problématique du point de vue de la vision du produit TiiBnTick !! » (réponse libre, question facture et stock) | D-381 : profil légal par pays réglable, rien de figé sur le Cameroun. |
| 2026-12-25 | « Je  voulais choisir la proposition 1 mais j'ai une incompréhension, hrm est fournie et géré par le kernel du coup crée des permissions hrm dans TiiBnTick ne serait il pas redondant ? » (réponse libre, question jeton Kernel et proxys RH) | D-382 : pas de permissions `hrm:*`, durcissement du relais. |
| 2026-12-25 | « Expliques bien ceci et repose la question parce que je ne comprends !! Et quel problème veux t on résoudre ? » (réponse libre, question déconnexion et clés de backend) | D-385 : explication donnée, question reposée. |
| 2026-12-25 | « Et mets aussi à jour le fichier à l'endroit du dev responsable du mobile puis crée aussi le fichier à l'endroit du dev responsable de agency avec absolument tout ce qu'il a besoin de savoir !! » | D-387 : mise à jour du message pour le dev mobile/BFF (`echanges-mobile-bff/`) et création d'un dossier `echanges-agency/` avec tout ce que le dev Agency doit savoir ; rédigés après la fusion des lots en cours pour ne rien omettre. |
| 2026-12-25 | « Aussi tu dois t'assurer que les frontend de GO, POINT, Entry Frontend, Market sont à jour avec le travail qui viens d'être fais concernant les vagues 0 à 4. Si non le faire toi même sans lancer des agents !! Ne lances plus d'agents !! » | D-389 : les quatre frontends (Go, POINT, Entry, Market) sont alignés sur les contrats des vagues 0 à 4 par l'assistant seul ; **plus aucun agent** (fin de l'exception D-366) : le reste de la vague 4 est fait directement par l'assistant. |
| 2026-12-25 | « Je veux que tu t'occupes toi même entièrement jusqu'à la fin complète de ceci sans agent : — Hypothèses sur le Core : une commande doit être CONFIRMED pour retenir le prix, [...] le code de séquestre fait 4 à 8 chiffres, ce que j'ai supposé sans le vérifier. — Restes frontends : preuve de livraison côté Go, saisie du code promo côté Market, relevés côté Entry, etc. — Core : les ITs full-stack hors Market n'ont pas été relancés depuis les fusions, et le grep de contrôle sur l'historique n'est pas fait. — Vague 4 : six fonctions restent à construire (D-381, D-384, D-375, D-376, D-359, D-380). Les vagues ne sont donc pas terminées. » | D-390 : l'assistant seul, sans agent, mène à leur fin complète : vérification des deux hypothèses sur le Core, restes des frontends, ITs full-stack du Core et contrôle de l'historique, six fonctions restantes de la vague 4. |
| 2026-12-30 | « Ne lances plus d'agent pour le moment, termines tout ce qui restais toi même !! avec priorité sur le core puis le frontend de Go puis de POINT puis le reste !! » | D-391 : confirme D-389/D-390 ; ordre d'exécution Core → Go → POINT → le reste. |
| 2026-12-31 | « N'oublie pas  que tout objet a une ou des images: vehicule, point relai !! » | D-403 : chaque objet du Core porte une ou plusieurs images ; état des lieux fait (véhicule Go : 4 photos déjà ; point relais : 2 photos fixes non publiques ; véhicule d'agence : aucune) et lacunes comblées. |
| 2026-12-31 | « Faire passer le nombre d'images d'un point relais POINT à 6 !! » | D-403 : un point relais porte au plus six images, la devanture et l'intérieur compris. |
| 2026-12-31 | « Arranges aussi pour véhicule d'agence » | D-403 : le véhicule d'agence porte lui aussi des images (six au plus, comme le point relais). |
| 2026-12-31 | « Mets à jour les frontend concerné !! Et concernant le fait que les images sont stocké dans le disque du conteneur et donc son perdu au redéploiement ne peux on pas mettre cela dans Minio ? Et tnt-media-core n'aide t il pas ? » | D-404 : frontends concernés mis à jour (POINT seul) ; les images uploadées passent dans MinIO, par le port de stockage d'objets de `tnt-media-core`. |
| 2026-12-31 | « Assures toi bien que le stockage Minio fonctionne !! » | D-404 : stockage MinIO vérifié contre un serveur S3 réel (voir la limite dite dans D-404) et en repli sur disque. |
| 2026-12-31 | « Et aussi tout ce qui concerne les photos de véhicules et point relais qui ont été ajouté au core, ont ils été intégré dans les frontend concerné ? » puis « Oui, fais le trou 1 puis le 2 » | D-406 : images des véhicules de la flotte d'un point relais (Core + POINT) puis images des points relais dans le sélecteur de Go. |
| 2026-12-31 | « Utilises agent-browser, […], playwright pour tester les frontend GO et POINT et corriges puis retestes toutes les erreurs qui surviennent sans rien laisser, comme si c'était moi l'humain qui testait […] De plus pour les annonces je veux savoir où est ce que le livreur voit les annonces auxquelles il a fait une proposition de prix ou a interagit et attends la réponse du client et aussi où est ce que le client lui aussi suit tout cela , si il y a un manque comble le éfficacement ? » | D-407 : onglet « Mes offres » du livreur (Go), annonce `IN_NEGOTIATION` gardée visible des deux côtés, réponse du livreur dans le Core, masquage de la liste « mes réponses », dates du Core lues correctement. |
| 2026-12-31 | « Ton core factice doit représenter au mieux le vrai core pour qu'il n'y ai pas de divergence une fois que j'utiliserais ces frontend avec le core en ligne !! » | D-407 : le faux Core du navigateur est bâti à partir des réponses HTTP réelles de la vraie application (test de bout en bout `AnnouncementOffersFullStackIT`), pas écrit à la main. |
| 2026-12-31 | « Oui fais ces parcours complet pour Go et testes absolument tous les bouttons et onglets sans rien laisser et fais toutes les corrections nécessaires en fonction des erreur qui surviennent puis retestes jusqu'à ce que tout soit bon. » | D-408 : parcours de tous les onglets et boutons du livreur de Go contre un vrai Core démarré pour la session ; défauts corrigés (voir D-408). |
| 2026-12-31 | « Et à ma connaissance pour une annonce donc un colis on ne peux déclarer un litige ou incident que lorsque la livraison a déjà commencé et pas avant, donc voit aussi cela et assures toi de bien tout tester !! » | D-408 : question posée sur le moment exact ; réponse « dès que le client a choisi le livreur » ; faille fermée (litige possible sur une annonce sans livraison), boutons masqués avant ce moment. |
| 2026-12-31 | « Ne t'arrêtes pas tant que tu n'a pas fini de tester tous les bouttons et onglets du frontend de GO » | D-408 : parcours poursuivi onglet par onglet, côté livreur puis côté client. |

Les règles permanentes de travail (commits en anglais sans co-auteur, jamais de push, jamais de publication en ligne,
ne jamais lire `tiibntick-platforms`, changesets Liquibase jamais modifiés, tests d'intégration exécutés avant de dire
« vérifié », diagrammes PlantUML fond blanc et lignes orthogonales) sont dans `CLAUDE.md`.

## 2. Décisions par questions-réponses (ordre chronologique)

Extraites des sessions de travail : la question et les options sont reproduites telles qu'elles ont été affichées ;
« (Recommended) »/« (Recommandé) » marque l'option recommandée à l'époque. Une réponse entre guillemets est un texte
libre saisi par l'utilisateur. Horodatage en UTC.

### 2026-11-10 06:46 — questions sans réponse enregistrée

- Que doit contenir la page d'accueil contextualisée de chaque espace (client et livreur freelance) à la connexion ?
- Comment positionner « Go » (prix fixé par le client) par rapport au mode « Freelancer » (devis des livreurs) ?
- Un même compte peut-il être à la fois client ET livreur freelance, avec un sélecteur de profil dans l'interface ?
- Que faire des écrans et pages « Go » existants (`/go`, doublon de `/user`, et les landings `/TiiBnTick-Go-Frontend` et `/TiiBnTick-Freelancer-landing`) ?

> Réponse de l'outil : The user doesn't want to proceed with this tool use. The tool use was rejected (eg. if it was a file edit, the new_string was NOT written to the file). To tell you how to proceed, the user said: The user wants to clarify these questions.     This means they may have additional information, context or questions for you.     Take their response into account and then reformulate the questions if appropriate.     Start by asking them what they would like to clarify.      Questions asked: - "Que doit contenir la page d'accueil contextualisée de chaque espace (client et livreur freelance) à la conne

### D-001 · Crédits Core · 2026-11-10 07:46 UTC

**Question :** Le Kernel n'a aucun endpoint pour créditer un wallet côté serveur : les transferts exigent un code de confirmation saisi par l'utilisateur, et `recharge` passe par un paiement Mobile Money/carte. Or le Core doit créditer sans interaction (split de revenu de mission, commissions, indemnisation de litige, remboursement). Comment migrer ces flux ?

Options proposées :

- **Demander un endpoint au Kernel (Recommandé)** — On définit avec l'équipe Kernel un endpoint de crédit/transfert serveur à serveur, sans code de confirmation (clé API). Je code le Core sur un port `IKernelWalletLedgerPort`, avec le contrat proposé écrit dans un document à lui envoyer. Tant que l'endpoint n'existe pas, le flux reste derrière un feature flag désactivé.
- **Wallet plateforme + transferts** — Le Core utilise un wallet « plateforme » Kernel et fait des `transfers` vers chaque bénéficiaire. Impossible sans contourner le code de confirmation, donc à valider avec le Kernel.
- **Garder un grand livre de gains local** — Les gains internes (split, commissions) restent dans le Core. Le Kernel ne gère que recharge, retrait, solde visible et paiements. Ce n'est plus une migration complète.

**Réponse de l'utilisateur :** Je ne comprends pas ta question, poses là mieux !!

### D-002 · Gel/litige · 2026-11-10 07:46 UTC

**Question :** Le Kernel n'expose ni gel de wallet ni réservation de solde. Le Core s'en sert pour geler un paiement lors d'une escalade incident → litige. Que faire de ces gels ?

Options proposées :

- **Table de blocages locale (Recommandé)** — Le Core garde une petite table `wallet_holds` (montant bloqué par wallet et par litige), et vérifie le solde Kernel moins les blocages avant toute opération sortante. Le solde reste dans le Kernel.
- **Demander gel/réservation au Kernel** — On ajoute ces opérations à la liste des demandes envoyées à l'équipe Kernel, et le gel reste désactivé en attendant.

**Réponse de l'utilisateur :** Table de blocages locale (Recommandé)

### D-003 · Crédit auto · 2026-11-10 07:48 UTC

**Question :** Exemple : un client paie 5 000 XAF pour une course. Le Core doit ajouter automatiquement ~4 750 XAF au wallet du livreur, sans que personne ne clique. Le Kernel ne le permet pas aujourd'hui : on ne peut alimenter un wallet que par recharge Mobile Money, ou par un transfert qu'un humain confirme avec un code reçu par SMS ou mail. Que fait-on pour ce « crédit automatique » ?

Options proposées :

- **Demander cette fonction au Kernel (Recommandé)** — Je rédige la demande précise (route, champs) pour l'équipe Kernel et je prépare le Core pour l'appeler. Tant que le Kernel ne l'a pas livrée, ce crédit automatique reste désactivé, donc les livreurs ne sont pas crédités en production.
- **Garder les gains dans le Core** — Les gains de course (split, commissions) restent dans la base du Core, qui reste le livre de comptes pour cela. Le Kernel gère seulement recharge, retrait et paiements. Ça marche tout de suite, mais ce n'est plus une migration complète : deux soldes à afficher.

**Réponse de l'utilisateur :** Pour payer une livraison, le client recherche son propre wallet puis dans l'application il émet son paiement de la livraison avec tout le workflow puis la plateforme reduit la balance(solde) du wallet du client du montant payé et augmente la balance(solde) du wallet du livreur en question. Tout est logique par besoin d'une transaction réelle d'argent; après le livreur peu retirer son argent directement depuis son compte. Donc revoie encore bien les endpoints du kernel-core concernant le wallet afin de mettre ceci en place si possible et pose toutes tes questions si tu en as encore avec propositions.

### D-004 · Identité · 2026-11-10 07:48 UTC

**Question :** Identité (nom, prénom, téléphone) : comment le Core doit-il l'obtenir et la persister ? Le Kernel n'a pas GET /api/actors/{id} (d'où identity=null aujourd'hui), mais il a GET /api/actors/me et PUT /api/actors/me/identity.

Options proposées :

- **Relayer le bearer de l'utilisateur (Recommandé)** — Le Core appelle GET /api/actors/me avec le JWT de l'appelant pour lire l'identité, et expose PUT /api/v1/actors/me/identity qui relaie vers le Kernel. Aucune donnée dupliquée en base Core.
- **Compte de service** — Le Core lit/écrit via X-Api-Key sans le jeton utilisateur. Plus simple, mais le Kernel ne peut pas vérifier que l'acteur est bien l'appelant.
- **Copie locale dans le Core** — Colonnes nom/téléphone dans les tables client/freelancer (migration Liquibase). Indépendant du Kernel, mais deux sources de vérité.

**Réponse de l'utilisateur :** Relayer le bearer de l'utilisateur (Recommandé)

### D-005 · Wallet · 2026-11-10 07:48 UTC

**Question :** Wallet (C-01) : sur quoi le frontend doit-il se brancher quand on le réactivera ?

Options proposées :

- **Reporter, hors de cette branche (Recommandé)** — Tu as dit de vérifier d'abord le wallet Core contre celui du Kernel. Je documente l'écart dans la branche, sans coder de relais.
- **Relais Kernel /api/payments/wallets** — Endpoint Core /api/v1/wallets/me qui relaie vers le wallet du Kernel via kernelPaymentWebClient.
- **Wallet billing du Core** — Exposer le module tnt-billing-wallet tel quel au frontend.

**Réponse de l'utilisateur :** Reporter, hors de cette branche (Recommandé)

### D-006 · Périmètre · 2026-11-10 07:48 UTC

**Question :** Périmètre des autres corrections Core (C-07 404 sur client inconnu, C-03 activation admin freelancer, C-02 liste freelancers, C-13 masquer ctx/securityContext dans OpenAPI, C-12 DTO d'auth typés, C-14 liste de zones). Lesquelles inclure maintenant ?

Options proposées (choix multiple) :

- **C-07 + C-13 (Recommandé)** — Correctifs sans risque : 404 propre et nettoyage OpenAPI. Aucun changement de contrat pour les clients existants.
- **C-03 + C-02** — Nouveaux endpoints admin/liste freelancers. Utiles à l'espace admin, à valider côté sécurité (TNT_ADMIN).
- **C-12 + C-14** — DTO d'auth typés et liste de zones. Plus gros, touche la documentation de contrat.

**Réponse de l'utilisateur :** C-07 + C-13 (Recommandé), Il faut retirer la nécessité de créer validation par un admin pour la création d'un profil livreur freelancer.

### D-007 · Test local · 2026-11-10 07:48 UTC

**Question :** Test en conditions réelles : veux-tu que je lance le Core en local (docker compose + mvn spring-boot:run) pour vérifier la persistance des profils ?

Options proposées :

- **Oui, lancer le Core local (Recommandé)** — Docker compose (Postgres, Redis, Kafka…) puis app sur 8080. Je ne touche à rien d'existant sur ta machine sans te prévenir.
- **Non, tests unitaires seulement** — Pas de démarrage d'infrastructure. La persistance réelle reste à vérifier avec ton MFA.

**Réponse de l'utilisateur :** Oui, lancer le Core local (Recommandé)

### D-008 · Code livreur · 2026-11-10 08:04 UTC

**Question :** Ton flux correspond bien au `transfers` du Kernel : le client demande un code de confirmation (`/transfers/challenge`), le reçoit, puis valide son transfert (`/transfers`) vers le livreur. Mais le Kernel exige que le transfert vise un « code de réception » temporaire que le livreur génère lui-même depuis son wallet (`/receive-codes`). Comment le client obtient-il ce code ?

Options proposées :

- **Le Core le stocke (Recommandé)** — Quand le livreur accepte la livraison, son appli génère un code de réception et le Core l'attache à la livraison. Au paiement, le Core le fournit au flux du client, qui ne saisit rien de plus que son code de confirmation. Si le code a expiré, le livreur en régénère un.
- **Le client saisit le code** — Le livreur montre ou envoie son code au client, qui le tape. Simple côté Core, mais plus lourd pour l'utilisateur et sujet aux erreurs.

**Réponse de l'utilisateur :** Le Core le stocke (Recommandé)

### D-009 · Commission · 2026-11-10 08:04 UTC

**Question :** La plateforme prélève aujourd'hui 5 % de commission sur chaque course. Avec un seul transfert client vers livreur, le Core ne peut pas prélever cette part tout seul. Comment gérer la commission ?

Options proposées :

- **Demander un paiement avec commission (Recommandé)** — Je note dans la demande au Kernel un transfert qui répartit le montant entre livreur et wallet plateforme en une seule confirmation. En attendant, le paiement fonctionne sans commission, tracée comme « due » dans le Core.
- **Deux transferts** — Le client confirme deux transferts (livreur puis plateforme). Fonctionne avec le Kernel actuel, mais deux codes à saisir par course.
- **Commission prélevée au retrait** — Le livreur reçoit 100 %, et la commission est récupérée plus tard sur ses retraits. Nécessite aussi une fonction Kernel.

**Réponse de l'utilisateur :** Demander un paiement avec commission (Recommandé)

### D-010 · Flux sans humain · 2026-11-10 08:04 UTC

**Question :** Trois flux n'ont pas d'utilisateur présent pour confirmer : remboursement après litige, indemnisation de litige, paiement de commission d'agence. Le Kernel actuel ne peut pas les faire. Que fait-on ?

Options proposées :

- **Les lister comme demandes Kernel (Recommandé)** — Ces trois flux sont désactivés dans le Core avec un message clair (« non supporté par le Kernel »), et je prépare un document de demande à envoyer à l'équipe Kernel.
- **Les traiter à la main** — Le Core crée un enregistrement à traiter par un admin qui effectue le transfert depuis un wallet plateforme.

**Réponse de l'utilisateur :** Les lister comme demandes Kernel (Recommandé)

### 2026-11-10 10:41 — questions sans réponse enregistrée

- Audit notifications : le Core envoie bien l'email/SMS/WhatsApp/push au Kernel (POST /api/notifications/deliveries), mais garde aussi son propre mécanisme (table locale tnt_notifications, historique, préférences locales de repli, adaptateurs SMTP/Orange-MTN/WhatsApp/FCM directs désactivés par défaut, rendu des messages par i18n). Jusqu'où faut-il aller ?
- Les messages : aujourd'hui le Core les rend lui-même (clés i18n, FreelancerOrgNotificationTemplates, NotificationType) puis envoie un texte brut. Le Kernel sait gérer des modèles (templateCode + variables, par langue et canal). Que choisis-tu ?
- Problème constaté : le canal in-app (utilisé par Market, par Go-Freelancer pour les push, et par les notifications de statut) passe par un SimpMessagingTemplate STOMP qui n'existe pas dans cette appli WebFlux, donc ces envois échouent aujourd'hui avec « No provider configured ». Le Kernel offre les canaux WEBSOCKET et IN_APP avec une boîte de réception (/inbox). Que fait-on ?
- Contexte tenant/organisation : le Kernel refuse tout appel sans X-Tenant-Id ET X-Organization-Id, mais plusieurs appelants (Market, Go-Freelancer, provisioning d'agence) passent l'organisation à null, donc leurs envois sont rejetés. D'où doit venir l'organisation ?

> Réponse de l'outil : <tool_use_error>InputValidationError: This call included a question with fewer than 2 options, so it was rejected and the person never saw it. A question with a single option has no decision in it. Do not retry this call and do not invent a filler second option. Instead, state the one path you were going to offer as the approach you are taking, then continue with the task. If this call also contained questions with 2 to 4 options (each with distinct labels), you may re-ask those questions alone in a new call. Ask a question only when the person has at least two genuinely distinct choices.  [  

### D-011 · Modèles · 2026-11-10 10:41 UTC

**Question :** Pour les textes des notifications : le Core les rend aujourd'hui lui-même (clés i18n + FreelancerOrgNotificationTemplates) puis envoie un texte brut au Kernel. Le Kernel sait gérer des modèles (templateCode + variables, par langue/canal), mais ils sont propres à chaque tenant/organisation. Que choisis-tu ?

Options proposées :

- **Modèles dans le Kernel (Recommandé)** — Le Core envoie templateCode + variables et enregistre (idempotent, au premier envoi d'un tenant/organisation) ses modèles TiiBnTick via POST /templates. Plus aucun texte métier de notification côté Core, mais un peu de logique d'enregistrement par tenant.
- **Garder le rendu i18n du Core** — Le Core continue de fabriquer le texte (yow-i18n-kernel) et n'envoie que le corps au Kernel : plus simple, mais les textes métier restent dans le Core.

**Réponse de l'utilisateur :** Modèles dans le Kernel (Recommandé)

### D-012 · Rôles JWT · 2026-11-10 13:26 UTC

**Question :** Les rôles TNT (CLIENT, FREELANCER…) sont déjà définis et synchronisés vers le Kernel au démarrage, mais personne ne les attribue à l'utilisateur à la création de son profil. Quand et avec quels droits le Core doit-il les attribuer au Kernel ?

Options proposées :

- **À la création du profil, bearer de l'utilisateur (Recommandé)** — Créer le profil livreur ou client déclenche l'attribution du rôle FREELANCER ou CLIENT via les endpoints rôles du Kernel, avec le jeton de l'utilisateur. Le rôle apparaît dans le JWT après refresh. Si le Kernel refuse (droits insuffisants), je le signale au lieu de le masquer.
- **Avec un compte de service du Core** — Le Core attribue le rôle avec ses propres identifiants techniques. Cela marche même si l'utilisateur n'a pas le droit d'assigner des rôles, mais il faut stocker un secret et l'étendue de ce compte est sensible.
- **À l'inscription (avant tout profil)** — Tout nouveau compte reçoit CLIENT d'emblée, et FREELANCER à la création du profil livreur. Le Core ne voit pas l'inscription tant que yowauth la gère (I-09).

**Réponse de l'utilisateur :** À la création du profil, bearer de l'utilisateur (Recommandé)

### D-013 · Tenant rôles · 2026-11-10 13:26 UTC

**Question :** Les rôles existent par tenant : le Core ne provisionne que le tenant système et les agences onboardées. Un utilisateur dans « Mon espace » ou « Espace partagé » n'a pas ces rôles chez lui. Que fait le Core avant d'attribuer le rôle ?

Options proposées :

- **Provisionner le tenant à la demande (Recommandé)** — Appeler provisionForTenant(tid) (idempotent) juste avant l'attribution si les rôles manquent dans le tenant du jeton. Marche pour tout tenant, au prix d'un coût au premier profil.
- **Utiliser seulement le tenant système** — Tous les clients et livreurs vivent dans le tenant système. Plus simple, mais cela impose de changer la façon dont le frontend choisit le tenant à la connexion.

**Réponse de l'utilisateur :** Provisionner le tenant à la demande (Recommandé)

### D-014 · Politiques · 2026-11-10 13:26 UTC

**Question :** Le module livreur a sa propre grille (`delivery_person_pricing`, formule codée en dur) et ignore billing-pricing, DSL et templates. Comment le refaire autour de la couche billing ?

Options proposées :

- **Politique billing par livreur + façade (Recommandé)** — Chaque livreur possède une BillingPolicy (propriétaire freelancer) créée depuis un template, avec ses règles DSL. Le calcul passe par le moteur billing. Les routes /api/freelancers/{id}/policies et /api/pricing/calculate/freelancer restent comme façade, et une migration convertit les grilles existantes.
- **Remplacement net** — Je supprime l'ancienne grille et ses routes, le frontend utilise seulement /api/v1/billing/*. C'est plus propre, mais cela casse tous les clients existants de ces routes.

**Réponse de l'utilisateur :** Politique billing par livreur + façade (Recommandé)

### D-015 · Disponibilités · 2026-11-10 13:26 UTC

**Question :** Le DSL ne sait exprimer que des actions de prix (SET_BASE, ADD_FIXED, ADD_PCT, remises, SET_PER_KM/KG), pas un refus. Où stocker disponibilités, colis acceptés et plage de poids, qui sont des critères d'éligibilité et non des prix ?

Options proposées :

- **Nouvelle table d'éligibilité du livreur (Recommandé)** — Une table `freelancer_eligibility` (créneaux, types de colis, poids min/max) liée au livreur, lue par le matching. Le frais d'attente reste dans la politique billing (paramètre du template). Aucun changement du langage DSL.
- **Étendre le DSL avec une action de refus** — Ajouter REJECT au DSL pour que tout (éligibilité + prix) vive dans les règles. Plus uniforme, mais cela modifie le langage commun à toute la couche billing.

**Réponse de l'utilisateur :** Nouvelle table d'éligibilité du livreur (Recommandé)

### D-016 · Démarche · 2026-11-10 23:08 UTC

**Question :** Comment voulez-vous procéder sur ces 9 modules ?

Options proposées :

- **Audit d'abord, puis lots (Recommandé)** — Je produis d'abord une matrice module × flux métier × frontend (ce qui est câblé, mort ou cassé, vérifié par tests réels), vous la validez, puis j'implémente par lots.
- **Implémenter directement** — Je pars sur les flux prioritaires sans rapport préalable et je corrige au fil de l'eau.
- **Audit seulement** — Rapport d'écarts et plan chiffré, sans modifier le code pour l'instant.

**Réponse de l'utilisateur :** Audit d'abord, puis lots (Recommandé)

### D-017 · API livraison · 2026-11-10 23:08 UTC

**Question :** Deux API de livraison coexistent : `/api/v1/deliveries` (gofp) et `/api/v1/tenants/{tenantId}/deliveries` (tnt-delivery-core). Laquelle doit être la référence pour le frontend Go-Freelancer ?

Options proposées :

- **gofp en façade (Recommandé)** — Le frontend ne parle qu'à gofp, qui orchestre delivery-core, geo, realtime, notify, dispute, incident, media. Une seule porte d'entrée, le tenant est déduit du jeton.
- **delivery-core direct** — Le frontend appelle directement les modules logistics ; gofp ne garde que le matching et le paiement.
- **Je ne sais pas, à toi de trancher** — Je compare les deux après l'audit et je vous propose un choix argumenté.

**Réponse de l'utilisateur :** gofp en façade (Recommandé)

### D-018 · Flux métiers · 2026-11-10 23:08 UTC

**Question :** Quels flux métiers doivent être complets de bout en bout (Core + frontend) ? Cochez tous ceux qui comptent.

Options proposées (choix multiple) :

- **Livraison et suivi live** — Création → affectation → ramassage → transit → remise, avec position GPS livreur (realtime), itinéraire (route/geo) et notifications.
- **Litiges et médiation** — Client ou livreur ouvre un litige, preuves, commentaires, médiation (module dispute).
- **Incidents terrain** — Colis endommagé, retard, accident, transfert à un autre livreur (module incident, handover, coopération).
- **Preuves média et hors-ligne** — Photos, signature, preuve de remise (media) et synchronisation quand le livreur n'a pas de réseau (sync).

**Réponse de l'utilisateur :** Livraison et suivi live, Litiges et médiation, Incidents terrain, Preuves média et hors-ligne

### D-019 · Qualité exigée · 2026-11-10 23:08 UTC

**Question :** Quel niveau de vérification attendez-vous avant de dire qu'un flux est « fonctionnel » ?

Options proposées :

- **IT Core + tests frontend (Recommandé)** — Tests d'intégration Testcontainers (Postgres, Kafka si nécessaire) côté Core et tests vitest contre un faux Core côté frontend, plus un rapport honnête de ce qui n'a pas pu être vérifié.
- **Parcours E2E complet** — En plus : un parcours bout en bout démarrant le vrai Core local (docker compose) et appelé comme le frontend le ferait. Plus long, plus fiable.
- **Tests unitaires seulement** — Plus rapide, mais ne prouve pas le câblage entre modules.

**Réponse de l'utilisateur :** IT Core + tests frontend (Recommandé)

### D-020 · Temps réel · 2026-11-10 23:11 UTC

**Question :** Pour la position GPS du livreur et le suivi live côté client, le Core expose du SSE (`/api/v1/realtime/sse`) et un ping GPS REST, et le frontend a déjà un client SSE authentifié. Quel transport retient-on ?

Options proposées :

- **SSE + ping REST (Recommandé)** — On garde l'existant : le livreur envoie sa position par REST, le client reçoit les mises à jour par SSE. Pas de nouveau protocole à maintenir.
- **WebSocket** — Canal bidirectionnel unique, mais plus de code Core et frontend, et à valider avec votre infra (proxy, load balancer).

**Réponse de l'utilisateur :** SSE + ping REST (Recommandé)

### D-021 · Hors-ligne · 2026-11-10 23:11 UTC

**Question :** Le module sync permet au livreur de travailler sans réseau puis de resynchroniser. Le frontend Go-Freelancer est une app web Next.js sans mode hors-ligne. Que faut-il livrer sur ce point ?

Options proposées :

- **File d'attente livreur (PWA)** — Le frontend met en file d'attente les actions du livreur (statuts, preuves) quand le réseau tombe et les rejoue via `/api/v1/sync` au retour. Le plus complet, le plus lourd.
- **Core prêt, frontend plus tard** — Je vérifie et teste l'API sync côté Core (idempotence, conflits) mais je ne touche pas au frontend dans ce chantier.
- **Hors périmètre** — On ne traite pas sync pour l'instant.

**Réponse de l'utilisateur :** File d'attente livreur (PWA)

### D-022 · Arbitrage · 2026-11-10 23:11 UTC

**Question :** Pour les litiges et les incidents, qui traite le dossier côté TiiBnTick ?

Options proposées :

- **Console admin dans ce frontend** — Il faut connecter l'espace `/admin` (aujourd'hui entièrement non branché) : file des litiges, médiation, décision. Chantier plus large.
- **Client et livreur seulement** — Ils ouvrent, suivent, ajoutent des preuves et commentent dans l'app ; l'arbitrage reste dans un back-office hors de ce dépôt (non traité ici).
- **Je ne sais pas encore** — L'audit inclut l'écart côté admin et vous tranchez à la lecture du rapport.

**Réponse de l'utilisateur :** Je ne sais pas encore

### D-023 · Livrable audit · 2026-11-10 23:11 UTC

**Question :** Où et sous quelle forme voulez-vous recevoir l'audit ? (La règle globale m'interdit de publier un artifact en ligne ; ce sera un fichier local.)

Options proposées :

- **Markdown dans docs/audits du Core (Recommandé)** — Un fichier versionné avec la matrice module × flux × frontend, committé sur une branche dédiée du Core.
- **Page HTML locale** — Même contenu en HTML autonome comme les audits existants (`docs/audits/*.html`), plus agréable à lire.
- **Dans le chat seulement** — Synthèse ici, sans fichier.

**Réponse de l'utilisateur :** Markdown dans docs/audits du Core (Recommandé)

### D-024 · Source gabarits · 2026-11-11 04:54 UTC

**Question :** Où doivent vivre les messages et gabarits de notification (source de vérité) ?

Options proposées :

- **Base TiiBnTick + cache (Recommandé)** — yow-i18n-kernel gagne ses propres tables (Liquibase, R2DBC) et un cache mémoire/Redis invalidé à chaque modification. Les JSON actuels deviennent un jeu de départ (seed) idempotent. notify rend le texte avec les paramètres du destinataire, puis l'envoie au Kernel Yowyob déjà rendu.
- **Base TiiBnTick + synchro vers le Kernel Yowyob** — Même base TiiBnTick, mais on continue d'enregistrer chaque gabarit dans le moteur de notification du Kernel Yowyob, qui fait le rendu à l'envoi. Plus de pièces mobiles, mais le Kernel garde la main sur le rendu.
- **Garder les JSON dans le jar** — Pas de base : on complète seulement les fichiers fr/en. Contredit votre demande d'avoir tout en base.

**Réponse de l'utilisateur :** Base TiiBnTick + cache (Recommandé)

### D-025 · Langue profil · 2026-11-11 04:54 UTC

**Question :** Où stocker la langue choisie par l'utilisateur ? (un compte a un profil client et un profil livreur)

Options proposées :

- **Une préférence par compte (Recommandé)** — Une seule langue pour le compte, quel que soit le profil actif. Nouvelle table de préférences du compte côté Core (clé : identifiant Kernel de l'utilisateur), lue par notify et par toutes les plateformes. On migre l'existant de TntClientProfile.preferredLocale.
- **Une langue par profil** — On réutilise TntClientProfile.preferredLocale et on ajoute le même champ au profil livreur. Un même compte pourrait avoir deux langues différentes.
- **Dans le Kernel Yowyob** — On stocke la langue côté Kernel (profil d'identité) et le Core la lit. Dépend de l'API Kernel, que l'on ne modifie pas.

**Réponse de l'utilisateur :** Une préférence par compte (Recommandé)

### D-026 · Langues · 2026-11-11 04:54 UTC

**Question :** Quel périmètre de langues et quel format de code ?

Options proposées :

- **fr et en, avec repli régional (Recommandé)** — Les codes publics sont 'fr' et 'en'. Les variantes régionales actuelles (fr_CM, en_CM, fr_FR, en_US...) servent de chaîne de repli, et pidgin/en_NG restent en sommeil, prêts à activer sans changement d'architecture. Devise et format de prix suivent la langue.
- **Garder les 6 locales actuelles** — Le frontend propose fr_CM/en_CM etc. Plus fin, mais le sélecteur et les messages à maintenir sont plus nombreux.
- **Seulement fr_CM et en_CM** — Deux locales Cameroun, rien d'autre.

**Réponse de l'utilisateur :** fr et en, avec repli régional (Recommandé)

### D-027 · Textes UI · 2026-11-11 04:54 UTC

**Question :** Comment le frontend Go-Freelancer reçoit-il ses textes d'interface ?

Options proposées :

- **Depuis le Core, partagés par les plateformes (Recommandé)** — Le Core expose des paquets de messages par langue et par espace de noms (go, link, agency, point, market, common), avec ETag et cache. Le frontend les charge au démarrage et change de langue sans rechargement. Toutes les plateformes réutilisent le même mécanisme et les textes se modifient en base.
- **Fichiers JSON dans chaque frontend** — next-intl ou équivalent avec des fichiers fr.json/en.json dans le dépôt Go-Freelancer. Plus simple et hors ligne, mais chaque plateforme duplique ses textes et le kernel n'est pas utilisé côté UI.
- **Les deux** — Paquets du Core par défaut, avec un jeu embarqué dans le frontend comme secours si le Core est injoignable (utile pour la file hors ligne).

**Réponse de l'utilisateur :** Depuis le Core, partagés par les plateformes (Recommandé)

### D-028 · Couverture UI · 2026-11-11 04:59 UTC

**Question :** Quelle part du frontend Go-Freelancer faut-il traduire dans cette livraison ? (tous les écrans ont aujourd'hui des textes français en dur)

Options proposées :

- **Tous les écrans (Recommandé)** — Connexion, inscription, dashboards client et livreur, expédition, livraison et suivi, messagerie, litiges, médiateur, abonnements, portefeuille, notifications, erreurs et validations. Un test garde-fou échoue si une clé manque en fr ou en en. C'est le plus long, mais rien n'est laissé en français.
- **Parcours essentiels puis le reste** — Navigation, auth, dashboards, notifications, messagerie, livraison et suivi d'abord ; les écrans secondaires restent en français avec une liste des clés restantes.

**Réponse de l'utilisateur :** Tous les écrans (Recommandé)

### D-029 · Format gabarit · 2026-11-11 04:59 UTC

**Question :** Quel format de gabarit pour les messages avec paramètres, et quels canaux ?

Options proposées :

- **{{param}} + pluriel et formats (Recommandé)** — On garde la syntaxe {{param}} déjà utilisée, et on ajoute le pluriel (1 colis / 3 colis) et des formats typés selon la langue : date, heure, montant avec devise, distance. Un gabarit peut avoir une variante par canal : notification dans l'app, push, SMS (court), e-mail (objet + corps).
- **ICU MessageFormat complet** — Syntaxe standard {count, plural, ...} utilisable aussi côté frontend. Plus expressif mais il faut migrer tous les gabarits existants et ajouter une bibliothèque Java et JS.
- **{{param}} simple, un texte par canal** — Pas de pluriel ni de formats : le minimum, sans changement de syntaxe.

**Réponse de l'utilisateur :** {{param}} + pluriel et formats (Recommandé)

### D-030 · Administration · 2026-11-11 04:59 UTC

**Question :** Comment gérer les gabarits au quotidien (création, correction, nouvelle langue) ?

Options proposées :

- **API admin + seed versionné (Recommandé)** — Endpoints réservés à TNT_ADMIN pour lister, créer, modifier, publier et voir les clés manquantes par langue, avec historique des versions et invalidation du cache. Un seed Liquibase fournit les textes fr/en initiaux. Pas d'écran dans le frontend (vous avez exclu /admin).
- **Seed uniquement** — Les textes sont en base mais ne se modifient que par migration Liquibase ou SQL manuel.
- **API admin + écran d'édition** — En plus de l'API, un écran dans le frontend pour éditer les textes. Contredit l'exclusion de /admin.

**Réponse de l'utilisateur :** API admin + seed versionné (Recommandé)

### D-031 · Langue défaut · 2026-11-11 04:59 UTC

**Question :** Quelle langue pour un utilisateur qui n'a encore rien choisi ?

Options proposées :

- **Langue du navigateur, puis fr (Recommandé)** — Avant connexion : cookie, puis Accept-Language, puis fr. À la première connexion, la langue détectée est enregistrée dans la préférence du compte. Les notifications suivent toujours la langue du destinataire, jamais celle de la personne qui a déclenché l'action.
- **Toujours fr par défaut** — Tout compte sans préférence reçoit le français, même si son navigateur est en anglais.
- **Défaut par tenant** — Chaque tenant définit sa langue par défaut, appliquée aux comptes sans préférence.

**Réponse de l'utilisateur :** Langue du navigateur, puis fr (Recommandé)

### D-032 · Périmètre Core · 2026-11-11 05:02 UTC

**Question :** Au-delà des notifications, quels autres contenus produits par le Core doivent suivre la langue de l'utilisateur ? (plusieurs choix possibles)

Options proposées (choix multiple) :

- **Messages d'erreur de l'API** — Erreurs métier et validations renvoyées par le Core avec un code stable plus un message traduit selon Accept-Language ou la préférence du compte. Le frontend affiche le message tel quel au lieu de maintenir sa propre traduction.
- **Documents PDF** — Factures, reçus, bordereaux de livraison, preuves générés par media-core : libellés, dates et montants dans la langue du destinataire.
- **Messages système (chat, litiges, incidents)** — Lignes automatiques des fils de discussion, de la chronologie d'un litige ou d'un incident, stockées avec une clé et rendues à la lecture dans la langue du lecteur.
- **Libellés de référence** — Statuts de livraison, types de colis, motifs d'échec et autres énumérations exposées avec leur libellé traduit, pour que chaque plateforme n'ait pas à les retraduire.

**Réponse de l'utilisateur :** Messages d'erreur de l'API, Documents PDF, "Messages système (chat, litiges, incidents)", Libellés de référence

### D-033 · Branche · 2026-11-11 05:02 UTC

**Question :** Sur quelle branche faut-il travailler ?

Options proposées :

- **Nouvelle branche dédiée (Recommandé)** — feat/i18n-multilingual créée depuis la branche actuelle, dans le Core et dans le frontend. Votre fusion unique des six lots reste propre, et ce chantier se relit et se fusionne séparément.
- **Rester sur feat/logistics-integration-audit** — Tout dans la même branche, pour une seule fusion finale vers main.

**Réponse de l'utilisateur :** Nouvelle branche dédier basé sur main. La branche feat/logistics-integration-audit vient d'être merger sur la main.

### D-034 · Tests rouges · 2026-11-11 05:02 UTC

**Question :** Deux tests de tnt-bootstrap restent rouges depuis tout à l'heure. Que fait-on avant de passer à l'i18n ?

Options proposées :

- **Swagger @Disabled + regel ArchUnit (Recommandé)** — Je désactive SpringdocProdExposureTest avec la raison et la décision du 2026-07-23, et je regle la base ArchUnit pour cette seule règle, dans un commit séparé. La configuration de prod n'est pas modifiée.
- **Laisser rouges pour l'instant** — Je ne touche à rien, vous décidez plus tard ; le chantier i18n est validé sur ses propres tests.
- **Couper Swagger en prod** — Je modifie application.yml pour désactiver Swagger UI et /v3/api-docs en prod, et je regle ArchUnit. Décision de sécurité qui contredit celle du 2026-07-23.

**Réponse de l'utilisateur :** Laisser rouges pour l'instant

### D-035 · Base frontend · 2026-11-11 05:08 UTC

**Question :** Le Core est bien fusionné dans main (PR #18), mais pas le frontend : feat/logistics-integration-audit n'est ni dans origin/main ni dans votre main locale (qui a 3 commits non poussés : refresh de session, portefeuille, paiement). Sur quoi baser la branche i18n du frontend ?

Options proposées :

- **Depuis feat/logistics-integration-audit (Recommandé)** — La branche i18n contient messagerie, médiateur, suivi live, file hors ligne et preuves, et je traduis ces écrans aussi. Elle reste empilée sur la branche des lots : à fusionner après elle. Core : branche i18n créée depuis main à jour.
- **Depuis main (local)** — Les écrans de messagerie, médiateur, suivi live et hors ligne n'existent pas sur cette base : ils ne seraient pas traduits et il faudrait les traduire après la fusion des lots, avec des conflits probables.
- **Fusionner d'abord les lots dans main (local)** — Je fusionne feat/logistics-integration-audit dans votre main locale (sans push, c'est vous qui poussez), puis je pars de main. Opération locale uniquement.

**Réponse de l'utilisateur :** Fusionner d'abord les lots dans main (local)

### D-036 · Déclencheur · 2026-11-11 07:08 UTC

**Question :** À quel moment le Core doit-il s'assurer que le wallet Kernel de l'utilisateur existe ? Il faut un moment où le jeton de l'utilisateur est disponible, car le Kernel refuse de créer le wallet d'un tiers.

Options proposées (choix multiple) :

- **À la connexion (Recommandé)** — Après un login réussi via la passerelle /api/v1/auth/* (login, MFA, select-context, refresh), le Core vérifie le wallet en tâche de fond avec le jeton reçu. Un échec n'empêche jamais la connexion. Ne couvre pas un login fait directement auprès du Kernel.
- **Filet de sécurité à l'usage (Recommandé)** — Les opérations wallet (recharge, code de réception, transfert, retrait) créent le wallet à la volée s'il manque, au lieu d'échouer. Couvre tous les chemins de connexion.
- **À la création du profil** — Dès la création d'un profil client ou freelancer dans le Core, avec le jeton de la requête. Ne couvre pas les comptes dont le profil existe déjà.

**Réponse de l'utilisateur :** À la connexion (Recommandé), À la création du profil

### D-037 · Périmètre · 2026-11-11 07:08 UTC

**Question :** Pour quels comptes créer un wallet ?

Options proposées :

- **Tout compte connecté (Recommandé)** — Simple et sans surprise : dès qu'un utilisateur se connecte, il a un wallet personnel, quel que soit son profil.
- **Seulement avec un profil TiiBnTick** — Le Core vérifie d'abord l'existence d'un profil client ou freelancer (GET /clients/me, /freelancers/me) avant de créer le wallet. Plus restrictif, mais un appel de plus à chaque connexion.

**Réponse de l'utilisateur :** Tout compte connecté (Recommandé)

### D-038 · Test réel · 2026-11-11 07:08 UTC

**Question :** Voulez-vous que je vérifie le résultat contre le vrai Kernel de production, sur votre compte ?

Options proposées :

- **Oui, sur mon compte** — Je me connecte comme avant (code MFA à me donner) et j'appelle GET puis POST wallets/mine. Cela crée peut-être un vrai wallet, vide, rattaché à braunnk@yowyob.com, dans la production.
- **Non, tests locaux uniquement** — Tests avec un faux Kernel (WireMock) et un contexte Spring réel, sans rien écrire en production. La forme réelle de la réponse du Kernel restera non vérifiée.

**Réponse de l'utilisateur :** Oui, sur mon compte

### D-039 · OTP à retirer · 2026-11-24 05:11 UTC

**Question :** Les codes de connexion/MFA/OTP de compte passent déjà par le Kernel (le Core ne fait que relayer `/api/auth/otp`). Le seul OTP fabriqué par le Core est le code de remise de colis (pickup/livraison) du module Go-Freelancer : généré, haché BCrypt, vérifié à la prise en charge, à la livraison et au dépôt relais, et envoyé par push/e-mail. Que dois-je retirer ?

Options proposées :

- **Seulement l'envoi des codes (Recommended)** — Je garde la génération, la vérification et la lecture du code dans l'application (par le propriétaire du besoin), mais le Core n'envoie plus le code par push/e-mail. Je supprime aussi la clé inutilisée `account.otp.sent`. Les parcours pickup/livraison/relais continuent de fonctionner.
- **Tout le mécanisme de remise** — Je supprime génération, hachage, vérification, endpoints, synchronisation hors-ligne et tests associés. Pickup, livraison et dépôt relais ne seront plus protégés par un code : travail important, à valider côté mobile/BFF (changement d'API).
- **Seulement la clé morte** — Je supprime uniquement `account.otp.sent` et le code mort ; le Core continue d'envoyer les codes de remise comme aujourd'hui.

**Réponse de l'utilisateur :** Seulement l'envoi des codes (Recommended)

### D-040 · Ampleur · 2026-11-24 05:20 UTC

**Question :** Quelle ampleur pour le dédoublonnage du module Go-Freelancer avec les couches inférieures ?

Options proposées :

- **Enums + statut de livraison (Recommended)** — Remplacer les copies (DeliveryStatus, ResponseStatus, VehicleClass, LoyaltyStatus...) par celles des modules inférieurs, et supprimer la colonne deliveries.status recopiée : le statut se lit toujours depuis delivery-core. Peu de migrations, risque maîtrisé, livrable en une passe.
- **Enums + statut + entités** — En plus : fusionner announcements, véhicules, évaluations, paiements, notifications, adresses, profils livreur/client et relais avec ceux des couches inférieures, avec migrations de données. Gros chantier, plusieurs lots, risque élevé pour le mobile/BFF.
- **Audit complet d'abord** — Je ne change rien dans le code : je produis un document tableau par tableau (doublon, propriétaire du concept, action proposée, risque) et vous choisissez ensuite les lots.

**Réponse de l'utilisateur :** Enums + statut + entités

### D-041 · Colis · 2026-11-24 05:20 UTC

**Question :** Le colis : le cœur a l'agrégat Parcel (tnt_parcels, cycle de vie propre) alors que Go-Freelancer ne manipule qu'un `packetId` et des preuves (PacketProof). Que voulez-vous ?

Options proposées :

- **Utiliser Parcel du cœur** — Chaque besoin/annonce Go crée un Parcel dans delivery-core ; Go-Freelancer ne garde que ses spécificités (codes de remise, relais choisi). Les états du colis viennent du cœur.
- **Garder packetId** — Go-Freelancer continue de référencer un identifiant de colis sans Parcel du cœur ; seuls les statuts de livraison sont dédupliqués.
- **Je ne sais pas** — Dites-moi qui définit le colis dans le produit (Go-Freelancer, Agency ou le cœur) et je propose un schéma.

**Réponse de l'utilisateur :** Utiliser Parcel du cœur

### D-042 · Compatibilité · 2026-11-24 05:20 UTC

**Question :** Compatibilité : le mobile et le BFF consomment aujourd'hui les DTO et les valeurs de statut de Go-Freelancer. Puis-je les modifier ?

Options proposées :

- **API stable (Recommended)** — Les routes, champs et valeurs JSON restent identiques ; je ne change que l'interne (types, tables). Aucune coordination mobile/BFF nécessaire.
- **Changements autorisés** — Je peux renommer/supprimer champs et valeurs de statut, et je documente chaque rupture pour le mobile/BFF.
- **Pas de données à conserver** — Comme pour le wallet : aucune donnée réelle à préserver, je peux supprimer ou recréer des tables par migration sans reprise.

**Réponse de l'utilisateur :** API stable (Recommended)

### D-043 · Conflits · 2026-11-24 05:20 UTC

**Question :** Coordination : kouam-kamdem a poussé 19 commits dans Go-Freelancer en deux semaines (codes de remise, véhicules, relais, invitations). Comment gérer le risque de conflits ?

Options proposées :

- **Sur cette branche, maintenant** — Je fais le travail sur feat/single-system-tenant, en récupérant main régulièrement. Risque de conflits si l'autre développeur continue à modifier les mêmes fichiers.
- **Lots courts, fusion rapide** — Lots petits que vous poussez et faites fusionner un par un, pour que l'autre développeur se rebase vite.
- **Attendre son retour** — Je termine d'abord les notifications et je prépare seulement le document d'audit ; le code attend que son travail soit fusionné.

**Réponse de l'utilisateur :** Sur cette branche, maintenant

### D-044 · Contrat gelé · 2026-11-24 05:35 UTC

**Question :** « Conservez les endpoints existants en surface » : qu'est-ce qui fait partie du contrat à ne jamais changer pour le mobile et le BFF ?

Options proposées (choix multiple) :

- **URL + méthode HTTP** — Chemins, verbes, paramètres de chemin et de requête.
- **Corps JSON** — Noms, types et valeurs des champs de requête et de réponse (dont les valeurs de statut comme PICKED_UP).
- **Codes et messages d'erreur** — Codes HTTP (403, 404, 409...) et format du corps d'erreur.
- **Droits et flux temps réel** — Permissions exigées par endpoint, flux SSE/WebSocket, contrats de synchronisation hors-ligne et événements Kafka consommés par d'autres services.

**Réponse de l'utilisateur :** "En fait gardent ce qui est le plus pertinent et modifies ce qui le plus logique et nécessaires afin d'avoir une éfficacité maximale à la fin tu me feras un rapport complet de ces modifications en fichier markdown pour les autres développeurs(Notement celui de Mobile+BFF, agency et autres) afin qu'ils se conforment."

### D-045 · Arrière-plan · 2026-11-24 05:35 UTC

**Question :** « Déléguez le traitement en arrière-plan aux modules métier des couches inférieures » : que signifie « en arrière-plan » ?

Options proposées :

- **Derrière le contrôleur (Recommended)** — Le contrôleur Go-Freelancer garde sa route et son DTO, puis appelle directement, dans la même requête, les cas d'usage des modules inférieurs (delivery-core, actor-core...). C'est de la délégation synchrone, pas de tâche asynchrone.
- **Asynchrone par événements** — Le contrôleur répond puis un événement Kafka déclenche le traitement dans les modules inférieurs. Cela change le timing des réponses et l'ordre de lecture après écriture.
- **Les deux selon le cas** — Synchrone pour ce que le client attend dans la réponse, asynchrone pour les effets secondaires. Vous me dites lesquels.

**Réponse de l'utilisateur :** Derrière le contrôleur (Recommended)

### D-046 · Identifiants · 2026-11-24 05:35 UTC

**Question :** Identifiants : l'API expose aujourd'hui des identifiants Go-Freelancer (id de livraison, id d'annonce, id de livreur...). Si l'entité sous-jacente devient celle du cœur, que doit voir le client ?

Options proposées :

- **Mêmes ids qu'aujourd'hui (Recommended)** — Les ids déjà connus du mobile/BFF ne changent jamais ; si le cœur a un id différent, je garde une table de correspondance interne.
- **Ids du cœur partout** — L'API expose les ids du cœur dès qu'ils existent ; les anciens ids restent acceptés en entrée pendant une période de transition.
- **Je ne sais pas** — Dites-moi si le mobile ou le BFF mémorise ces ids (cache local, liens, notifications déjà envoyées) et je tranche.

**Réponse de l'utilisateur :** Pour ce cas, on utilise les ids du coeur partout et on force tous les autres développeurs à faire pareil et c'est non négociable.

### D-047 · Manque en bas · 2026-11-24 05:35 UTC

**Question :** Quand un module inférieur ne couvre pas un besoin de Go-Freelancer (ex. urgence NORMAL alors que le cœur a SAME_DAY/SCHEDULED, ou les codes de remise, les invitations, la grille de prix par véhicule), que dois-je faire ?

Options proposées :

- **Garder dans Go-Freelancer (Recommended)** — Go-Freelancer conserve seulement ce que les couches inférieures ne font pas, comme vous l'avez demandé. Je ne touche pas aux modules inférieurs.
- **Ajouter au module inférieur** — J'étends delivery-core / actor-core / resource-core pour que ce soit réutilisable par Agency et Link ; plus propre mais je modifie du code d'autres équipes.
- **Au cas par cas** — Je vous liste chaque manque avec les deux options et vous choisissez avant que j'écrive du code.

**Réponse de l'utilisateur :** Si nécessaire modifier les modules des couches inférieures par ajout pour qu'il soit le plus global possible et accessibles à tous les modules de corebackend.

### D-048 · Seuil rupture · 2026-11-24 05:46 UTC

**Question :** Rupture de contrat : « modifie ce qui est le plus logique et nécessaire ». Qui décide, au cas par cas, qu'une rupture est justifiée ?

Options proposées :

- **Je décide, je documente (Recommandé)** — Je casse un contrat seulement si garder l'ancien oblige à garder un doublon ou une logique parallèle. Chaque rupture est listée (avant/après, exemple JSON, impact mobile/BFF) dans le rapport. Pas de validation avant.
- **Vous validez chaque rupture** — Je vous soumets la liste des ruptures de chaque lot avant de les appliquer. Plus lent, aucune surprise.
- **Ruptures par lot** — Je vous demande une validation une fois par lot (enums, livraison, annonces...), pas par endpoint.

**Réponse de l'utilisateur :** Je décide, je documente (Recommandé)

### D-049 · Données · 2026-11-24 05:46 UTC

**Question :** Données existantes : passer aux identifiants du cœur change les clés des lignes déjà présentes dans les tables Go-Freelancer. Que fait-on des données actuelles (livraisons, annonces, profils, paiements) ?

Options proposées :

- **Les migrer vers les ids du cœur** — Migrations Liquibase qui recopient/relient les lignes existantes aux entités du cœur et réécrivent les références. Plus sûr, plus long.
- **Aucune donnée réelle à garder** — Comme pour le wallet : les tables dupliquées sont supprimées ou recréées, sans reprise. Vous confirmez qu'il n'y a pas de données de production Go-Freelancer à préserver.
- **Je ne sais pas** — Dites-moi si la production tourne déjà avec de vraies livraisons Go-Freelancer ; sinon je pars sur une migration prudente par défaut.

**Réponse de l'utilisateur :** Les migrer vers les ids du cœur

### D-050 · Rapport · 2026-11-24 05:46 UTC

**Question :** Le rapport pour les autres développeurs : quel format voulez-vous ?

Options proposées :

- **Un fichier par public (Recommandé)** — Un markdown pour Mobile+BFF (routes, JSON, ids, erreurs), un pour Agency et autres modules coreBackend (ajouts dans les modules inférieurs à réutiliser), plus un journal technique global. Dans docs/.
- **Un seul fichier** — Un seul markdown avec une section par public et un tableau avant/après.
- **Mis à jour à chaque lot** — Je tiens le rapport à jour dans chaque commit pour que chacun puisse suivre sans attendre la fin.

**Réponse de l'utilisateur :** Un fichier par public (Recommandé)

### D-051 · Propre à Go · 2026-11-24 05:46 UTC

**Question :** Ces concepts n'ont pas d'équivalent dans les couches inférieures et me semblent propres à Go-Freelancer : messages de négociation, invitations à un besoin, codes de remise, favoris (bookmarks), profils visuels et photos de relais, horaires d'ouverture. Qu'en faisons-nous ?

Options proposées :

- **Les laisser dans Go-Freelancer (Recommandé)** — Ils restent dans le module, mais rattachés aux ids du cœur (livraison, colis, annonce, profil).
- **Les remonter dans le cœur** — Je les rends génériques dans delivery-core / actor-core / geo-core pour qu'Agency et Link les réutilisent.
- **Me proposer d'abord** — Pour chacun je vous dis qui d'autre en aurait besoin et vous tranchez.

**Réponse de l'utilisateur :** Les laisser dans Go-Freelancer (Recommandé)

### D-052 · Fidélité · 2026-11-24 06:12 UTC

**Question :** Fidélité (H3) : le cœur (tp-core) fait gagner 10 points par livraison et passe SILVER à 500 points. Go-Freelancer utilise 10/25/50 commandes. Lesquels garder ?

Options proposées :

- **Seuils du cœur** — Le cœur fait foi, comme vous l'avez demandé. Des clients existants peuvent rétrograder ; leurs points sont recalculés à 10 par commande lors de la migration.
- **Garder 10/25/50** — J'ajoute au cœur une politique de seuils paramétrable, générique, et Go la règle sur 10/25/50 commandes. Aucun client ne change de niveau.

**Réponse de l'utilisateur :** Seuils du cœur

### D-053 · Identité · 2026-11-24 06:12 UTC

**Question :** Identité du client (H1) : le client Go sera identifié côté cœur par son `actorId` (celui du JWT), avec son profil dans actor-core. Est-ce bien ce que vous voulez ?

Options proposées :

- **Oui, actorId partout** — Profil de référence : `client_profiles` d'actor-core. La fidélité et les notes tp-core utilisent le même actorId.
- **Non, autre identifiant** — Vous précisez quel identifiant du Kernel doit servir de clé client ; je mets L3 en pause pour cette partie.

**Réponse de l'utilisateur :** Oui, actorId partout

### D-054 · Mot de passe · 2026-11-24 06:12 UTC

**Question :** Authentification locale (H8) : Go-Freelancer garde encore des restes de mot de passe local (`password_hash`, `/api/auth/setup-password`, `/request-password-reset`) alors que l'auth passe par le Kernel. Que faire ?

Options proposées :

- **Supprimer en clôture** — Routes et colonnes retirées dans le changeset de clôture, après vérification qu'aucun client ne les appelle. Rupture d'API documentée pour Mobile/BFF.
- **Les garder** — On ne touche pas à ces routes ; elles restent dans Go jusqu'à nouvel ordre.

**Réponse de l'utilisateur :** Supprimer en clôture

### D-055 · Disque plein · 2026-11-25 20:56 UTC

**Question :** Le disque est plein à 100 % (400 Mo libres) et les agents L1, L2 et L3 en ont besoin pour compiler et lancer leurs tests. Docker occupe de la place récupérable : 18 Go de cache de build, 3,7 Go de volumes inutilisés, 6,5 Go d'images inutilisées. Que puis-je supprimer ?

Options proposées :

- **Cache de build seulement** — `docker builder prune -f` : libère environ 18 Go. Aucune donnée, image ni volume n'est touché ; les prochains `docker build` seront juste plus lents la première fois.
- **Cache + volumes orphelins** — En plus, `docker volume prune -f` : environ 3,7 Go. Supprime les volumes qu'aucun conteneur n'utilise (bases de tests jetables, mais peut-être aussi d'anciennes données locales que vous voudriez garder).
- **Je m'en occupe** — Je ne supprime rien ; vous libérez de la place vous-même.

**Réponse de l'utilisateur :** Cache de build seulement

### D-056 · Tarifs · 2026-11-25 20:56 UTC

**Question :** Tarification (lot L4, critère non atteint) : certaines anciennes grilles de prix des livreurs n'ont pas encore de politique dans billing-pricing, donc Go-Freelancer lit encore sa table `delivery_person_pricing` en repli. Comment créer ces politiques ?

Options proposées :

- **Reprise au démarrage (Recommended)** — Une reprise Java exécutée une seule fois au démarrage, dans le tenant système, après un comptage des grilles concernées. Ensuite le repli est retiré et la table supprimée en clôture.
- **Changeset Liquibase** — Un paramètre Liquibase fournit le tenant système et un changeset SQL crée les politiques. Il faut que chaque environnement fournisse ce paramètre.
- **Au premier devis** — La politique est créée la première fois qu'un devis est demandé pour ce livreur. Pas de migration, mais la table ancienne reste lue tant que tous les livreurs n'ont pas été sollicités.

**Réponse de l'utilisateur :** Reprise au démarrage (Recommended)

### D-057 · Véhicules · 2026-11-25 23:57 UTC

**Question :** Véhicules des livreurs : resource-core exige pour un véhicule une organisation propriétaire et une capacité maximale (kg), que Go-Freelancer ne connaît pas pour un livreur indépendant, et il n'a pas de cas d'usage de mise à jour. Que fait-on ?

Options proposées :

- **Étendre resource-core (Recommended)** — Ajout générique : organisation propriétaire facultative (véhicule personnel), capacité par défaut selon le type, cas d'usage de mise à jour. Puis Go délègue ses véhicules et la table locale part en clôture.
- **Garder local pour l'instant** — `gofreelancer_vehicles` reste dans Go-Freelancer ; on y revient plus tard.

**Réponse de l'utilisateur :** Étendre resource-core pour traiter aussi ce cas et garder la capacité maximale(kg) obligatoire même pour un livreur indépendant qui déclare un véhicule. Mettre l'organisation propriétaire facultative(a revisé même car risque d'être retirer avec tout le concept de organisation de trois(3) freelancer indépendant avec un chef).

### D-058 · Tarifs types · 2026-11-25 23:57 UTC

**Question :** Tarif des nouveaux types de véhicules (SCOOTER, TRICYCLE, BUS) : aujourd'hui ils prennent par défaut le tarif moto. Que voulez-vous ?

Options proposées :

- **Tarif moto par défaut** — On garde le repli moto jusqu'à ce qu'un administrateur définisse une grille propre à ces types dans billing-pricing.
- **Je fournirai les tarifs** — Vous me donnerez les montants (base, par km, par kg) pour chaque type ; je les mettrai dans billing-pricing.

**Réponse de l'utilisateur :** Définir toi même des tarifs par type dans billing-pricing en faisant des recherches sur internet sur les prix de livraisons et coûts des trajets. Bien noter que le prix fixer automatiquement par Tiibntick n'est pas dínitif car un livreur peu redéfinir les prix lui-même à sa convenance donc prendre ceci en compte(et mentionner également tout ceci dans le rapport .md enregistré conformément à ta stratégie mise en place).

### D-059 · Agrément · 2026-11-25 23:57 UTC

**Question :** Auto-agrément : quand un livreur est projeté dans le cœur, il est aujourd'hui marqué APPROVED automatiquement. Maintenant que le cœur fait autorité sur l'agrément, faut-il garder cela ?

Options proposées :

- **Agrément par un admin** — Un nouveau livreur reste PENDING jusqu'à validation par un administrateur (comme les points relais). Les livreurs déjà actifs gardent leur statut.
- **Garder l'auto-agrément** — Tout livreur projeté est APPROVED d'office, comme aujourd'hui.

**Réponse de l'utilisateur :** Agrément par un admin

### D-060 · Wallet · 2026-11-26 00:18 UTC

**Question :** Wallet : depuis le passage au Kernel, rien dans le Core ne publie plus les événements commission calculée, paiement confirmé et répartition exécutée. Leurs consommateurs (comptabilité, facturation, market, versements) ne reçoivent donc plus rien. Que fait-on ?

Options proposées :

- **Le Core publie (Recommandé)** — Après chaque appel réussi au wallet du Kernel (règlement, paiement, répartition), le service de règlement du Core publie l'événement via l'outbox, au format attendu par les consommateurs. La comptabilité et la facturation refonctionnent, sans dépendre du Kernel.
- **Le Kernel publie** — On demande à l'équipe Kernel (Savio) d'émettre ces événements, par webhook ou Kafka, et le Core s'y abonne. Plus propre à terme, mais cela dépend d'une autre équipe et d'un délai inconnu.
- **Retirer les consommateurs** — On supprime les consommateurs devenus muets. La comptabilité et la facturation interrogent alors le wallet du Kernel à la demande. Moins de code, mais l'écriture comptable automatique des commissions disparaît.

**Réponse de l'utilisateur :** Le Core publie (Recommandé)

### D-061 · Outbox · 2026-11-26 00:18 UTC

**Question :** Outbox : si Kafka est en panne au moment de publier, l'événement passe en échec et n'est jamais renvoyé automatiquement (le relanceur est désactivé depuis septembre). Quelle garantie voulez-vous ?

Options proposées :

- **Relance automatique (Recommandé)** — On réactive un relanceur planifié (verrou ShedLock, une seule instance) qui renvoie les événements en échec ou en attente, avec un délai croissant et un nombre d'essais maximal. Au-delà, l'événement passe en « mort », avec une alerte et un rejeu manuel. Garantie « au moins une fois » : les consommateurs doivent ignorer les doublons (par l'id d'événement).
- **Outbox transactionnelle** — L'événement est écrit dans la même transaction que la donnée métier, puis seul le relanceur publie. C'est la garantie la plus forte, mais elle demande de revoir chaque producteur (transactions R2DBC) : c'est beaucoup plus de travail.
- **Garder le rejeu manuel** — Rien ne change ; un opérateur rejoue les événements en échec. Un événement peut rester perdu tant que personne ne regarde.

**Réponse de l'utilisateur :** Relance automatique (Recommandé)

### D-062 · Bascule · 2026-11-26 00:18 UTC

**Question :** Déploiement : chaque module a maintenant son propre groupe de consommateurs. Au premier démarrage, ces nouveaux groupes reliraient tout l'historique des topics : notifications envoyées une seconde fois, incidents rouverts, etc. Comment faire la bascule ?

Options proposées :

- **Copier les positions (Recommandé)** — Avant la bascule, un script recopie, partition par partition, la position de l'ancien groupe commun (`tiibntick-core`) vers chaque nouveau groupe. Les nouveaux groupes reprennent exactement là où l'ancien s'était arrêté : rien n'est perdu ni rejoué. Je fournis le script et la procédure (runbook).
- **Repartir de la fin** — Avant la bascule, on place les nouveaux groupes à la fin de chaque topic (`--reset-offsets --to-latest`). C'est simple, mais les événements publiés pendant l'arrêt sont perdus pour ces groupes.
- **Paramètre « latest »** — Les nouveaux groupes démarrent à la fin du topic (`auto-offset-reset=latest`), sans script. C'est le plus simple, mais c'est la même perte que l'option précédente, et le comportement change aussi pour tout futur groupe.

**Réponse de l'utilisateur :** Il faut que tu proposes encore autre chose ici car je ne veux pas une méthode qui demandera d'exécuter soi-même(le développeur responsable ou le devops) un script pour appliquer éfficacement les modifications. Donc ŕeanalises et proposes à nouveau.

### D-063 · Doublons · 2026-11-26 00:18 UTC

**Question :** Doublons : avec la relance automatique, un même événement peut être reçu deux fois. Faut-il rendre tous les consommateurs idempotents, c'est-à-dire qu'un événement déjà traité soit ignoré grâce à son id ?

Options proposées :

- **Oui, partout (Recommandé)** — Une table commune des événements traités, par groupe, et un filtre partagé appliqué à tous les consommateurs. Aucun double effet : notification, crédit de fidélité, écriture comptable, incident.
- **Seulement les sensibles** — Uniquement là où un doublon coûte : argent (wallet, comptabilité, fidélité) et notifications. Moins de travail ; les autres consommateurs restent « au moins une fois ».

**Réponse de l'utilisateur :** Oui, partout (Recommandé)

### D-064 · Bascule auto · 2026-11-26 00:24 UTC

**Question :** Bascule des groupes Kafka sans aucun script manuel : quelle méthode automatique voulez-vous ?

Options proposées :

- **L'appli recopie (Recommandé)** — Au démarrage, avant que les consommateurs écoutent, l'application elle-même (Kafka AdminClient) recopie la position de l'ancien groupe commun vers chaque nouveau groupe qui n'en a pas encore. Elle le fait une seule fois, sous verrou entre instances, puis lance les consommateurs. Rien n'est perdu ni rejoué, et personne n'exécute quoi que ce soit. La table anti-doublons sert de filet de sécurité.
- **Fin du topic + anti-doublons** — Les nouveaux groupes démarrent à la fin du topic ; zéro code de bascule. Inconvénient : les événements publiés pendant l'arrêt du déploiement sont perdus pour ces groupes.
- **Début + anti-doublons pré-rempli** — Les nouveaux groupes relisent tout l'historique, mais au démarrage l'application marque comme « déjà traités » tous les événements antérieurs à la position de l'ancien groupe. Aucune perte, mais relecture complète des topics (lent si l'historique est gros) et plus de code.

**Réponse de l'utilisateur :** Déjà par du principe que pour le moment il n'y a aucune données, notifications en production à conserver et adaptes encore mieux tes propositions.

### D-065 · Départ groupe · 2026-11-26 00:26 UTC

**Question :** Sans données de production à conserver, il n'y a rien à « basculer » : la question devient seulement où un groupe de consommateurs commence quand il démarre pour la première fois. Que choisissez-vous ?

Options proposées :

- **Début + anti-doublons (Recommandé)** — Aucun code de bascule, aucune action manuelle. Un groupe neuf lit depuis le début du topic (`earliest`), donc il ne perd jamais un événement publié avant son premier démarrage. La table anti-doublons (que vous avez validée) empêche tout double effet. Les environnements de dev/staging qui ont déjà un vieil historique sont simplement remis à zéro par leur propre déploiement (topics recréés), ce qui est documenté dans RUN_LOCAL.
- **Fin du topic** — Un groupe neuf commence à la fin (`latest`) : jamais de relecture d'historique, même en dev/staging. Mais un événement publié avant le tout premier démarrage d'un consommateur (par exemple pendant un déploiement) est perdu pour lui.

**Réponse de l'utilisateur :** Début + anti-doublons (Recommandé)

### D-066 · États colis · 2026-11-26 00:49 UTC

**Question :** Cycle du colis : les 10 états de trust sont repris tels quels (CREATED, ASSIGNED, PICKED_UP, IN_TRANSIT, AT_RELAY_HUB, OUT_FOR_DELIVERY, DELIVERED, DELIVERY_FAILED, UNDER_DISPUTE, RETURNED). Pour intégrer litiges et retours de façon homogène, quels états ajouter ?

Options proposées :

- **Retour complet + pertes (Recommandé)** — Ajout de RETURN_REQUESTED, RETURN_IN_TRANSIT (retour en cours vers l'expéditeur ou un relais), puis RETURNED (déjà présent, final), et de deux états finaux issus d'un litige : LOST (colis perdu) et DAMAGED (colis endommagé, indemnisé). UNDER_DISPUTE mémorise l'état d'avant et y revient si le litige est rejeté.
- **Retour minimal** — Ajout du seul RETURN_IN_TRANSIT. UNDER_DISPUTE revient à l'état précédent à la clôture du litige. Pas d'état perdu/endommagé : l'issue du litige reste dans le module litige.
- **Retour + attente relais** — Comme « complet », avec en plus AWAITING_PICKUP (colis au relais, en attente du destinataire) distinct de AT_RELAY_HUB (colis au relais en transit vers ailleurs).

**Réponse de l'utilisateur :** Retour complet + pertes (Recommandé)

### D-067 · Retour · 2026-11-26 00:49 UTC

**Question :** Un retour à l'expéditeur : est-ce la même livraison qui continue, ou une nouvelle livraison (mission inverse) pour le même colis ?

Options proposées :

- **Nouvelle livraison (Recommandé)** — Le retour crée une livraison « retour » liée au même colis (avec son livreur, son prix, ses codes de remise). Le colis garde tout l'historique à travers ses livraisons. Les états de la livraison restent simples.
- **Même livraison** — La livraison passe en états de retour (RETURNING, RETURNED). Plus simple à suivre pour un seul livreur, mais mélange aller et retour (prix, preuves, commission).

**Réponse de l'utilisateur :** Nouvelle livraison (Recommandé)

### D-068 · Déclencheurs · 2026-11-26 00:49 UTC

**Question :** Qu'est-ce qui déclenche un retour du colis ? (plusieurs choix possibles)

Options proposées (choix multiple) :

- **Échecs répétés** — Après un nombre maximal de tentatives de livraison échouées (configurable, par exemple 3).
- **Refus du destinataire** — Le destinataire refuse le colis à la remise.
- **Non retiré au relais** — Le colis reste au point relais au-delà de la durée de garde gratuite (storageDays) sans être retiré.
- **Décision de litige** — Un litige se conclut par un retour à l'expéditeur (ou l'expéditeur annule après enlèvement).

**Réponse de l'utilisateur :** Échecs répétés, Refus du destinataire, Non retiré au relais, Décision de litige

### D-069 · Propriétaire · 2026-11-26 00:49 UTC

**Question :** Qui porte et fait évoluer l'état du colis ?

Options proposées :

- **delivery-core (Recommandé)** — Le Parcel de delivery-core reçoit son cycle d'états. Il est mis à jour dans la même opération que la livraison (pas d'écart possible), et par les cas d'usage litige/retour. trust se contente d'ancrer ces états en blockchain et réutilise le même enum (fin du doublon).
- **Module colis dédié** — Nouveau module (ex. tnt-parcel-core) qui écoute les événements de livraison et de litige et fait évoluer le colis. Découplage plus fort, mais état éventuellement en retard sur la livraison (asynchrone).

**Réponse de l'utilisateur :** delivery-core (Recommandé)

### D-070 · États incident · 2026-11-26 00:52 UTC

**Question :** Incidents dans les états de la livraison (seul le livreur déclare) : quels états ajouter à la livraison ? Aujourd'hui il n'existe que PAUSED_BY_INCIDENT.

Options proposées :

- **4 états (Recommandé)** — INCIDENT_REPORTED (le livreur a déclaré ; la livraison continue si l'incident n'est pas bloquant), PAUSED_BY_INCIDENT (bloquant, en attente de traitement), INCIDENT_HANDOVER (le colis est remis à un livreur remplaçant), puis retour à l'état d'avant à la résolution ; ou FAILED si l'incident est jugé sans issue. Le détail du traitement (en examen, escaladé, résolu, clos) reste dans le cycle propre de l'incident, avec ses événements.
- **Tout dans la livraison** — La livraison porte aussi INCIDENT_UNDER_REVIEW, INCIDENT_ESCALATED, INCIDENT_RESOLVED. Tout est lisible sur la livraison, mais l'état de la livraison double celui de l'incident (risque d'écart).
- **État + champ incident** — La livraison garde PAUSED_BY_INCIDENT seulement, et porte un champ séparé incidentStatus (copie de l'état de l'incident en cours).

**Réponse de l'utilisateur :** 4 états (Recommandé)

### D-071 · Auto-incidents · 2026-11-26 00:52 UTC

**Question :** « Seul un livreur peut déclarer un incident » : aujourd'hui le système ouvre aussi des incidents automatiquement (rupture de SLA, anomalie GPS, zone dangereuse). Que fait-on de ces détections ?

Options proposées :

- **Alertes, pas incidents (Recommandé)** — Les détections automatiques deviennent des alertes (événements Kafka et notifications au livreur, à l'agence, au support), qui invitent le livreur à déclarer. Seul le livreur crée un incident.
- **Garder l'automatique** — Le livreur déclare manuellement, mais le système peut aussi ouvrir un incident tout seul en cas de détection grave.
- **Livreur ou support** — Le livreur déclare ; le support (administrateur) peut aussi en ouvrir un pour lui. Les détections deviennent des alertes.

**Réponse de l'utilisateur :** Alertes, pas incidents (Recommandé)

### D-072 · Échec · 2026-11-26 00:52 UTC

**Question :** Échec de livraison : aujourd'hui FAILED est à la fois « final » et « peut repartir » (contradiction). Que choisissez-vous ?

Options proposées :

- **Tentative puis échec (Recommandé)** — Nouvel état DELIVERY_ATTEMPT_FAILED (non final : nouvel essai possible, compteur de tentatives). Au-delà du maximum configurable, FAILED devient vraiment final et déclenche le retour du colis (nouvelle livraison retour).
- **FAILED final** — FAILED est final, sans nouvel essai : toute nouvelle tentative est une nouvelle livraison.
- **FAILED non final** — FAILED reste non final (nouvel essai possible) ; la fin est seulement l'annulation ou le retour.

**Réponse de l'utilisateur :** Tentative puis échec (Recommandé)

### D-073 · SLA · 2026-11-26 00:52 UTC

**Question :** TIMED_OUT et SLA_BREACHED existent mais rien ne les pose jamais. Que fait-on ?

Options proposées :

- **Événements, pas états (Recommandé)** — On les retire des états (la livraison est toujours en cours quand un délai est dépassé). Un surveillant planifié détecte les retards et publie des alertes (SLA dépassé, délai expiré) avec un indicateur « en retard » sur la livraison.
- **Vrais états** — On garde les deux états et un surveillant planifié y fait passer les livraisons en retard.

**Réponse de l'utilisateur :** Événements, pas états (Recommandé)

### D-074 · Topics · 2026-11-26 00:55 UTC

**Question :** Organisation des topics Kafka pour colis, livraison, incident, litige et annonce (« créer uniquement le nécessaire ») : quel découpage ?

Options proposées :

- **1 topic par agrégat (Recommandé)** — tnt.parcel.events, tnt.delivery.events, tnt.incident.events, tnt.dispute.events, tnt.announcement.events. Le type d'événement est dans l'enveloppe et en en-tête, la clé est l'id de l'agrégat (ordre garanti par colis ou livraison). Les consommateurs filtrent par type. Les ~25 topics actuels qui se chevauchent sont retirés.
- **1 topic par événement** — On garde le style actuel (mission.created, mission.completed, package.updated…) et on complète. Facile à filtrer pour un consommateur, mais beaucoup de topics et l'ordre entre événements d'un même colis n'est plus garanti.
- **Mixte** — Un topic par agrégat pour tous les changements d'état, plus quelques topics métier dédiés pour les événements très consommés (annonce publiée, livraison terminée).

**Réponse de l'utilisateur :** 1 topic par agrégat (Recommandé)

### D-075 · Contenu · 2026-11-26 00:55 UTC

**Question :** Contenu des messages pour les autres plateformes (« afficher et actualiser de leur côté ») : que contient chaque événement ?

Options proposées :

- **État complet (Recommandé)** — Chaque événement porte l'instantané complet de l'objet après le changement (ex. l'annonce entière, le colis entier), plus le type de changement et l'état précédent. Le consommateur actualise son affichage sans rappeler le Core.
- **Id + changement** — L'événement porte l'id, le type et les champs modifiés. Le consommateur rappelle l'API du Core pour le reste. Messages légers, mais plus d'appels.

**Réponse de l'utilisateur :** État complet (Recommandé)

### D-076 · Données perso · 2026-11-26 00:55 UTC

**Question :** Données personnelles dans Kafka (nom, téléphone, adresse du destinataire et de l'expéditeur) : que fait-on ?

Options proposées :

- **Masquées (Recommandé)** — Les événements publics ne portent pas de téléphone ni d'adresse exacte : ville/quartier, coordonnées arrondies, nom abrégé. Les détails restent accessibles par l'API avec les droits.
- **Complètes** — Les événements portent toutes les données. Simple pour les consommateurs, mais toute plateforme abonnée voit les coordonnées personnelles.

**Réponse de l'utilisateur :** Masquées (Recommandé)

### D-077 · Accès Kafka · 2026-11-26 00:55 UTC

**Question :** Les autres plateformes (BFF Mobile, Agency, Link, Market, Point Relais) se connectent-elles directement au Kafka du Core ?

Options proposées :

- **Oui, cluster partagé (Recommandé)** — Elles lisent les topics du Core sur le même cluster, chacune avec son groupe de consommateurs et des droits en lecture seule (ACL). Le guide HTML explique la connexion, les topics, les formats et les bonnes pratiques.
- **Non, passerelle** — Le Core expose les événements autrement (webhooks ou flux SSE/WebSocket) et Kafka reste interne. Plus de code côté Core.
- **Je ne sais pas encore** — Le guide documente les deux possibilités ; je pars sur le cluster partagé.

**Réponse de l'utilisateur :** Oui, cluster partagé (Recommandé)

### D-078 · Cycle incident · 2026-11-26 00:58 UTC

**Question :** Cycle de l'incident (incident-core) : il a déjà 19 états, dont DETECTED (ouvert par le système) et REPORTED (déclaré). Avec « seul le livreur déclare » et « détections = alertes », que fait-on ?

Options proposées :

- **Retirer DETECTED (Recommandé)** — Un incident naît toujours REPORTED (déclaré par le livreur). DETECTED disparaît, car les détections deviennent des alertes séparées. Les 18 autres états (prise en compte, tri, réaffectation, remise du colis, escalade, résolu, clos…) restent et publient chacun un événement.
- **Garder tous les états** — On garde les 19 états ; DETECTED reste mais n'est plus utilisé tant qu'aucune décision ne le réactive.

**Réponse de l'utilisateur :** Retirer DETECTED (Recommandé)

### D-079 · Types · 2026-11-26 00:58 UTC

**Question :** Types d'incident : il en existe environ 150, dont des types système (panne serveur, Kafka, blockchain…) qu'un livreur ne peut pas constater. Que peut déclarer le livreur ?

Options proposées :

- **Sous-ensemble livreur (Recommandé)** — Le livreur choisit parmi les types qu'il peut constater : lui-même, son véhicule, le client, le colis, la route ou la zone, le point relais, le réglementaire et l'humain. Les types SYSTEM_* et AUTOMATION_* ne servent qu'aux alertes et au support.
- **Tous les types** — Le livreur peut choisir n'importe quel type.

**Réponse de l'utilisateur :** Sous-ensemble livreur (Recommandé)

### D-080 · Litige · 2026-11-26 00:58 UTC

**Question :** Qui peut ouvrir un litige sur un colis ? (plusieurs choix possibles)

Options proposées (choix multiple) :

- **Expéditeur (client)** — Le client qui a demandé la livraison.
- **Destinataire** — La personne qui reçoit le colis (colis endommagé, manquant…).
- **Livreur** — Le livreur (paiement contesté, accusation injustifiée…).
- **Point relais / support** — L'opérateur du point relais, ou un administrateur ou agent de support pour le compte d'un client.

**Réponse de l'utilisateur :** Expéditeur (client), Destinataire, Livreur, Point relais / support

### D-081 · Issue litige · 2026-11-26 00:58 UTC

**Question :** Issue d'un litige et état du colis : je propose ce passage automatique. Le validez-vous ?

Options proposées :

- **Valider (Recommandé)** — Plainte rejetée ou accord amiable : le colis revient à son état d'avant le litige. Perte totale indemnisée : LOST. Dommage indemnisé : DAMAGED. Nouvelle livraison ordonnée : nouvelle livraison pour le même colis. Retour ordonné : RETURN_REQUESTED (j'ajoute RETURN_TO_SENDER aux issues possibles).
- **Toujours manuel** — L'issue du litige ne change jamais l'état du colis automatiquement : un administrateur le fait à la main.

**Réponse de l'utilisateur :** Valider (Recommandé)

### D-082 · Point Relais · 2026-11-26 01:01 UTC

**Question :** Annonces : vous citez Go&Freelancer et Point Relais. Dans le code, seul Go-Freelancer crée des annonces (via delivery-core) ; un point relais en est seulement la destination. Qu'entendez-vous par annonce « Point Relais » ?

Options proposées :

- **Relais crée aussi** — Un opérateur de point relais peut publier lui-même une annonce (par exemple pour faire partir un colis qu'il détient vers sa destination). Je l'ajoute, avec les mêmes événements que Go-Freelancer.
- **Annonces vers un relais** — Il s'agit des annonces Go-Freelancer dont la destination ou l'origine est un point relais : elles passent dans le même topic, avec l'information du relais dans le message.
- **Les deux** — Le relais peut créer des annonces, et toute annonce mentionne le relais concerné.

**Réponse de l'utilisateur :** Relais crée aussi

### D-083 · Évts annonce · 2026-11-26 01:01 UTC

**Question :** Quels événements d'annonce publier dans le topic des annonces ?

Options proposées :

- **Tout le cycle (Recommandé)** — Créée, publiée, modifiée, candidature reçue, candidature retirée ou rejetée, livreur sélectionné (attribuée), annulée, terminée. Chaque message porte l'état complet de l'annonce, avec les données personnelles masquées.
- **Changements d'état seulement** — Publiée, attribuée, annulée, terminée ; les candidatures restent internes.

**Réponse de l'utilisateur :** Tout le cycle (Recommandé)

### D-084 · Anciens topics · 2026-11-26 01:01 UTC

**Question :** Anciens topics (mission.created, mission.completed, package.updated…, environ 25) : aucune donnée de production à garder. On les retire ?

Options proposées :

- **Retirer d'un coup (Recommandé)** — Producteurs et consommateurs du Core basculent sur les 5 topics d'agrégat dans le même lot ; les anciens topics, leurs constantes et leurs NewTopic sont supprimés. Le guide indique aux équipes externes les nouveaux noms (correspondance ancien → nouveau).
- **Double publication temporaire** — Pendant une période, le Core publie sur les anciens et les nouveaux topics, le temps que les équipes externes migrent ; puis on retire.

**Réponse de l'utilisateur :** Retirer d'un coup (Recommandé)

### D-085 · Format · 2026-11-26 01:01 UTC

**Question :** Format et versions des messages : comment garantir que les consommateurs externes ne cassent pas quand un message évolue ?

Options proposées :

- **JSON + version (Recommandé)** — Enveloppe JSON commune (eventId, eventType, schemaVersion, occurredAt, aggregateId, tenantId, payload) ; on ajoute des champs sans jamais en retirer ni en renommer ; tout changement cassant crée un nouveau schemaVersion. Les schémas JSON de chaque événement sont dans le guide et vérifiés par des tests.
- **Schema Registry** — Avro ou JSON Schema avec un Schema Registry (Confluent ou Apicurio). Plus robuste, mais nouvelle infrastructure à déployer et à intégrer à chaque plateforme.

**Réponse de l'utilisateur :** JSON + version (Recommandé)

### D-086 · Coût retour · 2026-11-26 01:06 UTC

**Question :** Qui paie la livraison retour du colis vers l'expéditeur ?

Options proposées :

- **Selon la faute (Recommandé)** — Par défaut l'expéditeur paie (refus, absence, non-retrait au relais). Si l'incident ou le litige établit la faute du livreur ou de la plateforme, le retour est gratuit pour lui et imputé au responsable. Le prix suit la grille par type de véhicule.
- **Toujours l'expéditeur** — L'expéditeur paie toujours le retour, quelle que soit la cause.
- **Toujours gratuit** — La plateforme prend le retour à sa charge.

**Réponse de l'utilisateur :** Selon la faute (Recommandé)

### D-087 · Seuils · 2026-11-26 01:06 UTC

**Question :** Seuils de retour : je propose 3 tentatives de livraison au maximum, et un retour quand le colis dépasse la durée de garde du point relais (storageDays du relais, 7 jours par défaut), avec un rappel au destinataire la veille. Tout configurable. Validez-vous ?

Options proposées :

- **Valider (Recommandé)** — 3 tentatives, durée de garde du relais (7 jours par défaut), rappel J-1, configurables par tenant.
- **Autres valeurs** — Précisez vos valeurs dans le champ libre (« Other »).

**Réponse de l'utilisateur :** Je choisi l'option 1. Valider (Recommandé) 3 tentatives, durée de garde du relais (7 jours par défaut), rappel J-1 sauf que je ne suis pas d'accord avec le configurable par tenant mais plus tôt par l'administrateur(à ajouter dans le notes pour la plateforme d'dministration de TiiBntick) de TiiBnTick par contre pour les aspects agences (de TiiBntick agency) où on retrouve en réalité des organisations(avec ids unique) on doit plus tôt permettre un confirabilité par organisation et qui peu et à le droit sera pleinement mis en place par le responsable de agency en fonction du fonctionnement métier de sa plateforme.

### D-088 · Sans exception · 2026-11-26 01:06 UTC

**Question :** « Tout brancher sans exception, de bout en bout en condition réelle » : il y a aussi 33 topics codés en dur sans création, des consommateurs qui attendent des champs que personne n'envoie, et des topics sans producteur ou sans consommateur. Que fait-on de ces derniers ?

Options proposées :

- **Brancher ou supprimer (Recommandé)** — Chaque topic restant a au moins un producteur réel et est déclaré (NewTopic). Un topic sans producteur métier possible est supprimé avec ses consommateurs morts ; un topic sans consommateur interne est gardé seulement s'il sert aux plateformes externes (documenté dans le guide). Les champs manquants sont ajoutés aux producteurs. Preuve : un test sur un vrai broker par topic (production → consommation → effet observé) et une application démarrée en entier sur Kafka/PostGIS/Redis réels.
- **Tout brancher** — On ne supprime rien : chaque topic reçoit un producteur, même si l'événement est peu utile.

**Réponse de l'utilisateur :** Brancher ou supprimer (Recommandé)

### D-089 · Véhicules · 2026-11-26 01:06 UTC

**Question :** Retour de l'agent L3 (véhicules) : aucune table Go-Freelancer ne contient la capacité du véhicule, qui est désormais obligatoire. Les véhicules existants n'ont donc pas été recréés dans le cœur. Que fait-on ?

Options proposées :

- **Le livreur la saisit (Recommandé)** — Comme fait par l'agent : le véhicule est recréé dans le cœur au prochain enregistrement du livreur avec sa capacité ; l'application l'y invite (capacité vide en attendant). Pas de donnée inventée.
- **Capacité par défaut** — Migration avec une capacité par défaut selon le type (ex. moto 30 kg, voiture 300 kg, camion 3 000 kg), à corriger ensuite par le livreur.
- **Poids max accepté** — Reprendre freelancer_eligibility.max_weight_kg (poids maximal que le livreur accepte, pas la capacité du véhicule).

**Réponse de l'utilisateur :** Le livreur la saisit (Recommandé)

### D-090 · Annonce relais · 2026-11-26 01:14 UTC

**Question :** Annonce créée par un point relais : dans quel cas et au nom de qui ?

Options proposées :

- **Colis qu'il détient (Recommandé)** — Le relais publie une annonce seulement pour un colis déposé chez lui (suite de trajet, retour, colis non retiré). L'expéditeur reste le client d'origine ; le relais apparaît comme « publié par » et comme point de départ. Le prix suit la grille et la règle de paiement (faute ou expéditeur).
- **Ses propres envois** — Le relais agit comme un client ordinaire : il expédie ses propres colis, il est l'expéditeur et il paie.
- **Les deux** — Colis détenus (au nom du client d'origine) et envois propres (le relais est expéditeur).

**Réponse de l'utilisateur :** envois propres (le relais est expéditeur) et pour les colis qu'il détient uniquement pour les cas particulier(colis non retiré)

### D-091 · Comptabilité · 2026-11-26 01:14 UTC

**Question :** Relève de l'agent Kafka : la comptabilité enregistre la commission de la plateforme comme une charge de commission livreur, et impute tout paiement non-Orange Money au compte MTN MoMo. On corrige ?

Options proposées :

- **Corriger les deux (Recommandé)** — La commission plateforme (PLATFORM_FEE) va vers un compte de produit (706 prestations), et chaque moyen de paiement (Orange Money, MTN MoMo, espèces, carte, wallet) a son propre compte via une table de correspondance.
- **Plus tard** — Noter le défaut dans le rapport sans le corriger dans ce chantier.

**Réponse de l'utilisateur :** Cette question et ces propositions sont très ambigues et ne prennent pas encore l'infrastructure du kernel au sujet du paiement. Je veux que tu réanalyses cela afin de mieux poser la questions avec de meilleures propositions et recommandation.

### D-092 · Consommateurs · 2026-11-26 01:14 UTC

**Question :** Relève de l'agent Kafka : plusieurs consommateurs lancent leur traitement sans en attendre la fin. Si le traitement échoue après coup, le message est quand même considéré comme traité (perdu). On corrige dans ce chantier ?

Options proposées :

- **Oui, tous (Recommandé)** — Chaque consommateur attend la fin de son traitement (avec un délai maximal) ; un échec déclenche les nouvelles tentatives puis la file des messages morts. Indispensable pour « fonctionnel de bout en bout ». L'agent L3 a déjà trouvé un cas réel : 51 messages donnaient 1 seul crédit de fidélité.
- **Plus tard** — Laisser tel quel et le noter.

**Réponse de l'utilisateur :** Oui, tous (Recommandé)

### D-093 · Remplaçant · 2026-11-26 01:14 UTC

**Question :** Incident bloquant avec remise du colis à un remplaçant (INCIDENT_HANDOVER) : qui choisit le livreur remplaçant ?

Options proposées :

- **Matching auto + validation (Recommandé)** — Le système propose les meilleurs livreurs proches (même classement que le matching), le premier qui accepte est retenu ; le client est notifié. La remise se fait par double confirmation (codes), comme le prévoit déjà incident-core. Pour une livraison d'agence, c'est l'agence qui choisit parmi ses livreurs.
- **Re-publier l'annonce** — L'annonce repasse en publication pour recueillir de nouvelles candidatures ; le client choisit.
- **Support choisit** — Un agent de support ou administrateur désigne le remplaçant.

**Réponse de l'utilisateur :** Matching auto + validation (Recommandé)

### D-094 · Séquestre · 2026-11-26 01:33 UTC

**Question :** Paiement numérique d'une livraison : le Kernel offre maintenant un séquestre réparti (livreur, plateforme, relais/agence), gelable et remboursable. On l'adopte à la place du transfert direct client → livreur ?

Options proposées :

- **Séquestre Kernel (Recommandé)** — À la sélection du livreur, le client confirme une fois (code) et l'argent est mis en séquestre avec les parts : livreur, plateforme (5 %) et, s'il y en a un, relais ou agence. À la remise du colis (code OTP), le Core libère le séquestre. En cas d'incident escaladé ou de litige, il le gèle. Selon l'issue du litige, il rembourse ou tranche. La commission est enfin prélevée. La table locale de blocages et le transfert direct disparaissent.
- **Garder le transfert** — Le client paie le livreur directement, et la commission reste « due » sans être prélevée. On n'utilise pas le séquestre.
- **Les deux** — Séquestre pour les livraisons au-dessus d'un montant ou pour un nouveau client, transfert direct sinon.

**Réponse de l'utilisateur :** Séquestre Kernel (Recommandé)

### D-095 · Espèces · 2026-11-26 01:33 UTC

**Question :** Paiement en espèces : le Kernel suit l'encaissement par le livreur et le reversement des parts (plateforme, relais/agence) depuis son wallet. On l'utilise ?

Options proposées :

- **Encaissement Kernel (Recommandé)** — À la sélection, un encaissement attendu est créé avec ses parts. À la remise, le livreur déclare le montant encaissé. Il reverse ensuite les autres parts depuis son wallet, avec un code. Les montants non reversés sont visibles, et un livreur qui doit trop pourrait être bloqué (à décider par l'administrateur).
- **Suivi local** — On garde le suivi actuel : espèces enregistrées et commission « due » dans le Core, sans reversement contrôlé.

**Réponse de l'utilisateur :** Encaissement Kernel (Recommandé)

### D-096 · Comptabilité · 2026-11-26 01:33 UTC

**Question :** Que doit enregistrer la comptabilité ? L'argent circule uniquement dans les wallets du Kernel, et la plateforme ne touche que sa part.

Options proposées :

- **Livres par propriétaire (Recommandé)** — Chaque organisation tient ses propres livres : la plateforme, chaque agence et chaque relais. La plateforme n'enregistre que sa part : un produit de commission (706) au moment où le séquestre est libéré ou la part reversée, plus les indemnisations sorties du fonds. La part d'un relais ou d'une agence va dans ses propres livres, de même que ce qu'elle doit à la plateforme. Le compte de trésorerie est « wallet Kernel », un par organisation, et non MTN ou Orange : l'opérateur ne compte qu'à la recharge ou au retrait, que gère le Kernel. Le paiement d'un client à un livreur indépendant n'entre dans aucun livre TiiBnTick.
- **Tout dans la plateforme** — La plateforme enregistre la totalité de chaque paiement de livraison (encaissement et reversement au livreur), comme si l'argent passait par elle.

**Réponse de l'utilisateur :** Livres par propriétaire (Recommandé)

### D-097 · Où écrire · 2026-11-26 01:33 UTC

**Question :** Où sont écrites les écritures comptables ? Le Kernel a son propre module comptable (comptes, écritures, journaux, périodes, clôtures).

Options proposées :

- **Kernel (Recommandé)** — Le Core envoie les écritures à la comptabilité du Kernel, comme il le fait déjà pour le wallet et les notifications. Le Core ne tient plus de journal local et garde seulement les correspondances entre ses objets métier et les écritures. La vérification réelle demandera un code MFA de votre part.
- **Core local** — On garde le journal local du Core (plan comptable OHADA déjà présent), en le corrigeant.
- **Local puis Kernel** — Le journal local fait foi maintenant, puis il est synchronisé vers le Kernel par ses travaux de synchronisation.

**Réponse de l'utilisateur :** Kernel (Recommandé)

### D-098 · QO-1 · 2026-11-26 05:14 UTC

**Question :** Livraison — que signifie l'état INCIDENT_REPORTED (incident déclaré par le livreur) ?

Options proposées :

- **État de passage (Recommandé)** — La livraison est INCIDENT_REPORTED seulement le temps du tri de l'incident. Ensuite elle passe en PAUSED_BY_INCIDENT si l'incident bloque, ou revient à son état d'avant s'il ne bloque pas. Un incident non bloquant ne masque donc pas l'état réel (en route, au relais…).
- **État tant qu'ouvert** — La livraison reste INCIDENT_REPORTED tant que l'incident est ouvert, même s'il ne bloque pas. On ne voit alors plus si elle est en route ou au relais.

**Réponse de l'utilisateur :** État de passage (Recommandé)

### D-099 · QO-2 · 2026-11-26 05:14 UTC

**Question :** Qu'est-ce qu'un incident bloquant (qui met la livraison en pause) ?

Options proposées :

- **Règle + forçage livreur (Recommandé)** — Une règle selon le type et la gravité (par exemple accident, panne moteur ou colis volé : bloquant ; route ralentie : non bloquant). Le livreur peut aussi cocher « je ne peux pas continuer », ce qui rend l'incident bloquant.
- **Règle seule** — Seule la règle type/gravité décide.
- **Choix du livreur** — Le livreur seul indique si l'incident le bloque.
- **Tout bloque** — Tout incident met la livraison en pause (comportement actuel).

**Réponse de l'utilisateur :** Règle + forçage livreur (Recommandé)

### D-100 · QO-3 · 2026-11-26 05:14 UTC

**Question :** Une tentative de remise échouée (client absent, injoignable, refus…) est-elle un incident ?

Options proposées :

- **Non, tentative (Recommandé)** — C'est une opération de la livraison : le livreur enregistre la tentative échouée avec un motif (absent, injoignable, refus, mauvaise adresse). Elle est comptée pour le seuil de 3 tentatives, sans ouvrir de dossier d'incident. Un refus du destinataire déclenche directement le retour.
- **Oui, incident** — Chaque tentative échouée est déclarée comme un incident de type CLIENT_* et suit le cycle de traitement d'un incident.

**Réponse de l'utilisateur :** Non, tentative (Recommandé)

### D-101 · QO-12 · 2026-11-26 05:14 UTC

**Question :** Parmi les types « livreur », faut-il retirer de la déclaration ceux qui relèvent d'une détection ou par lesquels le livreur s'accuserait lui-même ? Sont concernés : usurpation GPS, fraude multi-comptes, collusion, livraison fantôme, tentative de vol du colis, déviation de trajet, arrêt prolongé suspect, changement de véhicule ou substitution non déclarés, non-réponses répétées, décès du livreur.

Options proposées :

- **Les exclure (Recommandé)** — Ces types ne sont pas déclarables par le livreur. Ils servent aux alertes automatiques et au support. Un livreur peut déclarer par exemple sa propre urgence médicale, son accident ou une perte de réseau.
- **Tout déclarable** — Tous les types commençant par DRIVER_ restent déclarables par le livreur.

**Réponse de l'utilisateur :** Les exclure (Recommandé)

### D-102 · QO-13 · 2026-11-26 05:19 UTC

**Question :** Incident — que faire de l'état TRANSFERRING_TO_HUB (colis transféré vers un relais pendant un incident) ?

Options proposées :

- **Garder (Recommandé)** — Il est déclenché quand aucun livreur remplaçant n'est trouvé et qu'un point relais est à portée : le livreur dépose le colis au relais, qui le met à l'abri en attendant un remplaçant.
- **Supprimer** — L'état est retiré : sans remplaçant, l'incident reste en attente ou part en escalade.

**Réponse de l'utilisateur :** Garder (Recommandé)

### D-103 · QO-14 · 2026-11-26 05:19 UTC

**Question :** Incident — que faire de l'état PENDING_CONFIRMATION (le gestionnaire propose une résolution, le livreur déclarant confirme ou conteste) ?

Options proposées :

- **Garder (Recommandé)** — Le livreur qui a déclaré confirme que le problème est réglé ou le conteste, avec un délai de confirmation automatique. C'est utile, car c'est lui qui est sur le terrain.
- **Supprimer** — Le gestionnaire résout directement, sans confirmation du livreur.

**Réponse de l'utilisateur :** Garder (Recommandé)

### D-104 · QO-15 · 2026-11-26 05:19 UTC

**Question :** Un incident escaladé en litige : que devient l'incident ?

Options proposées :

- **RESOLVED auto (Recommandé)** — À l'ouverture du litige, l'incident passe RESOLVED avec le motif « transféré en litige » et un lien vers le litige. Le litige prend la main ; on évite deux dossiers ouverts sur le même fait.
- **Reste ESCALATED** — L'incident reste ESCALATED jusqu'à ce qu'un gestionnaire le résolve à la main.
- **CLOSED** — L'incident est clos dès l'ouverture du litige.

**Réponse de l'utilisateur :** RESOLVED auto (Recommandé)

### D-105 · QO-25 · 2026-11-26 05:19 UTC

**Question :** Le support (administrateur) peut-il ouvrir un incident des types SYSTEM_* ou AUTOMATION_* (panne serveur, mauvais matching…) sur une livraison ?

Options proposées :

- **Non, alertes seulement (Recommandé)** — Ces types ne servent qu'aux alertes et aux tickets du support, jamais à un incident de livraison. C'est cohérent avec « seul le livreur déclare ».
- **Oui, le support peut** — Le support peut ouvrir un incident de ces types sur une livraison, par exception à la règle.

**Réponse de l'utilisateur :** Non, alertes seulement (Recommandé)

### D-106 · QO-4 · 2026-11-26 05:21 UTC

**Question :** Retour du colis — qui crée et attribue la livraison retour ?

Options proposées :

- **Annonce retour auto (Recommandé)** — Une annonce « retour » est créée automatiquement en brouillon pour celui qui paie : l'expéditeur, ou le point relais pour un colis non retiré. Elle est publiée et attribuée par le matching habituel, avec le séquestre habituel.
- **Livreur de l'aller** — Le retour est attribué d'office au livreur qui a fait l'aller.
- **Agence ou relais** — L'agence ou le point relais concerné attribue le retour à un livreur.

**Réponse de l'utilisateur :** Annonce retour auto (Recommandé)

### D-107 · QO-5 · 2026-11-26 05:21 UTC

**Question :** Une livraison échoue définitivement à cause d'un incident sans issue. Que devient le colis ?

Options proposées :

- **Automatique + choix (Recommandé)** — Par défaut : si le colis avait été enlevé, il passe RETURN_REQUESTED (retour à l'expéditeur) ; sinon il revient à CREATED, prêt pour une nouvelle annonce. Le gestionnaire qui résout l'incident peut choisir autrement : nouvelle livraison ou retour.
- **Toujours nouvelle livraison** — Le colis revient toujours à CREATED et une nouvelle livraison est créée.
- **Toujours le gestionnaire** — Pas de défaut : le gestionnaire choisit à chaque fois.

**Réponse de l'utilisateur :** Automatique + choix (Recommandé)

### D-108 · QO-6 · 2026-11-26 05:21 UTC

**Question :** Depuis quels états une livraison peut-elle être annulée ?

Options proposées :

- **Jusqu'à l'enlèvement + pause (Recommandé)** — CREATED, ASSIGNED, PICKED_UP et PAUSED_BY_INCIDENT. Une annulation après enlèvement déclenche le retour du colis. Une fois le colis en route ou au relais, on ne peut plus annuler : il faut passer par un échec ou un litige.
- **Avant enlèvement** — Seulement CREATED et ASSIGNED.
- **Tout état non final** — À tout moment avant la fin.

**Réponse de l'utilisateur :** Jusqu'à l'enlèvement + pause (Recommandé)

### D-109 · QO-7 · 2026-11-26 05:21 UTC

**Question :** Un litige est ouvert alors que la livraison est encore en cours. Que se passe-t-il ?

Options proposées :

- **Selon l'objet (Recommandé)** — Si le litige porte sur un retard, la livraison continue et seul l'argent est gelé. Pour tout autre objet (colis endommagé, fraude…), la livraison est gelée : plus aucune transition, sauf un échec. Le colis passe UNDER_DISPUTE dans les deux cas.
- **Toujours gelée** — La livraison est toujours gelée pendant un litige.
- **Jamais gelée** — La livraison continue toujours ; seul l'argent est gelé.

**Réponse de l'utilisateur :** Selon l'objet (Recommandé)

### D-110 · QO-8 · 2026-11-26 05:24 UTC

**Question :** La livraison retour elle-même échoue ou est annulée. Que devient le colis ?

Options proposées :

- **Nouveau retour + seuil (Recommandé)** — Le colis repasse RETURN_REQUESTED et un nouveau retour est organisé. Après 3 retours échoués (réglable par l'administrateur), il est stocké au relais ou par la plateforme et signalé au support, qui décide (destruction, don, déclaration de perte).
- **Toujours réessayer** — Le colis repasse RETURN_REQUESTED, sans limite.
- **Perdu après N** — Après N échecs de retour, le colis passe LOST.

**Réponse de l'utilisateur :** Nouveau retour + seuil (Recommandé)

### D-111 · QO-9 · 2026-11-26 05:24 UTC

**Question :** Que devient l'annonce quand sa livraison échoue définitivement ?

Options proposées :

- **COMPLETED + issue (Recommandé)** — L'annonce passe COMPLETED avec une issue FAILED : elle a bien été servie, un livreur a été choisi. La suite (retour ou nouvelle livraison) passe par une nouvelle annonce.
- **CANCELLED** — L'annonce passe CANCELLED.

**Réponse de l'utilisateur :** COMPLETED + issue (Recommandé)

### D-112 · QO-10 · 2026-11-26 05:24 UTC

**Question :** Destination = point relais : quand le séquestre est-il libéré (le livreur payé) ?

Options proposées :

- **Au dépôt au relais (Recommandé)** — Le livreur est payé quand il dépose le colis au relais, avec la confirmation du relais : son travail est fini. Si le destinataire ne vient pas retirer le colis, cela ne pénalise pas le livreur.
- **Au retrait** — Le livreur n'est payé que quand le destinataire retire le colis au relais.

**Réponse de l'utilisateur :** Au dépôt au relais (Recommandé)

### D-113 · QO-11 · 2026-11-26 05:24 UTC

**Question :** Un livreur est remplacé en cours de route après un incident. Qui reçoit la part livreur du séquestre ? (Le séquestre Kernel ne semble pas permettre de modifier les parts après coup ; un partage demanderait de vérifier ou de demander cette possibilité au Kernel.)

Options proposées :

- **Prorata distance (Recommandé)** — La part est partagée selon la distance parcourue par chacun. Si le Kernel ne permet pas de modifier les parts, on retient « tout au remplaçant » en attendant, avec une compensation au livreur d'origine depuis le fonds, et on fait une demande au Kernel.
- **Tout à l'origine** — Le livreur d'origine garde tout. Simple, et compatible avec le Kernel actuel, mais le remplaçant n'est pas payé par le séquestre.
- **Tout au remplaçant** — Celui qui termine la livraison reçoit tout.

**Réponse de l'utilisateur :** Prorata distance (Recommandé)

### D-114 · QO-19 · 2026-11-26 05:38 UTC

**Question :** Séquestre — part MERCHANT (point relais ou agence) : que contient-elle ?

Options proposées (choix multiple) :

- **Frais de garde du relais** — Quand le colis passe par un relais, ses frais de garde ou de dépôt sont une part MERCHANT du séquestre, payée en même temps que le livreur.
- **Part de l'agence** — Quand le livreur appartient à une agence, sa part va (en totalité ou en partie) à l'agence, qui paie ensuite son livreur.
- **Annonce d'un relais** — Quand le relais est expéditeur ou organisateur (ses envois propres, colis non retiré), sa marge éventuelle est une part MERCHANT.
- **Aucune pour l'instant** — Pas de part MERCHANT : seulement livreur et plateforme.

**Réponse de l'utilisateur :** Frais de garde du relais, Part de l'agence

### D-115 · QO-22 · 2026-11-26 05:38 UTC

**Question :** Le retour est à la charge du livreur (sa faute est établie). Comment le fait-on payer ?

Options proposées :

- **Dette du livreur (Recommandé)** — Le retour est payé tout de suite par le fonds d'indemnisation. Le montant devient une dette du livreur, recouvrée comme un impéyé d'espèces (reversement depuis son wallet, visible et bloquant au-delà d'un seuil fixé par l'administrateur).
- **Retenue sur sa part** — Le montant est retenu sur sa part du séquestre de cette livraison (seulement si elle n'est pas encore libérée, et si le Kernel permet de modifier les parts).
- **Fonds sans recouvrement** — Le fonds paie et l'on ne recouvre rien pour l'instant.

**Réponse de l'utilisateur :** Dette du livreur (Recommandé)

### D-116 · QO-23 · 2026-11-26 05:38 UTC

**Question :** Un litige ordonne un retour ou une nouvelle livraison. Que devient l'argent de l'aller, et qui paie la nouvelle course ?

Options proposées :

- **Rembourser + responsable (Recommandé)** — Le séquestre de l'aller est remboursé au client, sauf si l'aller a vraiment été effectué et que le livreur n'est pas en faute. La nouvelle course est payée par la partie responsable désignée par le litige.
- **L'aller paie** — L'argent de l'aller sert à payer la nouvelle course.

**Réponse de l'utilisateur :** Rembourser + responsable (Recommandé)

### D-117 · QO-24 · 2026-11-26 05:38 UTC

**Question :** La livraison échoue ou est annulée après l'enlèvement. Le livreur est-il payé ?

Options proposées :

- **Selon le responsable (Recommandé)** — Si la faute revient au client ou à l'expéditeur (absent, refus, annulation), le séquestre est libéré et le livreur est payé. Si elle revient au livreur ou à la plateforme, le client est remboursé. Le paiement partiel n'est pas possible avec le Kernel actuel.
- **Toujours remboursé** — Le client est toujours remboursé et le livreur n'est pas payé.
- **Paiement partiel** — Le livreur reçoit une partie (par exemple au prorata). Cela demande une évolution du Kernel, et en attendant on applique « selon le responsable ».

**Réponse de l'utilisateur :** Selon le responsable (Recommandé)

### D-118 · QO-21 · 2026-11-26 05:46 UTC

**Question :** Faut-il retirer le journal local de tnt-accounting-core, maintenant que les écritures vont dans la comptabilité du Kernel ?

Options proposées :

- **Lecture puis suppression (Recommandé)** — On arrête d'y écrire tout de suite. Les tables restent en lecture seule pendant une période de contrôle, puis un changeset Liquibase les supprime, ce qui demandera votre accord explicite. Il n'y a pas de donnée de production à garder.
- **Supprimer tout de suite** — Un changeset supprime les tables du journal local dans ce chantier.
- **Garder en lecture** — On les garde indéfiniment en lecture, pour l'historique.

**Réponse de l'utilisateur :** Lecture puis suppression (Recommandé)

### D-119 · QO-20 · 2026-11-26 05:46 UTC

**Question :** Numéros de comptes des livres (plan OHADA) : l'architecte propose 4671 (séquestre client), 4672 (dette ou créance livreur), 706 (commissions de la plateforme), 6788 (indemnisations) et 411 (clients). Que fait-on ?

Options proposées :

- **Valider ce plan (Recommandé)** — On part sur ces comptes, regroupés en constantes dans une seule table de correspondance, faciles à changer. Votre comptable pourra les ajuster plus tard sans toucher au code métier.
- **Je fournis le plan** — Vous donnez les numéros dans le champ libre (« Other »).

**Réponse de l'utilisateur :** Valider ce plan (Recommandé)

### D-120 · QO-26 · 2026-11-26 05:46 UTC

**Question :** Recouvrement d'une indemnité auprès du responsable (par exemple le fonds paie un client, alors que le livreur ou le relais était en faute) : quand le traiter ?

Options proposées :

- **Dette comme le retour (Recommandé)** — Par cohérence avec la règle du retour à la charge du livreur, l'indemnité devient une dette du responsable (livreur, relais ou agence). Elle est suivie et récupérée par reversement depuis son wallet, et la suspension est décidée par l'administrateur. Cela se fait dans ce chantier.
- **Plus tard** — Pas de recouvrement pour l'instant : le fonds absorbe, et c'est noté dans la spec d'administration.

**Réponse de l'utilisateur :** Dette comme le retour (Recommandé)

### D-121 · QO-28 · 2026-11-26 05:46 UTC

**Question :** Séquestre pour les livraisons d'agence créées directement, sans annonce (l'agence affecte elle-même ses livreurs) ?

Options proposées :

- **Pas de séquestre (Recommandé)** — La facturation de l'agence reste inchangée : l'agence encaisse et paie ses livreurs selon son propre fonctionnement. Le séquestre ne s'applique qu'aux livraisons issues d'une annonce.
- **Séquestre aussi** — Toute livraison, même créée par une agence, passe par le séquestre Kernel.
- **Au choix de l'agence** — Chaque organisation choisit dans ses réglages (réglable par le responsable de l'agence).

**Réponse de l'utilisateur :** Pas de séquestre (Recommandé)

### D-122 · QO-18 · 2026-11-26 05:52 UTC

**Question :** Alertes de retard : seuils et lieu de réglage. Proposé : enlèvement en retard = fin de la fenêtre + 15 min ; livraison en retard = fin de la fenêtre, à défaut un délai selon l'urgence ; ETA dépassée de 30 min ; signal GPS perdu depuis 10 min ; arrêt prolongé de 20 min.

Options proposées :

- **Ces valeurs, réglage admin (Recommandé)** — On retient ces valeurs par défaut, réglables dès maintenant par l'administrateur de TiiBnTick (comme les autres seuils), avec une surcharge possible par organisation Agency. Ajouté à la spec d'administration.
- **Ces valeurs, config** — Ces valeurs dans la configuration de l'application ; le réglage admin viendra plus tard.
- **Autres valeurs** — Précisez-les dans le champ libre.

**Réponse de l'utilisateur :** Ces valeurs, réglage admin (Recommandé)

### D-123 · QO-29 · 2026-11-26 05:52 UTC

**Question :** Un point relais indépendant (hors TiiBnTick Agency) peut-il changer sa propre durée de garde ?

Options proposées :

- **Oui, dans une limite (Recommandé)** — Le relais est une mini-organisation : il peut fixer sa durée de garde (son storageDays) entre un minimum et un maximum fixés par l'administrateur de TiiBnTick. Les autres seuils (tentatives, rappel) restent ceux de la plateforme.
- **Non** — Seule la valeur de la plateforme s'applique aux relais indépendants.
- **Oui, librement** — Le relais fixe librement sa durée de garde.

**Réponse de l'utilisateur :** Oui, dans une limite (Recommandé)

### D-124 · QO-30 · 2026-11-26 05:52 UTC

**Question :** Le client demande une durée de garde (requestedStorageDays) en créant l'annonce. Quel effet ?

Options proposées :

- **Minimum des deux (Recommandé)** — L'échéance est la plus courte entre la demande du client et la durée du relais : le client peut raccourcir, pas allonger gratuitement.
- **Garde payante plus longue** — Le client peut demander plus que la durée du relais en payant des frais de garde supplémentaires (part du relais dans le séquestre).
- **Affichée seulement** — Elle est affichée à titre indicatif ; seule la durée du relais compte.

**Réponse de l'utilisateur :** Minimum des deux (Recommandé)

### D-125 · QO-17 · 2026-11-26 05:52 UTC

**Question :** Coordonnées GPS publiées dans Kafka (données masquées) : quelle précision ?

Options proposées :

- **2 décimales ~1,1 km (Recommandé)** — Assez pour situer un quartier sur une carte, sans révéler l'adresse exacte. Le détail exact reste accessible par l'API, avec les droits.
- **3 décimales ~110 m** — Plus précis : rue ou pâté de maisons.
- **1 décimale ~11 km** — Seulement la zone de la ville.

**Réponse de l'utilisateur :** 2 décimales ~1,1 km (Recommandé)

### D-126 · QO-16 · 2026-11-26 05:58 UTC

**Question :** Nom de l'issue de litige « retour à l'expéditeur » : vos décisions disaient RETURN_TO_SENDER, mais l'architecte a trouvé que RETURN_TO_SENDER_ORDERED existe déjà dans le code, à côté de REDELIVERY_ORDERED. Lequel garder ?

Options proposées :

- **RETURN_TO_SENDER_ORDERED (Recommandé)** — On garde le nom existant, homogène avec REDELIVERY_ORDERED (« nouvelle livraison ordonnée ») : un seul nom pour la notion, rien à renommer.
- **RETURN_TO_SENDER** — On renomme en RETURN_TO_SENDER, comme dans la décision initiale.

**Réponse de l'utilisateur :** RETURN_TO_SENDER_ORDERED (Recommandé)

### D-127 · QO-27 · 2026-11-26 05:58 UTC

**Question :** Topics Kafka hors du périmètre colis/livraison qu'aucun consommateur du Core ne lit (une centaine, listés en annexe de la spec). Je ne peux pas savoir lesquels vos plateformes externes lisent, car je ne consulte pas tiibntick-platforms. Que fait-on ?

Options proposées :

- **Garder et documenter (Recommandé)** — On les garde tous, avec un producteur réel et une déclaration, et le guide HTML les présente comme « destinés aux plateformes externes ». Vous ou les équipes externes pourrez ensuite indiquer ceux qui ne servent à personne, pour les supprimer dans un lot ultérieur.
- **Je fournis la liste** — Vous indiquez dans le champ libre quelles plateformes lisent quels topics ; les autres sont supprimés.
- **Supprimer les non lus** — On supprime dès maintenant tout topic sans consommateur dans le Core ; les plateformes externes demanderont ce dont elles ont besoin.

**Réponse de l'utilisateur :** Garder et documenter (Recommandé)

### D-128 · Adresses · 2026-11-26 05:58 UTC

**Question :** Relève de l'intégration des lots : les adresses et dépôts relais migrés ont encore pour propriétaire l'ancien id de personne Go-Freelancer, et non l'acteur du cœur. Leurs propriétaires risquent de ne plus les voir. On corrige ?

Options proposées :

- **Convertir vers l'acteur (Recommandé)** — Un nouveau changeset Liquibase convertit l'id de personne Go en id d'acteur du cœur (correspondance déjà établie par le lot acteurs), sur les liens d'adresse et les entrées de dépôt relais, avec un test sur une vraie base. C'est conforme à « ids du cœur partout ».
- **Laisser** — Ne rien faire. Les adresses migrées restent rattachées à l'ancien id.

**Réponse de l'utilisateur :** Convertir vers l'acteur (Recommandé)

### D-129 · Relais révoqué · 2026-11-26 05:58 UTC

**Question :** Relève de l'intégration des lots : un livreur peut être révoqué (REVOKED, définitif), mais un point relais ne le peut pas encore dans le cœur. On aligne ?

Options proposées :

- **Ajouter REVOKED (Recommandé)** — Un point relais peut être révoqué définitivement par un administrateur, avec un motif et une notification. Ses colis en garde déclenchent un retour ou un transfert. C'est homogène avec les livreurs et ajouté à la spec d'administration.
- **Suspension seulement** — Un relais peut seulement être suspendu, jamais révoqué.

**Réponse de l'utilisateur :** Ajouter REVOKED (Recommandé)

### D-130 · Bornes garde · 2026-11-26 06:47 UTC

**Question :** Un point relais indépendant peut fixer sa propre durée de garde entre des bornes fixées par l'administrateur (QO-29). Quelles bornes par défaut au démarrage ?

Options proposées :

- **3 à 30 jours (Recommandé)** — Minimum 3 jours, pour laisser au destinataire le temps de venir. Maximum 30 jours, pour éviter que les relais stockent indéfiniment. Le défaut plateforme reste 7 jours, et l'administrateur peut changer ces bornes.
- **1 à 60 jours** — Les garde-fous techniques choisis par l'agent, très larges.
- **Pas de bornes** — Bornes vides tant que l'administrateur ne les a pas fixées : le relais garde alors la durée de la plateforme (7 jours).

**Réponse de l'utilisateur :** 3 à 30 jours (Recommandé)

### D-131 · Plages · 2026-11-26 06:47 UTC

**Question :** Plages de valeurs acceptées par l'API pour chaque seuil (garde-fous contre une erreur de saisie). L'agent a fixé : tentatives 1–10, retours échoués 1–10, garde 1–60 jours, alertes 0 ou 1–1 440 minutes, délais 1–720 heures. On les garde ?

Options proposées :

- **Garder (Recommandé)** — Ces plages évitent les valeurs absurdes (0 tentative, garde de 2 ans) tout en laissant de la marge. Elles sont documentées dans la spec d'administration.
- **Autres plages** — Précisez-les dans le champ libre.

**Réponse de l'utilisateur :** Garder (Recommandé)

### D-132 · Délais · 2026-11-26 06:47 UTC

**Question :** Délai de livraison quand l'annonce n'a pas de fenêtre horaire (sert à l'alerte « livraison en retard »). Repris de la configuration existante : 48 h en standard, 24 h en express, 8 h pour le jour même ; les livraisons programmées ont toujours une fenêtre. Tous réglables par l'administrateur.

Options proposées :

- **Garder (Recommandé)** — 48 h standard, 24 h express, 8 h jour même, réglables par l'administrateur et surchargeables par une agence.
- **Autres valeurs** — Précisez-les dans le champ libre.

**Réponse de l'utilisateur :** Garder (Recommandé)

### D-133 · Surcharge · 2026-11-26 06:47 UTC

**Question :** Surcharge des seuils par une agence : l'agent permet à toute organisation Agency de surcharger tous les seuils (alertes comprises). C'est le responsable de l'agence qui délègue la permission, et l'administrateur peut supprimer une surcharge. Faut-il en plus que l'administrateur autorise chaque agence ?

Options proposées :

- **Libre, sans autorisation (Recommandé)** — Toute agence peut surcharger selon la permission donnée par son responsable, conformément à votre décision. L'administrateur voit toutes les surcharges et peut en supprimer une.
- **Autorisation admin** — On ajoute un interrupteur par agence, que l'administrateur active, avant toute surcharge possible.
- **Seuils limités** — Une agence ne peut surcharger que certains seuils (par exemple la garde et les alertes, pas le nombre de tentatives).

**Réponse de l'utilisateur :** Libre, sans autorisation (Recommandé)

### D-134 · Orphelins · 2026-11-26 07:05 UTC

**Question :** Migration des propriétaires vers l'acteur du cœur (D-128) : certaines adresses migrées n'ont aucune correspondance sûre vers un acteur. Par exemple, les 8 adresses des données de test appartiennent à des personnes sans compte utilisateur. Que fait-on de ces lignes ?

Options proposées :

- **Outil admin de rattachement (Recommandé)** — Les lignes restent telles quelles et sont listées dans la plateforme d'administration. Un administrateur les rattache à la main au bon acteur, ou les supprime. Rien n'est deviné. C'est déjà noté dans la spec d'administration.
- **Rapprocher par e-mail** — Un changeset rapproche les personnes et les comptes par adresse e-mail identique. C'est automatique, mais il y a un risque d'erreur si deux personnes partagent un e-mail ou si l'e-mail a changé.
- **Supprimer** — Les liens sans correspondance sont supprimés (aucune donnée de production à garder).

**Réponse de l'utilisateur :** Supprimer

### D-135 · Révocation · 2026-11-26 07:05 UTC

**Question :** Révocation d'un point relais : depuis quels états peut-on révoquer ? Côté Go-Freelancer, l'agent a choisi APPROVED ou SUSPENDED, comme pour les livreurs. Côté cœur (hub), il l'a permis depuis n'importe quel état. Les deux doivent être homogènes.

Options proposées :

- **Approuvé ou suspendu (Recommandé)** — Partout (cœur et Go-Freelancer), seul un relais APPROVED ou SUSPENDED peut être révoqué, comme pour les livreurs. Un relais encore PENDING est refusé (REJECTED), pas révoqué.
- **Depuis tout état** — Partout, un relais peut être révoqué depuis n'importe quel état non final, PENDING compris. Il faudrait alors aligner les livreurs aussi.

**Réponse de l'utilisateur :** Approuvé ou suspendu (Recommandé)

### D-136 · Code suivi · 2026-11-26 07:11 UTC

**Question :** Aujourd'hui le code de suivi (TNT-AAAAMMJJ-XXXXXXXX) est attribué à la livraison et non au colis. Avec vos décisions, un retour ou une nouvelle livraison ordonnée par un litige crée une nouvelle livraison : le destinataire recevrait alors un autre code. Que fait-on ?

Options proposées :

- **Code au colis (Recommandé)** — Le code de suivi est attribué au colis à sa création et ne change jamais. Il suit le colis à travers toutes ses livraisons (aller, retour, nouvelle livraison). C'est lui que Link, l'application et les QR codes utilisent, et le suivi montre l'historique complet. Chaque livraison garde un identifiant interne. Les routes de suivi existantes sont gardées et cherchent désormais par le code du colis.
- **Code par livraison** — On garde un code par livraison. Pour suivre un retour, il faut le nouveau code, transmis au client par notification.
- **Les deux codes** — Le colis a un code permanent, et chaque livraison son propre code. Les deux sont acceptés pour le suivi.

**Réponse de l'utilisateur :** Code au colis (Recommandé)

### D-137 · Sécurité · 2026-11-26 07:11 UTC

**Question :** Le code de suivi est généré avec un tirage aléatoire non cryptographique : on pourrait deviner des codes et suivre le colis de quelqu'un d'autre. Le suivi par code est public (sans compte). Que fait-on ?

Options proposées :

- **Aléa sûr + données masquées (Recommandé)** — Tirage cryptographique (SecureRandom), même format (32^8 ≈ 1 100 milliards de combinaisons par jour), limitation du nombre de requêtes par adresse IP sur le suivi public. Le suivi public ne montre que l'état, la ville et les horaires, avec les données personnelles masquées comme dans Kafka. Le détail reste réservé aux personnes concernées.
- **Code plus long** — En plus, on allonge la partie aléatoire (12 caractères). Le format change, et les codes déjà émis restent valides.
- **Ne rien changer** — On garde le tirage actuel.

**Réponse de l'utilisateur :** Aléa sûr + données masquées (Recommandé)

### D-138 · États hub · 2026-11-26 11:49 UTC

**Question :** Révocation d'un point relais dans le cœur (D-135 : seulement depuis approuvé ou suspendu). Le hub du cœur n'a pas ces états ; il a ACTIVE, FULL (plein), TEMPORARILY_CLOSED (fermé temporairement) et PERMANENTLY_CLOSED (fermé définitivement). Comment appliquer la règle ?

Options proposées :

- **Statut d'agrément séparé (Recommandé)** — Le hub du cœur reçoit un statut d'agrément distinct (PENDING, APPROVED, SUSPENDED, REJECTED, REVOKED), qui fait foi pour Go-Freelancer et Agency. L'état d'exploitation (ouvert, plein, fermé temporairement) reste à part. La révocation se décide sur l'agrément, exactement comme pour les livreurs, et le relais Go recopie l'agrément du cœur au lieu de le porter lui-même.
- **Correspondance d'états** — On garde les états actuels et on les fait correspondre : ACTIVE ou FULL = approuvé, TEMPORARILY_CLOSED = suspendu, PERMANENTLY_CLOSED = révocation refusée. Cela mélange l'ouverture du relais (horaires, capacité) et sa validation par l'administrateur.
- **Go seulement** — La règle ne s'applique qu'au relais Go-Freelancer ; le hub du cœur accepte la révocation depuis tout état non révoqué.

**Réponse de l'utilisateur :** Statut d'agrément séparé (Recommandé)

### D-139 · Suspension · 2026-11-26 11:49 UTC

**Question :** Suspendre ou réactiver un point relais : l'agent a imposé la même règle que pour les livreurs. On suspend seulement un relais approuvé, on réactive seulement un relais suspendu, et tout autre cas répond 409 (avant, la route répondait toujours 200 sans rien faire). Redemander l'état actuel ne fait rien. Validez-vous ?

Options proposées :

- **Valider (Recommandé)** — Même règle que les livreurs : APPROVED ↔ SUSPENDED, 409 sinon ; un relais en attente ne peut pas être activé sans passer par la validation (KYC). La rupture d'API (409 possible) est documentée pour le Mobile, le BFF et Agency.
- **Plus souple** — On accepte aussi d'activer directement un relais en attente (sans validation KYC séparée).

**Réponse de l'utilisateur :** Valider (Recommandé)

### D-140 · Effet hub · 2026-11-26 11:49 UTC

**Question :** Quand un administrateur suspend un point relais, le hub du cœur doit-il cesser de recevoir des colis ?

Options proposées :

- **Oui, plus de dépôts (Recommandé)** — Un relais suspendu ne peut plus être choisi comme destination et refuse tout nouveau dépôt. Les colis déjà en garde restent retirables par les destinataires jusqu'à la fin de leur garde, puis repartent en retour selon les règles habituelles.
- **Oui, et retour immédiat** — Comme ci-dessus, et en plus les colis en garde sont retournés ou transférés tout de suite.
- **Non** — La suspension ne touche que le compte (connexion, notifications) ; le hub continue de recevoir des colis.

**Réponse de l'utilisateur :** Oui, plus de dépôts (Recommandé)

### D-141 · Routes cœur · 2026-11-26 12:23 UTC

**Question :** Routes d'agrément d'un point relais : aujourd'hui seules les routes d'administration de Go-Freelancer pilotent l'agrément (approuver, refuser, suspendre, réactiver), et le cœur n'a qu'une route de révocation. La future plateforme d'administration couvrira tous les produits. Que fait-on ?

Options proposées :

- **Routes cœur + permission (Recommandé)** — Le cœur expose les routes d'agrément de tout hub relais (Go, Agency, indépendant) sous une permission relay:approve réservée à l'administrateur de TiiBnTick. Les routes Go restent et délèguent au cœur. La plateforme d'administration s'appuie sur les routes du cœur.
- **Seulement via Go** — Pas de route d'agrément dans le cœur tant qu'Agency n'en a pas besoin.

**Réponse de l'utilisateur :** Routes cœur + permission (Recommandé)

### D-142 · Permission · 2026-11-26 12:23 UTC

**Question :** La route PATCH /api/v1/gofp/relay-point-profiles/{id}/status (changer le statut d'un relais) est ouverte à tout le « personnel », alors que suspendre et activer exigent la permission d'administration Go (gofp-admin:manage). On aligne ?

Options proposées :

- **Aligner sur l'admin (Recommandé)** — Changer le statut d'agrément d'un relais exige la même permission d'administrateur que suspendre ou activer. C'est une action d'administrateur, donc journalisée (règle 4 bis). La rupture est documentée pour le Mobile et le BFF.
- **Laisser au personnel** — Le personnel garde ce droit.

**Réponse de l'utilisateur :** Aligner sur l'admin (Recommandé)

### D-143 · Hubs Agency · 2026-11-26 12:23 UTC

**Question :** Agency enregistre ses points relais dans un autre registre (organization-core, tnt_hub_relais) que les hubs du cœur utilisés par Go et l'inventaire (geo-core, relay_hubs). La règle « pas de dépôt dans un relais non agréé » ne s'applique donc pas aux relais d'agence. Que fait-on ?

Options proposées :

- **Registre unique cœur (Recommandé)** — Un seul registre de hubs relais, celui du cœur (geo-core), pour tous les produits, avec l'agrément, l'état d'exploitation et l'organisation propriétaire. Le registre d'organization-core devient un rattachement (quelle agence possède quel hub). Migration des données par Liquibase, dans un lot dédié après le chantier des événements.
- **Appliquer la règle aux deux** — On garde les deux registres et on ajoute le contrôle d'agrément au registre d'Agency aussi.
- **Laisser Agency** — Agency garde son fonctionnement ; la règle ne vaut que pour les hubs du cœur.

**Réponse de l'utilisateur :** Point ce point laisser la gestion à la plateforme Agency sachant que une agence est en réalité une organisation(commerciale ou entreprise) qui possède plusieurs agences comme les antennes autres que le sièges dans d'autres villes quartiers(un peu comme General express voyage sur qui tu peux faire des recherches sur internet pour mieux comprendre le concept que je veux que tu comprennes) mais l'agence(ici par abus de langage confondu avec l'organisation à but lucratif qui possède ses agences è plusieurs endroits communément appelle antenne ou Agence de Yaoundé, Douala, Biyem-assi, Mvan) ne dispose pas de point relais.

### D-144 · Destination · 2026-11-26 12:23 UTC

**Question :** Un besoin Go-Freelancer peut indiquer une destination relais inconnue de Go : elle n'est pas vérifiée (comportement actuel). On la vérifie ?

Options proposées :

- **Refuser si non agréée (Recommandé)** — Toute destination relais est vérifiée dans le registre du cœur : inconnue ou non agréée, le besoin est refusé (409 ou 404). C'est cohérent avec la règle D-140.
- **Laisser** — On garde le comportement actuel.

**Réponse de l'utilisateur :** Refuser si non agréée (Recommandé)

### D-145 · Relais en pause · 2026-11-26 12:56 UTC

**Question :** Un point relais approuvé mais mis en pause par son propriétaire (fermé pour un temps : congés, travaux…) : peut-il être choisi comme destination d'un nouveau besoin ?

Options proposées :

- **Non, refusé (Recommandé)** — Tant qu'il est en pause, le relais n'est pas proposé et un besoin qui le vise est refusé (409), comme un relais non agréé. Les colis déjà en route vers lui restent gérés normalement.
- **Oui, accepté** — La pause n'empêche pas de le choisir : le colis sera déposé à sa réouverture.

**Réponse de l'utilisateur :** Non, refusé (Recommandé)

### D-146 · Relais plein · 2026-11-26 12:56 UTC

**Question :** Un point relais agréé mais plein (capacité atteinte) : peut-il être choisi comme destination d'un nouveau besoin ?

Options proposées :

- **Oui, contrôle au dépôt (Recommandé)** — On l'accepte, car le colis n'arrive que plus tard et la capacité aura pu se libérer. Le contrôle se fait au moment du dépôt : si le relais est toujours plein, le dépôt est refusé et le livreur est orienté vers le relais agréé le plus proche, ou un incident « relais plein » est déclaré.
- **Non, refusé** — Un relais plein n'est pas proposé et un besoin qui le vise est refusé.

**Réponse de l'utilisateur :** Non, refusé

### D-147 · Payeur relais · 2026-11-26 15:11 UTC

**Question :** Quand un colis n'est pas retiré au point relais, c'est le relais qui paie la livraison retour (QO-4). Dans le système, ce payeur est aujourd'hui représenté par l'identifiant du hub, et pas par une personne ou un portefeuille. Qui doit être enregistré comme payeur ?

Options proposées :

- **Acteur exploitant (Recommandé)** — Le payeur est l'acteur du cœur qui exploite le relais (son opérateur). C'est son portefeuille qui alimente le séquestre Kernel et c'est lui qui reçoit le brouillon d'annonce retour à compléter. L'id du hub reste en référence.
- **Id du hub** — On garde l'id du hub comme payeur ; la conversion vers un portefeuille se fera au moment du séquestre.

**Réponse de l'utilisateur :** Le propriétaire ou le responsable d'un point relais n'a pas a payé la livraison pour un colis non retiré quand le client initie la livraison le montant de la livraison est gelé de son wallet pour assurer que la livraison soit payé si le colis arrive au point relais et que le destinataire ne vient pas retirer le colis pour les livraisons qui demandaient une livraison au point relais le montant est définitivement retirer du compte de l'expéditeur pour payer la livraison la durée de l'attente avant que ce processus soit enclanché est le même que celui au bout duquel un colis est déclaré abandonné par le destinataire. Ceci est applicable uniquement pour les cas où c'est possible(l'expéditeur paye la livraison via son wallet) pour tous les autres scénarios marqués d'abord comme non traités pour le moment.

### D-148 · Retour annulé · 2026-11-26 15:11 UTC

**Question :** Une livraison retour annulée avant que le livreur ait récupéré le colis : le colis reste aujourd'hui « retour demandé », sans événement ni nouveau brouillon. Que doit-il se passer ?

Options proposées :

- **Nouveau brouillon (Recommandé)** — Le colis reste « retour demandé », un événement de colis est publié, et un nouveau brouillon d'annonce retour est recréé pour le payeur, qui doit relancer le retour. Rien n'est perdu et le colis n'est jamais bloqué sans suite.
- **Retour abandonné** — L'annulation abandonne le retour : le colis revient à son état d'avant la demande de retour (par exemple en garde au relais).
- **Laisser tel quel** — Le colis reste « retour demandé » sans événement ; un administrateur ou le payeur relance à la main.

**Réponse de l'utilisateur :** Nouveau brouillon (Recommandé)

### D-149 · Dépôt relais · 2026-11-26 15:11 UTC

**Question :** Dans Go-Freelancer, quand un livreur dépose le colis au point relais (et non chez le destinataire), la mission est aujourd'hui considérée comme terminée : ancrage blockchain « mission terminée » et paiement du livreur. Est-ce correct ?

Options proposées :

- **Oui si relais = destination (Recommandé)** — Si le relais était la destination choisie de la livraison, le dépôt termine bien la mission du livreur : ancrage et libération de sa part du séquestre. Si le relais n'est qu'une étape (transfert, colis non livrable), la mission continue et rien n'est payé avant la vraie fin.
- **Paiement au retrait** — Le livreur n'est payé qu'au retrait du colis par le destinataire au relais.
- **Toujours terminé** — On garde le comportement actuel : tout dépôt au relais termine la mission.

**Réponse de l'utilisateur :** Oui si relais = destination (Recommandé)

### D-150 · Colis sans tenant · 2026-11-26 15:11 UTC

**Question :** Un colis enregistré sans organisation ni tenant ne publie aucun événement Kafka « colis créé », car le message exige un tenant. Avec le modèle à tenant système unique, que fait-on ?

Options proposées :

- **Tenant système (Recommandé)** — Tout colis sans tenant explicite est rattaché au tenant système unique de TiiBnTick, et tous ses événements sont publiés. Un test garantit qu'aucun chemin d'enregistrement ne crée un colis sans tenant.
- **Refuser la création** — Créer un colis sans tenant devient une erreur (400).

**Réponse de l'utilisateur :** Tenant système (Recommandé)

### D-151 · Montant gelé · 2026-11-26 15:39 UTC

**Question :** Je veux appliquer exactement votre réponse sur le colis non retiré au relais (le relais ne paie jamais ; le wallet de l'expéditeur est gelé à la création, puis débité définitivement à la fin de la garde). Mais vous venez aussi de valider que le livreur est payé dès le dépôt au relais quand le relais est la destination. Que couvre le montant gelé à la création ?

Options proposées :

- **Garantie du retour (Recommandé)** — À la création d'une livraison vers un relais, le prix de l'aller est mis en séquestre comme d'habitude, et le livreur est payé au dépôt. En plus, le prix estimé du retour est gelé sur le wallet de l'expéditeur. Si le destinataire retire le colis, ce montant est dégelé. S'il ne le retire pas avant la fin de la garde (le délai d'abandon), il est débité définitivement et paie la livraison retour.
- **Aller gardé jusqu'au retrait** — Le séquestre de l'aller n'est libéré qu'au retrait par le destinataire, ou à la fin de la garde (débit définitif de l'expéditeur). Le livreur n'est donc pas payé dès le dépôt : cela remplace la réponse précédente « payé au dépôt ». Le retour serait ensuite une nouvelle livraison payée par l'expéditeur.
- **Débit à l'abandon** — Rien de plus n'est gelé à la création. À la fin de la garde, le prix du retour est prélevé automatiquement sur le wallet de l'expéditeur. Si le solde est insuffisant, le cas est marqué « non traité pour le moment ».

**Réponse de l'utilisateur :** Partiellement d'accord avec 1. Garantie du retour (Recommandé)
     À la création d'une livraison vers un relais, le prix de l'aller est mis en séquestre comme d'habitude, et le livreur est payé au dépôt. En plus, le prix estimé du retour est gelé sur le wallet de l'expéditeur. Si le destinataire
     retire le colis, ce montant est dégelé. Mais par contre je veux préciser que le montant gelé est exactement celui de la somme qui servira a payé le livreur à la livraison au point relais avec tout le mécasnisme des parts(prélèvement plateforme, part du point relais quand concerné et applicable, part livreur, ....) déjà connu.


### D-152 · Garantie de retour · 2026-11-27 04:34 UTC

**Question :** Garantie de retour d'une livraison vers un point relais (D-147, D-151) : le Kernel ne sait geler de l'argent que par un séquestre, et chaque séquestre exige un code envoyé au payeur. Comment l'expéditeur confirme-t-il ce gel ?

Options proposées :

- **Deux codes à la sélection (Recommandé)** — À la sélection d'une livraison vers un relais, le client confirme deux codes : celui du prix de l'aller et celui de la garantie (un second séquestre du même montant, au profit du fonds). Retrait au relais : la garantie est remboursée. Fin de la garde : elle est versée au fonds, qui paie le livreur du retour. Le gel est exact et séparé.
- **Un seul code, double montant** — Un seul séquestre de deux fois le prix : la part garantie va au fonds dès le dépôt au relais. Au retrait, le fonds rembourse l'expéditeur par une indemnité. Un seul code, mais l'argent quitte le wallet de l'expéditeur au dépôt et revient ensuite.
- **Confirmation séparée plus tard** — La sélection reste à un code. Après l'élection, l'expéditeur est invité à confirmer la garantie par une étape distincte (défi puis code). Tant qu'il ne l'a pas fait, la garantie est « non traitée » et visible par l'administrateur.

**Réponse de l'utilisateur :** Deux codes à la sélection (Recommandé)

### D-153 · QO-11 · 2026-11-27 08:30 UTC

**Question :** QO-11 (livreur remplacé en cours de route) : vous aviez choisi « prorata distance ». Le séquestre Kernel ne permet pas de modifier les parts après la mise en séquestre : son API n'a que hold/release/refund/freeze/decision, sans aucun champ de parts. Aujourd'hui, toute la part livreur va au livreur d'origine (provisoire). Que fait-on ?

Options proposées :

- **Fonds paie le remplaçant (Recommandé)** — Le séquestre paie toujours la part au livreur d'origine (parts figées). Le fonds d'indemnisation verse au remplaçant sa part au prorata de la distance et ouvre une dette du même montant sur le livreur d'origine, recouvrée comme les autres dettes. Une demande de modification des parts est aussi faite au Kernel.
- **Tout au livreur d'origine** — On garde le comportement actuel : le remplaçant n'est pas payé par la plateforme. On documente la limite et on fait une demande au Kernel.
- **Attendre le Kernel** — Rien ne change dans le Core pour l'instant. Une demande de route de modification des parts est faite au Kernel ; le prorata sera fait quand elle existera.

**Réponse de l'utilisateur :** Fonds paie le remplaçant (Recommandé)

### D-154 · gdd-final · 2026-11-27 08:30 UTC

**Question :** Clôture GOFP (changeset gdd-final, spec gofp-dedup §4.6) : il supprime les tables et colonnes Go dupliquées par le Core (announcements, payments, notifications*, relay_deposits, gofreelancer_vehicles, evaluations, addresses, packets, colonnes de deliveries…) et les routes de mot de passe local (D-054). C'est irréversible sur une base existante. Je le fais maintenant ?

Options proposées :

- **Oui, avec garde-fous (Recommandé)** — Je retire d'abord le code Go qui lit encore ces tables. Chaque suppression est précédée d'une précondition : on compte les lignes sans contrepartie dans le Core, et la migration s'arrête (HALT) s'il y en a. Le tout est testé sur une base migrée de la version précédente.
- **Plus tard, par vous** — Je ne touche pas à la clôture ; vous la passerez après vérification des données de production. Je documente ce qui reste à supprimer.

**Réponse de l'utilisateur :** Oui, avec garde-fous (Recommandé)

### D-155 · Kernel/e2e · 2026-11-27 08:30 UTC

**Question :** Vérification en direct contre le Kernel et scripts e2e (scripts/e2e) : il faut lancer l'application complète sur le vrai Kernel, et vous devez me donner un code MFA frais au moment des écritures. On le fait quand ?

Options proposées :

- **Maintenant** — Je démarre l'application sur le Kernel, je vous demande le code MFA au moment voulu et je lance les scripts e2e (coursier freelance, flux freelance, présence).
- **Plus tard** — Je m'arrête là pour la partie en direct ; les tests d'intégration (vrais Kafka, PostGIS, Redis ; Kernel simulé par MockWebServer) restent la preuve actuelle.

**Réponse de l'utilisateur :** Maintenant

### D-156 · Conteneurs · 2026-11-27 08:30 UTC

**Question :** Les conteneurs de test tnt-pg-l7, tnt-kafka-l7 et tnt-redis-l7 (créés pour ce chantier) tournent encore. Je les supprime ?

Options proposées :

- **Les garder** — Ils servent encore aux tests d'intégration (KafkaAsyncWiringTest, TntApplicationFullStackIT) : on les supprimera à la fin de tout.
- **Les supprimer** — docker rm -f des trois conteneurs ; il faudra les recréer pour relancer les tests d'intégration.

**Réponse de l'utilisateur :** Les garder

### D-157 · Inbox C-36 · 2026-11-27 19:40 UTC

**Question :** Fusion de main : le lot C-36 de main ajoute une boîte de notifications in-app propre au module Go (table locale « notifications », endpoints /notifications lus par l'app). Votre branche avait posé que le module Go ne garde aucune table de notifications : tout passe par tnt-notify-core et le Kernel (modèles Kernel D-011 ; le Kernel offre un canal IN_APP avec /inbox). Que fait-on de la boîte C-36 ?

Options proposées :

- **Garder C-36 tel quel (Recommandé)** — La table notifications reste la boîte in-app Go (gdd-final-907 ne la supprime plus) ; le garde-fou ne vise plus que notification_annonces/livraisons. L'app de main fonctionne tout de suite ; un écart assumé avec « tout par le Kernel », à reprendre plus tard.
- **Garder l'API, stocker via Kernel** — Mêmes endpoints et mêmes événements, mais chaque notification part au Kernel (canal IN_APP) via tnt-notify-core et la boîte est lue sur /inbox du Kernel. Conforme à votre branche, mais plus long et non prouvable sans test live Kernel (MFA).
- **Retirer C-36** — Votre branche fait foi : boîte in-app locale, endpoints et événements C-36 retirés. L'app de main perd sa boîte de notifications.

**Réponse de l'utilisateur :** Garder l'API, stocker via Kernel

### D-158 · Auto-approb. · 2026-11-27 19:40 UTC

**Question :** Fusion de main : le lot C-57 de main approuve automatiquement un point relais dès que son propriétaire l'enregistre (tnt.gofp.relay.auto-approve, vrai par défaut, plus un rattrapage au démarrage des relais PENDING), « en attendant la plateforme d'administration ». Je l'ai fait passer par votre chemin D-138 (le hub Core est agréé d'abord). Quelle valeur par défaut ?

Options proposées :

- **Vrai par défaut, comme main (Recommandé)** — Les relais sont utilisables tout de suite tant qu'il n'y a pas d'admin ; l'admin peut toujours suspendre ou révoquer. Ajouté à la spec admin (réactiver l'approbation manuelle).
- **Faux par défaut** — Votre branche fait foi : approbation manuelle par un admin (D-138) ; l'auto-approbation reste disponible via TNT_GOFP_RELAY_AUTO_APPROVE=true.

**Réponse de l'utilisateur :** Vrai par défaut, comme main (Recommandé)

### D-159 · Source rôle · 2026-11-27 21:27 UTC

**Question :** Série 1/4 — Où le Core doit-il garder la vérité sur « qui est TNT_ADMIN », pour que le rôle marche quel que soit le tenant de connexion et sans que la personne soit membre du tenant système ?

Options proposées :

- **Registre Core dédié (Recommandé)** — Nouvelle table des administrateurs de la plateforme, une ligne par compte Kernel (id = sub du jeton), lue quel que soit le tid. Elle porte qui a attribué, le type (SYSTEM_OWNER ou ASSIGNED), le tenant d'obtention, les dates et l'auteur de la révocation. Le Kernel n'est plus qu'un miroir facultatif.
- **Étendre tnt_user_role_assignments** — Ajouter des colonnes d'audit à la table actuelle et ignorer le tid pour les rôles de portée SYSTEM. Moins de code, mais on mélange les rôles par tenant et le rôle plateforme, et une révocation supprime la ligne, donc l'historique.
- **Rôles « solution » du Kernel** — Confier le rôle au Kernel (/api/roles/solution) et lire le jeton. Il n'est pas prouvé que le jeton les porte en dehors du tenant système ni qu'un propriétaire de tenant ne puisse pas les fabriquer. Cela dépend aussi d'une autre équipe.

**Réponse de l'utilisateur :** Registre Core dédié (Recommandé)

### D-160 · hasRole · 2026-11-27 21:27 UTC

**Question :** Série 1/4 — Comment corriger le fait qu'un TNT_ADMIN attribué passe @RequirePermission mais échoue sur les plus de 100 contrôles hasRole/hasAnyRole (18 fichiers) qui ne lisent que le jeton ?

Options proposées :

- **Enrichir à l'authent. + garde (Recommandé)** — Un seul point : à la lecture du jeton, le Core ajoute ROLE_TNT_ADMIN (et ce qui va avec) si le registre dit que le compte est admin. Cela couvre d'un coup hasRole, hasAnyRole, @RequirePermission et les gardes manuelles. Un test d'architecture interdit ensuite tout nouveau contrôle qui contournerait ce point.
- **Tout migrer vers @RequirePermission** — Remplacer les plus de 100 annotations par des permissions explicites. Plus propre à terme, mais très gros chantier, risque de régression élevé et effet lent.
- **Les deux, migration par étapes** — Enrichissement tout de suite, puis migration progressive des hasRole vers des permissions, module par module, dans des lots séparés.

**Réponse de l'utilisateur :** Enrichir à l'authent. + garde (Recommandé)

### D-161 · Propriétaire · 2026-11-27 21:27 UTC

**Question :** Série 1/4 — Comment le propriétaire du tenant système obtient-il son entrée SYSTEM_OWNER, qui le garde TNT_ADMIN même quand il se reconnecte plus tard dans un autre tenant ?

Options proposées :

- **Auto à la connexion + bouton (Recommandé)** — Dès qu'un jeton du tenant système avec ROLE_OWNER arrive, le Core crée l'entrée SYSTEM_OWNER une seule fois (attribuée par lui-même, tenant d'obtention = tenant système). Un endpoint « réclamer » permet aussi de le faire explicitement. Personne n'a à y penser.
- **Action explicite seulement** — Le propriétaire, connecté dans le tenant système, appelle lui-même un endpoint pour s'attribuer le rôle. Tant qu'il ne l'a pas fait, il reste admin seulement dans le tenant système.
- **Variable de configuration** — L'identifiant du propriétaire est donné par TNT_SYSTEM_OWNER_USER_ID au déploiement. Pas de dépendance au jeton, mais une valeur de plus à maintenir à chaque environnement.

**Réponse de l'utilisateur :** Auto à la connexion + bouton (Recommandé)

### D-162 · Faille · 2026-11-27 21:27 UTC

**Question :** Série 1/4 — Faille prouvée : un jeton portant ROLE_TNT_ADMIN#TENANT:<autre tenant> (rôle qu'un propriétaire de tenant peut créer chez lui dans le Kernel) obtient system:admin via @RequirePermission. Que fait-on ?

Options proposées :

- **Fermer tout de suite (Recommandé)** — Le Core ne fait plus confiance à aucun rôle privilégié venu du jeton (claims roles et permissions). Seuls CLIENT et FREELANCER restent acceptés. TNT_ADMIN ne vient plus que du registre Core ou de la règle du propriétaire. Un test de non-régression reprend la sonde.
- **Fermer avec la refonte** — Corriger dans le même lot que le registre, sans commit de sécurité séparé.
- **Ne pas toucher** — Garder le comportement actuel (non recommandé : élévation de privilèges).

**Réponse de l'utilisateur :** Fermer tout de suite (Recommandé)

### D-163 · Protection · 2026-11-27 21:27 UTC

**Question :** Série 2/4 — Le TNT_ADMIN du propriétaire du tenant système (entrée SYSTEM_OWNER) ne doit pas pouvoir être supprimé. Jusqu'où va cette protection ?

Options proposées :

- **Liée au tenant système actuel (Recommandé)** — Toute révocation de l'entrée SYSTEM_OWNER est refusée (409) tant que son tenant d'obtention est le tenant système en vigueur, y compris par lui-même. Si le tenant système change, elle redevient une entrée « tenant d'obtention différent », révocable par la révocation de masse.
- **Absolue** — Jamais révocable par l'API, même après un changement de tenant système. Seule une intervention en base peut la retirer.

**Réponse de l'utilisateur :** Liée au tenant système actuel (Recommandé)

### D-164 · Tenant obt. · 2026-11-27 21:27 UTC

**Question :** Série 2/4 — Qu'appelle-t-on le « tenant d'obtention » d'un TNT_ADMIN, enregistré pour chaque attribution et utilisé par la révocation de masse ?

Options proposées :

- **Tenant du jeton de l'attributeur (Recommandé)** — Le tid de celui qui attribue, au moment de l'attribution. Pour SYSTEM_OWNER, c'est le tenant système. On enregistre aussi, pour l'audit, le tenant système en vigueur à ce moment-là.
- **Tenant système en vigueur** — Le tenant système configuré au moment de l'attribution, quel que soit l'espace de l'attributeur. La révocation de masse ne servirait alors qu'après un changement de tenant système.

**Réponse de l'utilisateur :** Je propose Tenant du jeton de l'attributeur sachant que même si l'attributeur est SYSTEM_OWNER il peu se connecter avec un autre tenant et toujours être reconnu TNT_ADMIN puis procéder à l'attribution et à ce moment le tenant d'obtention n'est plus le tenant système.

### D-165 · Révoc. masse · 2026-11-27 21:27 UTC

**Question :** Série 2/4 — Comment se passe la révocation de tous les TNT_ADMIN dont le tenant d'obtention est différent du tenant système ?

Options proposées :

- **Aperçu puis confirmation (Recommandé)** — Un appel en aperçu renvoie la liste exacte et un jeton de confirmation de courte durée. Un second appel avec ce jeton révoque exactement cette liste, en enregistrant l'auteur, le motif et la date. L'entrée protégée du propriétaire n'est jamais touchée.
- **Un seul appel** — Révoque immédiatement avec un motif obligatoire. Plus simple, mais pas de garde-fou contre une erreur.
- **Automatique au changement** — Au démarrage, si le tenant système a changé, le Core révoque tout seul. Pas d'oubli possible, mais un déploiement mal configuré retirerait tous les admins.

**Réponse de l'utilisateur :** Aperçu puis confirmation (Recommandé)

### D-166 · Droits · 2026-11-27 21:27 UTC

**Question :** Série 2/4 — Qui peut faire quoi parmi les TNT_ADMIN ?

Options proposées :

- **Tous attribuent, SYSTEM_OWNER révoque en masse (Recommandé)** — Tout TNT_ADMIN actif peut attribuer le rôle et révoquer un admin ASSIGNED. La révocation de masse est réservée au propriétaire du tenant système. Personne ne révoque l'entrée protégée.
- **Tout réservé au SYSTEM_OWNER** — Seul le propriétaire attribue et révoque. Très sûr, mais il devient un point de passage obligatoire.
- **Tous égaux** — Tout TNT_ADMIN peut attribuer, révoquer et lancer la révocation de masse (comportement actuel étendu).

**Réponse de l'utilisateur :** Tous attribuent, SYSTEM_OWNER révoque en masse (Recommandé)

### D-167 · Contenu rôle · 2026-11-27 21:27 UTC

**Question :** Série 3/4 — Aujourd'hui le propriétaire du tenant système reçoit ROLE_TNT_ADMIN plus 11 autres rôles (AGENCY_MANAGER, FREELANCER, CLIENT…) et des autorités fines. Que reçoit un TNT_ADMIN du registre ?

Options proposées :

- **Même ensemble que le propriétaire (Recommandé)** — Une seule constante partagée : un admin attribué et le propriétaire ont exactement les mêmes autorités. Cohérence maximale, aucun écran admin ne se comporte différemment selon l'origine du rôle.
- **TNT_ADMIN seul pour tous** — Pour tous, propriétaire compris : ROLE_TNT_ADMIN et les autorités admin fines, sans les rôles métier (CLIENT, FREELANCER…). Moindre privilège, mais les endpoints métier qui n'acceptent pas TNT_ADMIN deviennent fermés au propriétaire.

**Réponse de l'utilisateur :** TNT_ADMIN seul pour tous

### D-168 · Cache · 2026-11-27 21:27 UTC

**Question :** Série 3/4 — Le Core consultera le registre à chaque requête authentifiée. Comment le servir sans coût ni délai de révocation ?

Options proposées :

- **Cache court + invalidation (Recommandé)** — Cache mémoire de 60 s par compte, vidé sur toutes les instances dès qu'un rôle est attribué ou révoqué (événement déjà utilisé pour les permissions). Une révocation prend effet en quelques secondes, avec 60 s maximum si l'événement se perd.
- **Pas de cache** — Une requête SQL indexée à chaque appel authentifié (environ 1 ms). La révocation est immédiate, mais la base est sollicitée à chaque appel.

**Réponse de l'utilisateur :** Cache court + invalidation (Recommandé)

### D-169 · Reprise · 2026-11-27 21:27 UTC

**Question :** Série 3/4 — Que fait-on des TNT_ADMIN déjà attribués dans l'ancienne table tnt_user_role_assignments ?

Options proposées :

- **Reprise en LEGACY (Recommandé)** — Un changeset les recopie dans le registre avec le type LEGACY, sans auteur connu, et le tenant système actuel comme tenant d'obtention. Ils restent admins et peuvent être révoqués un par un. Les anciennes lignes TNT_ADMIN cessent d'être lues.
- **Pas de reprise** — Les anciennes attributions sont ignorées : chaque admin doit être réattribué à la main par le propriétaire.

**Réponse de l'utilisateur :** Pas de reprise

### D-170 · Miroir Kernel · 2026-11-27 21:27 UTC

**Question :** Série 3/4 — Faut-il encore recopier le TNT_ADMIN dans le Kernel, sachant que le Core ne fera plus confiance au jeton pour ce rôle ?

Options proposées :

- **Non, Core seul (Recommandé)** — Plus d'écriture Kernel pour TNT_ADMIN : il n'y a plus de 403 possible et plus besoin que la personne soit membre du tenant système. Les rôles par tenant (CLIENT, FREELANCER…) continuent d'aller au Kernel comme avant.
- **Miroir facultatif** — Envoi au Kernel (chemin « solution ») quand c'est possible, sans jamais bloquer. Visible dans les outils du Kernel, mais deux sources à garder alignées.

**Réponse de l'utilisateur :** Non, Core seul (Recommandé)

### D-171 · Ancien chemin · 2026-11-27 21:27 UTC

**Question :** Série 4/4 — L'endpoint actuel POST /api/v1/admin/roles/assignments accepte aussi roleCode=TNT_ADMIN, et l'ancienne table lui donne encore la permission « * ». Que deviennent-ils ?

Options proposées :

- **Rediriger vers le registre (Recommandé)** — Nouveaux endpoints dédiés /api/v1/admin/platform-admins (attribuer, révoquer, lister, historique, réclamer, révocation de masse). L'ancien endpoint garde son contrat mais envoie TNT_ADMIN au registre. Les anciennes lignes TNT_ADMIN ne donnent plus aucune permission (conforme « pas de reprise »).
- **Refuser TNT_ADMIN sur l'ancien** — L'ancien endpoint répond 400 pour TNT_ADMIN en indiquant le nouveau. Plus net, mais les clients qui l'utilisent doivent changer.

**Réponse de l'utilisateur :** Rediriger vers le registre (Recommandé)

### D-172 · Alertes · 2026-11-27 21:27 UTC

**Question :** Série 4/4 — Qui est prévenu quand un TNT_ADMIN est attribué ou révoqué ?

Options proposées :

- **Événement + courriel (Recommandé)** — Événement d'audit Kafka à chaque attribution ou révocation. Courriel (Kernel) au bénéficiaire et au propriétaire du tenant système, pour qu'une attribution suspecte se voie tout de suite.
- **Événement seul** — Trace d'audit uniquement, sans message aux personnes.

**Réponse de l'utilisateur :** Événement + courriel (Recommandé)

### D-173 · JWT Kernel · 2026-11-27 21:27 UTC

**Question :** Série 4/4 — Pour que, à terme, le JWT du Kernel porte des rôles TiiBnTick de confiance, que fait-on ?

Options proposées :

- **Contrôle K19 + demande Kernel (Recommandé)** — J'ajoute aux contrôles du contrat Kernel (K19) : des rôles « solution » TiiBnTick, valables dans tous les tenants et impossibles à fabriquer par un propriétaire de tenant, portés par le jeton. Puis je les teste en réel quand vous fournirez une connexion MFA. Le registre Core reste la vérité tant que ce n'est pas prouvé.
- **Ne rien demander** — Le registre Core suffit, le JWT n'est jamais utilisé pour TNT_ADMIN.

**Réponse de l'utilisateur :** Expliques bien ceci car je ne comprends pas puis repose la question. Surtout au niveau de «demande kernel» cela veut il dire que nous allons demander un ajoute de fonctionnalités au développeurs du kernel ?

### D-174 · Étendue · 2026-11-27 21:27 UTC

**Question :** Série 4/4 — Le registre doit-il servir aussi à d'autres rôles de la plateforme (SUPPORT_AGENT, MEDIATOR), qui ont aujourd'hui le même défaut de dépendre du tenant de connexion ?

Options proposées :

- **TNT_ADMIN seul, table extensible (Recommandé)** — Seul TNT_ADMIN maintenant, mais la table porte un code de rôle (tnt_platform_role_grants) : ajouter SUPPORT_AGENT ou MEDIATOR plus tard sera une décision, sans migration de schéma.
- **Aussi SUPPORT_AGENT et MEDIATOR** — Les trois rôles plateforme passent au registre dès ce lot, avec les mêmes règles d'audit. Plus long et plus de tests.
- **TNT_ADMIN seul, table dédiée** — Table tnt_platform_admins sans code de rôle : plus simple, mais une extension future demandera une migration.

**Réponse de l'utilisateur :** TNT_ADMIN seul, table extensible (Recommandé)

### D-175 · JWT Kernel (reprise) · 2026-11-27 21:27 UTC

**Question :** Série 4/4 (reprise) — Le Kernel a déjà des rôles « solution » (propres à TiiBnTick, pas à un tenant). Il reste à prouver que le jeton les porte dans tous les tenants et qu'un propriétaire de tenant ne peut pas les imiter. Le registre Core reste la vérité dans tous les cas. Que fait-on ?

Options proposées :

- **Vérifier d'abord, demander si manque (Recommandé)** — J'ajoute le contrôle K19 au contrat Kernel et je le teste en réel quand vous fournirez une connexion MFA. Si l'essai montre que la fonctionnalité manque, je rédige une fiche de demande pour l'équipe Kernel, que vous transmettez vous-même. Aucun contact de ma part.
- **Préparer la demande tout de suite** — Je rédige dès maintenant la fiche pour l'équipe Kernel, sans attendre l'essai réel. Vous la transmettez si vous le souhaitez.
- **Ne rien faire côté Kernel** — Le registre Core suffit. Le jeton n'est jamais utilisé pour TNT_ADMIN et aucun contrôle K19 n'est ajouté.

**Réponse de l'utilisateur :** Vérifier d'abord, demander si manque (Recommandé)

### D-176 · Rôles d'agence venus du jeton (P-1) · 2026-11-27 22:09 UTC

**Question :** P-1 : la faille fermée pour TNT_ADMIN existe aussi pour les rôles d'agence/organisation. Un propriétaire de tenant peut se fabriquer « ROLE_AGENCY_MANAGER#… » dans son propre tenant Kernel, et le Core développe alors les permissions de l'agence sans contrôle de portée. Que fait-on ?

Options proposées :

- **Vérifier la portée (Recommandé)** — Le Core ne développe un rôle d'agence/organisation venu du jeton que si l'appartenance est confirmée par ses propres tables (membre de l'agence/organisation). Le reste est ignoré, avec un test de non-régression.
- **Ne plus développer depuis le jeton** — Les rôles d'agence/organisation viennent uniquement des tables du Core (comme TNT_ADMIN). C'est plus strict mais plus gros, et touche le flux Agency.
- **Plus tard** — Laisser en l'état et le noter comme dette de sécurité.

**Réponse de l'utilisateur :** Vérifier la portée (Recommandé)

### D-177 · Transfert de propriété du tenant système (P-2) · 2026-11-27 22:09 UTC

**Question :** P-2 : si le propriétaire du tenant système change dans le Kernel (transfert de propriété, même tenant système), l'ancienne entrée SYSTEM_OWNER reste protégée et active. Que fait-on ?

Options proposées :

- **Bascule auto à la connexion (Recommandé)** — Quand un nouveau propriétaire se connecte dans le tenant système, son entrée SYSTEM_OWNER est créée et l'ancienne passe en ASSIGNED (révocable), motif tracé, alerte aux deux.
- **Action manuelle du nouveau** — Le nouveau propriétaire réclame la propriété ; l'ancien reste protégé jusqu'à ce qu'il le demande explicitement.
- **Ne rien faire** — Un seul SYSTEM_OWNER protégé pour toujours, sauf changement de tenant système.

**Réponse de l'utilisateur :** Bascule auto à la connexion (Recommandé)

### D-178 · Filtre des chemins de tenant (P-4) · 2026-11-27 22:09 UTC

**Question :** P-4 : le filtre des chemins « /tenants/{id}/… » ne laisse passer qu'une permission « * », que les TNT_ADMIN n'ont jamais eue. Un TNT_ADMIN est donc bloqué sur les données d'un autre tenant par ces routes. Faut-il l'ouvrir aux TNT_ADMIN ?

Options proposées :

- **Ouvrir en lecture seule (Recommandé)** — Un TNT_ADMIN passe le filtre pour GET sur tout tenant (support, audit) ; écritures toujours limitées à son tenant. Chaque accès inter-tenant est journalisé.
- **Ouvrir complètement** — Lecture et écriture sur tout tenant pour un TNT_ADMIN, journalisées.
- **Garder fermé** — Un TNT_ADMIN doit se connecter dans le tenant concerné.

**Réponse de l'utilisateur :** Ouvrir en lecture seule (Recommandé)

### D-179 · Contrôles hasRole (P-3) · 2026-11-27 22:09 UTC

**Question :** P-3 : plus de 100 contrôles écrits « hasRole('TNT_ADMIN') » (18 fichiers) fonctionnent désormais, mais restent grossiers. Faut-il les migrer progressivement vers @RequirePermission (permissions fines par action) ?

Options proposées :

- **Migration progressive (Recommandé)** — Chaque fois qu'un contrôleur admin est touché, on remplace hasRole par la permission précise ; un test liste ceux qui restent. Aucun lot dédié.
- **Lot dédié maintenant** — Tout migrer d'un coup dans un lot à part, avec tests.
- **Garder hasRole** — TNT_ADMIN reste un rôle tout-ou-rien sur ces écrans.

**Réponse de l'utilisateur :** Laisser pour le moment et noter comme dette envisageant une migration complète pour plus tard.

### D-180 · Événements véhicule d'un indépendant (point 1 du retour mobile/BFF) · 2026-11-28 06:18 UTC

**Question :** Point 1 (véhicule d'un livreur indépendant → 500) : les 3 événements « véhicule freelance » utilisent l'organisation propriétaire comme tenant et comme clé Kafka, or un indépendant n'en a pas. Aucun module ne consomme ces topics aujourd'hui. Que met-on à la place quand il n'y a pas d'organisation ?

Options proposées :

- **Tenant de la requête (Recommandé)** — Tenant = celui du jeton de l'appelant (le tenant de l'appli), clé = id du véhicule ; on ajoute ownerActorId à l'événement (champ en plus, compatible). Une organisation, quand elle existe, reste la clé comme avant.
- **Propriétaire comme tenant** — Tenant et clé = l'organisation, sinon l'acteur propriétaire. Simple, mais un acteur n'est pas un tenant : l'enveloppe porterait une valeur trompeuse.
- **Ne pas publier pour un indépendant** — On saute l'événement quand il n'y a pas d'organisation. Corrige le 500 mais perd l'information (aucun consommateur aujourd'hui).

**Réponse de l'utilisateur :** Je suis confu ce problème nous ne l'avions pas déjà résolu, détailles mieux ta questions et reposes là avec plus d'explication.

### D-181 · Approbation des livreurs (point 2) · 2026-11-28 06:18 UTC

**Question :** Point 2 (livreur créé PENDING, aucun écran d'approbation) : faut-il une approbation automatique comme pour les relais (D-158) tant que la plateforme d'administration n'existe pas ?

Options proposées :

- **Auto à la création, désactivable (Recommandé)** — Même schéma que D-158 : réglage tnt.gofp.freelancer.auto-approve (vrai par défaut). Le livreur passe APPROVED dès la création ; on coupera le réglage quand la plateforme admin existera. Statut et motif tracés « auto-approve ».
- **Auto quand le dossier est complet** — APPROVED seulement quand le véhicule est enregistré (et pièces fournies). Plus juste, mais il faut fixer la liste exacte des pièces et le flux devient plus long à tester.
- **Rester manuel** — Pas d'approbation automatique ; un TNT_ADMIN approuve via le PATCH (voir question suivante).

**Réponse de l'utilisateur :** Auto à la création, désactivable (Recommandé)

### D-182 · Approbation par un TNT_ADMIN d'un autre tenant (point 2 bis) · 2026-11-28 06:18 UTC

**Question :** Point 2 bis : un admin connecté dans le tenant système reçoit 404 sur PATCH …/freelancer-profiles/{id}/status, car le livreur est cherché dans le tenant du jeton de l'appelant. Que fait-on ?

Options proposées :

- **TNT_ADMIN trouve le livreur partout (Recommandé)** — Pour un TNT_ADMIN, l'approbation cherche le livreur par son id quel que soit son tenant et agit dans le tenant du livreur ; journalisé comme les lectures inter-tenant (D-178). Les autres appelants gardent la règle actuelle.
- **Paramètre tenant explicite** — Ajout d'un paramètre ?tenantId= réservé aux TNT_ADMIN. Plus explicite mais change le contrat de l'endpoint.
- **Ne rien changer** — L'admin se connecte dans le tenant de l'appli (possible depuis le registre TNT_ADMIN).

**Réponse de l'utilisateur :** TNT_ADMIN trouve le livreur partout (Recommandé)

### D-183 · Capacité d'un relais (point 3) · 2026-11-28 06:18 UTC

**Question :** Point 3 (deux capacités de relais) : dans le core, max_deposits du relais est le QUOTA d'abonnement (BASIC 50, STANDARD 200, PREMIUM illimité = -1), pas la place physique ; il sert pourtant à fixer les places du hub à l'approbation (PREMIUM → 10 places). Comment modéliser la capacité ?

Options proposées :

- **Nouveau champ capacité physique (Recommandé)** — Le relayeur déclare dans son profil une capacité en colis (parcel_capacity), modifiable ; elle fixe les places du hub et est répercutée à chaque changement. Le quota d'abonnement reste séparé. Le BFF envoie sa valeur au core au lieu de la garder.
- **Réutiliser max_deposits** — On fait de max_deposits la capacité physique, modifiable par le relayeur. Mélange quota et place : déconseillé.
- **Déduire du volume de stockage** — Places = volume (longueur × largeur × hauteur) ÷ un volume moyen de colis. Automatique mais approximatif, et le relayeur ne contrôle plus le chiffre.

**Réponse de l'utilisateur :** Je ne comprends pas du tout ceci, expliques mieux et repose ta questions avec plus de détails.

### D-184 · Événements véhicule d'un indépendant (reprise de D-180) · 2026-11-28 06:31 UTC

**Question :** Point 1 réexpliqué. Non, ce n'était pas déjà résolu. Quand un livreur enregistre son véhicule, le core l'écrit en base puis annonce « véhicule enregistré » sur Kafka. Chaque annonce porte une étiquette « tenant » (à quel espace elle appartient) et une « clé » (pour garder l'ordre des messages d'un même objet). Le code met partout l'identifiant de l'organisation de livreurs. Le lot L3 (commit 56f5f79a du 26/11) a ajouté les véhicules personnels des indépendants, qui n'ont pas d'organisation, mais n'a pas adapté cette annonce : l'identifiant est vide, l'annonce plante, et comme l'écriture et l'annonce sont dans la même transaction, le véhicule n'est pas enregistré (500). Le test de l'époque simulait l'annonce, d'où le trou. Personne n'écoute ces annonces aujourd'hui : le choix ne change que ce qui est écrit dessus. Que met-on pour un indépendant ?

Options proposées :

- **Tenant de l'appli + id véhicule (Recommandé)** — Étiquette tenant = le tenant dans lequel le livreur est connecté (celui de l'appli) ; clé = l'identifiant du véhicule. On ajoute aussi l'identifiant du livreur propriétaire dans l'annonce (champ en plus, sans casser personne). Pour un véhicule d'organisation, rien ne change. Test réel ajouté sur le cas indépendant.
- **Id du livreur comme tenant** — Étiquette tenant et clé = l'organisation, sinon l'identifiant du livreur. Plus simple, mais l'étiquette « tenant » contiendrait autre chose qu'un tenant, ce qui peut tromper un futur consommateur.
- **Pas d'annonce pour un indépendant** — On n'émet rien quand il n'y a pas d'organisation. Le 500 disparaît, mais l'information n'existe plus sur Kafka pour ces véhicules.

**Réponse de l'utilisateur :** Tenant de l'appli + id véhicule (Recommandé)

### D-185 · Capacité d'un relais (reprise de D-183) · 2026-11-28 06:31 UTC

**Question :** Point 3 réexpliqué. Un relais a deux chiffres différents. (a) Le QUOTA de son abonnement (colonne max_deposits) : combien de dépôts il a le droit de recevoir selon son forfait (BASIC 50, STANDARD 200, PREMIUM illimité) — c'est une limite commerciale. (b) La PLACE dans sa boutique : combien de colis peuvent y être EN MÊME TEMPS. Le core tient (b) dans le « hub » géographique du relais : chaque dépôt ajoute 1 colis présent, chaque retrait en enlève 1, et quand c'est plein le dépôt est refusé. Problème : à l'approbation, le core remplit (b) avec le chiffre (a), une seule fois, et le relayeur ne peut pas le changer ; un PREMIUM (illimité) reçoit même 10 places. Le BFF, lui, garde le chiffre déclaré par le relayeur (parcel_capacity), que le core ignore. Exemple : un relais PREMIUM qui déclare 40 colis, le core refuse le 11e dépôt. Quel chiffre doit fixer la place du relais ?

Options proposées :

- **Place déclarée par le relayeur (Recommandé)** — Nouveau champ « capacité en colis » dans le profil du relais côté core, saisi et modifiable par le relayeur (le BFF y envoie sa parcel_capacity). Il fixe la place du hub et chaque modification y est répercutée. Le quota d'abonnement reste à part, inchangé. Sans valeur déclarée : 10 par défaut (réglage admin).
- **Le quota sert de place** — On garde max_deposits pour les deux usages et on le rend modifiable par le relayeur. Mélange limite commerciale et place physique : déconseillé.
- **Calculée depuis le volume** — Place = volume de stockage déjà saisi (longueur × largeur × hauteur) ÷ un volume moyen de colis. Automatique, mais approximatif, et le relayeur ne contrôle pas le chiffre.

**Réponse de l'utilisateur :** Je choisi 1. Place déclarée par le relayeur (Recommandé)     Nouveau champ « capacité en colis » dans le profil du relais côté core, saisi et modifiable par le relayeur (le BFF y envoie sa parcel_capacity). Il fixe la place du hub et chaque modification y est répercutée. Le quota d'abonnement      reste à part, inchangé. Sans valeur déclarée : 10 par défaut (réglage admin). Et aussi notes bien que le QUOTA d'abonnement de point relais est à revoir car il est problématique en temps normal on ne devrais pas avoir à s'abonner pour pouvoir utiliser tout l'espace disponible de son point relais donc notes cela comme à revoir dans le futur

### D-186 · Nettoyage des données personnelles du dépôt (point 4) · 2026-11-28 06:31 UTC

**Question :** Point 4 : un e-mail nominatif (le même) figure dans 3 documents d'audit, avec des identifiants de compte, d'acteur et d'organisation de notification. Une autre adresse (la vôtre) figure dans le registre des décisions (D-037/D-038, option citée mot pour mot), qui est en ajout seul. Que nettoie-t-on dans le dépôt (nouveau commit) ?

Options proposées :

- **E-mails + ids de comptes, docs d'audit (Recommandé)** — Dans les 3 documents d'audit : e-mail, ids de compte/acteur/organisation de notification remplacés par des libellés (« compte propriétaire du tenant système »…). L'id du tenant système reste (configuration, pas un secret, déjà dans pom.xml et les tests). Le registre n'est pas réécrit ; une note de masquage y est ajoutée.
- **Idem + masquer dans le registre** — Comme ci-dessus, et l'adresse du registre est remplacée par « <adresse du mainteneur> », en dérogeant à la règle d'ajout seul (entrée de rectification citée).
- **Tout, id du tenant système compris** — Masquer aussi l'id du tenant système dans toute la doc (il reste dans pom.xml et les tests, nécessaires au build).

**Réponse de l'utilisateur :** E-mails + ids de comptes, docs d'audit (Recommandé)

### D-187 · Historique du miroir public (point 4 bis) · 2026-11-28 06:31 UTC

**Question :** Point 4 bis : un commit de retrait n'efface pas l'historique déjà recopié sur le miroir public. Réécrire l'historique (git filter-repo + force-push) casse toutes les copies locales et les PR ouvertes, et c'est vous qui poussez. Que fait-on ?

Options proposées :

- **Pas de réécriture (Recommandé)** — Commit de nettoyage seulement. L'adresse déjà publiée reste dans l'historique ; si elle est sensible, mieux vaut la considérer comme exposée (filtrage anti-spam). Aucun impact sur les développeurs.
- **Préparer la réécriture** — Je rédige une procédure pas à pas (git filter-repo sur une copie, vérifications, commandes de force-push que vous lancerez vous-même, message aux développeurs). Je n'exécute rien sur les dépôts distants.
- **Miroir privé** — Rendre le miroir yowyob/tiibntick-core privé (réglage GitHub que vous faites), sans réécrire l'historique.

**Réponse de l'utilisateur :** Pas de réécriture (Recommandé)

> **Note de masquage (2026-11-28, D-186).** Les documents d'audit `docs/audits/remediation/single-system-tenant.md`,
> `kernel-notifications-delegation.md` et `kernel-request-notification-organization.md` ne contiennent plus d'adresse
> e-mail ni d'identifiant de compte, d'acteur, d'application cliente ou d'organisation de notification. Le présent
> registre, en ajout seul, n'est pas réécrit : l'adresse citée mot pour mot dans l'option de D-037/D-038 y reste, sans
> autre usage. L'historique git déjà publié n'est pas réécrit (D-187).

### D-188 · Déploiement et TNT_SYSTEM_TENANT_ID (retour mobile/BFF du 30/11, point 1) · 2026-11-30 10:12 UTC

**Question :** Point 1 d'Ulrich (« TNT_SYSTEM_TENANT_ID est-elle posée ? ») : la variable est exigée par le compose de prod depuis septembre, donc posée ; la prod tourne sur l'image 1fd5baf du 27/11 parce que la nouvelle image a été retirée (boucle de démarrage signalée par Savio, cause pas encore confirmée faute de logs). Que répond-on à Ulrich ?

Options proposées :

- **Attendre les logs (Recommandé)** — Variable posée depuis septembre ; la vraie cause de la boucle n'est pas confirmée (Liquibase HALT sur les données de prod probable). Ulrich ne pousse rien vers la prod avant que Savio ait les logs et que la cause soit corrigée.
- **Feu vert immédiat** — On lui dit que la variable est posée et qu'il peut pousser core puis BFF tout de suite, au risque que la nouvelle image boucle encore en prod.
- **Je vérifie avec Savio** — Je ne réponds rien de ferme sur ce point ; le fichier dira que tu confirmes avec Savio et que tu reviendras vers lui.

**Réponse de l'utilisateur :** Attendre les logs (Recommandé)

### D-189 · Dépôt au relais : ordre des écritures (défauts A et C) · 2026-11-30 10:12 UTC

**Question :** Défauts A et C (dépôt au relais) : aujourd'hui la course passe AT_RELAY_HUB avant que le hub refuse, et l'inventaire + le hub sont écrits en parallèle sans annulation. Une transaction unique n'est pas fiable (plusieurs ConnectionFactory dans le core). Quel ordre impose-t-on à Ulrich ?

Options proposées :

- **Réserver puis compenser (Recommandé)** — 1) prendre la place du hub par un incrément atomique conditionnel (UPDATE … WHERE occupancy < capacity) ; 2) entrée d'inventaire ; 3) transition AT_RELAY_HUB du core. Si une étape échoue, défaire les précédentes en sens inverse. Plus de parallélisme (Mono.zip) entre ces étapes.
- **Contrôle de place avant** — Juste lire la place libre du hub avant la transition du core et séquencer inventaire puis hub ; plus simple mais deux dépôts simultanés peuvent encore dépasser la capacité.
- **Statut en dernier seulement** — Garder l'écriture actuelle de l'inventaire et du hub, mais ne faire la transition AT_RELAY_HUB qu'en dernier ; corrige A mais laisse l'orphelin de C possible.

**Réponse de l'utilisateur :** Réserver puis compenser (Recommandé)

### D-190 · Retrait au relais : contrat d'erreur (défaut B) · 2026-11-30 10:12 UTC

**Question :** Défaut B (retrait au relais) : la correction de fond est imposée (retrouver la course dans le tenant de l'expéditeur comme le fait déjà le dépôt, puis enchaîner OTP → clôture core → sortie d'inventaire → décrément du hub, en séquence). Le contrôleur PATCH /relay-deposits/{id}/retrieve renvoie aujourd'hui un 400 vide pour toute erreur. Quel contrat d'erreur veut-on ?

Options proposées :

- **Codes distincts (Recommandé)** — OTP faux → 422 avec un code explicite ; dépôt ou course introuvable → 404 ; état incompatible (déjà retiré…) → 409 ; panne interne → 500. Le BFF ne traduit en « Code incorrect » que le vrai cas d'OTP faux.
- **400 avec motif** — Garder un seul 400 mais avec un corps JSON qui donne le motif (code + message) ; moins de changement pour le BFF, moins précis en HTTP.
- **Ne pas toucher** — Corriger seulement le tenant et l'ordre ; laisser le contrôleur renvoyer 400 vide.

**Réponse de l'utilisateur :** Codes distincts (Recommandé)

### D-191 · Filtre de volume du matching (point 3) · 2026-11-30 10:12 UTC

**Question :** Point 3 (filtre de volume) : un coffre non renseigné vaut 0 m³, donc un livreur inscrit par l'appli (qui n'envoie que maxCapacityKg) n'est jamais proposé. Que décide-t-on ?

Options proposées :

- **Core tolérant + appli (Recommandé)** — Côté core : un coffre non renseigné ne filtre pas sur le volume (le livreur reste candidat, classé après ceux dont le coffre suffit dans TOPSIS). Côté appli : saisie du coffre proposée mais facultative.
- **Coffre obligatoire dans l'appli** — Le core ne change pas ; l'appli rend la saisie des dimensions du coffre obligatoire. Les livreurs déjà inscrits restent invisibles tant qu'ils n'ont pas complété.
- **Volume par type de véhicule** — Le core applique un volume par défaut selon le type (moto, voiture, camionnette…) quand le coffre manque ; demande de fixer ces valeurs.

**Réponse de l'utilisateur :** Core tolérant + appli (Recommandé)

### D-192 · Ancien statut AT_RELAY_POINT en REST (point 4a) · 2026-11-30 10:16 UTC

**Question :** Point 4a : l'ancien statut AT_RELAY_POINT n'est relu que par la synchro hors ligne ; l'API REST PATCH /deliveries/{id}/status le refuse (400). Pendant le déploiement « core puis BFF », l'ancien BFF enverra encore AT_RELAY_POINT au nouveau core. Que décide-t-on ?

Options proposées :

- **Accepter l'alias en REST (Recommandé)** — Le REST relit AT_RELAY_POINT comme AT_RELAY_HUB via DeliveryStatus.fromValue, branché dans la couche web (DTO), pas par une annotation Jackson dans le domaine. Le core n'écrit jamais l'ancien nom. Le passage core puis BFF se fait sans coupure.
- **Refuser l'ancien nom** — On assume le 400 ; on corrige seulement le commentaire de fromValue (alias limité à la synchro hors ligne). Il faut alors déployer core et BFF quasiment en même temps.

**Réponse de l'utilisateur :** Accepter l'alias en REST (Recommandé)

### D-193 · Colonne gofp_freelancers.status (point 4b) · 2026-11-30 10:16 UTC

**Question :** Point 4b : gofp_freelancers.status n'est plus ni lu ni écrit par le code (le statut vient de tnt_delivery_persons) ; la colonne reste en base, NOT NULL DEFAULT 'PENDING', alors que le commentaire du code la dit supprimée. Que décide-t-on ?

Options proposées :

- **Voulu, ne pas la lire (Recommandé)** — Réponse : comportement voulu, la colonne est morte, personne ne doit la lire (le statut fait foi dans tnt_delivery_persons). Aucun changeset maintenant pour ne pas ajouter de migration tant que le démarrage de prod n'est pas réglé ; on corrige seulement le commentaire. Suppression dans un lot de nettoyage ultérieur.
- **La supprimer maintenant** — Ulrich ajoute un nouveau changeset Liquibase qui supprime la colonne et son index idx_gofp_freelancers_status (jamais modifier un changeset existant).
- **La tenir à jour** — Recopier le statut du core dans cette colonne à chaque changement ; remet un doublon que la déduplication avait retiré.

**Réponse de l'utilisateur :** Voulu, ne pas la lire (Recommandé)

### D-194 · Exigences de livraison pour les modifications d'Ulrich · 2026-11-30 10:16 UTC

**Question :** Quelles exigences de livraison le fichier impose-t-il à Ulrich pour ses modifications du core ? (choix multiple)

Options proposées :

- **Tests d'intégration (Recommandé)** — Pour A, B, C et le volume : un test d'intégration pleine pile (Testcontainers, comme MobileBffFeedbackFullStackIT) qui rejoue le scénario mesuré et passe, en plus des tests unitaires ; aucun appel au Kernel de production.
- **Une branche dédiée + PR** — Une branche dédiée partant de main à jour, commits en anglais (Conventional Commits), une PR que tu relis et fusionnes toi-même.
- **Mise à jour des docs** — Il met à jour les docs du core touchées (journal technique, spec admin si un besoin admin apparaît) dans les mêmes commits.
- **Liquibase : nouveaux changesets** — Interdiction de modifier un changeset déjà fusionné ; tout changement de schéma passe par un nouveau changeset.

**Réponse de l'utilisateur :** Tests d'intégration (Recommandé), Liquibase : nouveaux changesets, Mise à jour des docs, "Pour la mise à jour des docs il ne procède qu'à des ajouts pas de suppression. Aussi travail fait sur une branche dédiée partant de main à jour, commits en anglais (Conventional Commits), une PR qu'il pourra directement merge sans mon intervention pour garder la tracabibilité complète."

### D-195 · Consignation de ces décisions · 2026-11-30 10:16 UTC

**Question :** Le registre des décisions du core (docs/decisions/registre-decisions.md) note chaque question et réponse. Ces décisions (numéros D-188 et suivants) : où les consigne-t-on, sachant que tu ne veux pas de modification de code ici ?

Options proposées :

- **Ulrich les ajoute (Recommandé)** — Le fichier de réponse donne le texte exact des entrées D-188… (question, options, réponse) et Ulrich les ajoute au registre dans sa PR ; rien n'est modifié dans le dépôt ici.
- **Je les ajoute ici** — J'ajoute les entrées au registre sur une branche docs dédiée (aucun code), avec un commit que tu pousses toi-même ; Ulrich n'y touche pas.
- **Pas de registre** — Les décisions restent seulement dans le fichier de réponse.

**Réponse de l'utilisateur :** Ulrich les ajoute (Recommandé)

### D-196 · Tarification des points relais (PR #32) · 2026-12-05 11:51 UTC

**Question :** Tarification des points relais (PR #32) : la nouvelle table relay_point_pricing double logistics_pricing (entité RelayPointPricingPolicy, déjà lue par le calculateur de prix, plus de clé étrangère depuis gdd-final). Que fait-on de l'API de tarif que le frontend relais attend ?

Options proposées :

- **Supprimer le doublon, garder l'existant (Recommandé)** — Supprime relay_point_pricing et ses routes ; il ne reste que logistics_pricing, lue par le calculateur. Aucune route d'écriture n'est ajoutée : le frontend relais n'aura pas encore de moyen de saisir un tarif, à traiter dans un lot dédié.
- **Supprimer le doublon + route gardée sur l'existant** — Supprime relay_point_pricing, puis ajoute GET/PUT sur logistics_pricing (RelayPointPricingPolicy) réservés au propriétaire du relais ou au personnel, avec test d'intégration. Le frontend garde une API de tarif unique et le calculateur lit ce qui est saisi.
- **Garder la nouvelle table, la protéger** — Conserve relay_point_pricing et ajoute la garde d'accès, mais deux tables de tarif cohabitent et le calculateur n'en lit qu'une.

**Réponse de l'utilisateur :** Supprimer le doublon + route gardée sur l'existant

**Application :** pile `GofpRelayPointPricing*` supprimée ; `GET`/`PUT /api/v1/gofp/relay-point-profiles/{id}/pricing` conservées (même chemin, même corps) mais réécrites sur `logistics_pricing`, réservées au propriétaire du relais ou au personnel (403 sinon, 404 relais inconnu) ; changeset `rv-l1-001` qui supprime `relay_point_pricing` seulement si elle est vide (jamais de modification de `rp1`).

### D-197 · Runner de dev PlatformClientBootstrapConfig · 2026-12-05 11:51 UTC

**Question :** PlatformClientBootstrapConfig (runner de dev créant le client tnt-go-dev à portée * avec une clé publique) : on le supprime ?

Options proposées :

- **Le supprimer (Recommandé)** — Inutile en prod, dangereux si activé par erreur (portée *, clé publique connue) ; le client de plateforme se crée par le guide d'onboarding (docs/auth/platform-client-onboarding-guide.md). Les valeurs par défaut du code d'AuthApplicationService sont aussi retirées.
- **Le garder, activé seulement en profil local** — Reste opt-in mais lié à un profil Spring local ; conserve les valeurs par défaut de dev.

**Réponse de l'utilisateur :** Le supprimer (Recommandé)

**Application :** runner supprimé ; `AuthApplicationService` n'a plus de client ni de clé par défaut (`TNT_GO_CLIENT_ID` / `TNT_GO_API_KEY` vides par défaut, les en-têtes `X-Client-Id` / `X-Api-Key` ne sont envoyés que s'ils sont renseignés).

### D-198 · Routes admin ajoutées à AdminRelayPointController · 2026-12-05 11:51 UTC

**Question :** Les routes admin ajoutées à AdminRelayPointController (/pending, liste filtrée par statut, détail, /validate) recoupent en partie GET /by-status/{status} et PATCH /{id}/status du profil relais. Que fait-on ?

Options proposées :

- **Les garder telles quelles (Recommandé)** — Elles sont protégées (gofp-admin:manage), appellent des cas d'usage existants et /validate fait plus (hub du core, profil opérateur, notification) que le simple PATCH de statut. Pas de suppression.
- **Supprimer celles qui recoupent** — Retire /pending, la liste filtrée et le détail au profit des routes du profil relais ; /validate reste.

**Réponse de l'utilisateur :** « Revérifie bien cette partie car je ne veux rien d'inutile ou de redondant et aussi le gofp-admin:manage est il bien configuré et fonctionnel dans le projet au vu du fait qu'il y a aura une seule plateforme d'administration prend tout cela en compte et reviens sur cette partie. »

**Vérification faite :** `gofp-admin:manage` est fonctionnel (le rôle `TNT_ADMIN` porte `*`, évalué par `TntPermissionEvaluator`) ; les 4 routes recoupent `GET /by-status/{status}` et `PATCH /{id}/status` (qui passe par la même machine d'approbation, `changeStatus`) ; la seule capacité propre de `/validate` est le motif de rejet et le lien de connexion.

### D-199 · Motif de rejet d'un point relais · 2026-12-05 11:53 UTC

**Question :** Après suppression des 4 routes admin redondantes de la PR #32, que fait-on du motif de rejet d'un point relais (le gabarit de notification « rejet avec motif » existe déjà) ?

Options proposées :

- **Paramètres facultatifs sur le PATCH (Recommandé)** — PATCH /api/v1/gofp/relay-point-profiles/{id}/status accepte reason et loginUrl facultatifs, transmis à changeStatus. Une seule route d'approbation, le motif de rejet reste utilisable par la plateforme d'administration. Test unitaire + test d'intégration.
- **Ne rien ajouter** — Les 4 routes sont supprimées sans remplacement ; le motif de rejet n'est plus transmissible (la notification part sans motif) jusqu'à ce que la plateforme d'administration le demande.

**Réponse de l'utilisateur :** Paramètres facultatifs sur le PATCH (Recommandé)

**Application :** les 4 routes de `AdminRelayPointController` sont retirées (`suspend`, `revoke`, `activate` restent) ; `PATCH …/{id}/status` prend `reason` et `loginUrl` facultatifs.

### D-200 · Garde-fou de la clôture gdd-final (changeset 902) · 2026-12-05 17:33 UTC

**Question :** Le retrait du garde-fou de la clôture gdd-final (préconditions `HALT` des changesets 902 à 908, lues sur `gdd_final_uncovered()`) était-il à conserver, maintenant que la base de production va être vidée et que le garde-fou ne peut plus s'y déclencher ? (Question posée en conversation, sans liste d'options.)

Réponse recommandée donnée à l'utilisateur : annuler le retrait. Il ne sert plus à rien sur une base vidée ; il laisserait une perte de données silencieuse et définitive (tables `announcements`, `responses`, `packets`, `evaluations`, `payments`, `relay_deposits`, `addresses`, `person_addresses`, `notifications*`, `password_tokens`, `delivery_person_pricing`, `users`, `persons`, `clients`, `delivery_persons`, `logistics`, et des colonnes de `deliveries`, `delivery_needs`, `gofp_clients`, `gofp_freelancers`, `gofp_users`) sur toute base future ou restaurée ; le LISEZ-MOI de Savio déconseille lui-même de faire taire cette erreur.

**Réponse de l'utilisateur :** « Oui annule le garde fou et continue le reste du LISEZ-MOI »

**Historique :** la directive « Et retires le garde fou pour tout le monde !! » avait d'abord donné lieu à un changeset `gdd-final-901b` (journalisation des lignes perdues puis neutralisation de `gdd_final_uncovered()`), jamais commité ; il a été annulé sur cette réponse.

**Application :** aucun changeset ni code de migration modifié ; le garde-fou reste en place, tel que testé par `GddFinalClosureMigrationIntegrationTest`. Condition posée à l'infra : vider **toute** la base de production (y compris `databasechangelog` et `databasechangeloglock`) ou la supprimer, pas seulement certaines tables.

### D-201 · Annulation d'une livraison par un administrateur de la plateforme · 2026-12-14

**Contexte :** la livraison A du test en conditions réelles est restée bloquée (client sans rôle d'annulation, livreur « occupé »). D-178 limite les écritures d'un TNT_ADMIN au tenant de son jeton, et l'administrateur n'a pas de contexte dans le tenant du client.

**Décision (sur directive du mainteneur « utilise [le compte TNT_ADMIN] pour supprimer la livraison A ») :** une route d'administration dédiée `POST /api/v1/admin/deliveries/{deliveryId}/cancel?reason=` (rôle `TNT_ADMIN`, motif obligatoire, règles d'état de l'annulation inchangées, audit `tnt.audit.cross-tenant`). Les routes par tenant restent soumises à D-178 ; cette décision n'élargit pas les écritures hors de cette seule action.

### D-202 · Couche de notification multi-canal et choix des canaux · 2026-12-14

**Contexte :** les six canaux du Kernel (IN_APP, WEBSOCKET, PUSH, EMAIL, SMS, WHATSAPP) n'étaient utilisés que de façon dispersée (la plupart des messages ne partaient qu'en WebSocket + push et n'apparaissaient jamais dans la cloche).

**Décision (sur directive du mainteneur, section 1, 2026-12-14) :** une couche unique `INotifyUserUseCase` choisit les canaux selon le *genre* du message (LIVE, INFO, IMPORTANT, CRITICAL, SECRET) ; réglable sans code par `tnt.notify.channels.<GENRE>` ; push « intelligent » (sauté tant que la personne est active dans l'app sauf CRITICAL/SECRET, priorité haute, texte neutre pour un secret) ; WhatsApp préféré au SMS, SMS en repli pour le critique et en doublon pour un secret ; le destinataire d'un colis, sans compte, reçoit son seul code de livraison par WhatsApp et SMS. Le Kernel ne donnant l'adresse de personne d'autre que l'appelant, le téléphone d'un tiers vient du miroir Go ou de l'annonce.

**Application :** `docs/architecture/chantiers/canaux-notification-kernel.md` (règles, matrice événement → genre, limites), tests `UserNotifierTest`, `HandoverCodeNotifierTest`, `NegotiationChatServiceTest`, `DeliveryEventNotifierTest`. Restent à migrer vers `notifyUser` (matrice du document, colonne « à faire ») : paiement et séquestre, incidents et litiges, nouvelle course près du livreur.

### D-203 · Pertinence du multi-tenant par plateforme (analyse, décisions à prendre) · 2026-12-14

**Constat :** les cinq défauts du test en conditions réelles viennent tous d'acteurs d'une même course répartis dans deux tenants ; le module Go compte 54 lectures du tenant courant et se répare cas par cas.

**Conclusion de l'analyse :** Go-Freelancer, pertinence faible (périmètre « marché » recommandé) ; point relais, moyenne (une organisation par point dans un tenant commun) ; agence, forte (un tenant par agence). **Aucune migration n'est décidée** : les quatre décisions à prendre sont listées en section 7 du document `analyse-multitenant-par-plateforme.md`, à valider par le mainteneur avant tout changement.

### D-204 · Administration inter-tenants de ce qui est hors organisation · 2026-12-14

**Décision (sur directive du mainteneur, section 1) :** pour le périmètre marché (annonces, livraisons, colis, profils Go), un TNT_ADMIN lit, arbitre et supprime quel que soit le tenant, par des routes `/api/v1/admin/**` explicites, auditées (journal `tnt.audit.cross-tenant`), jamais par un contournement du garde de tenant (D-178 reste la règle pour les routes de tenant). Pour une organisation, l'administrateur garde la lecture inter-tenant et des actions nommées (D-201).

**Application :** audit complet des routes d'administration et lacunes dans `docs/plateforme-administration/specifications.md` section 7 ; routes ajoutées par ce lot : voir cette section.

### D-205 · Paiement externe yy-pay (external-payment-integration.md) · 2026-12-14

**Constat :** le document décrit une popup de paiement d'un « article » d'une organisation (`for_org` / `of_org`), avec API article et webhooks. TiiBnTick paie aujourd'hui par le portefeuille Kernel (séquestre) et recharge par les ordres de paiement Kernel (MyCoolPay) : le paiement d'une livraison n'a pas besoin de la popup.

**Décision :** **non intégré pour l'instant**. Pertinent seulement pour la vente de plans/abonnements (`for_org`) et de services d'une agence ou d'un point relais (`of_org`), qui supposent (1) l'enregistrement de chaque organisation vendeuse auprès de yy-pay (identifiant, `apiBaseUrl`), (2) un choix produit (quels articles, quel crédit de portefeuille d'organisation), (3) la route Kernel de crédit de portefeuille encore « si exposée » (section 15 du document). Le contrat à implémenter plus tard (API article `GET {apiBaseUrl}/{orgId}/{articleId}`, webhooks succès/échec idempotents, signature, montant jamais fourni par le front) est décrit dans la spec d'administration, section 7.6.

### D-206 · Migration des notifications restantes vers la couche multi-canal · 2026-12-14

**Décision (sur directive du mainteneur, section 1, « éviter au maximum le gaspillage de ressources ») :** séquestre (tenu, libéré, remboursé, gelé), incidents, litiges (qui n'étaient que journalisés), matching des livreurs, demandes d'évaluation et alertes TNT_ADMIN passent par `INotifyUserUseCase`. Économies : dédoublonnage de 30 s, plus de courriel de masse pour le matching, le payeur n'est pas notifié de sa propre confirmation, WhatsApp/SMS réservés au critique et aux secrets. Les alertes TNT_ADMIN n'ont pas de WhatsApp/SMS : le Kernel ne donne pas le téléphone d'un tiers.

**Application :** voir `docs/architecture/chantiers/canaux-notification-kernel.md` (matrice et section 6) ; tests `EscrowNotificationsTest`, `DisputeNotificationAdapterTest`, `IncidentNotificationPortAdapterTest`, `NotificationServiceTest`, `PlatformAdminAlertsTest`, `UserNotifierTest`.

### D-207 · Lacunes d'administration L3–L10 implémentées · 2026-12-14

**Décision (sur directive du mainteneur, section 1, « implémentes et teste tout ce que tu as cité comme Non implémenté ») :** ajout d'un **journal immuable** des actions d'administrateur (table `administration.tnt_admin_actions`, `UPDATE`/`DELETE` refusés par déclencheur, port `IAdminActionRecorder` dans `tnt-common-core`) lisible par `GET /api/v1/admin/audit` ; séquestres (liste, détail, libérer, rembourser avec motif obligatoire, 409 si déjà réglé) ; état du portefeuille plateforme ; plan des canaux ; diffusion (couvre aussi les annonces à tous les livreurs) ; suppression **logique** d'un livreur ou d'un client (jamais physique : traçabilité comptable) ; modération des avis (`tnt-tp-core`, conservés mais ne comptent plus) et des chats (lecture auditée, texte retiré conservé dans le journal). L11 reste sans route (`CANCELLED` est le terme).

**Constats corrigés au passage :** `PUT …/clients/{id}/suspend|revoke|activate` répondaient 200 sans rien changer ; ils changent maintenant le statut. Le suivi `previousStatus` est ajouté au journal des annulations D-201.

**Hors périmètre, noté :** suppression logique d'un point relais, modération des moyennes du module acteur.

**Application :** `docs/plateforme-administration/specifications.md` 7.3 bis et 7.4 ; tests listés dans 7.3 bis.

### D-208 · Go-Freelancer : périmètre marché (un seul tenant) · 2026-12-14

**Décision (sur directive du mainteneur, section 1, « toute la migration avec test complet pour la plateforme Go-Freelancer d'abord », option B de D-203) :** toutes les lectures et écritures du module Go-Freelancer se font dans **un seul tenant, le tenant système** (`SystemTenant.id()`, déjà le repli des flux sans jeton), quel que soit le `tid` du jeton, qui ne sert plus qu'à identifier la personne. Point d'entrée unique : `TenantContextHolder.currentTenantId()` (59 appels). Un `underTenant(...)` explicite l'emporte (une annonce d'un tenant d'agence se lit où elle vit). Retour arrière : `tnt.gofreelancer.market-perimeter.enabled=false`.

**Données existantes :** les tables `gofp_*` n'ont pas de colonne de tenant ; le tenant vit dans les tables du Core que Go alimente. Une tâche de démarrage unique (`MarketPerimeterMigration`, verrou `gofp_startup_jobs`, nom `go-market-perimeter-001`, désactivable par `tnt.gofreelancer.market-perimeter.migrate=false`) remet au tenant marché : profils client et livreur (acteur), livreurs de livraison, annonces, livraisons, et les miroirs de séquestre, d'intention de paiement et d'encaissement qui les suivent. Les lignes sont reconnues par leur propriétaire connu du miroir Go. Un déplacement qui entrerait en collision avec une ligne déjà dans le tenant marché est ignoré (la ligne reste où elle est). Idempotente ; une étape qui échoue est journalisée sans empêcher le démarrage.

**Limites assumées :** (1) les colis n'ont pas de tenant, rien à migrer ; (2) les anciennes lignes d'un tenant d'agence restent dans ce tenant ; (3) la décision 2 de D-203 (organisation par point relais) et la suppression de `tenant_id` (option C) restent à prendre ; (4) les routes `/api/v1/tenants/{t}/…` du Core pour l'agence ne changent pas.

**Application :** `docs/architecture/chantiers/analyse-multitenant-par-plateforme.md` section 8 ; tests `TenantContextHolderMarketPerimeterTest` (tous les appelants au même tenant, flux anonyme, surcharge explicite, retour arrière) et `MarketPerimeterMigrationIntegrationTest` (schéma réel complet : déplacements, lignes d'autrui intactes, collision ignorée, relance sans effet).

### D-209 · Chat : module commun, copie des anciens messages, table conservée · 2026-12-16

**Décision (sur directives du 2026-12-16, section 1) :** (1) le chat devient le module `tnt-chat-core` (couche L3, `logistics/`), sans produit ni tenant : une conversation = un contexte (`contextType` + `contextId`) + un fil (`threadId`) ; le produit fournit seulement la **politique de participation**, l'annuaire de noms et le notifieur ; (2) le chat de négociation de Go en est le contexte `NEGOTIATION` (`contextId` = annonce, `threadId` = identifiant utilisateur du livreur) ; ses routes `/api/announcements/{id}/chat/**` et ses routes d'administration gardent leur forme ; (3) un service de chat externe se branche derrière `ChatProviderPort` (miroir, échecs journalisés sans faire échouer l'envoi) et, plus tard, `ChatStore` ; (4) les messages existants sont **copiés** dans les tables du chat par le changeset `cc1-migrate-negotiation-messages-to-chat` (mêmes identifiants, rejouable), et la table `gofp_negotiation_messages` est **conservée** : sa suppression est destructive et attend une décision du mainteneur une fois la copie vérifiée en production.

**Conséquences :** l'écriture dans une conversation migrée complète ses participants (le côté qui n'avait jamais écrit) ; les codes de journal `CHAT_READ` et `CHAT_MESSAGE_REMOVE` sont inchangés, `CHAT_CLOSE`, `CHAT_REOPEN`, `CHAT_REPORT_RESOLVE` s'y ajoutent.

**Point ouvert (à poser au mainteneur) :** les retours **bloqués** dont le colis est détruit ou donné n'ont aucun statut de colis ; quel statut leur donner ?

**Application :** `docs/plateforme-administration/specifications.md` 7.3 quinquies ; tests `ChatPostgresIntegrationTest`, `NegotiationChatMigrationIntegrationTest`, `LiquibaseMasterChangelogIntegrationTest`.

### D-210 · Litiges et incidents : sans tenant pour Go, par identité · 2026-12-16

**Question posée au mainteneur** (après constat que `ef9cce04` ne couvrait pas les litiges ni les incidents) :

- **Option 1 : lecture et action par identifiant (recommandée).** Le litige ou l'incident est retrouvé par son identifiant, quel que soit le tenant du jeton, pour ses parties (litige : demandeur, défendeur ; incident : déclarant) et pour `TNT_ADMIN`. L'ouverture reste rattachée au tenant de la livraison. Les litiges et incidents d'Agency et de Market gardent leur isolement.
- **Option 2 : litiges Go dans le tenant du périmètre marché (D-208).** Plus simple, mais suppose que tous les jetons Go portent ce tenant.

**Réponse (verbatim) :** « Oui, traite litiges et incidents ensemble je voudrais que du point de vu Go-Freelancer que ce soit gérer sans le moindre concept multi-tenant. » · « Toujours sur la même branche !! » (l'option 1 avait été recommandée et proposée avec « Voulez-vous que je traite litiges et incidents ensemble, sur la même branche… ? »).

**Décision appliquée (option 1) :**
1. **Ouverture** : un litige ou un incident est enregistré sous le tenant **de la livraison** concernée, retrouvé par l'identifiant de la livraison seule (`IDisputeParcelPort.resolveTenant`, `IDeliveryStatusPort.findMissionTenantId`). Le tenant du corps de la requête n'a plus d'effet ; sans livraison résolvable, le tenant du jeton.
2. **Lecture et actions des parties** : un litige est lu, commenté, retiré, complété de preuves par son demandeur ou son défendeur ; un incident est lu et suivi par son déclarant, **quel que soit le tenant de leur jeton**. La règle propre à chaque action (être partie, détenir `dispute:resolve` / `incident:manage`) s'applique toujours.
3. **Gestionnaires d'un tenant** (`dispute:resolve`, `incident:manage`) : **inchangés**, limités au tenant de leur jeton ; ils ne peuvent jamais atteindre le litige ou l'incident d'un autre tenant.
4. **Administrateur de la plateforme** (`tnt:platform:admin`) : lit et agit sur tous les tenants (détail, arbitrage, médiation, clôture, preuves).
5. **Listes** : les litiges et incidents **propres** d'une personne (et les litiges contre son organisation) couvrent tous les tenants ; une liste d'agence ou de file de support exige toujours le tenant.

**Limites assumées :** un client ou destinataire qui n'a pas déclaré l'incident ne le voit pas (comme avant) ; les routes d'Agency (KPI, files d'agence) gardent le tenant ; aucun changement de schéma.

**Application :** `docs/architecture/chantiers/analyse-multitenant-par-plateforme.md` §9 ; `docs/plateforme-administration/specifications.md` 7.3 quinquies ; tests `DisputeTenantScopeTest`, `DisputeParcelL4IntegrationTest#partiesReachTheDisputeWithoutTenant` (Postgres réel), `IncidentQueryServiceTest`, `IncidentReportingFlowL3Test`, `IncidentLifecycleL3IntegrationTest#courierFindsOwnIncidentsAcrossTenants` (Postgres réel).

### D-211 · Que devient le tenant système ? · 2026-12-19

**Question posée au mainteneur** (premier administrateur = propriétaire Kernel du tenant système, variable obligatoire `TNT_SYSTEM_TENANT_ID`, règle C1 ; tous les utilisateurs sont désormais dans le tenant unique `11111111-1111-1111-1111-111111111111`) :

- **Le même que 11111111-… (Recommandé).** Le premier administrateur = propriétaire Kernel de 11111111-… ; une seule constante de configuration (`tnt.platform.tenant-id`) remplace `TNT_SYSTEM_TENANT_ID` ; plus aucun autre usage. Réserve : la personne qui possède ce tenant côté Yowyob devient TNT_ADMIN de TiiBnTick.
- **Un tenant distinct, réservé à l'admin.** On garde `TNT_SYSTEM_TENANT_ID` mais uniquement pour la règle C1 (propriétaire = premier administrateur). Deux tenants à configurer et à expliquer ; le propriétaire de 11111111-… n'est pas administrateur par défaut.
- **Aucun tenant : liste blanche.** Le premier administrateur est désigné par une variable (identifiant ou courriel du compte) et enregistré à sa première connexion, quel que soit son tenant. Plus aucun « tenant système » nulle part ; le propriétaire Kernel n'a plus de rôle particulier.

**Réponse (verbatim) :** « Aucun tenant : liste blanche » (option 3, non recommandée).

**Décision :** le tenant système **disparaît** du Core : ni variable, ni classe `SystemTenant`, ni règle C1. Remplace D-161, D-163, D-164, D-177 et P-2 du registre des administrateurs (voir D-215 pour la désignation).

### D-212 · Valeur actuelle de `TNT_SYSTEM_TENANT_ID` et migration des données · 2026-12-19

**Question posée au mainteneur** (les lignes de Go, les événements et les rôles sont rangés sous cette valeur) :

- **Déjà 11111111-… partout (Recommandé).** Rien à migrer.
- **Autre valeur : migrer les données.** Un changeset Liquibase idempotent réécrit `tenant_id` des tables concernées vers 11111111-… (liste, ordre, test sur base peuplée), à jouer au moment choisi, avec sauvegarde.
- **Je ne sais pas : vérifier d'abord.** Requêtes de comptage en lecture seule (lignes par `tenant_id`) à faire exécuter par qui a accès à la base ; aucune migration avant le résultat.

**Réponse (verbatim) :** aucune option choisie ; texte libre : « On veut retirer complètement le tenant système de l'application,donc agis dans ce sens là même pour le premier administrateur qui sera désormais identifier conformément à mon choix pour la question précédente. »

**Lecture retenue (à confirmer) :** la valeur actuelle reste **inconnue** ; le lot L5 du plan (réécriture des `tenant_id`) est conditionnel au résultat des requêtes de comptage du lot L0. Rien n'est migré avant.

### D-213 · Où vivent les 11 rôles TiiBnTick ? · 2026-12-19

**Question posée au mainteneur :**

- **Définition unique, attribution selon la portée (Recommandé).** Définitions dans 11111111-… ; rôles de personne (CLIENT, FREELANCER, SUPPORT_AGENT, MEDIATOR) attribués dans 11111111-… ; rôles d'organisation/agence (AGENCY_MANAGER, BRANCH_MANAGER, PERMANENT_DELIVERER, RELAY_OPERATOR, AGENCY_HUB_OPERATOR, ORG_ADMIN) attribués dans l'espace de l'organisation. À faire confirmer à Savio : le Kernel doit accepter une définition de 11111111-… attribuée dans un autre espace.
- **Tout dans 11111111-….** Définitions et attributions, y compris celles des rôles d'organisation, dans le tenant unique. Un rôle ne dit plus dans quel espace il vaut.
- **Statu quo.** Définitions sous le tenant système, attribution dans le tenant du jeton.

**Réponse (verbatim) :** « Définition unique, attribution selon la portée (Recommandé) »

**Décision :** option 1, **sous réserve** de la confirmation de Savio (lot L0).

### D-214 · Go-Freelancer : quel sort pour le tenant ? · 2026-12-19

**Question posée au mainteneur** (54 lectures du « tenant courant », ~25 replis sur le tenant système) :

- **Constante plateforme + retrait progressif des lectures (Recommandé).** `tenant_id` écrit = 11111111-… par une seule constante ; lectures par identifiant retirées au fil des lots ; aucun changement de schéma.
- **Remplacement mécanique seul.** `SYSTEM_TENANT` devient la constante plateforme partout, sans retirer les lectures.
- **Retirer tout concept de tenant de Go.** Suppression des lectures ET des colonnes `tenant_id` du module (changesets destructifs, décision explicite requise).

**Réponse (verbatim) :** « Retirer tout concept de tenant de Go » (option 3, non recommandée).

**Décision :** les lectures de tenant sont retirées de Go **et** les colonnes `tenant_id` des tables **propres à Go** supprimées, dans un lot final distinct (L4d), précédé d'une sauvegarde et d'un feu vert au moment du déploiement. C'est la décision explicite exigée pour les changesets destructifs. **Limites de lecture à confirmer :** (1) les tables partagées avec Agency/Market (livraisons, annonces, colis…) gardent leur `tenant_id`, écrit avec le tenant unique ; (2) les appels sortants vers le Kernel qui exigent un tenant (`/api/v1/tenants/{tenantId}/…`, garde `TenantPathGuard`) continuent d'en recevoir un, celui du jeton.

### D-215 · Désignation du premier administrateur · 2026-12-19

**Question posée au mainteneur** (registre clé par le « sub » du jeton ; le Core ne lit pas de courriel vérifié) :

- **Identifiants de compte dans la variable (Recommandé).** `TNT_FIRST_ADMIN_USER_IDS` (UUID de comptes Kernel, ceux de `GET /me`). À la première connexion d'un compte listé : entrée protégée « premier administrateur » (remplace SYSTEM_OWNER : irrévocable par d'autres, alertes de D-172 envoyées à ces comptes). Infalsifiable.
- **Courriels dans la variable.** `TNT_FIRST_ADMIN_EMAILS` ; comparaison avec le courriel du compte lu côté Kernel. Dépend de la fiabilité du courriel côté Kernel.
- **Identifiants ET courriels.** Les deux variables acceptées ; deux chemins d'octroi à garder sûrs.

**Réponse (verbatim) :** « Identifiants de compte dans la variable (Recommandé) »

**Décision :** option 1. `SYSTEM_OWNER` devient `FIRST_ADMIN`. D-178 (TNT_ADMIN lit tout tenant) et D-159 (registre lu par le `sub`) sont conservés.

### D-216 · Flux sans contexte (événements, Outbox, portefeuille, acteur système) · 2026-12-19

**Question posée au mainteneur** (événements du colis, Outbox litiges/incidents, indemnisation du portefeuille et « acteur système » retombent sur le tenant système quand le tenant manque) :

- **Tenant de l'agrégat, sinon le tenant unique configuré (Recommandé).** Repli = `tnt.platform.tenant-id` (11111111-…), tenant d'accueil des utilisateurs et non un tenant système ; une seule propriété, sans valeur par défaut, démarrage refusé si absente ; l'acteur système en est dérivé.
- **Tenant de l'agrégat obligatoire.** Aucune valeur de repli ; erreur claire. Peut casser des lignes ou événements anciens sans tenant.
- **Aucun tenant sur ces flux.** Dépend de ce que l'Event Bus et le portefeuille du Kernel acceptent.

**Réponse (verbatim) :** « Tenant de l'agrégat, sinon le tenant unique configuré (Recommandé) »

**Décision :** option 1. `tnt.platform.tenant-id` est une **configuration de tenant d'accueil**, jamais un « tenant système » : elle ne confère aucun droit.

### D-217 · Vérification de l'abonnement côté Core · 2026-12-19

**Question posée au mainteneur** (le Kernel expose `/api/organizations/{id}/commercial-subscriptions` et un catalogue de plans) :

- **Pas maintenant, poser le point d'accroche (Recommandé).** Un port « abonnement TiiBnTick actif ? » (vrai par défaut), branché quand Savio fixe le code de plan.
- **Oui, maintenant.** Chaque requête d'organisation vérifie l'abonnement (cache), 403 sinon.
- **Jamais côté Core.** L'abonnement est contrôlé uniquement par le Kernel ou la passerelle.

**Réponse (verbatim) :** « Jamais côté Core »

**Décision :** option 3 : le Core ne connaît pas l'abonnement ; aucun port, aucun appel aux souscriptions du Kernel. Si le contrôle devient nécessaire, ce sera une nouvelle décision citant celle-ci.

### D-218 · Catalogue des rôles : périmètre et format · 2026-12-19

**Question posée au mainteneur :**

- **11 rôles + rôles Kernel lus, document généré (Recommandé).** Document en français généré depuis `TntRole`/`TntPermission` : rôle, portée, permissions (90 déclarées), routes qui les exigent ; rôles propres au Kernel lus dans le jeton (OWNER, AGENCY_ADMIN…) listés à part avec leur effet. Un test échoue si le document diverge du code ; écarts listés (permission exigée mais donnée à personne, rôle vérifié par `hasRole`).
- **11 rôles TiiBnTick seulement.** Même document sans les rôles Kernel.
- **Document + route d'administration.** En plus : `GET /api/v1/admin/roles/catalogue` pour la console d'administration.

**Réponse (verbatim) :** « 11 rôles + rôles Kernel lus, document généré (Recommandé) »

**Décision :** option 1 (lot L6). Pas de route d'administration pour le catalogue.


### D-219 · Traitement des écarts du catalogue des rôles · 2026-12-20

**Origine :** directives du 2026-12-20 (section 1) : traiter tous les écarts du catalogue, analyser `gofp-admin:read` / `gofp-admin:manage` (« inutiles ou redondants ? »), lister dans un fichier toute permission supprimée. Aucune question à options ; décisions d'exécution prises sur ces directives et **à valider** pour les points marqués (V).

**Décisions :**

1. **Contrôles `hasRole`/`hasAnyRole` (D-179) : tous migrés** vers `@RequirePermission` (182 routes, 31 contrôleurs). Une permission par type d'action, portée par les rôles qui pouvaient appeler la route ; écrans d'administration : `<domaine>-admin:read|manage`, portés par aucun rôle (`TNT_ADMIN` par `*`). Un test d'architecture interdit d'en réintroduire (`NoRoleCodeCheckArchitectureTest`).
2. **`gofp-admin:read` / `gofp-admin:manage` : conservées et déclarées.** Ni inutiles (9 routes et 2 contrôles par code les exigent) ni redondantes (c'est l'instance Go du modèle `<domaine>-admin`). Réserve notée : `manage` n'implique pas `read`.
3. **Permissions déclarées mais jamais vérifiées : 16 retirées** (liste, anciens porteurs et motif dans [permissions-retirees-et-ajoutees.md](../architecture/permissions-retirees-et-ajoutees.md)) ; `geo:read`, `route:read` et `delivery:cancel` conservées (un test fixe qu'elles sont portées par client et livreur) ; la route d'annulation reçoit sa propre permission `delivery:cancel-order`.
4. **Permissions exigées par des services mais jamais déclarées : déclarées ou ramenées au vocabulaire existant** (`freelancer_org:*` → `freelancer-org:*` / `freelancer-org-admin:*`), effet inchangé (administrateur seulement), sauf lectures `freelancer-org:read|search` ouvertes aux porteurs prévus par les routes.
5. **Routes `FREELANCER_OWNER` : restent administrateur seulement** (`freelancer-org:owner`, portée par aucun rôle) tant qu'il n'existe pas de contrôle d'appartenance (l'identifiant du propriétaire vient du corps de la requête).
6. (V) **15 permissions non appliquées** (vocabulaire hérité du catalogue d'administration et contrat des écrans) : laissées en place, figées dans `RoleCatalogueGenerator.LEGACY_CATALOGUE_VOCABULARY` ; recommandation : les retirer avec le catalogue et les gabarits. Décision du mainteneur attendue.
7. (V) **Désaccords route / service** (validation KYC et modération des organisations de livreurs, routes de hubs) : effet réel inchangé (administrateur seulement) ; ouvrir à `SUPPORT_AGENT` = deux constantes à ajouter dans `TntRole`.

### D-220 · Solde des quatre décisions laissées ouvertes par D-219 · 2026-12-20

**Origine :** directive du 2026-12-20 (section 1) : traiter sur la même branche les quatre points que D-219 laissait en attente (points 5, 6 et 7 de D-219). Aucune question à options : la directive demande de trancher ; les choix ci-dessous suivent les recommandations notées dans D-219 et restent réversibles (un renversement sera une nouvelle entrée citant celle-ci). Détail : [permissions-retirees-et-ajoutees.md](../architecture/permissions-retirees-et-ajoutees.md), sections 1 bis, 4 et 6.

**Décisions :**

1. **Permissions non appliquées : retirées** (recommandation de D-219 point 6), pas appliquées : une application sur les routes ouvertes exclurait les comptes qui n'ont pas encore de rôle TiiBnTick (un compte neuf n'en a pas avant la création de son profil). Retirées partout : `TntPermission`, `TntRole`, catalogue d'administration, gabarits de rôles, registre `bootstrap` déprécié, tests qui les figeaient. `RoleCatalogueGenerator.LEGACY_CATALOGUE_VOCABULARY` est vidé. Un nouvel usage futur passera par une permission ajoutée avec sa route.
2. **`relay:read`, `relay:write`, `relay:operate` retirées aussi** : devenues non vérifiées par le point 3 ci-dessous.
3. **Hubs relais : le service s'aligne sur les routes** (`hub:read` / `hub:search` / `hub:manage`), pas l'inverse : le gestionnaire d'agence portait déjà `hub:*` pour ces routes, mais le service exigeait `relay:*`, porté par les seuls opérateurs : il passait la route et échouait au service.
4. **`SUPPORT_AGENT` reçoit `kyc:validate`, `freelancer-org:moderate` et `freelancer-org:read`** (ce que les routes annonçaient). La route `unsuspend` s'aligne sur son service (`freelancer-org:moderate`, au lieu de `freelancer-org-admin:manage`) : qui peut suspendre peut lever la suspension. `verify`, `activate` et `blacklist` restent réservées à l'administrateur.
5. **Contrôle de propriété des organisations de livreurs** (`FreelancerOrgAccessPolicy`) : l'appelant doit être le propriétaire de l'organisation (reconnu par son identifiant d'acteur ou d'utilisateur Kernel), sauf l'administrateur (`freelancer-org-admin:manage`). S'applique à l'inscription (le propriétaire nommé dans le corps doit être l'appelant), à la soumission, aux mises à jour et à l'invitation / révocation de livreurs ; l'acceptation d'une invitation est contrôlée contre le livreur invité (permission `freelancer-org:join`). `FREELANCER` reçoit `freelancer-org:owner` et `freelancer-org:read`.

### D-221 · Agence, succursale, hub d'agence et point relais POINT : vocabulaire et correspondances Kernel · 2026-12-21

**Origine :** question à options posée après la clarification du 2026-12-21 (section 1) ; les réponses 2, 3 et 4 sont des textes libres.

**Question 1 — « Dans le code, qu'est-ce qui représente une succursale comme Biyem-Assi ou Tongolo ? Aujourd'hui j'ai trois objets : l'agrégat `Agency`, l'agrégat `Branch` (« sous-agence d'une Agency ») et le hub d'agence géré par `AGENCY_HUB_OPERATOR` (stock, occupation). »**
- *Branch = la succursale* : `Agency` = l'entreprise, `Branch` = chaque succursale (Biyem-Assi…). Le hub d'agence n'est alors que le point de stock d'une succursale, pas la succursale elle-même.
- *Le hub d'agence = la succursale* : le hub géré par `AGENCY_HUB_OPERATOR` est la succursale. `Branch` serait alors autre chose (un service, un département) et il faudrait me dire quoi.
- *Agency = la succursale* : chaque `Agency` du code est déjà une succursale ; l'entreprise est l'organisation Kernel au-dessus. `Branch` et le hub seraient des subdivisions internes.
- *Autre / à préciser* : aucune de ces lectures ne correspond ; je décris moi-même la correspondance.

**Réponse 1 :** « Branch = la succursale ».

**Question 2 — « Le hub d'agence et l'entité `HubRelais` du Core (lieu géolocalisé avec capacité, routes `/tenants/{tenantId}/hubs`, permissions `hub:*`) : à qui servent-ils ? Je viens d'aligner ces routes sur `hub:*` ; `RELAY_OPERATOR` (point relais POINT) porte aussi `hub:read` et `hub:search`. »**
- *Agences seulement (Recommandé)* : `HubRelais` et `hub:*` ne concernent que les entreprises à succursales. Les points relais POINT n'utilisent que le registre agréé de geo-core (`RelayHub`, `relay:*`) et le module Go ; j'enlèverais `hub:*` à `RELAY_OPERATOR`.
- *Agences et points relais* : les points relais POINT utilisent aussi `HubRelais` pour leur lieu et leur capacité ; `RELAY_OPERATOR` garde `hub:*`.
- *À trancher plus tard* : je laisse `hub:*` tel quel et je note la question comme ouverte.

**Réponse 2 (texte libre) :** « Je suis un peu indéci à ce niveau peux tu vérifies dans le code toi même pour voir la cohérence et où quoi devrai être !! Il faut bien savoir qu'il y a la plateforme TiiBntick Agency qui gère la logistique via les agences de transports/voyages qui lui a : Agency(qui est une agence de voyage/transport qui a donc plusieurs succursales encore appelé antennes) c'est une Agence qui est une Organisation Kernel, Branch est une Antenne de l'Agence(encore appelé succursale) et elle correspond à une Agence Kernel, AgencyRelayHub est un Point Relais(différent du Point Relais de la plateforme TiiBnTick POINT) qui appartient à une Agence, et ca correpond aussi à une Agence Kernel. Donc vérifie tout ainsi que le module où chaque entité est déclaré. »

**Question 3 — « Faut-il corriger le vocabulaire côté agence, où le mot « relay » apparaît (`HubRelais`, table `tnt_hub_relais`, `AgencyRelayHub`, rôle `AGENCY_HUB_OPERATOR`) alors que ce n'est pas un point relais ? »**
- *Documenter seulement (Recommandé)* : je ne renomme rien (renommer une table de production exige un changeset destructif) ; je consigne dans le registre et l'analyse que ces noms désignent des sites d'agence, jamais des points relais POINT.
- *Renommer le code, pas la base* : je renomme classes et libellés (par exemple `AgencySite`), en gardant les noms de tables.
- *Tout renommer, base comprise* : renommage complet avec nouveau changeset Liquibase ; plus propre, mais décision destructive à valider séparément.

**Réponse 3 (texte libre) :** « Je recommande de documenter seulement pour le moment, mais comme signaler dans ma réponse précédente qui m'a été concerné la plateforme TiiBnTick Agency confirmé par le developpeur responsable de TiiBnTick Agency il existe bien côté TiiBnTick Agency des point relais appertenant à une agence et ces point relais n'ont rien à voir avec ceux de TiiBnTick POINT. Donc analyse et poses moi tes questions si tu as encore des incompréhension. »

**Question 4 — « Pour la pertinence du multi-tenant côté POINT : un point relais est une mini-organisation. Où vit-il parmi les espaces, tous côte à côte dans le tenant unique ? »**
- *Un espace par point relais (Recommandé)* : chaque point relais a son propre espace (son organisation Kernel), comme chaque entreprise d'agence. L'agrément et le registre du réseau restent côté plateforme.
- *Un seul espace POINT partagé* : tous les points relais vivent dans un espace commun géré par TiiBnTick, sans espace propre.
- *Espace propre + registre commun* : chaque point relais a son espace, et une fiche d'agrément dans l'espace plateforme (`relay_hubs`) pour la recherche et la facturation.
- *Je ne sais pas encore* : on décide après avoir regardé les flux concrets (dépôt, retrait, sous-traitance).

**Réponse 4 (texte libre) :** « Il faut savoir que sur le kernel le concept d'espace est au dessus de celui d'organisation donc sur le kernel un espace kernel peut contenir plusieurs organisations kernel et une organisations kernel peut contenir plusieurs agences kernel(lieux où l'organisation opère en d'autres terme les sites sur le terrains où on peut trouver l'entreprise en question représenté sur le kernel par une organisation). Donc concernant la pertinence du multi-tenant pour le plateforme TiiBnTick POINT je ne sais pas encore donc on attends d'abord que j'obtienne certaines confirmations de la part de Savio. »

**Décisions retenues :**

1. **Correspondances validées** (plateforme TiiBnTick Agency) : espace Kernel ⊃ organisation Kernel ⊃ agence Kernel (site). `Agency` = entreprise de transport/voyage = **organisation Kernel** ; `Branch` = antenne / succursale (Biyem-Assi, Tongolo, Carrière…) = **agence Kernel** ; `AgencyRelayHub` = **point relais d'une agence** = aussi **agence Kernel**. Ces points relais d'agence, confirmés par le développeur responsable de TiiBnTick Agency, **n'ont rien à voir** avec les points relais de TiiBnTick POINT.
2. **Vocabulaire côté agence : documenter seulement** (rien n'est renommé).
3. **Multi-tenant de TiiBnTick POINT : en attente** de confirmations de Savio ; aucune décision, aucun changement.
4. Les permissions `hub:*` et le rôle `RELAY_OPERATOR` : décision différée, voir les questions de suivi (D-222).

### D-222 · Lien avec l'agence Kernel, dépôts dans les points relais d'agence, permissions `hub:*` · 2026-12-21

**Origine :** questions à options posées après la vérification du code (suite de D-221). Note de référence : [agence-succursale-point-relais.md](../architecture/agence-succursale-point-relais.md).

**Question 1 — « Branch (antenne) et le point relais d'agence correspondent à une agence Kernel (un site), mais le Core ne stocke que l'identifiant de l'organisation Kernel de l'entreprise. Que faire du lien avec l'agence Kernel ? »**
- *Demander à Savio d'abord (Recommandé)* : je ne change rien tant que je ne sais pas comment une agence Kernel se crée et se référence par l'API du Kernel ; je note la question ouverte avec celles de POINT.
- *Ajouter kernelAgencyId au Core* : nouvelle colonne nullable sur `tnt_branch` et `tnt_hub_relais` (nouveau changeset), remplie quand l'agence Kernel est créée à la synchronisation. Il faut me dire comment l'agence Kernel est créée.
- *Rien à changer* : le lien avec l'agence Kernel est déjà géré ailleurs (par exemple côté produit Agency ou par le jeton) et le Core n'a pas à le stocker.

**Réponse 1 (texte libre) :** « Pour créer les espaces, organisations, agences on redirigera lutilisateur vers dev.yowyob.com où il créera tout ce qu'il faut ensuite dev.yowyob.com devra nous retourné le nouveau jeton avec avec les information de tout ce qui a été crée et/ou sélectionné (tu pourras regarder le fichier cahier-sso-applications.pdf pour plus d'informations) »

**Question 2 — « Un livreur dépose un colis dans le point relais d'une agence : l'identifiant utilisé (`coreHubId`) est celui de `tnt_hub_relais`, alors que le contrôle d'agrément et les délais de garde cherchent dans `relay_hubs` de geo-core. Que doit-il se passer pour un hub d'agence ? »**
- *Hors agrément, volontairement* : conforme à la décision du 2026-11-26 : le Core n'applique pas les règles d'agrément aux hubs d'agence. Je documente que le contrôle ignore leurs dépôts, sans rien changer.
- *Aussi dans geo-core* : l'enregistrement d'un hub d'agence crée aussi une ligne dans `relay_hubs` (avec `branchId` renseigné), pour que les dépôts, délais de garde et recherche de hubs proches fonctionnent comme pour les autres. Chantier à part.
- *Je ne sais pas, à vérifier* : je prépare un scénario de test (dépôt dans un hub d'agence) pour voir ce qui se passe réellement avant de vous demander de trancher.

**Réponse 2 :** « Hors agrément, volontairement ».

**Question 3 — « Les routes `/tenants/{tenantId}/hubs` et les permissions `hub:*` concernent les points relais d'agence. `RELAY_OPERATOR` (point relais POINT) et `FREELANCER` portent `hub:read` / `hub:search`, et `PERMANENT_DELIVERER` porte `hub:search`. Que faire ? »**
- *Laisser jusqu'à Savio (Recommandé)* : ce sont des droits de lecture et de recherche seulement ; la place de POINT n'est pas tranchée. Je note le point ouvert et je ne retire rien maintenant.
- *Retirer à RELAY_OPERATOR seulement* : un opérateur POINT n'a rien à voir avec les hubs d'agence ; les livreurs gardent la recherche pour déposer chez une agence.
- *Retirer à RELAY_OPERATOR et FREELANCER* : seuls les rôles d'agence (gestionnaire, livreur permanent, opérateur de hub d'agence, responsable d'antenne) voient les hubs d'agence.

**Réponse 3 :** « Retirer à RELAY_OPERATOR seulement ».

**Décisions retenues :**

1. **Aucune colonne `kernelAgencyId` n'est ajoutée** : les espaces, organisations et agences Kernel sont créés ou choisis sur `dev.yowyob.com`, qui renvoie un jeton les décrivant (`oid`, `aid`). Reste ouvert : rapprocher le `aid` du jeton des lignes `tnt_branch` / `tnt_hub_relais` (question posée, note de référence §5).
2. **Dépôt dans un point relais d'agence : hors agrément, volontairement.** Documenté, aucun changement.
3. **`RELAY_OPERATOR` perd `hub:read`**, seul droit qui ne garde que les points relais d'agence. **Écart avec la formulation de la réponse** : la vérification du code montre que `hub:search` et `hub:occupancy` gardent aussi le réseau de hubs de `tnt-geo-core` (recherche à proximité, occupation), que l'opérateur POINT utilise ; je les lui ai **laissées**. `FREELANCER` et `PERMANENT_DELIVERER` ne changent pas. Séparer les deux vocabulaires reste une question ouverte (note de référence §5).

### D-223 · Démarrage avec l'ancien `.env` du serveur : `TNT_PLATFORM_TENANT_ID` a une valeur intégrée · 2026-12-21

**Origine :** directive libre du mainteneur (section 1, ligne du 2026-12-21 « Le petiti problème… »). Aucune question à options posée.

**Décision :**

1. `PlatformTenant.DEFAULT_ID` = `11111111-1111-1111-1111-111111111111` est la valeur du tenant unique quand ni la propriété JVM `tnt.platform.tenant-id` ni la variable `TNT_PLATFORM_TENANT_ID` n'est posée. Cela **renverse** la règle « aucune valeur par défaut » de D-216 sur ce seul point, parce que le mainteneur ne peut pas modifier le `.env` du serveur. Une valeur configurée mais invalide (pas un UUID) fait toujours échouer le démarrage ; une valeur configurée gagne toujours.
2. **Sécurité :** l'identifiant n'est ni un secret ni un privilège (D-211 : le tenant unique ne confère aucun droit) ; l'accès administrateur vient du registre (`tnt_platform_role_grants`) ou de `TNT_FIRST_ADMIN_USER_IDS`, jamais du tenant. L'oubli de la variable est signalé par un avertissement au démarrage (`PlatformTenantConsistencyCheck`).
3. `application.yml` : `tnt.platform.tenant-id: ${TNT_PLATFORM_TENANT_ID:}` (vide si absente) ; `PlatformTenantConsistencyCheck` ignore une propriété Spring vide ; `TntRoleRegistrar` et `TntRolesHealthIndicator` lisent `PlatformTenant.id()`. `tnt-bootstrap/docker-compose.yml` n'exige plus la variable.
4. `TNT_SYSTEM_TENANT_ID` encore présente dans le `.env` : ignorée avec un avertissement (déjà en place, `LegacySystemTenantVariableWarning`).
5. `TNT_FIRST_ADMIN_USER_IDS` absente : aucun premier administrateur par liste blanche. Les anciens propriétaires système, devenus `ASSIGNED` par le changeset `006`, **restent administrateurs** : c'est le registre qui décide (`PlatformAdminService.isPlatformAdmin`, toute subvention active).
6. Vérifié : démarrage complet de l'application (`TiiBnTickApplicationIntegrationTest`) sans `TNT_PLATFORM_TENANT_ID` et avec `TNT_SYSTEM_TENANT_ID` posée : vert, avec les deux avertissements.

### D-224 · Identifiant d'agence Kernel sur les lignes, point relais d'agence dans geo-core, permissions inchangées · 2026-12-21

**Origine :** directive libre du mainteneur (section 1, ligne du 2026-12-21 « On ne peux pas crée d'organisation kernel… »). Aucune question à options posée. Elle **répond** aux questions ouvertes de D-222 et en **renverse deux points**.

**Décisions :**

1. **Contraintes du Kernel (confirmées) :** une organisation ne se crée pas sans espace, une agence ne se crée pas sans organisation ; un espace contient plusieurs organisations, une organisation plusieurs agences.
2. **Lien jeton / succursale (répond à la question 1 de D-222) :** l'identifiant de l'**agence Kernel** est gardé sur les lignes concernées : colonne `kernel_agency_id` (nullable, indexée) sur `tnt_branch` et `tnt_hub_relais` (Core, changeset `v0008`) et sur `agency_org.agency_branches` et `agency_org.agency_relay_hubs` (Agency, changeset `008`). `organization_id` / `kernel_organization_id` reste l'organisation Kernel de l'entreprise. Les demandes de création (Core et Agency) acceptent `kernelAgencyId` ; le Core le reçoit par `OrganizationCorePort`. Résolution du `aid` du jeton : `GET /api/v1/tenants/{tenantId}/agencies/{agencyId}/branches/by-kernel-agency/{kernelAgencyId}` (`branch:read`) et `GET /api/v1/tenants/{tenantId}/hubs/by-kernel-agency/{kernelAgencyId}` (`hub:read`), filtrés par tenant. Les lignes antérieures gardent `NULL` jusqu'à ce que le produit Agency les renseigne.
3. **Point relais d'agence dans geo-core (renverse la décision 2 de D-222, « hors agrément ») :** la création d'un point relais d'agence crée aussi une ligne dans `tnt_geography.relay_hubs` (et son nœud routier `RELAY_HUB`), **sous le même identifiant** que `coreHubId` (`tnt_hub_relais.id`), **déjà agréée** (`APPROVED`), pour qu'il soit retrouvé (recherche de hubs proches, dépôts, places). `branch_id` = branche du Core, ou l'agence du Core quand le point n'a pas de branche (jamais nul : nul = point relais POINT indépendant). Création idempotente ; un changement de capacité est répercuté (`configure`). **La gestion reste côté TiiBnTick Agency** (stock, occupation, opérateur, horaires, fermeture) ; l'administrateur de la plateforme peut encore suspendre ou révoquer la ligne par les routes `relay:*`. Limites connues : rattacher plus tard un point à une branche (`attachToBranch`) ne change pas le propriétaire de la ligne geo-core ; les points créés avant D-224 ne sont recopiés qu'à leur prochaine configuration.
4. **Permissions : tout reste tel quel (réponse à la question 2 de D-222) :** pas de second vocabulaire (`agency-hub:*`) ; le retrait de `hub:read` à `RELAY_OPERATOR` décidé dans D-222 est conservé.
5. **POINT :** analyse faite (note de référence § 6) ; deux questions au mainteneur, voir D-225.

### D-225 · TiiBnTick POINT : espace Kernel par propriétaire, identifiants Kernel et plusieurs points par propriétaire · 2026-12-21

**Origine :** questions à options posées après l'analyse POINT de D-224 (note de référence § 6).

**Question 1 — « Pour POINT, un propriétaire de points relais a une organisation Kernel (son réseau), qui exige un espace Kernel. Où vit cette organisation ? »**
- *Un espace commun POINT (Recommandé)* : un espace « TiiBnTick POINT » unique contient une organisation par propriétaire. Moins de créations côté dev.yowyob.com, un seul endroit pour l'administration du réseau POINT, isolation par organisation (oid) comme pour Agency.
- *Un espace par propriétaire* : chaque propriétaire a son propre espace, avec son organisation dedans. Cloisonnement le plus fort, mais plus lourd à créer et à administrer.
- *Attendre la réponse de Savio* : je ne change rien côté POINT tant que Savio n'a pas confirmé ; le rattachement Kernel reste documenté seulement.

**Réponse 1 :** « Un espace par propriétaire ».

**Question 2 — « Aujourd'hui un point relais POINT n'a ni identifiant d'organisation ni d'agence Kernel, et un propriétaire n'en a qu'un. Que fait-on du code Go et de la ligne geo-core d'un point POINT ? »**
- *Documenter seulement (Recommandé)* : aucun changement de code tant que l'espace n'est pas tranché ; le rattachement est consigné dans la note de référence.
- *Ajouter les identifiants Kernel* : colonnes nullables kernel_organization_id et kernel_agency_id sur le profil de point relais Go et sur la ligne relay_hubs, remplies depuis le jeton (oid, aid), comme pour les agences. Sans toucher à la règle un point par propriétaire.
- *Identifiants Kernel et plusieurs points* : comme ci-dessus, et un propriétaire peut avoir plusieurs points relais (un réseau). Chantier plus large : routes `mine` au pluriel, choix du point courant par l'aid du jeton.

**Réponse 2 :** « Identifiants Kernel et plusieurs points ».

**Décisions retenues :**

1. Un point relais POINT = une **agence Kernel** ; le réseau d'un propriétaire = une **organisation Kernel** ; **chaque propriétaire a son propre espace Kernel** (un espace par propriétaire, cloisonnement le plus fort). Le tenant du Core reste unique : l'isolation passe par `oid` (réseau) et `aid` (point).
2. Le profil de point relais Go et la ligne `relay_hubs` des points POINT gardent `kernel_organization_id` et `kernel_agency_id` (nullables, remplis depuis le jeton) ; un propriétaire peut avoir **plusieurs** points relais ; le point courant se choisit par le `aid` du jeton. Réalisation : voir le journal de ce chantier dans `agence-succursale-point-relais.md` § 6.

**Réalisation (2026-12-21) :** colonnes `kernel_organization_id` / `kernel_agency_id` sur `gofp_relay_points` et `tnt_geography.relay_hubs`, remplies depuis le jeton ; point courant choisi par l'`aid` ; nouvelle route `GET /api/v1/gofp/relay-point-profiles/mine/all` ; détail et limites dans [architecture/agence-succursale-point-relais.md](../architecture/agence-succursale-point-relais.md) § 6.x.

### D-226 · Cartographie Yowyob Location & Maps : tuiles relayées par le Core, adaptateur `WebClient` · 2026-12-21

**Origine :** l'analyse [cartographie-maas-analyse.md](../architecture/chantiers/cartographie-maas-analyse.md), puis l'explication des deux questions ci-dessous à la demande du mainteneur.

**Question 1 — « Par où passent les tuiles ? »**
- *Option A : le Core relaie les tuiles* : le navigateur demande la tuile au Core avec le jeton de l'utilisateur, le Core la demande à MAAS. Pas de CORS à gérer, le jeton ne quitte pas le Core ; mais chaque tuile compte dans le quota de 1000 requêtes par minute de `tibntick-backend` (partagé par tous les utilisateurs) et le volume transite par le Core.
- *Option B : sessions de tuiles* (recommandée par l'analyse) : le Core obtient de MAAS un jeton de 5 minutes lié à un nom de site ; le navigateur appelle MAAS directement avec `?token=…`. Le Core ne porte pas le volume ; jeton à renouveler, origine contrôlée, CORS à confirmer, effet sur le quota non confirmé.

**Réponse 1 :** « Question 1 : par où passent les tuiles ? je choisis Option A : le Core relaie les tuiles ».

**Question 2 — « SDK Java publié, ou adaptateur WebClient ? »**
- *Option A : publier le SDK Java dans le registre GitLab* : classes de réponse maintenues avec l'API par l'équipe MAAS ; mais SDK synchrone (client HTTP du JDK), un client à créer par requête pour porter le jeton de l'utilisateur, dépendance à une publication extérieure, tuiles et style hors des méthodes typées.
- *Option B : adaptateur `WebClient` écrit dans le Core* (recommandée par l'analyse) : réactif, jeton en en-tête, aucune dépendance nouvelle ; une quinzaine d'appels et leurs classes de réponse à maintenir, avec un test de contrat contre `maas-openapi.json`.

**Réponse 2 :** « Question 2 : SDK Java publié, ou adaptateur WebClient ? je choisis Option B : adaptateur WebClient écrit dans le Core ».

**Précision du mainteneur :** « On demandera de remonter le quota à Savio plus tard !! » (le quota est modifié par Savio, propriétaire du service ; la demande est différée).

**Décisions retenues :**

1. Les tuiles et le style passent **par le Core** : `GET /api/v1/gofp/maps/tiles/{tileSet}/{z}/{x}/{y}` et `GET /api/v1/gofp/maps/style`. Pour ménager le quota, le Core met les tuiles et le style en **cache** (Caffeine, borné en octets, durée limitée) et répond avec `Cache-Control` pour que le navigateur les garde. Seuls les jeux de tuiles d'une liste blanche (`basemap` au départ) sont relayés.
2. Le Core appelle MAAS avec un **adaptateur `WebClient`** derrière le port `IMapsPort`, dans `tnt-go-freelancer-point-back-core`, et avec **le jeton Kernel de l'utilisateur connecté** (jamais le compte de service). Sans jeton, aucun appel n'est fait (401).
3. Le relèvement du quota de `tibntick-backend` est demandé à Savio **plus tard**. D'ici là, le cache est la seule protection ; un 429 de MAAS est renvoyé tel quel (`Retry-After`) et les écrans gardent leur repli.

### D-227 · Distance et durée du prix calculées par le Core ; relais proches ; pays de repli des adresses · 2026-12-21

**Directive du mainteneur (texte libre, sans option) :** « enchaîne avec la distance du prix calculée côté Core, termine tout ce qu'il y a à faire côté Core dans ce sens-là, puis enchaîne sur les frontend GO et POINT et s'il manque quelque chose côté Core rajoute-le ».

**Décisions prises pour l'appliquer (aucune question posée) :**

1. **Le Core décide de la distance.** À la création d'un besoin (`DeliveryNeedApplicationService`) et d'une annonce (`AnnouncementApplicationService`), le Core calcule l'itinéraire entre les deux adresses avec MAAS et le jeton de l'utilisateur (`RouteMetricsService`) ; le mode suit le moyen de transport (voiture par défaut). La distance et la durée envoyées par le navigateur ne servent plus qu'en secours.
2. **Jamais moins que la ligne droite.** Si MAAS répond moins que la distance à vol d'oiseau, ou si MAAS est indisponible (503, 403, silence), la distance gardée est le maximum entre ce que le navigateur a envoyé et la ligne droite : un client ne peut plus obtenir un prix à 0 km. Valeurs absurdes (négatives, > 5 000 km, > 7 jours) écartées. Adresse sans coordonnées ou en (0, 0) : rien à calculer, les chiffres raisonnables du client sont gardés.
3. **Relais proches.** `GET /api/v1/gofp/relay-point-profiles/nearby?lat&lon&radiusKm&limit` : relais approuvés, actifs et non pleins, du plus proche au plus éloigné, avec la distance à vol d'oiseau (`distanceKind = STRAIGHT`) ; rayon 10 km par défaut (200 au plus), 20 résultats par défaut (50 au plus) ; les relais sans coordonnées sont écartés ; position impossible : 400. La distance par la route d'un relais choisi se demande à `POST /api/v1/gofp/maps/route`.
4. **Pays de repli des adresses.** `GET /api/addresses/search` accepte `country` (ISO 3166-1 alpha-2) ; sans lui, le pays et la ville de repli viennent de `tnt.gofp.addresses.default-country` (CM) et `default-city` (Yaoundé), au lieu d'être écrits dans le code. Cela prépare la Côte d'Ivoire sans la promettre : la couverture de MAAS pour ce pays reste à confirmer auprès de Savio.


### D-228 · TiiBnTick POINT : flotte du point relais, envois au guichet, colis non retirés · 2026-12-21

**Directive du mainteneur (texte libre, sans option) :** « Oui traites les !! » (réponse à la proposition de traiter les quatre manques de l'audit du front POINT : flotte, guichet avec sous-traitance, annonces du relais, colis non retirés), puis : « Le frontend de POINT […] doit maintenant refléter la logique métier complète de la plateforme TiiBnTick POINT et s'il y a des manques même côté core fais les ajouts nécessaires. De plus n'oublie pas que POINT est aussi censé gérer les flottes de véhicules, donc intégrer aussi pleinement côté core (si ce n'est déjà pas le cas) et côté frontend » ; « J'insiste sur le fait que l'interface de TiiBnTick POINT doit être complète et tout gérer concernant POINT !! ».

**Décisions prises pour l'appliquer (aucune question posée) :**

1. **Flotte du point : routes propres au point, pas les routes génériques.** `/api/v1/gofp/relay-point-profiles/mine/fleet/**` (véhicules : liste, ajout, conducteur, libération, maintenance, fin de maintenance, mise hors service ; livreurs : recherche par nom, conducteurs actuels). L'organisation et l'agence Kernel viennent **du point courant** de l'appelant (jamais du corps : un champ `agencyId`/`organizationId` est refusé, 400) ; un véhicule d'une autre agence répond « introuvable » (404 `VEHICLE_NOT_FOUND`) pour ne pas révéler la flotte d'autrui. Réponses typées : 404 `NO_RELAY_POINT`, 409 `RELAY_NOT_READY` (point non approuvé ou sans agence Kernel), 409 `VEHICLE_STATE`, 422 `DRIVER_NOT_ELIGIBLE`.
2. **Port `AgencyFleetUseCase` dans `tnt-resource-core`, sans contrôle de rôle.** Les cas d'usage génériques exigent `resource:read|write|reserve` (administrateurs d'agence) ; un propriétaire de point relais n'a pas ces rôles et n'en reçoit pas (les donner ouvrirait les routes génériques). Le port nomme l'agence dans chaque opération et refuse tout véhicule hors de cette agence ; la logique métier (événements, allocations, enregistrement de maintenance) reste unique : les méthodes gardées et le port appellent les mêmes méthodes internes. L'adaptateur qui l'appelle (`RelayFleetService`) a prouvé que l'appelant possède l'agence. Découvert par le test d'intégration (403 `resource:write`), pas par les tests unitaires.
3. **Conducteurs = livreurs indépendants agréés.** Un conducteur doit être `APPROVED` et actif (422 sinon). Il n'existe pas de « personnel » du point dans ce lot : `/api/v1/relay-operators` reste hors périmètre (le mainteneur n'a cité que flotte, guichet, annonces et colis non retirés).
4. **Faille signalée, non corrigée ici :** les routes génériques `/api/resources/vehicles/**` ne contrôlent que le tenant ; depuis le tenant unique (D-211), un compte avec les rôles `resource:*` d'une agence peut agir sur les véhicules d'une autre. À traiter par le chantier des permissions (voir aussi `GET /api/announcements/client/{id}` ci-dessous).
5. **Envois du propriétaire.** `GET /api/announcements/mine` : les annonces de l'utilisateur du jeton seulement. `GET /api/announcements/client/{clientId}` répond pour n'importe quel identifiant, sans contrôle (fuite de noms et de téléphones de destinataires) : **non modifié** (le front Go l'appelle), le BFF de POINT n'y touche pas. Création : devis (annonce `QUOTE_REQUEST`) ou prix fixe Go (besoin de livraison), toujours au nom du propriétaire du jeton ; le client du comptoir figure comme expéditeur.
6. **Sous-traitance à sa propre flotte : aucune sémantique d'argent inventée.** Le point publie l'annonce ; les candidatures de ses propres conducteurs sont signalées « Votre flotte » ; l'élection passe par le choix payé existant (défi puis confirmation, séquestre/espèces/fonds, garantie de retour vers un relais). Aucun contournement du paiement pour ses propres livreurs.
7. **Colis non retirés = lecture, pas nouveau cycle.** Le stock du point est comparé aux jours gratuits de **sa** politique de frais (`gracePeriodDays`) ; sans politique, aucun délai n'est supposé. Le délai de garde officiel d'une livraison (`relayStorageExpiresAt`), l'état `NOT_COLLECTED_AT_RELAY` et le retour à l'expéditeur restent ceux du Core (D-147/151/152) : le point ne paie jamais le retour, et peut remettre le colis tant qu'il est là. L'échéance officielle par livraison n'est pas exposée au point : voir « à ajouter côté Core » dans la spécification d'administration.

**Vérifié :** tests unitaires `RelayFleetControllerTest` (10), `AgencyFleetPortTest` (4), `AnnouncementControllerAccessTest` (8) ; test d'intégration `RelayFleetFullStackIT` (4 scénarios, application complète, PostgreSQL, Kafka et Redis de l7) : point non prêt, enregistrement dans sa propre agence, isolation entre deux propriétaires, conducteur agréé/non agréé, machine d'états complète, `/announcements/mine`.

### D-229 · Rôles POINT et Market, équipe d'un point relais, sécurité du Market · 2026-12-22

**Constat du mainteneur (texte libre) :** « ne vois tu pas qu'il manque certains [rôles] dans TiiBnTick concernant toutes les plateformes de TiiBnTick et particulièrement POINT ? »

**Proposition de l'assistant de séance (bilan) :** RELAY_POINT_OWNER (portée organisation), gestionnaire de point (portée agence), RELAY_OPERATOR conservé, chauffeur de point (portée agence), MARKET_PROVIDER, MARKET_MODERATOR ; limites : pas de route « mon équipe », garde du point = propriétaire seulement, routes du Market sans permission, routes approve/reject du Market ouvertes à tout utilisateur connecté, synchronisation des rôles vers le Kernel DEGRADED, rôle visible au jeton suivant.

**Questions posées et réponses :**

1. *Un seul rôle de chauffeur avec le type de contrat en donnée, ou deux rôles ?* Options : « Un seul rôle RELAY_POINT_DRIVER, avec le type de contrat en donnée (recommandé) » / « Deux rôles distincts, permanent et indépendant ». → « Un seul rôle RELAY_POINT_DRIVER, avec le type de contrat en donnée (ma recommandation) »
2. *Dans quelle application travaillent chauffeurs et livreurs ?* → « sur les interfaces de Go, POINT et le mobile (dans lequel est présent Go et POINT) »
3. *Market : prestataire unique, modérateur, rôle « commerçant » ?* → « Market oui prestataire unique, modérateur »
4. *Corriger tout de suite la faille approve/reject du Market ?* → « corriger la faille approve/reject du Market »
5. *Compléments du mainteneur (texte libre) :* « Il faudrait aussi des rôles pour les chauffeurs permanent ou indépendant (entre plusieurs point relais POINT), livreurs permanents (rien à voir avec le livreur permanent côté AGENCY), un gestionnaire (sachant que […] RELAY_OPERATOR actuel a pour portée Agency) d'un point relais POINT […] en plus du rôle RELAY_POINT_OWNER pour le propriétaire d'un point relais ou d'un réseau de points relais POINT. » Et : « Consigne aussi tout ce que tu as cité dans 3. Ce que ces rôles ne régleront pas seuls dans les tâches à faire ainsi que tous les nouveaux rôles à ajouter. »

**Directive du mainteneur (texte libre) :** « Je veux que tu réalises tout ce chantier du tout début jusqu'à la fin sans t'arrêter avant la fin complète et surtout respecte toutes les règles de travail […]. Puis à la fin mets à jour les deux fichiers des rôles et permissions en conséquences. »

**Décisions de l'exécutant pour l'appliquer (aucune question posée, valeurs par défaut du brief, section 11) :**

1. **Faille de modération.** `@RequirePermission(market-moderation-admin:read|manage)` posé sur les cas d'usage (annonces : approuver, rejeter, suspendre, lister en attente ; avis : approuver, rejeter, signaler, lister en attente), pas seulement sur les contrôleurs. Les routes `/api/v1/platform/market/listings/{id}/approve|reject|suspend` sont conservées mais **protégées** : elles n'étaient atteignables que par la clé d'un backend plateforme (jamais par un utilisateur final, qui y reçoit 401), dont les portées `MARKET:*` ne portent pas cette permission ; elles répondent donc 403 aussi aux clients plateforme. La modération passe par les routes d'administration `/api/v1/admin/market/**` (jeton utilisateur).
2. **Synchronisation hors ligne.** Pour APPROVE_LISTING, REJECT_LISTING, APPROVE_REVIEW, REJECT_REVIEW, le modérateur est l'utilisateur authentifié de l'opération (`OfflineOperation.getUserId()`), jamais l'`actorId` du JSON.
3. **Modèle d'autorité du point.** Le **propriétaire** agit par **propriété** (sa fiche livreur possède le point) avec les permissions de `RELAY_POINT_OWNER`, sans affectation de rôle requise (aucun propriétaire existant n'est bloqué) ; le **personnel** agit par appartenance active à l'équipe, avec les permissions du rôle de sa ligne (définition du rôle = énumération `TntRole`, source unique) ; le personnel de la plateforme (TNT_ADMIN, SUPPORT_AGENT) garde tous les droits. Les affectations de rôle du Core sont accordées **au mieux** à côté (rôle propriétaire à l'enregistrement du point, rôle du membre à son ajout, rôle chauffeur quand un véhicule lui est confié) et révoquées avec l'appartenance ; la table de l'équipe est ce que POINT croit.
4. **Équipe.** Table `gofp_relay_point_team_members` (rôles RELAY_POINT_MANAGER, RELAY_OPERATOR, RELAY_POINT_DRIVER ; type de contrat PERMANENT ou INDEPENDENT pour le chauffeur ; origine TEAM ou FLEET ; identifiant d'affectation conservé pour la révocation). Un gestionnaire ne peut ni ajouter, ni changer, ni retirer un gestionnaire ; seul le propriétaire le peut. Un chauffeur doit avoir un profil livreur approuvé et actif, quel que soit son contrat. Un chauffeur arrivé par la flotte (origine FLEET) quitte l'équipe quand son dernier véhicule du point est libéré ou retiré ; un chauffeur ajouté par l'équipe reste.
5. **Permissions retirées du brief : `relay-point-shipment:create|select`.** Les envois au guichet passent par les routes génériques `/api/delivery-needs` et `/api/announcements` avec le compte de l'appelant (et son paiement) ; déléguer l'envoi au personnel est une décision distincte, non prise ici.
6. **Permissions du Market non déclarées.** Les routes `/api/v1/platform/market/**` sont atteintes avec la clé du backend Market, qui ne porte aucune identité d'utilisateur final : une permission par utilisateur n'y est pas évaluable, et en exiger une casserait le backend Market et tous les prestataires existants (aucun n'a d'affectation). `MARKET_PROVIDER` est donc créé (permissions génériques : avis, notifications) mais **non attribué automatiquement** ; ses permissions propres (annonces, offres, campagnes, contrats, devis, commandes) sont à déclarer le jour où le Market transmet l'utilisateur final. Décision à prendre par le mainteneur (voir la spécification d'administration).
7. **`RELAY_OPERATOR`** garde sa portée agence et reçoit `relay-point:read` (le guichet lit le stock, les colis attendus, les horaires).
8. **Défaut constaté, non corrigé ici :** la contrainte `chk_offline_op_type` de `tnt_offline_operation` refuse le type `MARKET_COMMAND` ; toute opération Market hors ligne, même refusée, fait répondre 500 à `/api/v1/sync/push` au moment de l'enregistrer.

**Vérifié :** `MarketModerationUseCaseGuardTest` (2), `MarketEnforcementFullStackIT` (3), `RelayPointTeamFullStackIT` (5, dont un test de mutation : contrôle de permission neutralisé → 3 scénarios échouent), `RelayFleetFullStackIT`, `RelayDepositRetrievalFullStackIT`, `PointKernelAgenciesFullStackIT` ; catalogue régénéré (16 rôles, aucune permission déclarée sans route ni service). Détail : `docs/architecture/chantiers/roles-point-et-market-brief.md` et le rapport de fin de chantier.

### D-230 · Envois au guichet d'un point relais : qui crée, qui paie · 2026-12-23

**Directive du mainteneur (texte libre) :** « Traitons éfficacement les point suivants: - Permissions propres du Market non créées […] - Permissions relay-point-shipment:* non créées. Le guichet envoie avec le compte de l'appelant. Et celui-ci: Décider pour le Market : faire transmettre l'utilisateur final par le backend Market, puis attribuer MARKET_PROVIDER aux prestataires existants. […] Ainsi que celui-ci: 4. Défaut préexistant, non corrigé : la contrainte chk_offline_op_type refuse MARKET_COMMAND […] »

**Question posée :** *Au guichet d'un point relais, qui peut créer un envoi, et sur le compte de qui ? Aujourd'hui seul le propriétaire le peut, avec son propre compte comme client et payeur.* Options (libellé : détail) :
- « Propriétaire seul, sans permission (Recommended) » : on garde le fonctionnement actuel ; l'onglet Envois reste réservé au propriétaire, aucune permission `relay-point-shipment:*` n'est créée (elle ne serait appliquée nulle part) ; zéro risque d'argent engagé par un employé.
- « Employés créent, propriétaire et gestionnaires paient » : nouvelles routes côté point ; `relay-point-shipment:create` (opérateur, gestionnaire) crée l'envoi au nom du point, client = compte du propriétaire ; `relay-point-shipment:select` (gestionnaire, propriétaire) choisit et paie le livreur ; il faut décider du plafond et de la traçabilité du paiement.
- « Employés créent et paient » : comme ci-dessus mais l'opérateur peut aussi choisir et payer le livreur avec le compte du propriétaire ; le plus pratique, mais un employé engage de l'argent du propriétaire.

**Réponse (choisie) :** « Employés créent, propriétaire et gestionnaires paient ».

**Décisions de l'exécutant pour l'appliquer :**
1. Permissions `relay-point-shipment:create` (`RELAY_OPERATOR`, `RELAY_POINT_MANAGER`, `RELAY_POINT_OWNER`) et `relay-point-shipment:select` (`RELAY_POINT_MANAGER`, `RELAY_POINT_OWNER`), évaluées sur le point courant de l'appelant.
2. Routes `GET|POST /api/v1/gofp/relay-point-profiles/mine/shipments[/announcements|/delivery-needs]`, `GET …/{announcementId}/responses`, `POST …/{announcementId}/responses/{responseId}/selection/{challenge|confirm}`. Le **client et payeur est toujours le compte du propriétaire du point** (jamais celui de l'employé, jamais un champ du corps) ; un envoi publié pour un autre client est refusé (403).
3. Le code de confirmation du paiement est envoyé par le Kernel au **propriétaire** : un gestionnaire lance le paiement, le propriétaire lui communique le code. Aucun plafond ni journal de paiement propre n'est ajouté ici : à décider si le propriétaire veut un seuil au-delà duquel seul lui confirme (point ouvert).
4. Création d'annonce : `AnnouncementUseCase.createAnnouncementForRelayPoint` (sans `@RequirePermission announcement:create`, qui exigerait un rôle global détenu par l'employé) ; l'autorité est celle de `relay-point-shipment:create` sur le point. Les routes génériques `/api/announcements` et `/api/delivery-needs` ne changent pas.
5. Front POINT : l'onglet Envois est visible avec `relay-point-shipment:create` ; le bouton « Candidatures » (choix et paiement) n'apparaît qu'avec `relay-point-shipment:select`.

**Vérifié :** `RelayShipmentServiceTest` (7), `RelayPointTeamFullStackIT` (6, dont `counterShipmentsFollowTheRole`), tests du BFF et du front (65), captures de l'écran en opérateur et en gestionnaire.

### D-231 · Market : l'utilisateur final transmis par le backend Market, permissions propres, rôle prestataire · 2026-12-23

**Directive du mainteneur (texte libre) :** voir D-230 (même message) : « Permissions propres du Market non créées […] Décider pour le Market : faire transmettre l'utilisateur final par le backend Market, puis attribuer MARKET_PROVIDER aux prestataires existants. Les permissions propres du Market viendraient ensuite. » Aucune question posée (valeurs par défaut sûres, ci-dessous).

**Décisions de l'exécutant :**
1. **Transmission de l'utilisateur final.** Sur `/api/v1/platform/**`, si le backend envoie aussi `Authorization: Bearer <jeton de la personne>`, un filtre (`ForwardedEndUserWebFilter`, après le contrôle de portée `MARKET:*`/`LINK:*` du client plateforme) fait de la personne l'authentification des contrôleurs : `@CurrentUser`, le locataire et les permissions la voient comme sur un appel direct. Un jeton absent, invalide ou expiré laisse l'appel tel quel (client plateforme seul) ; la signature du jeton est toujours vérifiée. Une clé de client fausse reste 401.
2. **Permissions propres du Market (10).** Prestataire : `market-listing:write`, `market-offer:write`, `market-campaign:write`, `market-contract:write`, `market-quote:respond`, `market-order:manage` (rôle `MARKET_PROVIDER`). Acheteur : `market-order:create`, `market-quote:create`, `market-review:create`, `market-contract:sign` (rôle `CLIENT` existant). Posées au niveau des cas d'usage par `@MarketPermission` (donc aussi pour la synchronisation hors ligne). Lecture, recherche et vitrine publique : sans permission. Créer la première annonce ne demande aucune permission (c'est ainsi qu'on devient prestataire).
3. **Mode de déploiement `tnt.market.permissions.mode`.** `log` (**défaut**) : on évalue pour une personne identifiée et on journalise seulement ce qui serait refusé ; `identified` : on refuse (403) la personne identifiée qui n'a pas la permission. Un appel **sans personne** (appel propre du backend, traitement interne) n'est jamais refusé : ce que le backend peut faire reste borné par la portée de sa clé. Passage à `identified` : une fois les rôles attribués (point 4) et le backend Market passé à la transmission du jeton.
4. **Rôle `MARKET_PROVIDER`.** Attribué automatiquement (au mieux, idempotent) à la personne qui crée sa première annonce. Pour les **prestataires existants** : le Kernel ne relie pas un acteur à un compte utilisateur, aucune attribution en masse n'est possible depuis le Core ; un administrateur attribue le rôle compte par compte avec la route existante `POST /api/v1/admin/roles/assignments` (identifiant du **compte**, pas de l'acteur affiché dans la liste des prestataires).
5. **Non fait (à décider) :** la **propriété** (un prestataire ne peut agir que sur ses propres annonces, offres, campagnes) n'est pas vérifiée : un détenteur de `market-listing:write` peut modifier l'annonce d'un autre. À traiter dans un lot suivant, avec le mappage acteur → compte.

**Vérifié :** `ForwardedEndUserWebFilterTest` (4), `MarketAccessTest` (4), `MarketEndUserFullStackIT` et `MarketEnforcementFullStackIT` (voir le journal technique pour les résultats), catalogue des rôles régénéré.

### D-232 · File hors ligne : la contrainte `chk_offline_op_type` accepte `MARKET_COMMAND` · 2026-12-23

**Directive du mainteneur (texte libre) :** « Ainsi que celui-ci: 4. Défaut préexistant, non corrigé : la contrainte chk_offline_op_type refuse MARKET_COMMAND, donc /api/v1/sync/push répond 500 dès qu'une opération Market hors ligne est enregistrée. » Aucune question posée.

**Correction :** nouveau changeset `tnt-sync-003-allow-market-command-offline-op` (la contrainte est élargie, aucune donnée touchée, rejouable) ; l'ancien changeset n'est pas modifié. Test `OfflineQueueSchemaFullStackIT` : chaque valeur de `OfflineOpType` est stockée sur le vrai schéma (garde contre une nouvelle dérive entre l'énumération et la contrainte). Contrôle : l'ancienne contrainte refuse bien les lignes `MARKET_COMMAND` écrites par ce test.

### D-233 · Market : propriété des ressources, enrôlement, mode « identifié » par défaut, refus des opérations hors ligne · 2026-12-23

**Directive du mainteneur (texte libre) :** « Corriges aussi éfficacement les points: 2. Prestataires Market existants et MARKET_PROVIDER, 3. Propriété des ressources et 4. Mode log par défaut afin que tout soit pleinement effectif et fonctionnel de plus je veux que tu t'assures que côté Market que les refus pour absence de rôles ou permissions nécessaires soit pleinemnt fonctionnel. » (suite de D-231, points 4 et 5 ; « côté Market » = le front Market et son backend de plateforme, pas seulement le Core).

**Décisions de l'exécutant :**
1. **Propriété des ressources.** Nouvelle table `tnt_market.market_resource_owners` (changeset `009-create-market-resource-owners`, idempotent) : qui a créé quelle annonce, offre, campagne, contrat, demande de devis, commande ou avis. Chaque service applicatif Market vérifie, avant toute modification, que la personne est le propriétaire, un membre de la même organisation que lui ou un administrateur du Market (`market-commerce-admin:manage`). Refus : `ROLE_FORBIDDEN` (403) avec le message « Access denied: this <ressource> belongs to someone else. ».
2. **Prestataires existants.** Pas de rattrapage de masse (le Kernel ne relie pas un acteur à une annonce sans preuve) : l'enrôlement se fait **à la première action**. Quand une personne demande une permission de prestataire, `MARKET_PROVIDER` ne lui est attribué que si elle est un « prestataire connu » (elle possède une annonce du registre, ou une annonce porte son identité en `providerId`). Les permissions d'acheteur donnent `CLIENT` automatiquement (désactivable : `tnt.market.permissions.auto-enroll-buyers=false`). La **création** d'une annonce n'est pas gardée par une permission : elle enregistre le propriétaire et accorde `MARKET_PROVIDER`.
3. **Mode par défaut.** `tnt.market.permissions.mode` vaut désormais `identified` (refus réel). Toute valeur inconnue retombe sur `identified` (échec sûr) ; seul `log` donne le mode observation, à demander explicitement.
4. **Refus des opérations hors ligne.** Une opération de la file refusée par le Core n'est plus une erreur silencieuse : `POST /api/v1/sync/push` rend une liste `rejected` (`operationId`, `aggregateType`, `aggregateId`, `code`, `reason`) en plus des champs existants (ajout compatible). Un refus est définitif : l'opération n'est pas rejouée.
5. **Permissions de la personne pour l'interface.** `GET /api/v1/platform/market/me/access` rend `{permissions, admin}` : les permissions Market que la personne détient ou recevrait à l'enrôlement. Le jeton du Kernel ne porte pas les rôles TiiBnTick, l'interface les demande donc au Core.
6. **Front Market** (dépôt `TiiBnTick-Market-Frontend`) : connexion One ID (SSO), identité de la session à la place des identités factices, base locale rattachée à la personne, synchronisation réellement lancée (elle ne l'était jamais), refus expliqués dans la langue de la personne.

**Limites assumées :** à la création d'une annonce le `providerId` n'est pas confronté à l'appelant ; la propriété historique repose sur les indices d'identité disponibles ; retirer `CLIENT` à quelqu'un n'est pas un bannissement (il est ré-enrôlé) ; deux équipes de **deux organisations différentes** ne peuvent pas partager une ressource ; le message d'erreur est en anglais côté Core (l'interface le traduit à partir du code et du texte).

**Vérifié :** tests unitaires `MarketAccessTest` (5), `MarketOwnershipTest` (7), `MarketEnrollmentTest` (5), `SyncBatchApplicationServiceTest` et `OfflineQueueDomainServiceTest` ; tests d'intégration `MarketOwnershipFullStackIT` (7, dont refus hors ligne rapporté dans `rejected` et `me/access`), `MarketEndUserFullStackIT` (5), `MarketEnforcementFullStackIT` (3), `LiquibaseMasterChangelogIntegrationTest` (3), `OfflineQueueSchemaFullStackIT`, `RoleCatalogueDocumentTest`, `NoRoleCodeCheckArchitectureTest` : 24 tests, 0 échec. Contrôle par mutation : en retirant la conversion du refus en `rejected`, `refusedOfflineOperationIsReported` échoue (`rejected.length()` 0 au lieu de 1).

## 3. Documents de décisions détaillés par chantier

| Chantier | Document versionné |
|---|---|
| Dédoublonnage Go-Freelancer (architecture cible, hypothèses H1–H12, lots) | [architecture/chantiers/gofp-dedup-architecture-cible.md](../architecture/chantiers/gofp-dedup-architecture-cible.md), [audits/remediation/gofp-dedup/README.md](../audits/remediation/gofp-dedup/README.md) |
| Tarifs par type de véhicule (étude, grille proposée, sources) | [architecture/chantiers/tarifs-par-vehicule.md](../architecture/chantiers/tarifs-par-vehicule.md) |
| Cycle du colis, livraison, incidents, litiges, séquestre, Kafka par agrégat — décisions | [architecture/chantiers/decisions-evenements-colis-livraison.md](../architecture/chantiers/decisions-evenements-colis-livraison.md) |
| Même chantier — spécification cible de l'architecte (questions QO-1…QO-31) | [architecture/chantiers/cible-evenements-colis-livraison.md](../architecture/chantiers/cible-evenements-colis-livraison.md) |
| Fiabilité Kafka (wallet, outbox, anti-doublons, départ des groupes) | [audits/remediation/kafka-async-wiring.md](../audits/remediation/kafka-async-wiring.md) §8 |
| Migration vers le wallet Kernel | [audits/remediation/kernel-wallet-migration.md](../audits/remediation/kernel-wallet-migration.md) |
| Administrateurs de la plateforme (registre TNT_ADMIN, SYSTEM_OWNER, faille du jeton, K19, K20, alertes localisées) — D-159 à D-179 et directive du 2026-11-27 sur le message au propriétaire | [architecture/chantiers/registre-administrateurs-plateforme.md](../architecture/chantiers/registre-administrateurs-plateforme.md) |
| Canaux de notification du Kernel (D-202) | [architecture/chantiers/canaux-notification-kernel.md](../architecture/chantiers/canaux-notification-kernel.md) |
| Chat commun `tnt-chat-core` (D-209) | [plateforme-administration/specifications.md](../plateforme-administration/specifications.md) 7.3 quinquies |
| Tenant unique, fin du tenant système, premier administrateur par liste blanche, catalogue des rôles (D-211 à D-218) | [architecture/chantiers/tenant-unique-et-catalogue-des-roles.md](../architecture/chantiers/tenant-unique-et-catalogue-des-roles.md) |
| Agence, succursale, point relais d'agence et point relais POINT (D-221, D-222, D-224, D-225, D-228) | [architecture/agence-succursale-point-relais.md](../architecture/agence-succursale-point-relais.md) |
| Pertinence du multi-tenant par plateforme (D-203) | [architecture/chantiers/analyse-multitenant-par-plateforme.md](../architecture/chantiers/analyse-multitenant-par-plateforme.md) |
| Validations et réglages administrateur | [plateforme-administration/specifications.md](../plateforme-administration/specifications.md) |

### D-234 · Cartographie : le Core envoie les identifiants du client Kernel à MAAS · 2026-12-23

**Constat (log du front POINT, 2026-12-23) :** `GET /api/v1/gofp/maps/style` répond `401 Service cartographique : CLIENT_CREDENTIALS_REQUIRED`. Vérifié sur `map.yowyob.com` : MAAS répond `X-Client-Id and X-Api-Key are required for this service.` à tout appel sans ces deux en-têtes, quel que soit le jeton. L'adaptateur de D-226 n'envoyait que le jeton de l'utilisateur.

**Décision prise (aucune question posée, correction d'un défaut) :** `MaasMapsAdapter` envoie `X-Client-Id` et `X-Api-Key` en plus du jeton. Ils viennent de `tnt.maas.client-id` / `tnt.maas.api-key`, qui valent par défaut `TNT_KERNEL_CLIENT_ID` / `TNT_KERNEL_API_KEY` (le client Kernel du Core) ; `TNT_MAAS_CLIENT_ID` / `TNT_MAAS_API_KEY` les surchargent si MAAS attend un autre client. Vides : un avertissement au démarrage. Jamais journalisés, jamais envoyés à un navigateur.

**Non vérifié :** que le client Kernel du Core soit celui que MAAS autorise (`maas.kernel.client-permissions`) : un 403 de MAAS le dirait ; à confirmer avec Savio. Front Go : un 401 du service cartographique ne ferme plus la session (il renvoyait à la page de connexion).

### D-235 · Recherche d'adresses des formulaires : repli sur MAAS, plus sur Nominatim · 2026-12-23

**Constat (audit des champs de saisie de lieux de Go, POINT et Market) :** `GET /api/addresses/search` (formulaire d'envoi de Go) retombait, quand rien n'était connu du carnet, sur le Nominatim public d'OpenStreetMap (`tnt-geo-core`), et, si Nominatim échouait, **inventait des coordonnées** (3.848, 11.502, Yaoundé). Contraire à l'intention de D-226.

**Décision prise (correction d'un défaut, aucune question) :** nouveau port `IAddressGeocoderPort` et adaptateur `MaasAddressGeocoderAdapter` (Yowyob Location & Maps, jeton de la personne, cache de `MapsService`) ; `AddressApplicationService` s'en sert. Adresse inconnue de MAAS ou MAAS en panne : liste vide, jamais de coordonnées inventées. Vérifié par `AddressSearchTest` et `MapsFullStackIT` (MAAS simulé).

**Non touché, à décider :** le matching (`MatchingUseCase` via `GeoCoreAdapter`) géocode encore avec Nominatim et garde la coordonnée de repli de Yaoundé quand une annonce n'a pas de coordonnées ; il s'exécute sans jeton d'utilisateur (écouteur d'événements), or MAAS n'accepte que le jeton d'une personne (D-226, pas de compte de service). Le module `tnt-geo-core` (`/api/v1/geo/**`, utilisé par l'écran des relais de l'Entry Frontend) garde aussi Nominatim. Les trois attendent un compte de service MAAS ou une décision de Savio.

### D-236 · Toutes les opérations de Yowyob Location & Maps dans le Core, côté Link · 2026-12-23

**Demande :** « ajouter une fois tous les endpoints de MAAS_Yowyob dans le core, ils seront utilisés par la suite » ; emplacement choisi par le mainteneur : le module de Link (`tnt-link-back-core`), plateforme cartographique de TiiBnTick.

**Contrat lu :** `https://map.yowyob.com/v3/api-docs` (public) : 70 opérations, 14 contrôleurs (places, place-content, geocode, routing, reroute, tiles, terrain, traffic, tracking, safety-zones, geofence, offline, moderation, geo-data, platform/analytics/indoor).

**Décisions prises (aucune question posée) :**
1. **Un relais générique piloté par un catalogue**, pas 70 méthodes : `maas/maas-endpoints.json` (régénéré par `scripts/maas/generate-catalogue.py` quand MAAS évolue). `GET|POST|PUT|DELETE /api/v1/platform/link/maas/<chemin MAAS>` ; la liste servie est sur `GET /api/v1/platform/link/maas`. Même chaîne de sécurité que le reste de Link : clé de plateforme `LINK:*` + jeton Kernel de la personne ; MAAS reçoit le jeton de la personne et les identifiants du client Kernel (D-234), jamais un compte de service.
2. **Qui peut quoi se décide dans le Core**, car MAAS n'autorise que par client Kernel : 22 opérations d'administration (modération des lieux, avis, photos, horaires et incidents ; approbation des contributions ; ingestion de données ; statistiques `analytics` ; création de zones, de profils de routage et de paquets hors-ligne) sont sur `/api/v1/platform/link/maas-admin/**`, réservées à la permission `gofp-admin:manage` (TNT_ADMIN). Sur la route des utilisateurs elles répondent 404. Les 48 autres sont ouvertes à toute personne connectée.
3. **Garde-fous :** seules les opérations du catalogue ; paramètres inconnus refusés (400) ; accolades et valeurs de plus de 500 caractères refusées ; corps limités à 1 Mio (8 Mio pour les photos) ; segments de chemin et valeurs encodés comme valeurs. Réponses de MAAS relayées telles quelles (400, 404, 409, 410, 413, 415, 422, 429) ; 401 et 403 gardent « Service cartographique : CODE » (les fronts le reconnaissent et ne ferment pas la session) ; le reste devient 502, MAAS injoignable 503.
4. **Les routes typées de D-226/D-234/D-235 restent** (`/api/v1/gofp/maps/**`, avec cache) pour Go et POINT, et reçoivent `search` et `nearby` (`places/search`, `places/nearby`), branchés dans les champs de lieux de Go et de POINT.

**Limites connues :** une réponse de plus de 8 Mio (paquet hors-ligne) n'est pas relayée : utiliser `offline/packages/{id}/download-url/{layer}`. Pas de cache sur le relais générique. Le matching (`GeoCoreAdapter`) et `/api/v1/geo/**` utilisent encore Nominatim (voir D-235).

### D-237 · Relais MAAS en flux et avec cache, géocodage du Core sur MAAS (fin de Nominatim), tests du guichet · 2026-12-23

**Demande :** résoudre les quatre limites laissées par D-235 et D-236 (gros fichiers, pas de cache sur le relais générique, Nominatim encore utilisé par le matching et `/api/v1/geo/**`, quatre tests du guichet en échec).

**Décisions prises (aucune question posée, ce sont des corrections de limites déjà annoncées) :**
1. **Le relais générique de Link diffuse en flux.** La réponse de MAAS est transmise tronçon par tronçon (`toEntityFlux`), sans plafond de 8 Mio ni copie en mémoire : un paquet hors-ligne de n'importe quelle taille passe. `Range`, `If-None-Match` et `If-Modified-Since` sont transmis à MAAS ; `206`, `304`, `Content-Range`, `Accept-Ranges`, `ETag`, `Last-Modified` et `Content-Disposition` reviennent au client (un téléchargement est reprenable). Une demande avec `Range` demande à MAAS une réponse non compressée (`identity`). Le délai de lecture (30 s) s'applique entre deux tronçons, pas à la durée totale. Les erreurs gardent le traitement de D-236.
2. **Cache serveur du relais générique, décidé par le catalogue.** Chaque opération porte `cacheScope` (`NONE`, `GLOBAL`, `TENANT`) et `cacheTtlSeconds`, générés par `scripts/maas/generate-catalogue.py`. `GLOBAL` (tuiles, styles, terrain : identiques pour tous) ; `TENANT` (lieux, recherche, proche, géocodage, zones, trafic, paquets : un lieu PRIVÉ n'est visible que de son locataire, donc la clé contient le locataire `tid`) ; jamais gardé : tout ce qui n'est pas un GET, les données par personne (historique, positions), la modération, l'analytique, les téléchargements, une réponse autre que 200, une réponse que MAAS marque `no-store` ou `private`, une requête avec `Range` ou validateur, une réponse de plus de 2 Mio. Un jeton sans locataire n'est jamais servi depuis le cache ni n'y dépose rien pour les autres. Les demandes identiques simultanées partagent un seul appel. Poids borné (`tnt.maas.relay-cache-mb`, 64 par défaut, `relay-cache-enabled` pour l'éteindre). Indice navigateur `private, max-age=` pour les données `GLOBAL` seulement.
3. **Correction du cache typé (D-226).** `MapsService` gardait suggestions et géocodages sans tenir compte du locataire : un lieu privé trouvé par un locataire pouvait être servi à un autre. Les clés portent maintenant le locataire, et un jeton sans locataire n'est pas servi depuis le cache. Tuiles, styles et itinéraires restent partagés.
4. **Nominatim n'est plus le fournisseur par défaut.** Le port `INominatimClient` devient `IGeocodingProvider` (module géo). Deux fournisseurs, choisis par `tnt.geo.provider` : `maas` (défaut ; `MaasGeocodingProvider` dans Link, avec le jeton de la personne et les identifiants du client Kernel, via le même relais que le reste) et `nominatim` (adaptateur conservé, désactivé par défaut, pour une installation sans accès à MAAS). `/api/v1/geo/geocode`, `/reverse` et `/nearby/addresses` passent donc par MAAS.
5. **Plus de coordonnées inventées.** `GeoCoreAdapter` ne renvoie plus le centre de Yaoundé quand une adresse ne se localise pas : il ne renvoie rien, et le matching s'arrête avec un avertissement clair (`[Matching] Announcement … no coordinates`) au lieu de chercher des livreurs au mauvais endroit.
6. **Le matching n'a jamais à géocoder avec un compte de service.** Il s'exécute sur un événement, sans jeton de personne, et D-226 a écarté tout compte de service pour MAAS. À la place, `AddressLocator` géocode les adresses saisies sans choix sur la carte **à la publication de l'annonce**, c'est-à-dire avec le jeton de l'expéditeur, et les coordonnées sont enregistrées avec l'annonce (`Address.withCoordinates`). Confiance minimale 0,3, jamais de position (0,0), meilleur résultat gardé ; en cas d'échec l'adresse reste telle quelle. Les fronts Go envoient déjà les coordonnées quand le lieu est choisi sur la carte (`StreetSearch`), ce qui reste le chemin normal.
7. **Les 4 tests du guichet (`RelayShipmentServiceTest`) n'étaient pas un défaut du code ni du test.** Cause : le jar `tnt-roles-core` installé dans `~/.m2` datait d'avant l'ajout des permissions `relay-point-shipment:*` aux rôles (D-229 à D-232) ; le module `gofreelancer`, construit seul, lisait l'ancienne énumération `TntRole`. Après réinstallation des jars périmés (`mvn -o install -DskipTests` sur roles, geo, organisation, passerelle, sync, agence), les 789 tests du module passent. À refaire après tout changement dans un module de base avant de lancer les tests d'un module dépendant seul.

**Vérifié :** tests unitaires Link (47), géo, gofreelancer (794) ; `MapsFullStackIT` sur l'application réelle et PostgreSQL : flux de 20 Mio, reprise `Range`, cache par locataire, fournisseur de géocodage MAAS sans bean Nominatim.

**Non vérifié / reste :** un 403 de MAAS sur les opérations (autorisation du client Kernel, à confirmer avec Savio) ; le comportement du cache sous charge réelle (le poids est borné, pas les durées) ; une annonce d'un front qui n'envoie ni coordonnées ni adresse localisable n'est pas appariée (journalisé).

### D-238 · Tuiles de la carte : MAAS répondait 406 à l'en-tête Accept du Core · 2026-12-23

**Constat (journal du front POINT, 2026-12-23, après redéploiement du Core) :** le style passe (200) mais presque toutes les tuiles `GET /api/v1/gofp/maps/tiles/basemap/{z}/{x}/{y}` répondent `502 Service cartographique : HTTP 406` ; les fronts affichent « Le fond de carte est indisponible ». Cause : `MaasMapsAdapter.tile` demandait `Accept: application/vnd.mapbox-vector-tile, application/octet-stream`, un type que MAAS ne sert pas pour la plupart des tuiles. Le client qui fonctionne côté Link n'envoie aucun `Accept` (`*/*`).

**Décision prise (correction d'un défaut) :** la requête de tuile envoie `Accept: */*` et garde le `Content-Type` de la réponse de MAAS. Une réponse 404 portant l'enveloppe d'erreur de MAAS (`errorCode`) signifie « pas de tuile ici » : le Core répond `204` (tuile vide) au lieu d'une erreur ; un 404 sans enveloppe (page de proxy, service absent) reste une erreur. Le relais générique de Link envoyait déjà `Accept: */*`.

**Vérifié :** tests unitaires (`MaasMapsAdapterTest` 13, module 795) et `MapsFullStackIT` 9/9. **Non vérifié :** l'affichage de la carte sur le Core de dev redéployé (à constater après redéploiement).

### D-239 · Link : périmètre fonctionnel — origine des nœuds, BFF, DAO, confidentialité de la position · 2026-12-24

**Demande du mainteneur :** réaliser entièrement la plateforme Link (front + `tnt-link-back-core`) et la tester complètement ; fixer d'abord le périmètre fonctionnel après analyse du code, des dépôts Link (BFF Java, front) et des documents de conception (fonctionnalités, diagramme de classes du domaine).

**Constat (lecture du code, rien exécuté) :** les nœuds sont déclarés à la main (5 types de référence au Core, 7 types au front) et ne sont pas alimentés par les acteurs existants ni par le GPS des livreurs ; le réseau n'a pas de liens routiers entre nœuds ; une proposition DAO approuvée n'a aucun effet ; toutes les routes de Link sont `isAuthenticated()` sans droit propre ni modération ; deux BFF couvrent les mêmes routes (BFF Java sans test, routes Next.js du front) ; les alertes n'ont pas de date d'expiration dans le schéma ; Link n'a aucun test de bout en bout.

**Question 1 : d'où viennent les nœuds du réseau ?**
- **Projection automatique (Recommandé)** — Les livreurs, points relais, agences, antennes et hubs existants deviennent des nœuds, avec position et statut dérivés ; déclaration manuelle seulement pour les acteurs externes.
- Déclaration manuelle seulement — Chaque acteur déclare son nœud, comme aujourd'hui.

**Réponse : Projection automatique (Recommandé).**

**Question 2 : quel BFF garder pour le front Link ?**
- **Routes Next.js (Recommandé)** — Les routes `app/api/v1` du front (authentification, carte anonyme, pseudonymisation) ; le BFF Java est retiré.
- BFF Java — On garde `TiiBnTick-Link-Backend` et on y ajoute les routes manquantes.
- Les deux — Travail doublé et incohérences.

**Réponse : Routes Next.js (Recommandé).**

**Question 3 : quelle ambition pour le DAO de zone ?**
- **Règles typées appliquées (Recommandé)** — Une proposition approuvée devient une règle (véhicule, horaire, poids) vérifiée à la publication ou à l'affectation, d'abord en avertissement.
- Vote consultatif seulement — Aucun effet sur les livraisons.

**Réponse : Règles typées appliquées (Recommandé).**

**Question 4 : quelle confidentialité pour la position des acteurs ?**
- **Opt-in + position approximative (Recommandé)** — La position précise n'est partagée qu'avec accord ; les visiteurs anonymes voient une position arrondie ou seulement les lieux fixes (relais, agences, hubs).
- Position précise visible de tous — Comme la conception initiale.

**Réponse : Opt-in + position approximative (Recommandé).**

**Conséquences retenues :** (1) le service de nœuds du Core dérive les nœuds, positions et statuts des modules acteurs, organisation, relais/hubs et livraisons ; les types de nœuds sont alignés entre Core et front ; (2) le dépôt `TiiBnTick-Link-Backend` n'est plus la cible de développement, le front porte toutes les routes Link ; (3) le DAO gagne des règles structurées et un contrôle à la publication/affectation, d'abord en avertissement ; (4) des droits propres à Link, de la modération, des limites d'écriture et une règle de confidentialité de la position sont à définir. La preuve de position cryptographique et l'identité vérifiable restent hors périmètre (blockchain mise de côté). **Non fait :** aucun code modifié ; la liste ordonnée des lots reste à valider.

### D-240 · Mise à jour massive : bilan en lots, branche Core unique, fronts sur `main` · 2026-12-24

**Directive du mainteneur (texte libre) :** noter dans un fichier tout le travail à faire (Link, covoiturage de colis, hors ligne, navigation, suivi de colis vers Link, barre du haut de POINT, cache dynamique des frontends), analyser le covoiturage de colis dans Go et POINT, ajouter dès maintenant le mode hors ligne de Link, traiter en tout dernier l'offline-first de Go et POINT (DuckDB-WASM, synchronisation automatique), faire d'abord le bilan découpé en lots. Aucune question posée.

**Règles retenues :** une seule branche dédiée dans le Core pour toute cette mise à jour ; les frontends (Go, POINT, Market, Link, Entry) se modifient directement sur `main`, sans push sans demande ; l'interface de Link suit le skill `console-interface-design` ; chaque onglet de menu latéral doit ouvrir sa page ; les boutons de suivi de colis de Go, POINT et Market ouvrent Link et lancent le suivi ; POINT reçoit l'icône de notifications et l'ordre de barre de Go.

**Bilan :** `PLAN-MAJ-MASSIVE-LINK-ET-PLATEFORMES.md` (racine du monorepo) : lots C0 à C7 (Core), F1 à F9 (fronts), T (tests), Z (offline-first Go et POINT, en dernier). Constats utiles : cinq onglets du menu de Link pointent vers des pages inexistantes ; le covoiturage de colis n'existe pas dans le code ; Market a déjà DuckDB-WASM, pas Go ni POINT ; POINT est en Next 14.

**Non fait :** aucun code ; points à trancher listés à la section 10 du plan.

### D-241 · Mise à jour massive : droits Link, covoiturage, version de POINT, hors ligne, identité de Link, catalogue d'applications · 2026-12-24

**Questions posées et réponses (toutes les recommandations retenues) :**
1. **Matrice de droits de Link** — Matrice proposée (**Recommandé**) · plus stricte · plus ouverte. **Réponse : matrice proposée.**
2. **Covoiturage : rémunération et garde** — Prorata des kilomètres + garde chaînée (**Recommandé**) · 50/50 · convenu entre livreurs. **Réponse : prorata des km, le premier livreur reste responsable jusqu'à la confirmation de réception par le second.**
3. **Covoiturage : seuils** — Prudent ajustable par zone (**Recommandé**) · prudent fixe · souple. **Réponse : détour max 2 km ou 15 %, validité 30 minutes, colis sensibles ou de forte valeur exclus, ajustable par règle de zone DAO.**
4. **Version de POINT** — Monter en Next 16 (**Recommandé**) · rester en Next 14. **Réponse : monter en Next 16, en lot séparé avant le cache.**
5. **Périmètre hors ligne de Go et POINT** — Périmètre proposé (**Recommandé**) · lecture seule · élargi. **Réponse : périmètre proposé.**
6. **Conflits de synchronisation** — Règle par type de donnée (**Recommandé**) · le serveur gagne toujours · dernier écrit gagne. **Réponse : règle par type de donnée.**
7. **Données locales** — 7 jours chiffrées purgées à la déconnexion (**Recommandé**) · 30 jours · 24 heures. **Réponse : 7 jours, chiffrées, purge à la déconnexion.**
8. **Identité visuelle de Link** — Suivre l'existante (**Recommandé**) · trois directions à choisir. **Réponse : suivre l'identité existante.**

**Directive du mainteneur (texte libre, sans question) :** ajouter Link au catalogue des applications Yowyob à l'adresse `tiilink-dev.yowyob.com` ; toutes les plateformes doivent avoir le catalogue d'applications et y figurer. Constat : Link est listé (sans connexion unique) dans Go, POINT, Market et Entry, mais n'a ni lanceur ni connexion Yowyob ; le front Agency n'est pas dans le dossier de travail. Nouveau lot F10 dans `PLAN-MAJ-MASSIVE-LINK-ET-PLATEFORMES.md`.

**Non fait :** aucun code.

**Précision au point 8 de D-241 (mainteneur, 2026-12-24, texte libre) :** « l'orange est la couleur vitrine de TiiBnTick ». L'identité de Link garde l'orange `#f29200` comme couleur de marque et d'action principale ; l'orange des livreurs sur la carte doit être distingué de l'accent de marque, et son contraste vérifié.

### D-242 · Ports de développement des frontends et en-tête commun (logo, menu utilisateur) · 2026-12-24

**Directives du mainteneur (texte libre, sans question) :** (1) régler les ports par défaut de chaque frontend ; réponse validée : Entry 3010, Go 3020, POINT 3030, Agency 3040 (réservé), Market 3050, Link 3060, 3070 libre ; `package.json` et `.env.local` alignés (commits locaux sur `main`, rien de poussé). (2) Tous les frontends : photo de profil de la personne connectée en haut à droite, avec un menu déroulant (Mon profil, Paramètres, Changer de compte, Se déconnecter, thème clair/sombre, langue) ; logo de TiiBnTick (`logo-tiibntick-1.png`) en haut à gauche, qui ramène à la page d'entrée de la plateforme courante. Nouveau lot F11 dans le plan.

**Constats :** le logo est une image 1254 × 1254 à fond blanc opaque (version transparente à produire pour le thème sombre) ; aucun frontend n'a de logo dans `public/` ; Link n'a pas de barre du haut.

**Non fait :** aucun code pour F11.

### D-243 · Link C1/C2 : réseau projeté, droits, vie privée, modération, expiration · 2026-12-24

**Contexte :** exécution des lots C1 et C2 du plan de mise à jour massive, sur la branche unique `feat/maj-reseau-link-covoiturage-hors-ligne`.

**Réalisé et testé (108 tests unitaires, 10 d'intégration PostgreSQL/PostGIS avec les vrais fichiers de migration 001 à 009) :**
- C1 : les livreurs, indépendants, clients, opérateurs de relais et les hubs (points relais et hubs d'agence, lus depuis le catalogue géographique) apparaissent sur le réseau sans inscription ; événements de position, de statut, GPS en direct et de hub ; un nœud mobile silencieux depuis 15 minutes est affiché hors ligne ; rapprochement des hubs au plus une fois toutes les 10 minutes quand la carte est lue, et point d'accès administrateur pour le refaire.
- C2 : personne n'est sur la carte par défaut (partage `OFF`) ; la personne choisit `APPROXIMATE` (grille d'environ 330 m) ou `EXACT` ; un visiteur voit les lieux fixes exacts et les personnes qui partagent à environ 1 km près ; seul le propriétaire modifie son nœud (statut, position, balise) ; on ne s'inscrit que soi-même et jamais un lieu du catalogue ; téléphone, e-mail et zones d'un profil réservés au propriétaire ; le flux temps réel de la carte applique les mêmes règles ; modération par un administrateur (masquer un nœud, archiver une alerte avec motif) ; alertes qui expirent vraiment (durée selon le type : 2 h embouteillage, 4 h accident, 12 h inondation, 24 h autre, 3 j route coupée, 30 j nid-de-poule) ; une seule confirmation par personne, jamais sur son propre signalement ; seul l'auteur ferme son alerte ; balises expirées éteintes par un balayage toutes les 5 minutes ; limites de débit (10 signalements/h, 60 confirmations/h, 5 balises/h, 120 positions/min, 60 lectures/min par adresse pour la carte publique).
- Carte publique `GET /api/v1/platform/link/public/**` : sans jeton utilisateur, sans identifiant d'acteur ni auteur dans la réponse ; désactivée (503) tant que `tnt.link-back.public.tenant-id` (variable `TNT_LINK_BACK_PUBLIC_TENANT_ID`) n'est pas renseigné.

**Défaut préexistant corrigé (trouvé par les tests d'intégration) :** les adaptateurs de persistance des nœuds, alertes, propositions DAO et zones DAO réécrivaient la version 0 sur des lignes déjà en version 1 ou plus ; toute deuxième modification d'un même objet échouait (conflit de version). La version stockée est maintenant relue.

**Choix d'implémentation à connaître :** les droits de modération réutilisent la permission `gofp-admin:manage` (administrateur de la plateforme) au lieu de créer de nouvelles permissions `link:*` : aucune nouvelle déclaration à refaire côté Yowyob. Les droits « connecté / propriétaire » sont des contrôles de propriété dans les services, pas des codes de rôle. Gestionnaires d'agence ou de relais : leurs lieux viennent du catalogue et se modifient dans leurs consoles, pas par Link.

**Reste à faire pour la carte publique :** renseigner l'identifiant du tenant servi aux visiteurs sur chaque environnement.

### D-244 · Link C3 : recherche, couches de carte, routes réelles entre nœuds · 2026-12-24

**Contexte :** lot C3 du plan de mise à jour massive, sur la branche unique `feat/maj-reseau-link-covoiturage-hors-ligne`.

**Réalisé et testé (127 tests unitaires, 6 d'intégration PostgreSQL/PostGIS dont la recherche) :**
- `GET /nodes/search?q=&kinds=&limit=` : recherche sur le nom, la ville, la zone et la description (2 caractères minimum, 50 résultats au plus, `%` et `_` pris littéralement) ; ce que la personne n'a pas le droit de voir est retiré.
- `GET /map/layers?minLat&minLng&maxLat&maxLng&layers=nodes,alerts,beacons&kinds=` : nœuds, alertes et balises d'une zone en un seul appel, limité en fréquence par personne.
- `GET /nodes/{a}/road-link/{b}?mode=` et `GET /nodes/{id}/links?mode=&limit=` : la vraie route entre deux nœuds (ou vers les 5 voisins les plus proches) dessinée par MAAS `POST /routing/route` avec le jeton de l'appelant ; modes PEDESTRIAN, BICYCLE, MOTORCYCLE, CAR ; conservée 10 minutes ; une route introuvable répond 502, jamais une route inventée ; pour les voisins, le voisin reste listé sans route.
- Une route vers un nœud que la personne ne peut pas voir, ou qui n'a pas de position, est refusée.

**Choix :** la fiche d'un nœud reste servie par `/{nodeId}/profile` (déjà expurgée selon le lecteur en C2). Aucune nouvelle permission.

### D-245 · Link C4 : tableau d'annonces complet, règles DAO typées, accusés de lecture · 2026-12-24

**Contexte :** lot C4 du plan de mise à jour massive, sur la branche unique `feat/maj-reseau-link-covoiturage-hors-ligne`.

**Réalisé et testé (161 tests unitaires, 7 d'intégration PostgreSQL/PostGIS avec les migrations 001 à 011) :**
- **Tableau d'annonces :** une entrée est un transport (annonce du module livraison, réutilisée) ou un stockage (tenu par Link), avec un prix, un mode d'attribution (`AUCTION` : le propriétaire choisit parmi les offres ; `FIRST_COME` : le premier preneur l'emporte, de façon atomique en base), une durée de vie (15 minutes à 30 jours ; 24 h par défaut pour un transport, 7 jours pour un stockage) et un rayon de visibilité (0,5 à 200 km, 10 par défaut). `POST /board/listings`, `GET /board/listings/nearby?lat&lng&kinds=`, `/mine`, `/{id}`, `/{id}/claim`, `/{id}/offers`, `/{id}/accept/{offerId}`, `DELETE /{id}`. L'ancien `POST /board` continue de fonctionner (enchère, 24 h, 10 km). Sur un transport en premier arrivé, la première offre est choisie tout de suite ; si le choix échoue, l'entrée redevient ouverte. Personne ne répond à sa propre entrée ni à une entrée expirée, annulée ou prise. Le balayage de 5 minutes expire les entrées échues et retire l'annonce du module livraison.
- **Règles DAO typées :** une proposition peut porter une règle (types de véhicule autorisés, poids maximal, heures autorisées, certification requise), dont la valeur est validée avant le vote. Une règle approuvée gouverne la zone **en avertissement** ; un administrateur peut faire appliquer la zone (`PUT /dao/zones/{id}/enforcement`). Les règles sont vérifiées **à la publication** (les avertissements reviennent avec la réponse, un refus renvoie 422 avant qu'une annonce soit créée). `POST /dao/rules/check` permet de prévisualiser. Les heures sont lues dans le fuseau `tnt.link-back.dao.time-zone` (Africa/Douala par défaut).
- **Droits DAO (défaut corrigé) :** créer ou archiver une zone, faire appliquer les règles et lever une règle sont réservés aux administrateurs (`gofp-admin:manage`) ; auparavant n'importe quelle personne connectée pouvait créer ou archiver une zone. Un vote ne peut plus être clos par n'importe qui avant son échéance : après l'échéance chacun peut le clore, avant il faut un administrateur (`/close-now`), et le balayage clôt seul les votes échus.
- **Accusés de lecture :** table propre à Link (le moteur de notification n'a pas d'état « lu »), `GET /notifications/me` avec `read`/`readAt`, `/me/unread`, `/me/unread-count`, `POST /{id}/read` (404 si la notification n'est pas à la personne), `POST /me/read` (liste d'identifiants, ou tout si vide).

**Limites assumées :** (1) à l'**affectation**, les règles de véhicule et de certification ne sont pas vérifiées : le Core n'a pas de source fiable du véhicule ni des certifications d'un livreur ; la règle de certification n'est donc évaluée que quand l'appelant la fournit. (2) Le rayon de visibilité filtre l'affichage, il n'interdit pas de répondre à une annonce dont on connaît l'identifiant. (3) Aucun contrôle d'appartenance à la zone pour voter (aucune notion de résidence dans le Core). (4) Aucune nouvelle permission `link:*` : aucune nouvelle déclaration Yowyob.

### D-246 · Link C5 : covoiturage de colis par point relais · 2026-12-24

**Contexte :** Link doit proposer à deux livreurs dont les trajets se croisent de se passer un colis par un point relais, sans que personne soit forcé et sans perte de responsabilité.

**Décisions :**
- **Une suggestion, jamais un ordre.** `POST /pooling/scan` cherche, pour la personne qui appelle (en livreur qui donne ou en livreur qui prend), les points relais où un transfert fait gagner des kilomètres ; au plus **3 nouvelles suggestions** par recherche, une seule suggestion en cours par livraison (garantie par un index unique partiel en base). Les deux livreurs doivent accepter ; un refus clôt la suggestion ; sans réponse elle expire (30 minutes, balayage de 5 minutes).
- **Seuils prudents (D-241) :** détour du second livreur au plus **2 km ou 15 % de son propre trajet** (le plus petit des deux), gain du premier d'au moins 1 km, gain net positif. Une zone DAO peut changer ces trois nombres par des règles « paramètre » (`POOLING_MAX_DETOUR_KM`, `POOLING_MAX_DETOUR_PERCENT`, `POOLING_VALIDITY_MINUTES`) ; le plus strict gagne quand des zones se chevauchent. Ces règles ne rendent jamais une annonce « en infraction ».
- **Exclusions :** colis fragile, périssable, sous froid ou avec contrôle d'identité ; colis dont le montant convenu atteint `tnt.link-back.pooling.high-value-amount` (100 000 par défaut). Le Core n'a pas de valeur déclarée de colis : le montant convenu en tient lieu.
- **Responsabilité :** le premier livreur reste responsable jusqu'à ce que le second confirme avoir reçu le colis (`/receive`). Le dépôt (`/deposited`) est vérifié contre la livraison (elle doit attendre à ce relais) ; la réception appelle le module livraison, qui change de livreur (ligne D6 de la machine à états, déclencheur `RELAY_HANDOVER`) ; si la livraison refuse, rien n'est enregistré et le premier livreur reste responsable.
- **Facturation :** la livraison émet les kilomètres de chaque tronçon (`replacedCourierId`, `replacementCourierId`, `replacedLegKm`, `remainingKm`), que le portefeuille paie déjà au prorata (QO-11/D-153) : aucune facturation nouvelle.
- **Vie privée :** les positions des livreurs servent au calcul et ne sont jamais renvoyées ; les réponses ne portent que les identifiants des deux parties, le point relais et les kilomètres. Seules les deux parties lisent ou agissent ; le personnel du relais voit les transferts attendus (`GET /pooling/hubs/{id}/expected`, permission `delivery:relay-handoff`).
- **Évènements :** topic `tnt.link.pooling.events` (clé = identifiant de la suggestion), évènements `PoolingSuggested/Answered/Accepted/Declined/Deposited/Completed/Cancelled/Expired`, publiés au mieux (sans boîte d'envoi : la suggestion enregistrée reste la source de vérité).
- **Module livraison étendu (sans doublon) :** `DeliveryLifecycleUseCase.handOverFromRelayHub`, qui vérifie que la livraison attend à ce relais.

**Limites assumées :** (1) distances à vol d'oiseau pour la sélection (la route réelle n'est pas interrogée pour chaque couple), d'où des seuils prudents ; (2) seul le transfert par point relais est géré, pas la remise main à main avec code ; (3) pas de vérification que le second livreur a la capacité (poids/volume) de prendre le colis ; (4) le gain de kilomètres est une estimation, la facturation réelle suit les kilomètres de la livraison ; (5) aucune nouvelle permission : aucune nouvelle déclaration Yowyob.

### D-247 · Link C6 : géorepérage, alertes de proximité, réputation et défis par zone · 2026-12-24

**Directive libre du même jour (citée telle quelle) :** « Et n'oublie pas pour les services cartographique on utilise MAAS_Yowyob !! Et utiliser au maximum tous les endpoints fournies par celui ci !! » → MAAS reste le seul fournisseur cartographique ; un passage dédié (voir ci-dessous « Suite MAAS ») exploite ses endpoints au-delà du calcul d'itinéraire déjà branché.

**Décisions :**
- **Relais surveillés par le géorepérage du module temps réel :** à chaque rapprochement des relais (toutes les 10 minutes et par locataire au plus), Link enregistre une zone `RELAY_HUB` par point relais (identifiant dérivé du relais : ré-enregistrer ne fait que rafraîchir ; rayon `tnt.link-back.geofence.hub-radius-meters`, 150 m). Les entrées et sorties arrivent sur `tnt.realtime.geofence.triggered` : Link tient la présence au relais (`GET /hubs/{id}/presence`, permission `delivery:relay-handoff`) et, à l'entrée, rappelle au livreur qui donne de confirmer le dépôt, ou à celui qui prend de réceptionner le colis qui l'attend (lien avec D-246).
- **Alertes de proximité aux expéditeurs :** sur chaque position d'un livreur en mission, Link compare à l'adresse de livraison et prévient l'expéditeur **une fois à 500 m, une fois à 150 m** (seul le seuil le plus proche atteint est annoncé). Aucune position n'est renvoyée à l'expéditeur ni stockée pour cela.
- **Validation de la remise par zone :** une livraison ne compte pour la réputation que si le livreur était à moins de `tnt.link-back.reputation.validation-radius-meters` (500 m) de l'adresse, avec une position de moins de 30 minutes. Sinon elle est livrée pour le colis mais ne rapporte rien (« non vérifiée »). La zone DAO la plus petite contenant l'adresse est enregistrée avec la livraison.
- **Réputation :** `DeliveryDelivered` (topic des livraisons) → +0,2 de confiance, +10 points, +1 livraison vérifiée ; une livraison n'est comptée qu'une fois (clé = identifiant de livraison).
- **Une seule source de badges :** la règle NEW / CONFIRMED / LOYAL vit dans `tnt-common-core` (`CourierTier`) ; la fiche livreur de Go et les badges du nœud Link l'appellent toutes deux. Le catalogue des autres badges de Link (TRUSTED_REPORTER, COMMUNITY_PILLAR, SUPER_DELIVERER, VETERAN, EXPLORER) reste celui du nœud ; les badges ancrés en chaîne du module de confiance restent mis de côté (blockchain, directive du 2026-11-26).
- **Défis géographiques :** un administrateur (`gofp-admin:manage`) crée un défi par zone DAO (cible de livraisons vérifiées, points de récompense, fenêtre d'au plus un an) ; la progression est **comptée** à partir des livraisons vérifiées de la zone dans la fenêtre (jamais stockée) ; la victoire est enregistrée une seule fois par livreur, donne les points et une notification. Endpoints : `GET /challenges`, `/challenges/mine`, `/challenges/{id}/ranking`, `POST /challenges`, `POST /challenges/{id}/cancel`, `GET /leaderboard/zones/{zoneId}?days=&limit=`.
- **Notifications :** modèles `notify.link.*` ajoutés à l'i18n (fr/en), dans la langue du destinataire.

**Limites assumées :** (1) le classement par zone ne donne pas de nom (comme le classement existant) : le nœud se lit par `/nodes/{id}`, avec ses règles de confidentialité ; (2) les seuils d'expérience de Link utilisent les valeurs par défaut de Go (5/5/50/6 mois) ; si Go les change dans sa configuration, la règle commune est la même mais les seuils de Link ne suivent pas ; (3) un colis déjà livré avant cette version n'est pas rétro-compté ; (4) la preuve de position (PoL) reste hors périmètre ; (5) aucune nouvelle permission : aucune nouvelle déclaration Yowyob ; (6) côté administration : création et annulation des défis, à reporter dans la spécification de la plateforme d'administration.

**Suite MAAS (directive ci-dessus) :** inventaire fait sur `maas/maas-endpoints.json` (~70 opérations, passerelle `LinkMaasController` déjà ouverte à toutes) ; à brancher en priorité dans Link : `/routing/matrix` (affiner les distances du covoiturage au lieu du vol d'oiseau), `/traffic/incidents` et `/safety-zones` (couches de la carte), `/places/search` (recherche), `/routing/isochrone` (zone atteignable), `/routing/map-match` et `/routing/reroute` (suivi), `/offline/packages` (mode hors ligne), `/tiles/*` et `/geocode/*` côté frontends.

### D-248 · Link : les routes de MAAS confirment le covoiturage de colis · 2026-12-24

**Suite de la directive du 2026-12-24 (MAAS, maximum d'endpoints) :** la sélection du covoiturage (D-246) se fait toujours à vol d'oiseau (peu coûteuse), puis chaque suggestion retenue (trois au plus par recherche) est **recalculée sur les routes réelles** du service de routage (MAAS `POST /routing/route`, avec le jeton de la personne, mode `tnt.link-back.pooling.road-mode`, moto par défaut) : six tronçons (livreur→destination, livreur→relais, relais→destination, trajet propre du second livreur, second livreur→relais, destination→fin de son trajet), avec le cache de 10 minutes des routes.
- Si la route montre que le détour du second livreur dépasse la règle, ou que le gain n'est plus positif, la suggestion est **abandonnée**.
- Si le service de routage ne répond pas, l'estimation à vol d'oiseau est gardée et la suggestion porte `roadChecked = false` (l'interface peut l'indiquer) ; `roadChecked = true` quand les routes l'ont confirmée.
- Migration `014` : colonne `road_checked`.
- Le reste des opérations de MAAS (trafic, zones de sécurité, lieux, tuiles, géocodage, isochrones, terrain, paquets hors ligne, positions) est déjà servi à tous les frontends par la passerelle `/api/v1/platform/link/maas/**` (D-236) avec le jeton de la personne : les frontends les appellent directement (couches de trafic et de sécurité de la carte, recherche de lieux, tuiles, hors ligne), sans les recopier dans le Core.

### D-249 · Link (frontend) : menu épuré, écrans du réseau, relais du BFF et connexion Yowyob · 2026-12-24

Décisions prises par le chantier, dans le cadre du mandat « traiter les lots dans l'ordre, sans s'arrêter » (pas de question posée) :
- **Menu :** les entrées mortes sont retirées ; `/pol` (preuve par blockchain) est retiré du menu — la blockchain reste mise de côté. Nouveaux écrans : alertes, DAO, covoiturage de colis, classement, paramètres.
- **BFF de Link :** un relais générique à liste blanche vers les routes `/api/v1/platform/link/**` du Core (tableau d'annonces, DAO, classement, défis, présence des relais, covoiturage, notifications, couches de carte, nœuds). Les écritures refusent toute origine étrangère. Aucun jeton ni clé n'atteint le navigateur.
- **Français/anglais :** Link a sa propre couche de traduction (clés plates, langue mémorisée dans l'interface), sans chaîne en dur dans les nouveaux écrans.
- **Suivi d'un colis :** `?track=<code>` ouvre Link sur le colis ; Go et Point affichent « Suivre sur la carte » à côté de chaque code de suivi (adresse de Link : `NEXT_PUBLIC_LINK_URL`, sinon l'environnement de test en ligne).
- **Connexion Yowyob One ID dans Link :** même parcours que Go, Point et Market (code + PKCE, retour sur `/auth/callback`) avec le client Kernel du Core ; les jetons restent dans les cookies httpOnly de Link, le renouvellement et la déconnexion passent par le Kernel avec la clé de l'application (les jetons SSO sont refusés par la passerelle « plateforme »). L'adresse `http://localhost:3060/auth/callback` (et celle de l'environnement en ligne) **reste à déclarer au Kernel** pour ce client.
- **Lanceur d'applications :** présent dans Link ; Link passe en `sso: true` dans le catalogue de Go, Point, Market et du lanceur d'administration d'Entry (qui marque aussi Point et Market).

**Limites assumées :** le classement n'affiche pas de noms (identifiants raccourcis) ; la page `/profile` ne permet pas encore de changer la photo ; le temps réel (WebSocket du Core) n'est pas encore branché dans Link.

### D-250 · Frontends : couches MAAS de la carte, hors ligne de Link, covoiturage dans Go/Point, Next 16 pour Point, cache des lectures · 2026-12-24

Décisions prises par le chantier (mandat « traiter les lots dans l'ordre, sans s'arrêter », aucune question posée) :
- **Carte de Link (MAAS, directive D-247) :** nouvelles couches « Incidents de circulation », « Fluidité du trafic » (les routes fluides ne sont pas dessinées), « Zones de sécurité » (indice de risque, jamais une accusation) et outil « Zone atteignable » (isochrone 10/20/30 min à moto). Elles passent par le relais `/api/maas/**` du BFF (liste blanche étendue à `safety-zones` et `routing/isochrone`), ne sont chargées que si la couche est active et au-dessus d'un zoom minimal (MAAS limite la zone à 2° de côté), requête annulée dès qu'une plus récente part. Les faux boutons (« Beacon activé », classement fictif) sont retirés ; « Classement » ouvre la vraie page.
- **Hors ligne de Link (F9) :** file d'envois différés pour les alertes (signalement), rejouée une seule fois au retour du réseau ; un envoi interrompu devient « incertain » et la personne choisit (le Core n'a pas de clé d'idempotence, un renvoi automatique pourrait créer un doublon). Dernières lectures (nœuds, alertes) gardées par personne dans IndexedDB (7 jours au plus, purgées à la déconnexion). Service worker limité à ce qui n'est pas personnel (tuiles, style, images, page de repli). **Reste à faire :** confirmer/résoudre une alerte et couper une balise hors ligne (le type de file les prévoit, l'interface pas encore), annonces et colis suivi hors ligne, paquets hors ligne MAAS.
- **Covoiturage dans Go et Point (F7) :** simple lien vers la page `/pooling` de Link (missions du livreur ; colis attendus du point). Un écran natif exigerait des routes du Core accessibles avec le client plateforme de Go/Point (aujourd'hui `/api/v1/platform/link/**` exige un client avec le droit `LINK:*`) : **point ouvert côté Core** (façade pooling sous les routes GOFP).
- **Point passe en Next 16 / React 19** (API de requête asynchrones, `next lint` remplacé par `tsc --noEmit`). Serveur de développement de Point sur le port 3030 : à relancer.
- **Cache des lectures (F8) :** Go et Point reçoivent un cache « périmé pendant revalidation » en mémoire (clé explicite, 20 s par défaut, requêtes identiques dédupliquées, vidé à chaque changement de personne ou d'espace et à la déconnexion, jamais écrit sur disque). Link vide son cache TanStack quand la personne change. **Market** lit déjà une base locale (pas de cache réseau à ajouter) et **Entry** (administration) garde la lecture exacte par choix explicite : pas de cache partagé. Service worker de fichiers statiques et page de repli ajouté à Go, Point, Market. Non fait : cache persistant en IndexedDB pour Go/Point (viendra avec le lot hors ligne Z), invalidation par évènements temps réel du Core.
- **Connexion Yowyob dans Link (F10) :** voir D-249 ; adresse de retour de Link à déclarer au Kernel.

### D-251 · Link : flux temps réel de la carte (SSE) relayé par le BFF · 2026-12-24

Décision prise par le chantier (mandat « traiter les lots dans l'ordre, sans s'arrêter », aucune question posée) :
- **Problème :** le navigateur ne peut pas ouvrir le WebSocket STOMP du Core (impossible d'y joindre le jeton du Kernel ni la clé de plateforme à la poignée de main), et Link ne garde aucun jeton côté navigateur. Le client WebSocket de Link visait un BFF inexistant (`ws://localhost:8100`) et échouait en boucle.
- **Core :** nouvelle route `GET /api/v1/platform/link/live?tiles=<geohash,…>` (flux d'évènements serveur, clé de plateforme `LINK:*` + jeton de la personne). Elle reprend les canaux de tuiles que le moteur temps réel alimente déjà (`/topic/link/tile/{geohash}`) : rien n'est publié deux fois. Seuls les évènements du **tenant de l'appelant** sont transmis ; ce que contient chaque évènement a déjà été filtré à la publication (une personne qui ne partage pas sa position ne produit aucun évènement). Évènements nommés `node` ou `alert`, battement `heartbeat` toutes les 15 s. Au plus 24 tuiles, alphabet geohash strict, sinon 400.
- **Link (BFF) :** la route du BFF ouvre ce flux côté serveur et le relaie au navigateur ; le navigateur ne voit jamais de jeton. Le client WebSocket est remplacé par ce flux ; sans flux (Core injoignable), la carte reste utilisable : après chaque déplacement ou zoom, les nœuds et alertes autour du nouveau centre sont relus (zoom 9 et plus). Le flux se rouvre quand les tuiles de la vue changent et reprend avec un délai croissant s'il est refusé.
- Aucune action d'administrateur n'est créée par cette décision.

### D-252 · Link : noms du classement, photo de profil, hors ligne des alertes, carte regroupée, vie privée de la liste · 2026-12-24

Décisions prises par le chantier (mandat « traiter les lots dans l'ordre, sans s'arrêter », aucune question posée) :
- **Classement par zone (Core) :** `ZoneRankResponse` porte un `displayName`, calculé par les règles de visibilité existantes (`NodeVisibility.forViewer`) : absent quand l'acteur est masqué par un administrateur, ne partage pas sa présence ou n'a pas de nom ; jamais de téléphone ni d'e-mail. Link affiche ce nom, sinon « Actor xxxxxx » (lève la limite assumée de D-249).
- **Photo de profil (Link) :** la page `/profile` envoie/supprime la photo par le BFF (`/api/me/photo`, JPEG/PNG/WebP, 5 Mo max, requête inter-sites refusée) vers les routes `…/actors/me/photo` du Core ; le Kernel reste seul à stocker l'image. Le lanceur d'administration d'Entry affiche la même photo dans son menu de compte.
- **Hors ligne des alertes (Link) :** confirmer ou résoudre une alerte sans réseau met l'action en file (une seule fois, sans doublon sur le même couple type/identifiant) ; même sémantique « exactement une fois » que D-250.
- **Carte :** acteurs regroupés (supercluster, en dessous du zoom 16, clic = zoom) ; les marqueurs sont reconstruits seulement quand leur aspect change ; les puces « Livreurs » et « Hubs & relais » commandent réellement les couches. Premier lancement : les couches par défaut restent actives (avant, tout démarrait éteint faute d'état mémorisé).
- **Vie privée de la liste de la carte :** la liste `nodes/nearby` du BFF ne transmet plus ni téléphone ni e-mail ; le contact d'un acteur n'est chargé qu'avec son profil, à la sélection.
- **Français/anglais :** il ne reste plus de chaîne française en dur côté navigateur dans Link (modale de connexion, échecs de carte, géolocalisation, erreurs des stores) ; `tNow()` sert le code hors composants. Les messages d'erreur des routes du BFF (serveur) restent en français : le serveur ne connaît pas la langue de la personne.
- **Entry :** premiers tests (vitest) : garde inter-sites du relais admin et lanceur d'applications.
- Aucune action d'administrateur n'est créée par cette décision.

### D-253 · Lot Z : périmètre et politique de conflit du hors ligne d'abord de Go et POINT · 2026-12-24

**Question 1 — Périmètre local de la première version.** Contexte montré : `/api/v1/sync/{push,pull,bootstrap,schema/duckdb}` existe déjà dans `tnt-sync-core`, idempotent par identifiant d'opération ; un applicateur Go couvre statut de livraison + preuves ; rien n'existe pour POINT.
Options présentées :
- « Go lecture+écriture, POINT lecture seule (Recommandé) » — Go : missions en lecture locale, statut/GPS/preuve en file (le Core sait déjà les appliquer). POINT : colis présents, retraits attendus et annonces en lecture locale seulement ; réception/remise restent en ligne tant que l'applicateur Core POINT n'existe pas.
- « Go et POINT complets » — ajoute au Core un applicateur POINT (réception, remise contre code, mouvements de stock) puis la file locale côté POINT.
- « Go seulement » — seul le livreur travaille hors ligne ; POINT reste en ligne avec le cache de lecture déjà livré.
**Réponse : « Go lecture+écriture, POINT lecture seule (Recommandé) ».**

**Question 2 — Conflits et données locales.**
Options présentées :
- « Serveur gagne + refus expliqués (Recommandé) » — statut officiel d'une mission : le serveur gagne (un statut déjà atteint est ignoré, comme l'applicateur Core) ; une opération refusée reste visible avec sa raison, jamais perdue ; données locales conservées 7 jours, purgées à la déconnexion ; preuves (photo/signature) chiffrées avec une clé de session.
- « Demander à la personne en cas de doute » — même base, mais toute divergence ouvre un écran de choix.
- « Fusion automatique » — le client gagne pour les champs qu'il a seul modifiés, le serveur pour le reste.
**Réponse : « Serveur gagne + refus expliqués (Recommandé) ».**

Conséquences : pas de nouvel applicateur POINT dans le Core (C7 se limite à l'inventaire : l'API et l'applicateur Go existent) ; POINT reçoit un instantané local en lecture et un indicateur d'état ; Go reçoit la file locale d'opérations (statut, position, preuve) rejouée par `/api/v1/sync/push`. Aucune action d'administrateur créée.

### D-254 · Lot Z livré (première version) et écarts assumés · 2026-12-24

Décisions prises par le chantier en application de D-253 (aucune question posée) :
- **C7 (inventaire) :** `tnt-sync-core` expose déjà `POST /api/v1/sync/push`, `GET /api/v1/sync/{pull,bootstrap,schema/duckdb}`, idempotent par identifiant d'opération ; types d'opération : `GPS_UPDATE`, `MISSION_STATUS_UPDATE`, `PACKAGE_SCAN`, `HUB_DEPOSIT`, `DELIVERY_CONFIRMATION`, `ANOMALY_REPORT`, `FORM_SUBMISSION`, `MARKET_COMMAND` ; règles de conflit `SERVER_WINS`, `CLIENT_WINS`, `MANUAL_MERGE`, `DISCARDED`. Applicateurs existants : Go (statut de livraison + preuves, un statut déjà atteint est ignoré), Market, Agency (missions, GPS). Aucun pour POINT, conformément à D-253 : aucun code Core ajouté.
- **Go :** la file d'envoi (statut, preuves, code de remise, bandeau, actions refusées visibles) existait déjà ; ajouté : copie locale de la liste des missions du livreur (7 jours, par personne, datée, jamais utilisée pour masquer un refus du serveur, purgée quand la session se termine ; la file d'envoi, elle, est conservée : des actions non envoyées ne sont pas perdues à la déconnexion).
- **POINT :** option `offline` de `useQuery` : colis présents, retraits attendus, horaires et tarifs gardés (7 jours, par personne et espace), montrés avec leur date sans réseau, bandeau « consultation seulement » ; purge à la déconnexion. Réception et remise restent en ligne.
- **Écart 1 — DuckDB-WASM non adopté :** les lectures à garder sont des listes simples ; IndexedDB suffit (déjà utilisé par la file de Go) et évite un binaire WebAssembly de plusieurs Mo dans deux fronts. À reprendre si des requêtes locales (filtres, jointures) deviennent nécessaires.
- **Écart 2 — chiffrement des preuves non fait :** D-253 prévoyait « preuves chiffrées avec une clé de session ». Une clé gardée à côté des données ne protège pas ; une clé seulement en mémoire rendrait les preuves en file illisibles après un redémarrage du navigateur, donc perdues. Décision à reprendre (clé dérivée d'un code de l'appareil ou preuves non conservées après N heures).
- **Écart 3 — position GPS en file (Go) non faite :** la file de Go ne porte pas encore `GPS_UPDATE`.
- Aucune action d'administrateur n'est créée par cette décision.

### D-255 · Link : vues par organisation et par agence Kernel ; correctif du hors ligne ; menus repliables · 2026-12-24

Décisions prises par le chantier (mandat « sans s'arrêter », aucune question posée) :
- **Vues par contexte Kernel (Core + Link) :** tout le monde voit tout le monde dans sa propre organisation Kernel (couche « Mon organisation ») ou sa propre agence Kernel (couche « Mon agence »), à leur position **exacte**, quel que soit leur choix de partage public (`OFF`/approximatif). Seule la modération d'un administrateur (`hiddenByAdmin`) masque un membre ; un nœud sans position ne peut pas être placé.
  - **D'où vient le contexte :** de l'identité (jeton) de la personne, jamais d'un paramètre de requête : `GET /api/v1/platform/link/nodes/kernel-members?scope=ORGANIZATION|AGENCY&minLat…` lit l'organisation/l'agence de l'appelant ; un `contextId` passé en paramètre est ignoré (test `kernelMembersUseTheCallersOwnContext`). Personne ne peut regarder dans une organisation à laquelle il n'appartient pas.
  - **Comment le Core l'apprend :** à l'ouverture de Link (`GET /nodes/me`), `claimKernelContext` retient l'organisation et l'agence du jeton dans le nœud (colonnes `kernel_organization_id`, `kernel_agency_id`, changeset `015-link-node-kernel-context.sql`, idempotent, avec index partiels). Seul un identifiant non nul remplace l'ancien : une session sans agence n'efface pas l'agence connue.
  - **Limite assumée :** un acteur qui n'a jamais ouvert Link depuis qu'il porte ce contexte n'apparaît pas dans la vue (le Core n'a pas son contexte : les événements Kafka d'acteur ne portent pas l'organisation). Il apparaît dès sa première ouverture de Link.
  - **Aucune nouvelle permission :** route en `isAuthenticated()` comme `/nodes/nearby` (limite de débit commune) ; le catalogue des rôles et les 99 permissions / 15 rôles déclarés chez Yowyob restent inchangés (comparaison code ↔ fichiers faite le 2026-12-24 : rien à ajouter, retirer ni renommer).
  - **Link :** deux couches (`KERNEL_ORGANIZATION`, `KERNEL_AGENCY`), éteintes par défaut, proposées (puces et panneau des couches) **seulement** si la session porte l'organisation / l'agence ; anneau bleu nuit (organisation) ou orange (agence), une personne dans les deux est dessinée une fois (anneau de l'agence). États : erreur annoncée (la dernière liste reste à l'écran), « personne d'autre dans cette zone » annoncé une fois par activation. **Jamais copiée sur l'appareil** pour le hors ligne : ce sont les positions d'autrui à l'instant présent.
  - **Vérifié :** tests unitaires domaine/service/contrôleur Link ; 28 tests d'intégration PostGIS (dont `LinkKernelContextPersistenceIntegrationTest`, 2) ; barrière Liquibase `LiquibaseMasterChangelogIntegrationTest` (3) ; navigateur (puces absentes sans contexte, présentes avec, anneaux, bascule, état vide) avec un faux Core. **Non vérifié :** contre le Core en ligne avec un vrai jeton portant organisation et agence.
- **Correctif de D-254 (écart 3) :** la position GPS **est** désormais mise en file dans Go (trace ≤ 120 points, ≥ 15 s d'écart, ≤ 24 h, envoyée avec l'identifiant d'opération au retour du réseau ; l'applicateur Core la journalise en `GPS_UPDATE`). L'écart 1 (DuckDB-WASM non adopté) et l'écart 2 (chiffrement des preuves, décision en attente) restent valables.
- **POINT :** les onglets de la barre latérale ouvrent leur page (le routeur Next change l'ancre par `pushState`, qui ne déclenche jamais `hashchange` ; un événement explicite `tnt-manager-view` relaie le changement).
- **Menus latéraux repliables (Go, POINT, Market ; pas Link, pas Entry) :** bouton replier/déplier (icônes seules avec info-bulle ↔ icônes et libellés), état gardé par appareil (`tnt-sidebar-collapsed`).
- **Link :** publication d'une annonce depuis la carte (lieux choisis dans les suggestions MAAS car le Core exige des coordonnées ; saisies conservées en cas d'erreur, jamais rejouée automatiquement) ; points du profil lus sur le nœud ; la messagerie libre avec un acteur est dite non proposée (le Core ne connaît que les discussions d'une livraison ou d'une annonce).
- Aucune action d'administrateur n'est créée par cette décision.

### D-256 · Chiffrement des preuves hors ligne de Go ; onglets de POINT sans point relais ; delta des permissions · 2026-12-24

**Question 1 — Protection des preuves en file d'envoi.** Contexte montré : « Aujourd'hui les photos et signatures de livraison en attente d'envoi (Go, hors ligne) sont gardées lisibles dans l'appareil, et elles restent même après déconnexion. Une clé gardée à côté des données ne protégerait rien. Comment les protéger ? »
Options présentées :
- « Code d'appareil (Recommandé) » — Le livreur choisit un code (4 à 6 chiffres) à la première mise en file. Les preuves sont chiffrées avec une clé dérivée de ce code, qui n'est jamais stockée : sans le code, les fichiers copiés depuis l'appareil sont illisibles. Le code est redemandé après un redémarrage de l'application, pas à chaque photo. Code oublié : la file n'est plus lisible, la personne est avertie et les preuves sont perdues.
- « Pas de chiffrement, durée courte » — Aucune clé : les preuves restent lisibles mais sont supprimées après la durée choisie (question suivante), avec avertissement avant. Le plus simple, aucun code à retenir, mais quiconque ouvre l'appareil déverrouillé peut les voir.
- « Clé non exportable du navigateur » — Chiffrement automatique, sans code, avec une clé que le navigateur garde sans pouvoir la copier. Protège contre la copie brute des fichiers de l'appareil, mais pas contre quelqu'un qui utilise l'application ouverte, ni contre un script de la page.
- « Clé en mémoire seulement » — Les preuves sont chiffrées avec une clé qui disparaît quand l'application est fermée. La meilleure protection, mais une preuve non envoyée avant la fermeture est perdue : déconseillé pour des preuves de livraison.
**Réponse : « Code d'appareil (Recommandé) ».**

**Question 2 — Durée de conservation.** « Combien de temps une preuve non envoyée peut-elle rester sur l'appareil ? »
Options présentées :
- « 72 heures (Recommandé) » — Assez pour une zone sans réseau pendant un week-end. Une alerte s'affiche à 24 h restantes. Au-delà, la preuve est supprimée et l'opération marquée refusée avec explication (le serveur reste la référence).
- « 24 heures » — Exposition minimale, mais une livraison faite le vendredi soir sans réseau perdrait sa preuve avant lundi.
- « 7 jours » — Même durée que les copies de lecture (D-253), le moins de preuves perdues, mais la plus longue exposition de photos et signatures de clients.
**Réponse : « 72 heures (Recommandé) ».**

**Question 3 — Déconnexion avec des preuves en file.** « À la déconnexion, que fait-on des preuves encore en file d'envoi ? »
Options présentées :
- « Prévenir et les garder pour la même personne (Recommandé) » — Un message dit combien de preuves ne sont pas parties et propose d'attendre le réseau ; si la personne se déconnecte quand même, elles restent (chiffrées si vous choisissez le code) et ne sont visibles qu'après sa reconnexion. Une autre personne sur le même appareil n'y a pas accès.
- « Bloquer la déconnexion tant qu'il en reste » — On ne peut pas quitter la session avec des preuves non envoyées, sauf en les supprimant explicitement. Aucune perte silencieuse, mais gênant sur un téléphone partagé sans réseau.
- « Supprimer avec confirmation » — La déconnexion efface la file après confirmation. Plus de données sur l'appareil, mais des livraisons peuvent rester sans preuve envoyée.
**Réponse : « Prévenir et les garder pour la même personne (Recommandé) ».**

**Conséquences (livrées dans Go, commit `7267b39`) :**
- Coffre `lib/proofVault.ts` : AES-GCM 256, clé dérivée par PBKDF2-SHA-256 (600 000 itérations) d'un code de 4 à 6 chiffres, clé non exportable gardée **en mémoire seulement** ; on n'écrit que le sel et une vérification. Fichiers chiffrés précédés de `TNTV1` ; les fichiers d'avant le coffre restent lisibles et sont chiffrés au premier déverrouillage. Les opérations (statut, code…) restent en clair : elles ne contiennent ni photo ni signature.
- **Limite assumée :** un code de 4 à 6 chiffres arrête la copie brute des fichiers de l'appareil, pas un attaquant qui dispose des fichiers et du temps d'essayer les 10^6 codes (d'où le coût de dérivation élevé).
- Sans code, **aucune preuve n'est gardée** (l'action n'est pas mise en file et la personne en est informée) ; un statut sans preuve ne demande jamais de code. Redémarrage : bandeau « des preuves attendent votre code » ; verrouillé, seules partent les opérations antérieures à la première opération portant des preuves (l'ordre des étapes compte). Code oublié : bouton « Code oublié ? » qui supprime les preuves chiffrées (avertissement du nombre) et le coffre ; les statuts en file partent.
- **72 h :** les fichiers de preuve de plus de 72 h sont supprimés (à l'envoi et au décompte de la file) ; l'**interprétation retenue** de « opération marquée refusée » est de **garder l'étape de statut** (la remise a bien eu lieu) et de signaler la preuve perdue par le message de synchronisation existant (« preuve(s) perdue(s) sur l'appareil ») : supprimer l'étape elle-même ferait perdre une transition de livraison légitime. Alerte quand il reste moins de 24 h.
- **Déconnexion / changement de compte :** fenêtre « N preuve(s) ne sont pas encore parties » (Attendre le réseau / Me déconnecter quand même) ; si la personne part, les preuves restent chiffrées pour elle seule, la clé quitte la mémoire. La file reste par personne (base IndexedDB propre à l'utilisateur).
- **Vérifié :** 407 tests unitaires Go (dont 13 pour le coffre, la file chiffrée, l'expiration et l'envoi verrouillé) ; navigateur (Chromium, faux Core, réseau coupé) : fenêtre de création du code (codes différents refusés), preuve en file **chiffrée dans IndexedDB** (`TNTV1`, `application/octet-stream`, aucun octet d'image lisible), sel et vérification seuls dans le stockage local, redémarrage → bandeau et bouton « Saisir le code », mauvais code refusé, bon code → file envoyée, preuve supprimée. **Non vérifié :** appareil mobile réel ; envoi contre le Core en ligne ; fenêtre de déconnexion dans le navigateur (couverte seulement par typage et par la logique).
- Corrigés au passage (existaient avant) : date non remplacée dans « liste enregistrée … le {date} » ; libellé « action(s) en attente d'envoi » codé en français dans l'interface anglaise.
- **POINT, onglets du menu sans point relais :** sans point rattaché au compte, la zone centrale restait sur « Mes points » et le clic ne changeait que l'adresse. Chaque onglet affiche maintenant sa page avec l'explication (« cette section a besoin d'un point relais ») et les boutons Candidater / Mes points (commit `e4f71d2`).
- **Permissions et rôles :** `generer-delta.py` compare le catalogue généré du Core à l'état saisi (`saisie.json`) et n'écrit que `delta-permissions.js` / `delta-roles.js` pour les nouveautés ; les rôles déjà déclarés dont la liste change sont listés dans le rapport (un script ne modifie pas un rôle existant) ; il exige un libellé (`descriptions-nouvelles.json`) pour chaque nouvelle permission et `--valider` enregistre l'état après la saisie. Delta du 2026-12-24 : **vide**.
- Les adresses de retour de Link sont déclarées côté Kernel (information du mainteneur, non vérifiée par le Core).
- Aucune action d'administrateur n'est créée par cette décision.

### D-257 · Étude `tnt_user` (la personne TiiBnTick) et clé canonique `sub` / `actor` · 2026-12-24

**Nature :** étude, **aucun code modifié**. Document : `docs/architecture/chantiers/tnt-user-architecture-cible.md`.

**Constats vérifiés** (détail et sources dans le document, section 2) :
- La clé de personne dans les données est le `sub` du jeton Kernel (colonne `actor_id` des profils, langue, droits d'administrateur).
- Le contexte de sécurité lit pourtant le claim `actor` (`TntSecurityConfig`) ; sur un jeton réel (2026-10-02, `docs/e2e/c20`) `sub` ≠ `actor`, sans `oid` ni `aid`. Environ 21 sites font `actorId() ?: userId()` et environ 19 lisent `actorId()` seul (livraison, litiges, incidents, Market, Link, facturation, trust).
- Il n'existe aucune table représentant la personne : statut et KYC sont par profil, seule la langue est portée par le compte.

**Questions posées au mainteneur** (sans options à cocher : liste numérotée avec recommandation, dans la réponse et dans la section 14 du document). **Réponse : en attente** pour chacune.

| # | Question | Recommandation affichée |
|---|---|---|
| Q1 | Clé canonique : `sub`, claim `actor` conservé à part (`kernelActorId`) ? | Oui |
| Q2 | Sanction globale à la personne, ou aussi par espace ? | Globale seulement ; le profil garde sa sanction locale |
| Q3 | Panne du registre : laisser passer ou bloquer ; cache 60 s ou Redis ? | Laisser passer, cache 60 s |
| Q4 | Exigences d'éligibilité (statut, KYC identité, KYC rôle) par action | À valider ligne par ligne |
| Q5 | Nom : `tnt_user` (schéma `tnt_actor`) ou `tnt_account` ? | `tnt_user` |
| Q6 | La bienvenue reste liée au profil ? | Oui |
| Q7 | Une personne sanctionnée peut-elle contester (endpoint toujours ouvert) ? | Oui |
| Q8 | `FLAGGED` (fraude) : au profil ou sanction de personne ? | Sanction de personne (`RESTRICTED`) |
| Q9 | Statut visible hors ligne (copie de lecture) ? | Oui, lecture seule datée |
| Q10 | Un profil `VERIFIED` donne-t-il `identity = VERIFIED` à la migration ? | Non |
| Q11 | CGU dans la table dès la première version ? | Oui si une version de CGU existe, sinon colonnes prévues |
| Q12 | Étape A (`actorId` = `sub`) puis B (renommage), ou B directement ? | A puis B |

**Non vérifié à ce jour :** les claims d'un jeton d'aujourd'hui ; l'existence de lignes déjà écrites avec l'id du claim `actor` (lot L0, lecture seule).
**Rien n'est tranché** : aucune règle ne change tant qu'une réponse n'a pas été enregistrée dans une entrée D-NNN suivante.

### D-258 · Vérification réelle du jeton Kernel (lot L0, partie jeton) · 2026-12-24

**Méthode :** connexion avec le compte de test fourni par le mainteneur, par le BFF du frontend Go (`/api/auth/discover-contexts` → `select-context` → `mfa-confirm`), script hors dépôt, identifiants uniquement en variables d'environnement. Seuls des noms de claims et des booléens ont été affichés.

**Résultats (Kernel de dev, 2026-12-24) :**
- Claims du jeton : `actor, sub, aud, permissions, iss, mfa, adm, exp, iat, jti, tid`. **`sub` ≠ `actor`** (confirme A1). **Pas de `oid` ni `aid`** (non levé pour D-255 : le compte n'a aucun contexte d'organisation). Pas de `roles` ; `permissions` **présent** (différence avec octobre).
- Liste de contextes du Kernel : `userId` = `sub` et `actorId` = claim `actor`, jamais égaux, pour les trois contextes (un `PLATFORM`, deux `SHARED_SPACE`).
- `/freelancers/me` et `/clients/me` : 200, le corps contient le `sub` et le claim `actor` ; le `sub` est la valeur de `actorId` du profil, le claim `actor` celle de `identity.actorId` (déduction du code). **Les profils sont enregistrés avec le `sub`** ; `TntUserIdentity.actorId()` lit pourtant le claim `actor`.
- Le Kernel répond 401 à `/api/users/me` et `/api/actors/me` appelés directement avec ce jeton depuis l'extérieur.

**Conséquences :** A1 et A6 confirmés ; Q1 (clé `sub`, claim `actor` à part) est appuyée par les faits. À faire encore : audit SQL (A3), test d'un compte en contexte d'organisation (D1), test Link avec `sub` ≠ `actor` (A4).

### D-259 · Lot L1 : remplacer directement `actorId()` par `userId()` (Q12) · 2026-12-24

**Question Q12 (D-257)** : étape A (`actorId` = `sub`) puis B (renommage), ou B directement ? Recommandation affichée alors : A puis B.
**Réponse du mainteneur (texte libre, voir section 1) : B directement** — remplacer les usages par `userId()` quand le travail commencera. Le mainteneur a demandé l'avis de l'assistant.

**Avis rendu (pas encore appliqué, aucun code modifié) :** d'accord, avec la méthode suivante.
- Supprimer l'accesseur `actorId()` de `TntUserIdentity` et de `TntSecurityContext` (et ce qui n'a plus de sens : `isFullyLinked`, `hasActorProfile`, `requireActorId`, le drapeau `freelancer`), ajouter `kernelActorId()`. Le compilateur désigne alors chaque site, tests compris (34 constructions de `TntUserIdentity` dans les tests, 91 fichiers de test touchant l'identité) : aucun oubli possible, ce que ni un `grep` ni l'étape A ne garantissent.
- Un commit par module, pour relire et annuler module par module. Les ternaires `actorId() != null ? actorId() : userId()` deviennent `userId()`.
- Ne sont **pas** concernés : `profile.actorId()` (déjà le `sub`) et `ActorIdentitySummary.actorId` (id de l'acteur Kernel).
- **Point à traiter en même temps :** la résolution du nom ou du téléphone d'*une autre personne* appelle `GET /api/actors/{id}` du Kernel avec le `actor_id` du profil, c'est-à-dire le `sub`, alors que cette route attend l'id d'acteur du Kernel (`ActorIdentityController` de Link, `KernelActorAdapter.findById`). Défaut déjà présent aujourd'hui (non vérifié en réel). La correction demande de **mémoriser la correspondance** `sub → id d'acteur Kernel` : colonne `kernel_actor_id` dans `tnt_user` (renseignée depuis le claim `actor` à la première requête). Elle ajoute une dépendance entre L1 et L2.

### D-260 · `kernel_actor_id` dans `tnt_user` dès la première version · 2026-12-24

**Question posée (D-259, texte libre, sans options à cocher)** : la colonne `kernel_actor_id` (correspondance `sub` → id d'acteur Kernel, nécessaire pour lire l'identité d'une autre personne au Kernel) entre-t-elle dans `tnt_user` dès le départ ? Recommandation donnée : oui, au risque d'un lien entre L1 et L2.
**Réponse : « Oui, ajoute kernel_actor_id dans tnt_user dès le départ. Pas de modification pour le moment. »**

**Effets sur l'étude** (`tnt-user-architecture-cible.md`, mise à jour) :
- Colonne `kernel_actor_id UUID` (unique quand non nulle) ; remplie par `touch()` depuis le claim `actor` ; jamais écrasée par une valeur nulle ; changement de valeur journalisé.
- Identité d'une autre personne résolue par cette colonne ; **identité dégradée** (identifiant seul) tant qu'elle est inconnue ; métrique `tnt.user.kernel_actor.missing`.
- Ordre des lots : **L2a (table avec `kernel_actor_id`) avant L1** (suppression de `actorId()`), car L1 corrige aussi la résolution d'identité d'un tiers.
- Nouvelles questions ouvertes : **Q13** (le Kernel offre-t-il une lecture de l'id d'acteur par id de compte ?) ; Q12 et Q14 répondues.

**Aucun code n'est modifié** (consigne du mainteneur).

### D-261 · Réponses Q1, Q5, Q10, Q11 de l'étude `tnt_user` · 2026-12-24

Questions posées en texte libre dans D-257 (liste numérotée avec recommandation). Réponse du mainteneur : « Q1 et Q5 oui, Q10 non, Q11 oui. »

| # | Question (D-257) | Recommandation affichée | **Réponse** |
|---|---|---|---|
| Q1 | Clé canonique : `sub`, claim `actor` conservé à part (`kernelActorId`) ? | Oui | **Oui** |
| Q5 | Nom : `tnt_user` (schéma `tnt_actor`) ou `tnt_account` ? | `tnt_user` | **Oui** (`tnt_user`) |
| Q10 | Un profil `VERIFIED` donne-t-il `identity = VERIFIED` à la migration ? | Non | **Non** : toute personne démarre à `PENDING` et passe une fois la vérification d'identité |
| Q11 | CGU dans la table dès la première version ? | Oui si une version de CGU existe, sinon colonnes prévues | **Oui** (colonnes utilisées ; la valeur de version de CGU à enregistrer reste à fixer avec le texte légal en vigueur) |

**Restent à décider :** Q2, Q3 (+ portée du cache), Q4 (exigences d'éligibilité), Q6, Q7, Q8, Q9. **Q13** est une question à l'équipe du Kernel, pas au mainteneur. Les questions sont posées avec options détaillées dans la même session ; chaque question, ses options et la réponse seront consignées dans les entrées suivantes.

### D-262 · Décisions de l'étude `tnt_user` : sanction, panne, support, fraude, exigences, bienvenue, hors ligne, missions en cours · 2026-12-24

Questions posées par `AskUserQuestion` (options exactement comme affichées, fautes de frappe d'origine comprises : « oprer », « datee », « a partir »). Contexte : étude `docs/architecture/chantiers/tnt-user-architecture-cible.md`.

**Q2** — Une sanction (restriction, suspension, bannissement) décidée par l'administration doit-elle s'appliquer à toute la personne, ou seulement dans l'espace (tenant) où elle a été décidée ?
- « Globale à la personne (Recommandé) » — Une seule sanction dans tnt_user, valable dans tous les espaces et pour tous les profils (client, livreur, relais). Le profil garde en plus sa propre sanction locale (ex. un livreur suspendu reste client si la personne n'est pas sanctionnée). Avantage : on ne contourne pas un bannissement en changeant d'espace ou de profil ; une seule ligne à lire. Inconvénient : une sanction décidée pour un incident de livraison touche aussi ses commandes de client, sauf si l'administrateur choisit plutôt la sanction du profil.
- « Par espace (tenant) » — La sanction est enregistrée avec l'espace où elle est décidée et ne vaut que là. Plus fin si plusieurs espaces ont des règles différentes. Mais la personne bannie d'un espace peut continuer dans un autre (aujourd'hui le Core évolue vers un tenant unique : la distinction perdrait son sens), et la lecture exige (user_id, tenant_id) à chaque requête.
- « Globale + portée choisie » — Par défaut la sanction est globale, mais l'administrateur peut la limiter à un espace ou à un seul profil au moment de la décision (champ 'portée'). Le plus souple, mais il ajoute un cas à gérer partout (règle d'éligibilité, écrans d'admin, messages à l'utilisateur) et une décision de plus à chaque sanction.
**Réponse : « Globale à la personne (Recommandé) »**

**Q3** — Si le registre tnt_user est illisible (base ou cache en panne), que fait le Core d'une requête d'une personne sanctionnée ou non ?
- « Laisser passer (Recommandé) » — On sert la requête avec le dernier statut connu en cache, sinon sans contrôle, et on journalise + compte l'incident (métrique). Priorité à la disponibilité : une panne du registre ne bloque pas toute la plateforme. Risque : une personne bannie peut agir pendant la panne. Contraste voulu avec le registre des administrateurs, qui bloque, car il protège des droits d'administration.
- « Bloquer tout » — Tant que le statut ne peut pas être lu, toute requête authentifiée est refusée (503). Sécurité maximale : aucune action d'un compte sanctionné. Mais une panne de base (ou un redémarrage) rend la plateforme inutilisable pour tout le monde, livreurs en mission compris.
- « Lecture oui, écriture non » — Pendant la panne : on laisse passer les lectures (GET : carte, listes, notifications) et on refuse les actions qui modifient (publier, accepter une mission, payer, retirer). Compromis : la plateforme reste consultable et aucun acte important n'est fait par quelqu'un dont le statut est inconnu. Inconvénient : un livreur en route ne peut plus mettre à jour le statut de sa livraison pendant la panne.
**Réponse : « Laisser passer (Recommandé) »**

**Q7** — Une personne sanctionnée doit pouvoir comprendre pourquoi et réagir. Quel dispositif de contestation mettre en place ?
- « Message au support (Recommandé) » — Les écrans affichent le motif et un bouton 'Contacter le support' qui reste actif même suspendu/banni (endpoint exempté du blocage). Le message arrive dans la boîte de l'administration (support). Simple, rapide à livrer, aucune file nouvelle à développer ; le suivi de la réponse passe par le canal de support existant.
- « Contestation avec suivi » — Un formulaire de contestation crée une demande (statut : reçue, en examen, acceptée, refusée) que la personne suit dans l'application, avec un délai et un historique ; l'administrateur traite une file dédiée et sa décision lève ou confirme la sanction. Plus transparent et traçable (utile juridiquement), mais ajoute un agrégat, des écrans d'administration, des notifications et un délai de traitement à surveiller.
- « Hors application » — On affiche seulement le motif et une adresse e-mail / un numéro de contact. Aucune contestation dans le produit. Le moins de travail, mais aucune trace dans la plateforme, pas de lien avec le statut de la personne, et expérience pauvre pour quelqu'un dont le compte est bloqué.
**Réponse : « Message au support (Recommandé) »**

**Q8** — Aujourd'hui l'état FLAGGED (fraude suspectée) existe seulement sur le profil et bloque son activité jusqu'à examen. Une fraude vise une personne, pas un rôle. Où le placer ?
- « Sanction de personne (Recommandé) » — Un signalement de fraude devient une sanction de personne RESTRICTED (lecture seule) avec le motif 'fraude suspectée', levée par un administrateur après enquête (comme aujourd'hui pour FLAGGED → VERIFIED). La personne ne peut pas continuer à frauder avec un autre profil. Le statut FLAGGED du profil est conservé en lecture pour l'existant mais n'est plus la source de vérité.
- « Reste sur le profil » — On ne change rien : FLAGGED reste un état du profil concerné. Aucune migration ni nouveau code. Mais une personne signalée sur son profil livreur garde son profil client pleinement actif et peut recommencer ailleurs ; l'enquête ne protège que le rôle visé.
- « Nouvel état 'en examen' » — On ajoute à tnt_user un statut distinct UNDER_REVIEW (en plus de RESTRICTED/SUSPENDED/BANNED) pour dire 'enquête en cours' sans sanction décidée ; il restreint comme RESTRICTED mais s'affiche autrement et se clôt par une décision (ACTIVE ou sanction). Plus précis pour la communication à la personne et l'audit, au prix d'un statut de plus à gérer partout.
**Réponse : « Sanction de personne (Recommandé) »**

**Q4a** — Pour agir comme livreur (répondre à une annonce, prendre une mission, mettre à jour une livraison), que doit-on exiger à la personne ? (Rappel : 'identité vérifiée' = pièce d'identité validée une fois pour la personne ; 'agrément du rôle' = KYC du profil livreur/freelancer, véhicule, etc.)
- « Actif + identité + agrément (Recommandé) » — Compte non sanctionné (ACTIVE), identité vérifiée (VERIFIED) ET agrément du rôle vérifié. C'est le plus sûr pour des colis de clients (on sait qui livre). Conséquence : tant que la personne n'a pas passé la vérification d'identité (Q10 : tout le monde part à PENDING), les livreurs existants ne peuvent plus prendre de mission — il faut prévoir une période de grâce (mode OBSERVE d'abord, puis exigence appliquée à une date annoncée).
- « Actif + agrément seulement » — On exige le statut ACTIVE et l'agrément du rôle (comme aujourd'hui avec le KYC du profil), mais pas encore l'identité de la personne. Aucune coupure pour les livreurs existants, l'identité est collectée en parallèle et pourra être exigée plus tard sans changer le modèle. Inconvénient : le KYC par profil continue à être redemandé par rôle tant que l'identité n'est pas exigée.
- « Actif seulement » — On bloque uniquement les personnes sanctionnées ; ni identité ni agrément ne sont exigés par cette règle (l'agrément reste contrôlé là où il l'est déjà dans les services). Le plus permissif et le plus rapide à déployer, mais la vérification d'identité n'a alors aucun effet concret sur ce que le livreur peut faire.
**Réponse : « Actif + identité + agrément (Recommandé) » — **précisée ensuite par la réponse libre à Q15 (D-263) : l'exigence d'identité est un interrupteur d'administration désactivé par défaut****

**Q4b** — Pour agir comme client (publier une annonce, commander, payer), que doit-on exiger ?
- « Actif seulement (Recommandé) » — Seul un compte non sanctionné (ACTIVE) peut publier ou commander ; RESTRICTED garde la lecture. L'identité n'est pas exigée pour demander une livraison, ce qui garde l'inscription fluide (le frein à l'entrée est le principal risque pour un marché à deux faces). Le livreur, lui, est vérifié (Q4a).
- « Identité au-delà d'un seuil » — ACTIVE suffit pour les petits envois ; au-delà d'un seuil (valeur déclarée du colis ou montant, à fixer en paramètre d'administration) l'identité vérifiée est exigée. Protège les livreurs et la plateforme sur les envois sensibles sans freiner les usages courants. Coût : un seuil à définir, à expliquer à l'écran et à faire évoluer par l'administrateur.
- « Identité toujours » — Aucune annonce ni commande sans identité vérifiée. Le plus strict (traçabilité complète des deux côtés), mais l'inscription devient un parcours en deux temps avec attente de validation par un agent KYC avant la première demande : risque de perdre des clients avant leur premier envoi.
**Réponse : « Actif seulement (Recommandé) »**

**Q4c** — Pour les actions les plus sensibles (retirer de l'argent du portefeuille, oprer un point relais : recevoir, remettre un colis, gérer son équipe, gérer une organisation), que doit-on exiger ? (faute de frappe « oprer » d'origine conservée)
- « Identité pour argent et relais (Recommandé) » — Statut ACTIVE + identité vérifiée + agrément du rôle pour les retraits d'argent et pour tout ce qui engage un point relais ou une organisation (le relais garde des colis de tiers, l'argent est le premier vecteur de fraude). Le reste de l'application ne demande pas l'identité (selon Q4a/Q4b). Le choix qui sert le mieux la confiance là où le risque est réel.
- « Identité pour l'argent seulement » — L'identité vérifiée n'est exigée que pour les retraits du portefeuille ; l'opération d'un relais ou d'une organisation reste soumise au seul statut ACTIVE + agrément du rôle (l'agrément relais passe déjà par un processus d'approbation). Moins de friction pour les relais, mais moins de garantie sur qui tient les colis.
- « Jamais exigée pour l'instant » — Ni l'argent ni le relais n'exigent l'identité de la personne dans cette règle : seulement ACTIVE + agrément du rôle là où il existe. On pourra durcir plus tard sans changer le modèle (la table des exigences est de la configuration). Le plus rapide à livrer, mais la vérification d'identité reste purement informative.
**Réponse : « Identité pour argent et relais (Recommandé) »**

**Q3b** — Combien de temps faut-il pour qu'une sanction décidée par un administrateur prenne effet sur toutes les instances du Core ?
- « Jusqu'à 60 s, cache local (Recommandé) » — Chaque instance garde le statut en mémoire 60 secondes ; l'instance qui enregistre la sanction l'invalide tout de suite, les autres au plus tard 60 s après. Aucune infrastructure supplémentaire, performant. Acceptable pour des sanctions administratives (pas de gestion d'urgence à la seconde).
- « Immédiat via Redis » — Le statut est dans un cache Redis partagé avec invalidation par message : une sanction prend effet partout en moins d'une seconde. Utile si un bannissement doit couper une action en cours (fraude active). Coût : une dépendance de plus sur le chemin de chaque requête (un Redis lent ralentit tout), et un cas de panne à gérer (voir Q3).
- « Sans cache » — Lecture en base à chaque requête : effet immédiat, aucun cache à invalider, le plus simple à raisonner. Mais une requête SQL de plus pour chaque appel de l'API (charge et latence), ce que le cache évite.
**Réponse : « Jusqu'à 60 s, cache local (Recommandé) »**

**Q6** — Aujourd'hui le message de bienvenue (notification + e-mail) part à la création d'un profil et diffère selon le rôle (client / livreur / relais). Avec tnt_user, on connaît aussi la toute première venue de la personne. Que fait-on ?
- « Reste liée au profil (Recommandé) » — On ne change rien : un message par profil créé, adapté au rôle (ce qu'attend un client n'est pas ce qu'attend un livreur). tnt_user publie bien l'événement user.registered pour l'administration et les statistiques, mais il n'envoie pas de message. Une personne qui crée plus tard un second profil reçoit le message de ce second rôle, ce qui est voulu.
- « Une seule fois par personne » — La bienvenue est envoyée à la première venue (création de la ligne tnt_user), générique, une seule fois pour toute la vie du compte. Moins de messages, jamais de doublon. Mais le message ne peut plus parler du rôle choisi, et une personne qui ne crée aucun profil (elle consulte seulement) en reçoit un quand même.
- « Deux messages distincts » — Un message générique de bienvenue à la première venue (une fois), plus le message spécifique à chaque nouveau profil. Complet, mais une personne qui s'inscrit comme livreur reçoit deux messages presque simultanément : à éviter sauf si le premier est très court.
**Réponse : « Deux messages distincts » (choix différent de la recommandation ; l'étude prévoit un message générique très court et distinct du message de profil)**

**Q9** — Go et POINT gardent des copies de lecture hors ligne. Faut-il y inclure le statut du compte (sanctionné ou non, identité vérifiée) pour l'afficher sans réseau ?
- « Oui, lecture seule datee (Recommandé) » — Le dernier statut connu est gardé avec sa date et affiché hors ligne ('statut du compte au 24/12 à 14 h'), uniquement pour informer ; il ne donne jamais de droit : toute action est revalidée par le serveur au retour du réseau (une sanction ou une exigence d'identité qui est apparue entre-temps refuse l'action avec son explication). Évite que la personne ignore pourquoi elle est bloquée quand elle revient en ligne.
- « Non » — Le statut du compte n'est pas copié sur l'appareil ; hors ligne rien n'est affiché à ce sujet, et au retour du réseau le serveur applique la règle. Moins de données personnelles gardées sur le téléphone, moins de code, mais l'explication n'arrive qu'après le refus.
- « Oui, et il bloque hors ligne » — Le statut est copié et l'application refuse dès l'appareil les actions d'une personne sanctionnée, même sans réseau. Plus strict, mais une copie locale peut être périmée (sanction levée entre-temps : la personne reste bloquée à tort) et un appareil modifié peut contourner le blocage ; le serveur reste de toute façon la vérité.
**Réponse : « Oui, lecture seule datee (Recommandé) »**

**Q15** — Q4a exige l'identité vérifiée pour agir comme livreur, et Q10 fait partir tout le monde à PENDING. Comment éviter de couper les livreurs déjà actifs le jour où l'exigence est appliquée ?
- « Observation puis date annoncée (Recommandé) » — Phase 1 : mode OBSERVE (rien n'est bloqué, on compte combien de livreurs seraient refusés) pendant que la vérification d'identité est ouverte ; les livreurs voient un bandeau 'vérifiez votre identité avant le JJ/MM'. Phase 2 : à la date annoncée (délai à fixer, par exemple 30 jours) l'exigence est appliquée. Aucune coupure surprise, mesure réelle de l'impact avant d'appliquer.
- « Application immédiate » — L'exigence s'applique dès l'activation du blocage ; les livreurs sans identité vérifiée sont arrêtés jusqu'à validation. Le plus net, mais coupe d'un coup tous les livreurs existants et sature la file de vérification de l'équipe KYC le premier jour.
- « Exiger seulement les nouveaux livreurs » — Les livreurs déjà inscrits avant la date de mise en service gardent leur droit sans identité vérifiée (marqués 'antérieur') ; seuls les nouveaux inscrits doivent l'avoir. Aucune coupure, mais deux catégories de livreurs durablement, dont une jamais vérifiée : règle plus difficile à expliquer et à auditer.
**Réponse : **réponse libre (« Autre »)**, voir section 1 de ce fichier (ligne du 2026-12-24 « Analyses bien ceci… ») et D-263**

**Q16** — Quand une personne est suspendue ou bannie alors qu'elle a des missions de livraison en cours (colis déjà récupéré, en transit), que doit-il se passer pour ces missions ?
- « Terminer les missions en cours (Recommandé) » — La sanction interdit toute nouvelle mission ou annonce, mais la personne peut terminer (et seulement terminer) les livraisons déjà commencées, pour ne pas laisser un colis de client coincé ou perdu. Exception : un bannissement pour fraude peut être marqué 'immédiat' par l'administrateur, et l'administration déclenche alors la réaffectation manuelle. Le colis du client reste protégé.
- « Blocage immédiat et réaffectation » — Dès la sanction toutes les missions de la personne sont arrêtées et signalées à l'administration pour réaffectation. Coupe net toute activité d'un compte suspect, mais un colis peut rester chez un livreur qui ne peut plus agir, et le client attend ; nécessite un processus de récupération du colis.
- « L'administrateur choisit » — Le formulaire de sanction demande, pour chaque sanction, si les missions en cours sont terminées ou stoppées (case à cocher, avec un choix par défaut 'terminer'). Le plus flexible : adapté à chaque cas, mais une décision de plus à prendre (et à documenter) pour chaque sanction.
**Réponse : « Terminer les missions en cours (Recommandé) »**

### D-263 · L'identité des livreurs devient un interrupteur d'administration (réponse libre à Q15 + Q17 à Q19) · 2026-12-24

**Réponse libre à Q15** (texte intégral en section 1) : l'obligation de validation d'identité pour livrer doit être **activée par l'administrateur depuis la plateforme d'administration, pour tous les profils livreurs d'un coup (pas par livreur)**, et **ne doit pas être obligatoire par défaut**, dès la première connexion avec un profil livreur. Elle **remplace** la proposition « observation puis date annoncée » et **précise Q4a** (l'identité devient conditionnelle à l'interrupteur).

Questions de suivi posées à la suite :

**Q17** — Vous voulez que l'identité obligatoire des livreurs soit un interrupteur d'administration, désactivé par défaut, pour tous les profils livreurs d'un coup. Les deux autres exigences que vous aviez choisies en Q4c (retraits d'argent, opération d'un point relais / d'une organisation) suivent-elles le même modèle ?
- « 3 interrupteurs, défauts différents (Recommandé) » — Trois réglages indépendants dans les options de la plateforme : 'identité obligatoire pour livrer' (défaut : DÉSACTIVÉ, comme vous le demandez), 'identité obligatoire pour retirer de l'argent' et 'identité obligatoire pour opérer un relais ou une organisation' (défaut : ACTIVÉ, conformément à votre choix Q4c, car l'argent et les colis de tiers sont les risques réels). L'administrateur peut relcher ou durcir chacun séparément, sans déploiement. (« relcher » : faute d'origine)
- « 3 interrupteurs, tous désactivés » — Même principe, mais les trois partent désactivés : la plateforme démarre sans aucune exigence d'identité et l'administrateur active chacune quand il le décide. Cohérent avec 'pas obligatoire par défaut', et aucune coupure au démarrage. Risque : les retraits d'argent et les relais fonctionnent sans identité vérifiée tant que personne n'a pensé à activer l'interrupteur.
- « Livreur seul, le reste fixe » — Seule l'exigence 'livrer' est un interrupteur (défaut désactivé). Retraits d'argent et opération de relais/organisation exigent toujours l'identité, sans réglage possible. Le plus simple à construire et le plus strict là où le risque est élevé, mais pas de souplesse si l'exigence doit être suspendue (par exemple pendant une période de rattrapage de la vérification).
**Réponse : « 3 interrupteurs, défauts différents (Recommandé) »**

**Q18** — Quand l'administrateur active l'interrupteur 'identité obligatoire pour livrer', comment la mesure prend-elle effet pour les livreurs qui n'ont pas encore leur identité vérifiée ?
- « Immédiat ou date d'effet, au choix (Recommandé) » — À l'activation, l'administrateur voit combien de livreurs seraient concernés (aperçu), puis choisit : 'immédiatement' ou 'a partir du JJ/MM' (préavis). Avec une date, les livreurs concernés reçoivent une notification et un bandeau dans l'application ('vérifiez votre identité avant le JJ/MM') ; avant la date rien n'est bloqué, ensuite ils ne peuvent plus prendre de nouvelle mission (les missions en cours se terminent, Q16). Souple : utilisable pour un démarrage progressif comme pour une urgence.
- « Toujours immédiat » — Activer l'interrupteur applique la règle tout de suite : les livreurs sans identité vérifiée ne prennent plus de nouvelle mission. Le plus simple, mais l'administrateur doit prévenir par ses propres moyens avant d'activer, sinon des livreurs sont bloqués par surprise.
- « Toujours avec date d'effet » — L'activation exige une date d'effet (minimum de quelques jours imposé, par exemple 7) ; pas d'application immédiate possible. Protège les livreurs de toute surprise, mais interdit de réagir vite en cas de fraude ou de contrôle réglementaire.
**Réponse : « Immédiat ou date d'effet, au choix (Recommandé) »**

**Q19** — Tant que l'interrupteur est désactivé, un livreur peut-il quand même faire vérifier son identité volontairement, et cela se voit-il ?
- « Oui, avec badge visible (Recommandé) » — La vérification d'identité est ouverte à tous les livreurs dès maintenant (sans obligation). Une fois validée, un badge 'Identité vérifiée' apparaît sur le profil du livreur, visible des clients (confiance, et argument pour être choisi). Cela construit le stock de personnes vérifiées avant une éventuelle activation obligatoire et l'adoucit. La file de revue KYC fonctionne dès le départ.
- « Oui, sans badge » — Ouverte à tous, mais l'information reste interne (administration et personne concernée) : le client ne voit rien. Moins d'incitation à se faire vérifier, mais aucune différence de traitement visible entre livreurs tant que l'obligation n'existe pas.
- « Non, seulement si activé » — Le parcours de vérification n'est visible que lorsque l'interrupteur est activé (ou la date d'effet annoncée). Rien à développer ou à surveiller avant ; mais le jour de l'activation tout le monde arrive en même temps dans la file de revue.
**Réponse : « Oui, avec badge visible (Recommandé) »**

**Effets (étude mise à jour, sections 8 et 8.1) :** trois colonnes d'interrupteur dans `administration.tnt_platform_options` (`require_identity_for_delivery` **FALSE**, `require_identity_for_withdrawal` **TRUE**, `require_identity_for_relay_ops` **TRUE**) et une date d'effet pour « livrer » ; aperçu du nombre de livreurs concernés ; journal immuable de chaque changement ; badge « Identité vérifiée » visible des clients ; vérification ouverte à tous les livreurs dès le départ. **Interprétation à signaler :** le défaut « activé » pour l'argent et les relais découle de votre choix Q4c ; la formule « pas obligatoire par défaut » du message libre vise explicitement « pour pouvoir livrer ».

### D-264 · Chantier notifications : vérification, endpoints Kernel sans organisation ni espace, notifications automatiques et workflows métier · 2026-12-24

**Directive (texte intégral en section 1)** : vérifier le bon fonctionnement des notifications et tout le câblage ; déterminer, avec la confirmation de Savio, quels endpoints de notification du Kernel ne demandent ni organisation ni espace spécifique et les utiliser là où c'est nécessaire ; rendre pleinement fonctionnel l'envoi via les canaux retenus, y compris les notifications automatiques ; **tous les workflows métier qui nécessitent une notification doivent réellement l'envoyer**.
**Rattaché à :** D-202 et à `docs/architecture/chantiers/canaux-notification-kernel.md`. L'inventaire et le plan seront consignés dans l'entrée suivante.

### D-265 · Système d'envoi automatique de notifications ajouté au travail à faire ; avis sur le nom `tnt_user` · 2026-12-24

- **Directive (texte intégral en section 1)** : mettre en place un système d'envoi automatique de notifications « très bon et puissant » ; l'ajouter au travail à faire ; **pas de modification pour le moment**. Plan : `docs/architecture/chantiers/notifications-automatiques-plan.md` (vérification, inventaire des workflows, endpoints sans organisation ni espace, système d'envoi : règles d'événements, outbox, reprises, gabarits, sobriété, repli, suivi, observabilité). Dépend de D-264.
- **Question du mainteneur sur le nom `tnt_user`** (Q5 déjà répondue « oui » en D-261) : l'assistant donne son avis ; le nom reste `tnt_user` sauf nouvelle décision (voir la réponse donnée dans la conversation).

### D-266 · Lot LA-1 « envoi d'un code de dépôt/retrait d'un acteur à l'autre par le chat » ajouté aux lots en attente · 2026-12-24

- **Directives (texte intégral en section 1)** : laisser de côté le problème des notifications (bloqué côté Kernel) ; permettre à celui qui détient un code de dépôt ou de retrait de l'envoyer à l'autre personne qui doit le vérifier, depuis la plateforme, via le chat et les codes ; concerne Go et POINT ; **ajouter ce travail aux lots en attente** (pas de réalisation immédiate).
- **Suite donnée** : création de `docs/architecture/chantiers/lots-en-attente.md` (LA-1 ce lot, LA-2 notifications, LA-3 `tnt_user`, restes connus). État du code relevé en lecture seule, consigné dans LA-1. Les questions de conception seront posées au démarrage du lot.

### D-267 · Codes de retrait et de dépôt : pas d'assouplissement des règles ; concept expliqué avant conception · 2026-12-24

- **Directive (texte intégral en section 1)** : ne pas assouplir les règles de lecture des codes ; revenir en profondeur sur ce que sont concrètement les codes de retrait et de dépôt et ce qu'ils font.
- **Suite** : LA-1 corrigé (aucun assouplissement) ; explication fondée sur le code lu (`DeliveryOtpService`, `HandoverCodeService`, `DeliveryStatusApplicationService.pickUp/deliverDirect`, `RelayDepositService.markAsRetrieved`, `HandoverDialog` de POINT, `HandoverCodesCard` de Go), donnée dans la conversation. La conception de LA-1 reste en attente de la réponse du mainteneur sur le sens de « dépôt ».

### D-268 · Décision à prendre : code de dépôt et code de retrait au point relais · 2026-12-24

- **Directive (texte intégral en section 1)** : il faudra décider de la création d'un code de dépôt et d'un code de retrait au relais. Réponse à la question posée en D-267 (sens de « dépôt » et « retrait »).
- **Suite** : lot LA-1bis ajouté à `lots-en-attente.md`, à trancher avant LA-1. Aucune option posée pour l'instant ; elles seront présentées au démarrage, avec recommandations, et consignées ici.

### D-269 · Codes du point relais : dépôt, retrait/sortie, limite d'essais (série 1 de 5) · 2026-12-24

Questions posées par `AskUserQuestion` (options exactement comme affichées).

**Dépôt relais** — Aujourd'hui le livreur déclare lui-même avoir déposé le colis au point relais, sans aucun code, et quand le relais est la destination ce dépôt déclenche son paiement. Faut-il créer un code de dépôt ?
- « Code détenu par le guichet (Recommandé) » — Pour un colis attendu, le guichet voit dans POINT un code de dépôt à 6 chiffres lié à ce colis ; le livreur le saisit dans Go pour valider son dépôt. Le guichet ne le donne qu'après avoir vérifié le colis. Le paiement du livreur ne part donc plus sur sa seule déclaration : le relais a confirmé. Le livreur ne lit aucun code (vos règles de lecture restent intactes). Coût : un code de plus (même mécanisme que les deux actuels), un écran dans POINT, un champ dans Go ; si le guichet est absent, le dépôt attend.
- « Confirmation du guichet sans code » — Le guichet clique « Colis reçu » dans POINT ; le Core enregistre qui a confirmé (compte connecté) et à quelle heure. Rien à saisir ni à transmettre, parcours le plus fluide. Mais aucune preuve partageable de vive voix ou hors ligne, et une confirmation par bouton se fait sans que le livreur soit présent.
- « Code détenu par le livreur » — Le livreur reçoit un code de dépôt qu'il montre au guichet, qui le saisit dans POINT. Le guichet confirme, le livreur n'a rien à saisir. Mais le livreur lit un code dans son application, ce qui change la règle actuelle « le livreur ne lit jamais les codes ».
- « Aucun code (état actuel) » — Le dépôt reste une déclaration du livreur, contrôlée seulement par le relais choisi, son approbation et la place disponible. Aucun développement, mais le paiement dépend d'une déclaration non confirmée par le relais.
**Réponse : « Code détenu par le guichet (Recommandé) »**

**Retrait relais** — Le retrait d'un colis au point relais utilise aujourd'hui le code de livraison du destinataire (le même que pour une livraison directe). Que faire ?
- « Garder le code de livraison (Recommandé) » — Un seul code par destinataire pour toute la vie de la livraison, que le colis soit remis par le livreur ou retiré au relais. Le client le possède déjà (carte « Codes de remise » de Go), rien de nouveau à apprendre ni à notifier. Limite : le même code sert avant et après le dépôt ; il reste sans risque tant qu'il est gardé secret.
- « Code de retrait distinct, créé au dépôt » — Quand le dépôt est confirmé, un nouveau code de retrait est créé et envoyé au client ; le code de livraison est alors invalidé pour ce colis. Plus net : le code n'existe que lorsque le colis est réellement au relais. Coût : un nouveau code à transmettre au client (dépend des notifications, aujourd'hui bloquées côté Kernel) et un second cycle de vie à gérer.
- « Code + pièce d'identité au guichet » — On garde le code de livraison, et le guichet contrôle en plus la pièce d'identité du retirant (enregistrée dans le journal du guichet) pour les colis au-dessus d'un seuil de valeur fixé par l'administrateur. Le plus protecteur pour les colis de valeur, mais plus lent au guichet et un seuil à régler.
**Réponse : réponse libre (« Autre ») : « Peut on faire de telle sorte que le code de livraison soit uniquement pour le récepteur final qui doit récupérer le colis tant dis qu'un système  de code(retrait, dépôt) est mis en place pour les points relais où passe le colis. »**

**Sortie relais** — Quand un autre livreur reprend le colis depuis un point relais (changement de livreur), il n'y a aujourd'hui aucun code. Faut-il en créer un ?
- « Code de sortie détenu par le guichet (Recommandé) » — Symétrique du dépôt : le guichet détient un code de sortie lié au colis, donné au nouveau livreur après contrôle, que ce dernier saisit dans Go pour prendre en charge. Garantit que le colis a bien quitté le relais entre ses mains avant que sa mission et sa rémunération commencent. Cohérent avec la réponse recommandée au dépôt.
- « Confirmation du guichet sans code » — Le guichet clique « Colis remis au livreur X » dans POINT, tracé avec le compte connecté. Plus simple, mais la reprise ne peut pas être prouvée par le livreur lui-même.
- « Aucun code (état actuel) » — Le changement de livreur reste géré par le Core sans preuve de remise physique au guichet.
**Réponse : « Code de sortie détenu par le guichet (Recommandé) »**

**Essais** — Aucune limite n'existe aujourd'hui sur la saisie d'un code : une saisie fausse renvoie une erreur 400 sans compteur. Un code à 6 chiffres compte un million de possibilités. Faut-il limiter les essais ?
- « 5 essais puis blocage temporaire (Recommandé) » — Après 5 saisies fausses sur un même colis, la saisie est bloquée 15 minutes, l'administration est alertée dès 10 échecs cumulés, et chaque échec est journalisé (qui, quand, quel colis, jamais le code saisi). Protège contre la devinette sans gêner une erreur de frappe. Les durées et seuils sont des réglages d'administration.
- « 3 essais puis blocage jusqu'à intervention » — Après 3 échecs le colis est verrouillé et seul un administrateur peut le débloquer. Le plus sûr, mais un livreur honnête qui se trompe de chiffres attend une intervention humaine, et la file de déblocage grossit.
- « Aucune limite (état actuel) » — On ne change rien. Aucun développement, mais un livreur connecté peut tenter des codes sans fin sur un colis qui lui est assigné.
**Réponse : « 5 essais puis blocage temporaire (Recommandé) »**


### D-270 · Envoi d'un code d'un acteur à l'autre par le chat (série 2 de 5) · 2026-12-24

Questions posées par `AskUserQuestion` (options exactement comme affichées).

**Canal** — Par quel moyen un acteur envoie-t-il son code à l'autre, dans la plateforme ?
- « Fil de chat par colis, message « code » (Recommandé) » — Le chat commun reçoit un nouveau contexte « colis » : un fil entre les personnes concernées par ce colis (propriétaire, livreur, destinataire, guichet du relais). Le code est un type de message spécial : affiché masqué, révélé au toucher, copiable, visible des seuls participants, jamais recopié dans un aperçu de notification ni dans les journaux. On réutilise le non-lu, le temps réel et la file hors ligne du chat. Coût : un type de contexte, une règle de participation et un type de message dans le module de chat, plus l'affichage dans Go et POINT.
- « Bouton « Envoyer le code », sans discussion » — Un envoi sécurisé d'un seul message vers la boîte de l'autre personne, sans fil de conversation. Interface plus simple et plus courte à construire, mais ce n'est pas le chat que vous avez demandé et les deux personnes ne peuvent pas échanger autour du colis.
- « Réutiliser le chat de négociation » — On envoie le code dans le fil de négociation de l'annonce, qui existe déjà dans Go. Aucun nouveau contexte, mais il n'existe que pour Go (pas pour POINT ni pour le destinataire), et il mélange un secret avec une négociation de prix.
**Réponse : « Fil de chat par colis, message « code » (Recommandé) »**

**Qui → qui** — Entre quelles personnes l'envoi d'un code doit-il être possible ? (plusieurs choix)
- « Propriétaire → livreur : code de retrait (Recommandé) » — L'expéditeur envoie au livreur le code qu'il saisira pour confirmer la prise en charge du colis.
- « Propriétaire → destinataire : code de livraison (Recommandé) » — Le propriétaire, seul à lire ce code, le transmet au destinataire final (s'il a un compte) pour qu'il puisse le donner à la remise.
- « Destinataire → livreur ou guichet final : code de livraison (Recommandé) » — Le destinataire, devenu détenteur du code, l'envoie au livreur (livraison directe) ou au guichet du relais de destination (retrait).
- « Guichet → livreur : codes de dépôt et de sortie (Recommandé) » — Le guichet du relais envoie au livreur qui dépose, ou au nouveau livreur qui reprend, le code qu'il saisira dans Go (décisions de la série précédente).
**Réponse : les quatre : « Propriétaire → livreur : code de retrait (Recommandé), Propriétaire → destinataire : code de livraison (Recommandé), Destinataire → livreur ou guichet final : code de livraison (Recommandé), Guichet → livreur : codes de dépôt et de sortie (Recommandé) »**

**À distance** — Un code prouve que deux personnes se sont rencontrées. Envoyé par la plateforme, il peut être saisi sans que l'autre soit là (par exemple un livreur qui confirme la prise en charge sans être chez l'expéditeur). Comment gérer ce risque ?
- « Autorisé, avec avertissement et trace (Recommandé) » — Le détenteur décide. Avant l'envoi, un avertissement lui rappelle de n'envoyer le code qu'à la personne présente devant lui. La plateforme enregistre qui a transmis quel code à qui et quand (jamais le code lui-même) et marque l'étape « code transmis par la plateforme » dans l'historique de la livraison, ce qui aide à trancher un litige. Souple, aucune dépendance de position.
- « Seulement si les deux sont à proximité » — L'envoi n'est possible que si les positions des deux personnes sont à moins d'une distance réglable (par exemple 200 m). Preuve de présence réelle. Mais exige la position des deux (consentement, GPS, réseau) : sans position, l'envoi est impossible, y compris pour un expéditeur honnête.
- « Autorisé sans restriction » — On n'ajoute ni avertissement ni marque : le code circule comme un message. Le plus simple, mais l'historique ne distingue plus une remise en main propre d'un code envoyé à distance.
**Réponse : « Autorisé, avec avertissement et trace (Recommandé) »**

**Sans compte** — Un destinataire n'a pas toujours de compte TiiBnTick (l'annonce ne contient que son nom et son téléphone). Comment lui faire parvenir son code de livraison ?
- « Réservé aux comptes ; sinon dicter ou copier (Recommandé) » — L'envoi dans la plateforme ne concerne que les personnes qui ont un compte. Pour les autres, le propriétaire copie le code et le transmet lui-même (appel, message personnel), comme aujourd'hui. Rien à construire de plus ; l'envoi automatique par WhatsApp ou SMS reste dans le lot notifications, bloqué côté Kernel.
- « Lien sécurisé à usage unique par SMS ou WhatsApp » — Le destinataire reçoit un lien qui affiche son code une seule fois, sans compte. Meilleure expérience, mais dépend du Kernel (notifications bloquées), du coût des SMS, et d'une page publique à protéger contre le partage du lien.
- « Compte invité léger » — Le destinataire crée en quelques secondes un accès limité à ce colis (téléphone + code reçu). Plus complet, mais introduit un nouveau type de personne dans la plateforme, à coordonner avec le registre `tnt_user` et le Kernel.
**Réponse : « Réservé aux comptes ; sinon dicter ou copier (Recommandé) »**


### D-271 · Confirmation du retrait, validité des codes, ordre des lots, poussée (série 3 de 5) · 2026-12-24

Questions posées par `AskUserQuestion` (options exactement comme affichées).

**Confirmer** — Votre réponse sur le retrait : le code de livraison est réservé au récepteur final, et les relais où le colis passe ont leur propre système (dépôt, retrait). Je la comprends ainsi. Est-ce exact ?
- « Oui, c'est cela (Recommandé) » — Relais intermédiaire : code de dépôt (le livreur le saisit, détenu par le guichet) puis code de sortie (le livreur suivant le saisit, détenu par le guichet). Relais de destination : code de dépôt à l'arrivée du livreur, puis le destinataire final retire le colis avec SON code de livraison, valable seulement à cet endroit et en livraison directe. Le code de livraison n'est jamais accepté à un relais intermédiaire.
- « Oui, mais le retrait final a aussi un code du relais » — Comme ci-dessus, et en plus le destinataire doit présenter un code de retrait propre au relais de destination, en plus de son code de livraison (deux codes pour retirer). Plus de garanties, mais deux codes à communiquer au destinataire.
- « Non, ce n'est pas cela » — Choisissez « Autre » et décrivez la règle que vous voulez.
**Réponse : « Oui, c'est cela (Recommandé) »**

**Validité** — Combien de temps un code envoyé dans le chat reste-t-il visible et utilisable ?
- « Jusqu'à l'étape accomplie (Recommandé) » — Le message code reste lisible tant que l'étape qu'il débloque n'est pas faite (prise en charge, dépôt, sortie, remise). Dès que l'étape est validée, le code est masqué définitivement dans le fil et il ne reste que la trace « code transmis le … ». Un code inutile ne traîne jamais dans l'historique.
- « 24 heures puis masqué » — Le code s'efface du fil 24 h après l'envoi, même si l'étape n'est pas faite ; le détenteur doit le renvoyer. Limite l'exposition si un téléphone est perdu, mais gêne une livraison qui dure plus d'une journée.
- « Visible tant que le fil existe » — Le code reste affiché dans la conversation. Le plus simple, mais un secret reste lisible après usage, ce qui n'a aucune utilité et augmente l'exposition en cas de fuite.
**Réponse : « Jusqu'à l'étape accomplie (Recommandé) »**

**Ordre** — Quel lot démarre en premier ?
- « Codes du relais puis envoi par le chat (Recommandé) » — LA-1bis (codes de dépôt, sortie, limite d'essais) puis LA-1 (envoi par le chat dans Go et POINT). Toutes les décisions sont prises, rien ne dépend d'une équipe externe, et le paiement du livreur au relais gagne une vérification réelle.
- « Registre des personnes `tnt_user` » — LA-3 : L0, L2a et L1 (l'identifiant canonique unique). Plus lourd (une quarantaine de fichiers touchés) mais il corrige l'ambiguïté sub / actor et prépare les sanctions. Ne dépend pas du Kernel.
- « Notifications, dès que le Kernel est réglé » — LA-2. Bloqué tant que l'organisation par défaut n'est pas abonnée au service NOTIFICATION côté Kernel. Je ne peux avancer que sur la conception et le câblage interne.
**Réponse : « Registre des personnes `tnt_user` »**

**Poussée** — Rien n'est poussé : tous les commits sont locaux, sur la branche unique du Core et sur `main` pour les frontaux. Voulez-vous que je pousse ?
- « Non, je pousse moi-même (Recommandé) » — Vous gardez la main sur ce qui part en ligne et sur le moment. Je continue à committer en local et je vous donne les commandes exactes quand vous le demandez. C'est ce que vous aviez annoncé plus tôt.
- « Oui, dépôt par dépôt avec votre accord à chaque fois » — Avant chaque poussée, je vous montre ce qui part (commits, dépôt, branche), je vérifie qu'aucune mention interdite n'est présente, et j'attends votre accord pour ce dépôt seulement. Aucune fusion ni suppression distante sans annonce.
- « Oui, tous les dépôts maintenant » — Je pousse le Core et les cinq frontaux d'une traite, après vérification des mentions interdites. Le plus rapide, mais le moins contrôlé : un seul accord vaut pour tout.
**Réponse : réponse libre (« Autre ») : « Non pour le moment ne pousse rien, le moment venu je te dirai quoi faire !! »**


### D-272 · Derniers points de l'étude `tnt_user` (série 4 de 5) · 2026-12-24

Questions posées par `AskUserQuestion` (options exactement comme affichées).

**CGU** — `tnt_user` garde la version des conditions d'utilisation que la personne a acceptées (`terms_version`). Quelle valeur de départ ?
- « « 2026-12 », à remplacer par le juridique (Recommandé) » — Une étiquette de version datant de la mise en service sert de valeur initiale ; l'acceptation est enregistrée dès maintenant et chaque nouvelle version des CGU redemande l'accord. Quand le juridique fixe la version officielle, on change la valeur en configuration, sans migration.
- « Vide tant que le juridique n'a pas fixé » — La colonne existe mais reste nulle ; aucune acceptation enregistrée pour l'instant. Rien n'est inventé, mais on perd la trace de qui a accepté quoi pendant la période de transition.
- « Je donne la valeur » — Choisissez « Autre » et écrivez la version à utiliser.
**Réponse : « « 2026-12 », à remplacer par le juridique (Recommandé) »**

**Kernel Q13** — Le Core a besoin de l'identifiant d'acteur Kernel d'une autre personne (pour la retrouver dans le Kernel). Le Kernel ne le donne aujourd'hui qu'à la personne connectée. Que faire ?
- « Demander un endpoint à l'équipe Kernel (Recommandé) » — Je rédige la demande (lire l'acteur d'un compte par son identifiant de compte, avec une permission dédiée) pour Savio. En attendant, le Core enregistre l'identifiant d'acteur de chaque personne au moment où elle se connecte, ce qui couvre les personnes actives sans rien attendre.
- « Se contenter de l'enregistrement à la connexion » — Aucune demande au Kernel. L'identifiant d'acteur n'est connu que pour les personnes qui se sont connectées depuis la mise en service ; les autres restent sans lien Kernel tant qu'elles ne reviennent pas. Plus rapide, mais la résolution d'une personne tierce jamais connectée reste impossible.
**Réponse : réponse libre (« Autre ») : « On ne travaille qu'avec les personnes qui utilisent TiiBnTick et qui s'y sont donc déjà connecté de plus on c'est que lorsque quelqu'un utilise TiiBnTick, TiiBnTick garde son identifiant kernel donc on peux gérer cela côté TiiBnTick sans problème fais les analyses qu'il faut afin que tous les mécanismes nécessaires soient mis sur pieds quand on commencera l'implémentation. »**

**Audit SQL** — Pour savoir si des lignes existantes sont rattachées à l'ancien identifiant (claim `actor`) au lieu du compte (`sub`), il faut interroger la base. Comment procéder ?
- « Je vous donne les requêtes, vous les lancez (Recommandé) » — Je prépare un script SQL en lecture seule (comptages seulement, aucune donnée personnelle) que vous exécutez sur votre base, et vous me donnez les chiffres. Je n'ai ni accès ni mot de passe à manipuler.
- « Le contrôle est intégré à la migration » — La migration de `tnt_user` calcule elle-même ces écarts et les consigne dans un rapport au premier démarrage, sans rien corriger. Rien à exécuter à la main, mais on découvre les écarts après le déploiement.
- « Pas d'audit » — On suppose que les lignes sont déjà rattachées au compte, comme le montre le code. Risque : des lignes orphelines passent inaperçues.
**Réponse : « Pas d'audit »**

**Org. réelle** — Les identifiants d'organisation et d'agence (`oid`, `aid`) du jeton n'ont jamais été vérifiés avec un vrai compte en contexte d'organisation (le compte de test n'en a pas). Comment fermer ce point ?
- « Test d'intégration avec faux Kernel, vérification réelle plus tard (Recommandé) » — Je prouve la lecture de ces identifiants avec des jetons fabriqués au format Kernel, et le point reste marque« non vérifié en réel » dans le document jusqu'à ce qu'un compte en organisation soit disponible. Aucun blocage.
- « J'indiquerai un compte d'organisation » — Vous me donnez un compte de test appartenant à une organisation ; je vérifie le jeton réel, comme pour le compte précédent (code MFA à écrire par vous). Preuve réelle, mais dépend de votre disponibilité.
**Réponse : « Test d'intégration avec faux Kernel, vérification réelle plus tard (Recommandé) »**


### D-273 · Notifications : essais réels, premier lot, sobriété (série 5 de 5) · 2026-12-24

Questions posées par `AskUserQuestion` (options exactement comme affichées).

**Test SMS** — Quand le Kernel sera réglé et que je relancerai la sonde, quels envois réels de test autorisez-vous au-delà de l'e-mail ?
- « Un SMS et un WhatsApp, numéro donné ensuite (Recommandé) » — Un seul message par canal, vers un numéro de test que vous m'indiquerez dans un message à part. Le SMS est payant mais un seul envoi ; WhatsApp exige un compte WhatsApp et un gabarit approuvé côté Kernel, ce qui sera lui aussi vérifié.
- « Un SMS seulement » — Un seul SMS de test vers votre numéro ; WhatsApp reste non éprouvé.
- « Aucun envoi payant » — Seulement l'e-mail, la boîte intégrée, le temps réel et la notification mobile, sans coût. SMS et WhatsApp resteront « non vérifiés en réel » dans l'étude.
**Réponse : « Un SMS et un WhatsApp, numéro donné ensuite (Recommandé) »**

**Premier lot** — Que doit contenir le premier lot de notifications, une fois le Kernel débloqué ?
- « Combler les trous puis la fiabilité (Recommandé) » — Étape 1 : fermer les lignes « à faire » de la matrice (candidature, livreur assigné, invitation), rendre l'e-mail en ligne fonctionnel et prouver chaque workflow par un test d'intégration. Étape 2 : boîte d'envoi transactionnelle avec reprises et file des échecs. Étape 3 : règles modifiables, gabarits multilingues, suivi de livraison, messages programmés, tableau de bord d'administration. Chaque étape est livrable seule.
- « Tout le système d'envoi d'un coup » — On construit directement les dix briques du plan (règles, boîte d'envoi, reprises, gabarits, sobriété, repli, suivi, programmés, métriques, garde-fous). Cible la plus complète, mais un seul gros lot difficile à valider et sans résultat visible avant la fin.
- « Seulement les trous de la matrice » — On ferme les lignes manquantes et le courriel en ligne, sans nouvelle architecture. Rapide, mais ce n'est pas le « système très bon et puissant » demandé.
**Réponse : « Tout le système d'envoi d'un coup »**

**Sobriété** — Quelles limites par défaut pour ne pas inonder les personnes de messages ? (modifiables ensuite par l'administrateur)
- « Plages calmes + plafond + regroupement (Recommandé) » — Entre 22 h et 6 h (heure de la personne) seuls les messages critiques sont envoyés, les autres attendent le matin ; plafond de 20 messages par heure et par personne hors critiques ; les messages en rafale du même type (par exemple dix nouvelles courses) sont regroupés en un résumé. Les messages secrets (codes) et critiques ne sont jamais retardés ni regroupés.
- « Dossiers critiques seulement hors plage » — Comme ci-dessus, sans regroupement : plages calmes et plafond uniquement. Plus simple, mais une rafale de courses reste une rafale de messages.
- « Dédoublonnage actuel seulement » — On garde la règle déjà en place (même message ignoré pendant 30 secondes), sans plage calme ni plafond. Aucun développement, mais rien n'empêche l'inondation.
**Réponse : « Plages calmes + plafond + regroupement (Recommandé) »**


**Interprétations et suites (D-269 à D-273).**
- D-269 : le code de livraison est réservé au destinataire final (livraison directe ou retrait au relais de destination) ; les relais traversés utilisent un code de **dépôt** et un code de **sortie**, tous deux détenus par le guichet ; limite de **5 essais** puis blocage de 15 min, alerte d'administration dès 10 échecs cumulés (réglages d'administration).
- D-270 : fil de chat par colis, quatre sens d'envoi, avertissement + trace, réservé aux comptes.
- D-271 : confirmation donnée (« Oui, c'est cela ») ; validité jusqu'à l'étape accomplie ; **ordre : `tnt_user` d'abord** (LA-3), puis codes du relais (LA-1bis), puis LA-1 ; **rien n'est poussé**.
- D-272 : CGU `2026-12` ; identifiant d'acteur géré côté TiiBnTick (pas de demande au Kernel) ; pas d'audit SQL (risque accepté) ; `oid`/`aid` par faux Kernel.
- D-273 : PUSH et IN_APP dans le périmètre des notifications ; premier lot = tout le système ; sobriété par défaut recommandée ; test réel : un SMS et un WhatsApp, numéro à donner.

### D-274 · Agents autorisés pour ce chantier uniquement ; tout le travail, sans exception · 2026-12-24

Directives libres du mainteneur (citées telles quelles, hors `AskUserQuestion`).

> « Lances plusieurs agents pour aller plus vite et faire tout le travail dans le plus grand respect de mes règles. Si tu penses à utiliser des worktree nommes les comme ceci: worktree-{nom-fonctionnalité-traité} »

> « Je veux que absolument tout le travail soit fais sans exception !! »

> « Uniquement pour ce cas si non la consigne du 26/11 reste toujours valable !! »

**Interprétation.** Le lancement d'agents est autorisé pour l'achèvement des lots en attente (LA-1, LA-2, frontends) et pour ce cas seulement : la consigne du 26/11 (ne plus lancer d'agents) redevient la règle ensuite. Tout worktree créé porte le nom `worktree-<fonctionnalité>`. Aucun lot n'est laissé de côté.

### D-275 · Agents autorisés pour tous les lots restants (Core et notifications compris) et vérification des fronts par le Core · 2026-12-24

Directive libre du mainteneur (citée telle quelle, hors `AskUserQuestion`).

> « Tu vérifies aussi ce qu'on fais les agents de frontend et corriges tout problème découvert. Tu peux maintenant lancer des agents pour les tâches restantes afin de prendre tout ce qui reste sur tous les lots même si cela concerne le core ou les notifications !! »

**Interprétation.** Étend D-274 : des agents peuvent prendre tout lot restant, y compris côté Core et notifications (la consigne du 2026-12-26 de ne plus lancer d'agents reste la règle en dehors de ce chantier). Le travail des agents de frontend est revérifié et les défauts trouvés sont corrigés. Agents du Core : un worktree `worktree-<fonctionnalité>` chacun, sur branche temporaire, ramené ensuite sur la branche de travail unique ; aucun `mvn install` vers `~/.m2` depuis un worktree (builds en réacteur `-am`) pour ne pas écraser les jars des autres. Rien n'est poussé (D-271).

### D-310 · Le destinataire retrouve ses colis : route `GET /api/v1/parcel-codes/incoming` · 2026-12-24

Décision par défaut de l'agent, à valider par le mainteneur (aucune question posée).

**Contexte.** Le chat de colis reconnaît un destinataire qui a un compte, mais aucune route ne lui permettait de lister les colis qui lui sont destinés ni d'ouvrir leur messagerie (lot LA-1ter).

**Choix.**
- Route : `GET /api/v1/parcel-codes/incoming?page&size`, dans la famille `/api/v1/parcel-codes/*` que le front Go consomme déjà (`/{parcelId}/parties`), plutôt qu'un nouveau préfixe `/incoming-parcels`. Port entrant `IncomingParcelsUseCase`, service `IncomingParcelsService`, port sortant `IncomingParcelQueryPort` (SQL `R2dbcIncomingParcelQuery`), contrôleur `IncomingParcelsController`.
- Contrat : identifiant de livraison, du besoin, état simplifié en 7 valeurs, titre, code de suivi, point d'arrivée (relais ou adresse en texte), date prévue, nom de l'expéditeur, drapeau `deliveryCode` (`TO_EXPECT` / `USED` / `NOT_NEEDED`). Jamais de code, téléphone ni e-mail (un test le prouve : champs en liste blanche + le service ne dépend d'aucun service de codes).
- Pagination : 20 par défaut, 50 au plus, ligne de plus lue pour `hasMore`, page plafonnée à 10 000 ; hors bornes ramené, pas d'erreur.
- Espace : filtré en relisant chaque livraison dans le Core dans l'espace du jeton (les tables Go n'ont pas de colonne d'espace) ; une livraison inconnue du Core dans cet espace est écartée.
- Compte sans colis, sans profil Go ou sans e-mail : `200` et liste vide. Index SQL : expression `lower(btrim(...))` sur `delivery_needs.recipient_email` et `gofp_users.email`, et `deliveries(delivery_need_id)` (changeset `la1ter-001`, migration additive et rejouable).
- Aucune permission de rôle ajoutée (la personne du jeton suffit) : le catalogue des rôles est inchangé. Aucun besoin d'administrateur : la spécification de la plateforme d'administration est inchangée.

### D-311 · L'e-mail du destinataire est enfin conservé sur le besoin · 2026-12-24

Décision par défaut de l'agent, à valider par le mainteneur.

**Défaut.** `DeliveryNeed.recipientEmail` était `@Transient` et absent de la requête de création : le chat de colis (D-270) ne trouvait donc jamais de destinataire avec compte en production (les tests moquaient le besoin avec l'e-mail). **Correction** : colonne `delivery_needs.recipient_email`, champ `recipientEmail` accepté par `POST /api/delivery-needs` (rogné, ignoré s'il n'a pas la forme d'une adresse), recherche du compte sans casse ni espaces (`findByEmailIgnoreCase`, aussi pour le chat). **Non exposé** : ni dans les vues du besoin (relues par le livreur élu), ni dans l'annonce du Core (visible des livreurs candidats). Le front Go doit envoyer `recipientEmail` en mode Go (il ne l'envoie aujourd'hui que pour une annonce).

### D-312 · Règle D-269 « code de livraison réservé au destinataire final » : le propriétaire le lit encore — QUESTION OUVERTE · 2026-12-24

Décision par défaut de l'agent : **comportement actuel conservé**, à trancher par le mainteneur (question non posée par l'agent).

**Constat** (détail dans `lots-en-attente.md`, LA-1ter) : `GET /api/delivery-needs/{id}/handover-codes` et la notification d'élection donnent au propriétaire les deux codes ; le code de livraison part aussi au téléphone du destinataire ; l'envoi par le chat est fait par le serveur. La règle est tenue pour le livreur et les relais traversés, pas pour le propriétaire.

**Options à proposer au mainteneur** (non affichées, à poser) :
- « Garder (défaut) » — le propriétaire lit encore le code de livraison ; aucun développement.
- « Masquer au propriétaire quand un destinataire avec compte existe » — `handover-codes` sans code de livraison + drapeau, notification d'élection sans ce code, envoi par le chat conservé ; exige une lecture du code par le destinataire lui-même (route réservée ou envoi automatique dans son fil) et une mise à jour de l'écran du propriétaire.



### D-290 · Consommateur notify des événements `tnt.user.*` : décision par défaut de l'agent, à valider par le mainteneur · 2026-12-24

Aucune question posée (mission d'agent). Choix ouverts tranchés par l'option la plus sobre :
- **Qui est prévenu** : la personne seule (jamais l'administrateur ni un tiers). Ban et suspension : `CRITICAL` ; restriction et levée : `IMPORTANT` ; identité vérifiée : `INFO` ; identité refusée : `IMPORTANT`. `UNDER_REVIEW` et `PENDING` ne produisent rien (étapes de la revue, pas des décisions).
- **Contenu** : le motif saisi par l'administrateur est envoyé à la personne concernée (motif borné à 500 caractères), jamais journalisé ; le motif d'une **levée** est une note interne et n'est pas envoyé ; l'identité du décideur ne quitte jamais l'événement. La date de fin est donnée en date ISO UTC (`2026-12-31`), lisible telle quelle en français et en anglais ; deux gabarits (avec et sans fin) pour restriction et suspension.
- **Canaux** : le consommateur n'a ni courriel ni téléphone (le Kernel ne les donne qu'à l'appelant) : boîte + live + push ; le courriel d'un banni reste à faire (lecture de l'adresse par compte de service).
- **Étiquette de boîte** : `tiibntick-account` (message de compte, commun aux applications).
- **Idempotence** : le moteur ne dédoublonne que pendant 30 s (réglable jusqu'à 3600 s) ; pour qu'un rejeu tardif (reprise d'un message de la file d'échec) n'envoie pas deux fois, une table `notify_consumed_events` (migration notify `005`) garde l'identifiant de l'événement une fois le message remis (lecture avant l'envoi, inscription après : au pire un doublon, jamais une perte).
- Gabarits `notify.user.standing.*` et `notify.user.identity.*` en français et en anglais (migration i18n `i18n-017`, cinq paquets de langue).

### D-291 · Événement « compte » poussé aux sessions ouvertes (temps réel) : décision par défaut de l'agent, à valider par le mainteneur · 2026-12-24

Le module temps réel consomme les mêmes deux rubriques et pousse, sur le flux personnel de la personne (`GET /api/v1/realtime/sse/notifications`, événement `notification`), un document `{type, state, previousState, reason, until, occurredAt}` avec `type` = `ACCOUNT_STANDING` (state : ACTIVE, RESTRICTED, SUSPENDED, BANNED) ou `ACCOUNT_IDENTITY` (PENDING, UNDER_REVIEW, VERIFIED, REJECTED). Le motif et la fin ne sont présents que pour une sanction (jamais pour une levée) ; jamais l'auteur de la décision. Le flux n'est pas rejoué à une session absente : l'application relit `GET /api/v1/users/me` à l'ouverture. Pas de table d'idempotence : le message énonce un état, le rejouer le répète.

### D-292 · Link : une personne suspendue ou bannie quitte la carte : décision par défaut de l'agent, à valider par le mainteneur · 2026-12-24

- **Fait (sûr)** : un drapeau propre `hidden_by_standing` sur les nœuds (migration Link `016`), distinct de `hidden_by_admin` : lever une sanction ne ré-affiche jamais un nœud masqué par modération, et inversement. `SUSPENDED` et `BANNED` masquent la personne aux autres (carte, recherche, membres d'organisation ou d'agence, diffusion par tuile) ; elle se voit toujours elle-même. `RESTRICTED` et `ACTIVE` ne masquent rien (restreint garde la lecture). Le drapeau n'est écrit que par les événements de sanction : un enregistrement complet d'un nœud (position GPS) ne le réécrit pas.
- **Non fait, proposé** (aucune règle métier inventée) : cesser de proposer à la personne des annonces du tableau et des suggestions de covoiturage, la retirer des classements, retirer ses annonces publiées et ses alertes en cours, retirer son marqueur des tuiles déjà ouvertes (aucun événement de retrait n'existe). Voir `lots-en-attente.md` (LA-3).
- **Limite** : les nœuds sont rattachés à l'identifiant de la personne quand elle les crée elle-même ; les nœuds projetés à partir des événements d'acteur portent l'identifiant du profil, et ne sont atteints qu'une fois l'identité unifiée (étude `tnt_user`).

### D-293 · Passage du filtre de compte en `ENFORCE` : aucun changement, constat · 2026-12-24

`AccountGateWebFilter` reste en mode `OBSERVE` par défaut. Constat : le mode se règle par la propriété `tnt.user.gate.mode` (variable d'environnement `TNT_USER_GATE_MODE`), lue au démarrage : **il faut redémarrer l'application**, il n'existe ni interrupteur d'administration ni rechargement à chaud. Besoin d'administrateur inscrit dans `docs/plateforme-administration/specifications.md` (interrupteur du mode du filtre, avec compteur des refus qui auraient eu lieu). Décision de mise en service laissée au mainteneur.

### D-280 à D-287 · Matrice des notifications : décisions par défaut de l'agent, à valider par le mainteneur · 2026-12-24

Aucune question n'a été posée (consigne : prendre l'option recommandée la plus sobre). Chaque ligne est une **décision par défaut de l'agent, à valider par le mainteneur** ; l'option écartée est indiquée.

- **D-280 — Bienvenue du profil par règle seedée.** `notify.profile.created.*` = `INFO`, canaux `IN_APP, WEBSOCKET, EMAIL` (migration `006-seed-matrix-rules.sql`, modifiable par l'administrateur via `/api/v1/admin/notification-engine`). Remplace les deux envois directs. *Écarté : garder deux envois hors moteur.*
- **D-281 — Genres des événements de la boîte Go.** `IMPORTANT` pour ce qui attend une action (candidature, course proposée, élection, invitation déclinée/expirée, relais attendu/plein/reçu) ; `INFO` pour les états déjà poussés par `DeliveryEventNotifier` (récupéré, remis, au relais côté expéditeur) afin d'éviter un double push. *Écarté : tout en `IMPORTANT`.*
- **D-282 — Bienvenue générique (message 1 de Q6/D-262).** `INFO`, sans courriel, application `tiibntick-go`, envoyé par la requête qui **crée** la ligne `tnt_user` (une seule parmi des requêtes simultanées). Non envoyé à une personne qui détient déjà un profil (compte antérieur au registre) ni quand le registre ne peut pas être lu. Limite : filtre `AccountGateWebFilter` en mode `OFF` = pas de bienvenue générique. *Écarté : message à tous les comptes existants au démarrage.*
- **D-283 — Retrait d'argent.** `CRITICAL` au compte de la personne seulement ; jamais au numéro mobile-money saisi (risque de message à un tiers) ; numéro masqué `••••123` dans le texte.
- **D-284 — Sanctions.** Sanction = `CRITICAL` (motif et date de fin) ; levée = `IMPORTANT` ; fin de suspension automatique = `IMPORTANT` sans motif.
- **D-285 — Identité décidée** (vérifiée, refusée, remise à zéro) = `IMPORTANT` ; seul un vrai changement de statut de la personne prévient (un refus de profil n'annule pas une identité vérifiée).
- **D-286 — Market.** Clés historiques conservées ; devis, demande de devis, confirmation, annonce approuvée/refusée = `IMPORTANT` ; commande payée = `CRITICAL` ; commande terminée, avis publié = `INFO` ; plus de WebSocket seul (rien n'était gardé si personne n'écoutait).
- **D-287 — Clés `notify.link.*`** ajoutées aux cinq packs JSON de repli (texte repris de `i18n-014`) : corrige l'échec préexistant de `TemplateKeyI18nRegressionTest`. **Écarts signalés, non modifiés** : `FreelancerOrgKafkaEventConsumer` (envoi direct PUSH+SMS+EMAIL à un identifiant d'organisation), courriel d'accès d'agence (Agency en lecture seule), diffusion d'administration ; fin de recharge et virement reçu non notifiables (rien d'exposé par le Kernel).

### D-276 · Un seul chemin de notification pour les sanctions et l'identité · 2026-12-24

Décision de relecture (assistant, à valider). Deux agents avaient construit, chacun de son côté, l'avertissement de la personne lors d'une sanction ou d'une décision d'identité : un écouteur direct (matrice, D-284/D-285) et un consommateur de l'événement Kafka (D-290). Les deux auraient envoyé deux messages. **Gardé : le consommateur d'événement** (idempotent, relu en cas de panne, découplé) ; **retirés** : l'écouteur direct, le port `IPersonNotificationPort` et son adaptateur. Le consommateur reprend les deux cas que seul l'écouteur couvrait : fin automatique d'une suspension (`SUSPENDED → ACTIVE` sans décideur : texte propre, sans motif) et identité remise en attente (`VERIFIED/REJECTED → PENDING`). Perte assumée : le motif de refus d'identité (absent de l'événement ; à ajouter à l'événement si le mainteneur le veut). Textes : un seul jeu `notify.user.standing.*` / `notify.user.identity.*` (i18n-017), `i18n-016` ne garde que `suspension_ended` et `identity.reset`. Migration de règles renumérotée `notify-006`.

### D-300 · Régression de l'application assemblée : méthode et résultats · 2026-12-24

Décision par défaut (aucune question posée au mainteneur ; lot « régression de l'application assemblée », D-275).

**Méthode.** Les 38 tests d'intégration de `tnt-bootstrap` sont lancés sur l'application assemblée (conteneurs `l7-*`), **une JVM par classe, l'une après l'autre**
(`-DreuseForks=false`, réacteur `-am`, jamais `mvn install`) : une construction du réacteur coûte ~4 minutes, la répéter pour chaque classe aurait pris
des heures, et une JVM par classe garde l'isolation voulue (pas de contexte Spring ni de consommateur Kafka partagé entre classes).

**Résultat avant correction** : 35 classes vertes sur 38 ; `TntApplicationFullStackIT` (1 échec) et `CourierReplacementFullStackIT` (1 échec) = régression des lots
récents (D-301) ; `PublicPathsSecurityIntegrationTest` (1 échec + 1 délai) = **préexistant**, non lié aux lots tnt_user/codes : le profil `test` a
`allow-anonymous-context=true`, qui injecte un administrateur de développement, donc `GET /api/v1/tenants/{id}/deliveries` répond 405 et non 401
(test écrit le 2026-12-14, `fc458f6c`), et le délai de 30 s vient de `/actuator/health` sans infrastructure. **Après correction** : les deux classes en régression sont vertes.

### D-301 · Réputation Link : un livreur dont l'acteur est inconnu ne met plus les événements en file morte · 2026-12-24

Décision par défaut. `DeliveryModuleReputationAdapter` (lot C6, 2026-12-24) comptait sur `defaultIfEmpty`, mais la recherche de l'acteur d'un livreur répond par
une erreur `DeliveryNotFoundException` (pas par un résultat vide) quand le livreur n'a pas de ligne ou pas d'acteur : tous les événements de la livraison partaient
alors dans `tnt.dlq` (groupe `tnt-link-back-core-reputation`). Le livreur est désormais noté sous son identifiant de livreur, comme le `defaultIfEmpty` le prévoyait ;
toute autre erreur reste remontée. Correctif `d3e24903`, test unitaire (3).

### D-302 · E-mail du destinataire conservé sur le besoin de livraison (LA-1) · 2026-12-24

Décision par défaut. Le flux « code de livraison au destinataire » retrouve le compte par l'e-mail du besoin ; ce champ était transitoire et aucune route ne le
renseignait (défaut révélé par `ParcelCodeChatFullStackIT`). Le besoin accepte `recipientEmail`, stocké dans `delivery_needs.recipient_email` (nouveau changeset
`la1-002`, aucun changeset fusionné modifié). Il n'est pas ajouté à la réponse du besoin. Sans e-mail ou sans compte : 409 `RECIPIENT_HAS_NO_ACCOUNT` (inchangé).
Correctif `1ae8d78f`.

### D-303 · Tests de l'application assemblée ajoutés · 2026-12-24

Décision par défaut. `ParcelCodeChatFullStackIT` (3) prouve le flux des codes par la messagerie du colis (voir `lots-en-attente.md`, LA-1). `AdminRoutesFullStackIT` (2)
prouve sur l'application assemblée : sans jeton 401, compte ordinaire 403, administrateur 200 pour `/api/v1/admin/persons` et `/api/v1/admin/notification-engine/*`
(`settings`, `rules`, `outbox`, `stats`), `/api/v1/users/me` (vue de la personne, sans nom ni e-mail), et la sanction qui ferme les routes de la personne (403
`ACCOUNT_BANNED`) tout en laissant le message au support ouvert. **Le blocage des personnes n'agit qu'en mode `ENFORCE`** : le défaut de l'application reste
`OBSERVE` (`tnt.user.gate.mode`, interrupteur de déploiement D-262) ; le test active `ENFORCE` lui-même. À l'activation en production, passer
`tnt.user.gate.mode=ENFORCE` est une décision de déploiement, pas encore prise ici.

### D-304 · Recherche d'une livraison par identifiant de colis : trois appelants autorisés · 2026-12-24

Décision par défaut. `DeliveryRepository.findByParcelId` (gofp) traverse les locataires et était réservé à `RelayDepositService` (règle d'architecture
`ParcelLookupCallersArchitectureTest`). Les lots LA-1 et LA-1bis l'appellent depuis `ParcelParties` (messagerie du colis et envoi de codes) et
`RelayStepCodeService` (codes lus au guichet) : la règle était rouge depuis. Ces deux services partent d'un identifiant de colis tenu par les applications **et**
vérifient, avant tout usage, que l'appelant est partie du colis (propriétaire, livreur, destinataire, équipe d'un guichet du colis) ; la règle est donc élargie à
ces trois appelants, nommément, au lieu d'être supprimée. Tout autre appelant reste refusé.


### D-277 · Reprise des trois points de clôture (2026-12-24)

Directive du mainteneur (verbatim) : « Traites d'abord ceci puis: » suivi des trois points du bilan : copies de travail modifiées par mon script, contrat cassé sur les codes de dépôt et de sortie, route `/api/v1/admin/persons`.
Fait : (1) les 10 fichiers modifiés par mon script ont été restaurés dans les quatre anciennes copies de travail d'agents (hors dépôt versionné) (`git checkout -- <fichier>`, les diffs ne contenaient que mes lignes) ; les autres fichiers modifiés de ces copies n'ont pas été touchés. (2) l'impact sur le mobile et son BFF est écrit dans `docs/audits/remediation/gofp-dedup/mobile-bff.md` ; le dépôt de l'application mobile n'est pas dans cet espace de travail, rien n'y est modifié. (3) aucun front n'appelle encore `/api/v1/admin/persons` (les écrans d'administration n'existent pas ; `/api/v1/admin/users` reste la liste de sélection) : spécification et documents déjà à jour.

### D-313 · Vague de questions de clôture du 2026-12-24 (questions et réponses)

Directive du mainteneur (verbatim) : « Continues avec tout ce qui reste à faire sans t'arrêter jusqu'à ce qui n'en reste plus rien, traîtes absolument tout. On reste sur les mêmes branches et vérifie  tout toi-même. Pour tout ce qui demane mon intervention en terme de décisions poses moi les questions avec propositions et recommendations !! »

**Q1 — D-312 : le propriétaire peut encore lire le code de livraison (route handover-codes, notification d'élection, envoi par chat), même quand le destinataire est une autre personne avec un compte. Que faire ?**
Options : « B. Masquer au propriétaire (Recommandé) » — quand un destinataire avec compte existe, seul lui lit et transfère le code ; le propriétaire garde l'accès s'il est lui-même le destinataire ou si personne n'a de compte. / « A. Garder tel quel » — le propriétaire lit toujours le code.
**Réponse : « B. Masquer au propriétaire (Recommandé) ».** Clôt D-312.

**Q2 — Filtre de comptes sanctionnés : OBSERVE aujourd'hui. Quel mode et faut-il un interrupteur d'administration ?**
Options : « Interrupteur admin, ENFORCE au déploiement (Recommandé) » — réglage d'administration journalisé, sans redémarrage, défaut OBSERVE / « ENFORCE par défaut, sans interrupteur » / « Rester en OBSERVE ».
**Réponse : « Interrupteur admin, ENFORCE au déploiement (Recommandé) ».** À ajouter aussi à la spécification d'administration.

**Q3 — E-mail du destinataire en mode Go : le rendre obligatoire ?**
Options : « Obligatoire + modifiable (Recommandé) » / « Facultatif, modifiable » / « Facultatif, inchangé ».
**Réponse (libre, verbatim) : « Ici je pense que nous ne devons pas tout figer comme ça, on dois faire de telle sorte que si le destinataire est un client TiiBnTick  que soit compte TiiBnTick soit clairement spécifié lors des étapes de création de l'annonce d'envoie du colis comme cela on pourra le notifier du fait qu'il a un colis à recevoir via chat(de tnt-chat-core), notification IN_APP et emails par contre si il n'a pas de compte TiiBnTick l'expéditeur pourra spécifier une ardesse mail valide via laquelle sera informer le destinataire de l'arrivé d'un colis avec directement dan le message le code de livraison et autres ou bien le destinataire n'est pas particulièrement spécifié et c'est l'expéditeur qui gère tout concernant le colis lui même(un peu comme le scénario où quelqu'un veut faire expédier un cadeau surprise à quelqu'un sans prévenir la personne à l'avance), si le destinataire est en réalité l'expéditeur celui-ci devra pouvoir le spécifier et juster mettre les informations du lieu de destination. Aussi il faudra gérer pleinement le cas où le detinataire n'est pas sur TiiBnTick et sans adresse mail fonctionnelle. Analyse tout ceci puis pose une nouvelle vague de questions sur tous les différents scénarios possible. Sache que tout ces scénarios lorsque retenu et bien circoncris devront être totalement intégrer dans TiiBnTick et les plateformes concernées même au niveau des frontend concernés pour que tout soit fluide. Donc analyses tout ceci et si nécessaire fais des recherhces sur internet sur les différents mécanismes et comment font les autres plateformes de grande rénomé de livraison quant à ces scénarios et d'autres scénarios possible que ne n'ai pas mentionné ici puis reviens moi avec tout ce qu'il faut. »**
→ aucune des trois options retenue ; analyse + recherche + nouvelle vague de questions (D-314 et suivants).

**Q4 — Link : ne pas proposer annonces ni covoiturage dans les suggestions, les retirer des classements, gérer l'événement de retrait de tuile. Les appliquer ?**
Options : « Tout appliquer (Recommandé) » / « Appliquer seulement le retrait de tuile » / « Ne rien changer ».
**Réponse : « Tout appliquer (Recommandé) ».**

### D-314 · Scénarios du destinataire — première série de questions (2026-12-24)

Suite de D-313 Q3 (analyse + recherche web : FedEx — le suivi destinataire est activé par l'expéditeur et part par SMS ou e-mail avec lien sécurisé ; Uber Direct et Bolt — code de remise personnel remis au livreur à l'arrivée ; cadeaux — suivi sans contenu, numéro alternatif, appel seulement à l'arrivée, « gift teaser » ; échecs — 2 tentatives puis conservation 5 à 8 jours en point de retrait puis retour ; Cameroun — SMS sortant seulement).

**Q1 — Comment l'expéditeur désigne-t-il le destinataire ?** Options : « 5 modes explicites (Recommandé) » (1 moi-même, 2 compte TiiBnTick choisi dans une liste, 3 personne sans compte avec e-mail et/ou téléphone, 4 surprise, 5 sans aucun contact ; un mode par envoi, modifiable avant la collecte) / « 3 modes simples ». **Réponse : « 5 modes explicites (Recommandé) ».**

**Q2 — Qui détient le code de livraison selon le mode ?** Options : « Selon le mode (Recommandé) » (compte : le destinataire seul ; sans compte avec contact : le code part dans le message au destinataire, l'expéditeur ne le voit pas ; moi-même, surprise, sans contact : l'expéditeur) / « Toujours l'expéditeur en plus » / « Toujours le destinataire seul si joignable ». **Réponse : « Selon le mode (Recommandé) ».**

**Q3 — Destinataire sans compte : canaux et page de suivi.** Options : « E-mail + SMS + lien de suivi (Recommandé) » (lien à jeton sans connexion, ni adresse de l'expéditeur ni contenu ; au moins un contact valide exigé dans ce mode) / « E-mail seulement » / « SMS seulement ». **Réponse : « E-mail + SMS + lien de suivi (Recommandé) ».**

**Q4 — Mode surprise.** Options : « Discret + prévenu à l'arrivée (Recommandé) » / « Totalement silencieux ». **Réponse (verbatim) : « Je veux que tu fasses les deux scénarios 1 et 2 que tu proposes »** → les deux variantes existent, au choix de l'expéditeur : (1) discret, prévenu à l'arrivée (aucune notification avant l'arrivée, suivi sans contenu ni prix, livreur « appeler seulement à l'arrivée », code lu par l'expéditeur, date de révélation et message cadeau facultatifs) ; (2) totalement silencieux (le destinataire n'est jamais prévenu, le livreur appelle l'expéditeur).

### D-315 · Scénarios du destinataire — deuxième série (2026-12-24)

**Q5 — Destinataire injoignable ou absent : chaîne de repli ?** Options : « 2 tentatives, relais 7 jours, retour (Recommandé) » / « Retour immédiat après 1 tentative » / « Mise en attente illimitée chez l'expéditeur ». **Réponse : « 2 tentatives, relais 7 jours, retour (Recommandé) ».**

**Q6 — Quand le colis est-il rattaché à un compte créé plus tard ?** Options : « Seulement contact vérifié (Recommandé) » / « Dès que l'e-mail ou le téléphone correspond ». **Réponse : « Dès que l'e-mail ou le téléphone correspond ».** (Risque noté : un faux compte portant l'e-mail d'un autre peut lire le code ; à atténuer si le Kernel vérifie l'e-mail à l'inscription — à confirmer.)

**Q7 — L'expéditeur peut-il changer le destinataire après la création ?** Options : « Oui jusqu'à la remise, tracé (Recommandé) » / « Seulement avant la collecte ». **Réponse (verbatim) : « Ici je veux que tu prennes les deux propositions 1 et 2 très au sérieux sachant que pour 1. Oui jusqu'à la remise, tracé (Recommandé) des frais supplémentaires sont calculés et ajouter au prix de la livraison et pour le 2. Seulement avant la collecte c'est possible sans problème et aucun frais supplémentaires. »** → les deux régimes coexistent : avant la collecte, modification libre et gratuite ; après la collecte et jusqu'à la remise, modification possible avec frais supplémentaires ajoutés au prix de la livraison, journalisée, ancien code invalidé, nouveau code au nouveau destinataire, ancien destinataire prévenu (sauf surprise), changement d'adresse soumis à l'accord du livreur.

**Q8 — Le livreur voit-il le téléphone du destinataire ?** Options : « Appel par la plateforme (Recommandé) » / « Numéro visible dès la prise en charge ». **Réponse : « Appel par la plateforme (Recommandé) ».**

**Décisions par défaut de l'assistant à valider** (non posées) : frais de modification après collecte = frais fixe réglable par l'administrateur + écart de prix recalculé de l'itinéraire ; délai de conservation (7 jours) et nombre de tentatives (2) réglables par l'administrateur ; rappels au destinataire à J+1, J+4, J+6 ; lien de suivi valable 30 jours après la remise.

### D-320 à D-325 · Link : appliquer les propositions de D-292 (D-313 Q4 « Tout appliquer ») : décisions par défaut de l'agent, à valider par le mainteneur · 2026-12-25

Mise en œuvre de D-313 Q4 sur la branche `wt/link-proposals` (Core, migration Link `017`) et sur le front Link. Aucune question posée.

- **D-320 · Ce que « suggestions » et « classements » recouvrent, et lecture de la règle.** Constaté dans le code : Link possède son propre tableau d'annonces (D-245, `BoardListing`, entrées de transport ou de stockage) et son propre covoiturage de colis (D-246, `PoolingSuggestion` : deux livreurs se passent un colis par un point relais). Les « suggestions » de Link sont les suggestions de covoiturage ; les « classements » sont le classement général (`/leaderboard`), par zone (`/leaderboard/zones/{id}`) et par défi (`/challenges/{id}/ranking`), tous sur des nœuds : aucun ne contient d'annonces. La phrase « les annonces et le covoiturage vivent dans Go et Market » ne correspond donc pas au code de Link ; rien n'a été retiré de Link. **Décision par défaut** : la règle de D-292 (« cesser de proposer à la personne des annonces du tableau et des suggestions de covoiturage, la retirer des classements ») s'applique à la personne suspendue ou bannie, telle que D-292 la formule. Si le mainteneur voulait réellement retirer le tableau et le covoiturage de Link, c'est un autre chantier (Link perd deux fonctionnalités livrées).
- **D-321 · Mécanisme : une table de retenue lue par jointure, pas de colonne sur chaque objet.** `tnt_link.person_standing_hold(user_id, standing, since)` : une ligne tant que la personne est suspendue ou bannie, supprimée à la levée. Les lectures de Link sautent ce que possède une personne retenue (`NOT EXISTS` sur `owner_id` des entrées, `reporter_id` des alertes). Choisi plutôt qu'un drapeau par entrée et par alerte : rien à réécrire à la sanction ni à la levée, rejouer un événement ne change rien, et ce qui est publié pendant la sanction est masqué aussi. « Masquées, pas supprimées, remises à la levée » est tenu par construction. Les nœuds gardent le drapeau `hidden_by_standing` de D-292 (ils sont lus par des chemins qui l'utilisent déjà). Conséquences : le tableau ne montre plus ses entrées (proches, prise, offres, enchères sur transport : « entrée introuvable »), une alerte retenue n'est plus lue ni confirmable, le propriétaire garde sa vue (`/listings/mine`).
- **D-322 · Rien n'est proposé à une personne retenue, et elle n'est proposée à personne.** Tableau : `nearby` renvoie une liste vide à une personne retenue. Covoiturage : `scan` renvoie une liste vide à une personne retenue, et les couples dont l'un des deux livreurs est retenu sont écartés. Classements : le classement général exclut les nœuds au drapeau ; les classements par zone et par défi les écartent avant de numéroter (les rangs restent consécutifs ; la liste peut contenir moins que `limit`). Un nœud masqué par un administrateur n'est **pas** touché par ce chantier (il reste dans les classements, sans nom, comme avant).
- **D-323 · Événements de retrait et de remise sur les tuiles.** Même canal que l'existant (`/topic/link/tile/{geohash}`, moteur temps réel du Core), nouvelle charge `TileStandingEvent` : `kind` = `NODE_REMOVED` | `NODE_RESTORED` | `ALERT_REMOVED` | `ALERT_RESTORED`, `tenantId`, `nodeId` ou `alertId`, `entityType` (type de nœud ou d'alerte), `latitude`, `longitude`, `occurredAt`, `ownerId`. Le flux en direct (`GET /api/v1/platform/link/live`) les relaie sous les noms `removed` et `restored`, après filtre par tenant, **sans** `ownerId` et **jamais** à la personne concernée (son nœud reste sur sa propre carte). Aucun motif ni niveau de sanction n'y figure. La position est celle que les autres avaient le droit de voir (arrondie pour un partage approximatif) : jamais la position exacte. Un nœud que personne ne voyait (partage coupé, masqué par administrateur) n'émet rien. Retrait : au début d'une retenue (rejoué à chaque événement de sanction, c'est idempotent pour les cartes) ; remise : seulement quand une retenue existait. Publication au mieux : un échec est journalisé et n'annule pas la sanction (les lectures sont toujours justes).
- **D-324 · Front Link.** Retrait : le nœud sort de la carte ouverte et des listes de membres d'organisation et d'agence sans rechargement, la fiche ouverte sur ce nœud se ferme, l'alerte quitte la carte. Remise : l'événement ne porte pas la fiche entière ; la carte relit sa dernière zone (nœuds, alertes), une seule fois pour une rafale (400 ms). Aucun texte d'interface nouveau.
- **D-325 · Limites assumées.** (1) L'identifiant porté par l'événement de sanction est celui de la personne : les nœuds projetés par identifiant de profil et les livreurs d'une livraison (identifiés par le profil) ne sont atteints qu'après l'unification d'identité (étude `tnt_user`, inchangé depuis D-292). (2) L'annonce du module livraison derrière une entrée de transport n'est pas touchée (elle vit côté Go ; seule l'entrée de Link est masquée, et on ne peut plus y répondre par Link). (3) Un covoiturage déjà accepté ou en cours avec une personne sanctionnée n'est pas annulé (une suggestion non répondue expire en 30 minutes). (4) Besoin d'administration non construit, inscrit dans la spécification : vue « Retenues dans Link ». (5) Preuves : tests unitaires et d'intégration du module Link (voir le rapport de la branche) ; non vérifié avec un vrai flux de navigateur ni avec un vrai événement Kafka de bout en bout.
### D-330 · Interrupteur d'administration du filtre de comptes — décisions par défaut (2026-12-24)

Suite de D-313 Q2 (« Interrupteur admin, ENFORCE au déploiement »). Aucune question posée ; choix par défaut de l'assistant :

- **Réglage global au déploiement**, pas par organisation : la propriété `tnt.user.gate.mode` est déjà globale et le filtre agit avant toute résolution d'organisation. Stockage dans une table propre à une seule ligne (`administration.tnt_account_gate_setting`, migration 009 de `tnt-administration-core`), sans toucher à `tnt_platform_options` (par organisation).
- **Défaut** = la propriété `tnt.user.gate.mode` (OBSERVE) tant qu'aucune ligne n'existe ; la mise en ENFORCE au déploiement (D-313) se fait donc soit par la propriété, soit par `PUT /api/v1/admin/account-gate`.
- **Lecture sans accès base par requête** : le filtre lit une valeur en mémoire (port `IAccountGateMode`) ; un rafraîchissement en arrière-plan relit la base au plus toutes les 15 secondes ; base illisible = dernier mode connu. Une autre instance suit donc un changement en 15 secondes au plus.
- **Permission** `platform-options:account-gate-manage`, accordée à aucun rôle (seul le `*` de TNT_ADMIN la satisfait), comme `platform-options:handover-manage`.
- **Journal immuable** `PLATFORM_ACCOUNT_GATE_MODE_CHANGED` (qui, quand, avant/après, motif de 3 à 500 caractères obligatoire) ; redemander le mode déjà en vigueur ne journalise rien.
- La confirmation avant ENFORCE/OFF est demandée par l'écran, pas imposée par la route (le motif obligatoire suffit côté serveur).

### D-331 · Trace « code transmis » structurée dans le chat du colis — décisions par défaut (2026-12-25)

Reprise de revue (`lots-en-attente.md`, « trace SYSTEM en français en dur »). Aucune question posée ; choix par défaut de l'assistant :

- Un message `SYSTEM` peut porter un **code stable** (`systemCode`, majuscules/chiffres/`_`, 2 à 60) et des **paramètres** (`systemParams`, 10 entrées au plus, clé ≤ 40, valeur ≤ 200 caractères, texte seulement). La trace d'envoi de code du colis est `CODE_SENT` avec `{kind: PICKUP|DELIVERY|DEPOSIT|EXIT}` ; les fronts la traduisent dans la langue de la personne.
- **Compatibilité** : `content` garde la phrase française (« Code de livraison transmis par la plateforme. ») ; les champs sont `null` / `{}` pour tout autre message, et exposés par les routes de lecture, le flux temps réel et la boîte de réception (même forme `MessageResponse`).
- Stockage : deux colonnes nullables ajoutées à `tnt_chat_messages` (migration 003 du chat), paramètres en JSON texte. Nouvelle surcharge `ChatUseCase.postSystem(contextType, contextId, threadId, code, params, fallbackText)` ; l'ancienne reste.
- Seules les lignes de la trace ont été modifiées dans le module des livreurs et points (`ParcelCodeService` et son test).

### D-332 · `IDENTITY_REQUIRED` uniforme et file hors ligne qui ne se vide pas — décisions par défaut (2026-12-25)

Reprises de revue (`lots-en-attente.md`). Aucune question posée ; choix par défaut de l'assistant :

- **Un seul gestionnaire dans l'authentification** (`IdentityRequiredExceptionHandler`, ordre 5, devant les gestionnaires de modules qui avalent les `ResponseStatusException`) : `403` avec `code` et `scope` à la racine du corps (`status`, `error`, `message`, `path`, `timestamp` aussi). L'ancien emplacement `properties.{code,scope}` est conservé. Le gestionnaire du module des livreurs et points (qui répondait déjà `scope` à la racine) n'est pas modifié ; il reste utilisé par ses propres tests et l'assemblage prend le gestionnaire central.
- **Producteurs trouvés** : seulement les contrôleurs du module des livreurs et points et le portefeuille Kernel (`IdentityGuard`). Market et Link ne posent aucune exigence d'identité aujourd'hui : rien à y changer côté route, mais la file hors ligne de Market est prête (point suivant).
- **`/sync/push`** (déjà par opération depuis D-233 : un refus ne vide pas la file, `rejected[]` donne `operationId`, `aggregateType`, `aggregateId`, `code`, `reason`) : complété par (1) la reconnaissance d'`IDENTITY_REQUIRED` levé par n'importe quel module d'application comme refus délibéré, (2) un champ `details` (ex. `{scope: "DELIVERY"}`) dans `rejected[]` ; un incident imprévu n'est toujours pas un refus (il compte dans `discarded`, journalisé).

### D-333 · Sens du 404 de `GET /api/v1/users/me` — décision par défaut (2026-12-25)

Avec l'interrupteur du filtre (D-330) et le mode OFF, personne n'était inscrit avant la route et la première lecture répondait 404 : défaut corrigé. `me` inscrit la personne par le même appel que le filtre (`ITntAccountDirectory.touch`) puis répond 200. Le 404 ne subsiste que pour un jeton sans tenant, avec le corps `{status: "ERROR", error: {code: "PERSON_NOT_REGISTERED"}}` ; il est documenté dans la spécification d'administration.

### D-334 · Émetteurs hors moteur ramenés dans le moteur de notification — décisions par défaut (2026-12-25)

Reprises de revue (`lots-en-attente.md`, LA-2). Aucune question posée ; choix par défaut de l'assistant :

- **`FreelancerOrgKafkaEventConsumer`** n'envoie plus PUSH + SMS + EMAIL en direct (`ISendNotificationUseCase`) : il construit un `UserNotification` et appelle `INotifyUserUseCase` (le moteur `NotificationEngine` quand il tourne, sinon le notificateur simple). Les genres : `IMPORTANT` (vérifiée, levée de suspension, livraison attribuée), `CRITICAL` (refus KYC, suspension), `INFO` (modèle tarifaire appliqué). Les canaux suivent le genre ; une règle `notify_rules` peut les changer.
- **Destinataire** : les événements d'administration ne portent que l'identifiant de l'organisation. Un nouveau port `IOrgRecipientPort` (notify-core) le résout : profil OWNER de l'organisation (`IFreelancerRepository.findOwnerByOrgId`) → identifiant d'acteur Kernel → personne du registre `tnt_user` (`findByKernelActorId`, ajouté, index déjà existant ; un identifiant déjà égal à un compte est accepté tel quel). Sans propriétaire trouvé, rien n'est envoyé et le consommateur journalise : ce n'est pas une erreur (une relance Kafka n'y changerait rien).
- **Gabarits** : aucune clé nouvelle ni migration `i18n-018` ; les clés `notify.freelancer_org.*`, `notify.sub_deliverer.delivery_assigned`, `notify.billing.template_applied` existent en `fr` et `en` (`i18n-002`, `i18n-006`) et dans les packs de repli. Aucune règle amorcée non plus : le genre porté par l'appel suffit (le `CRITICAL` passe déjà la nuit).
- **Limite assumée** : l'appel ne donne pas de numéro ni d'e-mail ; avec le genre `CRITICAL`, les canaux sans adresse (e-mail, SMS, WhatsApp) ne sont tentés que si le notificateur retrouve l'adresse du compte. L'ancien envoi direct visait l'identifiant d'organisation, jamais une personne.
- **`AdminBroadcastService`** : déjà dans le moteur (le port appelle `INotifyUserUseCase` dès qu'il existe) ; seule la documentation était périmée. Un test traverse le vrai moteur. Module des livreurs et points non modifié hors ce test.
- **`AgencyCredentialsProvisioningService`** inchangé (consigne).

### D-335 · Convention `documentUrl = evidence:<fileId>` du dépôt KYC — constat et décision par défaut (2026-12-25)

Relu dans `ActorKycController` / `ActorKycService` / `PersonIdentityService` : `documentUrl` et `documentType` sont exigés (non vides) mais ni lus, ni validés, ni stockés ; seul le statut bouge. Aucune occurrence d'`evidence:` n'existe dans le code du Core. Décision par défaut : **documenter l'état réel** dans la spécification d'administration (§7.y), sans inventer de contrôle ni de stockage ; le préfixe `evidence:` reste une convention d'appelant. Besoin signalé, non construit : conserver la référence du fichier et la rendre à l'écran de revue (nouvelle colonne et route de lecture, à ouvrir sur demande).

### D-340 · Scénarios du destinataire : mise en œuvre — décisions par défaut de l'assistant, à valider (2026-12-25)

Reprises des réponses D-313 à D-315 ; aucune question nouvelle posée. Choix faits en construisant (voir `docs/architecture/chantiers/destinataire-scenarios.md`) :

- **Frais de changement après la collecte = frais fixe réglable, sans « écart de prix recalculé »** (écart avec la proposition de D-315). Raison : le prix convenu est celui du livreur élu (offre acceptée) ; le recalculer exigerait un nouveau devis de distance et un second séquestre Kernel, non vérifiables sans le Kernel. Le frais fixe vaut **500 XAF par défaut**, réglable par l'administrateur (`GET|PUT /api/v1/admin/parcel-rules`, permission `platform-options:parcel-rules-manage`, motif obligatoire, journal immuable). L'expéditeur voit le montant (`GET …/recipient-change/quote`) et doit l'accepter (`acceptSupplement`), sinon `409 SUPPLEMENT_NOT_ACCEPTED`.
- **Règlement du frais** : enregistré comme supplément `DUE` dans `gofp_recipient_changes` ; l'administrateur le marque `PAID` (encaissé hors plateforme) ou `WAIVED` (abandonné), motif obligatoire, journal d'administration (`GET /api/v1/admin/recipient-change-supplements`, `POST …/{id}/settle`, permission `parcel-supplement:manage`). Aucun séquestre supplémentaire n'est créé.
- **Changement d'adresse de livraison ou de point relais cible après la collecte : NON construit.** Il demande l'accord du livreur et un nouveau tronçon dans le cœur des livraisons. Le changement de personne, de contacts et de mode après collecte est construit. À décider : voulez-vous ce chantier (accord du livreur, nouvel itinéraire, devis) ?
- **Sens du changement** : l'ancien code de remise cesse de valoir (nouveau code, nouveau condensat), l'ancien destinataire est prévenu sauf mode surprise, SELF ou sans contact, une ligne est journalisée (contacts masqués), `409 RECIPIENT_NOTHING_CHANGED` si rien ne change, `409 PARCEL_CLOSED` si le colis est livré, annulé ou en échec.
- **Tentatives : 2 par défaut** (au lieu de 3) : défaut du seuil plateforme (`MAX_DELIVERY_ATTEMPTS`) et de `Delivery.DEFAULT_MAX_ATTEMPTS` ; la ligne plateforme existante passe à 2 seulement si aucun administrateur ne l'a jamais modifiée (migration admin 010). Conservation au relais : **7 jours**, valeur déjà par défaut du seuil `RELAY_STORAGE_DAYS`.
- **Téléphone partagé par deux comptes = personne** : la recherche par téléphone (sur les 9 derniers chiffres) ne désigne un compte que s'il est le seul ; sinon aucun (un code ne part jamais sur une supposition).
- **Lien de suivi** : activé seulement si `tnt.gofp.recipient.tracking-base-url` est renseigné ; sinon le message sans lien. Validité du lien 30 jours après la livraison : non appliquée (la page publique existante garde sa propre règle).
- **Annonces publiques** (colis sans besoin d'envoi) : comportement d'avant conservé (code remis au propriétaire).

- **Numéro du destinataire non publié avec l'annonce (D-315 Q8, suite)** : une annonce née d'un besoin d'envoi ne porte plus le numéro du destinataire (« — ») : elle est lisible de tous les livreurs. Le livreur élu lit le contact **au dernier tronçon seulement** (`GET /api/v1/parcel-codes/{id}/last-leg-contact`, colis « en livraison » ou « tentative échouée », livreur élu seul) : le destinataire (numéro du compte ou saisi) pour un compte ou un contact, **l'expéditeur** pour SELF, les surprises et SANS CONTACT ; `409 NOT_LAST_LEG` avant, `404 NO_PHONE` sans numéro. Écart avec le lot C-56 (« contacts visibles du livreur ») : test adapté.
- **Date de révélation d'une surprise discrète** : une tâche toutes les 5 minutes (`tnt.gofp.recipient.reveal-cron`) prévient une seule fois le destinataire (message cadeau compris) quand la date est venue ; jamais pour une surprise silencieuse ; un colis déjà clos est seulement marqué.

### D-341 · Chaîne d'échec de remise : rappels précoces et messages au relais — mise en œuvre, décisions par défaut (2026-12-25)

Reprise de D-315 Q5 ; aucune question nouvelle. Choix faits en construisant (détail dans `docs/architecture/chantiers/destinataire-scenarios.md` §6) :

- **Rappels J+1 et J+4** levés par le cœur des livraisons (alerte `RELAY_STORAGE_EXPIRING`, numéro de rappel dans le détail), à partir du dépôt au relais de destination, une fois chacun, seulement avant le rappel de fin de garde : une garde courte (ex. 2 jours) ne reçoit pas de rappel qui tomberait après le rappel final ou l'échéance.
- **Messages** : arrivée au relais, rappels, retour à l'expéditeur, via les gabarits déjà amorcés (`notify.parcel.held_at_relay`, `…storage_reminder`, `…returned`). Destinataire et expéditeur prévenus ; SELF, SANS CONTACT et surprise silencieuse : expéditeur seul.
- **Réglage par l'administrateur** : les jours des deux rappels (défaut 1 et 4 ; 0 = aucun ; 0 à 59, le premier avant le second) sont deux champs de plus de `GET|PUT /api/v1/admin/parcel-rules` (`firstEarlyReminderDay`, `secondEarlyReminderDay`, absents = inchangés), **par plateforme** (pas de surcharge par organisation : le rappel de la veille et la durée de garde, eux, ont la leur). Les moments sont figés au dépôt (colonnes `early_reminder_1_at/2_at`) : changer le réglage ne déplace pas un rappel déjà planifié. Un rappel qui tomberait au même moment ou après le rappel de fin de garde, ou après l'échéance, n'est pas planifié ; si le premier est supprimé, le second devient le seul.
- **Vérifié** : requête des rappels précoces et migrations `la1q-001/002` sur PostGIS (`ParcelDeliveryStatesPostgisIntegrationTest`, test Liquibase maître) ; réglage admin (`ParcelRulesServiceIntegrationTest`) ; consommateur dans l'application assemblée (`ParcelCodeChatFullStackIT#leftAtTheRelay` : arrivée, doublon Kafka ignoré, rappel, retour). **Non vérifié** : un vrai Kafka (l'enregistrement est passé directement au consommateur) et l'arrivée réelle des messages chez un destinataire (le moteur de notification est espionné, pas le Kernel).

### D-342 · Changement d'adresse ou de point relais après la collecte : accord du livreur et frais dynamique (2026-12-25)

**Question posée** : « Changer l'adresse de livraison ou le point relais cible APRÈS la collecte du colis (le changement de destinataire, lui, est déjà fait) : on le construit ? »

Options présentées :
- **Oui, avec accord du livreur (Recommandé)** — L'expéditeur demande ; le livreur élu accepte ou refuse dans un délai (réglable, 30 min par défaut) ; si accord : nouvelle adresse, frais de changement (le même frais fixe), ancien code invalidé. Si refus ou silence : l'adresse reste, l'expéditeur peut annuler la demande.
- **Oui, sans accord, avant le dernier tronçon seulement** — Changement libre tant que le colis n'est pas « en livraison » ; le livreur est prévenu. Plus simple mais peut défavoriser le livreur (trajet plus long non payé).
- **Non, pas dans ce périmètre** — Après la collecte, seul le destinataire peut changer ; pour une autre adresse, annuler et recréer. Rien à construire.

**Réponse** : « Oui, avec accord du livreur (Recommandé) ».

**Correction du mainteneur (directive libre, section 1, 2026-12-25)** : « le frais de changement n'est pas statique mais dynamique en fonction de la distance augmenté et de l'etat de la route pour aller au nouveau lieu !! » — elle remplace la mention « le même frais fixe » de l'option choisie.

Décisions par défaut de l'assistant en construisant, à valider (détail : `docs/architecture/chantiers/destinataire-scenarios.md` §7bis) :
- **Calcul** : kilomètres en plus = distance par la route (MAAS Yowyob, seul fournisseur) de la position du livreur (dernière position connue, sinon l'adresse de collecte) vers le **nouveau** lieu, moins celle vers l'**ancien** lieu, jamais négative. Prix de ces kilomètres = la grille de tarification **du livreur élu** (même moteur que le prix initial : prix(km en plus) − prix(0 km), la part fixe de la grille n'est pas refacturée), multiplié par un **coefficient d'état de la route** = durée donnée par MAAS ÷ durée à vitesse de référence, bornée entre 1 et un plafond. Frais minimum dès qu'il y a des kilomètres en plus ; 0 sinon. Arrondi à 10 XAF.
- **Réglages de l'administrateur** (`GET|PUT /api/v1/admin/destination-change-rules`) : vitesse de référence (30 km/h), plafond du coefficient (2,0), frais minimum (200 XAF), délai de réponse du livreur (30 min).
- **Changement de destinataire seul** (même lieu) : le frais fixe de `parcel-rules` reste (aucun trajet en plus) — à confirmer.
- **Limite** : l'état de la route n'est que ce que MAAS donne dans la durée de l'itinéraire (le guide de MAAS note un trafic vide sans flotte) ; sans MAAS joignable, la demande est refusée (`503 ROUTE_UNAVAILABLE`), jamais chiffrée au hasard.
- **Demande en attente** : le frais est figé à la demande (le montant vu par l'expéditeur est celui payé), expire sans réponse du livreur (la destination reste), l'expéditeur peut annuler tant que le livreur n'a pas répondu.
- **Règlement** : même circuit que D-340 (supplément `DUE`, décision manuelle de l'administrateur, pas de séquestre Kernel).
- **Pourquoi pas `tnt-route-core`** (question du mainteneur, 2026-12-25) : son plus court chemin (A* + OR-Tools) travaille sur un graphe interne de nœuds et d'arcs (identifiants de nœuds, pas d'adresses) ; aucun chargeur du réseau routier réel n'a été trouvé. La distance et la durée viennent donc de MAAS par un port de `tnt-geo-core` (`IRoadRouteEstimator`, adapteur dans le module Link, comme le géocodage). `tnt-route-core` garde l'ETA. **Piste** : si le graphe interne est alimenté un jour, le `trafficFactor` de ses arcs peut remplacer le coefficient déduit de la durée MAAS.

**Vérifié (2026-12-25)** : `ParcelCodeChatFullStackIT#changingThePlace` (conteneurs l7, route simulée : devis avant/après la collecte, 409 sans acceptation du supplément, 503 sans route, demande unique en attente, annulation, refus, expiration, acceptation → besoin déplacé + ligne `DUE` + liste admin + historique, rejeu refusé) ; `DestinationChangePricingTest` (6) ; `ParcelRulesServiceIntegrationTest` (5) ; `LiquibaseMasterChangelogIntegrationTest` (3, avec admin 013 et gofp `la1r-001`) ; delivery-core 833 tests. **Non vérifié** : MAAS réel, trafic réel, Kernel réel. Conception : `destinataire-scenarios.md` §7bis ; réglages : spécification d'administration.

### D-343 · Code à 6 chiffres tapé dans un message texte du chat du colis (2026-12-25)

**Question posée** : « Un code à 6 chiffres tapé dans un message TEXTE du chat du colis (au lieu d'être envoyé par la fonction « code ») : que fait le Core ? »

Options présentées :
- **Masquer et avertir (Recommandé)** — Le message est gardé mais les 6 chiffres sont masqués (•••••• ) pour les lecteurs autres que l'expéditeur, et l'expéditeur reçoit un avertissement « utilisez Envoyer le code ». Le code n'est jamais accepté depuis le texte.
- **Refuser le message** — 400 CODE_IN_TEXT : le message n'est pas envoyé. Plus strict mais peut bloquer un numéro de rue ou un montant à 6 chiffres.
- **Ne rien faire** — Comportement actuel : le front avertit seulement.

**Réponse** : « Masquer et avertir (Recommandé) ».

### D-344 · Désigner le livreur suivant pour un code de sortie du point relais (2026-12-25)

**Question posée** : « Code de sortie du point relais : comment le point relais désigne-t-il le livreur suivant (aucun endpoint ne liste les livreurs) ? »

Options présentées :
- **Recherche par nom/téléphone parmi les livreurs approuvés (Recommandé)** — Nouvel endpoint de recherche limité (min. 3 caractères, résultats réduits : nom, photo, véhicule, zone, pas de téléphone en clair), réservé aux comptes ayant un point relais approuvé.
- **Le livreur est celui de la livraison suivante** — Le Core déduit le livreur de l'élection en cours ; aucun choix manuel. Ne marche pas si aucun livreur n'est encore élu.
- **Saisie de l'identifiant du livreur** — Pas de recherche ; le livreur donne son identifiant au guichet. Simple mais peu pratique.

**Réponse** : « Recherche par nom/téléphone parmi les livreurs approuvés (Recommandé) ».

### D-345 · Frais d'un changement de destinataire seul après la collecte (2026-12-25)

**Question posée** : « Changement de destinataire seul (même lieu) après la collecte : le frais reste-t-il le montant fixe réglable (500 XAF) alors que le changement de lieu est dynamique ? »

Options présentées :
- **Oui, garder le fixe (Recommandé)** — Aucun trajet en plus : un frais administratif fixe réglable dans parcel-rules suffit.
- **Gratuit** — Un simple changement de destinataire sans nouveau trajet ne coûte rien.
- **Aussi dynamique** — Calculé comme le changement de lieu, ce qui donne 0 (aucun km en plus) donc revient à « gratuit ».

**Réponse** : « Oui, garder le fixe (Recommandé) ». Confirme le point « à confirmer » de D-342 : rien à changer dans le code.

### D-346 · Lancer les agents pour les écrans des plateformes (2026-12-25)

**Question posée** : « Les écrans (Go, POINT, Market, Entry) pour tous ces contrats Core : je lance les agents frontend maintenant, par lots, dans des worktrees, sur main ? »

Options présentées :
- **Oui, lancer les agents (Recommandé)** — Exception D-274/D-275 : un agent par front (Go, POINT, Entry admin, Market), chacun dans son worktree, je vérifie leur travail. Rien n'est poussé.
- **Non, le Core d'abord seulement** — Je termine les restes du Core et je rédige le contrat consolidé pour vos équipes front.
- **Seulement Go et Entry** — Ce qui concerne le destinataire et l'administration ; POINT et Market plus tard.

**Réponse** : « Oui, lancer les agents (Recommandé) ».

**Construit et vérifié (2026-12-25, D-343 et D-344)** : (a) `ParcelCodeInTextFilter` masque les six chiffres isolés dans les conversations `PARCEL` (montants et distances suivis d'une unité conservés) ; la réponse au POST du message porte `warning: "CONTENT_MASKED"` pour l'auteur seulement (jamais diffusée ni relue) ; tests `ParcelCodeInTextFilterTest` (3), `ChatServiceTest` (37), `ParcelCodeChatFullStackIT#pickupCodeThroughTheChat`. (b) `GET /api/v1/parcel-codes/couriers/search?relayPointId=&q=` : réservé aux comptoirs ayant `delivery:relay-handoff` sur ce point relais, 3 caractères minimum (`SEARCH_TOO_SHORT`) ou numéro complet, 10 résultats au plus, vue réduite (`userId`, `displayName` avec initiale du nom, `photoUrl`, `availability`) ; livreurs approuvés et actifs seulement ; test `ParcelCodeChatFullStackIT#searchingTheNextCourier`. **Écart** : la note du livreur n'est pas stockée côté gofp (lue de l'acteur), elle n'est donc pas fournie. D-346 : trois agents lancés (Go, POINT, Entry) dans des worktrees `wt/go-recipient-place`, `wt/point-next-courier`, `wt/entry-parcel-rules` ; Market n'a pas de nouveau contrat.

### D-347 · Permissions propres à Link : oui ou non (2026-12-25)

**Question posée** (message libre, après la comparaison avec la page de la plateforme technique) : « Faut-il garder Link en "authentifié suffit" avec la seule administration protégée, ou définir des permissions Link par rôle ? »

Options présentées :
- **Garder « authentifié suffit » (Recommandé)** — Seules l'administration (`gofp-admin:manage`, réservée aux administrateurs) et `delivery:relay-handoff` (déjà déclarée) sont des permissions ; pas de nouvelle validation côté Yowyob ; les données Link (nœuds, annonces) sont déjà publiques dans le réseau.
- **Permissions Link par rôle** — Créer des permissions du type `link-node:read` ou `link-pooling:write`, les déclarer à Yowyob et choisir les rôles porteurs.

**Réponse** : « Garde Link en authentifié suffit, continue le reste ».

**Effet** : aucune permission ni aucun rôle ajouté pour Link ; comparaison du 2026-12-25 avec la page de la plateforme technique : 99 permissions et 15 rôles déjà validés, identiques au catalogue du code, aucun delta à saisir.

### D-348 · Surprise discrète : notifier le destinataire avant la révélation ? (2026-12-25)

**Question posée** : « Mode destinataire "surprise discrète" : le destinataire doit-il être prévenu qu'un colis est arrivé au point relais, ou que le lieu a changé, avant la date de révélation ? »

Options présentées :
- **Silence jusqu'à la révélation (Recommandé)** — Aucune notification au destinataire avant la date de révélation : seuls l'expéditeur et le relais sont informés. C'est le sens d'une surprise ; l'actuel test fait l'inverse et serait corrigé.
- **Prévenir sans détails** — Le destinataire reçoit un message neutre (« un colis vous attend ») sans expéditeur ni contenu : risque de gâcher la surprise.
- **Garder le comportement actuel** — Le destinataire est prévenu comme les autres modes, sauf s'il est marqué silencieux.

**Réponse** : « Silence jusqu'à la révélation (Recommandé) ».

**Construit et vérifié (2026-12-25)** : `RecipientNotificationService.tellSenderAndRecipient` (arrivée au relais, rappels de garde, changement de lieu) n'écrit au destinataire d'une surprise discrète que si `recipientInformedAt` est renseigné ; test `RecipientNotificationServiceTest` corrigé (caché : aucun message ; révélé : un message).

### D-349 · Plafond des devis et renvois de code (2026-12-25)

**Question posée** : « Limiter le nombre de devis de changement de lieu et de renvois de code par utilisateur (chaque devis crée une adresse en base) ? »

Options présentées :
- **Oui, 30 par minute et par utilisateur (Recommandé)** — Même plafond que la recherche de livreur ; au-delà, réponse 429 `RATE_LIMITED`. Évite de remplir la base d'adresses.
- **Oui, plus strict (10 par minute)** — Plus protecteur, mais peut gêner un expéditeur qui essaie plusieurs adresses.
- **Non, pas de limite** — On laisse tel quel ; le risque d'abus reste ouvert.

**Réponse** : « Oui, 30 par minute et par utilisateur (Recommandé) ».

**Construit et vérifié (2026-12-25)** : `PerUserRateLimiter` (fenêtre glissante d'une minute, en mémoire par instance) appliqué à `DestinationChangeService.quote`, `RecipientChangeService.quote` et `RecipientNotificationService.resendDeliveryCode` ; test `PerUserRateLimiterTest` ; 951 tests du module gofp verts.

### D-350 · Comptoir du point relais : fin de garde réelle et rappels programmés par colis déposé · 2026-12-25

**Demande (directive du coordinateur, agent Core) :** le comptoir doit voir, pour chaque colis déposé chez lui, la date de fin de garde réelle et les rappels programmés, sans casser le contrat existant, réservé au propriétaire et au personnel du point, sans contact.

**Décisions prises (aucune question posée, choix techniques à faible risque) :**
1. **Route nouvelle plutôt que champs ajoutés** : `GET /api/relay-deposits/relay-point/{id}/storage` et `GET /api/relay-deposits/mine/storage`. Les routes existantes renvoient le même JSON qu'avant (un front déjà branché qui lit `id`, `status`… ne voit aucune différence) ; la vue enrichie porte le dépôt inchangé dans `deposit` et ajoute les données de garde.
2. **Même garde que la liste des dépôts** : `RelayPointAccessGuard.requireOnPoint(…, relay-point:read)` (propriétaire ou personnel) ; `/mine/storage` ne lit que les points de la personne.
3. **La vérité reste dans delivery-core** : le port gofp `IDeliveryLifecyclePort.CoreDeliveryState` reçoit un composant `reminders` (`firstEarlyReminderAt`, `secondEarlyReminderAt`, nombre de rappels précoces déclenchés, rappel de fin de garde et son envoi), rempli par `DeliveryLifecyclePortAdapter` ; gofp ne dépend pas directement de delivery-core pour cette lecture. La livraison d'un dépôt est retrouvée avec les mêmes clés que le retrait (besoin, annonce, colis).
4. **Un dépôt déjà retiré, ou dont la livraison est illisible, reste listé** avec `storageState = NONE` : une panne du Core ne vide pas la liste du comptoir. Les rappels précoces n'ont pas d'heure d'envoi dans le Core : `sent` seulement.
5. **Aucune opération d'administration nouvelle** (lecture seule du comptoir) : rien à ajouter à la spécification de la plateforme d'administration.

**Vérifié :** voir le commit ; tests unitaires `RelayDepositServiceTest`, `RelayPointAccessControllerTest` et `RelayDepositRetrievalFullStackIT#counterSeesTheEndOfCustodyAndTheReminders`.

### D-351 · Lecture des codes du guichet (`GET /api/relay-handovers/codes`) : effet de bord déclaré, lecture pure, émission explicite (2026-12-25)

Aucune question posée au mainteneur : choix faits en construisant, à confirmer. **Constat** : la lecture créait le code de dépôt ou de sortie à la première demande (`RelayStepCodeService.read` : `INSERT` du code, `DELETE` d'un code ouvert pour un autre relais, remplacement d'une copie illisible). Elle est appelée par le comptoir POINT (`GET`) et par l'envoi d'un code dans le chat (`ParcelCodeService.send`, un `POST`, où l'écriture est normale). **Pourquoi la création est paresseuse** : l'arrivée « attendue » d'un colis à un relais est un état du cœur de livraison (statut + relais choisi), sans événement du module gofp qui pourrait créer le code plus tôt sans nouveau consommateur Kafka ; créer le code à la lecture évite aussi de produire des codes pour des colis qui n'arrivent jamais. **Verdict** : sans fuite (garde `delivery:relay-handoff` sur le point + identité vérifiée, et seulement si l'étape s'applique à ce relais), idempotent (index unique partiel, deux guichets obtiennent le même code), mais un `GET` qui écrit sans le dire est un piège (préchargement, rejeu de proxy). **Correction la moins risquante, contrat des apps conservé** : (a) le `GET` garde par défaut son comportement historique mais le **déclare** (`issuedNow: true` dans la réponse quand l'appel vient de créer un code ; champ ajouté, rien de retiré) ; (b) `GET …&issue=false` est une **lecture pure** (aucune écriture : un code qui n'existe pas encore vaut `null`) ; (c) `POST /api/relay-handovers/codes?relayPointId=&packetId=` est l'**émission explicite**, idempotente, mêmes gardes. Les fronts migrent vers « `POST` pour obtenir/créer, `GET issue=false` pour relire » ; le défaut du `GET` ne sera inversé (`issue=false` par défaut) qu'une fois POINT migré. Écart avec l'option « génération à l'arrivée du colis » : non retenue (voir ci-dessus). Tests : `RelayHandoverControllerWebTest` (8), `RelayHandoverCodesIntegrationTest#peekNeverWrites`, `#peekOfAnotherRelayDeletesNothing`.

### D-352 · Journal détaillé, immuable, de chaque tentative de code de remise (2026-12-25)

Aucune question posée : suite de la limite « ce qui n'est PAS construit » de D-269 (journal par essai). Choix faits en construisant : table `gofp_handover_attempt_journal` (changeset `la1s-001`, déclencheur qui refuse `UPDATE` et `DELETE`, comme le journal des actions d'administration) ; une ligne par vérification passée par `HandoverCodeVerifier` (point unique des cinq étapes) : `occurred_at`, `delivery_id`, `tenant_id`, `step` (`PICKUP`, `DELIVERY`, `RELAY_DEPOSIT`, `RELAY_EXIT`, `RELAY_RETRIEVAL`), `outcome` (`OK`, `WRONG_CODE`, `BLOCKED`), `actor_user_id` (le `sub` de l'appelant, vide s'il n'est pas identifié). **Jamais** le code saisi ni le code attendu. Un code absent n'est pas une tentative : rien n'est écrit (comme pour les compteurs). L'écriture est au mieux (une panne du journal est consignée au serveur et ne change pas le résultat de la vérification). Les noms d'étape sont ceux de `HandoverStep` (dépôt = `RELAY_DEPOSIT`, sortie = `RELAY_EXIT`, retrait du destinataire = `RELAY_RETRIEVAL`). Lecture : `GET /api/v1/admin/handover-alerts/journal` (filtres colis, étape, résultat, personne, période ; permission **existante** `handover:supervise`, aucun rôle : même sujet que les alertes et le déblocage, donc pas de nouvelle permission). Tests : `HandoverCodeVerifierJournalTest` (5), `HandoverAdminControllerWebTest`, `RelayHandoverCodesIntegrationTest#everyCheckIsJournaled`, `#theJournalIsImmutable`.

### D-353 · Validation des décisions par défaut D-280 à D-352 (2026-12-25)

**Question posée** (message libre, après l'explication des décisions prises par défaut) : « Voulez-vous valider les décisions par défaut de l'assistant, de D-280 à D-352 ? » (tout valider, ou donner la liste de celles à changer).

**Réponse** : « je valide tout D-280 à D-352 ».

**Effet** : toutes les entrées D-280 à D-352 marquées « décisions par défaut de l'assistant, à valider » deviennent des décisions confirmées, sans modification de code. Parmi elles : modes de destinataire, 2 tentatives par défaut et 7 jours de conservation, frais dynamique du changement de lieu (D-342) et son réglage administrateur, rappels J+1 et J+4 par plateforme, frais fixe du changement de destinataire seul (D-345), surprise discrète silencieuse jusqu'à la révélation (D-348), plafond de 30 devis par minute (D-349), Link sans permission propre (D-347), routes de fin de garde (D-350), émission explicite des codes et journal des tentatives (D-351, D-352). Tout changement futur sera une nouvelle entrée citant l'ancienne.

### D-354 · Audit complet du Core : périmètre, agents, livrable (2026-12-25)

**Question posée** (après le rapport de recherche préalable) : « Voulez-vous que je lance l'analyse sur tout le Core, avec des agents en parallèle en lecture seule, et que je dépose le rapport dans `docs/architecture/chantiers/` ? » (périmètre : tout le Core ou les modules critiques ; agents en parallèle, dérogation assouplie en décembre ; livrable : fichier versionné en plus de la réponse).

**Réponse** : « Oui, lance l'analyse sur tout le Core avec les agents ».

**Effet** : dix lecteurs en lecture seule (gofp ×2, logistics, identité/fondations, facturation/métier, Link/Market/Agency, assemblage, sécurité transverse, réactif/événements, métier/conformité), rapport de synthèse et annexes dans `docs/architecture/chantiers/audit-core-2026-12-25/`. Aucune correction n'est faite : chaque vague de correction et chaque choix de produit seront soumis au mainteneur (nouvelles entrées). Plan par vagues proposé dans la synthèse §7.

### D-355 · Exécution de toutes les vagues de correction de l'audit (2026-12-25)

**Question posée** : « Voulez-vous que je démarre la vague 0 (fermeture des routes ouvertes) sur la branche en cours, avec des tests d'accès par rôle écrits et exécutés pour chaque route corrigée ? »

**Réponse** : « Traites toutes les vagues maintenant jusqu'à la fin totale d'elle toutes sans exception on reste sur les même branche de travail. Pour la CI dans la vague 2 laisse de côté pour le moment car tout ce qui est déploiement est à la charge du devops Savio. »

**Effet** : les vagues 0 à 4 de `docs/architecture/chantiers/audit-core-2026-12-25/README.md` §7 sont exécutées sur la branche unique `feat/maj-reseau-link-covoiturage-hors-ligne`, sans rien pousser. **Exclus** : la CI (pipeline, `-DskipTests` du build) et tout ce qui relève du déploiement (profil Spring de production, variables d'environnement), laissés au DevOps Savio ; ces points sont consignés pour lui dans la spécification d'administration. Les choix de produit de la vague 4 (durées de conservation, rémunération des relais, rapprochement de caisse, assurance, mobile money…) sont soumis au mainteneur avec propositions et recommandations avant implémentation.


### D-356 · TVA des factures automatiques : le prix convenu est TTC (2026-12-25)

**Question posée** (vague 1 de l'audit, BIL-003) : le prix convenu d'une livraison (celui que le client voit et qui part en séquestre) est-il hors taxe (TVA ajoutée) ou toutes taxes comprises ? Options : prix TTC avec TVA extraite (recommandé), prix HT avec TVA ajoutée, réglage par organisation émettrice. Première réponse du mainteneur : « Expliques bien parce que je ne comprends pas et à ma connaissance même les taxes sont payés par l'utilisateur final (donc le client ici ou simplement celui qui paie pour la livraison). » Explication donnée : la TVA est bien supportée par le client final ; la question porte seulement sur le chiffre affiché, car le Core ajoutait 19,25 % à un prix déjà payé, ce qui faisait une facture supérieure au montant réellement séquestré.

**Réponse** (deuxième question, reformulée) : « Oui, prix TTC (Recommandé) ».

**Effet** : le montant séquestré/encaissé est TTC ; la facture en déduit le HT et la TVA (10 000 = 8 386 HT + 1 614 TVA au taux de 19,25 %), le total de la facture égale le montant payé ; un émetteur non assujetti (livreur indépendant par défaut) n'ajoute aucune TVA. Les rapports lisent la TVA portée par l'événement de facture au lieu de la recalculer.

### D-357 · PDF des factures : produit dans le Core (OpenPDF), stocké par le module média (2026-12-25)

**Question posée** (vague 1 de l'audit, BIL-002) : qui produit le PDF d'une facture, la route appelée aujourd'hui n'existant nulle part ? Options : générer dans le Core avec OpenPDF et stocker via le module média (recommandé), passer par les documents légaux du Kernel, reporter.

**Réponse** : « Générer dans le Core (OpenPDF), stocker via le module média (Recommandé) ».

**Effet** : le PDF (émetteur, NIU, lignes, ventilation de TVA, mentions légales) est produit dans le Core ; la clé n'est enregistrée qu'en cas de succès ; un état « PDF en attente » et une reprise planifiée couvrent l'échec. Aucune opération d'administration nouvelle.

### D-358 · Avoirs et remboursements (vague 4, BIL-007, SEC-018, LMA-M-001) · 2026-12-25

**Question posée** : un avoir peut aujourd'hui être émis sans contrôle d'état, plusieurs fois, sans numéro ni écriture comptable. Quelle règle appliquer ?
- « Un avoir par facture, admin (Recommandé) » — avoir lié à une facture payée, un seul par facture et par motif, plafonné au net de la facture, numéroté en séquence, déclenché par l'administrateur (motif obligatoire, journalisé), écriture comptable de contrepassation ; remboursement du client par le séquestre/portefeuille Kernel quand il y en a un.
- « Avoirs partiels cumulables » — plusieurs avoirs par facture tant que leur total reste ≤ au net ; même numérotation et validation administrateur.
- « Pas d'avoir pour l'instant » — émission bloquée (410) ; seule l'annulation de facture existe.

**Réponse** : « Un avoir par facture, admin (Recommandé) ».

### D-359 · Durées de conservation des données (vague 4, loi 2024/017, MET-M-015, MET-013) · 2026-12-25

**Question posée** : quelles durées retenir (aujourd'hui KYC supprimé 5 ans et photo de profil 2 ans après l'envoi) ?
- « Selon la nature (Recommandé) » — factures et pièces comptables 10 ans ; preuves de livraison et signatures 7 ans ; KYC tant que le compte est actif puis 5 ans après la clôture ; photo de profil jusqu'à l'effacement du compte ; journal d'administration 5 ans ; purge automatique, export et effacement à la demande par l'administrateur.
- « Durées courtes » — tout ramené à 3 ans après la fin de la relation, sauf factures (10 ans).
- « Je les fournis moi-même » — durées données par le juriste ; entre-temps suppression automatique des pièces d'identité et photos désactivée.

**Réponse** : « Selon la nature (Recommandé) ».

### D-360 · Codes promotionnels (vague 4, BIL-010, LMA-M-007) · 2026-12-25

**Question posée** : qui crée les campagnes et comment le code s'applique-t-il ?
- « Admin seulement, 1 usage/client (Recommandé) » — seul l'administrateur crée ; code saisi à la commande Market ; compteur atomique ; un usage par client ; remise plafonnée ; `market-campaign:write` retiré aux prestataires.
- « Admin + prestataires sur leurs offres » — les prestataires créent aussi des campagnes, limitées à leurs offres et à leur charge.
- « Désactiver le code promo » — champ accepté mais ignoré.

**Réponse** : « Admin + prestataires sur leurs offres » (**écart avec la recommandation**).

**Effet attendu** : la remise d'une campagne de prestataire est à la charge du prestataire (la commission de la plateforme n'est pas réduite) ; un prestataire ne crée de campagne que sur ses propres offres ; l'administrateur crée des campagnes de plateforme.

### D-361 · Écarts de caisse et reversement des espèces (vague 4, BIL-M-001, MET-M-010) · 2026-12-25

**Question posée** : quelle règle pour la clôture de caisse d'un livreur ou d'un relais ?
- « Seuil + délai réglables (Recommandé) » — écart = attendu − remis ; sous un seuil réglable (500 XAF par défaut) l'écart est noté ; au-delà, un cas d'argent est ouvert et une dette est créée au nom du livreur ; délai de reversement réglable (48 h par défaut) avec alerte à l'administrateur.
- « Toujours une dette » — tout écart devient une dette.
- « Reporter ».

**Réponse** : « Seuil + délai réglables (Recommandé) ».

### D-362 · Delta de synchronisation hors ligne (vague 4, LOG-018) · 2026-12-25

**Question posée** : comment restreindre le delta, aujourd'hui large à tout le locataire ?
- « Filtrer par périmètre (Recommandé) » — le delta ne renvoie que ce que l'utilisateur peut voir (ses missions, celles de son organisation ou agence, ses profils ; litiges et incidents pour leurs parties ou le personnel habilité) ; permission dédiée.
- « Retirer les types sensibles » ; « Ne pas changer ».

**Réponse** : « Filtrer par périmètre (Recommandé) ».

### D-363 · Agency : gardes et appartenance (vague 4, LMA-021, LMA-022) · 2026-12-25

**Question posée** : que faire des routes Agency sans permission et des litiges/incidents lisibles par identifiant seul (gouvernance Agency intacte) ?
- « Garde + appartenance (Recommandé) » — permission explicite par route, vérification d'appartenance à l'agence dans le service, litiges et incidents filtrés par (locataire, agence, id).
- « Appartenance seulement » ; « Laisser à l'équipe Agency ».

**Réponse** : « Garde + appartenance (Recommandé) ».

### D-364 · Vérification d'identité : portée par la personne (vague 4, IDF-M-004, IDF-001, SEC-009) · 2026-12-25

**Question posée** : trois flux KYC coexistent (profil acteur, identité de la personne, tiers) sans séparation demandeur/valideur. Options : « Séparation + source unique (Recommandé) », « Séparation seulement », « Ne pas changer ».

**Réponse libre** (texte intégral en section 1) : l'identité se vérifie au niveau de la personne (`tnt_user`) ; pour les profils TiiBnTick qui exigent une vérification, on la demande si elle n'est pas déjà faite ; pour les profils qui n'en exigent pas, elle est proposée dans les paramètres pour que la personne puisse quand même se faire vérifier ; à intégrer au mieux avec les décisions déjà prises.

**Interprétation et effet** : cela prolonge D-263 (trois interrupteurs d'administration, vérification volontaire ouverte avec badge) et D-332 (`IDENTITY_REQUIRED` uniforme). La source unique est `tnt_user` ; les dépôts de profil (acteur, tiers) alimentent et consultent cette identité (`PersonIdentityService`) au lieu d'avoir un état propre ; le valideur doit différer de la personne. Pas de nouvelle permission dédiée décidée : le choix « permissions dédiées catalogue/KYC » reste ouvert.

### D-365 · Clés plateforme portant `*` (vague 4, IDF-004) · 2026-12-25

**Première réponse** (texte libre) : « Ici je ne comprends pas quel est le problème qu'on veux résoudre, expliques moi bien ceci et repose ta question. » Explication donnée : les portées d'une clé de backend sont lues comme des permissions d'utilisateur ; `*` passe donc tous les contrôles `@RequirePermission` des chaînes plateforme sans utilisateur transmis.

**Question reposée** : « Garder `*`, cantonner (Recommandé) » ; « Retirer `*` du défaut » ; « Ne pas changer ».

**Réponse** : « Ne pas changer ».

**Effet** : aucun changement de code ; le risque (une clé `*` satisfait tout `@RequirePermission` des chaînes plateforme) est documenté comme accepté dans la spécification d'administration.

### D-366 · Agents pour le reste des vagues 0 à 3, questions de la vague 4 posées d'abord (2026-12-25)

Directive libre du mainteneur (texte intégral en section 1) : des agents terminent ce qui reste des vagues 0 à 3 pendant que l'assistant traite la vague 4. Exception à la règle « pas d'agents » du 2026-11-26, limitée à ce lot (comme D-274/D-275). Conditions retenues : un worktree isolé et une branche temporaire par agent, aucun `mvn install` (les jars de `~/.m2` sont partagés avec le dépôt principal), commits en anglais sans co-auteur, rien poussé, fusion par cherry-pick sur la branche de travail par l'assistant. Ordre pour la vague 4 : toutes les questions d'abord, puis répartition de l'implémentation entre agents.

### D-367 · Rémunération du relais et de l'agence (vague 4, MET-M-004, GOFPM-M-002, MET-010, D-114) · 2026-12-25

**Question posée** : le séquestre ne verse rien aux relais ni aux agences et la pénalité de retard n'est jamais calculée ; quelle règle ?
- « Tarif du relais + part d'agence en % (Recommandé) » — frais de garde = tarif du relais (prix/jour/kg, déjà configuré) après le délai de grâce ; pénalité de retard = pénalité/jour du relais calculée au retrait ; prélevés sur le séquestre et versés au portefeuille de l'organisation du relais ; part d'agence = % réglable par l'administrateur (défaut 10 %) de la course, versée à l'agence ; tableau administrateur des règlements non payés.
- « Garde seulement, pas de part d'agence » — seuls le frais de garde et la pénalité du relais ; l'agence est rémunérée hors Core.
- « Rien pour l'instant » — paramètres sans effet, rémunération hors plateforme, documenté.

**Réponse** : « Tarif du relais + part d'agence en % (Recommandé) »

**Effet** : parts `MERCHANT` du séquestre alimentées (relais, agence), pénalité calculée, réglage administrateur du % d'agence, tableau des règlements non payés ; spécification d'administration mise à jour.

### D-368 · Valeur déclarée, assurance et plafond d'indemnisation (vague 4, MET-M-003) · 2026-12-25

**Question posée** : que construire face à une indemnité fixée librement et un fonds qu'un seul litige peut vider ?
- « Valeur déclarée + plafond (Recommandé) » — champ optionnel `declaredValue` sur le colis ; indemnité plafonnée à min(valeur déclarée, plafond plateforme réglable, 50 000 XAF par défaut) ; au-delà d'un seuil réglable (100 000 XAF par défaut) l'identité vérifiée est exigée (D-262) ; pas de frais d'assurance.
- « Idem + frais d'assurance optionnel » — pourcentage de la valeur déclarée (1 % par défaut) ajouté au prix, levant le plafond jusqu'à la valeur déclarée.
- « Plafond seulement, sans valeur déclarée » — plafond plateforme et solde du fonds, sans nouveau champ.

**Réponse** : « Valeur déclarée + plafond (Recommandé) »

**Effet** : `declaredValue` sur le colis, plafond d'indemnité vérifié dans `CompensationService`, deux seuils réglables par l'administrateur.

### D-369 · Rapprochement Core ↔ Kernel et relevés périodiques (vague 4, BIL-M-005, MET-M-002, BIL-M-004, REA-M-001, GOFP-M-001) · 2026-12-25

**Question posée** : quel niveau de contrôle et de relevé ?
- « Contrôle quotidien + relevé mensuel (Recommandé) » — contrôle quotidien des séquestres, règlements et recharges, un cas d'argent par écart, alerte à l'administrateur ; relevé mensuel par relais/agence/livreur construit sur les règlements, export CSV/PDF, consultable par l'intéressé ; relance automatique des règlements non payés après 7 jours.
- « Contrôle quotidien seulement » — contrôle et alerte, sans relevé ni lot de paiement.
- « Reporter » — pas de rapprochement automatique.

**Réponse** : « Contrôle quotidien + relevé mensuel (Recommandé) »

**Effet** : tâche planifiée verrouillée, relevés, relance des règlements non payés ; écrans d'administration à prévoir.

### D-370 · Mobile money MTN/Orange (vague 4, BIL-M-002, MET-M-008) · 2026-12-25

**Question posée** : le Core ne suit pas les recharges de bout en bout ; que faire ?
- « Suivi d'état des recharges (Recommandé) » — états initiée, en attente, réussie, échouée, expirée (30 min), visibles de l'utilisateur et de l'administrateur, cas d'argent si une recharge reste en attente trop longtemps ; comparaison opérateur hors Core.
- « Laisser entièrement au Kernel » — aucun suivi dans le Core (décision actuelle).
- « Suivi + rapprochement opérateur » — plus l'import d'un relevé opérateur CSV par l'administrateur.

**Réponse** : « Laisser entièrement au Kernel »

**Effet** : **écart avec la recommandation** : rien à construire ; les recharges restent entièrement gérées par le Kernel.

### D-371 · Preuve de livraison (vague 4, MET-M-001, GOFPM-M-004, LOG-M-001, LOG-M-003) · 2026-12-25

**Question posée** : la photo/signature/GPS ne sont pas conservées dans le Core ; que construire ?
- « Table de preuves + lecture élargie (Recommandé) » — preuves conservées dans le Core (photo, signature, empreinte, position GPS du livreur à la remise, auteur, heure), lisibles par l'expéditeur, le destinataire, le livreur et le personnel de litige/support ; gel automatique tant qu'un litige est ouvert ; preuve non obligatoire par défaut, interrupteur administrateur pour l'exiger (défaut désactivé).
- « Idem et preuve obligatoire » — photo OU signature obligatoire pour clôturer, pour tous dès maintenant.
- « Ne pas changer » — meilleur effort ancré, pas de conservation dans le Core.

**Réponse** : « Table de preuves + lecture élargie (Recommandé) »

**Effet** : table `delivery_proofs`, lecture élargie, gel lié aux litiges (voir D-359 pour la durée : 7 ans), interrupteur administrateur.

### D-372 · Market : argent d'une commande (vague 4, LMA-M-001, LMA-M-002, LMA-M-004, LMA-M-008) · 2026-12-25

**Question posée** : jusqu'où aller (aucun remboursement, séquestre, commission ni résolution de litige aujourd'hui) ?
- « Séquestre + commission + remboursement (Recommandé) » — séquestre à la validation du devis ; à la réception confirmée, commission de plateforme (taux réglable, 10 % par défaut) retenue et reste versé au prestataire ; remboursement demandé avant livraison, décidé par le prestataire puis par l'administrateur en cas de désaccord (litige dans le module commun) ; retour/réexpédition non construits.
- « Commission seulement » — pas de séquestre ; commission calculée et facturée.
- « Reporter le Market argent » — commandes sans argent géré par le Core.

**Réponse** : « Séquestre + commission + remboursement (Recommandé) »

**Effet** : saga séquestre/versement/remboursement avec le portefeuille Kernel ; taux de commission réglable ; retour/réexpédition (LMA-M-008) hors périmètre.

### D-373 · Contre-remboursement et frais d'annulation (vague 4, MET-M-011, MET-M-005) · 2026-12-25

**Question posée** : aucun encaissement du prix de la marchandise ; annulation tout ou rien ; que faire ?
- « Contre-remboursement plafonné + frais d'annulation (Recommandé) » — montant à collecter sur la livraison (plafond réglable 200 000 XAF, identité vérifiée exigée), reversé à l'expéditeur après la clôture de caisse ; annulation après collecte : frais réglable (20 % du prix par défaut, jamais plus que le dû au livreur).
- « Contre-remboursement seulement » — sans plafond propre ; annulation tout ou rien.
- « Reporter » — ni l'un ni l'autre.

**Réponse** : « Contre-remboursement plafonné + frais d'annulation (Recommandé) »

**Effet** : montant à collecter sur la livraison, part `MERCHANT` = expéditeur, plafond et frais réglables par l'administrateur.

### D-374 · Horaires des relais et plafond de notifications de matching (vague 4, MET-M-007, GOFP-M-003) · 2026-12-25

**Question posée** : horaires non appliqués, notifications de matching non plafonnées ; que faire ?
- « Appliquer les deux (Recommandé) » — dépôt/retrait hors horaires ou un jour de fermeture refusé avec la prochaine ouverture, le personnel peut passer outre avec motif ; matching : au plus 10 livreurs (réglable) par offre, les mieux classés d'abord.
- « Horaires seulement » — pas de plafond de notifications.
- « Ne pas changer » — horaires informatifs, tous les candidats notifiés.

**Réponse** : « Appliquer les deux (Recommandé) »

**Effet** : horaires et fermetures appliqués, plafond de notifications réglable.

### D-375 · Droits des personnes, loi 2024/017 : export et effacement (vague 4, MET-M-016, MET-M-017, BOOT-M-001, IDF-M-001) · 2026-12-25

**Question posée** : qui déclenche l'export et l'effacement ?
- « Demande de la personne, validation admin (Recommandé) » — la personne demande dans ses paramètres un export (JSON : profil, livraisons, factures, adresses, consentements) ou l'effacement ; l'administrateur valide ou refuse avec motif (obligation de conservation, litige ouvert) ; l'effacement anonymise ce qui doit être conservé (factures, journal) et supprime le reste ; délai de 30 jours suivi avec alerte.
- « Administrateur seulement » — pas de libre-service ; l'administrateur lance l'export ou l'effacement.
- « Export seulement » — export en libre-service, effacement manuel documenté.

**Réponse** : « Demande de la personne, validation admin (Recommandé) »

**Effet** : demandes de droits dans les paramètres, file d'administration, délai de 30 jours ; durées de conservation : D-359.

### D-376 · Traçabilité des accès aux données sensibles et registre des traitements (vague 4, MET-M-014, MET-M-018, SEC-M-002) · 2026-12-25

**Question posée** : aucune trace de qui lit les pièces d'identité, contacts, preuves ; aucun registre ; que faire ?
- « Journal des lectures sensibles + registre (Recommandé) » — chaque lecture par le personnel d'une pièce d'identité, d'un contact de destinataire ou d'une preuve écrit une ligne dans un journal d'accès immuable consultable par l'administrateur ; registre des traitements rédigé dans les docs pour le DPO.
- « Registre documenté seulement » — pas de journal des lectures.
- « Ne pas changer » — ni journal ni registre.

**Réponse** : « Journal des lectures sensibles + registre (Recommandé) »

**Effet** : journal d'accès immuable (même mécanisme que le journal d'administration), registre des traitements dans `docs/`.

### D-377 · Conditions d'utilisation : version exigée (vague 4, MET-011, MET-M-019) · 2026-12-25

**Question posée** : faut-il obliger à accepter la dernière version avant d'agir ?
- « Dernière version exigée à la 1re action sensible (Recommandé) » — l'administrateur publie la version courante ; avant de créer un colis, prendre une livraison, retirer de l'argent ou exploiter un relais, la personne doit avoir accepté cette version (403 `TERMS_REQUIRED` avec la version attendue) ; consulter et se connecter restent libres.
- « Enregistrer seulement » — version et date sans blocage ; l'administrateur voit combien sont à jour.
- « Exiger à la connexion » — toute action refusée tant que la dernière version n'est pas acceptée.

**Réponse** : « Dernière version exigée à la 1re action sensible (Recommandé) »

**Effet** : réglage administrateur de la version courante, contrôle `TERMS_REQUIRED` sur les actions sensibles ; route d'acceptation déjà construite (`POST /api/v1/users/me/terms`).

### D-378 · Journal d'administration en cas de panne (vague 4, IDF-010) · 2026-12-25

**Question posée** : l'action d'administration doit-elle aboutir si le journal ne peut pas être écrit ?
- « Refuser l'action (Recommandé) » — les actions sensibles (sanction, résolution de cas d'argent, avoir, décision d'identité) échouent en 503 si la ligne de journal ne peut pas être écrite ; les actions anodines restent tolérantes.
- « Continuer et alerter » — l'action aboutit, erreur journalisée, alerte à l'administrateur.
- « Ne pas changer » — l'action aboutit, erreur journalisée.

**Réponse** : « Refuser l'action (Recommandé) »

**Effet** : contrôle d'écriture du journal avant effet pour les actions sensibles.

### D-379 · Point relais plein (vague 4, REA-009) · 2026-12-25

**Question posée** : que faire quand la capacité déclarée est atteinte ?
- « Refuser avec un relais voisin proposé (Recommandé) » — au-delà de 100 %, dépôt refusé (409 `RELAY_FULL`) avec les relais proches ayant de la place ; le personnel peut forcer avec motif (journalisé) ; alerte à 90 %.
- « Accepter mais alerter » — dépôt possible, alertes à 90 % et 100 %.
- « Ne pas changer » — taux affiché seulement.

**Réponse** : « Refuser avec un relais voisin proposé (Recommandé) »

**Effet** : refus `RELAY_FULL`, suggestion de relais voisins, forçage avec motif.

### D-380 · Publication des événements critiques (vague 4, REA-004) · 2026-12-25

**Question posée** : quelle stratégie contre les événements publiés avant la validation en base ?
- « Boîte d'envoi transactionnelle (Recommandé) » — événement écrit dans la même transaction que le changement (outbox) et envoyé ensuite, pour colis, livraison, séquestre, facture ; chantier module par module.
- « Publier après validation » — publication après commit ; plus simple, perte possible si arrêt entre-temps.
- « Ne pas changer » — comportement actuel documenté.

**Réponse** : « Boîte d'envoi transactionnelle (Recommandé) »

**Effet** : outbox transactionnelle pour les agrégats critiques, avec tests ; chantier long à répartir.

### D-381 · Facture multi-pays et quantités du stock (vague 4, BIL-M-006, BIL-024) · 2026-12-25

**Première réponse** (texte libre, section 1) : TiiBnTick vise l'Afrique au minimum, figer le Cameroun est un problème de vision du produit. Constat vérifié : `TaxLine` code en dur la TVA du Cameroun (19,25 %).

**Question reposée** : comment gérer mentions légales, TVA et arrondi sans figer le Cameroun ?
- « Profil légal par pays, réglable (Recommandé) » — table de profils par pays (code pays, intitulé de l'identifiant fiscal NIU/IFU/NIF…, taux de TVA et libellés, décimales de la devise, mentions de pied de facture, devise par défaut), modifiable par l'administrateur sans déploiement ; amorcée avec le Cameroun (19,25 %, XAF) et les autres pays XAF/XOF à valeurs à confirmer ; un pays sans profil facture sans TVA et le signale ; PDF lit le profil du pays de l'émetteur ; arrondi au total selon les décimales de la devise ; quantités du stock en NUMERIC (changeset additif).
- « Profil légal par pays, sans amorçage » — même mécanisme, aucune valeur préremplie.
- « Ne rien changer pour l'instant » — `TaxLine` garde son calcul (Cameroun seulement).

**Réponse** : « Profil légal par pays, réglable (Recommandé) ».

**Effet** : table de profils légaux administrable (écran d'administration à prévoir), `TaxLine` et le PDF lisent le profil au lieu de constantes, valeurs d'amorçage à faire confirmer par la comptabilité de chaque pays avant production, quantités du stock en NUMERIC.

### D-382 · Proxy RH et documents hérités du Kernel (vague 4, BOOT-011, BIL-025, SEC-012) · 2026-12-25

**Première réponse** (texte libre, section 1) : le mainteneur voulait la première proposition mais objecte que les RH sont fournies et gérées par le Kernel, donc que créer des permissions `hrm` dans TiiBnTick serait redondant.

**Question reposée** : l'autorisation vivant dans le Kernel, que faire côté Core ?
- « Pas de permissions hrm:*, durcir le relais (Recommandé) » — aucune permission TiiBnTick ; le Core refuse toute requête sans jeton utilisateur (jamais d'appel avec la seule identité de service), valide les identifiants de chemin (UUID, pas de `..`), plafonne taille et délai ; un test avec faux Kernel prouve la propagation du jeton ; demande à Savio de confirmer la matrice d'accès RH du Kernel.
- « Permissions hrm:* quand même » — double verrou local, script Yowyob régénéré.
- « Désactiver le relais RH » — routes fermées (410).

**Réponse** : « Pas de permissions hrm:*, durcir le relais (Recommandé) ».

**Effet** : aucune nouvelle permission. Pour la vérification de l'émetteur et de l'audience du jeton (SEC-012), décision par défaut de l'assistant, non posée séparément : contrôle piloté par la configuration, livré désactivé, à activer par le DevOps après confirmation des valeurs par Savio.

### D-383 · Market : trois petits manques (vague 4, LMA-M-003, LMA-M-005, LMA-M-006) · 2026-12-25

**Question posée** : lesquels construire ?
- « Les trois (Recommandé) » — confirmation de réception par le client (photo optionnelle) qui déclenche le versement ; recherche d'offres par service, zone, prix, note, tri stable et pagination ; expiration automatique des devis (tâche planifiée verrouillée, 7 jours par défaut) avec notifications.
- « Expiration des devis seulement » ; « Aucun des trois ».

**Réponse** : « Les trois (Recommandé) ».

### D-384 · Pilotage de la plateforme (vague 4, MET-M-009, MET-M-020, MET-M-013) · 2026-12-25

**Question posée** : que construire côté Core pour la plateforme d'administration ?
- « Indicateurs + exports CSV (Recommandé) » — route d'indicateurs (ponctualité, taux d'échec, volume, chiffre d'affaires, espèces dues, cas d'argent ouverts, demandes d'effacement en attente) par période et organisation ; exports CSV des factures, avoirs et règlements ; support : boîte de réception existante sans nouveau flux de médiation.
- « Indicateurs seulement » ; « Reporter ».

**Réponse** : « Indicateurs + exports CSV (Recommandé) ».

### D-385 · Déconnexion réelle et clés de backend (vague 4, IDF-M-002, IDF-M-003) · 2026-12-25

**Première réponse** (texte libre, section 1) : « Expliques bien ceci et repose la question parce que je ne comprends !! Et quel problème veux t on résoudre ? ». Explication donnée : aujourd'hui la déconnexion Go ne fait que valider le jeton, qui reste utilisable jusqu'à son expiration si le téléphone ou le jeton fuit ; une clé de backend vaut pour tous les locataires et ressources, sans expiration ni adresse imposée.

**Question reposée** :
- « Déconnexion réelle seulement (Recommandé) » — la déconnexion annule la session auprès du Kernel et vide les droits en cache de la personne ; les clés ne changent pas.
- « Déconnexion + durcissement des clés » — expiration par défaut de 1 an, adresses IP autorisées optionnelles, alerte sur clé inutilisée depuis 90 jours.
- « Ne pas changer ».

**Réponse** : « Déconnexion réelle seulement (Recommandé) ».

### D-387 · Messages à jour pour le dev mobile/BFF et nouveau dossier pour le dev Agency (2026-12-25)

Directive libre du mainteneur (texte intégral en section 1). Choix de l'assistant : les deux documents sont rédigés **après** la fusion des lots en cours (agents des vagues 0 à 4), car les changements de contrat (routes, champs, codes HTTP, refus) ne sont connus qu'à ce moment ; ils sont alimentés par les rapports des agents (points (a) besoins d'administration, (b) changements de contrat, (c) décisions par défaut). Emplacements : `echanges-mobile-bff/` (existant, un message daté de plus) et `echanges-agency/` (nouveau dossier au même niveau, à côté de `echanges-core-admin/`). Aucun secret, aucun nom de personne hors des fichiers existants.

### D-388 · Décisions par défaut prises par les agents des vagues 0 à 4 (2026-12-25)

Aucune question posée : ce sont des choix par défaut faits pendant l'implémentation (rapports des huit agents du lot D-366), consignés ici pour que le mainteneur puisse les contredire. Un renversement serait une nouvelle entrée citant celle-ci.

**Argent (D-361, D-367, D-369, D-373)**
- Les six réglages d'argent (seuil d'écart de caisse, délai de remise, part d'agence, plafond du contre-remboursement, frais d'annulation, rappel des impayés) sont dans `administration.tnt_platform_options` (cache 20 s ; défauts si la lecture échoue). Route `GET|PUT /api/v1/admin/money-rules`, journal `PLATFORM_MONEY_RULES_CHANGED`.
- Le contre-remboursement a sa propre table (`delivery_id` est unique dans `wallet_cash_collections`).
- Annulation après collecte : le séquestre est remboursé **en entier** (limite du Kernel) ; l'expéditeur reçoit une **dette** `CANCELLATION_FEE` (20 % du prix, jamais plus que la part du livreur) et un cas d'argent `CANCELLATION_FEE_PAYOUT` pour que l'administrateur paie le livreur à la main.
- Frais de garde et pénalité de retard du relais : réglés **au retrait** (espèces → collecté, sinon règlement impayé), non prélevés sur le séquestre (le Kernel ne permet pas d'ajouter une part après la retenue).
- Part d'agence fixée à la création de l'intention de paiement ; sans agence ou sans portefeuille → pas de part, jamais de refus de livraison. Hypothèse à confirmer : `agency_hr.deliverers.agency_id` est l'organisation Kernel propriétaire du portefeuille.
- Relances d'impayés et alertes de caisse : **pas de notification utilisateur** (cas d'argent + journaux) tant que les gabarits `notify.wallet.*` n'ont pas leurs graines i18n.
- Une facture ne se marque payée qu'avec une référence et le montant exact du net. Actions manuelles d'argent (règlement de séquestre, affectation/passage en perte de dette) : motif d'au moins 10 caractères ; sans journal disponible, refus 503.
- Montants arrondis à l'unité de la devise (XAF sans décimale). Rapports comptables locaux (`/trial-balance`, `/income-statement`, `/balance-sheet`) : 410, le Kernel n'a pas d'endpoint de balance.

**Livraison, relais, colis (D-368, D-371, D-374, D-379)**
- Table des preuves nommée `tnt_delivery_proofs` (une preuve par livraison, la première clôture gagne). Retrait au comptoir par code du destinataire : exempté de l'interrupteur « preuve obligatoire » ; rétention 7 ans (`tnt.delivery.proof.retention-days`).
- Réglages d'exploitation (preuve obligatoire, plafond de notifications, plafond d'indemnité, seuil d'identité, devise `XAF`) dans `tnt_platform_options` ; route `GET|PUT /api/v1/admin/delivery-ops-rules` (permission existante `platform-options:parcel-rules-manage`).
- Un relais sans horaires déclarés est toujours ouvert ; un jour férié de plateforme ne ferme que les relais qui ont déclaré des horaires ; fuseau obligatoire avec des horaires (aucun défaut camerounais). Les anciens horaires descriptifs de Go ne sont pas migrés.
- Capacité de relais nulle ou non déclarée : non limitée. Forçage d'un relais plein : Agency seulement (Go : non fait, risque de dérive du compteur). Alerte à 90 % : Agency seulement.

**Accès, identité, sécurité (D-362, D-363, D-364, D-378, D-382, D-385)**
- Clés de portée de la synchronisation : `u:`, `o:`, `a:`, `s:<TYPE>:o|a:<id>`, `perm:announcement:respond`, `*` ; une ligne sans clé n'est visible que du personnel habilité.
- Agency : garde au contrôleur quand la méthode est aussi appelée par un consommateur Kafka ; permissions par route listées dans l'annexe `v4-acces-identite-securite.md` ; `getByReference` (suivi d'une demande) reste public avec une vue masquée.
- KYC : une personne déjà vérifiée n'est jamais dé-vérifiée par un profil ; pas de validation automatique d'un profil quand la personne est déjà vérifiée ; la vérification volontaire passe par le dépôt existant.
- Relais RH/documents hérités : alphabet de chemin restreint plutôt que typage UUID des 164 variables de chemin ; corps ≤ 1 Mio (413), délai 20 s (504). Contrôle `iss`/`aud` livré désactivé.
- Journal d'administration obligatoire (503 sinon) pour sanctions, décisions d'identité, avoirs et résolution de cas d'argent ; le journal est écrit avant l'effet (pas de ligne compensatoire en cas d'échec de l'effet).
- Déconnexion Go : caches vidés d'abord, puis révocation Kernel ; refus du Kernel → 502.

**Produits (Link, Market, Go, Agency)**
- Campagne Market : le créateur est l'appelant ; balayage d'expiration des devis toutes les 10 min (`tnt.market.quote-expiry.*`).
- Canal hors-ligne : opération rejetée (`OFFLINE_CALLER_MISMATCH`) si l'utilisateur de l'opération diffère du contexte de sécurité.
- Limiteur unique (Redis avec repli mémoire, `tnt.rate-limit.store`) : 30/min inchangé pour Link et Go ; ouvert en cas de panne Redis, avec un log ERROR. Passerelle plateforme : 20/min routes sensibles, 60/min routes à identifiants, 20 rejets de clé/min → 429 (`tnt.platform-gateway.rate-limit.*`).
- Client Agency : 3 s de connexion, 30 s de réponse, pas de coupe-circuit ; politique sans jumeau Core activée localement ; index uniques facture/commission créés seulement s'il n'existe aucun doublon.
- WebSocket : trame > 64 Kio ou > 50 trames/s ou invalide → fermeture.

**Qualité**
- Règles d'architecture « application ↛ adapter.out » et « pas de blocage en production » figées par baseline ; règles « domaine ↛ adapters » et « pas de cycle entre modules » démarrent à zéro violation.
- Surcharges de versions contredisant le BOM Boot 4.0.6 supprimées ; `spring-boot-starter-aop`, `spring-security-test`, Testcontainers gardés hors BOM (indisponibles hors ligne / API 1.x).

### D-389 · Alignement des frontends sur les vagues 0 à 4, fin des agents (2026-12-25)

Directive libre du mainteneur (texte intégral en section 1). Elle révoque l'exception D-366 : **plus aucun agent** n'est lancé ; les huit lots d'agents étaient tous fusionnés et leurs worktrees supprimés. Le reste de la vague 4 (D-359, D-375, D-376, D-380, D-381, D-384) et le suivi du test instable `MarketMoneyFullStackIT` sont faits directement par l'assistant. Les frontends Go (`TiiBnTick-Go-Freelance-Frontend`), POINT (`TiiBnTick-RelayPoint-Frontend`), Entry (`TiiBnTick-Entry-Frontend`) et Market (`TiiBnTick-Market-Frontend`) sont relus contre les ruptures de contrat des messages `echanges-mobile-bff/message-core-2026-12-25-vagues-audit-et-vague-4.md` et `echanges-agency/…` puis corrigés sur `main`, sans rien pousser (D-271).

### D-390 · Fin complète des restes, par l'assistant seul (2026-12-25)

Directive libre du mainteneur (citée en §1) : tout mener à terme sans agent. Ordre suivi : (1) vérifier dans le Core les deux hypothèses faites côté Market (état `CONFIRMED` requis pour retenir le prix ; forme du code de séquestre) ; (2) restes des frontends ; (3) relance des ITs full-stack du Core et contrôle des mots interdits dans les fichiers suivis et l'historique ; (4) les six fonctions de la vague 4 — D-381, D-384, D-375, D-376, D-359, puis D-380 (outbox) seul à la fin. Aucune question posée pour l'instant : les choix de conception déjà validés (D-358 à D-385) s'appliquent.

### D-391 · Ordre d'exécution des restes : Core, puis Go, puis POINT, puis le reste (2026-12-30)

Directive libre du mainteneur (citée en §1) : aucun agent pour le moment ; l'assistant termine seul tout ce qui restait, avec la priorité suivante : (1) le Core (fonctions de la vague 4 restantes, route `from-quote` avec code promo, relance des ITs full-stack, vérifications) ; (2) le frontend Go ; (3) le frontend POINT ; (4) le reste (Entry, Market, Link). Confirme D-389 et D-390, ne les remplace pas. Aucune question posée au mainteneur.

### D-392 · D-381 construit : profils légaux par pays et stock en NUMERIC (2026-12-30)

Application de D-381 (réponse « Profil légal par pays, réglable ») : table `tnt_legal_profiles` amorcée (Cameroun confirmé 19,25 %, autres pays `confirmed = false`), routes d'administration `/api/v1/admin/legal-profiles` (permission existante `admin:settings`, motif obligatoire, aucune nouvelle permission), `TaxLine` et facture lisant le profil, PDF avec le pied du pays, pays sans profil facturé sans TVA et signalé (code `NO-PROFILE`, avertissement dans les journaux), quantités du stock en `NUMERIC(18,3)` (changeset additif 003 de l'inventaire). Les anciennes fabriques `TaxLine.vatCameroon/vatNigeria/vatKenya/forCountry` sont conservées pour les appelants sans profil. Aucune question posée au mainteneur.

### D-393 · D-384 construit : indicateurs et exports CSV (2026-12-30)

Application de D-384 (réponse « Indicateurs + exports CSV ») dans `tnt-billing-report` : `GET /api/v1/admin/indicators` (`report:read`) et `GET /api/v1/admin/exports/{invoices,credit-notes,settlements}.csv` (`report:export`), permissions existantes, aucune nouvelle. Les demandes d'effacement en attente seront ajoutées aux indicateurs avec D-375. Aucune question posée au mainteneur.

### D-394 · D-375 construit : demandes d'export et d'effacement (2026-12-30)

Application de D-375 (réponse « Demande de la personne, validation admin ») dans `tnt-actor-core` : file de demandes avec échéance de 30 jours, décision de l'administrateur avec motif, export JSON de ce que le Core détient, effacement de ce que le Core peut supprimer (le reste est dit dans le résultat). Permissions existantes `user:read` et `user:sanction` (aucune nouvelle). **Limite assumée** : seuls le registre des personnes, les messages au support, la langue, les appareils et les fichiers sont parcourus ; les profils des produits (Go, Agency, Point relais), les adresses et le compte du Kernel restent à traiter module par module. Aucune question posée au mainteneur.

### D-395 · D-376 construit : journal des lectures sensibles et registre des traitements (2026-12-30)

Application de D-376 (réponse « Journal des lectures sensibles + registre ») : les lectures sensibles du personnel sont écrites dans le journal d'administration immuable existant (aucun second journal, aucune nouvelle permission) ; registre des traitements dans `docs/registre-des-traitements.md`. Trois lectures tracées ; le téléphone du destinataire et les profils métier restent à tracer. Aucune question posée au mainteneur.

### D-396 · D-359 construit : purges de rétention (2026-12-30)

Application de D-359 : `RetentionPurgeService` (module d'administration) supprime chaque jour (04:15, un seul nœud grâce à ShedLock) les avoirs et factures émis il y a plus de 10 ans (une facture citée par un avoir plus jeune est gardée) et les pièces d'identité décidées il y a plus de 5 ans ; chaque passage qui supprime quelque chose écrit une ligne `RETENTION_PURGE` dans le journal d'administration sous l'identité système. Les preuves de livraison gardent leur propre tâche (7 ans, preuves gelées gardées). Le journal d'administration n'est **jamais** purgé par l'application (déclencheur d'immuabilité) : ses 5 ans sont un minimum, l'archivage est une opération de base de données. Interprétation du KYC « actif + 5 ans » : 5 ans après la dernière décision. Durées réglables : `tnt.retention.invoices-years`, `tnt.retention.kyc-years`, `tnt.retention.cron`. Aucune question posée.

### D-397 · Autorisation de pousser et de fusionner le Core dans main (2026-12-30)

Directives du mainteneur : « Fais tout ce qu'il faut sur les différents dépôts avant D-380 du core puis fais les push en ligne afin que les déploiement automatique se lance pour les dépôt qui l'ont […] » puis « Fais ce qu'il faut afin de pouvoir déployer une version fonctionnelle du core avant de continuer avec D-380. Le dépôt du core a le déploiement automatique donc il suffira de faire le merge sur la branche main pour que le déploiement reparte !! ». Levée de D-271 pour cette opération : fusion de la branche de travail dans `main` et poussée sur GitHub, sans forçage ; les frontends sont poussés sur leur `main`.


### D-398 · Carte en 502 « HTTP 431 » : jeton trop volumineux pour MAAS (2026-12-30)

Constat du mainteneur (journaux locaux de Go et de POINT, `Service cartographique : HTTP 431`, alors que la carte fonctionnait avant). Mesure faite contre `map.yowyob.com` avec les identifiants du client Kernel et un jeton factice : une valeur `Authorization` de 7 500 caractères passe (200), 7 700 est refusée (431) ; sans identifiants client, le 401 arrive avant la limite, d'où un seuil qui n'est visible qu'avec eux. MAAS plafonne donc l'en-tête à environ 8 Ko au total (le Kernel, lui, accepte 48 Ko, cf. `max-http-request-header-size`). Le Core transmet à MAAS le jeton de l'utilisateur tel quel (`MaasMapsAdapter`, `MaasGatewayAdapter`) : le jeton d'un propriétaire d'organisation porte les permissions de tous les services souscrits et dépasse ce seuil (hypothèse la plus probable : il a grossi avec la déclaration des 99 permissions et 15 rôles du 2026-12-23 ; la taille réelle du jeton n'a pas pu être lue). Fait : le 431 est désormais nommé dans le message d'erreur (« jeton de connexion trop volumineux pour le service cartographique ») au lieu de « HTTP 431 » ; test `MapsFullStackIT.oversizedTokenIsExplained`.

Question posée au mainteneur : (A) demander à l'équipe MAAS de relever la limite d'en-tête à l'alignement du Kernel (48 Ko), solution propre, hors de notre dépôt ; (B) en attendant, que le Core appelle MAAS avec le jeton du compte de service `tnt-service` quand le jeton de l'utilisateur dépasse ~7 Ko (petit jeton, mais MAAS ne verrait plus l'utilisateur ni son locataire : cache par locataire et traçabilité à vérifier avec l'équipe MAAS). Recommandation : A ; B seulement si A tarde. Réponse en attente.

### D-399 · Annonce créée en mode Go enregistrée en « Freelancer (devis) » (2026-12-30)

Constat du mainteneur : « J'ai mis mon annonce avec le mode Go (prix fixe) mais il est enregistré avec le mode Freelancer (devis) ». Cause établie : l'écran d'envoi promet pour Go « Prix fixé par la grille TiiBnTick… Pas de négociation » (`send.mode.go.*`), mais le Core publie tout besoin Go en annonce `QUOTE_REQUEST` sans montant (`NeedAnnouncementService.publishFor`, lot du 2026-11-12 : « le prix vient des réponses des livreurs »), et l'écran déduit le mode affiché du seul `pricingMode` : une annonce Go s'affiche donc « Freelancer ». Le prix de grille n'existe que par livreur et par véhicule (`platformPriceForCourier`), à titre indicatif, conformément à D-051 (« le prix fixé automatiquement par TiiBnTick n'est pas définitif, un livreur peut le redéfinir »). Le texte de l'écran et le comportement du Core se contredisent : ce n'est pas un défaut d'affichage seul.

Question posée au mainteneur : que doit être une annonce Go ?

- **A. Garder le Core, corriger l'écran** : Go = besoin publié en demande de devis, prix de grille indicatif que le livreur peut redéfinir (D-051) ; l'écran affiche « Go » pour toute annonce issue d'un besoin (le Core expose l'origine) et son texte cesse de promettre « prix fixe, pas de négociation ».
- **B. Rendre Go réellement à prix fixe** : le Core calcule le prix de grille à la création (véhicule exigé, sinon moto), publie en `FIXED_PRICE` avec ce montant, les livreurs proches répondent « partant » sans proposer de prix ; conséquences à accepter : séquestre à la publication, prix non redéfinissable par le livreur (D-051 à amender), refus de publication si le prix de grille est inconnu.

Réponse en attente.

**Réponse de l'utilisateur (D-399, 2026-12-30) :** « B. Go réellement à prix fixe » : le Core calcule le prix de grille à la création du besoin et publie l'annonce en `FIXED_PRICE` ; les livreurs répondent « partant » ; D-051 est amendée pour le seul mode Go (le livreur ne redéfinit pas le prix d'une annonce Go).

**Suite de D-398 (2026-12-30, mesures).** Le jeton du compte du mainteneur (sans organisation ni agence) fait 10 651 caractères : 278 permissions (7 675 caractères) viennent du rôle `ROLE_OWNER#TENANT` et couvrent tous les services Yowyob (RH 106, newsletter 32, formation 28, etc.), pas seulement TiiBnTick ; l'absence d'organisation ne change donc rien, et tout propriétaire de son espace dépasse la limite de MAAS (~7,6 Ko). Constat déterminant : MAAS **n'utilise pas** ce jeton pour authentifier — avec `X-Client-Id` et `X-Api-Key` seuls, ou avec un jeton quelconque, `places`, `geocode`, `tiles/styles`, `moderation` répondent 200 ; sans identifiants client, 401. Décision d'exécution (l'option B du compte de service n'est plus nécessaire) : le Core ne transmet plus à MAAS un jeton de plus de 6 000 caractères ; l'appelant reste authentifié par le Core (401 sans jeton), l'appel sortant part avec les identifiants du client seuls. Option A (relever la limite de MAAS) reste utile mais n'est plus bloquante. Test `MapsFullStackIT.oversizedTokenIsNotForwarded`.

### D-400 · D-380 construit : l'envoi Kafka suit le commit de la transaction métier (2026-12-30)

Aucune question posée : mise en œuvre de la réponse « Boîte d'envoi transactionnelle (Recommandé) » de D-380, à la demande « traite absolument tout ce qui reste ».

**Constat** : `EventPublisherService.publish` enregistrait l'enveloppe puis envoyait à Kafka **dans** la transaction de l'appelant ; un retour en arrière métier laissait donc partir un événement pour une écriture qui n'avait pas eu lieu. Le relais (`OutboxRelayService`) reprenait déjà tout ce qui n'était pas PUBLISHED (FAILED, PENDING trop ancien, RETRYING abandonné).

**Fait** : l'enveloppe est écrite dans la transaction de l'appelant (statut PENDING) et l'envoi est enregistré comme action « après commit » de cette transaction ; sans transaction, il part tout de suite comme avant. Un retour en arrière n'envoie rien ; un arrêt entre le commit et l'envoi laisse une ligne PENDING que le relais envoie après `pending-grace`. Même mécanisme pour `publishAll`. Tests : `EventPublisherAfterCommitTest` (commit puis envoi, retour en arrière sans envoi, lot en ordre) ; 78 tests du module ; ITs `TntApplicationFullStackIT` 7, `TiiBnTickApplicationIntegrationTest` 1, `ParcelCodeChatFullStackIT` 14, `CourierReplacementFullStackIT` 1, `RelayDepositRetrievalFullStackIT` 8, `MarketMoneyFullStackIT` 10, `MoneyFlowsFullStackIT` 6, `CreditNoteFullStackIT` 1.

**Reste** : les publieurs Kafka directs hors du noyau d'événements (stock, produit, route, temps réel, rôles/audit) n'ont pas été migrés ; le pool d'écriture propre à Market garde sa transaction séparée.

### D-401 · Comptes provisionnés depuis le profil Kernel, plus d'adresse technique (2026-12-30)

Aucune question posée. Directive libre du mainteneur, citée telle quelle : « Je veux que ce soit le nom de l'utilisateur connecté ou son username qui s'affiche à la place de cet email virtuel comme dans le frontend de GO et de plus tout compte kernel dès sa création possède son email de base(un peu comme le @gmail auquel l'utilisateur en question a accèss et son email @yowyob sur lequel il ne peux recevoir de mails car yowyob ne fourni pas encore cela) ».

**Constat** : le Core remplissait l'e-mail d'un compte Go sans adresse connue avec `user+<id>@gofp.provisioned`, et les écrans (POINT) l'affichaient.

**Fait** : à la première requête authentifiée, la ligne `gofp_users` prend l'adresse que la personne lit réellement (adresse de secours du Kernel, sinon adresse du compte), son nom et son téléphone, lus sur `GET /api/users/me` du Kernel avec son propre jeton ; l'adresse technique n'est qu'un repli quand le Kernel ne répond pas ou que l'adresse est déjà prise par une autre ligne. Une ligne ancienne est complétée à un appel ultérieur, sans jamais écraser une vraie valeur. `GET /api/auth/me` ne renvoie plus l'adresse technique. POINT affiche le nom, sinon l'identifiant du compte, comme Go.

**Droits sur les données (D-375, suite)** : l'export et l'effacement couvrent désormais le propriétaire de point relais (contact du propriétaire, équipe), la candidature d'agence (nom, adresse, téléphone, identifiant national), les lignes du personnel d'agence retrouvées par l'adresse ou le téléphone de la personne, et les carnets d'adresses (adresses vidées de leur rue, repère, quartier, code postal et position, liens retirés ; une adresse partagée avec une autre personne reste intacte). Restent manuels : les pièces d'identité d'une candidature (objets stockés) et un personnel enregistré sous un autre contact.

### D-402 · La recherche de points relais proches est ouverte aux visiteurs (2026-12-30)

Question posée au mainteneur (constat fait en testant POINT dans le navigateur) : sur la page publique « Trouver un point relais » de POINT, un visiteur non connecté voit « Chargement impossible — Unauthorized », car le Core exige un jeton sur `GET /api/v1/gofp/relay-point-profiles/nearby` (401 vérifié sur le Core en ligne) alors que la page est accessible depuis l'accueil. Trois issues proposées :

- **Rediriger vers la connexion** : le visiteur est envoyé au SSO dès qu'il ouvre la page.
- **Afficher « Connectez-vous pour voir les points »** : message à la place de l'erreur brute, la lecture reste réservée aux comptes.
- **Ouvrir cette lecture au Core** : la recherche devient publique ; c'est une décision produit.

**Réponse de l'utilisateur (D-402, 2026-12-30) :** « Pour le Bug trouvé je prend la décision : ouvrir cette lecture au Core. »

**Fait** : `GET /api/v1/gofp/relay-point-profiles/nearby` est ajouté aux chemins publics du module Go/Freelancer/Point (chaîne `@Order(8)`, sans jeton). Seule la vue publique est renvoyée (nom, note, adresse, coordonnées, dimensions, capacité, places libres : ni identité ni contact du propriétaire). Les autres routes des points relais (liste complète, `/active-approved`, écritures) restent protégées. Garde-fou : 300 recherches par minute et par adresse client (60 dans le test d'intégration) (premier élément de `X-Forwarded-For` derrière un proxy, sinon adresse de la connexion ; propriété `tnt.gofp.relay-nearby.per-minute`), au-delà `429 RATE_LIMITED`. Le rayon (200 km) et le nombre de résultats (50) restent plafonnés. Test d'intégration : `MapsFullStackIT.nearbyRelayPoints` (200 sans jeton, 401 sur les autres routes, 429 à la 61e requête, autre adresse non touchée).

**Contrats touchés** : POINT (page publique, appel serveur sans jeton accepté), Mobile/BFF (la recherche est utilisable avant connexion).

### D-403 · Chaque objet porte une ou plusieurs images : point relais (six) et véhicule d'agence (2026-12-31)

Aucune question posée : trois directives libres du mainteneur, citées telles quelles (section 1) : « N'oublie pas  que tout objet a une ou des images: vehicule, point relai !! », puis « Faire passer le nombre d'images d'un point relais POINT à 6 !! », puis « Arranges aussi pour véhicule d'agence ».

**État des lieux avant le travail** : le véhicule d'un livreur Go portait déjà jusqu'à quatre photos (`photoUrls`) ; le point relais Go/POINT n'avait que deux photos fixes (devanture, intérieur), absentes de la vue publique vue par les expéditeurs ; le véhicule d'agence (`agency_fleet.vehicles`) n'avait aucune image ; le point relais d'agence et l'antenne portent une photo de couverture unique (non touchés ici).

**Fait** :
- **Point relais (POINT)** : six images au plus, devanture et intérieur compris (une septième est refusée, 400). Nouvelle colonne `gallery_photo_urls` (changeset `d403-001-relay-point-gallery-photos`). Routes `POST /api/v1/gofp/files/relay-points/{id}/photos` (JPEG ou PNG, 5 Mo au plus par défaut, 415 sinon) et `DELETE /api/v1/gofp/files/relay-points/{id}/photos/{nomDuFichier}` (galerie, devanture ou intérieur ; supprime aussi le fichier), réservées au propriétaire du point ou au personnel. La liste `photoUrls` (devanture, intérieur, galerie) est lue dans `GET …/mine/visuals`, dans la vue publique des points (`RelayPointPublicView.photoUrls`) et donc dans la recherche ouverte aux visiteurs (D-402), en une seule lecture groupée pour tous les points d'une réponse.
- **Véhicule d'agence** : six images au plus, adresses issues du téléversement média (comme la photo de l'antenne et du point relais d'agence). Nouvelle colonne `photo_urls` (changeset `004_vehicle_photos`). Route `PUT /api/v1/tenants/{tenantId}/agency-registry/vehicles/{vehicleId}/photos` `{photoUrls:[…]}` (liste complète ; vide = effacer), réservée aux membres de l'agence (D-363) ; adresse `http(s)` ou chemin seulement (jamais `javascript:`, URL de données ou adresse protocolaire relative), 1024 caractères au plus ; `photoUrls` dans `VehicleResponse`.
- **Défaut ancien corrigé au passage** (trouvé par le test d'intégration) : toute modification d'un véhicule d'agence déjà enregistré (affecter, libérer, maintenance, retirer, lier au Core ou à FleetMan) refaisait un `INSERT` au lieu d'un `UPDATE` (entité « nouvelle » par défaut) et échouait en 500 « clé dupliquée ». L'entité lue est désormais marquée existante (`FleetMapper.toPersisted`). Les tests unitaires ne le voyaient pas (base simulée) ; `PicturesFullStackIT` passe par la vraie base, y compris le retrait d'un véhicule.
- Tests : `RelayPointPhotoServiceTest` (7), `RelayPointFilesAndSubscriptionAccessTest` (8), `RelayPointNearbySearchTest` (5), `VehicleTest` (10), `FleetServiceTest` (8) et le test d'intégration `PicturesFullStackIT` (2 : point relais de la création des six images à leur retrait, visiteur compris ; véhicule d'agence avec base réelle), `MapsFullStackIT` (11) et `LiquibaseMasterChangelogIntegrationTest` (3) toujours verts.

**Contrats touchés** : POINT (ajout de photos à la galerie, `photoUrls` dans la recherche et dans `visuals`), Go (inchangé : quatre photos de véhicule), Agency (`photoUrls` dans le véhicule, route `PUT …/photos`), Mobile/BFF (`photoUrls` dans la vue publique des points relais).

### D-404 · Les images envoyées sont gardées dans MinIO, plus sur le disque du conteneur (2026-12-31)

Aucune question posée : directives libres du mainteneur, citées telles quelles (section 1) : « Mets à jour les frontend concerné !! Et concernant le fait que les images sont stocké dans le disque du conteneur et donc son perdu au redéploiement ne peux on pas mettre cela dans Minio ? Et tnt-media-core n'aide t il pas ? » puis « Assures toi bien que le stockage Minio fonctionne !! ».

**Constat** : les images (points relais, véhicules Go, photos de profil Go, pièces d'identité des livreurs) étaient écrites sous `uploads/` dans le conteneur ; `docker-compose.prod.yml` ne monte aucun volume pour ce dossier, donc tout était perdu à chaque redéploiement. `tnt-media-core` aide : il fournit le port `IObjectStorageClient` (client MinIO réactif) et le `MinioClient` déjà configuré par `MINIO_ENDPOINT`, `MINIO_ACCESS_KEY`, `MINIO_SECRET_KEY` (prévus par `.env.prod.example`). Son propre téléversement (`/api/v1/media/upload`) rend en revanche des **liens signés qui expirent** : inadapté à des images publiques durables, d'où le choix ci-dessous.

**Fait** : `MinioFileStorageAdapter` (module Go/Freelancer/Point, dépend désormais de `tnt-media-core`) remplace le stockage sur disque quand `tnt.gofp.upload.minio.enabled` est vrai (`GOFP_UPLOAD_MINIO_ENABLED`, vrai par défaut). Deux seaux créés à la première utilisation : `tnt-gofp-images` (images montrées à l'autre partie) et `tnt-gofp-private` (pièces d'identité, jamais servies en statique). **Aucun changement pour les clients** : mêmes chemins (`uploads/images/<nom>`, `api/v1/gofp/files/private/<nom>`), mêmes routes de lecture ; le Core relit dans MinIO. Mêmes contrôles qu'avant (contenu reconnu par ses premiers octets, taille, zone privée), factorisés dans `LocalFileStorageAdapter.check`. **MinIO ne fait jamais échouer un envoi** : s'il est injoignable (ou lent plus de 8 s), le fichier va sur le disque comme avant (avertissement dans le journal) et MinIO est laissé tranquille 60 s (`retry-after-seconds`) ; une lecture regarde MinIO puis le disque, donc les fichiers d'avant le changement restent servis.

**Vérifié** : `MinioFileStorageAdapterTest` (7) ; `PicturesFullStackIT` contre un serveur S3 réel (le client MinIO du Core parle au serveur : dépôt, présence dans le seau, absence sur le disque, lecture sans jeton, suppression) **et** sans MinIO (repli disque) ; `MapsFullStackIT` (11) ; tout le module Go/Freelancer/Point (1043 tests). **Limite à dire** : l'image Docker MinIO n'est pas téléchargeable depuis cette machine (registres refusés) et MinIO a retiré ses binaires publics (HTTP 410, projet archivé) ; l'essai a donc été fait avec `s3rver` (serveur compatible S3), pas avec MinIO lui-même. Le client est le vrai client MinIO, mais **un essai sur le MinIO de Yowyob reste à faire en ligne** (DevOps, Savio).

**À faire par le DevOps (Savio)** : confirmer que `MINIO_ENDPOINT`, `MINIO_ACCESS_KEY` et `MINIO_SECRET_KEY` du Core dev/prod pointent un MinIO joignable et que la clé peut créer des seaux (sinon créer `tnt-gofp-images` et `tnt-gofp-private` à la main) ; après un envoi d'image, vérifier la présence de l'objet dans le seau. Tant que ce n'est pas fait, les envois retombent sur le disque (avertissement `MinIO is not usable` dans le journal).

**Frontends** : POINT seul est concerné (Go, Market, Entry et Link n'affichent aucune image de point relais ni de véhicule d'agence). POINT : panneau « Images du point relais » avec la galerie de six, compteur, retrait avec confirmation ; images des points dans la recherche publique ; **défaut ancien corrigé** : les images arrivent du Core comme des chemins relatifs (`uploads/images/…`) que le navigateur ne pouvait pas charger, donc même la devanture et l'intérieur ne s'affichaient pas ; elles passent maintenant par `/api/files/images/<nom>` (relais public, noms bornés, uniquement des images). Frontends non poussés (D-271/« laisse d'abord les frontend en ligne »).

**Contrats touchés** : POINT (voir ci-dessus), Mobile/BFF (`photoUrls` dans la recherche publique et dans `visuals`, routes `POST …/photos`, `DELETE …/photos/{nom}`), Agency (`photoUrls` du véhicule, `PUT …/vehicles/{id}/photos`).

### D-405 · Négociation d'annonce : un compte à la fois client et livreur répondant (2026-12-31)

Aucune question posée : signalement du mainteneur (journal de Go : `GET /api/announcements/{id}/chat` → 400 « deliveryPersonId is required to open a conversation », en boucle, après une proposition de prix sur une annonce puis un clic sur « Marchander »).

**Cause** : la politique de participation de la négociation (`NegotiationParticipationPolicy`) traite comme client tout appelant dont l'identifiant est celui du client de l'annonce, et exige alors le livreur interlocuteur. L'écran du livreur (Go) n'en envoie jamais. Quand un même compte a créé l'annonce et y a répondu (test avec un seul compte), le Core le prenait pour le client et refusait.

**Décision (prise sans question, réversible)** : un appelant qui est le client de l'annonce, qui **n'indique aucun livreur** et qui **a lui-même répondu** à l'annonce est reçu du côté « livreur répondant » ; s'il indique un livreur, il reste côté client ; s'il n'a pas répondu et n'indique personne, l'erreur de validation reste. Testé en unitaire (`NegotiationParticipationPolicyTest`, 9 tests) ; pas de test de bout en bout de la négociation d'annonce, qui n'existe pas encore.

**Question ouverte pour le mainteneur** : faut-il interdire qu'un compte réponde à sa propre annonce (règle métier plus nette, mais un seul compte ne pourrait plus tout tester) ? Non tranché ici.

### D-406 · Images des véhicules de la flotte d'un point relais, et des points relais dans Go (2026-12-31)

Aucune question posée : le mainteneur a demandé si les images ajoutées au Core (véhicules, points relais) étaient intégrées dans les frontends, puis, après le constat, a répondu « Oui, fais le trou 1 puis le 2 » (citations en section 1).

**Constat** : les images des points relais étaient dans POINT ; mais les véhicules de la flotte d'un point relais sont ceux du module ressources (`tnt-resource-core`, `Vehicle`), pas ceux de la flotte d'agence modifiée en D-403 : ils n'avaient aucune image, ni route d'envoi, ni écran. Et Go n'affichait aucune image dans son sélecteur de point relais.

**Trou 1 (Core + POINT)** : `Vehicle` (ressources) porte `photoUrls` (six au plus, mêmes règles d'adresse que D-403 : http(s) ou chemin, 1024 caractères, pas de `javascript:`, de données ni de `//hôte`), colonne `tnt_vehicles.photo_urls` (changeset `d406-001-vehicle-photos`, additif), conservée à chaque changement d'état ; `AgencyFleetUseCase.replacePhotosInAgency` (véhicule de l'agence seulement, sinon « introuvable ») ; routes `POST /api/v1/gofp/relay-point-profiles/mine/fleet/vehicles/{id}/photos` (fichier JPEG/PNG, 400 au-delà de six, 415, 413) et `DELETE …/photos/{nomDuFichier}`, réservées à qui peut écrire sur la flotte du point (`relay-point-fleet:write`) ; un véhicule d'un autre point est « introuvable ». POINT : bouton « Images (n) » par véhicule, fenêtre avec les six images, ajout, retrait avec confirmation, miniature dans la liste.

**Trou 2 (Go)** : le sélecteur de point relais (envoi d'un colis) montre les images du point choisi (le Core les renvoyait déjà dans `photoUrls`).

**Vérifié** : tests unitaires (module ressources 73, contrôleur de flotte 15), test de bout en bout `RelayFleetFullStackIT` (5, dont l'envoi de six images, la 7e refusée, un autre propriétaire en 404, le retrait, les images conservées après la mise hors service), `PicturesFullStackIT` (2) et la migration (`LiquibaseMasterChangelogIntegrationTest`, 3) ; POINT 317 tests, Go 730 tests, `tsc` propre. **Non vérifié** : l'affichage dans un navigateur, et le comportement en ligne (le Core dev doit être redéployé).

**Contrats touchés** : POINT (voir ci-dessus), Mobile/BFF (`photoUrls` dans les véhicules de la flotte du point ; routes `POST/DELETE …/vehicles/{id}/photos`).

### D-407 · Suivi des offres par le livreur et par le client ; réponses réelles du Core (2026-12-31)

Aucune question posée : le mainteneur a demandé de tester Go et POINT dans un navigateur « comme un humain », de corriger tout ce qui survient, et de savoir **où le livreur voit les annonces auxquelles il a répondu et où le client suit tout cela** (combler le manque). Il a ensuite exigé que le Core factice du test **représente au mieux le vrai Core**.

**Méthode** : les réponses utilisées par le navigateur viennent d'un test de bout en bout sur la vraie application (`AnnouncementOffersFullStackIT` : annonce à devis, deux livreurs répondent, le client lit les offres puis choisit un livreur), qui enregistre les corps HTTP réels (`TNT_IT_FIXTURES_OUT`). Les autres routes (profil, langue, notifications) suivent le contrat OpenAPI du Core en ligne. Limite dite : les écrans n'ont pas été vus avec un compte réel du Core en ligne.

**Où se suit une offre (constat)** : le client avait l'onglet « Réponses » ; le livreur n'avait **aucun** écran : seulement le bouton grisé « En attente » sur l'annonce. Créé : onglet **« Mes offres »** (Go, livreur) : chaque annonce à laquelle il a répondu avec son prix, l'état (en attente du client, acceptée, autre livreur choisi, refusée, retirée, annonce annulée, terminée), le chat de négociation et un raccourci vers les livraisons ; l'accueil compte les offres en attente.

**Défauts trouvés dans le vrai parcours et corrigés** :
- Dès la **première offre** le Core passe l'annonce à `IN_NEGOTIATION` ; Go ne gardait que `PUBLISHED` et `ASSIGNED` : l'annonce **disparaissait de l'onglet « Réponses » du client**, du tableau des annonces des livreurs (aucune autre offre possible), le compteur du client tombait à zéro et la carte client affichait un bouton « Publier » parasite. Corrigé partout (`isOpenAnnouncement`).
- La liste `GET /api/announcements/subscriptions/freelancer/{id}` renvoyait **téléphones, e-mails et adresses exactes** à tout livreur ayant répondu, retenu ou non, et l'e-mail du livreur choisi à ceux qui avaient perdu. Elle applique maintenant le même masquage que la liste ouverte (seuls le client, le livreur retenu et le personnel voient tout).
- Le Core envoie ses instants (`createdAt`, `updatedAt`…) en **secondes avec décimales** alors que le contrat les annonce en texte : les écrans lisaient janvier 1970. Convertis à l'arrivée de la réponse (couche réseau de Go).
- Adresses : « Unknown », « Pickup » et « Delivery » (valeurs par défaut du Core) ne s'affichent plus comme des lieux ; la ville n'est plus dite deux fois.
- Un livreur sans nom enregistré apparaissait comme « ? » chez le client : on affiche son véhicule et sa plaque. « En attente d'offres » s'affichait alors que des offres étaient reçues ou que l'annonce était assignée.
- Fenêtre vide dans un `<p>` (erreur d'hydratation) de l'état vide de « Mes offres », vue par le test.

**Core** : `GET …/subscriptions/freelancer/{id}` ajoute `myResponse { id, proposedPrice, currency, status (SENT | ACCEPTED | REJECTED | CANCELLED), respondedAt }` : la propre réponse du livreur, jamais celle d'un autre. Vérifié de bout en bout : A voit 2500 (jamais le 1500 de B), après le choix A est `ACCEPTED` et voit le colis en entier, B est `REJECTED` et ne voit ni téléphone ni e-mail du livreur retenu.

**Contrats touchés** : Go (onglet, filtres, dates, adresses) ; Mobile/BFF (`myResponse`, masquage de la liste « mes réponses », instants en secondes dans les réponses HTTP) ; rien pour l'administration.

**Pour le mainteneur** : POINT n'a pas pu être parcouru connecté (sa session est côté serveur : un faux Core de navigateur n'y suffit pas) ; ses pages publiques sont propres. Pour le faire avec un vrai compte : `! AB_PERSIST=1 AB_HEADED=1 AB_SESSION=tnt-p ab-tnt open http://localhost:3030/login`, se connecter une fois, puis je poursuis. Le Core en ligne doit être redéployé pour `myResponse` et le masquage.

### D-408 · Parcours complet de Go contre un vrai Core ; incident et litige seulement une fois le livreur choisi (2026-12-31)

**Question posée** (incident et litige : à partir de quand ?). Constat montré au mainteneur : dans le Core réel, un client pouvait ouvrir un litige sur une annonce encore en négociation (aucune livraison) ; le Core accepte déjà l'incident du livreur choisi dès l'état « assignée » (type « je renonce avant le retrait » prévu).
- « Dès que le client a choisi le livreur (Recommandé) » — Une livraison existe (état « assignée »). Le livreur peut déjà signaler un empêchement avant le retrait ; litige du client possible dès ce moment aussi. Rien avant : ni annonce publiée, ni offres en cours.
- « Seulement après le retrait du colis » — Incident et litige refusés tant que le livreur n'a pas récupéré le colis.
- « Incident dès l'assignation, litige seulement après le retrait » — Incident dès qu'il est choisi ; litige seulement après le retrait.

**Réponse** : « Dès que le client a choisi le livreur (Recommandé) ».

**Méthode** : un vrai Core (la vraie application, base PostGIS, Kafka, Redis réels ; le Kernel est un port mort) démarré par un test (`LiveCoreForBrowserIT`, activé par `TNT_IT_LIVE_PORT`) avec des comptes client, deux livreurs et un point relais ; Go lancé contre lui ; chaque onglet et chaque bouton du livreur parcourus dans un navigateur.

**Défauts trouvés et corrigés**
- **Core — 500 à l'ouverture d'un litige** : `ParcelDisputeService` demandait **un seul** bean `RelayOwnershipPort` (`getIfAvailable`) alors que l'agence et le Go-Freelance en fournissent chacun un : `NoUniqueBeanDefinitionException`, donc **aucun litige de colis ne pouvait s'ouvrir** dans l'application assemblée (client comme livreur). Corrigé : tous les ports sont interrogés, le premier qui connaît le relais répond. Prouvé : le test de bout en bout `AnnouncementOffersFullStackIT` échoue en 500 sans le correctif, passe avec.
- **Core — litige sur une annonce sans livraison** : `CoreDisputeParticipationAdapter` acceptait tout identifiant qui n'est pas une livraison, donc l'identifiant d'une annonce encore sans livreur ; refusé désormais (403). Test unitaire + test de bout en bout.
- **Incident : types refusés** : l'écran proposait 10 types dont 6 que le Core refuse au livreur (`FREELANCER_*`, `SLA_*` : 422 sans message). Liste remplacée par 27 types déclarables en français courant, recoupée avec `GET /api/v1/incidents/declarable-types`.
- **Formulaires d'incident et de litige** : le livreur devait **saisir des UUID** (livraison, « assignedDeliveryPersonId » pour le client). Remplacés par le choix de la livraison dans une liste ; la plateforme et le livreur adverse sont déduits de la livraison. Les liens des cartes passent l'identifiant de **livraison** (celui que le Core attend), plus celui de l'annonce.
- Codes bruts affichés (`PENDING_AGENCY_ASSIGNMENT`, `LOW`, `INCIDENT_CREATED_AND_ACKNOWLEDGED`, statuts de litige) : traduits.
- Boutons « Signaler un incident » / « Ouvrir un litige » affichés sur toute annonce (même non assignée, même d'un autre) : masqués tant qu'il n'y a pas de livraison.
- Noms des jours (« services.policiesservice.lundi ») affichés en clef brute dans « Politiques » ; « Membre depuis Invalid Date » dans le profil (instant en secondes).
- **Core — les contacts du client n'étaient jamais enregistrés** : `Contact` (Go « Contacts ») a un identifiant fourni par l'application mais n'était pas marqué « nouveau » : Spring Data émettait un `UPDATE` qui ne touche aucune ligne, le `POST /api/v1/contacts` répondait 201 avec le contact… puis la liste restait vide. Corrigé (`Persistable` + `TntPersistableEntity`, comme `GofpClient`) ; le test de bout en bout `AnnouncementOffersFullStackIT` crée puis relit un contact. Les autres entités du module sans ce marqueur reçoivent leur identifiant de la base (non touchées).
- **Litige : dates en tableau** : le Core envoie `filedAt` et `deadline` d'un litige en `[2026,12,31,12,33,3,854213000]` (et non en secondes comme le reste) : l'écran affichait « Invalid Date ». Lu côté Go (`coreInstantToIso`). **Écart de contrat à signaler au Core** : sérialiser ces deux champs comme les autres instants.
- **Litige : erreurs lisibles** : un second litige sur le même colis (409) affichait « Request failed with status code 409 » ; message dédié dans la langue active, et la cause réelle du Core pour les autres refus (support et médiateur). Le client n'interroge plus `GET /api/v1/incidents` (permission `incident:read` réservée au livreur : 403 à chaque ouverture du Support).
- Litige : priorité et catégorie (`NORMAL`, `FREELANCER_CLAIM`) traduites ; « Nouveau » (note d'un profil sans avis), « à » (plage de poids) traduits ; nom du profil affiché prénom puis nom (comme le reste de l'application) ; bloc « Un problème sur cette livraison ? » de la page de suivi seulement quand une livraison existe.
- **Dates et nombres dans la langue active** : 14 fichiers de Go figeaient `fr-FR` (dates et montants en français en mode anglais) ; remplacés par `appLocale()` (clé `format.locale`) et deux phrases en dur des formulaires de retrait et de transfert passées en traductions.
- Parcours vérifié avec le vrai Core : retrait (mauvais code refusé avec message, bon code accepté), « Je suis en route », « Remise impossible » (motif) → « Remise manquée, nouvel essai possible » → « Réessayer la remise », profil (véhicule, pause, identité), contacts (création, rechargement, suppression), adresses, litiges des deux côtés.
- **Limites d'environnement ou de Core constatées, non corrigées** : modification d'identité (`PUT /api/v1/actors/me/identity` : 502, Kernel mort) ; choix d'un livreur par l'écran (séquestre : `tnt.payments.platform-wallet-id` absent) ; création de portefeuille (502) ; le Core n'expose que la **lecture** de l'abonnement livreur (`GET /api/freelancers/{id}/subscription`) : la page des forfaits ne peut pas souscrire.

**Contrats touchés** : Go ; Core (litige) ; Mobile/BFF : un litige se rattache à l'identifiant de **livraison** ; une annonce sans livraison est refusée (403) ; un second litige sur le même colis répond 409 (un litige ouvert par colis) ; rien pour l'administration.

### D-409 · Parcours de Go : prix fixe, codes de remise, annonces et changements de lieu (2026-12-31)

Aucune question posée : suite de D-408, sur la demande du mainteneur (« Testes aussi les annonces en mode Go (prix fixe) avec ses codes de remise aussi, Annonces : édition, publication et suppression, les changements de lieu pour le frontend de GO »). Même méthode : vrai Core local (`LiveCoreForBrowserIT`) et navigateur.

**Vérifié de bout en bout**
- Les six modes de destinataire (moi-même, compte TiiBnTick, sans compte, surprise avec message et date de révélation, surprise jamais prévenu, sans contact connu) créent un besoin et une annonce à prix fixe de la grille ; le mode, la date de révélation et le message sont bien enregistrés.
- Prix fixe : le livreur répond (« Je suis partant »), le client voit le candidat, l'attribution donne le code de retrait (affiché au client), le livreur le saisit, le colis passe à « récupéré » ; le code de livraison reste chez le destinataire, « Renvoyer le code » répond 202 ; la messagerie du colis fonctionne et masque un code saisi dans un message.
- Changements de lieu : le panneau du client annonce le supplément de 500 XAF une fois le colis récupéré ; la boîte du livreur affiche supplément, kilomètres et délai ; accepter, refuser (avec confirmation), et pour le client l'historique et l'annulation d'une demande en attente.
- Modification d'une annonce : le tarif change.

**Défauts corrigés côté Go**
- **Édition** : la désignation et la description saisies à la modification n'étaient **jamais enregistrées** (le Core ne met à jour que le tarif et quelques champs d'envoi) sans que l'écran le dise. Champs retirés ; seul le tarif se modifie.
- **« Supprimer » une annonce** annule en réalité l'annonce (statut CANCELLED, le besoin reste) mais le texte promettait une suppression définitive des photos et données : libellé « Retirer » (clés dédiées ; les clés partagées avec la suppression réelle de contacts, modèles, messages sont inchangées). Le bouton n'apparaît plus sur une annonce déjà annulée ou assignée.
- **« Publier »** s'affichait sur les annonces annulées ou terminées alors que la publication du Core est une simple relecture (une annonce est publiée dès sa création) : limité aux brouillons.
- Un identifiant technique (UUID) était affiché sous chaque titre d'annonce : remplacé par le code de suivi.
- **Paiement du choix du livreur** : l'intention de paiement était demandée deux fois (double déclenchement du mode développement) ; une seule à la fois désormais, avec test qui échoue sans le garde.

**Constats Core non corrigés (à décider)**
- La désignation et la valeur déclarées du colis (présentes sur le colis) ne figurent pas dans l'annonce lue par le client ni par le livreur : le livreur ne voit que le titre. Les dimensions absentes sont remplacées par 10×10×10 cm, ce qui laisse croire à un petit colis.
- Le prix d'une annonce à prix fixe (grille) reste modifiable par son auteur (le Core l'accepte tant qu'aucun livreur n'est retenu) : à confirmer.
- Le téléphone du destinataire est volontairement masqué (D-315 Q8) ; l'écran affiche « — ».
- La publication (`publishAnnouncement`) ne fait rien : à documenter ou supprimer.

**Limites d'environnement (non vérifiables ici)** : recherche d'un compte destinataire (Kernel), géocodage des adresses et calcul d'itinéraire d'un changement de lieu (MAAS : 401, `ROUTE_UNAVAILABLE`), choix du livreur depuis l'écran (séquestre sans identifiant de portefeuille de plateforme), remise avec le code de livraison et notation (code chiffré, envoyé par e-mail/SMS). Les demandes de changement de lieu testées ont été insérées directement dans la base de test.

**Contrats touchés** : Go uniquement ; rien pour l'administration, rien pour Mobile/BFF.

### D-410 · Messagerie : ordre d'envoi et heures affichées (2026-12-31)

Aucune question posée ; demande du mainteneur : « pour le chat assures toi que dans la file de conversation que les messages s'affichent bien dans le bon ordre d'envoie et aussi que les dates et heures affichées correspondent ».

**Défaut reproduit avec le vrai Core** : le flux en direct du Core envoie les instants en secondes avec décimales (`"createdAt":1798740653.737…`), que seules les lectures par liste convertissaient. Un message reçu en direct était lu comme des millisecondes : il s'affichait sous « Mercredi 21 Janvier 1970 », après les autres, avec une heure fausse (même défaut pour l'accusé de lecture et, dans la messagerie du colis, pour la création, la lecture et la modification).

**Corrigé (Go)**
- Le flux est converti à l'arrivée (messages, accusés de lecture) ; la messagerie du colis aussi.
- Tri : un message en cours d'envoi reste en bas jusqu'à sa confirmation (l'horloge de l'appareil peut avancer ou retarder sur celle du Core), puis prend l'heure du Core ; à égalité d'instant l'ordre d'arrivée est gardé (l'ancien départage par identifiant, aléatoire, pouvait inverser deux messages envoyés à la même milliseconde) ; un instant illisible passe à la fin au lieu de fausser le tri.
- Affichage : l'heure de **chaque** message (elle n'apparaissait que sous le dernier d'un groupe, qui peut durer des dizaines de minutes) ; la date complète en info-bulle ; séparateurs de jour calculés avec le même fuseau.
- Huit tests, qui échouent sans la correction. Vérifié dans le navigateur avec de vrais messages : deux reçus en direct sous « Aujourd'hui », dans l'ordre, heures exactes.

**Non vérifié en direct** : la messagerie du colis (pas de besoin de livraison dans les données de test du moment) ; elle est couverte par les tests sur la forme réelle des messages.

**Contrats touchés** : Go uniquement. Écart de format à connaître : les lectures par liste et le flux ne s'accordent pas sur le format des instants si un client ne convertit pas les secondes.

### D-411 · POINT : contexte (organisation et agence) toujours visible, texte d'accueil et candidature (2026-12-31 / 2027-01-01)

**Origine :** question du mainteneur : revenu de dev.yowyob.com après avoir créé une organisation avec agences, puis choisi une agence dans « Changer d'organisation », « Mes points » affiche « Aucun point relais pour l'instant » ; que faire ensuite ? Explication donnée : un point relais POINT est une candidature rattachée à l'agence du jeton (D-225) ; l'organisation et l'agence créées sur le portail sont le conteneur, pas le point.

**Question posée — « Veux-vous que je précise ce texte d'accueil dans POINT, pour indiquer l'organisation et l'agence actuelles et expliquer qu'il faut candidater pour associer un point à l'agence ? »**

**Réponse :** « Oui fais ceci: Veux-vous que je précise ce texte d'accueil dans POINT, pour indiquer l'organisation et l'agence actuelles et expliquer qu'il faut candidater pour associer un point à l'agence ? Et l'utilisateur devrait voir dans l'interface en permanence sur quelle organisation et agence est son contexte et mis a jour dynamiquement lorsqu'il change de contexte depuis «changer d'organisation» tout cela devra aussi est visible dans les étapes de création d'un point relais POINT après avoir cliquer sur «candidater» !! »

**Réalisé (POINT uniquement, aucun changement du Core)**
- Bandeau « organisation › agence » permanent dans la barre du haut (espace gestionnaire et pages publiques), cliquable pour changer de contexte ; noms lus dans les contextes SSO, remis à jour à chaque changement de session, à la reprise de l'onglet et quand une organisation ou une agence créée entre-temps manque à la liste ; à défaut de noms, début des identifiants du jeton.
- « Mes points » sans point : le texte nomme l'organisation et l'agence et demande de candidater pour y associer un point ; sans agence choisie, demande d'en choisir une d'abord.
- Candidature : rattachement visible à chaque étape, dans le récapitulatif (« Rattachement ») et sur l'écran de fin ; avertissement quand aucune agence n'est choisie ; rappel que changer de contexte recharge la page et fait perdre les champs saisis.
- Fenêtre « Changer d'organisation » : l'agence actuelle est marquée.

**Limite connue :** le rattachement est celui du jeton au moment de la candidature, jamais celui du formulaire (D-225) ; un point déclaré avant le choix d'une agence n'a pas d'agence Kernel. Non vérifié contre un vrai Kernel (absent de l'environnement de test) : la liste des contextes était simulée dans le navigateur.

**Contrats touchés :** POINT uniquement ; rien pour l'administration, Mobile/BFF ni Agency.


### D-412 · POINT : parcours complet de l'espace gestionnaire sur le Core en ligne (2027-01-01)

**Origine :** demandes du mainteneur : « tester tous les boutons et onglets de POINT dans le navigateur comme si c'était moi (l'humain) […] corrige directement les erreurs puis reteste » ; « Vu que c'est sur le core en ligne prends des données clairement marquées "test" mais qui sont bien libellées et structurées » ; puis : « assure-toi bien que la capacité réelle du point relais déclarée à la candidature est bien celle utilisée dans le frontend pour le travail car pour ABC-STORE j'avais une capacité d'accueil de 300 colis !! […] où s'affichent les fermetures exceptionnelles d'un point relais après création dans l'interface et quelle capacité de contrôle (retirer l'exception et autres options) ; résous tous les manques et erreurs observées ». Aucune question posée ; les données de test portent « [TEST] ».

**Défauts trouvés et corrigés (POINT, aucun changement du Core)**
- **Capacité** : la candidature envoyait la capacité saisie dans `maxDeposits` (quota commercial de l'abonnement) au lieu de `parcelCapacity` ; le Core, sans capacité déclarée, donne 10 places au relais (`defaultParcelCapacity`). D'où « 0 colis sur 10 places » pour ABC-STORE au lieu de 300. Corrigé : la candidature envoie `parcelCapacity` (1 à 10 000, borne du Core), l'affichage part de la capacité déclarée, et un bouton « Capacité » (propriétaire) la modifie via `PUT …/mine` (le Core redimensionne le relais ; refus en dessous des colis gardés). ABC-STORE est à 300 (changement réel, fait via la nouvelle fenêtre).
- **Fermetures exceptionnelles** : elles se trouvent dans l'onglet « Horaires », panneau « Fermetures exceptionnelles » (liste, puis formulaire « Déclarer une fermeture »). Le Core accepte l'ajout (201) mais rend les dates en tableaux `[a,m,j]` et les instants en secondes : la liste restait vide et « Il rouvre le… » était faux. Normalisation centrale des dates par nom de champ. Contrôles : ajouter, modifier (ajout puis retrait, le Core n'a pas de modification), retirer avec confirmation, état (en cours / dans N jours / terminée), raison affichée si la période est invalide, rappel sur la fiche du point pour une fermeture en cours ou à moins de 14 jours, heure de réouverture dans le fuseau du point.
- **Envois** : « Publier la demande de devis » échouait (« country is required ») : pays par défaut ajouté à l'adresse de livraison. Un envoi publié sans livreur peut être retiré (le Core le passe en ANNULÉ via `DELETE /api/announcements/{id}`) ; un envoi annulé n'offre plus candidatures ni suivi.
- **Lieux** : choisir un lieu (candidature, destination d'un envoi) ne remplissait pas la ville ni le quartier ; ils sont lus de l'adresse, affinés par le géocodage inverse, sans écraser la saisie.
- **Formulaires** : frais et dépôt disent pourquoi « Enregistrer » est fermé ; l'identifiant saisi à la main d'un colis doit être un UUID ; la barre latérale suit « Tous mes points » ; `{{{name}}}` s'affichait tel quel dans deux textes ; les noms organisation/agence sont relus après un échec au lieu d'afficher un début d'identifiant.

**Vérifié dans le navigateur sur le Core en ligne (session réelle)** : aperçu, stock, dépôt, non retirés, attendus, envois (devis publié puis retiré), flotte (véhicule [TEST] ajouté, maintenance puis fin, image ajoutée et retirée, mis hors service), équipe (e-mail inconnu), horaires, fermetures, frais, images du point, capacité, pause puis réouverture, tous mes points, assistant de candidature (jusqu'à la dernière étape, sans envoi), fenêtre de contexte (deux agences réelles), compte, notifications, lanceur d'applications, langue et thème, recherche publique, pages légales, affichage mobile. Tests : 370 réussis, typage sans erreur.

**Restauré** : frais remis à 0/0/0/0, samedi remis à 08:00–18:00, fermetures [TEST] retirées. **Restes sur le vrai point** : le véhicule « TEST-001-TT » (hors service, définitif) et l'envoi « [TEST] Colis de démonstration » (annulé).

**Non testé volontairement (effet irréversible ou visible d'un tiers)** : envoi d'une candidature (créerait un second point en attente), envoi d'une pièce d'identité, demande de données ou d'effacement, ajout d'un membre existant, affectation d'un conducteur, changement d'agence de la session (un point non rattaché serait adopté par l'agence), « Prix fixe (Go) » publié (un besoin de livraison ne s'annule pas).

**À remonter au Core / DevOps**
1. La recherche publique `GET …/relay-point-profiles/nearby` rend une liste vide pour ABC-STORE (approuvé, actif, à ~3,5 km, 300 places libres, coordonnées valables) : `proposable` exige un relais du Core existant, disponible et avec une place, cherché dans `PLATFORM_TENANT`, alors que le redimensionnement le cherche sans tenant. Probablement le relais est dans un autre tenant ou son approbation n'est pas « accepte les dépôts ». À vérifier côté Core en ligne.
2. `GET …/pricing` répond 404 tant qu'aucun frais n'a été fixé (géré côté POINT).
3. Les lectures du Core en ligne prennent 3 à 7 s (la flotte jusqu'à 20 s).

**Contrats touchés :** POINT uniquement ; rien pour l'administration, Mobile/BFF ni Agency.

### D-413 · POINT : un membre d'équipe sans droit de lecture du point perdait sa session ; rôle affiché par point (2027-01-01)

**Origine :** signalement du mainteneur : après avoir ajouté une personne avec le rôle « chauffeur » dans l'équipe d'ABC-STORE, cette personne, connectée à POINT, obtient « Chargement impossible — Session invalide » sur tous les onglets, et `GET /api/relay-auth/me` répond 401 dans la console, même après rechargement. Demande suivante : « Je voudrais que dans le frontend de POINT [on] affiche par point relais le rôle de l'utilisateur connecté dans le point relais en question (celui auquel il est connecté). » Aucune question posée au mainteneur.

**Cause (lue dans le code du Core, non reproduite avec le compte chauffeur)** : le rôle `RELAY_POINT_DRIVER` n'a que la lecture de la flotte (`TntRole`), pas `relay-point:read`. `GET …/relay-point-profiles/mine` exige ce droit (`currentWith`) et répond 403 ; la route de session de POINT traduisait tout 401/403 du Core en « Session invalide ». Le point du chauffeur était pourtant bien listé par `/mine/all` (propriétaire puis membre actif).

**Réalisé (POINT uniquement, dépôt `TiiBnTick-RelayPoint-Frontend`, commit `c592bb5` poussé sur `main`)**
- Le point courant retombe sur le premier de `/mine/all` quand `/mine` répond 403 ; le Core décide toujours de chaque lecture. Un 401 sur `/api/auth/me` reste une session invalide.
- Le gestionnaire ouvre le premier onglet que le rôle peut voir, ne lance plus la lecture des colis qu'il sait refusée, et masque « Mettre en pause » et « Capacité » à qui n'est pas propriétaire.
- Tests : un chauffeur garde sa session et son point ; un jeton refusé reste invalide.

**Réalisé ensuite (commit `42a6a36`, local au moment de l'écriture)** : « Votre rôle : Propriétaire / Gestionnaire / Opérateur de guichet / Chauffeur » dans l'en-tête du point et sur sa carte dans « Mes points », lu de `/mine/place`. Limite : le Core ne dit le rôle que pour le point de la session courante ; les autres points du même propriétaire n'affichent pas de rôle tant qu'on n'y a pas basculé. Un endpoint qui rendrait le rôle de chaque point (`/mine/all` avec un champ de rôle) permettrait de l'afficher partout.

**Non vérifié** : le correctif du chauffeur n'a pas été confirmé avec le compte chauffeur réel (l'autre cause possible serait un refus de `GET /api/auth/me` pour ce compte) ; à confirmer par le mainteneur après déploiement.

**À décider (Core)** : donner `relay-point:read` au rôle chauffeur, ou garder le contournement côté POINT (choix actuel, sans changement du Core).

**Contrats touchés :** POINT uniquement ; rien pour l'administration, Mobile/BFF ni Agency.

### D-414 · Core : le rôle de l'appelant sur chacun de ses points relais (2027-01-01)

**Origine :** demande du mainteneur : afficher dans POINT le rôle de l'utilisateur connecté par point relais ; à la limite signalée en D-413 (le Core ne disait le rôle que pour le point de la session), « si c'est possible de faire ce correctif sur le core, fais-le avec test, sans pousser ». Aucune question posée.

**Réalisé (Core, local, non poussé)**
- `GofpRelayPoint` : deux champs transitoires, `callerOwner` (l'appelant est propriétaire du point) et `callerRoles` (ses rôles d'équipe actifs **sur ce point**, triés, sans doublon).
- `RelayPointAccessGuard.withCallerRole` les remplit ; `GET …/relay-point-profiles/mine/all` (tous les points, propriétaire puis membre) et `GET …/mine` les renvoient. Rien d'autre ne change : ce sont des étiquettes en lecture seule, qui n'accordent aucun droit (les permissions restent celles de `authorityOn`). Les agents de la plateforme (staff) ne sont pas étiquetés (champs absents). Les autres lectures du point (listes publiques, administration) ne les remplissent pas.
- Test `RelayPointCallerRoleTest` (3 cas) : propriétaire d'un point et chauffeur d'un autre, chacun dit son rôle ; plusieurs rôles sur un point (triés, une fois chacun) sans prendre ceux d'un autre point ; staff non étiqueté. Les tests voisins `RelayPoint*`, `RelayAutoApprovalTest` et `RelayFleetControllerTest` passent (build avec `-am` : sans lui, des jars périmés de `~/.m2` font échouer des tests sans rapport).

**POINT** : l'en-tête du point et chaque carte de « Mes points » affichent « Votre rôle : … » d'après ces champs ; avec un Core plus ancien (sans les champs), le rôle du point courant vient toujours de `/mine/place`.

**Non fait** : pas de déploiement (DevOps) ; tant que le Core en ligne n'est pas redéployé, seul le point courant affiche son rôle. Aucune décision sur `relay-point:read` pour le chauffeur (voir D-413).

**Contrats touchés :** Core (lecture `mine`, champs ajoutés, rétrocompatibles) et POINT ; rien pour l'administration, Mobile/BFF ni Agency. Les clients qui n'ignorent pas les champs inconnus du JSON de `GofpRelayPoint` les recevront sur `/mine` et `/mine/all`.

### D-415 · Envois du point : isoler ce qui a été pris au guichet de ce point (2027-01-01)

**Origine :** le mainteneur a constaté que l'onglet « Envois & guichet » de POINT montrait les annonces publiées depuis TiiBnTick Go avec le **même compte Kernel** (profil client), avec leurs candidatures : « tout cela devrait être isolé, on ne doit voir que les annonces/colis qui concernent le point relais en question ». Aucune question posée.

**Cause :** un envoi de guichet est publié **au nom du propriétaire** (il est client et payeur, D-230) ; la liste du point était « les annonces dont le client est le propriétaire » : rien ne distinguait un envoi de guichet d'une annonce Go du même compte (ni d'un autre point du même propriétaire). Les candidatures, le choix et le paiement d'un courier reposaient sur le même critère.

**Conception :** table de liaison `gofp_relay_point_shipments` (point, annonce unique, besoin, auteur, date ; changeset `d415-001`, additif, `ON DELETE CASCADE`), écrite à la création d'un envoi de guichet (mode devis : l'annonce ; mode prix fixe Go : l'annonce publiée du besoin). `RelayShipmentService` : liste = annonces **liées à ce point** ; candidatures, défi et confirmation de paiement refusés (403) pour une annonce du propriétaire non liée à ce point. Aucune modification de POINT n'est nécessaire.

**Limites assumées :** les envois de guichet créés **avant** ce changement n'ont pas de liaison et n'apparaissent plus dans la liste du point (aucun critère fiable pour les rattacher : ils restent visibles côté Go, annonces du propriétaire). Côté Go, les envois de guichet du propriétaire restent visibles dans ses annonces de client (même compte) ; les masquer est une décision à part.

**Preuves :** `RelayShipmentServiceTest` (10 cas, dont liste limitée au point, point sans envoi, annonce Go refusée sur candidatures/défi/confirmation, liaison à la création) et `RelayPointShipmentPersistenceIntegrationTest` sur un vrai Postgres (liste par point, unicité d'une annonce, ordre).

### D-416 · Prélèvement plateforme : portefeuille de la plateforme sans identifiant à déclarer (2027-01-01)

**Origine :** le mainteneur : valider une offre dans Go impose de payer la livraison ; or aucun identifiant de portefeuille Kernel n'existe pour la plateforme (`TNT_PAYMENTS_PLATFORM_WALLET_ID` vide → tout paiement répond 503 `PLATFORM_WALLET_NOT_CONFIGURED`). DevOps (Savio) dit qu'il existe un moyen de prélever la part de la plateforme sur un paiement ; recherche demandée (spécification Kernel, `external-payment-integration.md`).

**Recherche (spec Kernel rafraîchie le 2027-01-01 par `scripts/fetch-kernel-openapi.sh` : 2 409 opérations, +209/−8 depuis la copie du 13/12, aucune opération de paiement de portefeuille ajoutée sauf `/api/deliveries/payment-links/*`) :**
- `external-payment-integration.md` décrit le paiement direct yy-pay (mode `of_org` : l'argent passe par le compte plateforme MYCOOLPAY puis yy-pay « tente de créditer le wallet de l'organisation ») : ce n'est **pas** un prélèvement, et le crédit direct d'un portefeuille (`/credit`) n'existe pas côté Kernel (§6 du document, §15 vide). Écarté.
- Le mécanisme Kernel du prélèvement est le **séquestre à parts** : `POST /api/payments/escrows` avec `shares[] {role: MERCHANT | COURIER | PLATFORM, walletId, amount}` ; à la libération, le Kernel crédite chaque part à son portefeuille. C'est ce que le Core fait déjà (`EscrowSharesPolicy`, 5 % pour la plateforme, D-L5) : il lui manquait **le portefeuille** de la part `PLATFORM`.
- Le Kernel offre aussi un domaine « livraisons » avec commissions en points de base (`DeliveryQuote.goodsCommissionBps/deliveryCommissionBps`, `/api/deliveries/*`) : un autre modèle de livraison, non adopté (le Core a le sien).

**Réalisé :** `PlatformWalletProvider` : (1) l'identifiant déclaré (`tnt.payments.platform-wallet-id`) l'emporte toujours ; (2) sinon, `tnt.payments.platform-wallet-auto-provision` (vrai par défaut) : le portefeuille personnel du **compte de service Kernel du Core** (celui qui libère, rembourse et compense déjà l'argent de la plateforme) est cherché (`GET /api/payments/wallets/mine`) puis créé au premier besoin (`POST …/mine`, libellé « TiiBnTick — plateforme »), mémorisé une fois trouvé, jamais mémorisé en cas d'échec Kernel (le paiement répond alors 503 comme avant). `EscrowService` l'utilise ; `GET /api/v1/admin/payments/platform-wallet` dit `source` (`CONFIGURED`/`SERVICE_ACCOUNT`/`NONE`), le solde et l'identifiant.
**À confirmer avec DevOps (Savio) :** que le compte de service Kernel du Core peut créer/lire son portefeuille (`/wallets/mine`) et qu'un portefeuille dédié n'est pas préféré (il suffit alors de déclarer son identifiant). **Non vérifié contre le Kernel en ligne** : je n'ai pas les identifiants du compte de service ; vérifié contre un faux Kernel (`PlatformWalletProviderTest`, 6 cas, dont GET 404 → POST).

### D-417 · Vue chauffeur : fiche réduite du point, et ce que le Core fait (ne fait pas) du chauffeur (2027-01-01)

**Origine :** le mainteneur : « le chauffeur doit voir uniquement la flotte et les autres informations dont il a besoin » ; analyser comment le chauffeur est utilisé dans un point (qui lui attribue des livraisons, quelles disponibilités sont prises en compte).

**Réalisé :** `GET …/relay-point-profiles/mine` ne répond plus 403 à un membre dont le rôle n'a pas `relay-point:read` (le chauffeur) : il reçoit la **fiche réduite** (identifiants, nom, statut, activité, adresses) + son rôle ; ni coordonnées du propriétaire, ni note, ni quotas/capacité, ni horaires, ni tarifs. Même réduction dans `…/mine/all` pour les points où son rôle ne lit pas (le propriétaire y voit toujours sa fiche complète). Les autres routes gardent leurs permissions propres (flotte : il ne voit que ses véhicules). Tests : `RelayPointCallerRoleTest` (6 cas).

**Analyse (lue dans le code, rien de plus modifié) :**
- Le rôle `RELAY_POINT_DRIVER` n'a que : missions (démarrer/terminer), livraison (confirmer, échec, ses livraisons, relais), position, incidents/litiges, **lecture de la flotte**, notifications. Il n'attribue rien.
- **Qui attribue une livraison à un chauffeur :** il n'existe pas d'affectation de livraison « par le point ». Le chauffeur reçoit une mission comme tout livreur : il candidate à une annonce, puis le client (ici le propriétaire ou un responsable du point avec `relay-point-shipment:select`) le choisit et paie (D-230/D-415) ; ou une affectation par l'administration. Le point n'attribue que des **véhicules** (`relay-point-fleet:write` : propriétaire et responsable), ce qui fait du livreur un chauffeur du point (équipe `FLEET`).
- **Disponibilité :** un livreur en pause (`availabilityStatus = PAUSED`) est écarté de la recherche de candidats et n'envoie plus sa position ; « occupé » est calculé (livraisons non terminées), jamais stocké. À l'affectation d'un véhicule, seul « approuvé et actif » est contrôlé : **ni la pause, ni une livraison en cours, ni des horaires/congés ne sont pris en compte** ; il n'y a pas d'horaires de travail par point ni de planning. À décider avant de l'implémenter (contrat de travail permanent/indépendant, refus d'un chauffeur en pause, planning).

### D-418 · Chaîne des états d'une livraison (journal des états) (2027-01-01)

**Origine :** le mainteneur : dans TiiBnTick GO, voir « la suite complète des états du colis », affichée en chaîne (comme une blockchain), chaque carte ouvrant les informations complètes de la livraison à cet état.

**Constat :** le Core ne gardait **aucun historique** des changements d'état d'une livraison (seul l'état courant est stocké ; le suivi public ne renvoie que les tronçons). Il fallait donc un journal, pas une simple mise en forme côté GO. La « blockchain » n'est ici qu'une métaphore d'affichage : aucun ancrage, `trust-core` n'est pas touché (D-chaîne de confiance mise de côté).

**Réalisé (Core) :**
- Table `tnt_delivery_status_history` (changeset additif `d418-001-delivery-status-history`, fichier `d418-delivery.yaml`) : une ligne par changement d'état (état précédent, nouvel état, instant, livreur, nombre de tentatives, point relais, motif, retard, arrivée estimée, prix convenu).
- Port `DeliveryStatusJournal` + `DeliveryStatusJournalAdapter` (`DatabaseClient`), appelé par `DeliveryRepositoryAdapter` **après** chaque sauvegarde, par injection facultative (un adaptateur construit à la main continue de fonctionner). Aucune ligne si l'état n'a pas changé ; un échec d'écriture du journal est journalisé (`DELIVERY_JOURNAL_FAILED`) et **ne fait jamais échouer** la sauvegarde de la livraison.
- `GET /api/v1/deliveries/tracking/announcement/{announcementId}/history` (`DeliveryHistoryController`) : mêmes droits que le suivi de l'annonce (son client, le livreur affecté, le personnel) ; renvoie les étapes de la plus ancienne à la plus récente, et la preuve de remise (photo, signature, position) sur l'étape « livrée ». 404 tant que l'annonce n'a pas de livraison.
- Tests : `DeliveryHistoryControllerTest` (3) ; `ParcelDeliveryStatesPostgisIntegrationTest.statusJournalEndToEnd` sur un vrai PostGIS (création → affectation → prise en charge → en transit : 4 lignes, dans l'ordre, une seule par changement). Le décompte `EVT_L2_CHANGESETS` de ce test (15) était déjà périmé depuis `v4c` (2 changesets) : passé à 18.

**Limites connues :** les livraisons existantes avant ce journal n'ont pas d'historique (la chaîne de GO affiche alors « détail pas encore disponible ») ; celles en cours commencent leur chaîne à leur prochain changement d'état.

**Réalisé (GO) :** composant `DeliveryStateChain` (cartes reliées, ouverture d'une fenêtre avec ce qui était vrai à l'état : précédent, livreur, tentatives, relais, motif, arrivée estimée, prix, retard, preuve de remise), intégré à la page de suivi `/delivery/[id]/tracking` ; clés fr/en `ui.chain.*` ; service `getDeliveryHistory`.

### D-419 · « Suivre sur la carte » dans POINT : le code de suivi public dans la vue de garde (2027-01-01)

**Origine :** le mainteneur : le bouton « Suivre sur la carte » doit être présent partout où c'est utile dans GO et POINT, et fonctionner.

**Constat :** dans POINT, le « numéro de suivi » d'un colis du stock est l'identifiant interne du colis (`packetId`, un UUID), que la carte (Link) ne sait pas résoudre : elle ne connaît que le **code de suivi public** du colis.

**Réalisé (Core) :** `RelayDepositStorage` (réponses `…/relay-deposits/mine/storage` et `…/relay-point/{id}/storage`) porte un champ **additif** `trackingCode` : le code public du colis, lu sur la livraison déjà résolue pour la garde (aucune requête de plus) ; `null` quand la livraison est introuvable. Même règle d'accès qu'avant (lecture du point) ; le code de suivi n'est pas un contact et ne permet de lire que le suivi public limité.
**Réalisé (POINT) :** la garde normalisée garde ce code ; le tableau du stock affiche « Suivre sur la carte » pour les colis dont le code est connu, jamais construit à partir de l'identifiant du colis. Tests : `RelayDepositServiceTest` (code présent même sans échéance, `null` quand la livraison est illisible), `storage-ui.test.tsx`.
**Non fait :** la liste « colis non retirés » et la fenêtre de remise n'ont pas de vue de garde : pas de bouton tant que leur source ne porte pas le code.

### D-420 · Un livreur en pause n'est pas mis au volant d'un véhicule du point (2027-01-01)

**Origine :** le mainteneur : « comment sa disponibilité sous tous les aspects possibles est-elle prise en compte ? » (suite de D-417).

**Constat (D-417) :** `assignDriver` ne vérifiait que « validé et actif » ; un livreur qui avait mis sa disponibilité en pause (il ne reçoit alors aucune mission et n'envoie plus sa position) pouvait être affecté à un véhicule.

**Réalisé :** l'affectation d'un véhicule à un livreur en pause est refusée, `422 DRIVER_NOT_ELIGIBLE` avec un message qui dit de reprendre la disponibilité d'abord (`RelayFleetService.eligibleDriver`). Test ajouté à `RelayFleetControllerTest`.

**Volontairement non fait (sans décision) :** refuser un livreur « occupé » (livraison en cours : un livreur enchaîne légitimement plusieurs missions) ; un planning de travail ou des congés par point (aucun modèle n'existe : à spécifier avant de coder). Les deux restent des questions au mainteneur.

### D-421 · Portefeuille plateforme choisi par un administrateur, sans compte de service — corrige D-416 (2027-01-01)

**Origine :** le mainteneur : « tu ne dois plus jamais faire un travail en t'appuyant sur le compte de service Kernel, car il ne nous appartient pas et nous n'y avons pas accès, donc le problème avec le paiement n'est toujours pas résolu. »

**Décision :** le secours de D-416 (portefeuille du compte de service, `GET/POST /wallets/mine` avec le jeton de service) est **retiré** (commits annulés). Règle générale : aucune solution ne doit dépendre du compte de service Kernel.

**Réalisé :** le portefeuille qui reçoit la part PLATFORM est **choisi par un administrateur avec son propre compte** : `POST /api/v1/admin/payments/platform-wallet` (permission `escrow-admin:manage`) prend le portefeuille Kernel de l'administrateur connecté (`/api/payments/wallets/mine` avec **son** jeton ; créé s'il n'en a pas), le mémorise dans `tnt_platform_wallet_setting` (une ligne, changeset `d421-001`) et journalise le choix. L'identifiant d'environnement `TNT_PAYMENTS_PLATFORM_WALLET_ID` l'emporte toujours (le choix est alors refusé, 409). `GET …/platform-wallet` indique la `source` (`CONFIGURED`, `CHOSEN`, `NONE`). Sans aucun portefeuille : 503 `PLATFORM_WALLET_MISSING` avec l'indication de la marche à suivre. Tests : `ChosenPlatformWalletTest` (5), `PlatformWalletStoreIntegrationTest` (Postgres réel).

**À faire par une personne (spec administration) :** se connecter dans GO/Entry avec le compte qui doit recevoir les prélèvements de la plateforme (idéalement un compte dédié « plateforme », pas un compte personnel), puis appeler la route ci-dessus.

**Non résolu, à dire clairement :** le Core existant utilise déjà le client « compte de service » pour **libérer, rembourser, geler** un séquestre, les encaissements en espèces et le fonds de compensation (`KernelSettlementAdapter`, client `system`). Sans accès à ce compte, ces opérations ne pourront pas aboutir en réel : la retenue du prix fonctionne (jeton du payeur), mais le versement au livreur et à la plateforme après la livraison, non. Aucune correction n'est inventée ici : il faut décider avec Yowyob quel jeton (le nôtre) peut appeler ces routes, ou si le Kernel les ouvre au payeur.

### D-422 · Les envois d'un point relais n'apparaissent pas dans le profil client GO du compte (2027-01-01)

**Origine :** le mainteneur : « les annonces envoyées depuis un point relais POINT sont rattachées à ce point et non au compte Kernel utilisateur qui les envoie ; je n'ai plus à revoir ces annonces dans mon profil client sur GO avec le même compte. »

**Réalisé :** `CounterShipmentMask` retire des listes **client** les annonces et besoins pris à un guichet (table `gofp_relay_point_shipments`, D-415) : `GET /api/announcements/mine`, `GET /api/announcements/client/{id}`, `GET /api/delivery-needs/user/{id}`. Les **livreurs** continuent de voir ces annonces parmi les annonces ouvertes (`/nearby`) et de candidater ; POINT les lit par ses propres routes d'envois. Tests : `CounterShipmentsHiddenFromClientTest`, requêtes `IN` sur Postgres réel (`RelayPointShipmentPersistenceIntegrationTest`).
**Limites :** les envois créés au guichet avant D-415 n'ont pas de rattachement (ils restent dans le profil client) ; la lecture directe par identifiant et le fil de discussion restent possibles pour le propriétaire.

### D-423 · Un point relais confie un envoi du guichet directement à l'un de ses livreurs disponibles (2027-01-01)

**Origine :** le mainteneur : « depuis POINT on peut directement créer un envoi et lui attribuer directement un des livreurs, si disponible, du point relais, et la livraison commence immédiatement. »

**Décision :** exception **limitée** à la règle C-52 (on n'impose pas une course à un livreur qui n'a pas postulé) : un point relais peut affecter d'emblée **l'un de ses propres livreurs** (rôle d'équipe `RELAY_POINT_DRIVER`, flotte comprise) sur un envoi qu'il vient de créer. Les livreurs indépendants du marché restent soumis à C-52 (candidature ou invitation).

**Réalisé :** `RelayDispatchService` ; `GET /api/v1/gofp/relay-point-profiles/mine/shipments/dispatch/drivers` (livreurs du point avec leur disponibilité `AVAILABLE` / `BUSY` (livraison non terminée) / `PAUSED` (en pause) ; ni téléphone ni e-mail) ; `POST .../shipments/dispatch` (`{need, driverId}`, permissions `relay-point-shipment:create` **et** `:select`, donc propriétaire et gérant, pas l'opérateur ni le livreur). Le livreur est vérifié **avant** toute création (409 s'il est en pause ou occupé, 422 s'il n'est pas livreur de ce point : rien n'est créé) ; puis besoin créé pour le propriétaire, rattaché au point (D-415), livreur élu sur le champ : la livraison existe à l'état `ASSIGNED`, les codes de remise sont créés, le livreur est prévenu. Le paiement reste à faire par le propriétaire ou le gérant par le parcours habituel (D-230, séquestre) : tant qu'il n'est pas fait, la livraison est affectée mais non payée.

**Mécanique :** l'élection enregistrait la réponse du livreur par une porte gardée par `announcement:respond`, permission que le propriétaire d'un point n'a pas (et ne doit pas avoir). Ajout d'un chemin de confiance `respondOnBehalfOfCourier` (delivery-core) / `respondOnBehalf` (port), **utilisé uniquement** par cette affectation, après vérification du livreur par le point ; les rôles ne sont pas élargis.

**Preuves :** `RelayDispatchServiceTest` (5), `RelayCounterDispatchFullStackIT` sur PostgreSQL/Kafka/Redis réels (liste des livreurs, refus livreur en pause / d'un autre point, affectation → livraison `ASSIGNED` rattachée au point, second envoi au même livreur refusé car occupé ; isolation D-422 de bout en bout).

**Limites :** « commence immédiatement » = la livraison est affectée et le livreur prévenu ; elle ne passe à « ramassé » que lorsque le livreur agit. Aucun contrôle de zone ni de capacité du véhicule à l'affectation.

### D-424 · La recherche publique de points relais retrouve aussi un point dont le relais géo est dans un autre tenant (2027-01-01)

**Origine :** le mainteneur : « la recherche publique renvoie une liste vide pour ABC-STORE, alors que le point est approuvé, actif, à environ 3,5 km et avec 300 places libres. Le Core cherche son relais dans un tenant précis, alors que le redimensionnement le cherche sans tenant ; il faut vérifier le Core en ligne. » Et l'onglet « Trouver un point » de POINT n'affichait aucun point.

**Cause :** `RelayPointDirectoryService` lisait le relais géo (occupation, places libres, disponibilité) avec le **tenant de la plateforme** ; le redimensionnement et la mise à jour de capacité le lisent **sans tenant** (par son identifiant). Un relais provisionné sous un autre tenant (ceux d'avant le tenant unique) n'était donc pas trouvé ; l'erreur « introuvable » était avalée et le point **écarté de la recherche** (`proposable`). La réservation et la libération d'une place (dépôt, retrait) passaient par le même tenant fixe.

**Réalisé :** la recherche et la lecture d'occupation lisent le relais par son identifiant, sans tenant (`findHub(id, null)`) ; la vérification « le relais géo existe » à l'approbation fait de même (sinon un second relais aurait été créé pour un point qui en avait déjà un sous un autre tenant) ; la réservation et la libération d'une place réessaient avec le tenant propre du relais quand celui demandé ne le connaît pas (`RelayHubPortAdapter.inOwningTenant`, chemin courant inchangé, relais inconnu partout = même réponse « introuvable » qu'avant). POINT n'est pas modifié : son onglet relaie la réponse du Core.

**Preuves :** `RelayPointNearbySearchTest` (2 cas ajoutés, rouges avant), `RelayHubPortAdapterTest` (2 cas ajoutés), et `RelayNearbyOtherTenantHubFullStackIT` sur PostgreSQL/Kafka/Redis réels : un point ABC-STORE de 300 places, son hub déplacé sous un autre tenant, est retrouvé avec 300 places libres (le même test est rouge avec l'ancien code).

**Core en ligne :** la recherche publique de `tiibntick-core-dev` renvoie `[]` depuis quatre centres (Douala, Yaoundé, Bafoussam, Garoua) avec 200 km de rayon, ce qui est **cohérent** avec la cause mais ne la prouve pas (pas d'accès à sa base). À vérifier après déploiement de ce correctif : ABC-STORE doit apparaître. Aucune donnée n'est modifiée par ce correctif ; si d'autres points restent absents, lire leur `tenant_id` de relais (`tnt_geography.relay_hubs`) et leur état (approbation, capacité).

### D-425 · Les 48 opérations d'authentification ajoutées par le Kernel sont exposées par le Core (2027-01-01)

**Origine :** la directive du 2026-12-13 (le Core expose absolument toute opération `/api/auth/*` du Kernel sous `/api/v1/auth/*`) et le test `PlatformAuthControllerCoversKernelAuthTest`, devenu rouge lorsque la copie locale de l'OpenAPI du Kernel a été rafraîchie (2409 opérations). Constaté en testant la fusion de la PR #66 avec `main` : ce module n'avait pas été relancé avant.

**Réalisé :** 48 routes relais dans `PlatformAuthController` (sessions, appareils, passkeys, authentification par QR et par approbation, connexion par téléphone, TOTP, suppression de compte, applications connectées, contextes, sécurité, export, renommage d'un espace, `sync-token`, `switch-context`, `authorize`, etc.), sur le modèle des existantes : même chemin que le Kernel, même verbe, jeton et espace relayés tels quels, corps opaque. Les paramètres de requête acceptés par le Kernel (`limit`, `clientId`, `client_id`, `scope`) sont contrôlés (pas de caractère de contrôle, 512 caractères au plus) et encodés : une valeur ne peut pas ajouter un autre paramètre. Le test de couverture connaît maintenant `PATCH`.

**Preuves :** `PlatformAuthControllerCoversKernelAuthTest` (vert) ; `PlatformAuthControllerRelaysEachRouteTest` appelle **chaque** route du contrôleur par réflexion et vérifie chemin, verbe et jeton relayés, sans cas à écrire pour une route future.

**Limite :** relais non vérifiés contre le vrai Kernel (les corps et réponses sont opaques).

### D-426 · Refonte complète du README d'entrée, commitée directement sur `main` (2027-01-01)

**Origine :** le mainteneur : « Faire une mise à jour profonde et complète du README d'entrée de tiibntick-core directement sur main et pousser. » Directive donnée en texte libre, sans options.

**Écart à la règle du dépôt :** la règle « une branche dédiée par chantier, jamais de commit direct sur `main` » est **levée pour ce seul commit**, sur instruction explicite du mainteneur. Elle reste en vigueur pour tout le reste.

**Réalisé :** `README.md` réécrit à partir de l'état réel du code : 41 modules à la racine et 14 sous-modules Agency, couches L0 à L7, produits servis, seize rôles (`TntRole`), tenant unique et isolation par portée, clients de plateforme, cartographie de l'API, Kafka et Outbox, règles Liquibase, variables d'environnement avec leurs vrais défauts (PostgreSQL sur le port 5433, PostGIS 17), profils, tests d'intégration (`-am`, une JVM par classe), observabilité (état `DEGRADED`), chaîne de déploiement GitHub, miroir, GitLab, serveur de développement, carte de la documentation et règles de travail. Anciennes informations corrigées : version de PostgreSQL, port par défaut, pipeline GitLab obsolète, rôles (9 devenus 16), liste de contrôleurs périmée.

**Conséquence à connaître :** toute poussée sur `main` redéploie le Core de développement (chaîne `notify-yowyob`), y compris une poussée de documentation.

### D-427 · Ouvrir un paiement sans jamais interroger le Kernel avec le compte de service (2027-01-02)

**Origine :** le mainteneur, sur Go, « Assigner une mission » : « Impossible de préparer le paiement — The Kernel refused the payment operation (HTTP 403) » (deux `409` dans la console sur `…/selection/challenge`). Cause la plus probable, **non confirmée par les journaux du serveur** : avant le challenge d'escrow, `EscrowService` cherchait les portefeuilles du payeur et du livreur par `GET /api/payments/wallets/owner/{id}` avec le client « system » (compte de service du Core). Ce compte ouvre sa session par identifiant et mot de passe, or le Kernel répond `403 PORTAL_SIGN_IN_REQUIRED` à la connexion par mot de passe de ce client (constaté le 2027-01-02) ; sans jeton, la requête part sans `Authorization` et le Kernel répond 403 (commentaire de `KernelBridgeConfig`). L'état `DEGRADED` du Core en ligne (outbox de synchronisation des rôles en `DEAD`) va dans le même sens. Règle du 2027-01-01 : ne jamais bâtir une solution sur le compte de service.

**Lecture du code du Kernel (dépôt `Savhel/KSM_Kernel_Layer`, lecture seule, fournie par le mainteneur le 2027-01-02) — elle précise la cause :**
- `GET /api/payments/wallets/owner/{id}` (`WalletAccessGuard.requireOwner`, accès `READ`) n'est permis qu'au propriétaire du portefeuille, à un administrateur de son organisation ou d'une agence, ou à un compte de service **sans utilisateur** portant `platform:operate` / `system:admin`. Le compte `tnt-service` est un utilisateur machine : il ne peut donc **pas** lire le portefeuille d'un autre utilisateur → 403, quelle que soit sa connexion. Personne d'autre que le propriétaire ne peut lire ce portefeuille : l'annuaire alimenté par le propriétaire est la seule voie.
- `POST /api/payments/escrows/challenge` et `POST /api/payments/escrows` : pour le type de sujet **`DELIVERY`**, le Kernel exige `settlement:manage` (ou `platform:operate` / `system:admin`), réservé à son propre module de livraison (`SettlementController.MODULE_SUBJECTS`, ajouté le 2026-12-14) ; or le code de confirmation part sur le second facteur de l'**appelant**, donc le payeur doit appeler lui-même. Un payeur ordinaire recevait donc 403 même avec son propre portefeuille. Tout autre type de sujet est libre (`RETURN_GUARANTEE` passait déjà).
- Le compte `tnt-service` est bien dans `iwm.auth.sso.machine-accounts` (valeur par défaut) : la connexion du compte de service par mot de passe n'est **pas** refusée par la porte `PortalSignInGate` (le 403 `PORTAL_SIGN_IN_REQUIRED` que j'ai reçu visait un compte de personne). L'hypothèse de l'option 2 « connexion du compte de service refusée » est donc **abandonnée** ; reste à savoir si l'environnement du serveur de développement fournit bien son identifiant (`TNT_KERNEL_SERVICE_ACCOUNT_*`) et si `tnt-service` porte `settlement:manage`.
- Libérer, rembourser, geler, dégeler, trancher et annoncer un encaissement passent par `managed(...)` = `settlement:manage` : ces opérations **demandent** un compte de la plateforme, jamais le payeur ni le livreur. Ce n'est pas un défaut du Core mais la conception du Kernel : il faut une permission `settlement:manage` portée par un compte que nous possédons (à demander à Yowyob/Savio).

**Question posée au mainteneur (options telles qu'affichées) :**
1. **Corriger côté Core sans le compte de service (recommandé)** — le portefeuille du payeur se lit avec son propre jeton (`GET /wallets/mine`) ; celui du livreur est mémorisé dans une table du Core quand il ouvre son portefeuille avec son propre jeton ; un livreur sans portefeuille connu reçoit un message clair. Demande une décision D-427, des tests, et lève la consigne « aucune modification sur le core ».
2. **Demander à Yowyob ou Savio** — autoriser la connexion par mot de passe du compte de service, ou fournir un jeton machine. Contredit la règle de ne jamais dépendre de ce compte, mais débloque la démo le plus vite.

**Réponse du mainteneur (verbatim) :** « Oui corrige dans le Core avec l'option 1 »

**Réalisé :** le séquestre est ouvert sur le type de sujet propre à TiiBnTick `TNT_DELIVERY` (et non plus `DELIVERY`, réservé), pour les seuls appels envoyés au Kernel (les enregistrements locaux de règlement gardent `DELIVERY`) ; table additive `tnt_wallet_directory` (changeset 014, owner → wallet) et port `WalletDirectory` ; `EscrowService` lit le portefeuille du payeur par `GET /wallets/mine` (jeton du payeur, qui est l'appelant dans les trois parcours : sélection payée Go, paiement d'une livraison élue, commande Market) et celui du livreur dans l'annuaire, sinon par `GET /wallets/owner/{id}` **avec le jeton de l'appelant** (`walletOfOwnerAsCaller`) ; un refus 4xx de ce dernier vaut « inconnu » → 409 `WALLET_MISSING` « le livreur doit ouvrir son portefeuille », un 5xx reste un 503. L'annuaire se remplit par `GET/POST /billing/kernel-wallet/me` (réponse du Kernel au propriétaire lui-même) et par la lecture du portefeuille du payeur. `walletOfOwner` (compte de service) n'est plus utilisé à l'ouverture d'un paiement.

**Restes qui dépendent encore du compte de service (à signaler, non étendus) :** libération, remboursement, gel et dégel d'un séquestre, encaissements espèces, fonds de compensation, dettes, COD, compensations, et la part d'agence du livreur (`AgencyShareService.prepare`, qui ne fait jamais échouer le paiement : avec un 403 la part d'agence est ignorée et le livreur la garde). Le règlement de fin de livraison (libération, remboursement, gel) exige `settlement:manage` sur ce compte (voir la lecture du Kernel ci-dessus). Lu dans `TntServiceAccountBootstrapProperties` du Kernel : le compte `tnt-service` est créé **sans privilège** avec la seule permission `roles:provision` (la propriété `iwm.bootstrap.tnt-service.permissions` permet d'en ajouter, et le compte n'est créé que si `iwm.bootstrap.tnt-service.enabled=true`) ; `iwm.auth.sso.machine-accounts` l'exempte du portail. **Sans ajout de `settlement:manage` côté Kernel, libération, remboursement et gel répondent 403.** Le séquestre `DELIVERY` du Kernel est, lui, piloté par son propre module de livraison (`/api/deliveries`, `PaymentDeliverySettlementAdapter`) ; TiiBnTick pilote le séquestre avec ses propres livraisons, d'où le type `TNT_DELIVERY` et ce besoin de permission. À demander à Yowyob ou Savio ; non vérifié sur le serveur de développement.

**Limites :** un livreur qui n'a jamais ouvert son portefeuille depuis l'application n'est retrouvé que si le Kernel accepte la lecture par un autre utilisateur ; sinon il doit l'ouvrir une fois. Non vérifié contre le vrai Kernel.

### D-428 · Notifications : envoyer comme backend de plateforme par `platform-deliveries`, en option (2027-01-02)

**Origine :** le mainteneur : « concernant les notifications peux tu lire le code du kernel-core pour essayer de résoudre le problème qu'a tiibntick-core avec les notifications sans modifier le kernel-core bien sûr. » Directive en texte libre, sans options. Symptôme connu (sondes des 2026-12-15, 2026-12-16 et 2026-12-24) : tout `POST /api/notifications/deliveries` est refusé (403), aucun courriel, SMS ou WhatsApp ne part.

**Lecture du Kernel (dépôt `Savhel/KSM_Kernel_Layer`, lecture seule) :**
- `POST /api/notifications/deliveries` (`NotificationController.send`) exige `canWriteNotifications` = un **contexte utilisateur** portant `notifications:write` (ou `tenant:admin`, `iam:admin`, `system:admin`), plus `X-Tenant-Id` et `X-Organization-Id`, et une organisation **abonnée au service NOTIFICATION** (`OrganizationServiceEntitlementWebFilter` : 403 `ORGANIZATION_SERVICE_NOT_SUBSCRIBED`). Avec le jeton d'un utilisateur, l'espace et l'organisation viennent des claims du jeton, pas des en-têtes (`TenantWebFilter`). Le compte `tnt-service` du Kernel n'a que `roles:provision` : il ne peut pas envoyer par cette route. Une application « autorisée par une organisation » (`ApplicationGrant`) ne suffit pas non plus : `canWriteNotifications` commence par exiger un utilisateur.
- `POST /api/notifications/platform-deliveries` (`sendAsPlatform`) est la route prévue pour un **backend sans utilisateur** : clé d'application (`X-Client-Id` + `X-Api-Key`) valide, **aucun jeton utilisateur** (un `userId` dans l'authentification la refuse), service `NOTIFICATION` sur l'application, `clientId` dans la liste fermée `iwm.notifications.platform-senders` du Kernel (vide par défaut), `X-Tenant-Id` = l'espace du destinataire, aucune organisation : le message part par les canaux configurés par Yowyob, signé « Administration Yowyob » (`iwm.notifications.platform-sender-name`). Aucune permission, aucun abonnement, aucun compte de service.
- Un courriel exige toujours `recipientAddress` (`EmailSmtpSenderAdapter`) : le Kernel ne retrouve pas l'adresse d'un `recipientUserId` (déjà constaté, K20).

**Réalisé :** propriété `tnt.notify.kernel.platform-sender` (`TNT_NOTIFY_KERNEL_PLATFORM_SENDER`, **désactivée par défaut** : rien ne change tant qu'elle n'est pas activée). Activée, `KernelNotificationClient.send` et `sendInApp` passent par `platform-deliveries` avec le client de plateforme seul (clé d'API, pas de jeton), `X-Tenant-Id` = celui de l'appelant, sinon le tenant par défaut, sinon le tenant unique de la plateforme (D-211, `PlatformTenant`) — l'envoi ne part jamais sans tenant —, sans organisation. La sonde `POST /api/v1/admin/notifications/probe` avec `matrix: true` ajoute la combinaison `PLATFORM / tenant` (septième courriel) pour savoir si le Kernel accepte le Core, **avant** d'activer l'option.

**Précision du mainteneur (2027-01-02, texte libre) :** « tiibntick-core de clientId (tibntick-backend) sur le kernel-core a le service NOTIFICATION dans ses allowedServices. » La condition du service est donc remplie. Le Kernel laisse la liste vide par défaut (`platform-senders: ${IWM_NOTIFICATIONS_PLATFORM_SENDERS:}`, aucun des fichiers `.env*` d'exemple ne la règle) : il ne manque que cette variable.

**À demander à Savio / Yowyob (Kernel) :** régler `IWM_NOTIFICATIONS_PLATFORM_SENDERS=tibntick-backend` (le `clientId` exact du Core, comparé sans tenir compte de la casse) sur le Kernel de développement ; (le service `NOTIFICATION` est déjà porté par l'application) ; confirmer que les canaux de plateforme (SMTP, SMS, WhatsApp) sont configurés côté Kernel (le SMS répondait 503 le 2026-12-16). Le nom d'expéditeur affiché est celui de Yowyob : à valider côté produit.

**Limites :** non essayé contre le Kernel de développement ; l'option reste fermée tant que la sonde `PLATFORM / tenant` ne répond pas 200 ; le PUSH n'a toujours aucune route d'appareil dans la spec ; la préférence d'un utilisateur est appliquée par le Kernel dans l'organisation nulle (`organizationId` absent), donc les préférences saisies dans une organisation ne s'appliquent pas à ces envois.

### D-429 · Notifications : bascule automatique vers `platform-deliveries`, sans redémarrage (2027-01-02)

**Origine :** le mainteneur, à propos de D-428 (l'option `TNT_NOTIFY_KERNEL_PLATFORM_SENDER=true` à régler dans l'environnement du Core) : « peut tu arranger cela afin que l'on ai pas a redémarré le core quand on aura 200 avec "status":"SENT" ? » Directive en texte libre, sans options.

**Décision (hypothèse retenue, faute d'options proposées) :** au lieu d'un interrupteur réglé à la main, un mode **`AUTO`, par défaut**, qui remplace l'option booléenne de D-428 (non fusionnée, donc sans migration) :
- `tnt.notify.kernel.platform-sender` ∈ `OFF` | `AUTO` (défaut) | `ON` (`TNT_NOTIFY_KERNEL_PLATFORM_SENDER`).
- `AUTO` : chaque envoi essaie d'abord `platform-deliveries` (clé d'API seule). Si le Kernel répond **401, 403, 404 ou 405** (client pas encore listé dans `iwm.notifications.platform-senders`, ou build du Kernel sans cette route), rien n'a été envoyé : le message part par `/deliveries` avec le compte de service, comme avant, et la route de plateforme n'est plus interrogée pendant `tnt.notify.kernel.platform-sender-retry-after` (5 minutes par défaut, `TNT_NOTIFY_KERNEL_PLATFORM_SENDER_RETRY_AFTER`). Passé ce délai, elle est réessayée : dès que Savio pose `IWM_NOTIFICATIONS_PLATFORM_SENDERS=tibntick-backend`, la bascule se fait toute seule, **sans redémarrage ni action**, au plus 5 minutes plus tard. Toute autre erreur (400 message invalide, 5xx, délai dépassé) est la réponse du Kernel sur ce message et n'est **pas** transformée en repli.
- `ON` : uniquement la route de plateforme, un refus est remonté. `OFF` : uniquement `/deliveries`, comportement d'avant D-428.
- `GET /api/v1/admin/notifications/channel-plan` rend en plus `platformSender` = `{mode, state, retryAt?}` avec `state` = `ACCEPTED` (le Kernel a accepté), `REFUSED` (refusé, réessayé à `retryAt`) ou `UNKNOWN` (pas encore essayé depuis le démarrage) : l'administrateur voit où en est la bascule sans lire les journaux. Un journal `INFO` signale l'acceptation, un `WARN` (une fois par refus) signale le repli.

**Effet de bord à connaître :** tant que le Kernel refuse la route, chaque envoi coûte au plus un appel refusé toutes les 5 minutes (pas un par message). Le message d'expéditeur côté destinataire devient « Administration Yowyob » dès que la route est acceptée (voir D-428).

**Limites :** non essayé contre le Kernel de développement ; l'état est en mémoire (repart à `UNKNOWN` au redémarrage, une seule requête refusée suffit à le retrouver) et propre à chaque instance du Core.

### D-430 · Relecture du Kernel : tenant/organisation des notifications et portefeuille de plateforme (2027-01-02)

**Origine :** le mainteneur, relayant Savio : TiiBnTick n'a besoin ni d'organisation ni de tenant d'envoi spécifique pour les notifications (`TNT_NOTIFY_KERNEL_DEFAULT_TENANT_ID`, `TNT_NOTIFY_KERNEL_DEFAULT_ORGANIZATION_ID`), ni de `TNT_PAYMENTS_PLATFORM_WALLET_ID` ni d'un portefeuille de plateforme défini pour les paiements ; « peux tu faire des analyses plus approfondies du code du kernel-core afin de vérifier si on a rien loupé ? » Directive en texte libre, sans options. Ensuite : le mainteneur a demandé où se trouve le code du Kernel lu et si le commit `6a42f6a` était le plus récent (GitHub indiquait `7222b54`).

**Version lue :** clone en lecture seule de `Savhel/KSM_Kernel_Layer`. Le clone était à `6a42f6a` ; une récupération (`git fetch`) l'a amené à `825bc62` (PR #287, 2027-01-02 15:20), qui contient `7222b54` et `6a42f6a` comme ancêtres. Entre `6a42f6a` et `825bc62`, aucun fichier des modules paiement et notification n'a changé (seulement la lecture en base des droits des services et l'application publique sans clé) : les conclusions de D-427 et D-428 tiennent.

**Notifications (route `platform-deliveries`) :**
- L'organisation n'est pas nécessaire : la route n'en lit aucune (`organizationId` nul), les canaux sont ceux de Yowyob. `TNT_NOTIFY_KERNEL_DEFAULT_ORGANIZATION_ID` ne sert qu'au repli `/deliveries` (compte de service).
- Le tenant est nécessaire **dans la requête** : pour un appel par clé seule, le Kernel ne le déduit pas de l'application cliente (`ApiKeyServerAuthenticationConverter` ne le lit que dans `X-Tenant-Id` ou dans un jeton de session) et répond « X-Tenant-Id is required: it names the recipient's space » sans lui. En revanche il n'a pas besoin d'être **configuré** : le Core envoie celui de l'appelant, sinon le tenant unique de la plateforme (`PlatformTenant`, D-211), déjà utilisé par `platformTenant()` (D-428). `TNT_NOTIFY_KERNEL_DEFAULT_TENANT_ID` peut donc rester vide tant que le tenant unique du Core est bien celui du Kernel.

**Paiements :**
- Le Kernel n'a aucune notion de « portefeuille de plateforme » global : un séquestre exige au moins une part et que le portefeuille payeur ne soit pas bénéficiaire (`Escrow.validateShares`), **aucune part PLATFORM n'est obligatoire**. Quand une part PLATFORM existe (`SettlementSplitCalculator`), elle exige un `walletId`, et une part nulle est simplement omise.
- Le module de livraison du Kernel lui-même désigne le portefeuille de plateforme par sa propre configuration (`payment.checkout.commission.wallet-owner-id`, refus « PLATFORM_WALLET » s'il manque) et le crée à la demande ; le Core n'a pas d'endpoint équivalent sans compte de service.
- Côté Core, `EscrowService.createIntent` refuse (503 `PLATFORM_WALLET_MISSING`) dès qu'aucun portefeuille n'est configuré ou choisi, **même si la part plateforme est nulle**. C'est un choix du Core, pas une contrainte du Kernel. Le portefeuille de plateforme n'est réellement requis que si le taux de commission est supérieur à 0. Le choix par un administrateur (D-421, `POST /api/v1/admin/payments/platform-wallet`) est déjà la voie sans variable d'environnement.

**Suite (non réalisée, à décider) :** rendre le portefeuille de plateforme facultatif quand la part plateforme est nulle (taux 0). Non fait : cela touche l'argent, et la colonne `platform_wallet_id` du miroir d'intention doit être vérifiée ; sans décision sur le taux de commission attendu pour TiiBnTick, rien n'est changé.
