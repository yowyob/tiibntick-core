# identity-foundation — audit identity/ (actor, organization, tp, administration) + foundation/ (event-kernel, i18n-kernel, common, auth, roles, platform-gateway, i18n)

## Résumé
- État général : fondations solides (filtre de compte, filtrage des claims admin forgeables D-162, confirmation des rôles scopés D-176, relais d'outbox, consommateur idempotent, journal admin immuable, catalogue i18n). Les défauts se concentrent sur les périmètres « tiers » (tp-core) et sur le cycle de vie des clés plateforme.
- Risque 1 : tp-core — KYC et fidélité sans lien avec l'appelant (lecture/validation de n'importe quel tiers, double dépense de points, notes fabricables).
- Risque 2 : clés d'API des plateformes — une clé révoquée peut être ressuscitée par `rotate`, portée par défaut `*` traitée comme joker admin par l'évaluateur, aucun test ni journal immuable sur ce cycle de vie, aucune limitation de débit.
- Risque 3 : données personnelles — aucun export/effacement/conservation, positions et profils lisibles par tout utilisateur authentifié, KYC acteur qui jette le document soumis.
- Aucune compilation ni exécution (lecture seule).

## Constats

### IDF-001 · KYC des tiers : lecture et validation de n'importe quel tiers (BOLA) · bloquant · autorisation / données personnelles · confiance haute
- Où : `identity/tnt-tp-core/src/main/java/com/yowyob/tiibntick/core/tp/adapter/in/web/TpKycController.java:57-103` ; `.../application/service/TpKycService.java:50,88,120,148,153`
- Constat : `getLatest`/`getHistory` (permission `actor:read`) prennent un `thirdPartyId` du chemin sans le rattacher à l'appelant (seul le tenant filtre). `approve`/`reject` (`actor:approve`) travaillent sur un `kycRecordId` quelconque. `KycRecordResponse` expose numéro de document, expiration, motif de rejet. `actor:read` est détenu par FREELANCER, PERMANENT_DELIVERER, AGENCY_HUB_OPERATOR, SUPPORT_AGENT…, `actor:approve` par AGENCY_MANAGER et ORG_ADMIN (grille `TntRole`).
- Pourquoi c'est grave : tout livreur indépendant lit le dossier d'identité de tout tiers de la plateforme ; tout gérant d'agence valide ou rejette le KYC de tiers qui ne dépendent pas de lui (tenant unique D-216 = toute la plateforme). Fuite de données personnelles et contournement du contrôle d'identité.
- Correctif proposé : restreindre la lecture à soi-même ou aux rôles de conformité (nouvelle permission dédiée, ex. `tp-kyc:read`), vérifier le rattachement tiers↔organisation de l'approbateur, interdire l'auto-approbation, journaliser lecture et décision dans `tnt_admin_actions` (effort : M)

### IDF-002 · Fidélité : double dépense de points et crédit manuel non idempotent · bloquant · intégrité financière · confiance haute
- Où : `identity/tnt-tp-core/src/main/java/com/yowyob/tiibntick/core/tp/application/service/LoyaltyService.java:47-48,73-80,100-106,129` ; `.../adapter/out/persistence/LoyaltyAccountRepositoryAdapter.java:29-37`
- Constat : `redeem` lit le compte, calcule puis sauvegarde la ligne entière (existsById + save) sans version ni verrou et sans idempotence par `invoiceId` : deux requêtes concurrentes dépensent deux fois le solde. `earn` (route web, `billing:write`) passe par `credit` sans déduplication (seul le chemin Kafka `creditCompletedDelivery` utilise `recordTransactionOnce`), points non bornés, `missionId` libre. `getOrCreateAccount` : exists puis insert (course → violation d'unicité) et le `GET` crée le compte.
- Pourquoi c'est grave : création/destruction de valeur monétaire (1 point = 5 XAF) par rejeu ou concurrence.
- Correctif proposé : `@Version`/UPDATE conditionnel (`WHERE points >= :n`), idempotence sur `invoiceId` et `missionId` via la table de transactions pour tous les chemins, plafond par appel, upsert atomique (effort : M)

### IDF-003 · `rotateApiKey` ressuscite une clé révoquée et n'est pas transactionnelle · important · clés d'API · confiance haute
- Où : `foundation/tnt-platform-gateway-core/src/main/java/com/yowyob/tiibntick/core/platformgateway/application/service/PlatformClientAdminService.java:166-190` (voir aussi `:147` `issueApiKey`)
- Constat : aucune vérification du statut de l'ancienne clé : une clé REVOKED est réécrite en ROTATING avec une fenêtre de grâce (la résolution accepte ACTIVE/ROTATING). Trois écritures successives (nouvelle clé, ancienne clé, historique) sans `TransactionalOperator` ; `issueApiKey`/`rotate` restent possibles sur un client DECOMMISSIONED ; `updateClient` peut repasser DECOMMISSIONED → ACTIVE ; `graceWindow` non borné, `expiresAt` passé accepté.
- Pourquoi c'est grave : une révocation d'urgence (clé compromise) peut être annulée par une rotation ; un échec partiel laisse deux clés actives sans historique.
- Correctif proposé : refuser la rotation hors ACTIVE/ROTATING, machine à états du client, borner la grâce, envelopper dans une transaction (effort : S)

### IDF-004 · Une clé plateforme porteuse de `*` passe tous les `@RequirePermission` · important · autorisation · confiance moyenne
- Où : `foundation/tnt-platform-gateway-core/.../adapter/in/web/PlatformClientAuthenticationToken.java:55-66` ; `foundation/tnt-roles-core/.../application/service/TntPermissionEvaluator.java:219` ; `PlatformClientAdminService.java:81` (portée `*` par défaut)
- Constat : les autorités du jeton plateforme sont les portées brutes, dont `*`, accordée par défaut à la création d'un client. L'évaluateur lit les autorités et `PermissionMatcher.matchesBase("*")` accepte tout. Sur les chaînes plateforme (auth, sso, onboarding, platform, litiges, ventes), un backend avec `*` satisfait donc n'importe quel `@RequirePermission`, sans utilisateur final transmis.
- Pourquoi c'est grave : deux vocabulaires (portées de clé vs permissions d'utilisateur) confondus ; le moindre privilège est inopérant sur ces routes.
- Correctif proposé : ne pas projeter les portées en autorités métier (préfixe `SCOPE_`) ou refuser `*` plateforme dans l'évaluateur ; retirer `*` du défaut de création (effort : M)

### IDF-005 · Registre des portées incomplet : MARKET/LINK impossibles à accorder · important · clés d'API · confiance haute
- Où : `.../platformgateway/application/service/PlatformScopeRegistry.java:22-29,64` ; `.../config/TntPlatformGatewaySecurityConfig.java:111-112`
- Constat : le registre ne connaît que AUTH, SSO, ONBOARDING, DISPUTE, SALES, alors que la chaîne `/api/v1/platform/**` exige `MARKET:*` ou `LINK:*`. `replaceScopes` rejette ces portées comme invalides.
- Pourquoi c'est grave : les clients Market/Link ne peuvent ouvrir ces routes qu'avec `*` : moindre privilège impossible, aggrave IDF-004.
- Correctif proposé : déclarer MARKET et LINK (avec sous-ressources utiles) dans le registre, test d'alignement registre↔chaîne (effort : S)

### IDF-006 · Cycle de vie des clés d'API sans test, sans journal immuable, sans limitation de débit · important · tests / audit / disponibilité · confiance haute
- Où : `.../platformgateway/application/service/PlatformClientAuthenticationService.java:137`, `PlatformClientAuditRecorder.java:37`, `PlatformClientAdminService.java` (create/issue/rotate/revoke/replaceScopes/updateClient) ; tables `tnt_client_audit_logs` (`changes/005_create_client_audit_logs_table.sql`)
- Constat : (a) `PlatformClientAuthenticationService`, `PlatformClientAdminService`, `ApiKeyHashingService`, `PlatformApiKeyWebFilter` n'ont aucun test dédié (chemin critique : authentification, rotation, révocation, portées). (b) Les mutations d'administration n'écrivent pas dans `tnt_admin_actions` (seulement `createdBy`/`revokedBy`) alors que notify, wallet, market, actor, tp l'utilisent ; `replaceScopes` ne garde pas l'historique des portées précédentes. (c) Aucune limitation de débit ni verrouillage ; un clientId inconnu provoque une lecture en base à chaque requête (pas de cache négatif) ; chaque tentative (succès comme échec) déclenche un INSERT d'audit en fire-and-forget et un UPDATE `last_used` ; pas de rétention/purge de `tnt_client_audit_logs`.
- Pourquoi c'est grave : l'authentification des backends est le point d'entrée le plus sensible et personne ne détecterait une régression ; une rafale d'appels non authentifiés amplifie les écritures en base et fait croître la table sans borne.
- Correctif proposé : tests (clé valide/expirée/révoquée/ROTATING, grâce, portées) ; enregistrer chaque mutation via `IAdminActionRecorder` ; cache négatif court + limiteur par IP/clientId ; rétention paramétrée (effort : L)

### IDF-007 · Notation : notes fabricables (actor-core et tp-core) · important · intégrité métier · confiance haute
- Où : `identity/tnt-actor-core/.../adapter/in/web/FreelancerController.java:243-258` (même schéma `DelivererController.java:221`) → `.../application/service/ActorRatingService.java` ; `identity/tnt-tp-core/.../application/service/RatingService.java:47`
- Constat : `POST /{actorId}/rate` n'exige que `isAuthenticated()` ; le service n'établit aucune preuve de livraison, aucune déduplication ni limite, et `ratedByActorId` vient du corps sans vérification contre l'authentification. Côté tp-core la déduplication (livraison, noteur, sujet) existe, mais `missionId` vient de la requête sans vérifier qu'elle existe, est terminée et implique les parties : un `missionId` inventé = notes illimitées.
- Pourquoi c'est grave : la réputation pilote le matching des livreurs ; un acteur peut gonfler ses notes ou saboter un concurrent.
- Correctif proposé : dériver le noteur du JWT, exiger une livraison terminée reliant noteur et sujet, unicité (livraison, noteur, sujet), supprimer la route actor-core ou la déléguer à tp-core (effort : M)

### IDF-008 · Le dossier KYC soumis est jeté · important · bug fonctionnel / données · confiance haute
- Où : `identity/tnt-actor-core/.../application/service/ActorKycService.java:50-77` ; `.../adapter/in/web/ActorKycController.java` ; validation `KycSubmitRequest`
- Constat : `documentUrl` et `documentType` sont obligatoires (`@NotBlank`) et copiés dans `SubmitKycCommand`, mais `submitKyc` ne fait que passer le statut à UNDER_REVIEW : rien n'est stocké. `validateKyc` (l.90) ne contrôle ni la machine à états (PENDING → VERIFIED possible), ni l'auto-validation (officier = acteur).
- Pourquoi c'est grave : le validateur n'a rien à examiner, le KYC est vérifié « à l'aveugle » ; la validation peut se faire en une étape et par soi-même.
- Correctif proposé : persister document (clé de stockage) et type, imposer les transitions, interdire officier = acteur, journaliser la décision (effort : M)

### IDF-009 · Évaluateur : portée `#ORGANIZATION:` jamais reconnue et portée d'agence écartée · important · autorisation · confiance moyenne
- Où : `foundation/tnt-roles-core/.../application/service/TntPermissionEvaluator.java:162-178,216-232` ; `.../adapter/out/permission/LocalReactivePermissionResolver.java:161`
- Constat : `matches()` ne traite que `#AGENCY:<id du jeton>`, `#SYSTEM`, `#TENANT` (ces deux derniers sans contrôle d'identifiant). Le résolveur de repli en base produit `#ORGANIZATION:<id>` : ces permissions sont toujours refusées. À l'inverse `expandWithRolePermissions` supprime le suffixe de portée d'un jeton `ROLE_X#AGENCY:A` : les permissions par défaut sont non scopées, `@RequirePermission` ne distingue pas l'agence A de B (le contrôle d'objet est laissé à chaque service). Seul le cas AGENCY est testé (`TntPermissionEvaluatorTest:87-105`).
- Pourquoi c'est grave : comportement différent selon que la permission vient du JWT ou de la base ; faux refus pour les rôles d'organisation et faux sentiment de cloisonnement par agence.
- Correctif proposé : gérer `#ORGANIZATION:` (comparaison à l'organisation du contexte), conserver la portée lors de l'expansion, tests de non-régression des deux chemins (effort : M)

### IDF-010 · `AdminActionJournal` : l'action sensible réussit sans trace · important · audit · confiance haute
- Où : `identity/tnt-administration-core/.../application/service/AdminActionJournal.java:40-41,61-62` ; `.../resources/db/changelog/.../006-admin-actions-journal.sql`
- Constat : `record()` retourne `Mono.empty()` sans écrire si acteur, action, type ou objet est nul ; les erreurs d'écriture sont avalées (`ADMIN_ACTION_UNRECORDED` en log seulement). Le déclencheur BEFORE UPDATE/DELETE est au niveau ligne : pas de protection TRUNCATE, pas de chaînage de hachage.
- Pourquoi c'est grave : le journal « immuable » peut avoir des trous silencieux et un administrateur base de données peut le vider.
- Correctif proposé : échec explicite si l'identité manque, politique configurable (fail-closed pour les actions les plus sensibles), alerte sur compteur d'échecs, trigger TRUNCATE (effort : S)

### IDF-011 · Profils : mises à jour perdues et `findById` ignorant le tenant · important · cohérence des données · confiance moyenne
- Où : `identity/tnt-actor-core/.../adapter/out/persistence/FreelancerR2dbcRepositoryAdapter.java:60-62,79-86` ; `RelayOperatorR2dbcRepositoryAdapter.java:41-42` ; `DelivererLocationService.updateLocation`
- Constat : pas de `@Version` sur les profils ; `save` = `existsById` puis UPDATE de toute la ligne : un ping GPS (fréquent) et une notation ou une association concurrente s'écrasent mutuellement. `findById(tenantId, id)` ignore `tenantId` (`repository.findById(id)`) pour Freelancer et RelayOperator, alors que Deliverer utilise `findByIdAndTenantId`.
- Pourquoi c'est grave : pertes silencieuses de note ou de statut ; faille latente si le tenant unique (D-216) est levé.
- Correctif proposé : UPDATE ciblé de la position, `@Version` sur les agrégats, filtre tenant systématique (effort : M)

### IDF-012 · Aucun droit des personnes concernées : export, effacement, conservation · important · données personnelles · confiance moyenne
- Où : transversal (`identity/*`, `foundation/*`) ; recherche de `erase|anonymi|purge|gdpr|retention|2024/017` vide hors purges techniques
- Constat : aucun endpoint ni job d'export, d'effacement/anonymisation ou de conservation pour profils, positions, KYC (numéro de document en clair `document_number VARCHAR(100)`, clés de stockage selfie/document : `tnt-tp-core` migration 001 l.93-95), historiques de notation. Pas d'enregistrement des lectures de dossiers personnes (`UserAdminController`, `/api/v1/admin/persons`) dans le journal.
- Pourquoi c'est grave : obligation légale (loi 2024/017) sans mécanisme ; impossible de répondre à une demande d'effacement ni de prouver qui a lu un dossier.
- Correctif proposé : spécifier puis implémenter export/effacement par `tnt_user`, durées de conservation, journal d'accès aux dossiers sensibles, chiffrement des numéros de pièces (effort : L)

### IDF-013 · Exposition de positions et de données de contact à tout utilisateur authentifié · important · données personnelles · confiance moyenne
- Où : `identity/tnt-actor-core/.../adapter/in/web/FreelancerController.java:179-187` (`/zone/{zoneId}/available`), `:329-340` (`/org/{orgId}/owner`) ; `ProfilePhotoController.java` (`GET /{actorId}/photo/content`, `isAuthenticated()` seul)
- Constat : la liste des livreurs disponibles d'une zone renvoie leurs coordonnées GPS (`FreelancerProfileResponse.locationLat/Lng`) ; `findOwnerByOrg` renvoie le profil du propriétaire avec position et identité (nom, téléphone, e-mail, photo) ; la photo de n'importe quel acteur est servie à tout compte connecté.
- Pourquoi c'est grave : traçage de personnes et collecte de coordonnées par un simple compte client. (La photo est publique par décision de produit, la position et les contacts non.)
- Correctif proposé : réduire les réponses publiques (position arrondie ou supprimée, identité minimale), permission explicite pour l'annuaire de zone (effort : S)

### IDF-014 · Noyau d'événements : cohérence de publication et idempotence non atomique · important · fiabilité · confiance moyenne
- Où : `foundation/yow-event-kernel/.../application/service/EventPublisherService.java` (`@Transactional publish`) ; `.../adapter/kafka/consumer/IdempotentRecordInterceptor.java:70,100`
- Constat : la publication directe vers Kafka a lieu avant le commit de la transaction appelante : un rollback laisse un événement fantôme (compromis documenté). L'intercepteur d'idempotence vérifie puis marque (non atomique, ouvert en cas de dépassement de délai) : au mieux « au moins une fois ». 28 modules passent par `PublishEventUseCase` mais 32 fichiers utilisent `KafkaTemplate` directement : approches de publication hétérogènes.
- Pourquoi c'est grave : doublons ou événements fantômes sur les chemins financiers/livraison si les consommateurs ne sont pas eux-mêmes idempotents.
- Correctif proposé : écrire l'outbox dans la transaction métier pour les agrégats sensibles et laisser le relais publier ; clé d'idempotence métier côté consommateur ; migrer les `KafkaTemplate` directs (effort : L)

### IDF-015 · `AccountGateWebFilter` : cache vidé brutalement, invalidation locale, défaut OBSERVE · important · authentification / disponibilité · confiance moyenne
- Où : `foundation/tnt-auth-core/.../adapter/in/web/AccountGateWebFilter.java` ; `.../config/TntUserGateProperties.java` (`mode = OBSERVE`, `cacheMaxEntries = 50_000`) ; `identity/tnt-actor-core/.../adapter/out/user/GateCacheInvalidationListener.java:23`
- Constat : au-delà de la taille maximale le cache est entièrement vidé (`clear()`) : pic de lectures base ; l'invalidation sur sanction est locale à l'instance (les autres attendent le TTL de 60 s, assumé D-293) ; le défaut applicatif reste OBSERVE : tant que `ENFORCE` n'est pas activé en production les bannissements ne bloquent personne (décision de déploiement D-293 non prise).
- Pourquoi c'est grave : une personne bannie reste servie ; risque de tempête de lectures à la saturation.
- Correctif proposé : éviction Caffeine (taille + TTL), diffusion Kafka de l'invalidation (comme `PermissionCacheInvalidationListener`), checklist de déploiement qui force `ENFORCE` (effort : S)

### IDF-016 · Validation JWT parallèle divergente et clé jamais rafraîchie · amélioration · authentification · confiance haute
- Où : `foundation/tnt-auth-core/.../application/service/TntJwtValidator.java:73-78` ; `KernelPublicKeyProvider.java:47-57`
- Constat : `TntJwtValidator` lit `tenant_id`, `actor_id`, `organization_id`, `agency_id` alors que le convertisseur réel utilise `tid`, `actor`, `oid`, `aid`. La clé du Kernel est chargée une fois au démarrage (`.block(15 s)`), sans rotation. Seul usage en production : `AuthApplicationService.logout` (Go) qui appelle `isValid(token)` sans rien révoquer. Le resource server n'impose ni `iss` ni `aud` (documenté dans `application.yml`).
- Pourquoi c'est grave : contrat de claims double, trompeur ; une rotation de clé Kernel casse tout jusqu'au redémarrage si ce code est un jour utilisé.
- Correctif proposé : supprimer ou aligner sur le convertisseur, ajouter validation `iss`/`aud` au resource server, tests (effort : S)

### IDF-017 · `@RequirePermission(required=false)` : sémantique incohérente · amélioration · autorisation · confiance haute
- Où : `foundation/tnt-roles-core/.../adapter/in/web/TntPermissionAspect.java:66,89-90,107-112` ; `RequirePermission.java`
- Constat : avec `required=false` sur un `Flux`, aucun contrôle (`Mono.empty()`), sur un `Mono` le refus reste appliqué ; la javadoc annonce « procéder sans authentification ». Aucun des 562 usages ne l'emploie. Type de retour non supporté → `UnsupportedOperationException` à l'appel. Aucun test direct de l'aspect dans roles-core.
- Pourquoi c'est grave : un futur `required=false` sur un Flux désactiverait silencieusement le contrôle.
- Correctif proposé : supprimer le paramètre ou l'aligner et le tester ; test de l'aspect pour Mono/Flux/refus (effort : S)

### IDF-018 · Repli en base à chaque refus : amplification · amélioration · performance · confiance moyenne
- Où : `foundation/tnt-roles-core/.../application/service/TntPermissionEvaluator.java:125-138`
- Constat : chaque refus sur le chemin rapide provoque un appel au résolveur de base (cache 300 s via le décorateur, mais `onErrorReturn(false)` silencieux). `resolvePermissions(ctx)`/`can(ctx, …)` raisonnent sur les autorités de l'appelant et non sur `ctx.userId()`.
- Pourquoi c'est grave : requêtes refusées en rafale → charge base ; erreurs de base masquées en refus.
- Correctif proposé : cache négatif, journaliser les erreurs, supprimer ou corriger les surcharges `ctx` (effort : S)

### IDF-019 · Attribution d'une décision d'administration prise dans la requête · amélioration · audit · confiance haute
- Où : `identity/tnt-organization-core/.../adapter/in/web/FreelancerOrgController.java:121,155` (et `suspend`)
- Constat : `verify`/`blacklist` reçoivent `@RequestParam UUID adminActorId` du client (non dérivé de l'authentification) ; ces décisions ne passent pas par le journal immuable.
- Pourquoi c'est grave : attribution usurpable d'une décision de liste noire.
- Correctif proposé : prendre l'acteur du contexte, enregistrer via `IAdminActionRecorder` (effort : S)

### IDF-020 · `TenantPathGuardWebFilter` limité au chemin · amélioration · isolation des tenants · confiance moyenne
- Où : `foundation/tnt-auth-core/.../adapter/in/web/TenantPathGuardWebFilter.java:55`
- Constat : ne garde que `/api/v1/tenants/{id}/…` ; un tenantId en paramètre, corps ou en-tête n'est pas contrôlé ; ignoré si les permissions contiennent `*` (TNT_ADMIN lit tout tenant en GET, audité). Impact réduit par D-216.
- Pourquoi c'est grave : fausse impression de garde-fou général.
- Correctif proposé : documenter la limite ou ajouter un contrôle générique du `tenantId` explicite (effort : S)

### IDF-021 · Adresse IP d'audit usurpable · amélioration · audit · confiance haute
- Où : `.../platformgateway/adapter/in/web/PlatformApiKeyWebFilter.java` et `PlatformClientTenantHeaderAuthenticationFilter.java` (méthode `resolveIp` dupliquée)
- Constat : prend le premier élément de `X-Forwarded-For` ; aucun réglage `forward-headers` trouvé dans `application.yml`.
- Pourquoi c'est grave : le journal d'accès des clients peut être falsifié par l'appelant.
- Correctif proposé : s'appuyer sur la gestion des en-têtes transmis du serveur avec proxys de confiance, factoriser (effort : S)

### IDF-022 · `NoOpYowAuthTntAdapter` `@Primary` sans condition · amélioration · configuration · confiance moyenne
- Où : `foundation/tnt-auth-core/.../config/TntAuthAutoConfiguration.java:46-51`
- Constat : le `@ConditionalOnMissingBean` est commenté ; l'adaptateur `ActorCoreYowAuthTntAdapter` utilise `@ConditionalOnMissingBean(name = "noOpYowAuthTntAdapter")` (Javadoc : ce dernier est « enregistré à défaut »), mais le NoOp reste prioritaire s'il est présent.
- Pourquoi c'est grave : l'adaptateur réel peut être masqué selon l'ordre d'assemblage ; le contexte (actorId, agence) serait vide sans erreur.
- Correctif proposé : rétablir la condition sur absence de bean, test d'assemblage dans bootstrap (effort : S)

### IDF-023 · Code mort et documentation trompeuse · amélioration · maintenabilité · confiance haute
- Où : `foundation/tnt-common-core/.../aop/TntAuditAspect.java` (l.123), `TenantValidationAspect.java` (l.88), `@Audited`/`@TenantScoped`/`TntAuditEventPort` : aucun usage ni implémentation ; `foundation/tnt-platform-gateway-core/.../PlatformScopeAspect` + `@RequirePlatformScope` : aucun contrôleur ; `foundation/yow-event-kernel/.../OutboxPollerService.java` + `OutboxEntry*` / table `outbox_entries` (désactivé mais javadoc « tourne pour de vrai »)
- Constat : `EventPublisherService` annonce « pas de relais, pas de réessai » alors que `OutboxRelayService` existe (R2, 2026-11-26) ; la javadoc de `TntRoleAssignmentAdminController` parle d'un « tenant plateforme » contraire à D-159/D-215 ; `Money.of(long, String)` dit « unités mineures » mais utilise `BigDecimal.valueOf(amount)` (unités majeures, piège ×100 hors XAF). `TntAuditAspect.auditMono` enregistre « SUCCESS » sur Mono vide (`doOnSuccess`) et s'abonne hors contexte réactif.
- Pourquoi c'est grave : un développeur croira qu'un audit ou un cloisonnement existe là où il n'y a rien ; piège monétaire.
- Correctif proposé : supprimer le code mort ou le câbler, corriger les javadocs, corriger ou renommer `Money.of` (effort : S)

### IDF-024 · `tnt_user_history` « append-only » par convention seulement · amélioration · audit · confiance haute
- Où : `identity/tnt-actor-core/src/main/resources/db/changelog/migrations/V5__create_tnt_user.sql`
- Constat : l'immutabilité annoncée n'est qu'un commentaire, contrairement à `tnt_admin_actions` (trigger).
- Pourquoi c'est grave : l'historique des sanctions et du KYC identité peut être modifié sans trace.
- Correctif proposé : même trigger que `tnt_admin_actions` via un nouveau changeset (effort : S)

### IDF-025 · Divers à faible risque · amélioration · qualité · confiance moyenne
- `foundation/yow-i18n-kernel` `I18nPublicController` : ETag = `String.hashCode()` 32 bits, nombre de `ns` non borné ; `ActorRating.addRating` arrondit puis recalcule (dérive cumulative) ; `KernelRoleSyncWorker` : NPE d'analyse JSON levée hors du Mono (l'entrée reste PROCESSING jusqu'au balayage) ; `TntAdministrationController` utilise `@PreAuthorize("hasAuthority('administration:…')")` (contrôleur) **et** `@RequirePermission` (service) : deux mécanismes, et les autorités sans `*` n'honorent pas les jokers (`hasAuthority` ne comprend pas `resource:*`) ; `invokeRolesCoreProvisioning` (`TntAdministrationApplicationService.java:303-318`) appelle `TntRoleInitializationService` par réflexion alors que la dépendance Maven existe, et avale toute erreur (rôles canoniques non provisionnés sans signal) ; `SuspensionLiftingJob.run` sans ShedLock (traitements en double sur plusieurs instances, protégés par version optimiste).
- Correctif proposé : traiter au fil de l'eau (effort : S chacun)

## Fonctions métiers manquantes ou incomplètes

### IDF-M-001 · Droits des personnes (export, effacement, conservation) · important · confiance moyenne
- Où : voir IDF-012
- Constat : aucune fonction d'export de dossier, d'anonymisation ou de durée de conservation pour profils, KYC, positions, évaluations.
- Pourquoi c'est grave : non-conformité légale et impossibilité de répondre à une demande.
- Correctif proposé : spécification dans `docs/plateforme-administration/specifications.md`, puis exports/anonymisation par `tnt_user` (effort : L)

### IDF-M-002 · Révocation de session / déconnexion réelle côté Go · amélioration · confiance moyenne
- Où : `AuthApplicationService.logout` (coreBackend Go, hors tranche, vu via `TntJwtValidator`)
- Constat : `logout` ne fait que valider le jeton, sans révocation ni invalidation ; aucun mécanisme de liste de révocation côté Core.
- Pourquoi c'est grave : un jeton volé reste valable jusqu'à expiration.
- Correctif proposé : déléguer la révocation au Kernel ou tenir une liste courte d'identifiants de jeton révoqués (effort : M)

### IDF-M-003 · Restriction de portée des clés plateforme par ressource et par tenant · important · confiance moyenne
- Où : `PlatformScopeRegistry.java`, `PlatformClientAdminService.java:219`
- Constat : pas de modèle MARKET/LINK, pas d'historique des portées, pas de liste blanche d'IP ni de durée de vie maximale des clés.
- Pourquoi c'est grave : clés très puissantes (IDF-004/005) et de longue durée.
- Correctif proposé : portées complètes, expiration par défaut, IP autorisées optionnelles, alerte sur dernière utilisation ancienne (effort : M)

### IDF-M-004 · Contrôle de validation KYC à deux personnes et à états · important · confiance haute
- Où : `ActorKycService.java:90`, `TpKycService.java:88-120`
- Constat : trois flux KYC distincts (profil acteur `/api/v1/kyc`, identité `tnt_user` `/admin/persons/{id}/identity`, tiers `/api/v1/tnt-tp/kyc`) sans machine à états commune ni séparation des rôles demandeur/valideur.
- Pourquoi c'est grave : sources de vérité multiples sur l'identité d'une même personne.
- Correctif proposé : unifier sur `tnt_user` comme source de vérité, les autres flux la consultent (effort : L)

## Vérifié et sain
- `AccountGateWebFilter` : mode OFF/OBSERVE/ENFORCE, route support jamais bloquée, fail-open compté et journalisé si le registre est illisible ; le blocage ne s'applique qu'en `ENFORCE` (D-293).
- Filtrage des claims administrateur forgeables (`PlatformAdminAuthorities.isForgeableAdminClaim`, D-162) et confirmation des rôles scopés (`ScopedRoleConfirmationService`, D-176) : définitions uniques, tests (`ForgedTntAdminAuthorityTest`).
- `PlatformAdminService` : transaction, cache 60 s invalidé, événement Kafka `tnt.roles.permission-changed`, premier administrateur protégé ; `PermissionCacheInvalidationListener` : purge totale en cas d'échec d'analyse (sûr).
- `KernelRoleSyncWorker` : outbox avec SKIP LOCKED, ShedLock, backoff, MAX_ATTEMPTS, balayage des prises périmées.
- `OutboxRelayService` (prise par version, DEAD + DLQ, journal `OUTBOX_ENVELOPE_DEAD`), `TntKafkaErrorHandlingPostProcessor` (4 essais puis `tnt.dlq`, respecte les gestionnaires existants), `ReactiveListenerSupport` (attente bornée, refuse un thread non bloquant), purge de `processed_events`.
- Clés d'API : 32 octets `SecureRandom`, BCrypt, clair montré une seule fois, seul le préfixe stocké (12 caractères), BCrypt hors boucle d'événements ; `PermissionMatcher` correct (exact, `resource:*`, `*`).
- Catalogue i18n : SQL paramétré, échappement du LIKE, liste blanche des espaces de noms publics, plafond de 500, brouillons/publiées + `updatedBy`.
- `UserAdminController` : permissions dédiées, pagination plafonnée à 200, historique à 100 lignes ; `tnt_user` sans donnée personnelle ; actions de statut et d'identité passées par `IAdminActionRecorder`.
- `FreelancerOrgService` : routes propriétaire = permission + `accessPolicy.requireActor(owner)`.
- `DeliveryEventConsumer` (fidélité) : crédit idempotent par `recordTransactionOnce`.
- `OrganizationDeliveryThresholdsController` : contrôle d'appartenance (`OrganizationScopeGuard`), version optimiste, 409 si obsolète.
- Tables gateway : `UNIQUE (platform_client_id, scope)`, index clé (client, préfixe) et audit (client, date) ; recherche des clients avec échappement des jokers.
- Aucune donnée personnelle dans les journaux (balayage foundation et identity), aucun `.block()` sur thread réactif en dehors de tâches planifiées et d'intercepteurs de conteneur Kafka.

## Non examiné / limites
- Lecture seule : aucune compilation ni exécution de test. Constats fondés sur le code et les migrations.
- Hors tranche : `tnt-bootstrap` (seul `TntSecurityConfig` lu pour le contexte), coreBackend (Go, Agency, Link, Market), logistique, billing.
- Non lus en détail : migrations Liquibase de roles, tp et organisation ; `TntAdministrationController` (hors endpoints listés), orchestrateur d'intégration d'agence, `UserLanguageService`/`MyLanguageController`, `DelivererController`/`ClientController`/`RelayOperatorController`, `tnt-organization-core` (70 classes, 10 tests), configuration de résilience du `WebClient` Kernel (aucun délai/réessai visible dans `KernelAuthGatewayAdapter` ; peut être porté par le client).
- Le Kernel (`yowyob.comops.api`) est une dépendance externe : le comportement de `/reset-password`, `/mfa-exemption` et de la suppression d'espace est supposé décidé par lui.
- Éléments connus et exclus : blockchain/`tnt-trust-core`, gouvernance Agency, Go sans tenant (D-210), échecs préexistants (`LayeringArchitectureTest`, `TntArchitectureTest` consommateur Link, `KernelAgencyBindingTest`, `PublicPathsSecurityIntegrationTest`, tests Redis/Outbox instables).
