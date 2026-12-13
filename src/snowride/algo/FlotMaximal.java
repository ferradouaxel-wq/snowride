package snowride.algo;

import snowride.modele.Graphe;
import snowride.modele.Liaison;
import snowride.modele.Point;
import snowride.modele.Remontee;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * P7 : flot maximal d'Edmonds-Karp et coupe minimale.
 *
 * <p>Le domaine devient un réseau de transport : la capacité d'une remontée est son débit, celle d'une piste
 * ou d'une liaison piétonne est infinie ({@link Liaison#capacite()}). Une super-source alimente les points de
 * départ ; un super-puits reçoit les points d'arrivée. Chaque augmentation suit un plus court chemin (en nombre
 * d'arcs) du graphe résiduel, trouvé par BFS : O(n·m²). D'après le théorème flot max / coupe min, le flot
 * maximal est égal à la capacité d'une coupe minimale ; ses remontées sont les goulots.
 */
public class FlotMaximal {

    /** Arc du réseau, avec son arc inverse (qui permet d'annuler du flot). */
    private static final class Arc {
        final int vers;
        final long capacite;
        final Liaison liaison;
        long flot;
        Arc inverse;

        Arc(int vers, long capacite, Liaison liaison) {
            this.vers = vers;
            this.capacite = capacite;
            this.liaison = liaison;
        }

        long residuel() { return capacite - flot; }
    }

    private final Graphe g;
    private List<List<Arc>> adj;
    private boolean[] vu;      // sommets atteints par le dernier BFS : le côté source de la coupe
    private boolean illimite;

    /** Crée le calcul ; les capacités sont lues sur les liaisons à chaque appel de {@link #calculer}. */
    public FlotMaximal(Graphe g) { this.g = g; }

    /**
     * Nombre maximal de skieurs par heure des sources (pieds de station) vers les puits (points d'une zone), ou
     * {@link Liaison#CAPACITE_INFINIE} si un chemin sans remontée les relie.
     */
    public long calculer(Collection<Point> sources, Collection<Point> puits) {
        int n = g.nbSommets(), s = n, t = n + 1;
        adj = new ArrayList<>();
        for (int i = 0; i < n + 2; i++) adj.add(new ArrayList<>());
        for (Point p : sources) ajouter(s, p.getIndice(), Liaison.CAPACITE_INFINIE, null);
        for (Point p : puits) ajouter(p.getIndice(), t, Liaison.CAPACITE_INFINIE, null);
        for (int u = 0; u < n; u++)
            for (Liaison l : g.successeurs(u))
                if (l.capacite() > 0) ajouter(u, l.getExtremite().getIndice(), l.capacite(), l);
        illimite = false;
        long total = 0;
        for (Arc[] par = bfs(s, t); vu[t]; par = bfs(s, t)) {
            long goulot = Long.MAX_VALUE;
            for (int v = t; v != s; v = par[v].inverse.vers) goulot = Math.min(goulot, par[v].residuel());
            if (goulot >= Liaison.CAPACITE_INFINIE) { illimite = true; return Liaison.CAPACITE_INFINIE; }
            for (int v = t; v != s; v = par[v].inverse.vers) { par[v].flot += goulot; par[v].inverse.flot -= goulot; }
            total += goulot;
        }
        return total;
    }

    /** BFS dans le graphe résiduel, de s jusqu'à t : remplit {@link #vu} et renvoie l'arc d'arrivée de chaque sommet. */
    private Arc[] bfs(int s, int t) {
        Arc[] par = new Arc[adj.size()];
        vu = new boolean[adj.size()];
        ArrayDeque<Integer> file = new ArrayDeque<>(List.of(s));
        vu[s] = true;
        while (!file.isEmpty() && !vu[t])
            for (Arc e : adj.get(file.poll()))
                if (!vu[e.vers] && e.residuel() > 0) { vu[e.vers] = true; par[e.vers] = e; file.add(e.vers); }
        return par;
    }

    /**
     * Remontées de la coupe minimale du dernier calcul (les goulots), triées par identifiant : elles partent d'un
     * sommet encore atteint par le dernier BFS et arrivent à un sommet non atteint. Vide si le flot est illimité.
     */
    public List<Remontee> coupeMinimale() {
        List<Remontee> l = new ArrayList<>();
        if (illimite) return l;
        for (int u = 0; u < adj.size(); u++)
            if (vu[u])
                for (Arc e : adj.get(u)) if (e.liaison instanceof Remontee r && !vu[e.vers]) l.add(r);
        l.sort(Comparator.comparingInt((Remontee r) -> r.getId().length()).thenComparing(Remontee::getId));
        return l;
    }

    private void ajouter(int u, int v, long capacite, Liaison l) {
        Arc e = new Arc(v, capacite, l), r = new Arc(u, 0, null);
        e.inverse = r;
        r.inverse = e;
        adj.get(u).add(e);
        adj.get(v).add(r);
    }
}
