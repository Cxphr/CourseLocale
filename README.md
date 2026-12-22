# CourseLocale

Prototype de survie autonome en Java pour Minecraft 26.3 sous Windows. Le client de développement Fabric fonctionne dans `CourseLocale-Lab`, à côté du code. Il ne réutilise aucune sauvegarde de ton installation habituelle. Baritone s'occupe du déplacement. Les actions et les décisions sont locales.

## Démarrer

Double-clique sur `Lancer.cmd` puis attends le menu principal de Minecraft et clique sur **Lancer** dans la fenêtre CourseLocale. Le bouton crée une nouvelle partie avec les paramètres du labo. **Arrêter** annule le trajet et les actions du bot. Tu peux ensuite quitter le monde normalement. Pour repartir, reviens au menu principal et clique sur **Lancer**. Un monde déjà entamé ne peut jamais servir de nouveau départ. Le profil de développement utilise un joueur Fabric de test local.

Chaque course utilise une sauvegarde `Course-<UUID>` distincte. Son journal horodaté se trouve dans `CourseLocale-Lab/Course-<UUID>.log`. Le programme ne lit pas la seed. Le dossier de jeu et les dépendances téléchargées sont exclus de Git.

## Pilotage optionnel avec Codex

Utilise `LancerCodex.cmd` pour autoriser jusqu'à cinq demandes par nouvelle partie avec le compte ChatGPT connecté à Codex CLI. Vérifie la connexion avec `codex login status`. Le lanceur utilise le CLI présent dans le PATH ou installé avec l'application Codex pour Windows. Version testée 0.179.0. Le mode ordinaire `Lancer.cmd` reste entièrement local pendant la partie.

Le mod envoie au CLI des choix numérotés calculés dans les chunks chargés. Ils indiquent les positions relatives, le nombre de bûches, les accès secs, la proximité du minerai ou la surface plane. Le modèle sélectionne un arbre, une marche de galerie vers le fer ou un cap d'exploration. Le jeu, le combat, la fabrication et la vérification de chaque action restent gérés par Java et Baritone.

Chaque demande lance une exécution éphémère de `codex exec` avec `gpt-6.3-astra` et le raisonnement `high`. Ces demandes consomment du quota Codex. Le projet ne demande aucune clé API. Gradle vérifie la connexion ChatGPT avant de démarrer Minecraft. La sortie est limitée à un indice JSON. Une liste modifiée ou un indice invalide rend le choix inutilisable. Après 540 ticks ou 35 secondes d'attente, une erreur du CLI ou un repli face à un monstre, le bot poursuit localement. Arrêter révoque aussi la requête en cours.

## Compiler et vérifier

Le JDK utilisé pour les essais est OpenJDK 27.0.1.0.3 avec une cible Java 25. Sur ce PC, PowerShell peut utiliser le JDK installé par IntelliJ.

```powershell
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\openjdk-27.0.1.0.3"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\dependances.ps1
.\gradlew.bat build
.\gradlew.bat runClient
```

Le JAR est généré sous `build/libs/CourseLocale-0.5.0.jar`. Le build exécute également `verification`. Pour l'essai automatique, `.\gradlew.bat runClient -PautoCourse` déclenche le bouton au menu principal puis ferme le client après la fin de l'essai. La capture vidéo est externe au mod.

## Rejouer le combat du dragon hors score

Double-clique sur `TesterDragon.cmd` une fois les dépendances et le client Fabric en cache sur le PC. Le lanceur affiche le dossier temporaire de l'essai. Il y copie le projet et démarre Minecraft automatiquement avec Gradle hors ligne. Le journal et la sauvegarde restent dans le sous-dossier `Fixture-Dragon`.

Seule cette copie équipe le joueur et place un bloc de portail de l'End à ses pieds au départ. Le combat utilise le même code que le mod normal. Le bot vise les cristaux puis le dragon et peut tirer en cloche. Le client se ferme après l'essai. Le résultat dépend du terrain et des attaques du dragon.

| Composant | Version |
| --- | --- |
| Minecraft | 26.3, noms officiels non obscurcis |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.167.0+26.3 |
| Fabric Loom | 1.19.6 |
| Gradle | 9.8.2 |
| [Baritone API Fabric](https://github.com/cabaletta/baritone/releases/tag/v1.20.0) | 1.20.0 |

Le script vérifie l'empreinte SHA-256 du JAR de Baritone et le build la vérifie à nouveau. Baritone reste une dépendance séparée sous licence LGPL-3.0. Le JAR de CourseLocale contient le panneau Swing. Il est lancé avec javaw.exe et communique sur les flux privés du processus, sans service réseau. Pour un profil Fabric dédié hors Gradle, le dossier de jeu doit s'appeler exactement `CourseLocale-Lab`, avec l'argument JVM `-Dcourse.profil=labo` et les trois mods CourseLocale, Fabric API et Baritone indiqués ci-dessus.

## Construction du portail du Nether

Le bot vise sept lingots, un silex, un briquet et deux seaux. L'un sert à conserver l'eau, l'autre aux dix prélèvements de lave. La recherche de ruines a été retirée. Le bot inspecte les sources dans les chunks déjà chargés, puis cherche une rive plane de 4 × 6 cases. Il lui faut 26 blocs pour le mur et les marches temporaires.

Pour chaque coulée, il choisit un point de vue qui laissera l'eau accessible après solidification. Il dépose l'eau, verse la lave sur une case adjacente et reprend l'eau. Le compteur avance après observation de l'obsidienne, du seau d'eau et de la consommation de lave. Le briquet sert lorsque les dix positions sont remplies. Le bot attend les six blocs violets puis la dimension Nether et un point de retour.

Lorsqu'une poche est couverte, le bot vérifie l'accès à pied. Il peut aussi chercher un escalier rectiligne de 32 marches maximum entre une rive exploitable et un chantier en surface. Le bot évalue aussi les sources en diagonale. Ce parcours expérimental est limité aux blocs déjà chargés. Le test isolé décrit dans [ESSAIS.md](ESSAIS.md) accepte l'option `-Enterre` pour placer le bassin sous terre.

## Limites

Une impasse, la faim, une menace persistante, l'usure de la pioche ou l'absence de rive exploitable peuvent interrompre la course. Le bot ne sait pas rendre praticables tous les reliefs. Les trajets de Baritone restent sans casse ni placement implicites.

La suite expérimentale cherche des indices de forteresse, chasse les Blazes, prévoit le retour, les perles, les yeux et un arc. Deux vols distincts donnent une piste qui doit être vérifiée en découvrant les douze cadres orientés. Le combat a réussi avec un équipement fourni et un accès direct à l'End. Le contrôle de mort exige d'avoir observé le même dragon vivant, puis à zéro point de vie pendant son animation de mort. La course complète depuis une nouvelle sauvegarde sans assistance reste à valider sur une vidéo continue concordant avec le journal.

Les tests unitaires utilisent un moteur de navigation simulé. Ils ne prouvent aucune progression en jeu. Voir le [bilan des essais](ESSAIS.md).
