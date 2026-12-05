# ══════════════════════════════════════════════════════════════════════════════
# TiiBnTick Core — Dockerfile de deploiement, A LA RACINE DU DEPOT
#
# Pourquoi un second Dockerfile, alors que tnt-bootstrap/Dockerfile existe deja ?
# Celui-la attend un JAR deja construit dans tnt-bootstrap/target/ : il marche
# en local, apres un `mvn package`. Le pipeline, lui, ne fait qu'un
# `docker build` : personne n'a lance Maven avant lui, et son contexte est la
# racine du depot. Ce fichier construit donc le JAR lui-meme, puis reprend
# exactement l'image finale de l'autre (meme JVM, memes plafonds).
#
# tnt-bootstrap/Dockerfile reste en place et reste utilisable pour le
# developpement local : les deux ne se genent pas.
#
# L'image de base DOIT etre Debian, pas Alpine : les bibliotheques natives
# de Google OR-Tools (JNI) ont besoin de la glibc, absente d'Alpine (musl).
# ══════════════════════════════════════════════════════════════════════════════

# ── Etape 1 : construction du JAR ───────────────────────────────────────────
FROM maven:3.9-eclipse-temurin-21 AS maven

WORKDIR /src

# Le contexte est la racine : les 40 modules, le pom parent, .mvn et
# lombok.config sont tous necessaires.
COPY . .

# -pl tnt-bootstrap -am : construit le bootstrap et seulement les modules dont
# il depend, dans le bon ordre. Sans -am, Maven ne trouve pas les modules
# freres et echoue sur un artefact absent du depot local.
# -DskipTests : les tests tournent dans leur propre job, pas dans l'image.
#
# Les dependances sont retelechargees a chaque construction, ce qui ajoute
# quelques minutes. Pour les mettre en cache, remplacer la ligne par :
#   RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -pl tnt-bootstrap -am -DskipTests package
# Cette forme exige BuildKit, actif par defaut depuis Docker 23 mais pas sur
# tous les runners : a verifier sur une construction avant de l'adopter.
RUN mvn -B -ntp -pl tnt-bootstrap -am -DskipTests package

# ── Etape 2 : decoupage du JAR en couches ───────────────────────────────────
FROM eclipse-temurin:21-jre AS builder

WORKDIR /application

# Le nom du JAR vient de la version du pom. S'il change (0.0.2...), cette
# ligne casse : le joker evite de la modifier a chaque montee de version.
COPY --from=maven /src/tnt-bootstrap/target/tnt-bootstrap-*.jar application.jar

RUN java -Djarmode=layertools -jar application.jar extract

# ── Etape 3 : image servie ──────────────────────────────────────────────────
FROM eclipse-temurin:21-jre

LABEL org.opencontainers.image.title="TiiBnTick Core"
LABEL org.opencontainers.image.description="TiiBnTick Core Bootstrap — Modular Monolith Spring Boot Application"
LABEL org.opencontainers.image.source="https://github.com/tiibntick-org/TiiBnTick-core"

RUN groupadd --system tiibntick && \
    useradd --system --gid tiibntick --home /app --shell /bin/false tiibntick

WORKDIR /app

COPY --from=builder /application/dependencies/ ./
COPY --from=builder /application/spring-boot-loader/ ./
COPY --from=builder /application/snapshot-dependencies/ ./
COPY --from=builder /application/application/ ./

RUN chown -R tiibntick:tiibntick /app

USER tiibntick

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=10s --start-period=120s --retries=3 \
    CMD wget --no-verbose --tries=1 --spider \
        http://localhost:8080/actuator/health/liveness || exit 1

# ── Dimensionnement de la JVM ───────────────────────────────────────────────
# Plafonds absolus, pas de MaxRAMPercentage : sans limite memoire reellement
# appliquee par l'orchestrateur, UseContainerSupport retombe sur la RAM
# physique de la machine, et 75 % de 47 Go font un tas de plusieurs giga.
# Le compose fourni pose une vraie limite (mem_limit), mais -Xmx reste la
# seule garantie independante de ce que l'orchestrateur applique ou non.
#
# Budget : environ 750 Mo pour tas + metaspace + direct + code cache, pour un
# RSS vise autour de 800 Mo une fois les bibliotheques natives (OR-Tools JNI,
# Netty epoll) et les piles de threads ajoutees. A reajuster sur des mesures
# reelles, pas au jugement.
#
# ActiveProcessorCount=2 plafonne tout ce qui se dimensionne sur le nombre de
# coeurs : boucles Netty, Schedulers.parallel de Reactor, threads du GC G1,
# ForkJoinPool.commonPool. Sans lui, une JVM au repos sur une machine a
# beaucoup de coeurs lance un thread par coeur dans plusieurs pools a la fois.
#
# G1 plutot que ZGC : ZGC vise les gros tas et les pauses sous la
# milliseconde, au prix de threads de marquage qui tournent en continu. Pour
# un petit tas qui tolere des pauses ordinaires, G1 coute beaucoup moins cher
# au repos, en memoire comme en processeur.
#
# JAVA_OPTS est une variable d'environnement : le compose peut la remplacer
# sans reconstruire l'image, par exemple pour tester un -Xmx plus grand.
ENV JAVA_OPTS="-XX:+UseContainerSupport \
               -XX:ActiveProcessorCount=2 \
               -Xms128m -Xmx320m \
               -XX:MaxMetaspaceSize=192m \
               -XX:MaxDirectMemorySize=96m \
               -XX:ReservedCodeCacheSize=48m \
               -Xss256k \
               -XX:+UseG1GC \
               -XX:MaxGCPauseMillis=200 \
               -XX:+HeapDumpOnOutOfMemoryError \
               -XX:HeapDumpPath=/tmp/tnt-core-oom.hprof \
               -XX:+ExitOnOutOfMemoryError \
               -Dreactor.netty.ioWorkerCount=4 \
               -Dreactor.netty.pool.maxConnections=50 \
               -Dreactor.schedulers.defaultPoolSize=2 \
               -Dreactor.schedulers.defaultBoundedElasticSize=20 \
               -Djava.security.egd=file:/dev/./urandom \
               -Dfile.encoding=UTF-8"

# `exec` est indispensable : sans lui le shell reste PID 1 et Docker lui
# adresse le SIGTERM, que sh ne transmet pas. La JVM mourait donc toujours au
# SIGKILL du delai de grace, sans arret gracieux — origine des prises
# PROCESSING de l'outbox abandonnees a chaque redeploiement.
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS org.springframework.boot.loader.launch.JarLauncher"]
