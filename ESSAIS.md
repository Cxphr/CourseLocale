# État des essais de CourseLocale

## Version 0.4.0

**Essai 10, victoire en Survie normale assistée, hors score.** Monde `DRAGON-938bc60a-7d15-403a-ac64-64984e73c908`. Après une chute à l'essai 09, le bot privilégie le tir à distance et peut viser en cloche. Le test fournit un accès direct à l'End, une armure et une épée en netherite enchantées, un arc Puissance V et Infinité, des flèches, un totem, des perles, une pioche, des blocs, de l'eau et de la nourriture dont 16 pommes dorées. Le scénario ne modifie ni l'End, ni le dragon, ni les cristaux.

| Tick du bot | Observation dans le journal |
| --- | --- |
| 860 | Dragon vivant à 200 PV, identifiant `9631dca3-1658-415e-a586-3112cce63bd4` |
| 1950 | Dix cristaux chargés |
| 6871 | Aucun cristal restant en vue |
| 9218 | Dragon à 0 PV, joueur à 20 PV |
| 9387 | Même dragon à 0 PV après 170 ticks d'animation de mort, arrêt du bot |

Le serveur a annoncé « Free the End » à 00 h 10 min 36 s. Les preuves locales se trouvent dans `../Preuves-0.4/`. Voir la vidéo continue et le journal `HORS-SCORE-10-dragon`, l'extrait de 35 secondes `HORS-SCORE-final.mp4` et les lignes de confirmation `HORS-SCORE-serveur.txt`. Le trajet naturel jusqu'à l'End et le générique restent hors de cet essai.

## Version 0.3.0

**Départ naturel 04** — `Course-a48d923d-1fad-43db-b56a-90685b2cff28`. Voir `04-repli.mp4` et `04-repli.log`. Les deux seaux sont confirmés aux ticks 7523 et 7533, l'épée au tick 7543 et l'eau est prélevée au tick 7894. Les bassins couverts rencontrés n'avaient pas de rive plane accessible selon les critères utilisés. Le joueur a fui un Creeper au tick 14930, attendu 45 ticks de calme puis repris le même cap et rencontré à nouveau un Creeper. Un coup d'épée contre un zombie a été tenté au tick 15538. Arrêt automatique pour immobilité au tick 15582. Depuis, la direction de recherche change après une menace et la fuite peut longer la rive. Cette dernière correction doit encore être vérifiée en partie naturelle.

**Portail coulé et traversé sur terrain préparé, hors score** — `FIXTURE-17f8fcc0-6451-4f91-99c1-60c8231fe141`. Le profil de test fournit une rive, des sources d'eau et de lave, deux seaux vides, un briquet, une pioche et 40 blocs de roche. Le joueur reste en mode Survie. Le test ne fournit aucune obsidienne. Le mur est confirmé au tick 802 et les marches sont retirées avant le tick 977. Le compteur passe de 1 à 10 entre les ticks 1059 et 1678. Au tick 1682, le portail est actif. Au tick 1969 le client observe le Nether et mémorise le retour en (8, 87, 5). Le test s'arrête volontairement au tick suivant.

La vidéo `HORS-SCORE-portail-nether.mp4` montre le portail allumé à 02:43 et le succès « We Need to Go Deeper » à 02:58. Le journal associé est `HORS-SCORE-portail-nether.log`. Cette validation isolée et la meilleure partie naturelle sont deux mondes indépendants. Aucune victoire contre le dragon n'a été observée.

**Meilleur départ naturel vérifié, essai 03** — `Course-121b7247-f45a-429f-b68e-d85cc63eb3ca`, commit `d8f752b`. La vidéo continue `03-deux-seaux.mp4` et le journal `03-deux-seaux.log` viennent du même monde. Le départ est en Survie normale, inventaire vide, sans commandes et sans coffre bonus.

| Tick | Observation |
| --- | --- |
| 367 | Bail accordé |
| 1235 | Pioche en bois dans l'inventaire |
| 2737 et 2747 | Deux pioches en pierre puis le four |
| 5205 et 5230 | Sept fers bruts dans le four, cinq planches chargées, four allumé |
| 6614 | Sept lingots récupérés |
| 8305 et 8314 | Silex après 16 poses de gravier, puis briquet |
| 8580 et 8590 | Premier et second seaux confirmés séparément |
| 8600 et 8602 | Épée en pierre et retour à la surface |
| 9048 et 9067 | Prélèvement de l'eau puis inventaire avec un seau d'eau et un seau vide |
| 15674 | Repli nocturne |
| 16652 | Arrêt pour danger critique. La vidéo montre ensuite la mort face à un zombie à 14:52. |

Cette partie n'a pas produit d'obsidienne. Le bot écartait les bassins couverts et continuait le repli avec un seau en main. Depuis cet essai, une rive souterraine peut être retenue si un chemin sec est trouvé dans les chunks chargés. Le repli autorise le sprint et un coup d'épée au contact contre un zombie, un squelette ou une araignée. Les Creepers restent prioritaires pour la fuite.

**Départ naturel 01** — `Course-bc8825b7-afa1-421d-bf0e-1598a75f3d60`. Le fichier `01-sept-lingots.log` confirme l'inventaire vide au tick 411, l'établi au tick 1016, les deux pioches aux ticks 1046 et 2045 et sept fers bruts au tick 4250. Le four reçoit les sept minerais au tick 4473. Le combustible est accepté au tick 4498. Les sept lingots apparaissent dans le sac au tick 5881 et dans la barre rapide à 06:34 sur `01-sept-lingots.mp4`. Le bot s'arrête au tick 6084 en cherchant du gravier dans une impasse. Une correction ultérieure prévoit un retour à une bifurcation déjà visitée.

**Départ naturel 02** — `Course-d1f22927-f149-4f41-879e-1fde017ca971`. Le premier trajet bloqué est suivi d'un changement de destination puis de la récolte d'un chêne. Sept fers bruts sont confirmés au tick 6758 et sept lingots au tick 8215. Au tick 8577, la pioche en pierre a disparu et la pioche en bois reste inutilisée. Le délai du briquet expire au tick 12422. Voir `02-usure-pioche.log` et `02-usure-pioche.mp4`. Ce cas a motivé la fabrication d'une seconde pioche en pierre, le ramassage anticipé du gravier, le recours à la pioche en bois et une détection d'immobilité.

**Coulée sur terrain préparé, hors score** — `FIXTURE-ee198a63-4096-4d6e-ae22-e35075a64ae2`. Le test fournit deux seaux vides, une pioche, un briquet, 40 blocs de roche, une rive plane et les deux liquides. Aucune obsidienne n'est fournie. Le bot monte le mur et les marches, reprend les marches et coule les dix blocs. Les fichiers `HORS-SCORE-coulee.log` et `HORS-SCORE-coulee.mp4` montrent le dixième bloc au tick 2195, le portail actif au tick 2202 et l'entrée dans le portail au tick 2215. Le serveur a enregistré « We Need to Go Deeper ». Le délai a expiré au tick 2503, avant confirmation de la dimension côté client. Le délai de passage est ensuite passé de 300 à 1200 ticks.

Le test isolé se lance depuis le dépôt avec le JDK, les dépendances et les ressources du client déjà en cache.

```powershell
.\tests\portail\Essai.ps1 -Dossier (Join-Path $env:TEMP ("CourseTest-" + [guid]::NewGuid()))
```

Le script modifie une copie jetable dans un dossier neuf. La préparation du terrain et des objets reste dans `tests/portail`. Le script de la version 0.3.0 remplace celui de la version précédente.

## Version 0.2.0 (historique, à reproduire avec le tag v0.2.0)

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
