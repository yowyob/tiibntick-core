# Agence, succursale, point relais d'agence et point relais POINT (D-221, D-222)

> Note de référence (2026-12-21). Elle fixe le vocabulaire et dit **où chaque notion est déclarée dans le code**. Les correspondances avec le Kernel ont été confirmées par le mainteneur ; le développeur responsable de TiiBnTick Agency a confirmé l'existence des points relais d'agence. Le multi-tenant de TiiBnTick POINT n'est **pas** tranché (attente de confirmations de Savio).

## 1. Hiérarchie du Kernel

```
espace Kernel
 └── organisation Kernel       (l'entreprise)
      └── agence Kernel        (un site de terrain où l'entreprise opère)
```

L'espace est **au-dessus** de l'organisation. Contraintes de création (D-224) : **une organisation ne se crée pas sans espace, une agence ne se crée pas sans organisation** ; un espace contient plusieurs organisations, une organisation plusieurs agences. Les espaces, organisations et agences ne sont **pas créés par le Core** : l'utilisateur est redirigé vers `dev.yowyob.com`, qui crée ou fait choisir ce qu'il faut, puis renvoie un **nouveau jeton**. Le jeton porte l'organisation (`oid`) et l'agence (`aid`) du contexte de travail (voir `yowauth-SSO/cahier-sso-applications.pdf`, §2.1 et §2.3 : une personne rattachée à une agence ne se voit proposer que ses agences ; un propriétaire peut prendre toute l'organisation ou n'importe quelle agence ; une agence fermée n'est jamais proposée).

## 2. TiiBnTick Agency : une entreprise à succursales

| Mot du métier | Objet Kernel | Objet du produit Agency (`tnt-agency-back-core`, module `tnt-agency-org-core`, schéma `agency_org`) | Projection dans le Core (`tnt-organization-core`) |
|---|---|---|---|
| **Agence** (au sens de l'entreprise de transport ou de voyage : General Express Voyages…) | **organisation** Kernel | `AgencyRegistryEntity`, table `agencies` (`kernel_organization_id`, `core_agency_id`) | agrégat `Agency`, table `tnt_agency` |
| **Succursale / antenne** (agence de Biyem-Assi, Tongolo, Carrière…) | **agence** Kernel | `AgencyBranchEntity`, table `agency_branches` (`core_branch_id`) | agrégat `Branch`, table `tnt_branch` |
| **Point relais d'agence** (`AgencyRelayHub`) | **agence** Kernel | `AgencyRelayHubEntity`, table `agency_relay_hubs` (`core_hub_id`, capacité, occupation, délai de rétention) ; opérations de colis dans le sous-paquet `hubops` | agrégat `HubRelais`, table `tnt_hub_relais` |

Depuis D-224, les lignes de succursale et de point relais d'agence gardent aussi **l'identifiant de l'agence Kernel** : colonne `kernel_agency_id` sur `tnt_branch`, `tnt_hub_relais`, `agency_branches` et `agency_relay_hubs`, à côté de l'identifiant de l'organisation Kernel de l'entreprise. Le `aid` du jeton se résout directement : `GET …/branches/by-kernel-agency/{id}` et `GET …/hubs/by-kernel-agency/{id}`.

Le produit Agency garde son propre registre et **pousse** une projection dans le Core par `OrganizationCorePort` (`registerAgency`, `registerBranch`, `registerHub`), sans appel HTTP. Rôles : `AGENCY_MANAGER` (entreprise ou succursale selon la portée), `BRANCH_MANAGER` (responsable d'antenne), `AGENCY_HUB_OPERATOR` (tient un point relais d'agence), `PERMANENT_DELIVERER`.

## 3. TiiBnTick POINT : un autre monde

Le **point relais POINT** est une mini-organisation (propriétaire, éventuellement sa propre flotte, prise en charge au guichet, retrait par le client, sous-traitance à un livreur indépendant). Il **n'a rien à voir** avec le point relais d'agence ci-dessus : les agences fonctionnent autrement. Rôle : `RELAY_OPERATOR`. Il est connu du Core par le registre des hubs de `tnt-geo-core` (`RelayHub`, table `tnt_geography.relay_hubs`, `branchId` nul pour un relais indépendant, agrément par l'administrateur : `relay:approve`, `relay:revoke`, D-129, D-138) et par le module Go (`tnt-go-freelancer-point-back-core`).

Le mot « hub » désigne donc, dans le code, **trois** choses distinctes :

| Où | Nom | À qui il sert |
|---|---|---|
| `tnt-agency-org-core` | `agency_relay_hubs` | produit Agency (source de vérité de l'agence) |
| `tnt-organization-core` | `HubRelais` / `tnt_hub_relais` | projection Agency dans le Core ; routes `/api/v1/tenants/{tenantId}/hubs`, permissions `hub:read`, `hub:manage`, `hub:search` |
| `tnt-geo-core` | `RelayHub` / `relay_hubs` | réseau de hubs de la plateforme (recherche à proximité, occupation, agrément) ; permissions `hub:search`, `hub:occupancy`, `relay:*` |

## 4. Décisions

- **Vocabulaire : documenter seulement.** Rien n'est renommé (`HubRelais`, `tnt_hub_relais`, `AgencyRelayHub`, `AGENCY_HUB_OPERATOR` gardent leur nom). Ces noms désignent des sites d'agence, jamais des points relais POINT.
- **Point relais d'agence dans geo-core (D-224, remplace « hors agrément » de D-222).** La création d'un point relais d'agence crée une ligne `relay_hubs` sous le même id que `coreHubId`, `APPROVED`, avec `branch_id` non nul (branche du Core, sinon agence du Core). Le point est donc retrouvé par la recherche de hubs, accepte les dépôts et suit ses places, alors que **sa gestion reste dans Agency**. L'administrateur peut encore suspendre ou révoquer la ligne (`relay:*`).
- **Lien avec l'agence Kernel (D-224).** Les espaces, organisations et agences sont créés ou choisis sur `dev.yowyob.com`, qui renvoie un jeton les décrivant (`oid`, `aid`). Le Core et Agency **gardent l'identifiant de l'agence Kernel** sur les lignes de succursale et de point relais d'agence.
- **Permissions inchangées (D-224).** `hub:*` garde ses deux usages ; `RELAY_OPERATOR` a perdu `hub:read` (D-222) mais garde `hub:search` et `hub:occupancy`.

## 5. Points ouverts

1. **Qui renseigne `kernelAgencyId` ?** Le champ est accepté à la création ; les lignes déjà créées l'ont à `NULL`. Le produit Agency doit l'envoyer (il le lit dans le jeton à la création) et reprendre les lignes existantes.
2. **Limites de la ligne geo-core** : rattacher plus tard un point à une branche ne change pas son propriétaire côté geo-core ; les points créés avant D-224 ne sont recopiés qu'à leur prochaine configuration.
3. **Multi-tenant et rattachement Kernel de TiiBnTick POINT** : voir § 6.

## 6. TiiBnTick POINT : à quel concept du Kernel rattacher un point relais (analyse du 2026-12-21)

**Proposition du mainteneur :** pour POINT, une **organisation Kernel** = le réseau de points relais d'un utilisateur ; une **agence Kernel** = chaque point relais de cet utilisateur. C'est exactement le schéma d'Agency (organisation = l'entreprise, agence Kernel = chaque site), avec un « propriétaire de réseau » à la place de l'entreprise.

**Ce que la contrainte du Kernel impose :** un propriétaire de points relais a besoin d'une organisation, donc d'un **espace** pour la contenir. Soit un espace par propriétaire, soit un espace commun « TiiBnTick POINT » qui contient une organisation par propriétaire : c'est la seule vraie décision (question au mainteneur).

**Pertinence du multi-tenant pour POINT :** avec le tenant unique, ni un tenant par propriétaire, ni un tenant par point ne se justifie. L'isolation entre propriétaires passe par l'**organisation** (`oid` : le réseau d'un utilisateur) et celle d'un point par l'**agence** (`aid`), comme pour Agency ; le cloisonnement des permissions suit déjà la portée `ORGANIZATION` (D-211). Le multi-tenant n'apporte rien de plus à POINT ; ce qui compte est le rattachement Kernel, pas le tenant.

**État du code (vérifié) :**
- `GofpRelayPoint` (module Go) : propriétaire = `coreFreelancerId`, lien avec le hub = `coreRelayPointId` (id de la ligne `relay_hubs` du cœur) ; **aucun identifiant d'organisation ni d'agence Kernel**, et le profil est unique par propriétaire (route `/relay-point-profiles/mine`, au singulier).
- `relay_hubs` (geo-core), `branch_id` nul pour un point POINT : **aucun identifiant Kernel**, ni propriétaire.

**Conséquences si la proposition est retenue (non faites) :** colonnes `kernel_organization_id` et `kernel_agency_id` sur `GofpRelayPoint` et sur la ligne `relay_hubs` des points POINT ; `aid` du jeton = le point relais courant ; plusieurs points par propriétaire (aujourd'hui un seul).

### 6.x Réalisation de D-225 (2026-12-21)

- **geo-core** : colonnes nullables `kernel_organization_id` et `kernel_agency_id` sur `tnt_geography.relay_hubs` (changeset `08_relay_hubs_kernel_ids`, index unique partiel : une agence Kernel = au plus un hub) ; `RelayHub` et `RelayHubEntity` les portent, `IManageRelayHubUseCase.assignKernelAgency` les enregistre.
- **Go** : colonnes nullables `kernel_organization_id` et `kernel_agency_id` sur `gofp_relay_points` (changeset `kid-l1-001-relay-point-kernel-ids`, index unique partiel). Elles sont remplies depuis le jeton (`oid`, `aid`) à la création d'un point, **jamais depuis le corps de la requête** ; elles sont conservées à chaque mise à jour.
- **Plusieurs points par propriétaire** : `RelayPointAccessGuard.currentRelayPoint` choisit le point dont l'agence Kernel est l'`aid` du jeton (sinon le plus récent, comme avant). `PUT /api/v1/gofp/relay-point-profiles/mine` met à jour le point de l'`aid` ; avec un `aid` nouveau, il **crée un second point** (en attente d'approbation) ; un point antérieur à D-225 (sans agence Kernel) est **adopté** par le premier `aid` qui le modifie. Sans `aid` dans le jeton, le comportement à point unique est inchangé.
- **Nouvelle route** : `GET /api/v1/gofp/relay-point-profiles/mine/all` liste tous les points du propriétaire, le plus récent en premier. `GET /mine`, `/mine/expected-parcels` et les détails (horaires, photos) suivent le point courant.
- **Approbation** : au moment où le hub geo-core est créé, les identifiants Kernel du point y sont reportés.
- **Tests** : `RelayPointKernelAgencySelectionTest` (garde), `AgencyHubMirrorTest` (geo-core), `PointKernelAgenciesFullStackIT` (application réelle et PostgreSQL : deux `aid`, deux points, ids imposés par le corps ignorés, hub geo-core).
- **Limites** : la création de l'espace, de l'organisation et de l'agence Kernel reste côté dev.yowyob.com ; les points déjà approuvés avant D-225 ne reportent leurs identifiants sur le hub qu'à leur prochaine approbation (l'identifiant d'agence est d'abord adopté sur la ligne Go).

### 6.y Flotte, envois au guichet et colis non retirés (D-228, 2026-12-21)

Un point relais POINT est une mini-organisation : son agence Kernel porte **sa flotte** (véhicules enregistrés avec l'organisation et l'agence du point, conduits par des livreurs indépendants agréés). Les routes `/api/v1/gofp/relay-point-profiles/mine/fleet/**` en sont l'unique entrée côté POINT ; elles s'appuient sur le port `AgencyFleetUseCase` de `tnt-resource-core` (isolation par agence, sans rôle `resource:*`). Les envois pris au comptoir sont des annonces du propriétaire (`/api/announcements/mine`), choisies et payées par le défi/confirmation existant. Les colis non retirés sont une lecture du stock comparée aux jours gratuits du point ; le cycle officiel (échéance, `NOT_COLLECTED_AT_RELAY`, retour à l'expéditeur) reste celui de D-147/151/152.

### 6.z L'équipe d'un point relais (D-229, 2026-12-22)

Le point relais a une équipe : un propriétaire (par propriété de la fiche livreur qui possède le point, rôle `RELAY_POINT_OWNER` accordé à l'enregistrement, portée = organisation Kernel du réseau), des **gestionnaires** (`RELAY_POINT_MANAGER`), des **opérateurs de guichet** (`RELAY_OPERATOR`) et des **chauffeurs** (`RELAY_POINT_DRIVER`), tous trois de portée **agence Kernel du point**. Le chauffeur est permanent ou indépendant : c'est une donnée de son appartenance (`contractType`), pas un rôle ; un chauffeur peut servir plusieurs points (une appartenance et une affectation par point). Routes : `GET|POST /api/v1/gofp/relay-point-profiles/mine/team`, `POST …/team/{id}/revoke`, `POST …/team/{id}/role`, `GET …/mine/place` (ce que l'appelant est sur son point courant). La table `gofp_relay_point_team_members` est ce que POINT croit ; les affectations de rôle du Core (et, après envoi, du Kernel) sont accordées au mieux à côté. Pour qu'une personne relevée par un gestionnaire ou un opérateur arrive avec la bonne agence dans son jeton, il faut aussi la rattacher à l'agence Kernel du point sur dev.yowyob.com (point ouvert P-1 du brief).
