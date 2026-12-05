# Déploiement de TiiBnTick Core sur le serveur de développement Yowyob

Quatre fichiers à ajouter au dépôt `tiibntick-org/TiiBnTick-core`, branche `main`.
Rien à modifier dans le code ni dans `tnt-bootstrap/`.

| Fichier | Où le placer | Rôle |
|---|---|---|
| `Dockerfile` | racine du dépôt | construit le JAR puis l'image servie |
| `docker-compose.prod.yml` | racine du dépôt | déploiement sur le serveur, infrastructure partagée |
| `.gitlab-ci.yml` | racine du dépôt | pipeline, il ne fait qu'appeler le modèle partagé |
| `exemple.env` | `tnt-bootstrap/.env.dev.example` ou la racine | documentation des variables, sans aucune valeur réelle |

Le `.env` réel ne va jamais dans le dépôt : il vit sur le serveur, dans
`/home/gi/tiibntick-core/.env`, et il est posé par l'équipe infra.

## Pourquoi un second Dockerfile

`tnt-bootstrap/Dockerfile` attend un JAR déjà présent dans `tnt-bootstrap/target/`.
Il fonctionne en local, après un `mvn package`. Le pipeline, lui, ne fait qu'un
`docker build` depuis la racine : personne n'a lancé Maven avant lui. Le nouveau
Dockerfile construit donc le JAR lui-même, puis reprend à l'identique l'image
finale de l'autre, avec les mêmes plafonds JVM. Les deux coexistent, et celui de
`tnt-bootstrap` reste utilisable pour le développement local.

## La chaîne, du commit au serveur

Une poussée sur `main` déclenche `.github/workflows/notify-yowyob.yml`, déjà
présent dans le dépôt. Le miroir `yowyob/tiibntick-core` se recopie, un crochet
GitHub appelle le receveur GitLab, et le pipeline part. Rien d'autre à câbler.

Le passage en production est une opération séparée et manuelle. Ce pipeline ne
touche que le développement.

## À vérifier avant la première poussée

Le service redémarrait en boucle depuis des semaines avant son retrait : 1875
redémarrages, tous arrêtés au même endroit.

```
Caused by: liquibase.exception.MigrationFailedException: Migration failed for
changeset db/changelog/changes/gdd-final.xml::gdd-final-902-closure-gate-and-foreign-keys
Caused by: liquibase.exception.PreconditionFailedException: Preconditions Failed
```

La précondition de ce changeset, dans
`coreBackend/tnt-go-freelancer-point-back-core/.../gdd-final.xml`, échoue sur
l'état de la base. Deux choses à savoir.

L'ancienne base de développement a été supprimée avec le service : la prochaine
migration repartira d'une base vide. Si la précondition butait sur un état
intermédiaire laissé par une migration précédente, elle passera. Mais si elle
est fausse en elle-même, le service redémarrera en boucle dès le premier
déploiement, et il faut la corriger avant de pousser.

Un `onFail="MARK_RAN"` qui ferait taire l'erreur n'est pas une solution : le
schéma resterait incomplet et la panne reviendrait plus loin, sur une requête.

## Ce que les fichiers règlent déjà

Le dimensionnement. La JVM est plafonnée à environ 750 Mo, le conteneur à
1,6 Go, et le processeur à deux cœurs. Ce dernier point compte : le service a
consommé trois cœurs et demi en continu pendant des semaines, en redémarrant en
boucle, et ralentissait toutes les constructions du serveur. Les journaux sont
plafonnés à 100 Mo, pour la même raison.

L'infrastructure. Le compose ne redéploie ni PostgreSQL, ni Redis, ni Kafka, ni
MinIO, ni Elasticsearch : ces briques existent sur le serveur et sont partagées.
Le service s'y raccorde par le réseau Docker `yowyob`, avec les noms donnés dans
`exemple.env`, qui ont été vérifiés.

L'analyse de sentiment est désactivée par défaut. Elle charge un modèle BERT de
400 Mo hors de la JVM, invisible pour `-Xmx` : avec elle activée et une limite de
conteneur trop basse, le noyau tue le processus en code 137 sans qu'aucun
journal Java n'explique quoi que ce soit.

## Ce qui reste à obtenir de l'infra

`TNT_SYSTEM_TENANT_ID` est obligatoire et sans valeur par défaut : l'application
refuse de démarrer sans. Les identifiants de base, les clés MinIO et les paires
Client ID / API Key des cinq plateformes sont à demander également. Le noyau
porte déjà un compte de service `tnt-service`, l'intégration était prévue.

## Deux remarques sur le dépôt

Les tests ne tournent pas dans ce pipeline : l'image est construite avec
`-DskipTests`. Le `.gitlab-ci.yml` fourni contient le job à décommenter, à
n'activer qu'une fois la suite verte, un job rouge bloquant tous les
déploiements.

Les dépendances Maven sont retéléchargées à chaque construction, ce qui ajoute
plusieurs minutes sur 40 modules. La ligne à substituer pour les mettre en cache
est en commentaire dans le Dockerfile ; elle exige BuildKit, à vérifier sur une
construction avant de l'adopter.

---

## Ajouts du dépôt (2026-12-05)

Le texte ci-dessus est celui de Savio, inchangé. Ce qui suit consigne ce qui a été fait dans le dépôt pour s'y
aligner, et ce qui a été vérifié.

### Fichiers posés

| Fichier | Emplacement | Remarque |
|---|---|---|
| `Dockerfile` | racine | tel que fourni ; `tnt-bootstrap/Dockerfile` n'est pas modifié |
| `docker-compose.prod.yml` | racine | tel que fourni ; `docker compose config` valide |
| `.gitlab-ci.yml` | racine | tel que fourni ; YAML valide |
| `.env.dev.example` | `tnt-bootstrap/` | les 135 lignes de Savio sont inchangées, suivies d'un bloc de noms de variables sans valeur |
| `LISEZ-MOI.md` | `docs/deploiement/` | ce document |
| `.dockerignore` | racine | ajout du dépôt : le `COPY . .` du Dockerfile ne doit emporter ni `.git`, ni les `target/` locaux, ni `uploads/` (le plugin `git-commit-id` est configuré avec `failOnNoGitDirectory=false`) |

`.gitignore` : l'exception `!.env.dev.example` a été ajoutée, sans quoi le fichier d'exemple aurait été ignoré par la
règle `.env.*`.

### Erreur de migration Liquibase (gdd-final-902)

Aucun correctif de code : la précondition est un garde-fou (`HALT`) qui compte les lignes de l'ancien modèle sans
équivalent dans le noyau ; elle passe sur une base vide (`LiquibaseMasterChangelogIntegrationTest`, installation
neuve). La base de production étant vidée avant le prochain déploiement, le garde-fou est conservé (décision D-200 :
le retrait envisagé a été annulé). Condition : vider **toute** la base, `databasechangelog` et
`databasechangeloglock` compris, ou la supprimer. Voir `docs/decisions/registre-decisions.md`.

### Vérifié par démarrage réel du JAR

JAR de cette branche, profil `prod`, variables de `.env.dev.example` (hôtes remplacés par l'infrastructure de test),
mêmes plafonds JVM que le Dockerfile (`-Xmx320m`, deux cœurs) :

- démarrage en 72 s sur une base neuve, migrations comprises ; `liveness` et `readiness` répondent 200 ;
- mémoire résidente mesurée : 717 Mo (cible du Dockerfile : environ 800 Mo, limite du conteneur : 1,6 Go).

### Écart trouvé et traité

Sous le profil `prod`, l'application **refuse de démarrer** sans `TNT_KERNEL_API_KEY`
(`TntProdSecretsGuard` : « TNT_KERNEL_API_KEY is empty »). Cette variable ne figurait pas dans l'exemple de Savio :
elle est ajoutée, marquée OBLIGATOIRE, dans le bloc de noms. À obtenir de l'infra avec `TNT_SYSTEM_TENANT_ID`,
`DB_USER`, `DB_PASSWORD`, `KERNEL_DB_NAME`, `MINIO_*` et `QR_HMAC_SECRET`.

### Précisions sur les variables

- Une variable présente mais vide **écrase** le défaut de l'application par une chaîne vide : dans le `.env` du
  serveur, chaque ligne du bloc ajouté doit être renseignée ou supprimée.
- Les paires `TNT_AGENCY_`, `TNT_LINK_`, `TNT_MARKET_` et `TNT_POINT_RELAIS_` `CLIENT_ID`/`API_KEY` de l'exemple de
  Savio ne sont lues par aucun code : les clients des plateformes sont enregistrés en base par
  `/api/v1/admin/platform-clients` (administrateur `TNT_ADMIN`). Seule `TNT_GO_CLIENT_ID`/`TNT_GO_API_KEY` est lue
  (`AuthApplicationService`), et reste facultative. Les lignes ont été conservées comme demandé.
- L'analyse de sentiment est activée par défaut dans `application.yml` (`TNT_SENTIMENT_ENABLED:true`) : la ligne
  `TNT_SENTIMENT_ENABLED=false` de l'exemple est indispensable avec la limite de 1,6 Go.


### Point non vérifié : les topics Kafka

Le profil `prod` coupe la création automatique des topics (`spring.kafka.admin.auto-create: false`) et fixe 6
partitions et un facteur de réplication de 3. Le démarrage de test a eu lieu sur un broker où les topics existaient
déjà : je n'ai donc pas pu vérifier qu'un broker partagé vierge et à un seul nœud les accepte. À confirmer avec
l'infra avant le premier déploiement : les topics `tnt.*` doivent exister, ou le broker doit les créer.
