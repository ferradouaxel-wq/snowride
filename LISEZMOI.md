# SnowRide

Projet de théorie des graphes, ECE ING2 : gestion d'un domaine skiable par un graphe orienté (Java 17, console ou fenêtre, MVC).
Équipe : Ferradou Axel, Bourdin Rudy, Luigi Jean.

## Lancer le programme

```powershell
powershell -ExecutionPolicy Bypass -File lancer.ps1
```

Dans une fenêtre : `lancer.ps1 -fenetre`. Un autre domaine : `lancer.ps1 domaine_lioran.txt -fenetre`. Comptes de test : `admin` / `gestion`, `pisteur` / `pisteur`.

## Lancer les tests (JUnit 5)

```powershell
powershell -ExecutionPolicy Bypass -File tester.ps1
```

Les sorties console des tests fonctionnels sont écrites dans `captures/`.

## IntelliJ

File > Open > ce dossier (le `pom.xml` déclare `src/`, `test/` et JUnit 5). Lancer `snowride.Main`
avec le dossier de travail = la racine du projet. Pour la fenêtre : Run > Edit Configurations > Program arguments = `--fenetre`.

## Organisation

| Dossier | Contenu |
|---|---|
| `src/snowride/modele` | Points, liaisons (tronçons, remontées, passages à pied), pistes, graphe (listes succ/pred), domaine |
| `src/snowride/algo` | Dijkstra (P1, P2, P5), BFS et arcs critiques (P4), parcours de glisse (P3), front de Pareto (P6), flot maximal et goulots (P7) |
| `src/snowride/donnees` | Chargement en deux passes, exceptions, sauvegarde |
| `src/snowride/vue`, `controleur` | Vue console, vue fenêtre (Swing) et contrôleur (sessions usager et gestionnaire) |
| `test/` | Tests JUnit du plan de tests (U, CH, AL, EM, CA, I, F, CL) |
| `donnees/` | Jeux de données D1 à D6, paramètres, comptes |
| `prototype/`, `outils/`, `diagrammes/` | Prototype du rendu 3, import OpenStreetMap, figures |
