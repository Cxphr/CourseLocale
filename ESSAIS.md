# État des essais de CourseLocale 0.1.0

Le meilleur essai est le quatrième départ naturel du 21 décembre 2026. Il s'est terminé au premier lingot. Aucun essai n'a vaincu le dragon.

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
