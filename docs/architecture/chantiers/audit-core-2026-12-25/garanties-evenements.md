# Ce que le Core garantit réellement pour les événements (REA-004)

Rédigé le 2026-12-25 après l'audit. Ce document remplace, pour tout lecteur du code, les javadocs qui parlent encore d'« outbox transactionnel » ou d'`OutboxPollerService` : ces deux mécanismes ne sont plus câblés (décision D-061 du 2026-09-18, reprise automatique à la place).

## Garantie réelle

1. **Au moins une fois, pas exactement une fois.** Le relais `OutboxRelayService` reprend les enveloppes `FAILED`, les `PENDING` trop anciennes et les `RETRYING` expirées ; un consommateur peut donc recevoir deux fois le même événement et doit être idempotent (clé : identifiant de l'événement).
2. **L'envoi à Kafka a lieu avant le commit du service appelant.** `EventPublisherService.publish` enregistre l'enveloppe puis envoie, dans sa propre méthode transactionnelle, avant que la transaction métier de l'appelant ne soit validée. Conséquences acceptées : un événement peut partir pour une écriture finalement annulée ; un consommateur très rapide peut relire un état pas encore validé.
3. **Autre pool de connexions = autre transaction.** Market, Link et Go écrivent leurs données sur leur propre pool ; l'enveloppe, elle, est écrite sur le pool du Core. « Même transaction » est faux pour ces trois produits (voir REA-003 : Market a maintenant son gestionnaire de transactions, `marketTransactionManager`).
4. **Un événement n'est jamais perdu en silence côté publication** : un échec Kafka laisse l'enveloppe en `FAILED`, visible dans les statistiques et rejouable par un administrateur.

## Règles pour écrire un consommateur ou un publisher

- Un consommateur ne suppose jamais que la donnée citée est déjà visible : il relit, ou il traite un événement dont la donnée est incluse.
- Un consommateur est idempotent (table de déduplication ou écriture conditionnelle).
- Un publisher ne promet pas dans sa javadoc un outbox transactionnel ; il renvoie à ce document.

## Décision à prendre (vague 4)

Faire passer les agrégats critiques (livraison, argent) en publication **après commit** (`TransactionSynchronization` / `doAfterCommit`) supprime les événements fantômes mais change le moment d'envoi pour ces flux. Question posée au mainteneur avec la liste de la vague 4 (voir le registre des décisions).
