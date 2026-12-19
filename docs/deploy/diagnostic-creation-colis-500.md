# Erreur 500 à la création d'un colis : « executeMany; bad SQL grammar [INSERT INTO "tnt_parcels" …] »

Branche `fix/parcel-insert-schema-repair-and-db-diagnostics` (2026-12-19). Constat fait sans accès à la base ni aux
journaux du Core de dev : tout ce qui suit est établi par reproduction locale (PostgreSQL/PostGIS réel, même pile R2DBC
que l'application), sauf mention contraire.

## 1. Ce que le message veut dire

Spring traduit en `BadSqlGrammarException` ce que le pilote R2DBC classe « grammaire » : le texte ne garde que
`executeMany; bad SQL grammar [<la requête>]`, la cause PostgreSQL est perdue. Mesuré en local sur ce même INSERT :

| Cause | SQLSTATE | Exception Spring | Texte |
|---|---|---|---|
| colonne absente de `tnt_parcels` | 42703 | `BadSqlGrammarException` | `executeMany; bad SQL grammar [INSERT …]` |
| valeur trop longue pour sa colonne (`photo_url` VARCHAR(1000), `designation` VARCHAR(255)) | **22001** | `BadSqlGrammarException` | **identique** |
| droit d'écriture manquant | 42501 | `PermissionDeniedDataAccessException` | `executeMany; SQL [INSERT …]` (pas « bad SQL grammar ») |

Donc : le texte observé exclut un problème de droits ; il ne départage pas « colonne absente » et « valeur trop longue ».

## 2. Cause la plus probable (démontrée pour le mécanisme, pas encore confirmée sur la base de dev)

L'INSERT observé contient `photo_url` parmi ses 19 colonnes : Spring omet les colonnes nulles, donc une photo a été
envoyée. Le frontend Go (`lib/send/photo.ts`) la renvoie en **data URL JPEG** (1024 px, qualité 0,8, soit des dizaines
de Ko) dans `packet.photoPacket`, que le Core range telle quelle dans `tnt_parcels.photo_url`, déclarée `VARCHAR(1000)`.
PostgreSQL répond 22001, le pilote le rapporte en « bad SQL grammar ». La signature (canvas PNG) est envoyée de la même
façon dans `signatureUrl` et se heurte ensuite à `delivery_needs.signature_url VARCHAR(255)`. Le colis est inséré avant le
besoin : c'est donc lui qui échoue en premier.

L'hypothèse « base de dev sans toutes les colonnes » produit le même message. Elle est aussi couverte (section 3).

## 3. Correctifs de cette branche

- `rep-l1-002-parcel-photo-text` : `tnt_parcels.photo_url` en TEXT (sans perte).
- `rep-l1-003-need-signature-text` (module Go) : `delivery_needs.signature_url` en TEXT (sans perte, ignoré si la table n'existe pas).
- `rep-l1-001-parcel-columns` : `ADD COLUMN IF NOT EXISTS` de toutes les colonnes de `ParcelEntity` ajoutées après le
  premier changeset et des deux index. Nouveau changeset, donc exécuté une fois sur toute base, même si son
  `DATABASECHANGELOG` affirme que `evt-l2-001` / `gdd-l1-101` sont passés.
- Une désignation de plus de 255 caractères répond 422 avec un message clair au lieu d'un 500.
- Toute erreur de base est journalisée (`[Database] … SQLSTATE … : <message PostgreSQL>`) et la réponse 500 porte le
  SQLSTATE (` [SQLSTATE 22001]`). Avec `TNT_DIAGNOSTICS_EXPOSE_DATABASE_CAUSE=true`, elle porte aussi le message PostgreSQL.

Aucun changeset déjà appliqué n'est modifié.

## 4. Vérifier sur le Core de dev sans accès à la base

1. Déployer la branche. Le démarrage exécute les trois changesets (Liquibase journalise leur exécution).
2. Pour lire la cause exacte si l'erreur persiste : poser `TNT_DIAGNOSTICS_EXPOSE_DATABASE_CAUSE=true` sur le Core de dev,
   refaire « Envoyer un colis », lire la réponse 500 : `[SQLSTATE xxxxx] — <message PostgreSQL>`. Le remettre à `false` ensuite.
   - `42703` + `column "x" of relation "tnt_parcels" does not exist` : colonne absente (couverte par `rep-l1-001`).
   - `22001` + `value too long for type character varying(n)` : colonne trop courte, nommée par le message.
   - `42P01` : table absente ou autre schéma.
3. Test de bascule sans photo : créer un besoin Go sans photo ni signature. S'il passe avant le déploiement, la cause
   est bien la taille ; s'il échoue aussi, c'est le schéma.

## 5. Requêtes à faire exécuter sur la base de dev, par qui y a accès (lecture seule)

```sql
-- colonnes réelles de tnt_parcels, avec leurs types et tailles
SELECT column_name, data_type, character_maximum_length, is_nullable
  FROM information_schema.columns WHERE table_name = 'tnt_parcels' ORDER BY ordinal_position;

-- changesets annoncés comme exécutés
SELECT id, author, exectype, dateexecuted FROM databasechangelog
 WHERE id LIKE 'evt-l2%' OR id LIKE 'gdd-l1%' OR id LIKE 'rep-l1%' ORDER BY orderexecuted;

-- un seul schéma pour la table ? même schéma que Liquibase et que le search_path de l'application ?
SELECT table_schema, table_name FROM information_schema.tables WHERE table_name IN ('tnt_parcels', 'delivery_needs');
SHOW search_path;

-- verrou Liquibase resté pris
SELECT locked, lockedby FROM databasechangeloglock;

-- colonne de la signature du besoin
SELECT column_name, data_type, character_maximum_length FROM information_schema.columns
 WHERE table_name = 'delivery_needs' AND column_name = 'signature_url';
```

## 6. Ce qui est vérifié et ce qui ne l'est pas

Vérifié (test `ParcelInsertOnMigratedSchemaIntegrationTest`, PostGIS réel, changelog maître complet) : l'INSERT du
parcours Go réussit sur un schéma complet ; une colonne absente reproduit le message mot pour mot (42703) et est réparée
par le nouveau changeset ; une photo en data URL le reproduit aussi (22001) et passe après la correction ; un droit
manquant donne un autre message ; le garde-fou `LiquibaseMasterChangelogIntegrationTest` et les migrations voisines passent.

Non vérifié : l'état réel de la base de dev (aucun accès), et le parcours complet de bout en bout contre le Core de dev
(le jeton du Kernel de dev est refusé par ce Core avec un 401 pour mes essais).
