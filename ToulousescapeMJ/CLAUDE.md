# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Projet

Logiciel de Maître du Jeu (MJ) pour les salles d'escape game Toulousescape : une application Swing (Java 21) qui gère le chrono, envoie des indices sur les écrans de la salle, joue la musique et les sons, et enregistre la fin de session et le paiement auprès du site toulousescape.fr. L'interface et le code sont en français (Salle, Enigme, Indice…).

## Build et exécution

Il n'y a ni Maven ni Gradle : c'est un projet Eclipse, ouvert dans VS Code grâce à l'extension Java qui lit [.classpath](.classpath). Les dépendances sont des JAR dans [libs/](libs/), référencés en chemins **relatifs** dans `.classpath`. Une entrée vers un JAR absent casse la résolution de *tous* les imports dans VS Code, y compris `java.awt`. Il n'y a pas de tests.

**La plupart des sources sont encodées en Windows-1252 (Cp1252)** (quelques-unes, comme `LoadConfig` et `LoadProperties`, sont en UTF-8, avec des accents seulement dans les commentaires). Compiler en UTF-8 échoue sur les accents. Conserver cet encodage quand on modifie un fichier.

```bash
# Compiler (depuis ToulousescapeMJ/)
javac -encoding Cp1252 -cp "libs/*" -d bin $(find src -name "*.java")

# Lancer : le répertoire de travail DOIT être ToulousescapeMJ/ (chemins relatifs, voir plus bas)
java -cp "bin;libs/*" fr.toulousescape.Main
```

La livraison se fait sous forme de JAR exécutable (exemples : `../toulousescape_v31.1.jar`), exporté depuis l'IDE.

## Fichiers de données (hors git)

Toutes les données sont lues et écrites via des **chemins relatifs codés en dur, avec des `\\` Windows**, sous `resources\` :
- `resources/config.properties` : `first_start` et `salle.selected` (pseudo de la salle active), lus par `LoadConfig`.
- `resources/<pseudo>.properties` : la configuration de la salle (clés définies dans `util/SallesProperties` : écrans, musiques, couleurs, sortie audio, nombre d'indices et d'énigmes).
- `resources/<pseudo>/enigmes.properties` et `indices.properties` : énigmes et indices (clés indexées `<i>.desc`, `<i>.link`, …), plus les images et les MP3 des indices.
- `resources/tools/` : les icônes de l'interface (`util/Images`).

Le dossier `resources/` est résolu depuis le répertoire de lancement. Le jeu de données complet (`config.properties`, `TP`, `RT_test`…) est dans `GMLogiciel/resources/`, à côté des JAR ; `ToulousescapeMJ/resources/` ne contient que `tools/` et les logs. Ce sont des données propres à chaque poste ou salle, à ne pas versionner. Au premier lancement, il faut un `config.properties` contenant `first_start=true`, ce qui ouvre `ManageSalleDialog` pour créer la salle.

Les logs sont écrits dans `resources/LogicielGM_<date>.log` (`java.util.logging`, configuré dans `Main`).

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
- `ChronoPanel` : GET `https://www.toulousescape.fr/process/wstescape?room=<pseudo>` récupère la session réservée.
- `StopSessionDialog` : POST `.../process/wsend?room=<pseudo>` en fin de partie.
- `PaymentDialog` : POST `.../process/wsupdate` pour le paiement.
- `IndicesPanel` : POST `wsmod`, qui **pointe actuellement vers `http://localhost/toulousescape/...`** (l'URL de production est commentée).

Ces appels touchent les vraies données de réservation et de paiement : ne pas les déclencher pendant des tests sans accord.

## Git

La branche principale est `master`. Les messages de commit sont courts et préfixés si besoin (`[FIX] ...`), en français ou en anglais.
