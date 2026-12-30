# Market : transmettre l'utilisateur final au Core (D-231)

Document pour l'équipe du **backend Market** (`tiibntick-market-backend`). Le Core ne peut pas le modifier : c'est à ce backend d'envoyer le jeton de la personne.

## Ce que fait le Core

Le backend Market appelle `/api/v1/platform/market/**` avec sa clé (`X-Client-Id`, `X-Api-Key`, portée `MARKET:*`). Cette clé dit **quel backend** appelle, pas **quelle personne** l'utilise. Depuis D-231, si l'appel porte aussi l'en-tête

```
Authorization: Bearer <jeton d'accès de la personne, celui délivré par Yowyob One ID>
```

le Core :

1. vérifie d'abord la clé du client et sa portée (inchangé : 401 si la clé est fausse) ;
2. vérifie la **signature** et la validité du jeton de la personne ; un jeton absent, invalide ou expiré est **ignoré** (l'appel reste celui du backend seul, sans personne) ;
3. fait de la personne l'authentification de la suite de la requête : son identifiant, son locataire, ses rôles et leurs permissions s'appliquent comme sur un appel direct.

## Permissions évaluées sur la personne

| Fonction | Permission | Rôle qui la porte |
|---|---|---|
| Modifier, soumettre, retirer, supprimer **son** annonce | `market-listing:write` | `MARKET_PROVIDER` |
| Offres de service (créer, modifier, activer, désactiver, archiver) | `market-offer:write` | `MARKET_PROVIDER` |
| Campagnes et codes promo | `market-campaign:write` | `MARKET_PROVIDER` |
| Contrats marchands (négocier, contresigner, résilier, renouveler) | `market-contract:write` | `MARKET_PROVIDER` |
| Répondre à une demande de devis | `market-quote:respond` | `MARKET_PROVIDER` |
| Traiter une commande reçue (confirmer, expédier, en transit, livrée, terminée) | `market-order:manage` | `MARKET_PROVIDER` |
| Passer, payer, annuler une commande | `market-order:create` | `CLIENT` |
| Demander un devis, choisir, refuser, annuler | `market-quote:create` | `CLIENT` |
| Laisser un avis | `market-review:create` | `CLIENT` |
| Signer un contrat marchand | `market-contract:sign` | `CLIENT` |

Lecture, recherche et vitrine publique : aucune permission. **Créer sa première annonce ne demande aucune permission** : c'est ce qui fait de la personne un prestataire (`MARKET_PROVIDER` lui est alors attribué).

## Mode de déploiement

Propriété `tnt.market.permissions.mode` du Core (D-233) :

- `identified` (**défaut**) : le Core répond **403** (`ROLE_FORBIDDEN`) à la personne transmise qui n'a pas la permission ou qui agit sur la ressource d'un autre. Toute valeur inconnue retombe sur ce mode (échec sûr).
- `log` (à demander explicitement) : le Core évalue et **journalise** seulement ce qu'il refuserait (`Market permission … would be refused to user …`). Rien n'est refusé : utile pour une migration observée.

Dans les deux modes, un appel **sans personne** n'est jamais refusé par une permission par utilisateur.

## Propriété et enrôlement (D-233)

- **Propriété.** `tnt_market.market_resource_owners` enregistre qui a créé chaque annonce, offre, campagne, contrat, demande de devis, commande et avis. Modifier la ressource d'un autre répond 403 « this <ressource> belongs to someone else » ; sont admis : le propriétaire, un membre de sa organisation et un administrateur du Market (`market-commerce-admin:manage`).
- **Enrôlement à la première action.** Pas d'attribution de masse. Une permission de prestataire donne `MARKET_PROVIDER` seulement à un prestataire connu (annonce déjà au registre, ou annonce dont le `providerId` est son identité) ; une permission d'acheteur donne `CLIENT` (réglable : `tnt.market.permissions.auto-enroll-buyers`). Créer une annonce enregistre le propriétaire et accorde `MARKET_PROVIDER`.
- **Hors ligne.** Une opération refusée par le Core ressort dans `rejected` de `POST /api/v1/sync/push` (`operationId`, `aggregateType`, `aggregateId`, `code`, `reason`, et `details` : par exemple `{scope}` pour `IDENTITY_REQUIRED`), définitivement ; le refus d'une opération ne vide pas le reste de la file (D-332).
- **Interface.** `GET /api/v1/platform/market/me/access` rend `{permissions, admin}` pour afficher ou masquer les actions.

## À faire côté backend Market

1. Transmettre `Authorization: Bearer <jeton de la personne>` sur chaque appel déclenché par une action d'utilisateur (jamais le jeton d'un autre, jamais un jeton du backend lui-même).
2. Ne pas transmettre de jeton pour ses traitements internes (planifiés, pilotés par Kafka) : ils restent des appels du backend.
3. Relayer le **403** tel quel (corps `{error:{code,message}}`) : le front Market en tire un message clair dans la langue de la personne.

## Limites connues

- À la création d'une annonce, le `providerId` n'est pas confronté à l'appelant.
- La propriété des ressources créées **avant** D-233 repose sur les indices d'identité (le Kernel ne relie pas un acteur à une annonce sans preuve) ; un administrateur corrige au cas par cas (`POST /api/v1/admin/roles/assignments`).
- Retirer `CLIENT` à quelqu'un n'est pas un bannissement : la prochaine action d'acheteur le ré-enrôle.
- Deux équipes de **deux organisations différentes** ne partagent pas une ressource.
