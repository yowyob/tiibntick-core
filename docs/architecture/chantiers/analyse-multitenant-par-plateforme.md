# Pertinence du multi-tenant par plateforme TiiBnTick — analyse (2026-12-14)

Demande du mainteneur : « le multi-tenant n'est pas pertinent pour Go-Freelancer (tout est indépendant et sans
organisation) mais l'est dans une certaine mesure pour AGENCY et POINT, car chaque agence ou point relais est une
organisation. Analysons cela. » Et : « l'administrateur doit pouvoir administrer et même supprimer, peu importe le
tenant, tout ce qui reste hors organisation. » Ce document est une **analyse** : aucune migration n'est faite ;
les décisions à prendre sont en section 7 et passeront par le registre des décisions.

## 1. Rappel : ce que sont un tenant et une organisation ici

- **Tenant (Kernel)** : frontière d'isolation et *espace de connexion*. Le jeton porte un `tid` ; presque toutes les
  routes `/api/v1/tenants/{tenantId}/…` exigent « tenant de l'URL = tenant du jeton » (`TenantPathGuardWebFilter`).
  Une même personne a un contexte par espace (`SHARED_SPACE` personnel, `PLATFORM`, espace d'une organisation) et en
  choisit un à la connexion (`discover-contexts` → `select-context`).
- **Organisation (Kernel)** : entité métier *à l'intérieur* d'un tenant (agence, point relais). Elle porte son
  personnel, ses rôles, son portefeuille, sa facturation.
- Un tenant sert donc à deux choses différentes : **isoler des données** (utile) et **cloisonner des connexions**
  (subi : deux personnes qui doivent se parler peuvent se trouver dans deux espaces).

## 2. Preuves tirées du test en conditions réelles (2026-12-13/14)

Le test bout en bout avait un client dans l'espace `af1f5fb6-…` et un livreur dans `00000000-…0001`. Les **cinq
défauts** trouvés viennent de cette seule situation :

1. liste de livraisons, statut et volume du livreur vides ou faux (lectures liées au tenant du jeton) ;
2. suivi public refusé ;
3. identifiant de client rejeté ;
4. cloche en erreur (en-tête de tenant) ;
5. chat de négociation en 404 pour le livreur (annonce lue dans le tenant du livreur).

Le module Go compte **54 lectures** du tenant courant (`TenantContextHolder.currentTenantId`) et 6 changesets qui
touchent `tenant_id` ; chaque cas « personne dans un autre espace » a été corrigé par un contournement local
(`…AnyTenant`, `announcementTenant`, lot C-56). Autrement dit, le modèle actuel **suppose** un tenant unique pour tous
les acteurs d'une course, et le code le répare cas par cas.

## 3. Go-Freelancer — le multi-tenant n'apporte rien, et coûte

- Acteurs : clients et livreurs **indépendants** (aucune organisation), la place de marché met en relation *tout le
  monde avec tout le monde* (annonce, candidature, chat, séquestre, évaluation).
- L'isolation par tenant y est **contraire au produit** : une annonce doit être visible de tout livreur éligible, quel
  que soit son espace de connexion.
- Données personnelles : les profils Go (client, livreur) sont rattachés à *une personne*, pas à un espace ; le
  portefeuille Kernel est déjà par propriétaire (`ownerId`), pas par tenant.
- Administration : sans tenant à choisir, l'administrateur voit et traite tout (suppression comprise) sans exception
  à D-178.

**Conclusion : pertinence faible → un seul périmètre « marché » pour toutes les données Go.**

## 4. POINT (point relais) — pertinence partielle, deux faces

- Face **organisation** : personnel du guichet, flotte, stock du relais, annonces du relais, retrait. Données
  propres à la structure, bien isolées par organisation.
- Face **marché** : l'emplacement, la capacité, les horaires et le dépôt/retrait sont consommés par des clients et
  des livreurs de n'importe quel espace (dépôt par un livreur d'un tenant, retrait par un client d'un autre). C'est la
  même contrainte qu'en Go.
- Un tenant *par* point relais est lourd (provisionnement Kernel, rôles, options, par point) et recrée le cloisonnement
  de connexions sans bénéfice : un point relais est petit.

**Conclusion : pertinence moyenne → organisation par point relais, dans un tenant commun « réseau de points » ; la
face marché publiée dans le périmètre marché.**

## 5. AGENCY — pertinence forte

- Une agence est une entreprise : personnel salarié, rôles internes, facturation, commissions, conformité,
  hiérarchie siège → agences de ville → agences de quartier. Isolation entre agences **voulue** (une agence ne doit
  jamais voir les clients ni les chiffres d'une concurrente).
- L'intégration existante provisionne déjà un tenant et des rôles par agence (`AgencyOnboardingOrchestratorService` :
  `provisionForTenant`, options par défaut). Le multi-tenant y est **le bon modèle**.
- Points de contact avec le marché : une agence peut publier une annonce ou recevoir une course du marché → échange par
  *contrats explicites* (événements Kafka, annonces dans le périmètre marché), jamais par lecture de tables de l'autre
  tenant.

**Conclusion : pertinence forte → tenant par agence (le siège est la racine ; agences de ville/quartier = organisations
Kernel du même tenant).**

## 6. Récapitulatif et options

| Plateforme | Acteurs | Isolation utile ? | Recommandation |
|---|---|---|---|
| Go-Freelancer | individus | non | **un périmètre « marché »** pour toutes les données Go |
| POINT | mini-organisations | oui, par organisation | **une organisation par point**, dans un tenant commun ; face marché dans le périmètre marché |
| AGENCY | entreprises | oui, forte | **un tenant par agence** ; hiérarchie en organisations ; échanges par contrats |
| Administrateur (TNT_ADMIN) | plateforme | — | lecture inter-tenant (D-178) **et**, pour le périmètre marché, écriture/suppression sans restriction |

Options pour Go (l'essentiel du gain) :

- **A. Statu quo + rustines** : coût continu (un défaut par nouveau cas), déjà 5 trouvés en un test.
- **B. Périmètre marché (recommandée)** : les écritures Go prennent un tenant constant (« tenant marché », par exemple le
  tenant système) quel que soit le tenant du jeton ; les lectures Go ignorent le tenant du jeton. Les colonnes
  `tenant_id` restent (pas de migration destructive), une migration remet les lignes existantes au tenant marché. Le
  jeton ne sert plus qu'à *identifier* la personne. Les routes `/api/v1/tenants/{t}/…` du Core restent pour l'agence.
- **C. Supprimer `tenant_id` des tables Go** : plus propre, plus risqué (migration lourde, contrat des routes).
  À envisager après B.

Pour que B tienne, trois règles : (1) ce qui est *donnée d'organisation* (équipe d'un point, stock, employés d'une
agence) ne passe jamais dans le périmètre marché ; (2) les routes Go n'exposent que des vues masquées d'une personne à
une autre (déjà le cas : D-137) ; (3) l'administrateur marché agit par des routes `/api/v1/admin/…` explicites et
auditées plutôt que par un contournement du garde de tenant.

## 7. Décisions à prendre (non prises)

1. Adopter le périmètre marché pour Go (option B) ? Quel tenant constant : le tenant système ou un tenant « marché »
   dédié ?
2. Point relais : organisation dans un tenant commun, ou tenant par point ?
3. Agence : confirmer un tenant par agence avec hiérarchie en organisations Kernel.
4. Administrateur : confirmer que TNT_ADMIN peut **supprimer** toute donnée hors organisation (périmètre marché) par des
   routes `/api/v1/admin/**` auditées, et que pour une organisation il garde la lecture inter-tenant (D-178) plus des
   actions d'administration nommées (D-201 : annulation d'une livraison).

Ce qui est déjà fait dans ce sens : D-178 (lecture inter-tenant), D-201 (annulation par un administrateur), correctifs
inter-tenants du 2026-12-14. La spec d'administration (`docs/plateforme-administration/specifications.md`, section 7)
liste les routes d'administration du périmètre marché.

## 8. Mise en œuvre pour Go-Freelancer (2026-12-14, D-208)

Option B retenue et réalisée (voir D-208) : tenant marché = tenant système, point d'entrée unique
`TenantContextHolder.currentTenantId()`, migration des lignes existantes par la tâche de démarrage
`MarketPerimeterMigration`, retour arrière par `tnt.gofreelancer.market-perimeter.enabled=false`.

À savoir pour l'exploitation :
- aucune action manuelle : au premier démarrage la tâche déplace les lignes puis ne se relance plus ; son résultat est dans
  `gofp_startup_jobs` (`name = 'go-market-perimeter-001'`, colonne `details` = nombre de lignes déplacées par étape) ;
- une étape dont la valeur est `-1` a échoué (table absente, contrainte) : lire le journal `MARKET_PERIMETER_MIGRATION` ;
- pour rejouer : supprimer la ligne de `gofp_startup_jobs` ; la tâche est idempotente.

Reste à décider (section 7) : organisation par point relais, tenant par agence, option C (suppression de `tenant_id`).

## 9. Suite pour Go-Freelancer : plus aucune dépendance au tenant de la requête (2026-12-16)

Directive du mainteneur : le multi-tenant ne doit plus concerner les fonctions métier de Go-Freelancer, et les livraisons
se font sans problème de tenant. Après D-208 (tenant constant du périmètre marché), ce lot retire la dernière dépendance :
**le tenant du jeton ou de la requête**.

- **Principe** : une ligne Go (annonce, réponse, livraison) est retrouvée **par son identifiant**. Le tenant à
  passer aux fonctions de `tnt-delivery-core`, qui prennent un tenant en paramètre, est celui **de la ligne** (résolu par
  `findDeliveryTenantId` / `findAnnouncementTenantId`) ; à défaut, `TenantContextHolder.marketTenant()`.
- **Code** : `DeliveryLifecyclePortAdapter`, `DeliveryAnnouncementPortAdapter`, `CoreDeliveryAssignmentAdapter`,
  `CoreDisputeParticipationAdapter` ; `tnt-delivery-core` reste purement piloté par son paramètre (aucun changement de contrat).
- **Chat** : la politique de participation de la négociation (`NegotiationParticipationPolicy`) retrouve l'annonce par son
  identifiant ; le module `tnt-chat-core` n'a pas de tenant du tout (D-209).
- **Preuves** : `DeliveryLifecycleIsTenantFreeTest`, `RowsAreFoundByIdWhateverTheTenantIntegrationTest` (Postgres réel :
  une ligne d'un autre tenant est retrouvée et pilotée), `NegotiationParticipationPolicyTest`.
- **Litiges et incidents (D-210)** : `ef9cce04` n'avait rendu sans tenant que la vérification de participation de Go
  (`CoreDisputeParticipationAdapter`) ; les routes et le stockage de `tnt-dispute-core` et tout `tnt-incident-core` restaient
  limités au tenant du jeton. C'est corrigé : un litige ou un incident est **enregistré sous le tenant de la livraison**
  (`resolveTenant`, `findMissionTenantId`), puis **atteint par identité** : ses parties (demandeur, défendeur, déclarant) le
  lisent et agissent dessus quel que soit le tenant de leur jeton ; un gestionnaire de tenant reste dans son tenant ; un
  administrateur de plateforme voit tous les tenants. Règle partagée : `DisputeTenantScope` (litiges), `IncidentRequesterContext`
  + `IncidentQueryService.assertAccessible` (incidents). Les listes « les miennes » couvrent tous les tenants.
- **Limite assumée** : les fonctions de `tnt-delivery-core` gardent leur paramètre de tenant (Agency et Market en ont besoin) ;
  c'est Go qui ne le fournit plus depuis la requête.
