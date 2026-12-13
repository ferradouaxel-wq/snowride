package snowride.algo;

import snowride.modele.Graphe;
import snowride.modele.Liaison;
import snowride.modele.Point;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * P4 : accessibilité par parcours en largeur (BFS), en O(n + m).
 * Desc(s) se calcule sur les successeurs, Asc(s) sur les prédécesseurs (sans construire le graphe inverse).
 */
public final class ParcoursLargeur {

    private ParcoursLargeur() { }

    /** Desc(s) : les points accessibles depuis s (s compris), dans l'ordre du fichier. */
    public static Set<Point> descendants(Graphe g, Point s, FiltreLiaison filtre) {
        return bfs(g, s, filtre, true, null);
    }

    /** Asc(s) : les points depuis lesquels on peut rejoindre s. */
    public static Set<Point> ascendants(Graphe g, Point s, FiltreLiaison filtre) {
        return bfs(g, s, filtre, false, null);
    }

    /**
     * Arcs critiques : liaisons dont la fermeture réduit Desc(s). Seuls les arcs de l'arborescence du BFS peuvent
     * réduire Desc(s) (retirer un autre arc laisse l'arborescence intacte) : on ne teste que ces n - 1 arcs,
     * d'où O(n·(n + m)) au lieu de O(m·(n + m)).
     */
    public static List<Liaison> arcsCritiques(Graphe g, Point s, FiltreLiaison filtre) {
        List<Liaison> arbre = new ArrayList<>();
        int avant = bfs(g, s, filtre, true, arbre).size();
        List<Liaison> critiques = new ArrayList<>();
        for (Liaison a : arbre)
            if (descendants(g, s, filtre.sauf(a)).size() < avant) critiques.add(a);
        return critiques;
    }

    /** BFS en avant (successeurs) ou en arrière (prédécesseurs) ; remplit l'arborescence si elle est donnée. */
    private static Set<Point> bfs(Graphe g, Point s, FiltreLiaison filtre, boolean avant, List<Liaison> arbre) {
        boolean[] vu = new boolean[g.nbSommets()];
        ArrayDeque<Integer> file = new ArrayDeque<>(List.of(s.getIndice()));
        vu[s.getIndice()] = true;
        while (!file.isEmpty()) {
            int u = file.poll();
            for (Liaison l : avant ? g.successeurs(u) : g.predecesseurs(u)) {
                int v = (avant ? l.getExtremite() : l.getOrigine()).getIndice();
                if (vu[v] || !filtre.accepte(l)) continue;
                vu[v] = true;
                file.add(v);
                if (arbre != null) arbre.add(l);
            }
        }
        Set<Point> atteints = new LinkedHashSet<>();
        for (int i = 0; i < vu.length; i++) if (vu[i]) atteints.add(g.sommet(i));
        return atteints;
    }
}
