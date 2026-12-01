# Roadmap ToulousescapeMJ

Feuille de route issue de l'analyse du code (novembre 2026). Elle est **relue avant chaque modification** pour vérifier qu'aucune tâche plus prioritaire n'attend.

## Règles

- On traite les phases dans l'ordre. Dans une phase, les tâches sont classées de la plus à la moins prioritaire.
- **Webservices** (tâches marquées 🌐) : toute modification est proposée et validée avant d'être faite. On ne la teste jamais contre toulousescape.fr, uniquement contre le faux serveur de la phase 0 (voir CLAUDE.md).
- Une tâche terminée est cochée `[x]`, avec la date et le commit.
- Les sources sont en Cp1252 : conserver cet encodage.

Légende : 🔴 critique · 🟠 important · 🟡 confort · 🌐 touche aux webservices

---

## Phase 0 : pouvoir lancer et tester le logiciel sans toucher la prod (prérequis de tout le reste)

- [ ] **0.1** 🔴 Rendre configurable le dossier racine des données, pour pouvoir lancer le logiciel sur plusieurs salles de test (TP, RT…) avec la même organisation qu'en prod. Plan détaillé : `C:\Users\lucie\.claude\plans\je-souhaite-pouvoir-faire-shiny-swan-of-971b0168-5d2a-4c76-93c8-4a799689a39f.md` (local, hors git).

  Organisation d'une racine :
  ```
  <racine>/config.properties   salle.selected, first_start
  <racine>/<pseudo>.properties
  <racine>/<pseudo>/           énigmes, indices, images, sons, musiques
  <racine>/tools/              icônes et sons système
  ```

  Changements :
  - Créer `util/ResourcePaths` : `ROOT` vaut `-Dtoulousescape.resources=<dossier>`, ou `resources` par défaut (la prod ne change pas). `TOOLS` vaut `ROOT + "tools"`.
  - Remplacer `"resources\\tools\\"` par `ResourcePaths.ROOT` pour les données de salle (`IndiceManager`, `Salle`, `LoadProperties`, `Indice`, `AdminIndicesDialog`, `Player`) et dans `LoadConfig`.
  - Remplacer le chemin des icônes par `ResourcePaths.TOOLS` dans `Images`.
  - Revenir à `play("tools\\DING.mp3")` / `play("tools\\alarm.mp3")`.
  - Écrire les logs dans `ResourcePaths.ROOT`.

  Ces changements **remplacent** les modifications non commitées des sources qui ont tout déplacé vers `resources\tools\`.

  Ajouter une configuration de lancement VS Code par salle de test (cwd = `GMLogiciel/`), et mettre à jour la section « Fichiers de données » de CLAUDE.md.

  Vérification : compilation, puis `git diff` (seuls les chemins changent, Cp1252 et CRLF préservés).

  ⚠️ **Ne pas lancer l'application avant 0.2 et 0.3.** Elle interroge le vrai site toutes les 2 s, clique seule sur Start si `running=1` et ouvre seule le dialogue de paiement. La règle de CLAUDE.md l'interdit tant qu'elle pointe vers la prod.
- [ ] **0.2** 🌐🔴 Rendre l'URL de base du site configurable (par exemple `site.url` dans `config.properties` de la racine, ou `-Dtoulousescape.siteUrl`), avec la prod par défaut. Remplacer les 4 URL codées en dur : `ChronoPanel`, `StopSessionDialog`, `PaymentDialog`, `IndicesPanel`. Les configurations de lancement de test pointent vers le faux serveur.
- [ ] **0.3** 🔴 Créer un faux serveur Java (`com.sun.net.httpserver.HttpServer`) qui répond à `wstescape`, `wsend`, `wsupdate` et `wsmod` et journalise les requêtes reçues.
- [ ] **0.4** 🟠 Afficher `[TEST]` dans le titre de la fenêtre MJ quand l'URL n'est pas celle de la prod.

## Phase 1 : fiabilité des données de session et de paiement

- [ ] **1.1** 🌐🔴 Ne pas perdre les résultats quand l'envoi `wsend` échoue. Afficher une erreur et proposer « Réessayer » ; sauvegarder localement ce qui n'a pas été envoyé ; ne réinitialiser la session qu'en cas de succès. Fichier : [StopSessionDialog.java:224](src/fr/toulousescape/ui/StopSessionDialog.java#L224)
- [ ] **1.2** 🌐🔴 Ne passer `paymentRegistered = true` (et le texte en noir) que si `wsupdate` a réussi ; afficher une erreur sinon. Fichier : [PaymentDialog.java:336](src/fr/toulousescape/ui/PaymentDialog.java#L336)
- [ ] **1.3** 🔴 Remettre l'id de session à 0 dans `Session.resetSession()`. Sinon, une partie lancée en « Session hors ligne » après une partie synchronisée clôt **la session précédente** sur le site. Fichier : [Session.java:174](src/fr/toulousescape/util/Session.java#L174)
- [ ] **1.4** 🌐🟠 Tester `"nosession"` avant de parser le JSON, et lire l'id via `jsonAll` au lieu d'un `substring`. Fichier : [ChronoPanel.java:666](src/fr/toulousescape/ui/ChronoPanel.java#L666)
- [ ] **1.5** 🌐🟠 Ajouter des timeouts de connexion et de lecture à tous les appels HTTP. Une erreur HTTP ne doit plus arrêter le timer de polling en silence (attraper la `RuntimeException` dans le `TimerTask`).
- [ ] **1.6** 🌐🟡 Corriger `sessionMap.get("id") != "0"` (utiliser `equals`). Fichier : [PaymentDialog.java:216](src/fr/toulousescape/ui/PaymentDialog.java#L216)

## Phase 2 : chrono, administration et saisies (sans réseau)

- [ ] **2.1** 🟠 Chrono : tester `currentTime <= 0` et le limiter à 0, pour qu'une pénalité près de la fin ne fasse pas tourner le chrono dans le négatif sans musique de fin. Faire déclencher les musiques d'éléments même si une seconde est sautée. Ne plus compter les ajustements dans `timeSpent`. Fichiers : [Chrono.java:41](src/fr/toulousescape/util/Chrono.java#L41), [ChronoPanel.java:592](src/fr/toulousescape/ui/ChronoPanel.java#L592)
- [ ] **2.2** 🟠 `IndiceManager.updateIndices` :
  - écrire la clé `.music` (aujourd'hui elle est perdue à chaque sauvegarde depuis l'admin) ;
  - mettre à jour `indices.nb` ;
  - ne plus écrire `"null"` ;
  - écrire dans un fichier temporaire puis le renommer, au lieu de supprimer puis recréer.

  Même vérification pour `updateEnigmes` et `enigmes.nb`. Fichier : [IndiceManager.java:296](src/fr/toulousescape/util/IndiceManager.java#L296)
- [ ] **2.3** 🟠 Valider les saisies numériques pour éviter les plantages :
  - durée du chrono, pénalité ;
  - montants du paiement (vides ou avec une virgule) ;
  - `ancv` vide ;
  - plus de 8 joueurs dans `PaymentDialog`.
- [ ] **2.4** 🟡 Fermer une `RoomView` ne doit pas quitter le logiciel (`DO_NOTHING_ON_CLOSE` ou `DISPOSE_ON_CLOSE`). Fichier : [RoomView.java](src/fr/toulousescape/ui/RoomView.java)
- [ ] **2.5** 🟡 « Musique suivante » sans musique d'ambiance configurée : éviter la NPE.
- [ ] **2.6** 🟡 Vérifier l'encodage des `.properties` de données (`FileReader`/`FileWriter` utilisent le charset par défaut, UTF-8 depuis Java 18) et fixer un charset explicite.

## Phase 3 : threading et audio

- [ ] **3.1** 🟠 Réécrire `Player` :
  - drapeau d'arrêt vérifié dans la boucle de lecture ;
  - `line.close()` après la lecture ;
  - liste de lignes thread-safe ;
  - supprimer la récursion infinie de `getMasterGainControl` et la fausse méthode `pause()`.

  Fichier : [Player.java](src/fr/toulousescape/util/Player.java)
- [ ] **3.2** 🟠 Mettre à jour l'interface uniquement dans le thread Swing : passer le chrono sur `javax.swing.Timer` ou utiliser `SwingUtilities.invokeLater` dans les listeners.
- [ ] **3.3** 🌐🟠 Sortir les appels HTTP du thread Swing (`SwingWorker`) pour que l'interface ne gèle plus si le site est lent.

## Phase 4 : refactoring

- [ ] **4.1** 🌐🟡 Créer une classe `WebsiteClient` qui centralise les 4 appels (URL, POST, lecture JSON, erreurs) et supprimer les 3 copies de `generatePostData`.
- [ ] **4.2** 🟡 Garder un seul `formatTime` (dans `Chrono`) et supprimer les copies de `StopSessionDialog` et `RoomPanel`.
- [ ] **4.3** 🟡 Supprimer le code mort :
  - `IndicesDialog` (jamais instancié), avec `writeIndiceInFile` et `removeIndice` ;
  - `ToulousescapeLogger` vide, `GameMaster`, `initChangeTimePanel` ;
  - les gros blocs commentés et les imports `jdom2`.
- [ ] **4.4** 🟡 Supprimer les JAR inutilisés de `libs/` et de `.classpath` (httpclient*, httpcore, httpmime, fluent-hc, vlcj*, jna*, json-lib, jdom*, commons-*, slf4j). Ne garder que `org.json`, `mp3spi`, `jl` et `tritonus-utils`.
- [ ] **4.5** 🟡 Logs :
  - créer un logger commun à toutes les classes (aujourd'hui, `"MyLog"` est passé à la main à quelques classes seulement ; `ToulousescapeLogger` est un squelette vide) ;
  - remplacer les `System.out` et `printStackTrace` par ce logger ;
  - ne plus écrire le téléphone des clients en clair (RGPD) ;
  - mettre en place une rotation ou une purge des fichiers de log.
- [ ] **4.6** 🟡 Supplément par joueur : ne plus coder 30 € en dur, tenir compte de `price_category`.
- [ ] **4.7** 🟡 Sortir la logique métier des classes Swing. `ChronoPanel` (826 lignes) mélange l'interface, la gestion des musiques (préambule, ambiance, début, éléments, fin), la récupération de session et le paiement. Extraire :
  - la gestion des musiques dans une classe dédiée (par exemple `MusicController`) ;
  - l'état de la session réservée (`sessionMap`, `paymentRegistered`…) dans `Session` ou une classe dédiée.

  À faire après 4.1 (`WebsiteClient`).
- [ ] **4.8** 🟡 Finir la centralisation des chemins commencée en 0.1. Il reste les concaténations `pseudo + "\\" + fichier` dispersées dans les classes : les déplacer dans `ResourcePaths` (par exemple `salleDir(pseudo)` ou `salleFile(pseudo, nom)`) en utilisant `java.nio.file.Path`, pour supprimer les `\\` Windows.

## Phase 5 : industrialisation

- [ ] **5.1** 🟡 Build reproductible (Maven ou Gradle, ou au minimum un script) qui produit le JAR exécutable.
- [ ] **5.2** 🟡 Tests unitaires pour `Chrono`, `IndiceManager` et `Session`, et tests des appels web contre le faux serveur.
- [ ] **5.3** 🟡 Migrer les sources en UTF-8.
- [ ] **5.4** 🟡 Aligner la version de Java (l'Eclipse est configuré en 17, le CLAUDE.md parle de 21).
- [ ] **5.5** 🌐🟡 Activer `wsmod` en prod (aujourd'hui sur `localhost`), une fois l'URL configurable (0.2).
- [ ] **5.6** 🟡 Vérifier avec le développeur du site que les webservices exigent une authentification (actuellement `wstescape` renvoie le nom et le téléphone du client sans jeton).

---

## Journal

| Date | Tâche | Commit | Note |
|---|---|---|---|
| | | | |
