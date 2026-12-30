# Lot V4-A — argent du wallet et des relais (D-361, D-367, D-369, D-373)

Annexes couvertes : BIL-M-001, MET-M-010, GOFPM-M-005 (caisse) ; MET-M-004, GOFPM-M-002, MET-010 (relais et agence) ;
BIL-M-005, MET-M-002, BIL-M-004, REA-M-001, GOFP-M-001 (contrôles et relevés) ; MET-M-011, MET-M-005 (contre-remboursement, annulation).

## Limites du Kernel qui bornent la conception

- Les parts (`shares`) d'un séquestre sont fixées à la retenue : on ne peut ni en ajouter ni en modifier ensuite.
- Remboursement et libération d'un séquestre sont tout ou rien (le remboursement ne prend que `reason`).
- Les recharges vivent entièrement dans le Kernel (D-370) : elles ne sont pas rapprochées côté Core.
- Le Kernel ne crédite pas sans code : une remise (reversement) exige son défi + code.

## Réglages (un seul endroit)

`GET|PUT /api/v1/admin/money-rules` (`escrow-admin:read|manage`, journal `PLATFORM_MONEY_RULES_CHANGED`) — colonnes
`money_*` de `administration.tnt_platform_options` (changeset administration 015). Défauts : seuil d'écart 500 XAF,
délai de reversement 48 h, part d'agence 10 %, plafond contre-remboursement 200 000 XAF, frais d'annulation 20 %,
relance des impayés 7 jours. Cache 20 s, défauts si lecture impossible.

## D-361 — clôture de caisse

- Attendu = somme des `amount_to_remit` des encaissements espèces `COLLECTED` + contre-remboursements `COLLECTED`, non clôturés.
- Écart = attendu − remis. ≤ seuil : noté. Manque > seuil : cas d'argent `CASH_VARIANCE` + dette `CASH_VARIANCE` au nom du
  livreur (référence `CASH_CLOSURE:<id>`, recouvrement Kernel comme les autres dettes). Excédent > seuil : cas `CASH_SURPLUS`.
- Routes : `GET /api/v1/billing/cash-closures/mine/expected`, `POST /api/v1/billing/cash-closures` ;
  admin : `GET /api/v1/admin/cash-closures`, `GET .../expected?courierActorId=`, `POST /api/v1/admin/cash-closures` (journalisé).
- Délai : planificateur horaire (ShedLock) → cas `CASH_REMIT_OVERDUE`, une fois par ligne (`overdue_alerted_at`).
- Tables : `billing.wallet_cash_closures`, colonnes `closure_id`, `overdue_alerted_at` sur `wallet_cash_collections`.

## D-367 — relais et agence

- Part d'agence : si le livreur appartient à une agence (`agency_hr.deliverers`, lu par `CourierAgencyBridge` dans le
  bootstrap) et que le pourcentage > 0, une part `MERCHANT` vers le portefeuille Kernel de l'agence est ajoutée à la
  création de l'intention (`AgencyShareService`, `AgencySharePolicy` : % du prix, plafonné à ce que le prélèvement
  plateforme laisse). Règlement `AGENCY_SHARE` enregistré à la libération du séquestre ou au reversement espèces.
  Sans agence, sans portefeuille ou Kernel muet : pas de part, jamais de refus de livraison.
- Garde du relais : calculée **au retrait** (le Kernel ne peut pas ajouter de part après coup) : frais de garde =
  tarif/jour du relais après le délai de grâce ; pénalité = pénalité/jour × jours commencés après `relayStorageExpiresAt`.
  `RelayDepositService` écrit le détail dans `billing.wallet_relay_fees` et règle `frais de dépôt + garde + pénalité`
  (`RELAY_DEPOSIT`, CASH → `CASH_COLLECTED`, sinon `UNPAID`).
- Tableau administrateur : `GET /api/v1/admin/settlements/unpaid?type=&olderThanDays=&page=&size=` ;
  `POST /api/v1/admin/settlements/{id}/mark-paid?note=` (note obligatoire, journal `SETTLEMENT_MARK_PAID`).

## D-369 — contrôles et relevés

- Contrôle quotidien (03:30, ShedLock) : séquestres HELD/FROZEN et encaissements OPEN/COLLECTED comparés au Kernel
  (statut, montant du séquestre) ; règlement `ESCROW` payé dont le séquestre n'est pas libéré. Un cas par écart
  (`RECONCILIATION_ESCROW|CASH|SETTLEMENT`, référence stable → pas de doublon). Lancement manuel : `POST /api/v1/admin/reconciliation/run`.
- Relevé mensuel : `GET /api/v1/billing/statements/mine?month=YYYY-MM` (+ `mine.csv`) ; admin `GET /api/v1/admin/statements?partyId=&month=` (+ `.csv`).
  CSV protégé contre l'injection de formule.
- Relance : règlement `UNPAID` depuis plus de 7 jours → cas `UNPAID_SETTLEMENT` (référence `<id>#<n>`), puis tous les 7 jours.

## D-373 — contre-remboursement et annulation

- `PUT /api/v1/billing/deliveries/{id}/cod {amount}` (expéditeur payeur, identité vérifiée **sans condition**, ≤ plafond), `GET .../cod`,
  `GET /api/v1/billing/cod/mine`, `POST .../cod/remit/challenge`, `POST .../cod/remit {challengeToken, code}`.
- À la livraison, le Core ouvre l'encaissement Kernel (`subjectType COD`, part `MERCHANT` = portefeuille de l'expéditeur) et le marque collecté.
  Reversement refusé (409 `CASH_CLOSURE_REQUIRED`) tant que la caisse du livreur n'est pas clôturée.
- Annulation par l'expéditeur **après collecte** (séquestre ESCROW) : le séquestre est remboursé en entier (limite Kernel), l'expéditeur reçoit
  une dette `CANCELLATION_FEE` (référence `CANCEL_FEE:<livraison>`, % du prix, jamais plus que la part du livreur) et un cas
  `CANCELLATION_FEE_PAYOUT` pour que l'administrateur paie le livreur une fois la dette remboursée.

## Ce qui n'est pas fait / limites

- Pas de clôture de caisse côté relais (même mécanique possible, non construite).
- Tarif au poids / au volume du relais non appliqué (seuls jour, grâce, pénalité, frais de dépôt).
- Pas de notification utilisateur (gabarits i18n à créer) : les relances et alertes sont des cas d'argent + logs.
- Le frais d'annulation est dû par dette, pas prélevé : le Kernel ne libère pas partiellement un séquestre.
