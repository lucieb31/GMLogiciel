# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Projet

Logiciel de Maître du Jeu (MJ) pour les salles d'escape game Toulousescape : une application Swing (Java 21) qui gère le chrono, envoie des indices sur les écrans de la salle, joue la musique et les sons, et enregistre la fin de session et le paiement auprès du site toulousescape.fr. L'interface et le code sont en français (Salle, Enigme, Indice…).

## Build et exécution

Il n'y a ni Maven, ni Gradle, ni configuration Eclipse. Le projet s'ouvre dans VS Code (dossier `ToulousescapeMJ/`) avec l'extension Java, qui le traite en « dossier non géré ». [.vscode/settings.json](.vscode/settings.json) déclare les sources (`src`), la sortie (`bin`), les dépendances (tous les JAR de [libs/](libs/), via `libs/**/*.jar`) et l'encodage UTF-8 des fichiers Java. VS Code compile avec le JDK par défaut du poste. Après une modification de ces réglages, lancer « Java: Clean Java Language Server Workspace ». Il n'y a pas de tests.

Les sources sont en **UTF-8 avec des fins de ligne CRLF**. Conserver les deux quand on modifie un fichier.

```bash
# Compiler (depuis ToulousescapeMJ/)
javac -encoding UTF-8 -cp "libs/*" -d bin $(find src -name "*.java")

# Lancer : le répertoire de travail DOIT être GMLogiciel/ (le parent), comme pour les JAR de prod,
# car les chemins relatifs pointent vers GMLogiciel/resources/ (racine par défaut, voir plus bas)
cd .. && java -cp "ToulousescapeMJ/bin;ToulousescapeMJ/libs/*" fr.toulousescape.Main
```

### Construire le JAR de livraison

La livraison est un JAR exécutable unique, dépendances incluses (exemple : `../toulousescape_v31.1.jar`). Il se construit avec [build-jar.bat](build-jar.bat), depuis une invite de commandes ou le terminal de VS Code ouvert dans `ToulousescapeMJ/` :

```bat
build-jar.bat 32
```

Cette commande crée `GMLogiciel/toulousescape_v32.jar`. Avant de construire, mettre à jour [util/Version.java](src/fr/toulousescape/util/Version.java) : `NUMERO` (le même numéro que celui passé au script) et `LIVRAISON` (date de livraison, `aaaamm`). La version est écrite dans le log au démarrage. Le script :
- compile `src/` avec `javac --release 17`, car les postes de prod ont Java 17 ou plus ;
- extrait dans le JAR tous les JAR de `libs/`, sauf les `-sources`, `-javadoc` et `-junit`. Cela garde les fichiers `META-INF/services` de mp3spi, sans lesquels les MP3 ne se lisent pas ;
- travaille dans `build/` (ignoré par git), qu'il supprime à la fin.

Ne pas utiliser « Java: Export Jar » de VS Code. Sans configuration Eclipse, il compile avec le JDK de VS Code (23 sur le poste de développement), et le JAR ne démarrerait pas sur un poste en Java 17.

Avant de livrer, tester le JAR en « Session hors ligne » uniquement (voir « Appels au site web »).

## Fichiers de données (hors git)

Toutes les données sont sous une **racine** donnée par `util/ResourcePaths`. `ResourcePaths.ROOT` vaut la propriété système `-Dtoulousescape.resources=<dossier>`, ou `resources` par défaut, résolu depuis le répertoire de lancement. En prod, il n'y a pas de propriété : la racine est donc `resources/` à côté du JAR. Sous la racine, les chemins sont construits avec des `\\` Windows.

Tous les `.properties` sont lus et écrits en UTF-8 par `util/PropertiesFiles` : ne pas utiliser `FileReader` ou `FileWriter` directement. Un ancien fichier en Cp1252 est converti en UTF-8 à sa première lecture, et l'original est gardé sous `<fichier>.cp1252.bak`.

- `<racine>/config.properties` : `first_start` et `salle.selected` (pseudo de la salle active), lus par `LoadConfig`, et les réglages facultatifs des logs, lus par `LogSetup` (voir plus bas).
- `<racine>/<pseudo>.properties` : la configuration de la salle (clés définies dans `util/SallesProperties` : écrans, musiques, couleurs, sortie audio, nombre d'indices et d'énigmes).
- `<racine>/<pseudo>/enigmes.properties` et `indices.properties` : énigmes et indices (clés indexées `<i>.desc`, `<i>.link`, …), plus les images et les MP3 des indices et des musiques.
- `<racine>/tools/*.png`, `DING.mp3`, `alarm.mp3` : les icônes de l'interface (`util/Images`, via `ResourcePaths.TOOLS`) et les sons système.

`Player.play(x)` lit `ResourcePaths.ROOT + x`. Les musiques de salle sont donc passées sous la forme `<pseudo>\fichier.mp3`, et les sons système sous la forme `tools\DING.mp3`.

Ce sont des données propres à chaque poste ou salle, à ne pas versionner. Au premier lancement, il faut un `config.properties` contenant `first_start=true`, ce qui ouvre `ManageSalleDialog` pour créer la salle. La doc d'installation des postes de prod est [docs/installation-prod.md](docs/installation-prod.md).

**Salles de test** : tout dossier sous `GMLogiciel/resources/` qui a la même organisation est une racine de test, par exemple `resources/RT_test/` pour la salle RT. Les configurations VS Code « Main - TP » (racine par défaut, `resources/`) et « Main - RT_test » (`-Dtoulousescape.resources=resources/RT_test`) les lancent depuis `GMLogiciel/`. Pour ajouter une salle de test, créer `resources/<NomTest>/`, puis dupliquer une configuration dans les deux `launch.json` (`ToulousescapeMJ/.vscode/` et `GMLogiciel/.vscode/`).

**Logs** (`java.util.logging`, configuré une seule fois par `util/LogSetup.init()`, en première ligne de `Main`) :
- dans `<racine>/logs/`, en UTF-8, 10 Mo au plus par fichier et 5 fichiers au plus : `LogicielGM_<aaaa-mm-jj_hh-mm-ss>_lancement_<n>.log` (démarrage et tout ce qui se passe entre deux sessions), et un fichier par session, `..._session-<id>_<n>.log` ou `..._session-horsligne_<n>.log`. Le fichier de session s'ouvre quand `wstescape` renvoie un nouvel id ou au clic sur « Session hors ligne », et se ferme après la fenêtre de fin de session (Stop). Il commence par un rappel de l'environnement (`LogSetup.setSessionHeader`). Les lignes d'une session ne vont que dans son fichier ;
- réglages facultatifs dans `<racine>/config.properties` : `log.level` (`INFO` par défaut, `FINE` pour le détail) et `log.retention.days` (14 par défaut). Au lancement, les logs plus anciens sont supprimés, et les anciens logs de la racine sont déplacés dans `logs/` ;
- les exceptions non attrapées (thread Swing, timers, threads) sont journalisées ;
- menu Configuration > « Ouvrir le dossier des logs ».
- pour analyser des logs : ouvrir [outils/analyse-logs.html](outils/analyse-logs.html) dans un navigateur et y glisser les fichiers. La page liste les erreurs regroupées, les bizarreries (envoi au site en échec, partie sans Stop, sortie audio absente, sons non joués, lignes audio accumulées, musique qui continue après l'arrêt…), les parties, les sessions et la chronologie. Tout reste dans le navigateur. Quand on ajoute un message de log, vérifier que les motifs de la page (`findAnomalies`) le reconnaissent encore.

Chaque classe déclare `private static final Logger LOG = Logger.getLogger(MaClasse.class.getName());`. Ne pas utiliser `System.out` ni `printStackTrace`, mais `LOG.log(Level.SEVERE, "contexte", e)`. **RGPD** : ne jamais journaliser le nom, le commentaire ni la réponse brute du site ; le téléphone est masqué (`ChronoPanel.maskPhone`). Le polling `wstescape` n'écrit une ligne en INFO que si la réponse change.

## Architecture

Il n'y a pas d'injection de dépendances : [Main.java](src/fr/toulousescape/Main.java) construit tout le graphe d'objets et branche les listeners à la main. C'est le premier fichier à lire.

- **`Salle`** : la salle active, son objet `Properties` et son fichier, plus deux `Player` (musique et indices). Les modifications de configuration sont réécrites dans le fichier `.properties` de la salle.
- **`Chrono`** : le compte à rebours. Il notifie des `TimerListener` (dont `IndicesPanel`, par exemple pour les indices déclenchés au temps).
- **`IndiceManager`** : charge les énigmes et leurs indices depuis les fichiers properties de la salle.
- **Flux des listeners** : `EnigmesPanel` → (`EnigmeListener.showIndices`) → `IndicesPanel` → (`IndiceListener.showIndice`) → `RoomPanel`. Il y a deux `RoomPanel` partagés entre le chrono et la salle. Chacun est affiché en plein écran sur un moniteur de la salle par une `RoomView` (1 ou 2 écrans selon `ecran.nb`).
- **`MainView`** : la fenêtre du MJ, qui contient `ChronoPanel`, les panneaux énigmes et indices, et la musique.
- **`Session`** : l'état de la partie en cours (id, date, temps, indices utilisés), remis à zéro en fin de partie.
- **`Player`** : la lecture MP3 via javax.sound et mp3spi, sur un `Mixer` choisi (la sortie audio est choisie dans `AudioOutputUI` et enregistrée sous `musique.output`).

### Appels au site web

Ce sont des appels `HttpURLConnection` directs, codés dans les classes de l'interface, avec des réponses en JSON (org.json) :
- `ChronoPanel` : GET `https://www.toulousescape.fr/process/wstescape?room=<pseudo>` récupère la session réservée. L'appel part sur clic du bouton de recherche de session, puis **automatiquement toutes les 2 s** (`scheduleAutoStartTimer`). Si la réponse indique `running=1`, l'application **clique elle-même sur Start**.
- `StopSessionDialog` : POST `.../process/wsend?room=<pseudo>` en fin de partie. Il **écrit** les résultats, les indices et le commentaire sur la vraie session.
- `PaymentDialog` : POST `.../process/wsupdate` pour le paiement. Il **écrit** les montants et le nombre de joueurs. Le dialogue s'ouvre tout seul quand un paiement est attendu.
- `IndicesPanel` : POST `wsmod` (indices de type « fonction »), qui **pointe actuellement vers `http://localhost/toulousescape/...`** (l'URL de production est commentée). Cet appel ne fonctionne donc pas dans les JAR de prod.

Les URL de prod sont **codées en dur**. Il n'existe aucun interrupteur prod/test : lancer l'application revient à utiliser le vrai site.

**Règle absolue : ne jamais tester les webservices de production.** Interdiction d'appeler toulousescape.fr (curl, scripts…) et interdiction de lancer l'application tant qu'elle pointe vers la prod. Les tests se font uniquement contre un serveur local ou un faux serveur, après avoir vérifié dans le code l'URL réellement utilisée. Toute modification du code des webservices doit être proposée et validée avant d'être faite. En cas de doute, demander.

Exception : on peut lancer l'application pour tester **uniquement en « Session hors ligne »** (menu Configuration), **dès le lancement du logiciel**, sans partie synchronisée avant, et sans jamais cliquer sur le bouton de recherche de session. Dans ce mode, aucun appel ne part vers le site : l'id de session reste à 0, donc pas de `wsend`, et « Modifier » est désactivé, donc pas de `wsupdate`. Si le bouton de recherche a été cliqué, même par erreur, fermer le logiciel sans clore la session. Le polling, le démarrage automatique et le `wsend` seraient sinon actifs sur la vraie session. Tant que la tâche 1.3 de la roadmap n'est pas faite, `resetSession()` ne remet pas l'id à 0 : une partie hors ligne lancée après une partie synchronisée, sans relancer le logiciel, clôturerait la session précédente sur le site.

Les bugs connus des webservices et le plan pour les tester (URL configurable, faux serveur, `[TEST]` dans le titre) sont dans la roadmap, phases 0 et 1.

## Roadmap : à relire avant toute modification

[roadmap.md](roadmap.md) liste les améliorations à faire, par phase et par priorité, ainsi que les bugs connus.

- **Toujours présenter un plan avant de coder**, et attendre qu'il soit validé explicitement. C'est valable pour chaque tâche de la roadmap comme pour toute autre modification du code. Le plan indique les fichiers touchés, les changements et la vérification prévue. Une fois la tâche finie, ne pas enchaîner sur la suivante sans un nouveau plan validé.
- **Mémoire de Claude** : elle est propre au poste. Quand Claude ajoute ou modifie une mémoire, il demande s'il faut aussi l'écrire dans CLAUDE.md ou dans un autre `.md` versionné, pour la retrouver sur les autres postes de développement.
- **Avant chaque modification demandée**, relire `roadmap.md`. S'il reste des tâches plus prioritaires non cochées (une phase antérieure, ou une tâche 🔴 plus haut dans la même phase), le signaler avant de commencer, et laisser décider.
- **Après chaque implémentation**, cocher la tâche (`[x]`) et ajouter une ligne au tableau « Journal » (date, tâche, commit, note).
- Les tâches marquées 🌐 touchent aux webservices : la règle absolue de la section précédente s'applique (proposer et faire valider avant de modifier, tester seulement contre le faux serveur de la phase 0).

## Rédaction

Écrire de façon neutre, sans supposer le genre de la personne : ni dans les réponses, ni dans la documentation, ni dans la roadmap ou le Journal. Un prénom n'indique pas le genre. Préférer des tournures qui ne désignent pas la personne (« faire valider », « demander avant de… »).

## Git

La branche principale est `master`. Les messages de commit sont courts et préfixés si besoin (`[FIX] ...`), en français ou en anglais.

**N'ajouter au commit que les fichiers modifiés pour la tâche, en les nommant un par un** (`git add chemin/fichier1 chemin/fichier2`). Jamais `git add` sur un dossier, ni `git add .`, `-A` ou `*`. Le dépôt contient beaucoup de fichiers non suivis qui ne doivent pas partir : logs, zips, fichiers de travail. Avant `git commit`, relire la liste avec `git diff --cached --name-only`.

Les formes évidentes (`git add .`, `-A`, `--all`, `-u`, `git commit -a`) sont aussi bloquées par des règles `deny` dans [.claude/settings.json](.claude/settings.json), pour Bash et PowerShell. Ces règles ne détectent pas un `git add` sur un dossier : la consigne ci-dessus reste donc nécessaire.
