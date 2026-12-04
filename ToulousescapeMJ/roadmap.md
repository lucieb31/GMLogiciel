# Roadmap ToulousescapeMJ

Feuille de route issue de l'analyse du code (novembre 2026). Elle est **relue avant chaque modification** pour vérifier qu'aucune tâche plus prioritaire n'attend.

## Règles

- On traite les phases dans l'ordre. Dans une phase, les tâches sont classées de la plus à la moins prioritaire.
- **Webservices** (tâches marquées 🌐) : toute modification est proposée et validée avant d'être faite. On ne la teste jamais contre toulousescape.fr, uniquement contre le faux serveur de la phase 0 (voir CLAUDE.md).
- Une tâche terminée est cochée `[x]`, avec la date et le commit.
- Les sources sont en UTF-8 avec des fins de ligne CRLF depuis la tâche 0.2. Les `.properties` passent par `util/PropertiesFiles`.

Légende : 🔴 critique · 🟠 important · 🟡 confort · 🌐 touche aux webservices

---

## Phase 0 : pouvoir lancer et tester le logiciel sans toucher la prod (prérequis de tout le reste)

⚠️ **Avant 0.4 et 0.5, ne lancer l'application qu'en « Session hors ligne »** (exception de CLAUDE.md), sans jamais cliquer sur le bouton de recherche de session. Sinon, elle interroge le vrai site toutes les 2 s, clique seule sur Start si `running=1` et ouvre seule le dialogue de paiement.

- [x] **0.1** 🔴 (2026-12-02) Rendre configurable le dossier racine des données, pour pouvoir lancer le logiciel sur plusieurs salles de test (TP, RT…) avec la même organisation qu'en prod. Plan détaillé : `C:\Users\lucie\.claude\plans\je-souhaite-pouvoir-faire-shiny-swan-of-971b0168-5d2a-4c76-93c8-4a799689a39f.md` (local, hors git).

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

- [x] **0.2** 🔴 (2026-12-02, parties A et B ; la C reste avec 0.4) Tout passer en UTF-8 : fichiers de données et sources. **À faire juste après 0.1.** Accents vérifiés dans l'interface le 2026-12-04 (fenêtre MJ et écran de la salle, TP et RT).

  **Bug actif en prod.** Les postes tournent en Java 18 ou plus, où `FileReader` et `FileWriter` utilisent UTF-8 par défaut. Or les fichiers de données ont des encodages mélangés. Constaté dans `GMLogiciel/resources/` le 2026-12-01 :
  - `TP/indices.properties`, `TP.properties` et `RT_test/RT/indices.properties` sont en Cp1252 ;
  - `TP/enigmes.properties` est en UTF-8.

  Les accents des fichiers Cp1252 sont donc lus en `�`, jusque sur les écrans des joueurs pour les indices. Et chaque sauvegarde depuis l'admin réécrit le fichier dans l'encodage par défaut.

  **A. Fichiers de données** 🔴
  - Lire et écrire tous les `.properties` avec un charset explicite, UTF-8 (`IndiceManager`, `Salle`, `LoadConfig`, `LoadProperties`, `Session`…).
  - Au démarrage, convertir les fichiers existants :
    - un fichier qui n'est pas de l'UTF-8 valide est lu comme du Cp1252, puis réécrit en UTF-8 ;
    - une copie de l'original est gardée (`.cp1252.bak`) ;
    - la conversion est journalisée.

    Un fichier déjà en UTF-8 n'est pas touché. Les postes de prod se convertissent donc d'eux-mêmes.
  - Vérification sur une **copie** des données TP et RT : après conversion, tous les fichiers sont en UTF-8 (`file`), et les accents des énigmes et des indices s'affichent correctement dans la fenêtre MJ et sur l'écran de la salle (« Session hors ligne »).

  **B. Sources** 🟠 (remplace l'ancienne 6.3)
  - Convertir les fichiers `.java` de Cp1252 en UTF-8, en gardant les fins de ligne CRLF.
  - Dans `.vscode/settings.json`, passer `"[java]": { "files.encoding" }` de `windows1252` à `utf8`, et dans `build-jar.bat`, passer `-encoding Cp1252` à `-encoding UTF-8`.
  - Mettre à jour CLAUDE.md : commande `javac -encoding UTF-8` et suppression de l'avertissement sur le Cp1252.
  - Vérification : la compilation passe en UTF-8 ; dans `git diff --ignore-all-space`, seuls les caractères accentués changent ; les textes accentués de l'interface s'affichent correctement.
  - À faire **avant 0.3** : la 0.3 modifie presque tous les fichiers (remplacement des `System.out`), et il vaut mieux qu'elle travaille directement en UTF-8.

  **C. HTTP** 🌐🟠 : à faire avec 0.4 (voir cette tâche).

- [x] **0.3** 🔴 (2026-12-04, commits A, B et C ; export zip reporté, voir 6.7) Tour complet vérifié dans l'interface le 2026-12-04 (TP et RT). Des logs exploitables pour débugger, **à faire juste après 0.2**. Aujourd'hui, en cas de problème en salle, on ne sait pas d'où il vient : les erreurs partent dans la console (56 `System.out`, 35 `printStackTrace`), invisible avec le JAR, et seules quelques classes reçoivent le logger `"MyLog"`.

  **Fichiers de log** :
  - les écrire dans un dossier dédié, `ResourcePaths.ROOT + "logs/"` (aujourd'hui, ils sont à la racine de `resources/`, avec des `.lck` qui traînent) ;
  - un fichier par lancement, `LogicielGM_yyyy-MM-dd_HH-mm-ss.log`, en UTF-8, avec une taille maximale par fichier (par exemple 10 Mo, rotation au-delà) ;
  - **au démarrage, supprimer les fichiers de plus de 14 jours** (durée réglable, par exemple `log.retention.days` dans `config.properties`) ;
  - dans le menu Configuration, ajouter « Ouvrir le dossier des logs » (`Desktop.open`), pour les récupérer facilement. L'option « Exporter les logs » est reportée (6.7).

  **Logger commun** :
  - une seule configuration, faite dans `Main` au tout début du lancement. Chaque classe utilise `Logger.getLogger(MaClasse.class.getName())`, sans plus passer le logger de main en main. On remplace ou on supprime `ToulousescapeLogger` ;
  - format de ligne : date et heure à la milliseconde, niveau, thread, classe, message, stack trace complète pour les exceptions ;
  - niveau réglable (`log.level`, INFO par défaut, FINE pour le détail) ;
  - **capturer les exceptions non attrapées** (`Thread.setDefaultUncaughtExceptionHandler`), y compris dans le thread Swing et dans les timers. Aujourd'hui, elles tuent des threads en silence, par exemple le timer de polling ;
  - remplacer tous les `System.out` et `printStackTrace` par le logger.

  **Ce qu'il faut journaliser (« le plus d'infos possible »)** :
  - **démarrage** : version du logiciel (à ajouter : une constante `Version`), version de Java, version de Windows, dossier racine, salle chargée, nombre d'énigmes et d'indices, sortie audio configurée et liste des sorties disponibles, écrans détectés et résolutions ;
  - **actions du MJ** : chaque clic avec son contexte et le temps restant au chrono. Start, Pause, Stop, durée validée, pénalité ou bonus, musique suivante ou rafraîchie, préambule, énigme sélectionnée, indice affiché (id, type, texte, silencieux ou non), « Ne pas compter », fermeture d'indice, Bip, Alarme, interactions, session hors ligne, changements de configuration et d'administration ;
  - **chrono** : démarrage, pause, fin, temps restant à chaque action, passage à 0 ;
  - **audio** : chaque lecture et chaque arrêt (fichier, sortie, durée), chaque erreur avec son exception ; voir A1 ;
  - **appels web** : endpoint, paramètres (sans données personnelles), code HTTP, durée, taille de la réponse, erreurs. Pour le polling, ne journaliser que les changements de réponse, pour ne pas écrire une ligne toutes les 2 s ;
  - **fichiers** : chaque lecture et chaque écriture de `.properties` (chemin, nombre d'entrées), et les erreurs.

  **RGPD** : ne plus écrire le nom ni le téléphone des clients. Journaliser l'id de session, et au besoin le téléphone masqué (`06******78`).

  Mettre à jour la section sur les logs de CLAUDE.md (emplacement, rétention, réglages).

  Vérification : lancer en « Session hors ligne », faire un tour complet (Start, indices, musique, Stop) et relire le log. Créer de faux fichiers de log datés de plus de 14 jours et vérifier qu'ils sont supprimés au lancement suivant.
- [ ] **0.4** 🌐🔴 Rendre l'URL de base du site configurable (par exemple `site.url` dans `config.properties` de la racine, ou `-Dtoulousescape.siteUrl`), avec la prod par défaut. Remplacer les 4 URL codées en dur : `ChronoPanel`, `StopSessionDialog`, `PaymentDialog`, `IndicesPanel`. Les configurations de lancement de test pointent vers le faux serveur.

  Dans la même tâche, l'encodage HTTP (point C de 0.2) :
  - ajouter l'en-tête `Content-Type: application/x-www-form-urlencoded; charset=UTF-8` aux POST ;
  - lire les réponses avec `new InputStreamReader(..., StandardCharsets.UTF_8)` dans `ChronoPanel`, `StopSessionDialog`, `PaymentDialog` et `IndicesPanel`.

  À vérifier contre le faux serveur avec un nom, un commentaire et un déroulé d'indices accentués, dans les deux sens.
- [ ] **0.5** 🔴 Créer un faux serveur Java (`com.sun.net.httpserver.HttpServer`) qui répond à `wstescape`, `wsend`, `wsupdate` et `wsmod` et journalise les requêtes reçues.
- [ ] **0.6** 🟠 Afficher `[TEST]` dans le titre de la fenêtre MJ quand l'URL n'est pas celle de la prod.

## Phase 1 : fiabilité des données de session et de paiement

- [ ] **1.1** 🌐🔴 Ne pas perdre les résultats quand l'envoi `wsend` échoue. Afficher une erreur et proposer « Réessayer » ; sauvegarder localement ce qui n'a pas été envoyé ; ne réinitialiser la session qu'en cas de succès. Fichier : [StopSessionDialog.java:224](src/fr/toulousescape/ui/StopSessionDialog.java#L224)
- [ ] **1.2** 🌐🔴 Ne passer `paymentRegistered = true` (et le texte en noir) que si `wsupdate` a réussi ; afficher une erreur sinon. Fichier : [PaymentDialog.java:336](src/fr/toulousescape/ui/PaymentDialog.java#L336)
- [ ] **1.3** 🔴 Remettre l'id de session à 0 dans `Session.resetSession()`. Sinon, une partie lancée en « Session hors ligne » après une partie synchronisée clôt **la session précédente** sur le site. Fichier : [Session.java:174](src/fr/toulousescape/util/Session.java#L174). Une fois corrigée, retirer la réserve sur 1.3 dans l'exception « Session hors ligne » de CLAUDE.md.
- [ ] **1.4** 🌐🟠 Tester `"nosession"` avant de parser le JSON, et lire l'id via `jsonAll` au lieu d'un `substring`. Fichier : [ChronoPanel.java:666](src/fr/toulousescape/ui/ChronoPanel.java#L666)
- [ ] **1.5** 🌐🟠 Ajouter des timeouts de connexion et de lecture à tous les appels HTTP. Une erreur HTTP ne doit plus arrêter le timer de polling en silence (attraper la `RuntimeException` dans le `TimerTask`).
- [ ] **1.6** 🌐🟡 Corriger `sessionMap.get("id") != "0"` (utiliser `equals`). Fichier : [PaymentDialog.java:216](src/fr/toulousescape/ui/PaymentDialog.java#L216)

## Phase Audio : fiabiliser la musique et les sons (après la phase 1, sauf A1)

Symptômes en salle (postes Windows uniquement) :
- le son d'un indice ne se lance parfois pas ;
- après Pause puis Lecture, la musique ne repart pas ;
- « Musique suivante » ne lance parfois rien.

Le code suffit à expliquer ces symptômes, et une partie matérielle (sorties HDMI/USB qui disparaissent) peut s'y ajouter. Tout se teste en « Session hors ligne ».

**Comportement voulu pour la pause :** la pause du chrono **ne met pas** la musique en pause, la musique continue. Un bouton de pause dédié à la musique pourra être ajouté plus tard (A7).

- [ ] **A1** 🔴 Diagnostic audio, **à faire avec 0.3 ou juste après**, pour collecter des logs en salle pendant le reste du travail.
  - S'appuyer sur le logger de 0.3. Pour chaque lecture, arrêt ou erreur, journaliser le fichier, la sortie audio, le nombre de lignes ouvertes et l'exception complète.
    Déjà fait en 0.3 : lecture (fichier, sortie), fin de lecture (durée), arrêt (nombre de lignes), erreur avec exception, et au démarrage, la sortie configurée et la liste des sorties disponibles.
  - Constaté pendant 0.3 (poste de développement, salle TP) : la sortie configurée, « Haut-parleurs (Realtek High Definition Audio) », n'est pas dans la liste des sorties disponibles. `Player.play` passe alors `null` à `AudioSystem.getMixer`. À détecter et signaler au MJ (lien avec A5).
  - Afficher une alerte visible pour le MJ (« ⚠ son non joué ») avec un bouton Réessayer.
- [ ] **A2** 🔴 Réécrire `Player` ([Player.java](src/fr/toulousescape/util/Player.java)) :
  - un objet par lecture, avec un drapeau d'arrêt vérifié dans la boucle de lecture ;
  - `drain()` puis `close()` de la ligne en fin de lecture, `stop()` puis `close()` à l'arrêt. Aujourd'hui, **aucune ligne n'est jamais fermée** : elles s'accumulent jusqu'au refus du pilote, et les threads arrêtés restent bloqués pour toujours dans `line.write()` ;
  - une liste de lectures sûre entre threads (aujourd'hui, `stop()` peut lever une `ConcurrentModificationException`) ;
  - un arrêt sélectif : arrêter l'ambiance sans couper les sons d'éléments ni les indices ;
  - supprimer la récursion infinie de `getMasterGainControl` et la fausse méthode `pause()`.
  - Confirmé par les logs de 0.3 (2026-12-04, TP) :
    - au clic sur « Rafraîchir », `Player.stop()` comptait 2 lignes ouvertes, dont celle de la musique de lancement, finie depuis 36 s : les lignes terminées ne sont ni fermées ni retirées ;
    - le thread de l'ancienne ambiance s'est terminé 22 s après « Rafraîchir », alors que la nouvelle lecture avait démarré : deux décodages en parallèle, car `interrupt()` n'arrête pas la lecture.
- [ ] **A3** 🟠 Sons courts (DING, alarme) : les décoder une seule fois au démarrage dans un `Clip`, pour une lecture instantanée et fiable. Jouer l'alarme hors du thread Swing : aujourd'hui, elle fige la fenêtre MJ pendant toute sa durée ([IndicesPanel.java:316](src/fr/toulousescape/ui/IndicesPanel.java#L316)). Confirmé par les logs de 0.3 : l'alarme est lue dans le thread `AWT-EventQueue-0`.
- [ ] **A4** 🟠 Gérer la musique d'ambiance comme une playlist ([ChronoPanel.java](src/fr/toulousescape/ui/ChronoPanel.java)) :
  - l'état (`musicNumber`) est tenu dans le thread Swing et non plus dans un thread secondaire ;
  - le morceau suivant s'enchaîne tout seul à la fin du précédent ;
  - « Musique suivante » est désactivé pendant la transition et protégé contre le double-clic, et ne provoque plus de NPE quand aucune musique d'ambiance n'est configurée (ancienne 2.5) ;
  - à la reprise après une pause, ne pas relancer la musique si elle joue encore ; si elle s'est arrêtée, reprendre la playlist.
- [ ] **A5** 🟠 Résister aux changements de matériel :
  - relire la liste des sorties audio à chaque lecture, et non plus une seule fois au démarrage ;
  - si la sortie configurée a disparu (écran HDMI éteint, périphérique USB en veille), le journaliser, prévenir le MJ et basculer sur la sortie par défaut ;
  - retenter une fois en cas d'échec d'ouverture.
- [ ] **A6** 🟡 Corriger « Forcer l'arrêt » du menu Musiques. `Thread.stop()` lève une exception depuis Java 20 ([MusicUI.java:61](src/fr/toulousescape/ui/MusicUI.java#L61)) : utiliser l'arrêt de lecture de A2.
- [ ] **A7** 🟡 (Plus tard, optionnel) Bouton pause et reprise dédié à la musique, indépendant du chrono : `line.stop()` / `line.start()` reprend au même endroit.
- [ ] **A8** 🟡 Fiche de configuration Windows des postes de salle, à ajouter dans CLAUDE.md ou un README :
  - désactiver le « contrôle exclusif » et les « améliorations audio » de la sortie ;
  - ne pas mettre en veille l'écran HDMI pendant les parties ;
  - désactiver la suspension sélective USB ;
  - aligner la fréquence (44,1 ou 48 kHz) de la sortie et des MP3.
- [ ] **A9** 🟡 (Plan B, seulement si A2 à A5 ne suffisent pas) Passer à vlcj, déjà présent dans `libs/`. Il faut alors installer VLC sur chaque poste.

## Phase 2 : chrono, administration et saisies (sans réseau)

- [ ] **2.1** 🟠 Chrono : tester `currentTime <= 0` et le limiter à 0, pour qu'une pénalité près de la fin ne fasse pas tourner le chrono dans le négatif sans musique de fin. Faire déclencher les musiques d'éléments même si une seconde est sautée. Ne plus compter les ajustements dans `timeSpent`. Fichiers : [Chrono.java:41](src/fr/toulousescape/util/Chrono.java#L41), [ChronoPanel.java:592](src/fr/toulousescape/ui/ChronoPanel.java#L592)
- [ ] **2.2** 🟠 `IndiceManager.updateIndices` :
  - écrire la clé `.music` (aujourd'hui elle est perdue à chaque sauvegarde depuis l'admin) ;
  - mettre à jour `indices.nb` ;
  - ne plus écrire `"null"` ;
  - écrire dans un fichier temporaire puis le renommer, au lieu de supprimer puis recréer.

  Même vérification pour `updateEnigmes` et `enigmes.nb`. Fichier : [IndiceManager.java:296](src/fr/toulousescape/util/IndiceManager.java#L296)
- [ ] **2.10** 🟠 Chemins faux à l'ajout et à la suppression d'indices depuis l'admin (`IndicesDialog`), trouvés pendant 0.1 :
  - `IndiceManager.writeIndiceInFile` écrit dans `ROOT + pseudo + pseudo\indices.properties` (pseudo en double, sans séparateur), donc dans un fichier parasite `resources\TPTP\indices.properties` au lieu de `resources\TP\indices.properties`. Les indices ajoutés sont perdus au prochain lancement, alors que `indices.nb` a été augmenté dans `<pseudo>.properties` ;
  - `IndiceManager.removeIndice` supprime et réécrit `ROOT\indices.properties` (hors du dossier de la salle) et n'y met que les indices de l'énigme affichée. Le vrai fichier de la salle n'est pas modifié.

  À traiter avec 2.2 (même fichier, même logique d'écriture). Vérification sur une copie des données TP : ajouter puis supprimer un indice depuis l'admin, relancer, et vérifier `TP/indices.properties`. Fichier : [IndiceManager.java:208](src/fr/toulousescape/util/IndiceManager.java#L208)
- [ ] **2.3** 🟠 Valider les saisies numériques pour éviter les plantages :
  - durée du chrono, pénalité ;
  - montants du paiement (vides ou avec une virgule) ;
  - `ancv` vide ;
  - plus de 8 joueurs dans `PaymentDialog`.
- [ ] **2.4** 🟡 Fermer une `RoomView` ne doit pas quitter le logiciel (`DO_NOTHING_ON_CLOSE` ou `DISPOSE_ON_CLOSE`). Fichier : [RoomView.java](src/fr/toulousescape/ui/RoomView.java)
- [x] ~~**2.5** NPE sur « Musique suivante »~~ : déplacée dans la phase Audio (A4).
- [x] ~~**2.6** Encodage des `.properties`~~ : déplacée et détaillée dans la tâche 0.2.
- [ ] **2.7** 🟠 Les boutons ne doivent plus être coupés quand il y a beaucoup d'indices (aujourd'hui, la dernière ligne n'est pas visible en entier).

  **Cause** : `FlowLayout` passe à la ligne mais calcule sa hauteur préférée sur une seule ligne. Le `BoxLayout` parent ne réserve donc pas la place des lignes suivantes. En plus, la fenêtre MJ est fixée à 800×800 sans barre de défilement ([MainView.java:58](src/fr/toulousescape/ui/MainView.java#L58)).

  **Correctif** :
  1. Créer `ui/WrapLayout.java` (ASCII), une sous-classe de `FlowLayout` qui calcule la hauteur réelle de toutes les lignes. L'utiliser à la place de `FlowLayout` dans :
     - la liste des indices ([IndicesPanel.java:128](src/fr/toulousescape/ui/IndicesPanel.java#L128)) ;
     - les interactions ([IndicesPanel.java:221](src/fr/toulousescape/ui/IndicesPanel.java#L221)) ;
     - la liste des énigmes ([EnigmesPanel.java:53](src/fr/toulousescape/ui/EnigmesPanel.java#L53)).
  2. Mettre le contenu de `MainView` dans un `JScrollPane` vertical. Le panneau principal implémente `Scrollable` pour suivre la largeur de la fenêtre, sinon `WrapLayout` ne passe jamais à la ligne. Remplacer la taille fixe par une taille initiale, pour que la fenêtre reste redimensionnable.
  3. Séparer les boutons d'interactions de la ligne de contrôle (case « Ne pas compter », fermer, œil, Modifier, Bip, Alarme). Les interactions vont dans leur propre panneau `WrapLayout`, sous la ligne de contrôle, et les contrôles restent toujours visibles au même endroit.

  **Vérification** : en « Session hors ligne », sur une énigme avec beaucoup d'indices et une salle avec beaucoup d'interactions, en redimensionnant la fenêtre. Les fichiers `IndicesPanel` et `EnigmesPanel` sont en Cp1252 : conserver cet encodage.
- [ ] **2.8** 🟠 Donner un mode et un nombre de joueurs aux sessions hors ligne, pour pouvoir tester sans le site.

  **Modes de session** (champ `special`, confirmés le 2026-12-01) :

  | Mode | Valeur `special` |
  |---|---|
  | Classique | vide (pas de lettre) |
  | Découverte | `D` |
  | Anglais | `A` |
  | Anglais découverte | `B` |
  | Classique sans frissons | `N` |
  | Découverte sans frissons | `S` |

  Aujourd'hui, le menu « Session hors ligne » active seulement les boutons (`setPlayable`) : la session n'a ni mode ni nombre de joueurs. La musique de début est donc toujours celle par défaut (`musique.debut.2` à `.6` jamais testables), et le libellé du mode n'apparaît jamais.

  **Bug d'affichage lié** : le libellé ne gère que `D`, `A` et `B` ([ChronoPanel.java:725-733](src/fr/toulousescape/ui/ChronoPanel.java#L725-L733)). Une session `N` ou `S` s'affiche donc comme une Classique, sans préfixe.

  Correctif :
  - créer un enum `ModeSession` (code, libellé), seule source pour les 6 modes, utilisé par l'affichage, le dialogue hors ligne et le dialogue de fin (2.9). Un code inconnu est affiché tel quel, et journalisé ;
  - le menu « Session hors ligne » ouvre un petit dialogue qui demande le mode (les 6 modes) et le nombre de joueurs (2 à 8). Le dialogue remplit `sessionMap` et `players` comme le fait une session synchronisée, puis met à jour le libellé de session (`[Hors ligne] Découverte sans frissons - 4 joueurs`). L'id reste à 0, donc aucun envoi vers le site : on reste dans l'exception validée dans CLAUDE.md.

  Vérification : pour chacun des 6 modes, le bon libellé s'affiche (aucun préfixe pour Classique) ; pour chaque nombre de joueurs, la bonne musique de début (`musique.debut.<n>`, ou celle par défaut si elle n'est pas définie) se lance.
- [ ] **2.9** 🌐🟠 Envoyer le mode de la session à la clôture (`wsend`), avec la possibilité de le changer à ce moment-là. Le changement n'a pas besoin d'être envoyé en cours de session.

  **Ce qui existe aujourd'hui** : le mode (`special`) reçu du site sert seulement à afficher un préfixe ([ChronoPanel.java:725](src/fr/toulousescape/ui/ChronoPanel.java#L725)). **Il n'est pas envoyé à la clôture** : `wsend` transmet `session`, `clues`, `victory`, `remaining`, `bonus`, `flow`, `alert`, `discount` et `comment`, mais pas le mode ([StopSessionDialog.java:235-244](src/fr/toulousescape/ui/StopSessionDialog.java#L235-L244)). Le mode est aussi absent de `Session` : il reste dans le `sessionMap` de `ChronoPanel`, que `StopSessionDialog` ne reçoit pas.

  Prérequis :
  - 0.4 et 0.5 (URL configurable et faux serveur), pour tester l'envoi ;
  - 1.1 (ne pas perdre les résultats si `wsend` échoue) ;
  - ✅ Nom du paramètre `wsend` confirmé le 2026-12-01 : `special`. Les valeurs sont celles du tableau des modes de 2.8 (vide, `D`, `A`, `B`, `N`, `S`). Le faux serveur (0.5) doit accepter `special` dans `wsend` et le journaliser.

  À faire (proposer le code et le faire valider avant de le modifier, règle 🌐) :
  - stocker le mode dans `Session`, rempli à la récupération de la session (et par le dialogue hors ligne de 2.8) et remis à zéro par `resetSession()` ;
  - dans le dialogue de fin de session, ajouter le choix du mode (les 6 modes de `ModeSession`), prérempli avec le mode de la session ;
  - ajouter `special` aux paramètres de `wsend`.

  **Tests à faire :**
  1. **Hors ligne** (avec 2.8) : session hors ligne en mode Découverte, Stop. Le dialogue de fin propose bien Découverte. Changer le mode, puis fermer : **aucune requête** n'est partie (journal du faux serveur vide), puisque l'id est 0.
  2. **Mode inchangé, contre le faux serveur** : session de test en mode Anglais, Stop sans toucher au mode. Le faux serveur reçoit un seul `wsend`, avec le bon id et `special=A`.
  3. **Mode changé, contre le faux serveur** : session de test en mode Classique, Stop, passer à Anglais découverte. Le `wsend` reçu contient `special=B`, et tous les autres champs sont inchangés.
  4. **Modes « sans frissons »** : passer de Découverte (`D`) à Découverte sans frissons, puis de Classique à Classique sans frissons. Le `wsend` reçu contient `special=S`, puis `special=N`.
  5. **Retour à Classique** : session de test en mode Découverte, passer à Classique. Le `wsend` contient `special` vide, et non `null` ni un paramètre absent (à confirmer avec le site si le paramètre doit être absent ou vide).
  6. **Remise à zéro** : après la clôture, la partie suivante (hors ligne ou synchronisée) ne garde pas le mode de la précédente.

## Phase 3 : threading et audio

- [x] ~~**3.1** Réécrire `Player`~~ : déplacée et détaillée dans la phase Audio (A2 à A5).
- [ ] **3.2** 🟠 Mettre à jour l'interface uniquement dans le thread Swing : passer le chrono sur `javax.swing.Timer` ou utiliser `SwingUtilities.invokeLater` dans les listeners.
- [ ] **3.3** 🌐🟠 Sortir les appels HTTP du thread Swing (`SwingWorker`) pour que l'interface ne gèle plus si le site est lent.

## Phase 4 : refactoring

Après chaque tâche de cette phase, mettre à jour la section « Architecture » de CLAUDE.md (classes créées, déplacées ou supprimées).

- [ ] **4.1** 🌐🟡 Créer une classe `WebsiteClient` qui centralise les 4 appels (URL, POST, lecture JSON, erreurs) et supprimer les 3 copies de `generatePostData`.
- [ ] **4.2** 🟡 Garder un seul `formatTime` (dans `Chrono`) et supprimer les copies de `StopSessionDialog` et `RoomPanel`.
- [ ] **4.3** 🟡 Supprimer le code mort :
  - `IndicesDialog` (jamais instancié), avec `writeIndiceInFile` et `removeIndice` ;
  - `ToulousescapeLogger` vide, `GameMaster`, `initChangeTimePanel` ;
  - les gros blocs commentés et les imports `jdom2`.
- [ ] **4.4** 🟡 Supprimer les JAR inutilisés de `libs/` (`.vscode/settings.json` prend tous les `libs/**/*.jar`, rien d'autre à modifier) (httpclient*, httpcore, httpmime, fluent-hc, vlcj*, jna*, json-lib, jdom*, commons-*, slf4j). Ne garder que `org.json`, `mp3spi`, `jl` et `tritonus-utils`. Garder vlcj et jna tant que le plan B audio (A9) n'est pas écarté.
- [x] ~~**4.5** Logs~~ : remontée en priorité et détaillée dans la tâche 0.3.
- [ ] **4.6** 🟡 Supplément par joueur : ne plus coder 30 € en dur, tenir compte de `price_category`.
- [ ] **4.7** 🟡 Sortir la logique métier des classes Swing. `ChronoPanel` (826 lignes) mélange l'interface, la gestion des musiques (préambule, ambiance, début, éléments, fin), la récupération de session et le paiement. Extraire :
  - la gestion des musiques dans une classe dédiée (par exemple `MusicController`) ;
  - l'état de la session réservée (`sessionMap`, `paymentRegistered`…) dans `Session` ou une classe dédiée.

  À faire après 4.1 (`WebsiteClient`).
- [ ] **4.8** 🟡 Finir la centralisation des chemins commencée en 0.1. Il reste les concaténations `pseudo + "\\" + fichier` dispersées dans les classes : les déplacer dans `ResourcePaths` (par exemple `salleDir(pseudo)` ou `salleFile(pseudo, nom)`) en utilisant `java.nio.file.Path`, pour supprimer les `\\` Windows.
- [ ] **4.9** 🟠 Passer les fichiers de données de `.properties` à JSON (`config`, salle, énigmes, indices).

  **Pourquoi** : le format `.properties` est mal adapté aux données structurées. Aujourd'hui, il oblige à :
  - tenir à jour des compteurs (`indices.nb`, `enigmes.nb`) qui se désynchronisent (voir 2.2) ;
  - indexer les clés à la main (`<i>.desc`, `<i>.link`…) ;
  - découper des listes avec `;` et `,` (musiques d'ambiance, `musique.elements`) ;
  - dupliquer des clés numérotées (`musique.debut.2` à `.6`) ;
  - écrire la chaîne `"null"` pour les champs vides ;
  - dépendre du charset par défaut pour les accents.

  JSON permet de vrais tableaux d'énigmes et d'indices, des objets imbriqués (couleurs, écrans, musiques) et un encodage UTF-8 explicite. `org.json` est déjà dans `libs/`, donc aucune nouvelle dépendance.

  Étapes, chacune dans son propre commit :
  1. **Cacher le format.** L'objet `Properties` circule aujourd'hui partout (85 accès dans 8 classes : `Main`, `RoomPanel`, `IndicesPanel`, `AudioOutputUI`…). Le remplacer par des accesseurs typés (`salle.getNbEcran()`, `salle.getCouleur(...)`, `getMusiquesAmbiance()`…) et isoler la lecture et l'écriture dans une couche de stockage (par exemple `SalleRepository` et `IndicesRepository`). Le comportement ne change pas.
  2. **Définir le format JSON** : un schéma documenté dans CLAUDE.md, avec des exemples pour `config.json`, `<pseudo>.json` et `<pseudo>/indices.json` (énigmes et indices dans un seul fichier, ou deux).
  3. **Écrire le stockage JSON** derrière la même interface : écriture atomique (fichier temporaire puis renommage), en UTF-8.
  4. **Migrer automatiquement au lancement.** Si le JSON est absent et que les `.properties` existent, les convertir, garder les `.properties` comme sauvegarde (par exemple `*.properties.bak`) et journaliser la migration. Les postes de prod migreront donc d'eux-mêmes, sans manipulation.
  5. **Vérifier la migration** sur une copie des données réelles de chaque salle (TP, RT…), lancée en « Session hors ligne » : mêmes énigmes, indices, couleurs, musiques et écrans qu'avant.
  6. Supprimer le code `.properties` (et `SallesProperties`) une fois toutes les salles migrées.

  **Ordre** : après 0.1 (racine configurable, pour tester sur des copies) et 4.8 (chemins centralisés). Idéalement après 6.2, avec des tests de non-régression sur `IndiceManager`. La 2.2 (perte du flag `.music` et de `indices.nb`) reste à faire avant, en version minimale : c'est un bug actif en prod, et la migration doit partir de données justes. La conversion en UTF-8 des fichiers de données (0.2) doit être faite avant, pour que la migration parte de fichiers dont l'encodage est connu.

## Phase 5 : refonte graphique et identité visuelle des salles

Objectif : moderniser l'interface MJ et **distinguer visuellement les salles d'un coup d'œil** (couleur, nom, logo), pour éviter de se tromper de poste ou de salle. Le choix de la bibliothèque graphique se fera sur maquette.

- [x] **5.1** 🟠 Maquettes (2026-12-01, canevas : https://claude.ai/artifact/7cNDB5NdZPNSJW2eVScvaw). **Maquette retenue le 2026-12-02 : E**, soit le bandeau immersif de C (affiche floutée, nom de la salle, chrono, Start/Pause/Stop, session), une ligne de réglages (session, durée, musique), puis les énigmes, les indices et les interactions dans la même disposition qu'aujourd'hui (maquette D). La suite (5.2 et au-delà) reste à décider. Proposer 2 ou 3 maquettes interactives (pages HTML) de la fenêtre MJ, avec la même fenêtre déclinée pour 2 salles (par exemple TP et RT) :
  - un bandeau d'en-tête aux couleurs de la salle (nom, logo, couleur d'accent), et le nom de la salle dans la barre de titre ;
  - une réorganisation des zones (chrono, énigmes, indices, interactions, musique), qui tient compte de 2.7 (plus de boutons coupés) ;
  - un rendu clair et un rendu sombre ;
  - la façon dont une session de test est signalée (lien avec 0.6, `[TEST]`) ;
  - en option : un aperçu des écrans de la salle (chrono et indice) aux couleurs de la salle.

  Les maquettes servent à choisir la direction graphique et la bibliothèque (5.2).
- [ ] **5.2** 🟠 Choisir la bibliothèque graphique, selon la maquette retenue :
  - **FlatLaf** (recommandée a priori) : un thème moderne pour Swing (un seul JAR, ~1 Mo). Il s'applique au code existant sans le réécrire. Il offre des thèmes clair et sombre, une couleur d'accent réglable (donc une par salle), des icônes SVG nettes sur tous les écrans, et les bords arrondis. C'est le meilleur rapport gain / risque ;
  - **JavaFX + AtlantaFX** : rendu plus moderne et animations, mais il faut réécrire tout le dossier `ui/` et ajouter une dépendance lourde. À n'envisager qu'après 4.7, qui sort la logique des classes Swing ;
  - **Compose Multiplatform (Kotlin)** : très moderne, mais c'est un autre langage et une réécriture complète. Non recommandé.
- [ ] **5.3** 🟠 Identité visuelle par salle :
  - ajouter à la configuration de chaque salle une couleur principale, une couleur d'accent, un logo et un nom affiché (dans le JSON de 4.9, ou dans les `.properties` si 4.9 n'est pas faite) ;
  - les appliquer à la fenêtre MJ (bandeau, accent, barre de titre, icône de la fenêtre et de la barre des tâches Windows) ;
  - prévoir des valeurs par défaut pour une salle sans configuration graphique ;
  - permettre de les modifier depuis le dialogue de la salle, avec un aperçu.
- [ ] **5.4** 🟡 Appliquer la maquette retenue à la fenêtre MJ (mise en page, espacements, typographie). Dépend de 2.7 et, de préférence, de 4.7 (logique sortie de `ChronoPanel`).
- [ ] **5.5** 🟡 Remplacer les icônes PNG de `tools/` par des icônes SVG, nettes avec la mise à l'échelle de Windows (125 %, 150 %). Vérifier le rendu sur les écrans des postes de salle.
- [ ] **5.6** 🟡 Écrans de la salle (`RoomPanel`) : harmoniser avec l'identité de la salle (police, couleurs déjà configurables), sans toucher à la lisibilité du chrono et des indices pour les joueurs.

  **Vérification** pour toute la phase : en « Session hors ligne », sur deux salles de test (TP et RT) côte à côte, la salle se reconnaît au premier coup d'œil, et toutes les fonctions MJ restent accessibles sans défilement sur la résolution des postes.

## Phase 6 : industrialisation

- [ ] **6.1** 🟡 Build reproductible (Maven ou Gradle, ou au minimum un script) qui produit le JAR exécutable.
- [ ] **6.2** 🟡 Tests unitaires pour `Chrono`, `IndiceManager` et `Session`, et tests des appels web contre le faux serveur.
- [x] ~~**6.3** Migrer les sources en UTF-8~~ : déplacée dans la tâche 0.2.
- [ ] **6.4** 🟡 Passer tout le monde sur Java 25 (LTS). Aujourd'hui, `build-jar.bat` compile en `--release 17`, et VS Code utilise un JDK 23, qui n'a plus de mises à jour depuis mars 2025. La version des postes de prod n'a pas été relevée : « 17 ou plus » (doc d'installation) et « 18 ou plus » (0.2) sont des hypothèses.

  Les étapes, **dans cet ordre** (un poste resté sur un Java plus ancien ne pourrait pas lancer un JAR compilé en 25, et la salle serait bloquée) :
  1. Relever `java -version` sur chaque poste et le noter dans `docs/installation-prod.md`.
  2. Installer Java 25 sur tous les postes de prod et sur le poste de développement. Dans VS Code, déclarer ce JDK comme runtime par défaut (`java.configuration.runtimes`, `"default": true`) dans `.vscode/settings.json`, et vérifier que le projet compile en 25.
  3. Seulement ensuite, dans `build-jar.bat`, passer `--release 17` à `--release 25` (on garde le script plutôt que « Java: Export Jar »). Mettre à jour CLAUDE.md (« Java 21 » dans l'intro, section « Construire le JAR de livraison ») et `docs/installation-prod.md` (Java 25 exigé).

  Vérification : `javap -v` sur une classe du JAR donne la version majeure 69, et le JAR démarre sur chaque poste (en « Session hors ligne » tant que 0.4 et 0.5 ne sont pas faites).
- [ ] **6.5** 🌐🟡 Activer `wsmod` en prod (aujourd'hui sur `localhost`), une fois l'URL configurable (0.4). Retirer ensuite de CLAUDE.md la mention `localhost` (section « Appels au site web »).
- [ ] **6.6** 🟡 Vérifier avec le développeur du site que les webservices exigent une authentification (actuellement `wstescape` renvoie le nom et le téléphone du client sans jeton).
- [ ] **6.7** 🟡 Export et remontée des logs (reporté de 0.3). Fonctionnement à définir : il s'agit de prévoir plus qu'un simple zip des 14 derniers jours.

---

## Journal

| Date | Tâche | Commit | Note |
|---|---|---|---|
| 2026-12-01 | 5.1 | (aucun code) | 3 directions (A bandeau, B poste de pilotage, C immersif) × TP / RT, clair et sombre, signalement du serveur de test, écran joueurs. Choix à faire en 5.2. |
| 2026-12-02 | 0.1 | e6f6aa5 | `util/ResourcePaths` (`-Dtoulousescape.resources`, `resources` par défaut). Les chemins reviennent à l'organisation de prod (`resources\<pseudo>`, icônes dans `tools\`). Configurations VS Code « Main - TP » et « Main - RT_test ». Vérifié sans interface sur une copie des données : TP 18 énigmes / 325 indices, RT 5 / 15, icônes et DING trouvés. Doc : `docs/installation-prod.md`. Bugs trouvés : 2.10. |
| 2026-12-02 | 5.1 | (aucun code) | Retour : A, B et C trop éloignées des habitudes des MJ. Ajout de la maquette D, fidèle à l'actuel (mêmes zones dans le même ordre, bandeau de salle à la place du logo, interactions séparées et toutes visibles), en 1920×1080. |
| 2026-12-02 | (hors roadmap) | — | Suppression de la config Eclipse (`.classpath`, `.project`, `.settings/`), remplacée par `.vscode/settings.json` (sources, `bin`, `libs/**/*.jar`, Cp1252 pour le Java). `projectName` retiré des deux `launch.json`. |
| 2026-12-02 | (hors roadmap) | — | `build-jar.bat <version>` remplace l'export Eclipse : `javac --release 17`, dépendances extraites dans le JAR. Testé : classes en version 61 (Java 17), services mp3spi présents. Application non lancée (URL de prod). Doc dans CLAUDE.md. |
| 2026-12-02 | 5.1 | (aucun code) | Maquette E : bandeau immersif de C (affiche floutée, nom, chrono, Start/Pause/Stop, session) et zones énigmes, indices et interactions de D inchangées. |
| 2026-12-02 | 5.1 | (aucun code) | Maquette E validée. |
| 2026-12-02 | 0.2 A | 0d41a53 | `util/PropertiesFiles` : toutes les lectures et écritures de `.properties` en UTF-8, et conversion à la première lecture d'un fichier Cp1252 (original gardé en `.cp1252.bak`, conversion journalisée). Testé sur une copie des 11 `.properties` de TP et RT : contenu identique à une lecture de référence, `.bak` identique à l'original, deuxième lecture sans effet, fichiers déjà en UTF-8 non modifiés. Donnée abîmée trouvée dans l'original : l'indice 130 de TP contient « Ã§a » (à corriger à la main). |
| 2026-12-02 | 0.2 B | 6dd4596 | 16 sources converties de Cp1252 en UTF-8, en gardant le CRLF (aller-retour sans perte). Les classes compilées en UTF-8 sont identiques à l'octet près à celles compilées avant en Cp1252. `settings.json`, `build-jar.bat` et CLAUDE.md passés en UTF-8. Vérification dans l'interface encore à faire. |
| 2026-12-04 | 0.2 (vérification) | 3b03142 | Accents vérifiés sans lancer le logiciel ni appeler le site : un programme de test (hors dépôt) construit `EnigmesPanel`, `IndicesPanel` et `RoomPanel` sur une copie des données TP et RT, puis les dessine en PNG. Accents corrects dans la fenêtre MJ et sur l'écran de la salle. Conversion automatique de `RT/indices.properties` (Cp1252) confirmée sur la copie. Indice 130 de TP corrigé à la main dans `resources/TP/indices.properties` (« Ã§a » → « ça », fichier hors git). Non testé : JAR sur un poste en Java 17. |
| 2026-12-04 | 0.3 A | 3602c49 | `util/LogSetup` : logs dans `<racine>/logs/`, un fichier par lancement en UTF-8 (10 Mo × 5), `log.level` et `log.retention.days` dans `config.properties`, anciens logs de la racine déplacés, rétention 14 jours, exceptions non attrapées journalisées. `util/Version` = 32 (202612). Un logger par classe. Testé sur une copie de racine : faux logs anciens supprimés, `.lck` orphelins supprimés, exceptions d'un thread, d'un `Timer` et du thread Swing journalisées, niveau FINE pris en compte. |
| 2026-12-04 | 0.3 B | f7ede64 | Tous les `System.out` et `printStackTrace` remplacés. RGPD : plus de nom, de commentaire ni de réponse brute du site ; téléphone masqué. 🌐 Logs HTTP (validés avant modification) sur `wstescape`, `wsend`, `wsupdate` et `wsmod` : envoi, code, durée, taille, sans changer la logique des appels. Le polling n'écrit qu'aux changements. Non testés contre un serveur : à vérifier avec le faux serveur (0.5). |
| 2026-12-04 | 0.3 C | 71bf4c1 | Journal des actions du MJ avec le temps du chrono (Start, Pause, Stop, durée, pénalité, musiques, énigme, indice affiché ou fermé, Bip, Alarme, menus), du chrono, de l'audio (lecture, fin, arrêt) et des écritures de `.properties`. Démarrage : salle, énigmes et indices, sorties audio, écrans. Menu « Ouvrir le dossier des logs ». Tour simulé sans interface sur une copie de TP : journal conforme. Constat pour A1 : la sortie audio configurée pour TP n'existe pas sur le poste de développement. Export zip reporté (6.7). |
| 2026-12-04 | 0.3 (vérification) | ca32d1d | Tour complet dans l'interface en « Session hors ligne », TP et RT, logs relus : démarrage, actions, chrono, audio et clôture journalisés, `wsend` non envoyé (session 0), aucune donnée personnelle, aucune erreur. Anciens logs déplacés dans `logs/`, conversion Cp1252 de `RT/indices.properties` journalisée. Constats ajoutés à A2 (lignes jamais fermées, thread d'ambiance qui continue) et A3 (alarme dans le thread Swing). Sortie audio de TP absente du poste : le son part sur la sortie par défaut (voir A1). |
| 2026-12-04 | (hors roadmap) logs par session | b098567 | Un fichier de log par session en plus du fichier de lancement : `..._session-<id>_0.log` ouvert quand `wstescape` renvoie un nouvel id (🌐 une ligne ajoutée dans `getSessionFromWebsite`, validée avant modification, logique de l'appel inchangée), `..._session-horsligne_0.log` au clic sur « Session hors ligne », fermé après le Stop. Rappel de l'environnement en tête de chaque session, pas de doublon. Testé sans appel au site : 4 fichiers attendus, même id ignoré, alerte « sans Stop » si une session en remplace une autre, 3 000 lignes écrites par un autre thread pendant les bascules, toutes présentes une seule fois. |
| 2026-12-04 | (hors roadmap) outil d'analyse des logs | f7a6ac1 | `outils/analyse-logs.html` : page autonome, à ouvrir dans un navigateur, où l'on glisse les fichiers de log (plusieurs à la fois). Affiche un résumé, les bizarreries par gravité (envoi au site en échec, exception non attrapée, logiciel relancé en pleine partie, partie ou session sans Stop, sortie audio absente, fichiers introuvables, sons non joués, lignes audio accumulées, musique qui continue après l'arrêt, son joué dans le thread de l'interface, polling en échec, écrans manquants, versions multiples, conversions), les parties, les sessions, les erreurs regroupées et une chronologie filtrable. Testé dans Edge sans fenêtre sur les logs réels de TP et RT et sur un faux journal qui déclenche chaque cas. |
| 2026-12-04 | (hors roadmap) outil d'analyse : onglets | (ce commit) | `outils/analyse-logs.html` : un onglet par lancement et par session en plus de la vue d'ensemble, avec le nombre de bizarreries critiques et importantes, et un × pour retirer un fichier. Chronologie : lignes SEVERE en rouge et WARNING en orange. Correction : une lecture qui finit dans le fichier de la session suivante est maintenant reliée à son début, ce qui signale la musique qui continue après le Stop. Vérifié sur les deux sessions hors ligne de TP du jour (constat A2 confirmé : ambiance de la session 1 arrêtée 21 s après son Stop ; `Longue-vue apparition dans l'oeil.mp3` absent des données TP) et sur le faux journal. |
