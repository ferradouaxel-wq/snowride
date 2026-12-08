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

    /**
     * @param g      graphe
     * @param s      point de départ
     * @param filtre graphe partiel
     * @return Desc(s) : les points accessibles depuis s (s compris), dans l'ordre du fichier
     */
    public static Set<Point> descendants(Graphe g, Point s, FiltreLiaison filtre) {
        return points(g, bfs(g, s, filtre, true, null));
    }

    /**
     * @param g      graphe
     * @param s      point d'arrivée
     * @param filtre graphe partiel
     * @return Asc(s) : les points depuis lesquels on peut rejoindre s
     */
    public static Set<Point> ascendants(Graphe g, Point s, FiltreLiaison filtre) {
        return points(g, bfs(g, s, filtre, false, null));
    }

    /**
     * @param g      graphe
     * @param s      point
     * @param filtre graphe partiel
     * @return la composante fortement connexe de s : Desc(s) ∩ Asc(s)
     */
    public static Set<Point> composanteFortementConnexe(Graphe g, Point s, FiltreLiaison filtre) {
        Set<Point> c = descendants(g, s, filtre);
        c.retainAll(ascendants(g, s, filtre));
        return c;
    }

    /**
     * Arcs critiques : liaisons dont la fermeture réduit Desc(s). Seuls les arcs de l'arborescence du BFS
     * peuvent réduire Desc(s) (retirer un autre arc laisse l'arborescence intacte) : on ne teste que ces
     * n - 1 arcs, d'où O(n·(n + m)) au lieu de O(m·(n + m)).
     *
     * @param g      graphe
     * @param s      point de départ
     * @param filtre graphe partiel
     * @return les arcs critiques, dans l'ordre de l'arborescence
     */
    public static List<Liaison> arcsCritiques(Graphe g, Point s, FiltreLiaison filtre) {
        List<Liaison> arbre = new ArrayList<>();
        int avant = compter(bfs(g, s, filtre, true, arbre));
        List<Liaison> critiques = new ArrayList<>();
        for (Liaison a : arbre)
            if (compter(bfs(g, s, filtre.sauf(a), true, null)) < avant) critiques.add(a);
        return critiques;
    }

    /** BFS en avant (successeurs) ou en arrière (prédécesseurs) ; remplit l'arborescence si demandé. */
    private static boolean[] bfs(Graphe g, Point s, FiltreLiaison filtre, boolean avant, List<Liaison> arbre) {
        boolean[] vu = new boolean[g.nbSommets()];
        ArrayDeque<Integer> file = new ArrayDeque<>();
        vu[s.getIndice()] = true;
        file.add(s.getIndice());
        while (!file.isEmpty()) {
            int u = file.poll();
            for (Liaison l : avant ? g.successeurs(u) : g.predecesseurs(u)) {
                if (!filtre.accepte(l)) continue;
                int v = (avant ? l.getExtremite() : l.getOrigine()).getIndice();
                if (vu[v]) continue;
                vu[v] = true;
                file.add(v);
                if (arbre != null) arbre.add(l);
            }
        }
        return vu;
    }

    private static Set<Point> points(Graphe g, boolean[] vu) {
        Set<Point> s = new LinkedHashSet<>();
        for (int i = 0; i < vu.length; i++) if (vu[i]) s.add(g.sommet(i));
        return s;
    }

    private static int compter(boolean[] vu) {
        int n = 0;
        for (boolean b : vu) if (b) n++;
        return n;
    }
}
