# Passages retirés du livrable 2 — à réutiliser au rendu 3

Retirés de la v3 du livrable 2 (version courte) le 22/11/2026. Le rendu 3 demande : algorithmes retenus avec justification et complexités, formats de fichiers, diagramme orienté implémentation.

## Algorithmes : comparaison complète (complexités, avantages et limites)

Numérotation des problèmes de la v2 (P1 = état du domaine ; dans la v3, P2 → P1, P3 → P2, etc.).

| Problème | Algorithmes envisagés | Complexité | Avantages et limites | Piste retenue |
| --- | --- | --- | --- | --- |
| P2, P3, P6 plus court chemin | BFS ; Dijkstra ; Bellman-Ford ; A* | O(n + m) ; O((n + m) log n) avec un tas ; O(n·m) ; selon l'heuristique | BFS ne minimise que le nombre d'arcs. Dijkstra exige des poids positifs, ce qui est notre cas. Bellman-Ford accepte des poids négatifs, inutiles ici. Pour A*, une bonne heuristique est difficile à trouver à cause des remontées. | Dijkstra |
| P3 nombre de remontées | BFS 0-1 ; Dijkstra avec des poids (remontées, durée) comparés dans l'ordre | O(n + m) ; O((n + m) log n) | Le second réutilise le même code et départage les égalités par la durée. | Dijkstra lexicographique |
| P4 parcours | Exploration en profondeur bornée avec élagage ; glouton ; recherche locale | Exponentielle ; faible ; selon les réglages | L'exploration bornée est exacte mais coûteuse ; le glouton est rapide mais pas optimal. | Profondeur bornée, et glouton si le domaine est grand |
| P5 accessibilité | BFS ou DFS ; parcours du graphe inverse pour Asc ; Tarjan ou Kosaraju pour les composantes fortement connexes | O(n + m) chacun ; O(m·(n + m)) pour tester chaque arc critique | Simple et exact ; les arbres de dominateurs (Lengauer-Tarjan) trouvent les arcs critiques plus vite, mais sont bien plus complexes. | BFS, et recalcul pour chaque fermeture |
| P7 multicritère | Somme pondérée + Dijkstra ; algorithme de Martins (étiquettes multicritères) ; ε-contrainte | O((n + m) log n) ; exponentielle dans le pire cas ; plusieurs Dijkstra | La somme pondérée rate certains compromis ; Martins donne tout le front de Pareto, ce qui reste raisonnable sur nos tailles de domaine. | ε-contrainte pour (durée, niveau) ; Martins pour deux critères additifs |

## Contraintes à vérifier au chargement d'un domaine

- Les noms des points, des pistes et des remontées sont uniques dans un domaine.
- Une liaison relie deux points différents qui existent dans le domaine, et sa longueur est strictement positive.
- Un tronçon descend (altitude de l'origine > altitude de l'extrémité) ; une remontée monte.
- Les tronçons d'une piste se suivent : l'extrémité de l'un est l'origine du suivant.
- Chaque borne et chaque service est rattaché à un point existant ; le domaine est faiblement connexe (sinon, un avertissement).

## Propriétés du graphe (tableau complet)

| Propriété | Dans SnowRide | Ce qu'on peut en tirer |
| --- | --- | --- |
| Orienté | Toujours | Desc(x) et Asc(x) sont différents : on peut descendre vers un point sans pouvoir en repartir. |
| Multigraphe | Arcs parallèles possibles (T4 et T5 de D vers E) | Un chemin s'écrit comme une suite d'arcs, pas de sommets (conclusion de l'activité 8). |
| Valué, avec plusieurs valuations | Durée, longueur, dénivelé, nombre de remontées | Le critère choisi par l'usager fixe la valuation utilisée ; toutes sont positives ou nulles. |
| Pistes sans circuit | L'altitude baisse strictement le long d'un tronçon | Le graphe partiel des pistes est acyclique : tout circuit contient au moins une remontée (ou une liaison piétonne), et une descente se termine toujours. |
| Pas forcément fortement connexe | Pour un niveau donné, certains points n'ont aucune descente autorisée (D pour un niveau bleu) | Il faut vérifier qu'on peut repartir d'un point avant de le proposer comme arrivée. |
| Faiblement connexe attendu | Un domaine forme un seul bloc | Avertissement au chargement sinon (méthode du chapitre 4, partie 3). |
| Peu dense | Quelques liaisons par point : m est de l'ordre de n | À prendre en compte pour choisir la représentation au rendu 3. |
| Graphe partiel praticable | Une fermeture retire des arcs, jamais des sommets | Les recherches travaillent sur G_ouv, le graphe partiel des arcs praticables. |

## Modèles écartés (tableau complet)

| Autre modèle possible | Pourquoi nous l'avons écarté |
| --- | --- |
| Les pistes comme sommets, et un arc quand on peut enchaîner deux pistes | On perd les croisements au milieu d'une piste et la durée de chaque portion ; les remontées deviennent difficiles à représenter et à fermer. |
| Un graphe non orienté | Faux pour le domaine : une piste ne se remonte pas et une remontée ne se descend pas (Q3). |
| Une piste = un seul arc de son départ à son arrivée | On ne pourrait pas rejoindre ou quitter une piste à un croisement. Nous gardons la piste comme entité, mais découpée en tronçons (Q2). |
| Un graphe simple (au plus un arc par couple de points) | Deux pistes peuvent relier les deux mêmes points (Le Couloir et Le Pic dans l'exemple) : le graphe est un multigraphe, et chaque arc doit avoir sa propre identité. |

## Hypothèses retirées

| # | Question | Hypothèse retenue |
| --- | --- | --- |
| Q20 | Une remontée peut-elle avoir une gare intermédiaire ? | Non : une gare de départ, une gare d'arrivée. Sinon, on la décrit comme deux remontées. |
| Q22 | Le temps passé à un croisement compte-t-il ? | Non : seules les liaisons ont une durée. |
| Q23 | Plusieurs bornes ou services peuvent-ils être au même point ? | Oui (cardinalité 0..* côté Borne et Service). |

## Exemples retirés

- Exemple : de D vers A avec un niveau maximal rouge, T5 → T6 → T3 (23,6 min). Avec un niveau maximal bleu, D n'a plus d'arc sortant : on peut y monter mais pas en redescendre, l'application doit le signaler.
- Exemple : depuis E, le poste de secours de A (17,6 min) est plus proche que celui de D (19,9 min), pourtant 300 m plus haut.
- Quelques compromis à comparer. Ex. : de D vers A, T4 → T6 → T3 (23,0 min, noire) et T5 → T6 → T3 (23,6 min, rouge) sont non dominés.
- P1 (état du domaine) : Lister les pistes et remontées ouvertes, c'est-à-dire parcourir G_ouv. Ce n'est pas un problème de chemin, mais toutes les recherches s'appuient sur G_ouv. Une piste fermée ferme tous ses tronçons.
