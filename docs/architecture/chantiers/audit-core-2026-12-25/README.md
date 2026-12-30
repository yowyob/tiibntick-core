# Audit du Core : synthèse (2026-12-25)

Statut : analyse en lecture seule terminée, **aucune correction faite**. Les corrections attendent l'accord du mainteneur (registre D-354).

## 1. Méthode et portée

- **Grille** : recherche web préalable (livre « Software Engineering at Google », guide de revue de Google, livre SRE, OWASP API 2023, motifs Outbox/idempotence/DLQ, grand livre et idempotence des paiements, fonctions d'une plateforme de dernier kilomètre et de points relais, mobile money au Cameroun, loi 2024/017 sur les données personnelles).
- **Dix lecteurs en parallèle**, lecture seule, chacun sur une tranche (annexes ci-dessous). Le Core compte ≈ 60 modules.
- **Vérification du mainteneur-assistant** : j'ai rouvert le code pour neuf constats parmi les plus graves (§5). Le reste est de la lecture statique des lecteurs, avec leur niveau de confiance indiqué dans les annexes.
- **Chiffres bruts** (avant dédoublonnage, plusieurs lecteurs ont trouvé les mêmes failles) : ≈ 330 constats, dont ≈ 47 classés « bloquant ». Après regroupement : **11 familles de problèmes** (§3).
- **Rien n'a été compilé ni exécuté** par les lecteurs. Aucun constat n'est donc « prouvé par un test », sauf indication contraire en §5.

Annexes (constats détaillés, avec fichier:ligne, scénario et correctif proposé) :

| Annexe | Tranche | Constats |
|---|---|---|
| `annexes/gofp-code.md` | Go-Freelancer-Point : architecture, qualité | 31 |
| `annexes/gofp-metier.md` | Go-Freelancer-Point : sécurité par objet, métier | 25 |
| `annexes/logistics.md` | delivery, dispute, incident, realtime, sync, notify, media, chat, geo, route | 40 |
| `annexes/identity-foundation.md` | identité et fondations | 29 |
| `annexes/billing-business.md` | facturation et modules métier | 36 |
| `annexes/link-market-agency.md` | Link, Market, 14 sous-modules Agency | 44 |
| `annexes/bootstrap-transverse.md` | assemblage, poms, configuration, CI, ArchUnit, Liquibase, observabilité | 33 |
| `annexes/securite-transverse.md` | OWASP API sur tout le dépôt | 27 |
| `annexes/reactif-evenements.md` | réactif, Kafka, concurrence | 32 |
| `annexes/metier-conformite.md` | fonctions manquantes et loi 2024/017 | 35 |

## 2. Verdict

Le socle (couches, hexagonal, ArchUnit, Liquibase, tests de bout en bout du Core récent : destinataire, codes, relais) est sain et nettement mieux testé que le reste. Les problèmes graves se concentrent dans **le code hérité et les modules peu testés** (CRUD Go d'origine, Market, Agency, media, delivery-person, facturation) et dans **la production** (configuration, CI, versions). Trois risques dominent :

1. **Portes ouvertes** : plusieurs routes laissent un compte connecté lire, écraser ou supprimer les données d'un autre (identités, CNI, adresses, annonces, médias, livreurs, commandes Market), et un WebSocket public accepte de fausses positions GPS.
2. **Argent faux ou perdu** : pourcentages tronqués, TVA ajoutée sur un prix déjà payé, livraison terminable sans code, annulation toujours attribuée à l'expéditeur, mouvements d'argent « non enregistrés » seulement dans les journaux, rapports comptés deux fois.
3. **Production non protégée** : profil Spring absent en production (garde-fous inopérants), aucune CI qui lance un test, bibliothèques incompatibles dans le JAR.

## 3. Les 11 familles de problèmes (dédoublonnées, par gravité)

Chaque ligne cite les identifiants de constats des annexes qui la fondent (plusieurs lecteurs convergent = confiance plus forte).

### F1 — Autorisation par objet et par fonction absente · BLOQUANT
Tout compte connecté peut agir sur les objets d'autrui.
- **Profils et identités Go** : `GofpUserController`, `GofpClientController`, `GofpFreelancerController` sans aucune permission : lecture de tous les profils (e-mail, téléphone, CNI, NUI), changement de statut (réactiver un compte suspendu), suppression (GOFPM-001, GOFP-002, SEC-002, MET-003). **Vérifié.**
- **Profil livreur écrasé** par `coreFreelancerId` pris dans le corps, quota et statut modifiables (GOFPM-002). **Vérifié.**
- **Contacts, adresses** : lecture/écrasement/suppression de n'importe lesquels (GOFPM-003, GOFPM-005, SEC-003).
- **`DeliveryPersonController`** : s'auto-approuver livreur, suspendre, écrire une position (LOG-004, SEC-004).
- **Annonces** : téléphone/e-mail du destinataire et de l'expéditeur, adresses exactes à tout compte (contraire à la décision de masquage ; faille D-228 toujours ouverte) ; `X-Client-Id` prime sur l'identité ; `selectResponse` sans contrôle du propriétaire (GOFPM-004, LOG-005, SEC-005).
- **Médias** : `GET /api/v1/media/{id}/download-url` signe n'importe quel fichier (KYC, preuves), durée libre ; téléversement sans limite (LOG-003, SEC-006, REA-001, MET-005).
- **Market** : tenant/client/auteur lus dans le corps (usurpation inter-tenant), lectures sans propriétaire (commandes, devis, contrats, avis), contournement du contrôle d'offre, squattage de prestataire (LMA-002, 003, 005, 008, 011, 012, 028).
- **Agency** : contrôleurs sans garde, litiges/incidents lus par identifiant seul (LMA-021, LMA-022).
- **Autres** : KYC des tiers (lire/valider n'importe lequel, IDF-001), reroute d'un livreur en transit (GOFPM-007), retrait d'un colis de relais avec le seul code de suivi (SEC-008), paramètres de coût de flotte modifiables par tous (SEC-010), catalogue produit (SEC-009), isolation inter-tenants dans delivery/geo/sync (LOG-006, 007, 018, SEC-016), résolution d'identité d'acteur non bornée (LMA-006, IDF-013), proxys Kernel HRM/documents (245 routes sans garde, BOOT-011, SEC-019), `routes/optimize` (LOG-016, SEC-011).

### F2 — Pièces d'identité exposées · BLOQUANT
CNI, NUI, registres de commerce et photos de profil sont écrits sur le disque du conteneur, avec l'extension choisie par le client, sans limite de taille, **servis sans authentification sous `/uploads/**`**, et téléversables pour le compte de n'importe qui. Un échec d'écriture enregistre une URL vide (GOFP-001, GOFPM-006, SEC-007, MET-004, BOOT-001, GOFP-012, REA-018).

### F3 — Temps réel sans authentification · BLOQUANT
`/ws/**` est public : pas d'identité, abonnement à tout topic, injection de positions GPS (LOG-002, SEC-001). **Chemin public vérifié.** Aussi : REST GPS fail-open (LOG-023), suivi en direct non plafonné (GOFPM-015).

### F4 — Remise, annulation et frais : l'argent suit la mauvaise règle · BLOQUANT
- `POST …/complete` et `/pickup` du cœur des livraisons ne vérifient ni code ni preuve ; l'événement `DELIVERED` libère le séquestre (LOG-001, MET-001). **Vérifié côté contrôleur.**
- Toute annulation est enregistrée « par l'expéditeur » : un livreur qui annule après l'enlèvement est payé intégralement ; QO-24 jamais appliquée (MET-002). **Vérifié.**
- Frais de garde du relais saisi par le livreur dans le corps (GOFPM-008) ; frais numériques jamais versés, pénalité jamais calculée (GOFPM-M-002, MET-010).
- Annulation Market après paiement sans remboursement (LMA-016, LMA-M-001).

### F5 — Exactitude de l'argent · BLOQUANT / IMPORTANT
- Pourcentages tronqués à l'entier par `.intValue()` sur 9 sites : 2,5 % devient 2 % (BIL-001). **Vérifié.**
- Facture automatique à la livraison : TVA 19,25 % ajoutée sur un prix déjà payé, étiquettes `DEFAULT`/`CM` en dur, passage par `double` (BIL-003).
- Rapports : TVA comptée deux fois, frais plateforme codé à 2,5 %, **type d'événement lu dans un en-tête qui n'existe pas** (`eventType` au lieu de `X-Yow-Event-Type`), si bien que les factures payées restent `ISSUED` (BIL-004, REA-002, BIL-020). **Vérifié.**
- Commission enregistrée ≠ part réelle (49,95 au lieu de 50 XAF, BIL-005) ; commission fixe de 5 000 XAF créée à chaque livraison côté Agency (LMA-026).
- Argent en `Double` (GOFP-017, GOFPM-016, MET-009, BIL-024) ; `Money` dupliqué 4 fois, échelles incohérentes (BIL-015).
- PDF de facture jamais généré (route inexistante, fausse clé enregistrée) ; moteur de coût appelant 4 routes inexistantes et retombant sur des valeurs inventées (BIL-002, BOOT-006, BOOT-007, REA-012, REA-013).
- Avoirs sans garde d'état, d'unicité ni de numérotation (BIL-007, MET-008, SEC-018) ; doublons de factures (BIL-009).
- Fidélité : double dépense de points, crédit non idempotent (IDF-002, REA-008). **Plausible (lu), non rejoué.**
- Paiement Market auto-déclaré, sans vérification ni idempotence (LMA-004).

### F6 — Mouvements d'argent « non enregistrés » sans reprise · BLOQUANT
`PAYMENT_UNRECORDED`, `*_FUND_PAYMENT_FAILED`, livraison livrée mais non payée, règlement perdu après échec de publication : ces états n'existent que comme lignes de journal. Pas de file durable, pas de métrique, pas de liste administrateur, pas de rejeu, pas de rapprochement avec le Kernel (MET-006, GOFP-003, BIL-006, REA-005, REA-014, REA-M-001, MET-M-002, BIL-M-005).

### F7 — Événements, transactions et concurrence · IMPORTANT
- Aucun Outbox transactionnel là où les javadocs l'annoncent : événements publiés avant le commit (REA-004, GOFP-009, IDF-014, BIL-008).
- `@Transactional` de Market sur le mauvais pool de connexions : commande, paiement et événement non atomiques (REA-003).
- Verrouillage optimiste de Market : la version n'est jamais recopiée par les mappers, donc un second enregistrement d'un même agrégat échouerait (LMA-001, **plausible, à confirmer par un test**).
- Mises à jour perdues : stock, fidélité, occupation des relais, annonces, profils, votes DAO, miroirs de paiement (REA-007, 008, 009, LMA-013, LMA-018, IDF-011, BIL-017). Codes de suivi des relais : 9 000 valeurs par jour, aléatoire non sécurisé, aucune unicité (REA-010).
- Messages comptables illisibles jetés sans DLQ (REA-005) ; consommateurs de matching non idempotents (GOFP-008) ; verrou ShedLock inefficace avec `fixedDelay` + `.subscribe()` (LOG-014) ; delta de synchronisation qui perd les données au-delà de 500 changements (LOG-008, **bug avéré**).
- Changement de destination accepté non atomique (GOFP-010) ; paiement de compensation dans une transaction base (LOG-020).

### F8 — Production, configuration, CI, versions · IMPORTANT
- La production tourne **sans profil Spring** : tout le bloc `prod` (garde-fous, journaux, actuator) est inopérant ; journaux DEBUG, `/actuator/prometheus` public, `env/beans/loggers` ouverts à tout JWT valide, clé JWT auto-générée, gardes « secrets » et « anonyme » muettes (BOOT-002, 003, 004, SEC-017).
- **Aucune CI ne lance un test** (`-DskipTests`) ; le commentaire du Dockerfile affirme le contraire (BOOT-008). Versions épinglées contredisant le BOM Spring Boot 4 : Micrometer 1.13 avec 1.16, Jackson 2.17 avec 2.21, `spring-jcl` 6.2 avec Spring 7, deux versions RC (BOOT-009).
- Limiteur du suivi public contournable par `X-Forwarded-For` (BOOT-005, REA-015, LMA-029). JWT sans contrôle de `iss`/`aud` (SEC-012) ; clé JWKS lue une seule fois (REA-006).
- Clé des codes de remise dérivée d'un secret par défaut public, mode aperçu OTP qui laisse démarrer la production (GOFPM-010, GOFP-016).
- `validCheckSum ANY` sur 72 des 96 changesets du module Go, deux masters, jeu de test dans le master de production (BOOT-013, GOFP-023). Création automatique de base avec défauts incohérents (BOOT-018).
- `tnt.user.gate.mode` resté à `OBSERVE` (BOOT-010, IDF-015).

### F9 — Bugs fonctionnels avérés ou probables · IMPORTANT
Matching : `GET /candidates` perd le classement TOPSIS, filtre véhicule qui élimine tout le monde, matching « annonce » sans filtres (GOFP-004, 005, 007). Market : signatures de contrat jamais persistées (contrat jamais `ACTIVE`), code promo effacé, avis sans commande, SQL de proximité probablement invalide (LMA-009, 010, 011, 014). Position du livreur jamais persistée (LOG-009, BOOT-017), alertes SLA des litiges inopérantes (LOG-010, REA-011), KYC soumis jeté (IDF-008), notes fabricables et note saisie écrasée (IDF-007, GOFP-015), `AdminActionJournal` qui laisse réussir l'action sans trace (IDF-010).

### F10 — Réactif, performance, API · IMPORTANT / AMÉLIORATION
BCrypt sur thread réactif (GOFPM-011, GOFP-013), écriture de fichiers bloquante, appels sortants sans délai (GOFP-014, LMA-027), listes lues en entier puis filtrées en mémoire avec N+1 (GOFP-006, REA-017, LOG-022), 197 routes de liste sans pagination, 26 % seulement des `@RequestBody` en `@Valid` (SEC-014, SEC-015), 500 qui renvoie le message brut de l'exception (GOFP-011), limiteurs de débit locaux dupliqués et absents des flux d'authentification et de recherche (GOFPM-014, SEC-013), compteur d'essais de code qui échoue ouvert si Redis tombe (GOFPM-012), clés d'API : `rotateApiKey` ressuscite une clé révoquée, portée `*` lue comme joker admin, portées MARKET/LINK impossibles à accorder (IDF-003, 004, 005).

### F11 — Tests, observabilité, qualité de structure · IMPORTANT / AMÉLIORATION
Modules sans test ou presque, y compris sur l'argent : `agency-billing`, `agency-fleet-local`, `hrm`, sept sous-modules Agency (BOOT-012, LMA-024), Market (184 fichiers, 14 tests, aucun sur le flux critique, LMA-017), cœur AHP/TOPSIS sans test de classement (GOFP-021), routes les plus exposées non testées (GOFPM-017), clés d'API sans test (IDF-006). ArchUnit : trous par rapport aux règles du fichier d'architecture racine (BOOT-014) et `application → adapter` dans gofp (GOFP-019). 56 collaborateurs optionnels injectés par setter : fonctions désactivées en silence (GOFP-020). Journaux : `requestId`/`tenantId` du MDC jamais renseignés ; sept compteurs métier déclarés jamais incrémentés (BOOT-015, BOOT-016).

## 4. Fonctions métiers manquantes ou incomplètes

Classées par importance. « Décidé » signifie qu'une décision existe mais n'est pas appliquée.

| Fonction | État | Constats |
|---|---|---|
| **Protection des données (loi 2024/017)** : registre des traitements, durées de conservation et purge, effacement complet, export à la demande, journal d'accès, consentement (`terms_*` jamais écrits) | absente ou partielle ; obligation légale | MET-M-014 à 019, MET-011, BOOT-M-001, IDF-012, GOFPM-M-001, GOFP-M-002, LOG-M-002, REA-M-002, SEC-M-001 |
| **Rapprochement Core ↔ Kernel** (séquestres, règlements, caisses, recharges) et rejeu des mouvements non enregistrés | absent | MET-M-002, BIL-M-005, REA-M-001, GOFP-M-001 |
| **Paiement à la livraison** : écart de caisse, échéance de reversement, clôture de caisse relais/livreur | partiel | BIL-M-001, BIL-018, MET-M-010 |
| **Preuve de livraison** : facultative, non géolocalisée, illisible par le personnel et le destinataire | incomplète | MET-M-001, GOFPM-M-004, LOG-M-001 |
| **Rémunération du relais et de l'agence sur le séquestre** | décidée (D-114), non appliquée | MET-M-004, MET-010, GOFPM-M-002 |
| **Valeur déclarée, assurance, plafond d'indemnisation** | absents | MET-M-003, GOFPM-M-003 |
| **Remboursement, notes de crédit, annulation après paiement** | incomplets | BIL-M-003, LMA-M-001, BIL-007 |
| **Mobile money MTN/Orange** : suivi de bout en bout des recharges | absent côté Core | BIL-M-002 |
| **Market** : séquestre et versement, preuve de livraison et confirmation, litiges, comparaison de prix, codes promo | absents ou partiels | LMA-M-002 à 005, LMA-M-007 |
| **Facture** : mentions légales (NIU, ventilation de TVA, arrondi fiscal XAF) | incomplète | BIL-M-006 |
| **Validation KYC à deux personnes, à états** ; restriction des clés plateforme par ressource et tenant | absentes | IDF-M-003, IDF-M-004 |

## 5. Constats que j'ai moi-même rouverts dans le code

| Constat | Résultat |
|---|---|
| GOFPM-001 `GofpUserController` sans contrôle | confirmé : aucune annotation de permission sur les 7 routes |
| GOFPM-002 profil livreur écrasé via `coreFreelancerId` | confirmé : la ligne est retrouvée par l'identifiant du corps ; seul `coreUserId` est forcé |
| IDF-001 KYC des tiers | confirmé avec nuance : permissions présentes (`actor:read/approve`), mais aucun rattachement de l'objet à l'appelant |
| IDF-002 fidélité | plausible : lecture puis écriture sans verrou ni version ni clé d'idempotence ; non rejoué |
| LMA-001 version Market | plausible : mapper sans `version`, entité marquée « non neuve » ; **non rejoué, aucun test ne sauvegarde deux fois la même commande** |
| LOG-001 remise sans code | confirmé côté contrôleur (paramètres de preuve facultatifs, aucun code) ; service relu en partie seulement |
| LOG-002 / SEC-001 WebSocket | confirmé : `/ws/**` est dans la liste des chemins publics de `TntSecurityConfig` |
| BIL-001 `.intValue()` | confirmé sur 9 sites des règles de pricing |
| REA-002 en-tête | confirmé : consommateur lit `eventType`, producteur pose `X-Yow-Event-Type` |
| MET-002 annulation | confirmé : `actingAs` n'a qu'un appel (litiges) ; `cancel` retombe sur `sender()` |

## 6. Ce qui est sain (à ne pas casser)

Architecture en couches et hexagonale respectée dans l'ensemble ; règle de dépendance vers une couche supérieure tenue ; garde-fous ArchUnit existants ; Liquibase avec test maître ; chaîne récente (destinataire, codes de remise, relais, changement de lieu, journal des tentatives) bien testée sur conteneurs ; décisions tracées au registre. Les lecteurs détaillent leurs « vérifié et sain » dans chaque annexe.

## 7. Plan de correction proposé (par vagues)

| Vague | Contenu | Pourquoi d'abord |
|---|---|---|
| 0 | Fermer les portes : F1, F2, F3 et la remise sans code, l'annulation, le frais de garde (F4) | exposition de données et d'argent, effort S à M, tests d'accès par rôle |
| 1 | Exactitude de l'argent (F5) et reprise des mouvements non enregistrés (F6) | pertes et écarts comptables |
| 2 | Production et CI (F8), événements/transactions/concurrence (F7) | rendre le déploiement sûr et les corrections durables |
| 3 | Bugs fonctionnels (F9), réactif/performance (F10), tests et ArchUnit (F11) | stabilité |
| 4 | Fonctions manquantes : conformité 2024/017, rapprochement, paiement à la livraison, preuve de livraison, assurance, mobile money | chantier produit, décisions du mainteneur nécessaires |

Chaque vague : une branche de travail, des tests d'intégration écrits **et exécutés** avant de dire « vérifié », une question au mainteneur pour chaque choix de produit (registre), documents mis à jour dans le même commit.

## 8. Limites de l'audit

- Lecture statique : aucun build, aucun test lancé ; les constats marqués « confiance moyenne/faible » dans les annexes sont à confirmer par un test avant correction.
- Modules examinés en surface seulement : `product`, `resource`, `cost`, `templates`, `sales`, certains gros services de gofp (liste dans les annexes).
- La configuration de production réelle (variables d'environnement du déploiement) n'a pas été lue : GOFPM-010 et BOOT-002 sont à vérifier côté déploiement.
- Non couverts : Kernel (externe), `trust-core` (mis de côté), `tiibntick-platforms` (ignoré), gouvernance Agency (intouchée), frontends.
