# metier-conformite — audit des fonctions métiers manquantes et de la conformité (loi camerounaise 2024/017)

Périmètre : tout le dépôt `tiibntick-core` (hors les copies de travail des agents, `target`, `tiibntick-platforms`), croisé avec `docs/` (registre des décisions, spécification d'administration, chantiers). Lecture seule ; chaque constat a été vérifié dans le code (fichier:ligne). Préfixe : MET. Les constats `MET-nnn` sont des défauts avérés (bug, écart décision/code, fuite de données) ; les `MET-M-nnn` sont des fonctions métiers ou obligations de conformité absentes ou partielles.

## Résumé

- L'état général est bon sur l'argent « nominal » : séquestre Kernel, parts calculées en `BigDecimal`, politique de sortie par faute (`EscrowOutcomePolicy`), grand livre OHADA équilibré, journal d'administration, codes de remise chiffrés, suivi public masqué, événements Kafka sans données personnelles.
- Trois risques majeurs : (1) **fraude au paiement** : la route du Core qui clôt une livraison ne vérifie aucun code destinataire, et toute annulation est enregistrée « par l'expéditeur », donc le livreur est payé même s'il annule lui-même (MET-001, MET-002) ; (2) **fuite de données personnelles** : lecture, modification et suppression de tous les profils Go (CNI, NUI, téléphone, e-mail) par n'importe quel compte authentifié, pièces d'identité servies sans authentification, téléchargement de fichier sans contrôle de propriétaire (MET-003, MET-004, MET-005) ; (3) **argent non rapprochable** : tous les cas « le Kernel a payé mais le Core n'a rien écrit » et « paiement échoué, à faire à la main » n'existent que comme lignes de journal, sans file durable, métrique ni liste (MET-006).
- Conformité 2024/017 : aucun document (registre des traitements, DPO, transferts), aucun consentement enregistré, aucune conservation sauf pour les médias, effacement limité à un miroir Go déclenché par un administrateur, aucun export ni journal d'accès aux données personnelles (MET-M-014 à MET-M-020).

Décompte : 6 bloquants et 8 importants/améliorations dans `MET-nnn` ; 21 `MET-M-nnn` (voir en fin de section).

## Carte de ce qui existe (par processus)

| Processus | Où | État |
|---|---|---|
| Création de l'envoi | `tnt-delivery-core` (annonce, colis, livraison directe), Go (`DeliveryNeed`) | fait ; pas de valeur déclarée ni d'assurance (MET-M-003) |
| Matching / élection | `tnt-go-freelancer-point-back-core` (TOPSIS/AHP), Agency `assignment`, Market | fait |
| Enlèvement | code d'enlèvement (Go, `HandoverCodeService`), `confirmPickup` du Core | fait côté Go ; le Core ne contrôle pas le code (MET-001) |
| Transit, suivi | Kalman/ETA, SSE, suivi public masqué (D-136/D-137), alertes de retard | fait ; pas de trace GPS conservée (MET-M-012) |
| Remise | code destinataire (Go), preuves photo/signature (Go `DeliveryProofService`) | partiel (MET-001, MET-M-001) |
| Relais | hubs, dépôt/retrait avec codes (D-269), garde, rappels, agrément/révocation | fait ; horaires non appliqués, rémunération non payée (MET-M-004, MET-M-007) |
| Retours, échecs | chaîne d'échec, garantie de retour, retours payés par le fonds | fait |
| Litiges, incidents | `tnt-dispute-core`, `tnt-incident-core`, fonds d'indemnisation, dettes, recouvrement | fait ; pas de plafond d'indemnité (MET-M-003) |
| Paiement | séquestre/espèces/fonds Kernel, recharge mobile money par le Kernel | fait ; états d'exception non rapprochables (MET-006) |
| Commissions | `wallet_settlements`, `tnt-agency-commission-core` | partiel (MET-010, MET-M-004) |
| Facturation | `tnt-billing-invoice` (TVA CM 19,25 %, PDF, relances), avoirs | partiel (MET-008) |
| Comptabilité | `tnt-accounting-core` (OHADA, partie double, périodes) + livres Kernel, reprise manuelle des `FAILED` | fait ; pas de rapprochement (MET-M-008) |
| Support, administration | messages au support, 99 permissions, journal immuable, notifications supervisées | fait ; journal incomplet (MET-007) |
| Notation, réputation | `tnt-tp-core` (avis modérables), acteur, Link | fait |
| Tournées | `tnt-route-core` (VRP/CVRP), re-routage Go, replanification incident | fait |

## Constats

### MET-001 · La route Core « terminer une livraison » ne vérifie aucun code destinataire : un livreur peut se faire payer sans remise · bloquant · sécurité / argent · confiance haute (code) / moyenne (exposition réseau de la route)
- Où : `logistics/tnt-delivery-core/.../adapter/in/web/DeliveryController.java:225-242` ; `.../application/service/DeliveryLifecycleService.java:246-273` ; `.../domain/model/aggregate/Delivery.java:482-490` ; `.../domain/statemachine/DeliveryStateMachine.java:70-72` ; `foundation/tnt-roles-core/.../TntRole.java:116` et `:142` (rôles `PERMANENT_DELIVERER` et `FREELANCER` portent `MISSION_COMPLETE`).
- Constat : la table de transitions annonce pour D11 « valid OTP / collection code », mais `Delivery.complete` est documenté « OTP checked by the caller » et `completeDelivery` ne reçoit aucun code. Seule la couche Go (`DeliveryStatusApplicationService.deliverDirect`, l. 375-389) contrôle le code destinataire. `POST /api/v1/tenants/{t}/deliveries/{id}/complete` est ouvert à tout livreur assigné avec le jeton de son propre compte. Même absence de contrôle pour `confirmPickup` (`DeliveryController.java:140-150`).
- Pourquoi c'est grave : `DeliveryDelivered` déclenche `lifecycle.delivered` puis la libération du séquestre au profit du livreur (`WalletPaymentLifecycleConsumer.java:77`). Un livreur peut appeler la route du Core directement, sans le code que seul le destinataire détient, et être payé pour un colis jamais remis. Les codes de remise (D-269, essais comptés, blocage) deviennent contournables.
- Correctif proposé : faire porter le contrôle par le Core (le Core est l'autorité sur le cycle de vie) : `CompleteDeliveryCommand` reçoit un `confirmationCode` vérifié par un port (`IHandoverCodeVerifier`) implémenté par Go ; refuser `/complete` et `/pickup` sans code pour un rôle livreur, réserver le contournement à `TNT_ADMIN`/support avec motif journalisé. Ajouter un test d'intégration « livreur appelle /complete sans code → 403/422 ». (effort : M)

### MET-002 · Toute annulation est enregistrée « par l'expéditeur » : un livreur qui annule après l'enlèvement est payé intégralement · bloquant · argent / décision non appliquée · confiance haute
- Où : `DeliveryLifecycleService.java:331-339` (`cancelDelivery`) et `:351-367` (`cancelDeliveryAsPlatformAdmin`) ; `Delivery.java:310-326` (`takeActor(sender())`), `:278-281` (`actingAs`, seul appelant : `ParcelDisputeService.java:161`) ; `DeliveryLifecyclePortAdapter.java:176-180` (Go passe par la même commande) ; `PaymentLifecycleService.java:158-170` ; `EscrowOutcomePolicy.java:35-50`.
- Constat : `cmd.requesterId()` n'est que journalisé. Aucun acteur n'est posé avant `delivery.cancel`, donc `details.cancelledBy` vaut toujours `SENDER` (acteur par défaut). Côté argent, `cancelled(...)` ne connaît « COURIER » que si l'événement le porte, ce qu'aucun code ne produit. Les tests (`WalletPaymentLifecycleConsumerTest.java:67`) fabriquent l'événement à la main : le contrat entre les deux modules n'est jamais éprouvé.
- Pourquoi c'est grave : QO-24 (annulation après enlèvement : faute du livreur → remboursement) est inapplicable. Scénario : le livreur a le colis, annule via `PATCH /api/v1/deliveries/{id}/cancel` (autorisé par `assertCallerCanCancelDelivery`, `DeliveryStatusApplicationService.java:627-668`) ; l'événement dit « SENDER » ; `byFault("SENDER") → RELEASE` : le séquestre est libéré au livreur, le client perd son argent et son colis. Une annulation faite par un administrateur est aussi lue « expéditeur », alors que l'inconnu devrait donner `NONE` (laissé au support).
- Correctif proposé : dériver l'acteur du demandeur dans `cancelDelivery` (comparer `requesterId` à `senderId` et à `deliveryPersonId`, sinon `SUPPORT`/`SYSTEM`) et appeler `actingAs(...)` ; `cancelDeliveryAsPlatformAdmin` pose `SUPPORT`. Test de contrat : annulation par le livreur après enlèvement → `REFUND`. (effort : S)

### MET-003 · Contrôleurs « CRUD hérité » des profils Go sans aucune autorisation : lecture, modification et suppression de tous les profils (CNI, NUI, téléphone, e-mail) · bloquant · fuite de données / BOLA · confiance haute
- Où : `coreBackend/tnt-go-freelancer-point-back-core/.../adapter/in/web/GofpUserController.java:29-80` ; `.../application/service/GofpUserService.java:32-94` ; `.../domain/model/GofpUser.java` (champs `email`, `phone`, `cniNumber`, `nui`, `profilePhotoUrl`, `role`, `status`) ; chaîne de sécurité `tnt-bootstrap/.../TntSecurityConfig.java:238-240` (`anyExchange().authenticated()` seulement). Même famille : `GofpClientController.java` (9 routes), `GofpFreelancerController.java` — aucune des 6 routes de `GofpUserController` ne porte `@RequirePermission`.
- Constat : `GET /api/v1/gofp/users` renvoie tous les profils ; `GET /{id}`, `/by-core-user/{id}` et `/by-email/{email}` renvoient l'entité complète ; `POST` écrase le profil d'un `coreUserId` donné avec le corps reçu (mass assignment de `role`, `status`, `email`, `phone`, `cniNumber`) ; `PATCH /{id}/status` réactive ; `DELETE /{id}` supprime la ligne (`deleteById`, sans contrôle). Aucun test ne couvre ces routes.
- Pourquoi c'est grave : n'importe quel client connecté exporte la base des pièces d'identité et des numéros de téléphone, falsifie le profil d'un livreur ou supprime des comptes. C'est une violation directe de la loi 2024/017 (sécurité des traitements) et un risque de prise de contrôle de compte.
- Correctif proposé : supprimer ces contrôleurs hérités ou les réserver à `gofp-admin:manage` ; exposer seulement `/users/me` (déjà présent, `GofpUserMeController`) ; remplacer l'entité par un DTO sans CNI/NUI ; test de sécurité « chaque route `/api/v1/gofp/**` sans permission est soit propriétaire-seul, soit refusée ». 40 des 52 contrôleurs Go n'ont aucun `@RequirePermission` : faire un inventaire. (effort : M)

### MET-004 · Pièces d'identité (CNI recto/verso, NUI, registre de commerce) stockées sur le disque local et servies sans authentification · bloquant · fuite de données / conformité · confiance haute
- Où : `.../config/GofpSecurityConfig.java:37-65` (`/uploads/**` en `permitAll`) ; `.../config/WebConfig.java:19-24` ; `.../adapter/out/storage/LocalFileStorageAdapter.java:31`, `:83-103` ; `.../application/service/GofpFileUploadService.java:61-90` ; `.../adapter/in/web/GofpFileUploadController.java:57-75`.
- Constat : `uploadCniRecto`, `uploadCniVerso`, `uploadNuiPhoto`, `uploadCommercialRegister` écrivent dans `uploads/images/<préfixe>_<uuid><ext>` et l'URL est servie en clair, sans jeton. (a) Aucun contrôle de propriétaire sur les routes d'envoi : `freelancerId` vient du chemin, donc n'importe quel compte peut remplacer la CNI ou la photo de profil d'un autre. (b) L'extension vient du nom de fichier du client (`.html`, `.svg` servis depuis le même domaine : XSS stocké) ; aucun contrôle de type ni de taille. (c) Les fichiers vivent sur le disque du conteneur : perdus au redéploiement, non sauvegardés, hors de toute politique de conservation (`MediaFileCleanupScheduler` ne les voit pas) et jamais supprimés par l'effacement (`AdminAccountService.anonymise`, l. 101-114, ne vide que le miroir).
- Pourquoi c'est grave : l'URL est stockée et renvoyée par l'API (`cniRectoUrl`) : toute personne qui la reçoit (journal, capture, ancien employé, proxy) lit la pièce d'identité à vie. Aucune révocation possible.
- Correctif proposé : envoyer les pièces d'identité au stockage objet (Kernel/MinIO, `tnt-media-core`) en bucket privé, avec lien signé court et contrôle du propriétaire ou d'une permission KYC ; liste blanche de types MIME ; retirer `/uploads/**` de `permitAll` pour tout sauf les photos de relais publiques ; migrer les fichiers existants. (effort : M)

### MET-005 · `GET /api/v1/media/{mediaId}/download-url` : lien signé pour n'importe quel fichier, sans contrôle de tenant ni de propriétaire, durée libre · bloquant · BOLA / fuite de données · confiance haute
- Où : `logistics/tnt-media-core/.../adapter/in/rest/MediaRestController.java:73-77` ; `.../service/StorageService.java:72-78` ; `.../port/outbound/IMediaRepository.java:33` (`findById(MediaFileId)` seul) ; `StorageService.java:80-86` (`delete` ignore `tenantId`).
- Constat : le contrôleur n'a ni `@RequirePermission` ni vérification que le fichier appartient au tenant ou à l'appelant ; `ttlSeconds` vient de la requête sans plafond. Le type `KYC_DOCUMENT` (`MediaType.java`) passe par cette route (`resolveMediaType` renvoie `KYC_DOCUMENT` par défaut, `MediaRestController.java:84-96`). Même défaut sur `EvidenceUploadController.java:60-72` (délégué au Kernel avec l'en-tête de l'appelant : à confirmer côté Kernel).
- Pourquoi c'est grave : un identifiant de média obtenu (journal, événement, voisin de tenant) suffit pour télécharger une pièce d'identité ou une preuve de livraison d'un autre locataire pendant la durée choisie par l'attaquant.
- Correctif proposé : charger le fichier avec `tenant_id` de la session, vérifier propriétaire ou permission (`media:read`), plafonner `ttlSeconds` (par exemple 300 s), journaliser l'accès aux `KYC_DOCUMENT`. (effort : S)

### MET-006 · Les cas « l'argent a bougé mais rien n'est écrit » et « paiement échoué, à faire à la main » n'existent que comme lignes de journal · bloquant · perte d'argent / observabilité · confiance haute
- Où : `billing/tnt-billing-wallet/.../application/service/EscrowService.java:371-378` (`PAYMENT_UNRECORDED`) ; `PaymentLifecycleService.java:121-126` (`REPLACEMENT_PRORATA_UNDECIDED`), `:143-150` (`REPLACEMENT_FUND_PAYMENT_FAILED`), `:232-238` (`RETURN_FUND_PAYMENT_FAILED`), `:254-259` (`ESCROW_OUTCOME_UNDECIDED`) ; `CompensationService.java:125-128` (`COMPENSATION_UNRECORDED`) ; `CashCollectionService.java:164-185` (`CASH_SETTLEMENT_UNRECORDED`, `CASH_COMMISSION_UNRECORDED`) ; `SelectionPaymentService.java:221`, `:239`, `:299` (`SELECTION_PAYMENT_NOT_UNDONE`, `RETURN_DEBT_UNRECORDED`) ; `DebtService.java:163`, `:179` (`DEBT_RECOVERY_NOT_OPENED`) ; `RelayDepositService.java:609` (`RELAY_FEE_NOT_TRANSFERRED`). Spécification : `docs/plateforme-administration/specifications.md:289-328` (« journal `X` … à payer à la main »).
- Constat : chacun de ces états est un `log.error`/`log.warn` suivi de `onErrorResume(... Mono.empty())` : l'enregistrement Kafka est acquitté, aucune ligne durable n'est écrite, aucun compteur Micrometer n'existe dans `billing` (aucun `MeterRegistry` dans les modules `billing/*`), aucune route ne les liste. L'administrateur n'a donc aucun écran « à traiter » alimenté par ces cas, contrairement à la comptabilité (`accounting.kernel_entries` en `FAILED`, rejouable, §5.6).
- Pourquoi c'est grave : un livreur de remplacement non payé, un retour payé par le fonds mais dont la dette n'a pas été ouverte, un séquestre libéré au Kernel mais sans règlement (donc sans commission ni facture) disparaissent dès que les journaux tournent (rotation 20 Mo × 5 dans `docker-compose.prod.yml:93-99`). Personne ne peut prouver ni rattraper la somme.
- Correctif proposé : table `billing.wallet_exceptions` (type, référence livraison/litige, montant, devise, détail, statut `OPEN/RESOLVED`, résolu par), écrite dans la même transaction que l'état, plus compteur `tnt_wallet_exception_total{type}` et alerte ; route d'administration de liste/résolution journalisée (§4 bis). Les rejouables (`DEBT_RECOVERY_NOT_OPENED`, `COMPENSATION_UNRECORDED`) passent par un job de relance. (effort : M)

### MET-007 · Le journal d'administration n'applique pas la règle « sans exception » de la spécification (§4 bis) · important · audit / conformité · confiance haute
- Où : spécification `docs/plateforme-administration/specifications.md:135-172` et `:959` ; `identity/tnt-administration-core/.../AdminActionJournal.java:40-66` ; `.../db/changelog/changes/006-admin-actions-journal.sql:24-34` ; actions sans journal : `coreBackend/tnt-go-freelancer-point-back-core/.../AdminFreelancerApplicationService.java:77-139` (agrément, refus, suspension, révocation d'un livreur ; `suspendFreelancer(id, loginUrl)` ne reçoit ni administrateur ni motif), `billing/tnt-billing-wallet/.../adapter/in/web/WalletDebtController.java:88-104` + `DebtService.java:122-155` (désignation du débiteur, abandon d'une dette, note facultative), `identity/tnt-administration-core/.../DeliveryThresholdsService.java` et `FreelancerOrgAdminService.java` (aucune référence au journal), décisions de litige et d'incident.
- Constat : (1) la spécification exige chaînage SHA-256, vérification planifiée, droits `INSERT/SELECT` seulement, résultat « refusé/échoué », IP et identifiant de corrélation, écriture dans la même transaction ; la table n'a que le déclencheur `BEFORE UPDATE OR DELETE` (pas de `TRUNCATE`, pas de chaînage, pas de `REVOKE`, ni IP, ni corrélation, ni avant/après typé). (2) `record()` avale l'échec (`onErrorResume`, `AdminActionJournal.java:61-65`), et le §7.3 bis l'écrit noir sur blanc (« sans annuler l'action déjà faite »), ce qui contredit §4 bis « pas d'action sans trace ». (3) Plusieurs actions d'argent ou d'agrément n'écrivent rien. (4) `record` retourne silencieusement si l'acteur est nul (`AdminAccountService.java:121-123`).
- Pourquoi c'est grave : « qui a abandonné cette dette ? », « qui a suspendu ce livreur ? » n'a pas de réponse prouvable ; un compte administrateur compromis peut effacer la table par `TRUNCATE`.
- Correctif proposé : brancher `IAdminActionRecorder` dans les services listés (avec motif obligatoire), ajouter déclencheur `BEFORE TRUNCATE`, colonnes `result`, `ip`, `correlation_id`, `prev_hash`/`hash` et une vérification planifiée ; faire échouer l'action si l'écriture échoue (ou file transactionnelle). Corriger le §7.3 bis. (effort : M)

### MET-008 · Les avoirs sont émis sans contrôle d'état, d'unicité, de numérotation ni d'écriture comptable · important · facturation / conformité fiscale · confiance haute
- Où : `billing/tnt-billing-invoice/.../application/service/InvoiceService.java:278-288` ; `.../adapter/in/web/InvoiceController.java:155-163` ; `.../domain/model/CreditNote.java:41-45` ; table `tnt_credit_notes` (`migrations/001_create_billing_invoice_tables.sql:62-75`, seul index sur `original_invoice_id`, pas d'unicité) ; spécification §5.2 point 10 (« avoir émis à la main »).
- Constat : `issueCreditNote` crédite toujours `invoice.getNetAmount()` en entier, sans vérifier que la facture est payée ou annulée (la javadoc dit « against a cancelled invoice »), sans refuser un second avoir, sans numéro séquentiel (la facture a `TNT-FACT-…`, l'avoir non), sans écriture comptable (aucune référence à `CreditNote` dans `tnt-accounting-core`), sans lien avec le remboursement du séquestre. Le contrôleur n'applique pas `access.readable` contrairement à `getPdfUrl`. `CreditNote.apply()` n'est jamais appelé.
- Pourquoi c'est grave : N appels = N avoirs de la valeur entière de la facture ; un avoir sans numéro ni écriture n'est pas opposable en contrôle fiscal ; un séquestre `REFUNDED` n'a pas d'avoir automatique.
- Correctif proposé : numéroter (`TNT-AVOIR-…`), refuser si un avoir couvre déjà le montant, autoriser un montant partiel borné, écrire la contrepartie comptable, déclencher à l'événement « séquestre remboursé ». (effort : M)

### MET-009 · Argent en `Double` dans le module Go (tarif de livraison, frais de garde, montant d'annonce) · important · données · confiance haute
- Où : `.../gofreelancer/domain/model/Delivery.java:111` et `:154` (`agreedAmount.doubleValue()`), `RelayDeposit.java:29`, `Announcement.java:60`, `RelayPointPricingPolicy.java:31-37` ; colonne `tarif DOUBLE PRECISION` (`db/changelog/20260707_update_deliveries_for_needs.sql:22`) ; conversion `DeliveryPaymentApplicationService.java:273-275` (`BigDecimal.valueOf(double).setScale(2)`).
- Constat : le montant convenu en `BigDecimal` dans le Core est converti en `double` à l'écriture, puis reconverti pour le séquestre. En XAF (sans décimales) l'erreur est rare, mais les montants en devise à décimales ou les remises % produisent des écarts de centimes entre le séquestre, la facture et le grand livre.
- Correctif proposé : colonnes `NUMERIC(19,4)` par changeset additif, `BigDecimal` + devise dans le modèle Go. (effort : M)

### MET-010 · Frais de garde de relais : la commission en espèces n'est jamais recouvrée et les frais numériques ne sont jamais transférés · important · argent · confiance moyenne
- Où : `RelayDepositService.java:560-612` (`processRelayPayment`), `SettlementService.java:129-139` (`markCommissionSettled`, seul appelant `CashCollectionService.java:179`).
- Constat : à un dépôt payant, (a) en espèces le règlement est `CASH_COLLECTED` avec commission `DUE` due par le propriétaire du relais, mais aucune collecte Kernel n'est ouverte pour ce sujet (`RELAY_DEPOSIT`) : rien ne la solde ; (b) en numérique, le règlement est `UNPAID` et le journal dit « digital storage fee is not moved by the Core any more ». Le relais n'est donc jamais payé et la plateforme ne perçoit rien.
- Correctif proposé : traiter les frais de garde comme une part `MERCHANT` du séquestre (voir MET-M-004) ; pour les espèces, ouvrir une collecte Kernel `RELAY_DEPOSIT` et lister les `DUE` dans l'écran « argent ». (effort : M)

### MET-011 · Les champs de consentement aux conditions (`terms_version`, `terms_accepted_at`) ne sont jamais renseignés · important · conformité · confiance haute
- Où : `identity/tnt-actor-core/.../domain/model/TntUser.java:28-29` ; `.../adapter/out/user/R2dbcTntUserRepository.java:267-268` (lecture seule) ; `.../db/changelog/migrations/V5__create_tnt_user.sql:26`.
- Constat : les colonnes existent et sont exposées par `GET /api/v1/users/me`, mais aucune requête d'insertion ou de mise à jour ne les écrit, et aucune route « j'accepte la version X » n'existe. Elles valent toujours `null`.
- Pourquoi c'est grave : le consentement et l'information préalable sont des obligations de la loi 2024/017 ; la plateforme ne peut pas démontrer qu'un utilisateur a accepté une politique donnée.
- Correctif proposé : route `POST /api/v1/users/me/terms` (version, horodatage, plateforme) écrite en ajout seul ; exiger la dernière version à la première action sensible. (effort : S)

### MET-012 · Données personnelles dans les journaux applicatifs (e-mails, motifs d'administration) · amélioration · conformité · confiance haute
- Où : `coreBackend/tnt-agency-back-core/tnt-agency-staff-core/.../AgencyCredentialsProvisioningService.java:109`, `:135-136` (e-mail à chaque envoi d'identifiants, en `INFO`/`WARN`) ; `.../adapter/out/clients/AgencyEmployeeInviteClient.java:59-60` (e-mail + corps de réponse du Kernel) ; `AdminActionJournal.java:57-59` (`reason=` en `INFO`) ; `TntGlobalExceptionHandler.java:63`.
- Constat : adresses e-mail et textes libres de motifs (qui peuvent contenir un nom ou un numéro) vont dans les journaux d'exploitation, conservés 5 × 20 Mo mais sans politique d'accès. Le moteur de notification, lui, ne persiste pas les codes (`NotificationEngine.java:130`, `:191`) : bonne pratique non étendue.
- Correctif proposé : masquer (`a***@domaine`), journaliser des identifiants plutôt que des adresses, ne pas écrire le motif complet. (effort : S)

### MET-013 · `media-core` : rétention par défaut qui purge des pièces d'un compte actif, et suppression sans contrôle du tenant · amélioration · conformité · confiance moyenne
- Où : `logistics/tnt-media-core/.../service/StorageService.java:157-164` (`PROFILE_PHOTO`/`PACKAGE_PHOTO` 2 ans, défaut 5 ans pour `KYC_DOCUMENT`, 7 ans preuves, 10 ans factures) ; `:80-86` (`delete(fileId, tenantId)` ignore `tenantId`) ; `config/MediaFileCleanupScheduler.java:40-58`.
- Constat : bonne idée (c'est la seule conservation implémentée), mais la durée part de l'envoi, pas de la fin de relation ; une pièce KYC d'un livreur actif est supprimée au bout de 5 ans sans nouvelle vérification ; une photo de profil au bout de 2 ans ; et rien ne déclenche la suppression à l'effacement du compte.
- Correctif proposé : calculer l'expiration à la fin de la relation (compte clos + délai légal), brancher la suppression sur l'événement d'effacement, respecter `tenantId`. (effort : S)

### MET-014 · Le journal immuable conserve du texte libre à caractère personnel sans voie d'effacement · amélioration · conformité · confiance haute
- Où : spécification `:954` (« le texte d'origine est conservé dans le journal immuable comme preuve », messages de chat retirés) ; `006-admin-actions-journal.sql` (colonnes `reason`, `details` en `TEXT`, interdiction de tout `UPDATE/DELETE`).
- Constat : un message supprimé à la demande de la personne reste lisible dans `details`, sans possibilité de le retirer. Le droit à l'effacement (hors obligation légale de conservation) n'est donc pas satisfaisable pour ces lignes.
- Correctif proposé : stocker une empreinte et une référence chiffrée (clé détruisable) plutôt que le texte ; ou décider et documenter la base légale de conservation. (effort : S)

## Fonctions métiers manquantes ou incomplètes

Légende d'état : **absent** (rien dans le code ni décidé), **partiel** (ce qui existe + ce qui manque), **décidé** (écarté ou reporté par le registre).

### MET-M-001 · Preuve de livraison : partielle · important · confiance haute
- Où : `coreBackend/tnt-go-freelancer-point-back-core/.../DeliveryProofService.java:28-107` ; `logistics/tnt-delivery-core/.../DeliveryLifecycleService.java:246-293` ; `CompleteDeliveryCommand.java:19-26` ; `DeliveryCoreClient.java:91-92, 137` (Agency).
- Existe : photos et signature rattachées à la livraison (fichier Kernel, idempotent par fichier), horodatage borné contre la dérive d'horloge, code destinataire côté Go, ancrage blockchain en meilleur effort (mis de côté).
- Manque : (a) dans le Core, `proofPhotoUrl`, `photoHash`, `signatureHash`, `gpsLat/gpsLng` ne sont **pas persistés** : ils ne servent qu'à l'ancrage, qui est un `NoOp` quand `tnt-trust-core` est absent (`TrustNoOpFallbackConfig.java:68-69`) ; une livraison clôturée par Agency (`MissionDeliveryOrchestrator.java:34`) n'a donc aucune preuve ; (b) la preuve Go n'a pas de position GPS ; (c) lecture limitée au livreur et à l'expéditeur (`DeliveryProofService.java:62-66`) : ni le destinataire, ni le support, ni le juge d'un litige ne la voient ; (d) pas de lien avec `tnt-dispute-core`.
- Correctif proposé : table `delivery_proofs` côté Core (livraison, type, fichier, empreinte, GPS, auteur, instant), alimentée par `completeDelivery`, lisible par les parties et par la permission `dispute:resolve`/support. (effort : M)

### MET-M-002 · Rapprochement Core ↔ Kernel (séquestres, caisses, indemnités, dettes, grand livre) : absent · important · confiance haute
- Où : aucune classe `*Reconcil*` hors rôles (`KernelRoleReconciliationJob`) ; miroirs `billing.wallet_escrows`, `wallet_cash_collections`, `wallet_compensations`, `wallet_debts`, `accounting.kernel_entries`.
- Constat : les miroirs peuvent diverger du Kernel (écriture manquante, statut non reçu) et rien ne le détecte. Seule la comptabilité a une reprise manuelle (`kernel-entries?status=FAILED`).
- Correctif proposé : job quotidien qui compare statuts et montants des miroirs « non finaux » avec le Kernel (`getEscrow`, collecte, solde du fonds) et écrit les écarts dans `wallet_exceptions` (MET-006) ; rapport de solde du fonds vs somme des indemnités. (effort : L)

### MET-M-003 · Valeur déclarée, assurance, plafond d'indemnisation : absents · important · confiance haute
- Où : constat du registre `docs/decisions/registre-decisions.md:3179` (« Le Core n'a pas de valeur déclarée de colis ») ; `AggregateEventPayloads.java:199` (`declaredValue` fixé à `null`) ; `CompensationService.java:78-103` (montant libre, seul contrôle : solde du fonds).
- Constat : le juge fixe l'indemnité sans borne objective ; le fonds peut être vidé par un seul litige ; aucune assurance (type `INSURANCE_FEE` existe seulement comme ligne de facture) ; D-262 prévoit un seuil de valeur déclarée pour exiger l'identité, sans champ pour le porter.
- Correctif proposé : champ `declaredValue` (optionnel, plafonné par réglage plateforme) sur le colis, plafond d'indemnité = min(valeur déclarée, plafond plateforme) vérifié dans `CompensationService`, frais d'assurance optionnels. (effort : M)

### MET-M-004 · Rémunération du relais et de l'agence sur le séquestre : décidée (D-114) mais non appliquée · important · confiance haute
- Où : `DeliveryPaymentApplicationService.java:94-97` et `SelectionPaymentService.java:113-117` (`List.of()` en parts marchandes) ; `EscrowSharesPolicy.java:10-13` ; décision D-114 (« Frais de garde du relais, Part de l'agence ») ; `cible-evenements-colis-livraison.md:1079-1080` (« provisoire : aucune part MERCHANT »).
- Constat : la politique de partage sait gérer des parts `MERCHANT`, mais aucun appelant n'en fournit : les relais et les agences ne reçoivent rien via le séquestre ; le montant de la part n'a jamais été fixé (aucune décision de montant).
- Correctif proposé : décider la formule (tarif du relais : `RelayPointPricingPolicy.pricePerDay/Kg`, part d'agence en %), résoudre le portefeuille Kernel de l'organisation, alimenter `merchants`. Voir MET-010. (effort : M, décision requise)

### MET-M-005 · Annulation : remboursement intégral ou libération intégrale, pas de frais d'annulation ni de remboursement partiel · amélioration · décidé en partie (QO-24)
- Où : `EscrowOutcomePolicy.java:35-56` ; `PaymentLifecycleService.java:158-170`.
- Constat : avant enlèvement : remboursement total même si le livreur est déjà en route ; après : tout ou rien selon la faute. Pas de frais de déplacement, pas de pénalité d'annulation tardive, pas de prorata. (MET-002 empêche déjà l'application correcte du tout-ou-rien.)
- Correctif proposé : barème réglable (frais fixe ou % selon l'état : `ASSIGNED`, `EN_ROUTE_TO_PICKUP`), part livreur/plateforme du frais. (effort : M)

### MET-M-006 · SLA et indemnisation de retard : alertes seulement · amélioration · décidé (D-073)
- Où : `DeliveryWatchService`, `DeliveryLateScheduler.java`, seuils §5.1 de la spécification ; D-073 (retards = événements, pas états).
- Constat : retard détecté et notifié, mais aucun engagement de délai par offre, aucun geste commercial automatique (remise, remboursement partiel), aucun KPI de ponctualité. Les litiges de retard gèlent seulement l'argent (décision `1441`).
- Correctif proposé : table d'engagements par urgence, règle « retard > X → avoir/remise », indicateur `on_time_rate` (voir MET-M-009). (effort : M)

### MET-M-007 · Horaires, jours fériés, fermetures exceptionnelles des relais : déclarés mais non appliqués · amélioration · confiance haute
- Où : `identity/tnt-actor-core/.../RelayOperatorProfile.java:14,35` (`openingHours`) ; `coreBackend/tnt-agency-back-core/tnt-agency-org-core/.../005_create_relay_hubs.sql:16` (`opening_hours VARCHAR(100)`) ; `ICheckHubAcceptsDepositsUseCase` (agrément, capacité, pas d'horaire).
- Existe : capacité contrôlée (hub plein → 409), pause/réactivation, durée de garde bornée 3–30 jours.
- Manque : aucun contrôle « le relais est ouvert » au dépôt ou au retrait ; les jours fermés comptent dans la garde ; aucun calendrier de fermeture ; l'horaire d'agence est une chaîne libre de 100 caractères.
- Correctif proposé : calendrier hebdomadaire + exceptions, port `IsOpenAt`, garde suspendue pendant les fermetures, affichage au destinataire. (effort : M)

### MET-M-008 · Mobile money (MTN/Orange) : délégué au Kernel (décidé) ; pas de rapprochement des opérateurs · décidé / amélioration
- Où : `KernelPaymentGatewayAdapter.java:130-132`, `KernelWalletController.java:66-90`, D-205 (yy-pay non intégré), `registre-decisions.md:1291` (trésorerie = wallet Kernel, pas l'opérateur).
- Constat : recharge et retrait passent par le Kernel avec clé d'idempotence fournie par l'appelant ; le Core ne tient aucun compte opérateur et ne rapproche rien (relevés MTN/Orange). C'est cohérent avec la décision tant que le Kernel est le seul teneur de compte ; à ré-ouvrir si le Core prend en charge un agrégateur direct.

### MET-M-009 · Indicateurs de plateforme (ponctualité, taux d'échec, volume, chiffre d'affaires, caisses dues) : partiels · amélioration
- Où : tableaux de bord Agency (`AnalyticsService.java:41-100`) et Go (§7.3 de la spécification) ; `TntMetricsConfig.java:43-91` (3 métriques techniques) ; `billing-report`.
- Manque : aucun indicateur transverse pour l'administrateur (taux de livraison à l'heure, tentatives moyennes, âge des caisses, séquestres bloqués, litiges par motif) ; la spécification §7.4 liste « abonnements actifs, revenus de commission » comme restes.
- Correctif proposé : vues matérialisées ou requêtes d'agrégat en lecture seule par période, exposées sous une permission `report:read` plateforme. (effort : M)

### MET-M-010 · Rapprochement de caisse des livreurs : partiel · important · confiance haute
- Où : `CashCollectionService.java:119-158` ; `PaymentMirrorRepositoryAdapter.java:166-171` (requête par livreur seulement) ; `CashCollectionController.java:33` (`/mine`) ; spécification §5.2 points 1 et 8 (« écran de suivi », seuil d'alerte réglable).
- Existe : ouverture, encaissement, reversement avec défi Kernel, dette en espèces, annulation.
- Manque : aucune vue plateforme des reversements en attente ; pas d'ancienneté (vieillissement) ni de seuil d'alerte ; pas de relance automatique ; pas de clôture de caisse journalière du livreur ; pas de caisse du relais (frais de garde en espèces, MET-010). Les suspensions restent « à décision » sans liste pour décider.
- Correctif proposé : `GET /api/v1/admin/cash-collections?status=&olderThanDays=&courierId=`, réglage `cash-alert-threshold`, job de relance et d'alerte, tableau d'ancienneté. (effort : M)

### MET-M-011 · Contre-remboursement (collecte du prix de la marchandise) : absent · amélioration · confiance haute
- Où : recherche `COD`, `contre-remboursement`, `collectOnDelivery` : aucun résultat en dehors de commentaires de `tnt-sales-core`.
- Constat : le mode `CASH` encaisse le prix de la **livraison** ; il n'existe pas d'encaissement du prix de l'article auprès du destinataire avec reversement à l'expéditeur, cas central du e-commerce local.
- Correctif proposé : montant à collecter sur la livraison, part `MERCHANT` = expéditeur, reversement via la collecte Kernel ; plafond par rôle. (effort : L)

### MET-M-012 · Trace GPS d'une livraison, tournées de preuve : absente (par minimisation) · amélioration
- Où : `DeliveryEntity` (position finale seulement), `tnt-route-core` (`kalman_states` supprimé à la fin, `R2dbcKalmanStateRepository.java:69`), `GpsPingProcessor`.
- Constat : aucune trace de parcours n'est conservée (bon pour la loi 2024/017), mais aucune preuve de trajet non plus pour un litige ou un calcul au kilomètre. À décider : conserver une trace simplifiée (par exemple 1 point/minute) avec durée de 30–90 jours, ou s'appuyer sur les événements Kafka masqués (30 jours).

### MET-M-013 · Support client et médiation : partiel · amélioration
- Où : `SupportMessageService.java`, `POST /api/v1/users/me/support-message` ; litiges (`tnt-dispute-core`) ; chat commun.
- Existe : message au support, médiation par litige, modération de chat.
- Manque : pas de ticket (numéro, statut, délai de réponse), pas de file support pour les messages (liste admin seulement `…/support-messages`), pas de réponse tracée à la personne.

### MET-M-014 · Registre des traitements, base légale, DPO, analyse d'impact, transferts (Kernel, MAAS, services de notification) : absents · bloquant (obligation légale) · confiance haute
- Où : `docs/` ne contient aucune occurrence de « 2024/017 », « registre des traitements », « DPO », « base légale » ; seule mention : `docs/architecture/chantiers/tnt-user-architecture-cible.md:345` (« à confirmer juridiquement »).
- Cartographie constatée (code) des données personnelles :

| Donnée | Où | Protection / conservation constatée |
|---|---|---|
| Nom, téléphone, e-mail, CNI, NUI, photo | `gofp_users` (Go), profils `tnt-actor-core`, `tnt-tp-core` (`KycRecord.documentNumber`), Kernel (identité) | en clair en base ; aucune purge ; CNI/NUI exposés par MET-003 |
| Pièces d'identité (images) | disque local `uploads/images` (Go), `media_files` (MinIO), Kernel | MET-004, MET-005 ; 5 ans par défaut en `media-core` |
| Destinataire (nom, téléphone, 2e téléphone, rue, repère, coordonnées exactes) | `tnt_deliveries` (`DeliveryEntity.java:59-96`, `:256`) | en clair, **aucune purge** après remise |
| Positions GPS | dernière position du livreur (`tnt_delivery_persons`, `deliverer_last_location`), cache Link, événements Kafka | pas d'historique en base ; événements masqués à 2 décimales (`TntEventMasking`), rétention Kafka 30 jours |
| Photos et signatures de remise | Kernel (fichier) + `gofp_delivery_proofs` | pas de politique de conservation côté Core |
| Messages (chat, support, notifications) | `tnt_chat_*`, `tnt_notifications`/outbox notify, `support_messages` | outbox sans purge ; codes secrets non persistés |
| Journal d'administration | `administration.tnt_admin_actions` | immuable, texte libre (MET-014) |

- Transferts : le Core envoie des adresses et coordonnées à Yowyob Location & Maps (MAAS, `tnt.maas.base-url`) et identités, téléphones, e-mails au Kernel (notifications Twilio/Meta/Firebase par le Kernel) ; la localisation des serveurs et le régime de transfert ne sont documentés nulle part.
- Correctif proposé : produire le registre (finalité, base légale, destinataires, durée, localisation), nommer le responsable de la protection des données, déclarer les transferts, documenter les sous-traitants. (effort : M, hors code)

### MET-M-015 · Durées de conservation et purge des données personnelles : absentes (sauf médias et idempotence Kafka) · bloquant (obligation légale) · confiance haute
- Où : seuls jobs de purge : `MediaFileCleanupScheduler`, `processed_events` (14 jours, `application.yml:625-626`), `kalman_states`. Rien pour `tnt_deliveries` (destinataire), `tnt_parcels`, notify outbox, chat, KYC (`KycRecord`), adresses, `gofp_*`.
- Constat : les données d'un destinataire sans compte (nom, téléphone, repère, coordonnées exactes) restent indéfiniment après la remise ; idem les messages et notifications ; les spécifications précisent « aucune purge automatique » pour le seul journal (§4 bis).
- Correctif proposé : durées par catégorie décidées par le mainteneur (par exemple : données de destinataire 12 mois après remise ou clôture de litige, notifications 6 mois, chat 12 mois, KYC jusqu'à fin de relation + délai légal), jobs ShedLock de pseudonymisation (pas de suppression des lignes financières), compteur de lignes purgées. (effort : L)

### MET-M-016 · Effacement et anonymisation à la demande : partiels (miroir Go, déclenchement administrateur) · bloquant (obligation légale) · confiance haute
- Où : `AdminAccountService.java:34-38`, `:101-114` ; `tnt-user-architecture-cible.md:345` (effacement prévu, non codé).
- Existe : suppression logique d'un livreur ou client (409 s'il reste une livraison ouverte) avec motif et journal ; remplacement des champs du miroir `gofp_users`.
- Manque : (a) aucune route pour la personne elle-même ; (b) le profil du Core (`tnt-actor-core`, `tnt-tp-core`, adresses, `tnt_user`), les fichiers (CNI, photo, preuves), les messages, les notifications, les destinataires de ses colis et la zone Kernel ne sont pas touchés ; (c) `gofp_users.email` devient `deleted-<id>@deleted.invalid` mais l'ancienne adresse reste dans `tnt_notifications`, journaux et événements non masqués ; (d) pas d'orchestration « effacement » (événement `PersonErased` consommé par chaque module).
- Correctif proposé : cas d'usage « effacement » dans `tnt-actor-core` qui publie un événement ; chaque module pseudonymise ses lignes (conservation des montants et dates pour la comptabilité) ; suppression des fichiers ; accusé à la personne. (effort : L)

### MET-M-017 · Droit d'accès et d'export à la demande : absent · important
- Où : seuls `GET /api/v1/users/me`, `GET /api/v1/gofp/users/me`, `GET /api/v1/clients/me` ; aucune route d'export (recherche `export`, `csv` : aucune route de données personnelles).
- Correctif proposé : `POST /api/v1/users/me/data-export` assemblant (asynchrone) profils, adresses, livraisons envoyées/reçues, paiements, avis, messages, en JSON, livré par lien signé court et journalisé. (effort : L)

### MET-M-018 · Journal d'accès aux données personnelles : absent · important
- Où : `AdminActionJournal` ne journalise que des écritures ; les lectures sensibles (fiche personne `/api/v1/admin/persons/{id}`, détail KYC, preuves, `CHAT_READ`) ne sont journalisées que pour le chat (`specifications.md:955`).
- Correctif proposé : action `*_VIEW` pour les routes de lecture de données identifiantes (KYC, personnes, preuves, coordonnées de destinataire) avec motif, et rapport par personne concernée. (effort : S)

### MET-M-019 · Consentement et information préalable : absents au-delà de `terms_*` (MET-011) · important
- Où : absence de recherche positive (`consent`, `consentement`) sauf `dest_change_consent_minutes` (accord du livreur sur un changement de lieu, sans rapport) et la note de la cartographie « suivi MAAS facultatif (consentement obligatoire) » (`cartographie-maas-analyse.md`, G6) sans implémentation.
- Manque : consentement distinct pour la géolocalisation du livreur, les photos de remise (le destinataire n'est pas informé), l'utilisation du numéro du destinataire (notification), le partage de position Link (opt-in D-239 existe pour Link seulement).
- Correctif proposé : table `consents(user_id, purpose, version, granted_at, revoked_at)` + contrôle avant traitement. (effort : M)

### MET-M-020 · Exports comptables, archivage des dossiers clos : absents · amélioration
- Où : `GetFinancialStatementUseCase`, `GetTrialBalanceUseCase` (lecture JSON) ; PDF de facture (`media-core`, 10 ans) ; aucune sortie CSV/FEC, aucun archivage froid d'une livraison clôturée.
- Correctif proposé : export CSV du grand livre et des factures par période et organisation, archivage des livraisons clôturées après X mois avec pseudonymisation. (effort : M)

### MET-M-021 · Notation, réputation, tournées, notifications transactionnelles, TVA : présents (pour mémoire) · sans écart majeur
- Où : `RatingModerationService`, `tnt-route-core`, `FreelancerReroutingService`, moteur de notification (genres, plages calmes, repli SMS), `OhadaChartOfAccountsInitializer.java:61-62`, `TntPlatformOptions` (TVA 19,25 %).
- Écarts mineurs connus : moyennes d'avis en double entre `tnt-actor-core` et `tnt-tp-core` (§7.4 de la spécification) ; aucun idempotency-key HTTP sur la création d'annonce (la file hors ligne Go déduplique par opération, pas les appels directs).

## Vérifié et sain

- Séquestre Kernel : parts en `BigDecimal`, arrondi au franc, plateforme/livreur/marchand, refus si la part livreur est négative (`EscrowSharesPolicy.java:21-39`) ; clé par livraison, mode idempotent (`IEscrowUseCase.hold`) ; politique de sortie pure et testée (`EscrowPoliciesTest`).
- Dettes et recouvrement du fonds (`DebtService`), garantie de retour, retour payé par le fonds, prorata de remplacement de livreur avec cas « indécis » explicites.
- Comptabilité : validation d'équilibre débit = crédit (`JournalBalanceValidator.java:42-65`), plan OHADA, périodes, balance, reprise des écritures Kernel `FAILED` sans doublon (spécification §5.6).
- Codes de remise : chiffrement AES-256-GCM avec IV aléatoire (`HandoverCodeCipher.java:19`, `:68`), essais comptés et blocage (`HandoverCodeVerifier`), messages `SECRET` jamais persistés (`NotificationEngine.java:130`, `:191`). Réserve : repli sur une clé de développement si le secret manque (`HandoverCodeCipher.java:31`, `:45-52`) : à rendre bloquant en profil `prod`.
- Suivi public : aucune donnée personnelle (ni nom, téléphone, rue, position exacte, livreur, montant), limitation de débit par IP (`PublicTrackingResponse.java`, D-136/D-137).
- Événements Kafka : un seul point de masquage (`TntEventMasking`), test à sentinelles `PII-…` exigé par lot (`TntPiiSentinels`), coordonnées arrondies à 2 décimales.
- Journal d'administration : déclencheur interdisant `UPDATE`/`DELETE`, test d'intégration sur PostgreSQL réel (`AdminActionJournalIntegrationTest`), lecture de chat auditée avec motif.
- Rétention des médias : durées par type (preuves 7 ans, factures 10 ans) et purge planifiée sous verrou ShedLock (`MediaFileCleanupScheduler.java:40-58`).
- Notifications : genres, plages calmes, plafond horaire, dédoublonnage, supervision administrateur (D-273).
- Frais fonds/litiges : délai de dépôt réglable (`disputeFilingWindowDays`), jamais d'indemnité sans solde du fonds suffisant (`CompensationService.java:78-90`).

## Non examiné / limites

- Contenu et sécurité du Kernel (externe) : idempotence de `compensate` sur une même référence, rétention des fichiers de preuve et de la photo de profil (stockés par le Kernel), localisation des serveurs.
- Frontaux et BFF : ce que les écrans montrent réellement du destinataire ; la route `/uploads/**` et `/api/v1/gofp/users` peuvent être filtrées par un proxy que le dépôt ne montre pas (d'où la confiance « moyenne » sur l'exposition réseau de MET-001).
- Module `tnt-trust-core` (blockchain) : mis de côté par décision ; je ne le compte pas comme preuve de livraison.
- Agency (gouvernance intouchée), `tiibntick-platforms` : non lus. Non examinés en profondeur : `tnt-link-back-core` hors positions, `tnt-market-back-core`, `tnt-sync-core`, `tnt-realtime-core` (sauf conservation GPS).
- Pas d'exécution : aucun test lancé, aucun jeu de données ; les chemins de code ont été lus, pas rejoués. La liste des contrôleurs Go sans `@RequirePermission` (MET-003) n'a pas été revue un par un pour savoir lesquels s'appuient sur une garde de service (par exemple `RelayPointAccessGuard`).
