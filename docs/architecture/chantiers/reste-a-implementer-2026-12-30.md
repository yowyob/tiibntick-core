# Ce qui reste à implémenter — recensement du 2026-12-30

Source : journal des corrections de l'audit du 2026-12-25 (statuts « reste », « partiel », « décision », « DevOps »), spécification de la plateforme d'administration (« écrans à faire »), liste des lots en attente, registre des décisions (D-269 à D-399), TODO du code, et état réel des dépôts relevé le 2026-12-30.
**Limite :** recensement fait à partir de ces documents et de recherches dans le code ; ce n'est pas un nouvel audit. Un point absent d'ici peut exister dans le code sans avoir été consigné.

Légende : **[C]** Core · **[GO]** · **[PT]** POINT · **[EN]** Entry (administration) · **[MK]** Market · **[LK]** Link · **[OPS]** relève de Savio (déploiement) · **[DEC]** attend une décision du mainteneur.

## 0. Bloquant aujourd'hui (démo GO + POINT)

1. **[OPS]** Le Core en ligne n'a pas été redéployé depuis 12:33 UTC : les correctifs poussés sur `main` (projection du livreur y compris pour le flux de notifications, annonces Go à prix fixe, jeton trop gros non transmis à MAAS) ne tournent pas. Pipeline GitLab de `tiibntick-core` à inspecter ou à relancer.
2. **[OPS]** Frontends en ligne : Go (`tiigo-dev`) et Entry (`tiibntick-dev`) en 404, POINT en version ancienne ; pipelines à inspecter (journal du job, `docker logs`, port).
3. **[OPS]** Link : domaine réel, adresse de retour SSO à déclarer au Kernel, fichier d'environnement serveur (créé : `secrets-plateformes/env-serveur-tiibntick-link-frontend.env`).
4. Commits locaux **non poussés** (volontairement) : Go 2, POINT 1, Entry 1, Market 1, Link 3 (voir §6).

## 1. Core — chantiers décidés non terminés

| Réf. | Reste | Note |
|---|---|---|
| **D-380** | File transactionnelle d'événements (outbox) dans la transaction métier | à construire en dernier, seul ; cause de plusieurs défauts de transaction (GOFP-019/022, écriture d'outbox dans la transaction Market) |
| D-375 | Droits des personnes : parcourir les profils Go / Agency / Point relais et les adresses ; effacement côté Kernel | registre + fichiers + messages faits |
| D-376 | Journal des lectures sensibles : 3 lectures couvertes ; autres lectures à ajouter | |
| D-368 à D-379 | Gel de preuve à l'ouverture d'un litige non testé ; IT `RelayDepositRetrievalFullStackIT` ignorée dans une version (réactivée depuis, à confirmer) | |
| D-361/367/369/373 | Chemin Kernel (règlements, caisses, contre-remboursement) **non testé de bout en bout** | |
| LA-2 | Courriel d'accès d'agence (gouvernance Agency, non modifiable ici), fin des notifications restantes | notifications Kernel : voir §5 |
| LA-3 | Garde `RELAY_OPS` à brancher, message de bienvenue en deux messages | |
| D-344, D-312 | Ouverts : code de livraison encore lisible par le propriétaire (D-312 [DEC]) ; code à 6 chiffres tapé dans un message texte ; session Kernel d'un compte banni | |
| Bannis | Courriel d'un banni (lecture de l'adresse par compte de service) ; cesser de proposer à la personne annonces/covoiturage, la retirer des classements, retirer ses annonces et alertes | proposé, aucune règle inventée [DEC] |
| Filtre | Passage du filtre d'identité en ENFORCE (redémarrage) | [OPS]/[DEC] |
| E-mail destinataire | Obligatoire ou non | [DEC] |

## 2. Core — constats de l'audit encore ouverts

**Argent / facturation** : BIL-008 transaction courte pour le PDF ; BIL-010 code promo saisi et compteurs d'usage [DEC] ; BIL-013 ordre d'invalidation du cache de prix à revérifier ; BIL-015 `Money` de Market non aligné ; BIL-020 rapports alimentés par les règlements réels (ventilation par pays) ; paiement mobile money MTN/Orange suivi de bout en bout (BIL-M-002, absent côté Core) ; rémunération relais/agence sur le séquestre (D-114, décidée, partiellement appliquée).
**Identité / sécurité** : IDF-006 historique de scopes en table, rétention, tests de hachage ; IDF-011/013 `@Version` non ajouté ; IDF-012/014/020/025 non traités (produit ou faible risque) ; IDF-023 `PlatformScopeAspect`, table `outbox_entries` ; SEC-013/REA-026 quota MAAS de `MapsController` non fait ; KYC à deux personnes à états et restriction des clés plateforme par ressource/tenant (IDF-M-003/004).
**Livraison / matching (GOFP)** : GOFP-006/007/009/018 à 020/022/027/028, GOFPM-017 à 019, LMA-030/031/034 (gros refactors : borne SQL, pipeline d'éligibilité, index) ; GOFP-017/GOFPM-016 `Double` → `BigDecimal` (change schéma et contrat) ; GOFP-023/GOFPM-010/GOFP-016/BOOT-013 comparaison avec le schéma de production [OPS]. Forçage d'un relais plein et alerte 90 % : Agency seulement, pas Go.
**Market** : lectures de campagnes/contrats par client, applicateur hors ligne ; 4 TODO `market-migration` (médias `IUploadMediaUseCase` pour annonces et avis, diffusion d'ETA temps réel) ; signatures de contrat jamais persistées (contrat jamais `ACTIVE`) à reconfirmer ; comparaison de prix.
**Agency** : LMA-004 idempotence du portefeuille ; LMA-019 quorum DAO ; LMA-024 tests (onboarding, flotte, personnel, inbox, analytics) ; pas de test HTTP par route (LMA-021/022) ; REA-009 place de relais atomique côté dépôt Agency.
**Tests / qualité** : BOOT-012 tests manquants (agency-staff, onboarding, intake, inbox, analytics, JaCoCo) ; Market 184 fichiers / peu de tests de flux ; AHP/TOPSIS sans test de classement ; 5 échecs préexistants listés dans les notes du Core (`LayeringArchitectureTest`, `TntArchitectureTest`, `KernelAgencyBindingTest`, `PublicPathsSecurityIntegrationTest`, `IdentityArchitectureTest`) à solder ; 2 tests de démarrage laissés rouges (chantier i18n).
**Données** : i18n — amorçage des gabarits fr/en à compléter ; mentions légales de facture (NIU, ventilation de TVA, arrondi XAF) : profils légaux faits, à valider par pays.
**Rejeu Kernel** : rapprochement Core ↔ Kernel et rejeu des mouvements non enregistrés (contrôle quotidien fait, rejeu à confirmer).

## 3. Core — dettes techniques annoncées

Trois anciens répertoires d'agents sous le dossier de travail des agents du dépôt (`agent-a1c6b57802fe83acb`, `agent-ac67bc99f88a73828`, `agent-af19794053d327b94`) portent des modifications non validées : à examiner puis supprimer. Le dépôt publié contient des fichiers d'instructions d'assistant et des prompts de travail (`PROMPT_CODER_*`) : à nettoyer avant toute publication (règle « aucune mention d'un assistant »).

## 4. Écrans à construire (le Core est prêt)

**[EN] Administration** (spec §« écrans à faire », vérifié par recherche de routes dans Entry : présents pour profils légaux, indicateurs, exports, demandes de droits, rétention, sanctions, avoirs, notifications d'administration, administrateurs ; **absents** : journal des lectures sensibles (`sensitive-reads`), supervision des codes de remise (`parcel-codes`, `handover:supervise`, journal des tentatives D-352), journal des dérogations du personnel d'un relais (**aucune route de lecture dans le Core** : à créer d'abord), vérification de chaque écran sur le Core réel).
**[GO]** Écran du destinataire (liste puis messagerie du colis) et envoi de `recipientEmail` à la création d'un besoin ; flux « changement de lieu » : demande, accord du livreur, frais dynamique ; position GPS en file hors ligne (`GPS_UPDATE` : présent dans 3 fichiers, à vérifier de bout en bout) ; chiffrement des preuves hors ligne (écart 2 de D-253, décision prise en D-256 : code d'appareil).
**[PT]** Écrans des codes de remise (dépôt, sortie, 5 essais / blocage) à vérifier de bout en bout ; dépôts en attente de guichet ; journal des dérogations (voir ci-dessus) ; `TODO(core-connection)` : le backend n'a pas de `type` de point relais (décision produit [DEC]).
**[MK]** Page de recherche d'offres (`searchOffers` écrit, **non branché à un écran**) ; section « annonces en vedette » (état « bientôt »). *Fait le 2026-12-30 (commits locaux, non poussés)* : carte « Mes données » et cookie de session fractionné.
**[LK]** Voir §6.
**Mobile / BFF et Agency** : `echanges-mobile-bff/` et `echanges-agency/` à mettre à jour avec les changements de contrat récents (annonces Go à prix fixe et refus 422 sans prix de grille, projection du livreur, flux de notifications, tarifs par véhicule, codes de remise, changement de lieu, `tnt_user`). Adoption côté mobile et BFF : non faite.

## 5. Dépendances externes (Savio / Yowyob)

- Notifications du Kernel : tout `POST /api/notifications/deliveries` refusé (organisation non abonnée au service NOTIFICATION) ; SMS 503 ; PUSH sans route d'appareil dans la spec ; seule la boîte (`inbox`) marche.
- 14 clients de plateforme DEV+PROD créés le 2026-12-11 ; adresses de retour à déclarer pour chaque frontend et domaine en ligne ; clés de MAAS : **MAAS doit relever sa limite d'en-têtes (≈7,6 Ko, 431 au-delà)** pour que le jeton complet puisse passer ; MAAS : quota par application.
- Le Kernel attribue un `tid` par contexte de connexion alors que le Core suppose un tenant unique `11111111-…` : **question à poser** (profils créés dans un autre espace, repli `findFirstByActorId` en attendant).
- Déploiements : pipelines des 5 frontends et du Core ; `TNT_NETWORK_TRUSTED_PROXIES`, profil prod, secrets par défaut (BOOT-002/004/028, SEC-020), CI (BOOT-008/026), bascule OBSERVE → ENFORCE (D-293), `tnt.auth.jwt.enforce-issuer-audience`.
- Déclaration des 99 permissions et 15 rôles chez Yowyob : faite le 2026-12-23 ; noms à aligner avec le Core si changement.

## 6. Link (état et restes)

Fait : vues organisation/agence (D-255), BFF carte MAAS, cookie de session fractionné et identifiants MAAS (commit local `3de1dfc`), bruit de journal du flux temps réel (`617ce7d`), délai SSO 30 s.
Reste : identifiants du Core placés dans `.env.local` (fait le 2026-12-30), mais **pas encore de test d'un parcours complet connecté** ; flux temps réel lent sur le Core dev ; *fait le 2026-12-30 (commit local, non poussé)* : conditions d'utilisation à accepter et « Mes données » dans Link ; lots du périmètre D-239 à valider (projection automatique, BFF Next, DAO, position opt-in) ; limite assumée de D-255 (un acteur n'ayant jamais ouvert Link avec son contexte n'apparaît pas).

## 7. Frontends : commits locaux à pousser sur demande

Go : `ee500ec` (prix lu depuis l'annonce) + diagnostic de jeton ; POINT, Entry, Market : délai SSO ; Link : délai SSO, cookies/MAAS, journal. Aucun n'est poussé tant que le mainteneur ne l'a pas demandé (frontends en ligne laissés intacts pour la démo).

## 8. Documentation et mémoire

Registre : D-398 (431 MAAS) et D-399 (prix fixe Go) consignés ; à ajouter : question `tid`/tenant unique, décision de fractionner les cookies de session (Link, puis Market), correctif du flux de notifications. Spécification d'administration : mettre à jour avec les routes ajoutées le 2026-12-30.


## Mise à jour du soir (2026-12-30)

- **Fait au Core** : plafond des recherches de lieux et itinéraires par personne (429 `RATE_LIMITED`, 240/min, propriété `tnt.gofp.maps.per-minute`) ; l'adresse technique `…@gofp.provisioned` n'est plus renvoyée par `/api/auth/me` ; un identifiant de propriétaire absent ne rattache plus les points sans propriétaire à n'importe quel compte.
- **Constaté, non traité (refonte structurelle)** : le test d'architecture `LayeringArchitectureTest.applicationMustNotDependOnAdapterOut` signale environ 3 000 dépendances de la couche application vers des adapters (services d'analytique de l'agence qui lisent les dépôts d'autres modules, services GOFP qui manipulent des entités de persistance). À traiter module par module, par ports de sortie.
- **Reste au Core** : création des comptes : remplacer l'adresse technique par l'adresse Kernel réelle (lecture du profil Kernel à la provision) ; D-375 profils Agence/point relais et adresses dans l'export et l'effacement ; BIL-015, BIL-008 ; éditeurs Kafka directs (stock, produit, route, temps réel, rôles/audit) vers le chemin après-validation ; tests des modules agence sans test.

### Suite du soir (2026-12-30, après la demande « chantiers de code encore ouverts »)

**Fait** :
- Comptes Go : la ligne `gofp_users` prend l'adresse que la personne lit (adresse de secours Kernel), son nom et son téléphone depuis `GET /api/users/me` du Kernel (D-401) ; l'adresse technique n'est plus qu'un repli ; les lignes anciennes sont complétées à un appel ultérieur.
- Droits sur les données (D-375) : export et effacement couvrent le propriétaire de point relais et son équipe, la candidature d'agence, le personnel d'agence retrouvé par e-mail ou téléphone, et les carnets d'adresses.
- Lectures sensibles (D-376) : l'ouverture du dossier d'une personne et de la boîte du support laissent une ligne dans le journal.
- Éditeurs d'événements : stock, produit, route, temps réel, géographie, synchronisation etc. passaient déjà par l'outbox (la note précédente était périmée) ; seule la révocation d'un rôle prévenait les autres instances **avant** le commit (corrigé). Restent volontairement directs : l'ETA de la route (télémétrie éphémère), la diffusion de changement de permission et le fil d'audit des administrateurs, la suggestion de mutualisation de Link (enregistrée avant l'envoi).
- BIL-008 (transaction courte, PDF après commit) et BIL-015 (`Money` de Market).
- Modules Agence sans test : analytics (4), inbox (7), onboarding (11), fleet-local (18). Ces tests ont révélé trois défauts, corrigés : la boîte d'une agence (lecture, création, « lu ») était ouverte à tout appelant du tenant ; la flotte d'une agence et le lien FleetMan (qui porte un jeton de rafraîchissement chiffré) aussi ; `Vehicle.unassign` remettait en service un véhicule retiré. Les trois sont maintenant réservés aux membres de l'agence (D-363).

**Constaté, non traité, décision ou périmètre produit à fixer** :
- Onboarding agence : `reject` n'a pas de garde d'état (une demande déjà approuvée peut être « rejetée » par un appel isolé) et `approve` d'une demande rejetée est accepté. À confirmer : une réouverture est-elle voulue ?
- Market : les `TODO(market-migration)` restants (images de fiche et d'avis, diffusion de l'ETA en livraison) ne sont pas des manques de câblage : ni les commandes ni `MarketOrder` ne portent d'image ou de position ; il faudrait d'abord un contrat (champ photo, source de position).
- Le test d'architecture `LayeringArchitectureTest` (≈ 3 000 dépendances application → adapter) demande une refonte par ports de sortie, module par module.
- Le téléphone du destinataire est lu à de nombreux endroits (livraisons, ventes, inventaire, missions d'agence) : une journalisation de ces lectures demande de choisir lesquelles comptent comme « consultation par le personnel ».
- GOFP-027 (partiel) : la recherche d'un livreur par numéro passe maintenant par l'index existant des 9 derniers chiffres (plan vérifié : `Index Scan using idx_gofp_users_phone_last9`) ; reste l'index `pg_trgm` pour la recherche par nom (extension à autoriser côté base).
- D-402 : la recherche de points relais proches (`GET /api/v1/gofp/relay-point-profiles/nearby`) est publique (vue publique seule, 60 requêtes/minute/adresse, `429 RATE_LIMITED`). Elle lisait le hub et le propriétaire de **chaque** point, l'un après l'autre (≈ 2,2 s pour 487 points) : elle lit maintenant les lieux 16 à la fois, trie, et ne lit le hub que des plus proches (≈ 0,4 s). Reste possible : une lecture d'adresses par lot dans `tnt-geo-core` (le port n'a que `findById`).

## D-403 — images des objets (2026-12-31)

Fait : point relais (six images au plus, dans la vue publique) et véhicule d'agence (six images). Restes possibles : (1) la galerie du véhicule d'un livreur Go reste à quatre photos (non demandé) ; (2) le point relais et l'antenne d'agence gardent une seule photo de couverture ; (3) les routes de retrait par le personnel ne laissent pas de ligne au journal d'administration ; (4) les images sont stockées sur le disque du conteneur (`uploads/images/`) : à confirmer avec le DevOps (Savio) qu'un volume persistant est monté, sinon elles disparaissent à chaque redéploiement ; (5) frontends : POINT (galerie de six images dans le panneau « Visuels », images dans la recherche publique), Agency (envoi des photos du véhicule), non faits tant que les frontends restent locaux.
