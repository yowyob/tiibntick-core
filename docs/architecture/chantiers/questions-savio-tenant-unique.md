# Questions à poser à Savio (Kernel) — tenant unique

Lot L0 du chantier [tenant unique](tenant-unique-et-catalogue-des-roles.md), rédigé le 2026-12-20. Le Core a été adapté
à partir de ce que le mainteneur a rapporté de l'échange avec Savio : un seul tenant `11111111-1111-1111-1111-111111111111`
qui contient **tous les espaces** créés dans le Kernel, les espaces étant isolés entre eux et placés côte à côte.
Les points ci-dessous n'ont **pas** été confirmés par le Kernel ; chacun dit ce que le Core suppose aujourd'hui.

| # | Question | Ce que le Core suppose | Si c'est faux |
|---|---|---|---|
| Q1 | **Où l'espace figure-t-il dans le jeton ?** Quelle revendication porte l'identifiant de l'espace (et de l'organisation) : `tid` seul, `oid`, `aid`, autre ? | `tid` vaut toujours le tenant unique ; l'isolation passe par les identifiants d'organisation et d'agence portés par les rôles (`ROLE_X#AGENCY:<id>`, `#ORGANIZATION:<id>`). | Si l'espace n'est que dans une revendication à part, les contrôles « mon espace » du Core (`TenantPathGuard`, gardes d'accès aux ressources) doivent la lire. |
| Q2 | **Une définition de rôle déclarée dans 11111111-… est-elle visible et attribuable dans tous les espaces ?** Ou chaque espace a-t-il ses propres définitions ? | Une définition unique (D-213) : les 11 rôles TiiBnTick sont déclarés une fois sous le tenant unique, l'attribution est faite par portée. | Si les définitions sont par espace, le provisionnement au démarrage doit être refait pour chaque espace créé (nouveau besoin). |
| Q3 | **Le propriétaire d'un espace peut-il créer un rôle de même code qu'un rôle TiiBnTick** (par exemple `AGENCY_MANAGER` avec d'autres permissions), puisque tous les espaces partagent le tenant ? | Non pertinent pour le Core : il ne lit que ses propres définitions (enum `TntRole`) et refuse tout `TNT_ADMIN` venu du jeton (D-162). | Une collision de codes côté Kernel fausserait l'attribution : à interdire ou à préfixer côté Kernel. |
| Q4 | **Garde `/api/v1/tenants/{tenantId}/…` (`TenantPathGuard`)** : avec un seul tenant, le Kernel l'accepte-t-il sans condition pour les appels de Go ? Existe-t-il une garde équivalente par espace ? | Sans objet pour Go (il n'a plus de notion de tenant, D-214) ; la garde reste côté Core pour les autres modules. | Si le Kernel garde l'espace, Go doit transmettre l'espace dans ses appels sortants. |
| Q5 | **Compte sans espace** : un compte qui n'a encore demandé aucun espace a-t-il quand même `tid` = tenant unique et peut-il être premier administrateur ? | Oui : les deux premiers administrateurs sont identifiés par leur identifiant de compte (`GET /me`), sans espace. | Si le jeton d'un compte sans espace n'a pas de `tid`, la connexion du premier administrateur échoue : prévoir le repli sur `tnt.platform.tenant-id` (déjà fait côté Core pour l'audit). |
| Q6 | **Abonnement** : confirmer que le Core n'a jamais à vérifier l'abonnement d'un espace à un service (D-217) et que le Kernel refuse lui-même l'accès non abonné. | Le Core ne vérifie rien. | Un port « abonnement » serait à ajouter, avec ses appels au Kernel. |
| Q7 | **Anciennes données** : confirmer que `fbd90da6-…` (ancien tenant système) et les comptes de test qui y vivent sont abandonnés côté Kernel, sans besoin de rattachement au tenant unique. | Abandonnées (directive du 2026-12-20). | Un script de rattachement Kernel serait à écrire (lot L5, supprimé). |

Les réponses sont à consigner au registre des décisions (`docs/decisions/registre-decisions.md`) dès réception.
