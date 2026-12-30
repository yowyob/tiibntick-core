# billing-business — audit billing/ + business/

## Résumé
- État général : le cœur de l'argent (séquestre, portefeuilles, comptabilité en partie double) est bien délégué au Kernel ; le Core ne garde que des miroirs, avec une reprise idempotente propre (`EscrowService`, `KernelBookkeepingService`, répartition `EscrowSharesPolicy` au reste exact). La zone fragile est **tout ce que le Core calcule lui-même autour** : tarification (pourcentages tronqués), facturation (TVA, PDF, avoirs), rapports.
- Risque 1 : les pourcentages de tarification sont tronqués à l'entier (`.intValue()`, 9 sites) → 2,5 % devient 2 %, 0,5 % devient 0 %.
- Risque 2 : la chaîne facture → rapports compte la TVA deux fois, les factures automatiques sont étiquetées `DEFAULT`/`CM` avec un TTC différent du prix séquestré, et le PDF de facture n'est jamais produit (point d'appel inexistant, fausse clé persistée).
- Risque 3 : erreurs avalées sur des chemins d'argent (enregistrement de règlement/commission, consommateur de rapports, soldes comptables locaux) sans réconciliation ; avoirs incomplets ; DSL sans limite de profondeur sur des endpoints ouverts à tout utilisateur authentifié.
- Modules sans filet : `tnt-hrm-core` (0 test, proxy Kernel sans contrôle d'accès local), `tnt-cost` (3 tests), rapports (1 test de service de 84 lignes) ; aucun test de valeurs limites sur arrondis/commissions décimales ; aucun test de concurrence sur l'argent.
- Bilan : 30 constats (3 bloquants, 18 importants, 9 améliorations) + 6 fonctions métier manquantes ou incomplètes (5 importantes, 1 amélioration).

## Constats

### BIL-001 · Pourcentages de tarification tronqués à l'entier (`.intValue()`) · bloquant · exactitude de l'argent · confiance haute
- Où : `billing/tnt-billing-pricing/src/main/java/com/yowyob/tiibntick/core/billing/pricing/domain/model/PlatformFeeRule.java:23` ; `CommissionRule.java:26,30,35` ; `LoyaltyRule.java:28,32` ; `SurchargeRule.java:26,33` ; `BonusRule.java:25` ; `Promotion.java:46` (même dossier `domain/model`).
- Constat : chaque règle stocke un `BigDecimal` pourcentage mais le calcul passe par `.intValue()` avant la multiplication. Les DTO acceptent des décimaux (`SurchargeRuleRequest`, `LoyaltyRuleRequest`). Seul `TemplatePolicyMaterializer` documente « le moteur prend des pourcents entiers » et arrondit côté matérialisation. Aucun test avec un pourcentage décimal.
- Pourquoi c'est grave : frais plateforme 2,5 % facturés 2 %, majoration 0,5 % ignorée, remise fidélité 7,5 % appliquée à 7 %. Bug avéré, silencieux, qui touche directement le revenu de la plateforme et le prix payé par le client ; un administrateur qui saisit 2,5 voit 2,5 à l'écran.
- Correctif proposé : calculer en `BigDecimal` (`amount.multiply(pct).divide(100, scale, HALF_UP)`) dans les 9 sites, ajouter des tests de valeurs limites (0,5 %, 2,5 %, 19,25 %), ou valider « entier uniquement » à la saisie (DTO + `@Digits(fraction=0)`) si c'est la règle voulue. (effort : S)

### BIL-002 · Génération de PDF de facture : point d'appel inexistant, fausse clé persistée · bloquant · fonctionnel / intégration · confiance haute
- Où : `billing/tnt-billing-invoice/src/main/java/com/yowyob/tiibntick/core/billing/invoice/adapter/out/media/InvoicePdfAdapter.java:41-77` ; `application/service/InvoiceService.java:100-112`.
- Constat : l'adaptateur appelle `POST /api/v1/media/pdf/invoice` et `GET /api/v1/media/pdf/download-url` sur `tnt.media-core.base-url` (défaut `http://localhost:8080`, non configuré dans les yml). Ces routes n'existent nulle part dans le dépôt (`tnt-media-core` n'expose que `/upload`, `/{id}/download-url`, `/evidence/**`). Sur toute erreur l'adaptateur renvoie la clé factice `invoices/pending/<id>.pdf`, que `InvoiceService.doGenerate` enregistre comme `pdfStorageKey` ; `getPdfUrl` ne régénère jamais. La requête ne porte que le montant net (ni lignes, ni ventilation de TVA, ni émetteur/NIU). `WebClient` sans délai ni authentification.
- Pourquoi c'est grave : aucune facture n'a de PDF réel ; la clé factice fait croire le contraire et rend la reprise impossible. Une facture sans mentions légales n'a aucune valeur fiscale.
- Correctif proposé : choisir le producteur de PDF (module média ou Kernel `documents`), implémenter la route ou changer l'adaptateur, ne persister la clé qu'en cas de succès, ajouter un état « PDF en attente » + reprise planifiée, passer lignes/TVA/émetteur, ajouter un test d'intégration. (effort : M)

### BIL-003 · Facture automatique à la livraison : étiquettes en dur, TVA ajoutée sur un prix déjà payé · bloquant · exactitude de l'argent · confiance haute
- Où : `billing/tnt-billing-invoice/.../adapter/in/kafka/InvoiceBillingEventConsumer.java:94,104` ; `domain/model/Invoice.java:193-215` (`createWithContext`) ; `coreBackend/tnt-go-freelancer-point-back-core/.../DeliveryPaymentApplicationService.java:79,144`.
- Constat : sur `DeliveryDelivered` le consommateur code `tenantCode="DEFAULT"`, pays `"CM"`, échéance `now+7 j`, convertit le montant par `new BigDecimal(amount).doubleValue()` et traite le montant convenu comme HT avec ligne à taxe 0, puis `createWithContext` ajoute **toujours** 19,25 % (`TaxLine.forCountry`) : net (TTC) = convenu × 1,1925 ≠ prix réellement séquestré/encaissé. `vatApplicable` et `surchargeLines` sont stockés mais jamais utilisés dans les totaux. Le chemin « facture payée » de Go utilise `INVOICE_TENANT_CODE="TNT"` : deux étiquetages pour la même opération.
- Pourquoi c'est grave : le client voit une facture supérieure à ce qu'il a payé ; pour tout pays hors CM la TVA est fausse ; la TVA est appliquée même à un émetteur non assujetti (livreur indépendant). Le passage par `double` réintroduit l'imprécision.
- Correctif proposé : porter pays, code et assujettissement dans l'événement (ou les résoudre depuis l'organisation émettrice), considérer le montant séquestré comme TTC et en déduire le HT, honorer `vatApplicable` dans `createWithContext`, supprimer le passage par `double`, harmoniser avec le chemin Go. (effort : M)

### BIL-004 · Projection des rapports : TVA comptée deux fois, taux plateforme en dur, erreurs avalées · important · exactitude de l'argent / événements · confiance haute
- Où : `billing/tnt-billing-report/src/main/java/com/yowyob/tiibntick/core/billing/report/adapter/in/kafka/InvoiceEventReportConsumer.java:61-110` ; `adapter/out/persistence/InvoiceReportProjectionRepositoryAdapter.java` (upsert).
- Constat : le montant de l'événement est le **net (TTC)** de la facture ; le consommateur le traite comme HT, ajoute 19,25 % (`taxMoney`, `gross = net + tax`) et applique un frais plateforme codé en dur 2,5 % (`DEFAULT_PLATFORM_FEE_RATE`) pour tous les pays (NG/KE faux). `paid_date = LocalDate.now()` (date de traitement). L'`ON CONFLICT` met à jour brut/net mais pas taxe ni frais. Tout est entouré d'un `catch (Exception)` qui journalise : un événement en échec est perdu définitivement (ni nouvelle tentative, ni DLQ), contrairement à la règle « attendre et propager ».
- Pourquoi c'est grave : chiffre d'affaires et TVA des rapports faux de ~19 % ; projection incomplète sans alerte.
- Correctif proposé : lire HT/TVA/TTC réels dans l'événement (ou relire la facture), supprimer le taux en dur, laisser l'exception remonter au gestionnaire d'erreurs global (DLQ), utiliser la date de paiement de l'événement, compléter l'upsert. (effort : M)

### BIL-005 · Commission enregistrée ≠ part réelle de la plateforme (taux arrondi à 4 décimales) · important · exactitude de l'argent · confiance haute
- Où : `billing/tnt-billing-wallet/.../application/service/EscrowService.java:382-385` (`rate(intent)`) ; `application/service/SettlementService.java:163-186` (`commission()`).
- Constat : la part plateforme exacte (`EscrowSharesPolicy`, arrondie à l'unité, reste au livreur) est reconvertie en taux (`platform/amount` arrondi à 4 décimales) puis `SettlementService.commission` refait `montant × taux` à l'échelle 2. Exemple : 1 500 XAF, part plateforme 50 → taux 0,0333 → commission enregistrée 49,95 au lieu de 50. Les tests n'utilisent que des valeurs « rondes » (`EscrowPoliciesTest`, `SettlementEventPublicationTest` : 250,00/150,00).
- Pourquoi c'est grave : la commission du miroir (et donc la comptabilité 706 alimentée par l'événement) diverge de ce qui a été réellement versé ; XAF n'a pas de centimes.
- Correctif proposé : transmettre la part plateforme absolue (montant) plutôt qu'un taux, ou recalculer avec la même politique ; arrondir à l'unité de la devise ; ajouter des tests aux valeurs non rondes (1 500, 3 333, 1). (effort : S)

### BIL-006 · Enregistrement du règlement avalé, jamais rattrapé (aucun rapprochement) · important · idempotence / réconciliation · confiance haute
- Où : `EscrowService.java:333-337,368-380` (`applyTo`, `recordReleased`) ; `application/service/CashCollectionService.java` (`recordSettlement`, `commissionRemitted`).
- Constat : après libération au Kernel, l'écriture du règlement/commission miroir est entourée d'un `onErrorResume` qui journalise `PAYMENT_UNRECORDED` ; `applyTo` retourne immédiatement quand le miroir est déjà final → une écriture perdue n'est jamais recréée. Aucune tâche planifiée de rapprochement Core ↔ Kernel (seuls `OverdueInvoiceScheduler` existe côté billing ; vérifié `rg @Scheduled billing business`).
- Pourquoi c'est grave : l'argent est bien déplacé au Kernel, mais règlements, commissions et événements comptables (donc écritures 706/4671) manquent sans trace exploitable ; la dette se découvre à la clôture.
- Correctif proposé : un état `RECORD_PENDING` persistant + tâche ShedLock de reprise, et un contrôle périodique « séquestres Kernel finaux sans règlement miroir ». (effort : M)

### BIL-007 · Avoirs : incomplets, répétables, non numérotés, statuts inatteignables · important · fonctionnel / intégrité · confiance haute
- Où : `InvoiceService.java:286-294` (`issueCreditNote`) ; `adapter/in/web/InvoiceController.java:154-163` ; `domain/model/Invoice.java` (statuts).
- Constat : aucun contrôle de statut (la javadoc dit « annulée ou payée »), toujours le `netAmount` complet, appelable indéfiniment, pas de numéro d'avoir, n'affecte jamais le statut `CREDITED` ni `creditNoteRef`, ne déclenche aucun remboursement, renvoie `Mono<Void>` (identifiant non renvoyé). `PARTIALLY_PAID` et `CREDITED` ne sont jamais positionnés.
- Pourquoi c'est grave : on peut émettre N avoirs pour une facture ; pas de numérotation continue (exigence comptable) ; aucun lien avec le remboursement.
- Correctif proposé : agrégat « avoir » avec numéro de séquence dédié, montant partiel borné au reste facturable, transition de statut, événement vers la comptabilité et le portefeuille, identifiant retourné. (effort : M)

### BIL-008 · Génération de facture : appel réseau et publication dans la transaction, `onErrorResume` trop large · important · réactif / transaction · confiance haute
- Où : `InvoiceService.java:80-114`.
- Constat : `@Transactional generate` incrémente la séquence, enregistre, publie l'outbox, appelle le PDF en HTTP puis réenregistre. L'`onErrorResume` placé après toute la chaîne traite **n'importe quelle** erreur (outbox, base) comme « PDF indisponible ». Le verrou de la ligne de séquence (tenant/année) est gardé pendant l'appel réseau. `Year.now()` dépend du fuseau.
- Pourquoi c'est grave : facture sans événement publié mais jugée réussie ; sérialisation des émissions par tenant pendant la latence du service PDF.
- Correctif proposé : transaction courte (séquence + facture + outbox), PDF après commit (événement), limiter le `onErrorResume` au seul appel PDF, horloge injectée et fuseau explicite. (effort : M)

### BIL-009 · Doublons de factures possibles (pas d'unicité par mission) · important · données / concurrence · confiance moyenne
- Où : `InvoiceService.java:310-327` (`generateOnceAsSystem`, `issuePaidInvoiceAsSystem`) ; migration `billing/tnt-billing-invoice/src/main/resources/db/changelog/migrations/001*` (index simple `idx_tnt_invoices_mission`).
- Constat : « chercher puis insérer » sans index unique (tenant, mission) ; deux producteurs (consommateur Kafka et flux de paiement Go) peuvent l'exécuter en parallèle. De plus `invoice_number` est UNIQUE globalement alors que la séquence est par (UUID de tenant, année) et que le numéro est préfixé par le `tenantCode` : deux tenants au même code (ex. `DEFAULT`, cf. BIL-003) peuvent entrer en collision.
- Pourquoi c'est grave : deux factures pour une livraison, ou échec d'émission en cas de collision de numéro.
- Correctif proposé : index unique partiel (tenant, mission) pour les factures de livraison, contrainte de numéro cohérente avec la séquence, gestion de `DuplicateKey` en relecture. (effort : S)

### BIL-010 · Pas de promotion par code, compteurs d'usage jamais incrémentés, remises qui contournent le minimum · important · exactitude de l'argent · confiance haute
- Où : `billing/tnt-billing-pricing/.../application/service/PricingEngineService.java:148,215-217,250` ; `domain/model/Promotion.java:55` (`incrementUsage`).
- Constat : toutes les promotions actives de la politique s'appliquent automatiquement (aucun filtre sur un code saisi). `incrementUsage()` n'est appelé nulle part → `maxUsagesTotal` jamais atteint, `maxUsagesPerClient` jamais lu. `applyMinMax` s'exécute **avant** majorations et remises : promotions/fidélité peuvent descendre sous `minimumPrice` ou ≤ 0 (or `EscrowSharesPolicy` refuse un prix ≤ 0). Une remise FIXED n'est pas plafonnée au prix. `isMarginNegative = current.isNegative()` n'est pas une marge (aucun coût comparé). `String.format("%.1f …")` dépend de la locale.
- Pourquoi c'est grave : remises illimitées et non ciblées ; prix nul/négatif qui bloque la création du séquestre après coup.
- Correctif proposé : exiger un code ou une audience, compteur atomique en base, plancher final (`max(minimumPrice, 1)`) après remises, `Locale.ROOT`. (effort : M)

### BIL-011 · Évaluateur DSL : récursion sans borne, endpoints `/validate` ouverts à tout utilisateur · important · sécurité (OWASP API4/DoS) · confiance haute
- Où : `billing/tnt-billing-dsl/.../infrastructure/dsl/parser/DslParser.java:67-108` ; `application/service/DslValidatorService.java` ; `adapter/in/web/DslRuleController.java:152-170` ; `DslRuleRequest` (aucun `@Size`).
- Constat : descente récursive (`parsePrimary` → `parseOrExpr` pour les parenthèses) sans limite de profondeur, de longueur ni de nombre de jetons. La limite d'imbrication (`MAX_NESTING_SIMPLIFIED=3`) n'est vérifiée qu'après parsing et seulement en mode SIMPLIFIED. `validateCondition` capture `Exception`, pas `StackOverflowError`. `/validate` et `/validate-with-level` n'ont aucun contrôle de rôle staff. Corps limité par défaut à 256 Ko : suffisamment pour des dizaines de milliers de parenthèses.
- Pourquoi c'est grave : un utilisateur authentifié quelconque peut faire exploser la pile d'un thread réactif (point positif : AST fermé, aucun moteur de script → pas d'injection de code).
- Correctif proposé : plafonner longueur (ex. 2 000 caractères), profondeur (ex. 32) et jetons dans le lexer/parseur, `@Size` sur les DTO, restreindre aux rôles tarifaires, attraper `StackOverflowError`. (effort : S)

### BIL-012 · Parseur DSL partagé sous `synchronized`, conditions recompilées à chaque évaluation · important · performance / réactif · confiance haute
- Où : `application/service/DslCompilerService.java:72,86` ; `PricingEngineService.java:399` (`evaluateCondition`).
- Constat : un seul `DslParser` mutable est partagé et verrouillé globalement ; chaque évaluation de tarif recompile les conditions (le cache AST du `PricingEngine` n'est pas utilisé par ce chemin).
- Pourquoi c'est grave : le verrou bloque les threads réactifs sous charge ; toutes les évaluations de tous les tenants se sérialisent.
- Correctif proposé : un parseur par appel (objet léger), cache d'AST borné (Caffeine, clé = id règle + version). (effort : S)

### BIL-013 · Cache AST local non borné, invalidation avant sauvegarde, échec de règle = règle ignorée · important · cohérence / fail-open · confiance moyenne
- Où : `billing/tnt-billing-dsl/.../application/service/PricingEngine.java:50,83,145-153` ; `DslRuleService.java:60-70,113`.
- Constat : `ConcurrentHashMap` sans taille ni TTL, par nœud ; `updateRule` invalide **avant** compile/save : une évaluation concurrente peut remettre l'ancien AST en cache. Clé de repli = nom de règle si id nul. Une règle dont l'évaluation échoue est simplement sautée (`warn`) : le prix est calculé sans elle (sous-facturation silencieuse). Pas de plancher à 0 (`DISCOUNT_FIXED`), devise d'action différente → `IllegalArgumentException` non rattrapée, aucune borne sur poids/distance dans `EvaluateRequest`.
- Pourquoi c'est grave : prix incohérent entre instances après modification de règle ; prix faux sans alerte.
- Correctif proposé : invalidation après commit + clé versionnée (`id:version`), cache borné, échec de règle obligatoire = erreur 422 (ou métrique + alerte), bornes sur les entrées. (effort : M)

### BIL-014 · Comptabilité locale : soldes non atomiques, rapports obsolètes, paramètre `period` ignoré · important · données / exactitude · confiance haute
- Où : `business/tnt-accounting-core/.../application/service/AccountingApplicationService.java:130-170` (`postJournalEntry`, `updateAccountBalances`) ; `getTrialBalance`, `buildIncomeStatement`, `buildBalanceSheet` ; `AccountingReportController`.
- Constat : selon D-118/QO-21 l'écriture locale est en lecture seule (`JournalEntryController.postJournalEntry` → 410) et il n'existe plus d'appelant → `postJournalEntry` est du code mort ; mais les **états locaux** (balance, compte de résultat, bilan) lisent des soldes que plus rien n'alimente, et ignorent `period` (simple libellé). Si le chemin était ré-activé : lecture-modification-écriture sur `accounts.balance` sans `@Version` (mises à jour perdues), `.onErrorResume(e -> Mono.empty())` qui saute silencieusement une mise à jour de solde, aucune vérification de période close, aucune idempotence (tenant, type de référence, id de référence), préfixe de numéro = 3 premiers caractères de l'UUID du tenant.
- Pourquoi c'est grave : les états financiers servis par ces endpoints sont faux ou périmés, sans avertissement ; le code mort invite à une régression grave.
- Correctif proposé : soit relire les états depuis le Kernel (comptabilité de référence), soit supprimer/410 les endpoints d'états locaux et le code mort ; sinon soldes recalculés à partir des écritures (pas de cumul mutable). (effort : M)

### BIL-015 · Modèle `Money` dupliqué 4 fois avec des échelles incohérentes · important · qualité / exactitude · confiance haute
- Où : `billing/tnt-billing-wallet/.../domain/model/Money.java:15-24`, `billing/tnt-billing-invoice/.../Money`, `billing/tnt-billing-cost/.../Money` (échelle fixe 2 HALF_UP) ; `billing/tnt-billing-dsl/.../Money` (échelle = décimales de la devise, correct pour XAF=0).
- Constat : trois classes arrondissent à 2 décimales quelle que soit la devise, tandis que `EscrowSharesPolicy` et le DSL raisonnent à l'unité pour XAF. La TVA 19,25 % de la facture produit donc des fractions de franc (ex. 192,50). `InvoiceLine.quantity` est un `double`.
- Pourquoi c'est grave : somme des lignes ≠ total arrondi légal ; écarts de centimes entre facture, séquestre, rapports et comptabilité.
- Correctif proposé : un seul `Money` partagé dans `tnt-common-core` avec arrondi par devise, quantités en `BigDecimal`, règle d'arrondi fiscale par ligne documentée. (effort : M)

### BIL-016 · Remboursement/annulation : peu de garde-fous sur les actions manuelles d'administration · important · sécurité / audit · confiance moyenne
- Où : `billing/tnt-billing-wallet/.../application/service/EscrowAdminService.java:148-158` ; `application/service/DebtService.java` ; `adapter/in/web/WalletDebtController.java`.
- Constat : le journal d'audit n'est écrit que si le bean optionnel `IAdminActionRecorder` est présent (`journal == null → Mono.empty()`), contrairement à ce que dit la documentation ; pas de double validation sur libération/remboursement manuel de séquestre ; `writeOff`/`assign` de dettes ne sont pas journalisés et ne demandent pas de motif obligatoire. `wallet:admin` et `escrow-admin:*` ne sont donnés à aucun rôle TNT (administrateur plateforme uniquement, inter-tenant par conception — pas un défaut).
- Pourquoi c'est grave : un seul administrateur peut déplacer ou effacer de l'argent sans trace garantie.
- Correctif proposé : rendre l'enregistreur obligatoire (bean requis), motif ≥ N caractères, journaliser les dettes, envisager la double validation au-delà d'un seuil. (effort : S)

### BIL-017 · Courses entre lecture et écriture sur les miroirs de paiement · important · concurrence · confiance moyenne
- Où : `EscrowService.createIntent` ; `SettlementService.java:68-77` (`record`/`merge`) ; `adapter/out/persistence/PaymentMirrorRepositoryAdapter.java`.
- Constat : `createIntent` lit puis insère (violation de `uq_wallet_payment_intent_delivery` → 500 en cas de course) et un intent non consommé existant est écrasé par n'importe quel appelant ; `SettlementService.record` fait un upsert « chercher puis sauvegarder » (course contre `uq_wallet_settlement_reference`), `merge` écrase montant et commission d'un règlement déjà PAYÉ lors d'une seconde commande PAYÉ ; `markCommissionSettled` sans garde de statut (WAIVED → SETTLED) ; aucun verrouillage optimiste sur les miroirs ; `findIntent`/`findEscrow` sans filtre de tenant (choix cohérent avec D-211, mais à garder en tête pour la portée).
- Pourquoi c'est grave : doublons ou 500 sur rejeu ; un règlement final peut être réécrit.
- Correctif proposé : `INSERT … ON CONFLICT` + relecture, `@Version` sur les miroirs, refuser la fusion d'un règlement final avec montant différent (alerte). (effort : M)

### BIL-018 · Écarts de caisse et délais de reversement du paiement à la livraison non gérés côté Core · important · fonctionnel · confiance moyenne
- Où : `adapter/in/kafka/WalletPaymentLifecycleConsumer.java:81` ; `CashCollectionService.collected`.
- Constat : le montant encaissé en espèces est pris tel quel de `DeliveryDelivered.agreedAmount` ; aucun montant déclaré par le livreur, aucun écart (manque/excédent), aucune échéance de remise ni vieillissement de l'encours (le Kernel calcule `amountToRemit`).
- Pourquoi c'est grave : le risque principal du paiement à la livraison (livreur qui garde l'espèce) n'est ni détecté ni escaladé côté Core.
- Correctif proposé : voir BIL-M-001. (effort : M)

### BIL-019 · Consommateur d'événements comptables : événement illisible journalisé puis perdu · amélioration · Outbox/Kafka · confiance moyenne
- Où : `business/tnt-accounting-core/.../BillingEventAccountingConsumer.java`.
- Constat : attente propre via `ReactiveListenerSupport`, mais les événements illisibles sont journalisés et abandonnés (pas de DLQ), contrairement au reste du système.
- Correctif proposé : relancer l'exception vers le gestionnaire global (DLQ). (effort : S)

### BIL-020 · Rapports construits sur des constantes de taux, pas sur l'argent réellement réglé · important · exactitude · confiance haute
- Où : `billing/tnt-billing-report/.../application/service/ReportingService.java:38-39,263` ; `CsvReportExportAdapter`.
- Constat : `DEFAULT_COMMISSION_RATE=5.0`, `DEFAULT_PLATFORM_FEE_RATE=2.5` servent à estimer revenus de l'organisation de livreurs, commissions et marges ; la base est la projection de factures, pas les règlements/séquestres. L'export CSV écrit des noms saisis par l'utilisateur sans échappement d'injection de formule (`=`, `+`, `-`, `@`) ; `String.format("%.2f")` dépend de la locale.
- Pourquoi c'est grave : chiffres de gestion faux pour toute politique qui diffère des taux par défaut ; fuite possible de formule dans Excel.
- Correctif proposé : alimenter les rapports depuis `wallet_settlements`/parts de séquestre, préfixer d'une apostrophe les cellules commençant par un caractère de formule, `Locale.ROOT`. (effort : M)

### BIL-021 · Annulation de facture : statuts trop larges, ré-annulation, paiement manuel sans contrôle · amélioration · intégrité · confiance moyenne
- Où : `InvoiceService.java` (`cancel`, `markPaid`, `markOverdueInvoices`) ; `InvoiceController.java`.
- Constat : `cancel` accepte ISSUED/OVERDUE/PARTIALLY_PAID/CANCELLED (une ré-annulation republie l'événement) ; `markPaid(paymentRef)` ne stocke pas la référence sur la facture, ne vérifie pas le montant et est un endpoint réservé au personnel alors que la documentation parle d'un appel du portefeuille/webhook ; `markOverdueInvoices` sans borne (flatMap illimité), global par conception.
- Correctif proposé : machine d'états stricte, référence de paiement et montant persistés, `flatMap` borné (concurrence 8). (effort : S)

### BIL-022 · Calcul des commissions : valeurs nulles et pourcentages non validés · amélioration · robustesse · confiance moyenne
- Où : `CommissionRule.java` (`computeDelivererCommission`/`computePlatformFee` : NPE si pourcentage nul, seule l'agence est testée) ; `CommissionCalculatorService.compute` ; `computeFreelancerOrgSplit`.
- Constat : toutes les règles concordantes s'additionnent puis `platformFee` est écrasé par `platformFeeRule` ; `netToAgency` peut être négatif ; `subDelivererPct` non validé (> 100 → part négative) bien que le reste au propriétaire soit exact.
- Correctif proposé : validation au constructeur (0 ≤ pct ≤ 100, somme ≤ 100), échec explicite si montant net < 0. (effort : S)

### BIL-023 · Politique de tarification : copie de condition dans `isSelf`, droits larges sur les endpoints de calcul · amélioration · autorisation · confiance moyenne
- Où : `billing/tnt-billing-pricing/.../adapter/in/web/BillingPolicyController.java:231-235` ; `PricingController` (`/evaluate/commission-split`, `/commission`).
- Constat : les deux branches du `||` testent la même condition (`user.userId()`), la seconde devait probablement tester l'identifiant d'acteur (cf. mémoire des faits d'authentification : `sub` ≠ actor) → un propriétaire connu par `actorId` n'est pas reconnu. Les endpoints de calcul de commission sont accessibles à tout utilisateur authentifié.
- Correctif proposé : corriger la seconde branche, exiger une permission explicite pour les simulations. (effort : S)

### BIL-024 · Stock : quantités en `double`, lecture-modification-écriture sans verrou, `@Transactional` incomplet · important · concurrence / données · confiance haute
- Où : `business/tnt-inventory-core/.../domain/model/StockEntry.java:50-53,135-185` ; `application/service/InventoryApplicationService.java` (`receiveStock`, `reserveStock`, `releaseStock` sans `@Transactional`, `consumeStock` avec) ; `StockEntryR2dbcRepository` (aucun `@Version`, aucun `UPDATE … WHERE available >= :q`).
- Constat : `reserve` vérifie `availableQuantity() < amount` sur un objet lu en mémoire puis sauvegarde la valeur complète : deux réservations concurrentes du dernier article réussissent toutes les deux (survente). `releaseReservation` plafonne silencieusement à 0 (`Math.max`) au lieu de signaler un double relâchement. `double` pour des quantités (erreurs d'accumulation sur fractions). Mouvement et solde enregistrés en deux opérations hors transaction pour reserve/release/receive.
- Pourquoi c'est grave : survente et mouvements orphelins.
- Correctif proposé : `UPDATE … SET reserved_quantity = reserved_quantity + :q WHERE quantity - reserved_quantity >= :q` (ligne retournée = succès), ou `@Version` + rejeu, `BigDecimal`, `@Transactional` sur tous les cas d'usage. (effort : M)

### BIL-025 · Module RH : proxy intégral du Kernel sans contrôle d'accès local ni test · important · autorisation (OWASP API1/API5) · confiance moyenne
- Où : `business/tnt-hrm-core/.../adapter/in/web/*Controller.java` (22 contrôleurs, aucune annotation `@RequirePermission`/`@PreAuthorize` trouvée) ; `adapter/out/kernel/KernelHrmGatewayAdapter.java:37-60` ; `src/test` absent (0 test).
- Constat : les contrôleurs transmettent chemin, paramètres, corps et en-tête `Authorization` au Kernel (prêts, avances, notes de frais, déclarations sociales, dossiers médicaux). Le chemin vient de constantes (pas d'injection de chemin pour les `@PathVariable` non préfixés par `/` — à vérifier pour les id contenant `../`, ils sont concaténés tels quels). Les contrôles reposent entièrement sur le Kernel ; si l'en-tête est absent, la requête part sans jeton. Aucun test, aucune limite de taille du corps, aucun délai explicite.
- Pourquoi c'est grave : toute évolution du Kernel ou jeton de service mal configuré ouvre des données RH sensibles ; aucune non-régression.
- Correctif proposé : `@RequirePermission(hrm:*)` sur chaque contrôleur, encodage/validation UUID des variables de chemin, tests de contrat (MockWebServer). (effort : M)

### BIL-026 · Ventes : transitions sans transaction, paiement jamais mis à jour, lien facture sans contrôle · amélioration · cohérence · confiance moyenne
- Où : `business/tnt-sales-core/.../application/service/SalesApplicationService.java` (`createOrder`, `reserveStock`, `startDelivery` sans `@Transactional`) ; `domain/model/TntSalesOrder.java:198,255,270` ; `SalesOrderController` (`PATCH /{orderId}/link-invoice/{invoiceId}`).
- Constat : `markPaid()` n'est appelé nulle part (statut de paiement toujours UNPAID/…), `PARTIALLY_PAID`/`REFUNDED` inatteignables ; `reserveStock()` du domaine change seulement le statut sans appeler l'inventaire (couplage par événement à vérifier) ; `linkInvoice` accepte n'importe quel statut et n'importe quel id de facture (aucune vérification d'appartenance au tenant/portée) ; totaux = somme des lignes sans taxes ni frais de livraison.
- Correctif proposé : brancher le statut de paiement sur les événements de séquestre/facture, vérifier la facture liée, `@Transactional` sur les cas d'usage multi-écritures. (effort : M)

### BIL-027 · Tests des calculs : aucune valeur limite, aucun test de concurrence sur l'argent · amélioration · tests · confiance haute
- Où : `billing/*/src/test`, `business/tnt-hrm-core` (0), `tnt-billing-cost` (3 fichiers / ~2 460 lignes), `tnt-billing-report` (6 fichiers).
- Constat : pas de tests pour pourcentages décimaux, restes de commission (1, 3, 3 333 XAF), prix nul/négatif, TVA 19,25 % sur XAF, deux libérations concurrentes du même séquestre, rejeu du callback Kafka. Le wallet est le mieux couvert (20 fichiers dont intégration Testcontainers).
- Correctif proposé : tests paramétrés (valeurs limites), test de propriété « somme des parts = prix », IT de rejeu/concurrence sur séquestre et facture. (effort : M)

### BIL-028 · Coût : facteurs physiques en `double`, modèle hors chemin de paiement · amélioration · qualité · confiance faible
- Où : `billing/tnt-billing-cost/.../FuelConsumptionModel`, `WearModel`, `CostContext`, `EquipmentCostType`.
- Constat : constantes et coefficients en `double` (montants finaux en `BigDecimal`), pourcentages de ventilation en `double`. Non lié au paiement ; non examiné en profondeur.
- Correctif proposé : acceptable pour de l'estimation ; documenter « estimation, jamais montant facturable ». (effort : S)

### BIL-029 · Modèles de tarification : `double` dans la matérialisation, pseudo-DSL non exécutable · amélioration · qualité · confiance moyenne
- Où : `billing/tnt-billing-templates/.../TemplatePolicyMaterializer.java` (`num()`, `money(double)`, `pct()` arrondi à l'entier, paliers de fidélité composés, `Math.round`) ; `DslRuleGeneratorService` (texte `IF … THEN SET_BASE(%s XAF)` via `String.format` non échappé).
- Constat : la matérialisation convertit des paramètres utilisateur par `double`, et arrondit les pourcentages à l'entier — c'est la cause amont de BIL-001 ; le générateur de texte ne produit pas la vraie grammaire du DSL (informatif).
- Correctif proposé : `BigDecimal` de bout en bout, borne min/max par paramètre, supprimer ou aligner le générateur de texte. (effort : M)

### BIL-030 · Constat mineur : `KernelWalletService` et gestion d'erreur du Kernel · amélioration · observabilité · confiance moyenne
- Où : `EscrowService.java:438-449` (`kernelError`) ; `KernelWalletService.myWalletForSpending(amount)`.
- Constat : le corps de réponse du Kernel est copié dans le message d'exception (fuite possible de détails internes vers le client) ; paramètre `amount` inutilisé.
- Correctif proposé : message générique côté client, détail dans les journaux uniquement. (effort : S)

## Fonctions métiers manquantes ou incomplètes

### BIL-M-001 · Paiement à la livraison : écart de caisse, échéance de remise, clôture de caisse relais/livreur · important · métier · confiance moyenne
- Où : `billing/tnt-billing-wallet/.../CashCollectionService.java` ; mode CASH + encaissement Kernel présents ; rien dans `docs/decisions/registre-decisions.md` sur écart, plafond d'encaissement ou délai de reversement (grep exécuté).
- Constat : le Core enregistre l'encaissement mais n'a ni montant déclaré vs attendu, ni échéance, ni vieillissement, ni blocage du livreur au-delà d'un plafond, ni clôture journalière de caisse (point relais/livreur).
- Correctif proposé : champs `declaredAmount`/`variance`, tâche d'alerte d'encours en retard, plafond d'encaissement par livreur, écran de clôture. (effort : L)

### BIL-M-002 · Mobile money MTN/Orange : pas de suivi de bout en bout des recharges côté Core · important · métier · confiance moyenne
- Où : `KernelPaymentGatewayAdapter.initiateOrder`, recharge avec fournisseur/méthode ; `KernelWalletService`.
- Constat : l'agrégation des opérateurs est déléguée au Kernel (choix cohérent avec la décision de comptabilité « l'opérateur ne compte qu'à la recharge/retrait »), mais le Core n'a ni webhook/rappel d'état, ni expiration/relance des ordres en attente, ni rapprochement des recharges (seulement un `refresh` à la demande). Les adaptateurs SMTP/Orange-MTN directs sont désactivés (D notifications).
- Correctif proposé : tâche de rafraîchissement des ordres PENDING avec ShedLock, état terminal obligatoire, métrique des ordres bloqués. (effort : M)

### BIL-M-003 · Notes de crédit / remboursements liés à la facture · important · métier · confiance haute
- Voir BIL-007 : pas de numérotation, pas de partiel, pas de lien vers remboursement de séquestre/portefeuille. Le module `tnt-legacy-documents-core` expose `NoteCreditController` mais n'est qu'un proxy du Kernel (non relié aux factures du Core).
- Correctif proposé : relier l'avoir Core à la note de crédit du Kernel (ou choisir une seule source) et au remboursement. (effort : L)

### BIL-M-004 · Règlements périodiques aux relais, agences et livreurs : relevés et paiement groupé · amélioration · métier · confiance moyenne
- Où : seule la part au moment de la libération du séquestre (`EscrowSharesPolicy`) et le paiement de remplaçant par le fonds (`ReplacementProrataPolicy`) existent.
- Constat : pas de relevé périodique de commissions (par relais/agence/livreur), pas de lot de paiement, pas de contestation d'un relevé, pas d'état « à payer / payé » consolidé ; les rapports se fondent sur des taux constants (BIL-020).
- Correctif proposé : relevé mensuel construit sur `wallet_settlements`, export PDF/CSV, et lot de reversement avec statut. (effort : L)

### BIL-M-005 · Rapprochement Core ↔ Kernel (séquestres, règlements, recharges) · important · métier / exploitation · confiance haute
- Voir BIL-006 : aucune tâche de contrôle périodique ; seules des reprises d'écritures comptables existent (`KernelBookkeepingService` retry manuel). Une page d'administration « écarts » et une alerte seraient nécessaires.
- Correctif proposé : job quotidien + rapport d'écarts + alerte au propriétaire (canal D-notifications). (effort : M)

### BIL-M-006 · Mentions légales de la facture : NIU, ventilation TVA, arrondi fiscal XAF · important · métier · confiance moyenne
- Voir BIL-002/003/015 : la demande de PDF ne transporte ni NIU, ni raison sociale, ni ventilation de TVA par taux, ni mentions de pays ; arrondi par ligne vs total non spécifié. À valider avec la fiscalité camerounaise (TVA 19,25 %) avant mise en production.
- Correctif proposé : modèle de facture complet (émetteur, NIU, ventilation), jeu de tests fiscaux. (effort : M)

## Vérifié et sain
- Argent détenu par le Kernel : le Core ne garde que des miroirs ; pas de solde modifiable côté Core pour les paiements.
- Reprise idempotente du séquestre : `kernel.findEscrow` avant retenue (`EscrowService.java:216`), refus 4xx → relecture de l'état du Kernel (348-353).
- Répartition `EscrowSharesPolicy.java:182-199` : prix arrondi à l'unité, plateforme arrondie, reste au livreur (somme exacte, refus d'une part négative) ; `ReplacementProrataPolicy` ne dépasse jamais la part.
- Client de paiement Kernel : bearer relayé, Resilience4j, jamais de rejeu des POST d'argent (test `KernelPaymentWebClientTest` dans bootstrap) ; double validation (challenge) sur virement/retrait, `idempotencyKey` obligatoire à la recharge, garde d'identité sur retrait.
- Comptabilité Kernel : `KernelBookkeepingService` idempotent (`findBySourceKey`), course gérée par `DataIntegrityViolationException`, état FAILED, rejeu et réutilisation d'écriture, routes admin protégées (`accounting:admin`).
- Numérotation des factures : `InvoiceSequenceAdapter` en `INSERT … ON CONFLICT DO UPDATE … RETURNING` atomique (sans trou si dans la même transaction que l'enregistrement), `InvoiceEntity` avec `@Version`.
- Accès aux factures : `InvoiceAccessPolicy` (personnel vs partie, 404 pour l'invisible), tests `InvoiceAccessControlTest` et d'application des permissions.
- DSL : AST fermé écrit à la main (aucun moteur de script → pas d'injection de code), contrôle de tenant (`assertSameTenant`/`assertStaff`) sur les endpoints de règles, évaluation bornée au tenant.
- Outbox utilisée par facture/comptabilité/ventes ; DLQ globale (`TntKafkaErrorHandlingPostProcessor`) couvre les consommateurs wallet (UUID/BigDecimal mal formés → DLQ).
- Pas d'injection SQL repérée dans les requêtes paginées du wallet (bornes `MAX_PAGE_SIZE=100`).
- Schéma : migration `007-evt-l5-escrow-mirrors.yaml` avec contraintes uniques (livraison/objet), `NUMERIC(19,4)`.
- Tests wallet : 20 fichiers dont `EscrowLifecycleIntegrationTest`, `DisputeCompensationFundIntegrationTest`, `KernelWalletFlowIntegrationTest`.

## Non examiné / limites
- Lecture seule ; aucun test lancé (`mvn` interdit), aucun comportement vérifié à l'exécution : tout est lu dans le code.
- `tnt-billing-cost` et `tnt-billing-templates` : lus en surface (contrôleurs de modèles, validation min/max des paramètres, aperçu de prix, modèles personnalisés non examinés).
- `tnt-sales-core` : totaux, générateur de numéros de commande (`PostgresOrderNumberGeneratorAdapter`), `KernelSalesOrderAdapter`, remboursement sur annulation/retour non examinés en détail.
- `tnt-product-core`, `tnt-resource-core` : parcours rapide seulement (affectation de véhicule sans verrou ni contrainte d'exclusion d'affectation active — risque de double affectation non confirmé ; types monétaires des produits non vérifiés). `tnt-legacy-documents-core` : proxy Kernel, seul `NoteCreditController` regardé du point de vue métier.
- `tnt-accounting-core` : plan comptable OHADA et correspondance moyen de paiement → compte (D-119) lus de la décision, non revérifiés dans le code.
- Non rapporté (déjà connu ou décidé) : blockchain/`tnt-trust-core`, gouvernance Agency, Go sans tenant (D-210), échecs de tests préexistants, décisions D-1..D-353.
