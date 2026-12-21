# CourseLocale

Prototype de survie autonome en Java pour Minecraft 26.3 sous Windows. Le client de développement Fabric fonctionne dans `CourseLocale-Lab`, à côté du code. Il ne réutilise aucune sauvegarde de ton installation habituelle. Baritone s'occupe du déplacement. Les actions et les décisions sont locales.

## Démarrer

Double-clique sur `Lancer.cmd` puis attends le menu principal de Minecraft et clique sur **Lancer** dans la fenêtre CourseLocale. Le bouton crée une nouvelle partie avec les paramètres du labo. **Arrêter** annule le trajet et les actions du bot. Tu peux ensuite quitter le monde normalement. Pour repartir, reviens au menu principal et clique sur **Lancer**. Un monde déjà entamé ne peut jamais servir de nouveau départ. Le profil de développement utilise un joueur Fabric de test local.

Chaque course utilise une sauvegarde `Course-<UUID>` distincte. Son journal horodaté se trouve dans `CourseLocale-Lab/Course-<UUID>.log`. Le programme ne lit pas la seed. Le dossier de jeu et les dépendances téléchargées sont exclus de Git.

## Compiler et vérifier

Le JDK utilisé pour les essais est OpenJDK 27.0.1.0.3 avec une cible Java 25. Sur ce PC, PowerShell peut utiliser le JDK installé par IntelliJ.

```powershell
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\openjdk-27.0.1.0.3"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\dependances.ps1
.\gradlew.bat build
.\gradlew.bat runClient
```

Le JAR est généré sous `build/libs/CourseLocale-0.2.0.jar`. Le build exécute également `verification`. Pour l'essai automatique, `./gradlew.bat runClient -PautoCourse` déclenche le bouton au menu principal puis ferme le client après la fin de l'essai. La capture vidéo est externe et ne fait pas partie du mod.

| Composant | Version |
| --- | --- |
| Minecraft | 26.3, noms officiels non obscurcis |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.167.0+26.3 |
| Fabric Loom | 1.19.6 |
| Gradle | 9.8.2 |
| [Baritone API Fabric](https://github.com/cabaletta/baritone/releases/tag/v1.20.0) | 1.20.0 |

Le script vérifie l'empreinte SHA-256 du JAR de Baritone et le build la vérifie à nouveau. Baritone reste une dépendance séparée sous licence LGPL-3.0. Le JAR de CourseLocale contient le panneau Swing. Il est lancé avec javaw.exe et communique sur les flux privés du processus, sans service réseau. Pour un profil Fabric dédié hors Gradle, le dossier de jeu doit s'appeler exactement `CourseLocale-Lab`, avec l'argument JVM `-Dcourse.profil=labo` et les trois mods CourseLocale, Fabric API et Baritone indiqués ci-dessus.

## Limites

Le tag `v0.1.0` correspond au premier lingot confirmé. La version 0.2.0 ajoute la recherche du gravier, le recyclage du gravier jusqu'au silex, le briquet, l'inspection des ruines accessibles, la récupération d'obsidienne dans un coffre et une tentative de compléter un cadre simple. Elle ne sait pas encore couler un portail à partir de lave. Elle peut s'arrêter devant des murs, dans l'eau, en cas de danger, à la nuit tombée ou lorsque le temps d'une phase est écoulé. Si elle entre dans le Nether, elle journalise la position de retour puis s'arrête. La progression au-delà reste à développer.

Les tests unitaires utilisent un moteur de navigation simulé. Ils ne prouvent aucune progression en jeu. Voir le [bilan des essais](ESSAIS.md). Le mod n'emploie ni API OpenAI ni clé ni LLM en jeu.
