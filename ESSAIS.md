# État des essais de CourseLocale

## Version 0.2.0

**Partie naturelle 06, build livré**. Sur le départ `Course-9ed15e24-3977-4803-b3de-105ec537c4dc`, la version finale a récupéré le lingot au tick 3408 et le silex au tick 4923. Le journal contient neuf poses de gravier confirmées. Au tick 4932, le briquet est dans l'inventaire. Il est visible dans la barre rapide à 04:50 du film continu `06-briquet.mp4`. Le bot est ressorti de la mine au tick 5131.

Pour cette recherche, Baritone ne sprinte plus et sa hauteur de chute sans eau est réglée sur un bloc. Les cibles sont filtrées par la hauteur de la surface chargée. La course s'est arrêtée au tick 11334, sans ruine repérée après le budget de 6400 ticks de la phase. Dernier état observé, 20 points de vie et 20 de nourriture. Ce résultat ne prouve ni l'entrée naturelle dans le Nether ni une victoire. Pour rejouer cette version, utiliser le tag `v0.2.0` et le profil de labo du README.

**Partie naturelle 05**. La capture continue `05-briquet.mp4` et `05-briquet.log` correspondent à `Course-e1867f7d-fc9f-4103-b36b-e821dbbd92a5`. Le départ est vierge. Le bot a récolté le bois, posé l'établi, fabriqué les deux pioches puis le four, extrait du fer à (22, 55, −76), récupéré un lingot, cassé du gravier et ramassé le silex. Au tick 3914, le briquet est confirmé. On le voit dans la sixième case de la barre rapide à 04:27. L'ascension a réussi. La recherche de ruine s'est arrêtée au tick 8229, à six points de nourriture, après quatre trajets bloqués dans une cavité. Aucun cadre trouvé sur ce départ.

**Test du portail hors score**. Avant le dernier ajustement des paramètres de marche, le projet de test a utilisé le profil `Fixture-Portail`. Il fournit neuf obsidiennes déjà posées, une dans un coffre et un briquet au joueur. La logique d'interaction de CourseLocale récupère la dixième obsidienne, complète le cadre, allume et vérifie les six blocs du portail puis traverse. Le fichier `HORS-SCORE-portail.log` enregistre la position (1, 71, 0) dans le Nether au tick 770. La capture indique « We Need to Go Deeper ». Ce test ne démontre pas la découverte naturelle d'une ruine, ni une victoire.

Le code de préparation du test reste sous `tests/portail`, hors des sources distribuées dans le mod. Le script demande une destination neuve et prépare une copie temporaire distincte. Après un build du projet principal, avec le JDK indiqué dans le README et les dépendances en cache, on peut reproduire le test ainsi.

```powershell
.\tests\portail\Essai.ps1 -Dossier (Join-Path $env:TEMP ("CourseTest-" + [guid]::NewGuid()))
```

Le build 0.2.0 ajoute trois vérifications de géométrie aux 24 tests précédents. Les essais sont indépendants. Aucun élément du test assisté n'est comptabilisé dans la partie naturelle.

## Version 0.1.0

Le meilleur essai de cette version est le quatrième départ naturel du 21 décembre 2026. Il s'est terminé au premier lingot. Aucun essai n'a vaincu le dragon.

## Partie continue du quatrième départ

Le dossier de preuves contient le film de la fenêtre Minecraft à 8 images par seconde, le journal du mod et un extrait du journal de Fabric. Les heures du journal sont en UTC. Le fichier vidéo commence pendant le lancement du client, avant la création du monde.

| Tick client | Observation |
| --- | --- |
| 81 | Création aléatoire de Course-e85466d1-2fff-4b93-a297-3b48243fd7df |
| 421 | Serveur local non publié, inventaire vide, casse et pose de Baritone désactivées |
| 995 | Quatre bûches de chêne dans le sac |
| 1083 | Établi posé en (-22, 64, 17) |
| 1115 | Pioche en bois dans le sac après fabrication en 3×3 |
| 2526 | Onze blocs de pierre taillée brute (cobblestone) récupérés |
| 2618 et 2629 | Pioche en pierre puis four fabriqués |
| 3286 et 3300 | Minerai retiré en (-13, 58, 22), puis fer brut détenu |
| 3328 et 3336 | Fer brut en entrée, planche de chêne consommée, four allumé |
| 3529 et 3537 | Lingot dans le four puis dans la barre rapide |

À 04:05 du film, on voit le lingot et le progrès « Acquire Hardware ». Le serveur intégré enregistre ce même progrès à 03:31:06 UTC. La partie s'arrête volontairement ici. Aucune reprise ne prolonge cette preuve.

## Échecs précédents

1. Le premier départ a bouclé dans un désert. Le bot changeait de cap après chaque destination atteinte. L'exploration garde maintenant le cap et exclut les zones déjà visitées.
2. Le deuxième départ a atteint huit pierres avant un arrêt manuel. La galerie remplace le creusement autour des pieds. Le bot protège les blocs soutenant son chemin de retour.
3. Dans la taïga, les feuilles et la neige ont empêché la collecte de la quatrième bûche. La limite de temps a interrompu la course. La correction cherche une descente et borne les échecs dans une même zone.

Les premiers arrêts ont aussi produit des erreurs de fermeture du client. La quatrième partie se ferme avec succès. La création des threads de Baritone dépend de la version exacte du JAR.

Les 24 vérifications automatiques incluent la garde, la révocation, l'exploration et le pilote simulé. L'ouverture LAN, la mort et le changement de monde n'ont pas été provoqués dans une partie réelle. Une réussite en jeu ne garantit pas toutes les seeds. Le repli, la gestion de la faim, la nuit et les galeries inondées ne sont pas validés de bout en bout. Le repli utilise les aliments présents dans l'inventaire et la course peut s'interrompre la nuit.
