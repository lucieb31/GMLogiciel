# Installer le logiciel MJ sur un poste de salle

Ce guide indique où placer les fichiers pour lancer le logiciel MJ en production sur le poste d'une salle.

## 1. Prérequis

- Windows, avec **Java 17 ou plus récent** installé. Pour vérifier, ouvrir une invite de commandes et taper `java -version`.
- Le JAR du logiciel, par exemple `toulousescape_v32.jar`.
- Les données de la salle : fichiers de configuration, énigmes, indices, images et MP3.

## 2. Organisation des dossiers

Tout tient dans **un seul dossier**, par exemple `C:\Toulousescape\`. Le JAR est à la racine, à côté d'un dossier `resources` :

```
C:\Toulousescape\
├── toulousescape_v32.jar          le logiciel
└── resources\
    ├── config.properties          quelle salle ouvrir au lancement
    ├── TP.properties              configuration de la salle (écrans, musiques, couleurs, sortie audio…)
    ├── TP\                        un dossier par salle, nommé d'après son pseudo
    │   ├── enigmes.properties
    │   ├── indices.properties
    │   ├── preambule.mp3          musiques de la salle
    │   ├── Canons.mp3
    │   ├── carte.jpg              images et sons des indices
    │   └── …
    ├── tools\                     commun à toutes les salles
    │   ├── DING.mp3               son d'arrivée d'un indice
    │   ├── alarm.mp3              alarme
    │   └── close.png, start.png, stop.png, …   icônes du logiciel
    └── logs\                      journaux, créés automatiquement
        ├── LogicielGM_<date>_<heure>_lancement_0.log         démarrage du logiciel
        ├── LogicielGM_<date>_<heure>_session-12345_0.log     une partie synchronisée (id de session)
        └── LogicielGM_<date>_<heure>_session-horsligne_0.log une partie hors ligne
```

Dans cet exemple, la salle a pour pseudo `TP`. Pour une autre salle, remplacer `TP` par son pseudo, par exemple `RT`. Le pseudo doit être **identique** à trois endroits :
- le nom du fichier `<pseudo>.properties` ;
- le nom du dossier `<pseudo>\` ;
- la ligne `salle.selected=<pseudo>` dans `config.properties`.

### Contenu de `config.properties`

```
salle.selected=TP
first_start=false
```

Deux lignes facultatives règlent les journaux :

```
log.level=INFO
log.retention.days=14
```

- `log.level` : `INFO` par défaut. `FINE` écrit plus de détails, à activer pour enquêter sur un problème.
- `log.retention.days` : les journaux plus anciens que ce nombre de jours (14 par défaut) sont supprimés au lancement.

### Où mettre chaque fichier

| Fichier | Emplacement |
|---|---|
| Musiques de la salle (préambule, ambiance, fin, musiques au temps) | `resources\<pseudo>\` |
| Images et sons des indices | `resources\<pseudo>\` |
| Énigmes et indices (`enigmes.properties`, `indices.properties`) | `resources\<pseudo>\` |
| Configuration de la salle | `resources\<pseudo>.properties` |
| Icônes, `DING.mp3`, `alarm.mp3` | `resources\tools\` |

Dans la configuration de la salle, les noms des musiques s'écrivent **sans** le chemin, par exemple `musique.preambule=preambule.mp3`. Le logiciel les cherche lui-même dans `resources\<pseudo>\`.

## 3. Lancer le logiciel

Le logiciel cherche le dossier `resources` **dans le dossier d'où il est lancé**. Il faut donc :
- soit double-cliquer sur le JAR directement dans `C:\Toulousescape\` ;
- soit, avec un raccourci sur le bureau, renseigner `C:\Toulousescape` dans le champ **« Démarrer dans »** des propriétés du raccourci.

Si les icônes n'apparaissent pas, ou si le logiciel ne trouve pas la salle, c'est presque toujours parce qu'il a été lancé depuis un autre dossier.

### Utiliser un dossier de données placé ailleurs (optionnel)

On peut indiquer un autre dossier de données au lancement, avec le même contenu que `resources` :

```
java -Dtoulousescape.resources="D:\Donnees\resources" -jar C:\Toulousescape\toulousescape_v32.jar
```

Cette commande peut être mise dans la cible d'un raccourci. Sans cette option, le logiciel utilise `resources` à côté du JAR, comme décrit plus haut.

## 4. Première installation d'une nouvelle salle

1. Créer `C:\Toulousescape\resources\` et y copier le dossier `tools\`, à reprendre d'un autre poste.
2. Créer `config.properties` avec une seule ligne : `first_start=true`.
3. Lancer le logiciel. La fenêtre de création de salle s'ouvre : saisir le nom et le pseudo de la salle. Le logiciel crée `<pseudo>.properties` et le dossier `<pseudo>\`.
4. Copier les musiques, les images et les sons dans `resources\<pseudo>\`, puis créer les énigmes et les indices depuis le menu d'administration.

Pour installer une salle qui existe déjà sur un autre poste, il suffit de copier tout le dossier `resources\` de ce poste.

## 5. Mettre à jour le logiciel

Remplacer seulement le JAR, et mettre à jour le raccourci si le nom du fichier change. **Ne pas toucher au dossier `resources\`**, qui contient la configuration et les données de la salle.

Avant une mise à jour, une copie de sauvegarde de `resources\` (sans le dossier `logs\`) est conseillée.

À partir de la version 32, les anciens journaux `resources\LogicielGM_<date>.log` sont déplacés automatiquement dans `resources\logs\` au premier lancement.

## 6. En cas de problème

- **Icônes manquantes, ou salle introuvable** : le logiciel n'a pas été lancé depuis le bon dossier (voir la section 3).
- **Une musique ou un indice ne se joue pas** : vérifier que le fichier est bien dans `resources\<pseudo>\`, avec exactement le nom indiqué dans la configuration (majuscules, espaces, accents).
- **Pour signaler un problème**, ouvrir le menu Configuration > « Ouvrir le dossier des logs », puis envoyer le fichier de la partie concernée (`..._session-<id>_0.log`, ou `..._session-horsligne_0.log`) et le fichier `..._lancement_0.log` du même jour. Chaque ligne indique l'heure. Les journaux ne contiennent ni le nom ni le téléphone complet des clients.
- **Pour analyser les journaux soi-même** : ouvrir `outils/analyse-logs.html` (dans le dépôt du logiciel) dans un navigateur, puis y glisser les fichiers de la journée. La page indique les erreurs et les anomalies (sons non joués, envoi au site en échec, partie interrompue…). Les fichiers ne quittent pas le poste.
