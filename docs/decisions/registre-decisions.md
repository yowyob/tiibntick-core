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
