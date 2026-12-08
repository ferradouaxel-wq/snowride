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
    private boolean[] cote;
    private boolean illimite;

    /** @param g graphe ; les capacités sont lues sur les liaisons au moment du calcul */
    public FlotMaximal(Graphe g) { this.g = g; }

    /**
     * @param sources points de départ des skieurs (pieds de station)
     * @param puits   points à atteindre (ceux d'une zone)
     * @return le nombre maximal de skieurs par heure, ou {@link Liaison#CAPACITE_INFINIE} si un chemin
     * sans remontée relie une source à un puits
     */
    public long calculer(Collection<Point> sources, Collection<Point> puits) {
        int n = g.nbSommets(), s = n, t = n + 1;
        adj = new ArrayList<>();
        for (int i = 0; i < n + 2; i++) adj.add(new ArrayList<>());
        for (Point p : sources) ajouter(s, p.getIndice(), Liaison.CAPACITE_INFINIE, null);
        for (Point p : puits) ajouter(p.getIndice(), t, Liaison.CAPACITE_INFINIE, null);
        for (int u = 0; u < n; u++)
            for (Liaison l : g.successeurs(u)) {
                long c = l.capacite();
                if (c > 0) ajouter(u, l.getExtremite().getIndice(), c, l);
            }
        illimite = false;
        long total = 0;
        while (true) {
            Arc[] par = new Arc[n + 2];
            boolean[] vu = new boolean[n + 2];
            ArrayDeque<Integer> file = new ArrayDeque<>();
            file.add(s);
            vu[s] = true;
            while (!file.isEmpty() && !vu[t]) {
                int u = file.poll();
                for (Arc e : adj.get(u))
                    if (!vu[e.vers] && e.residuel() > 0) { vu[e.vers] = true; par[e.vers] = e; file.add(e.vers); }
            }
            if (!vu[t]) break;
            long goulot = Long.MAX_VALUE;
            for (int v = t; v != s; v = par[v].inverse.vers) goulot = Math.min(goulot, par[v].residuel());
            if (goulot >= Liaison.CAPACITE_INFINIE) { illimite = true; total = Liaison.CAPACITE_INFINIE; break; }
            for (int v = t; v != s; v = par[v].inverse.vers) { par[v].flot += goulot; par[v].inverse.flot -= goulot; }
            total += goulot;
        }
        // côté source de la coupe : sommets encore atteignables dans le graphe résiduel
        cote = new boolean[n + 2];
        ArrayDeque<Integer> file = new ArrayDeque<>();
        file.add(s);
        cote[s] = true;
        while (!file.isEmpty()) {
            int u = file.poll();
            for (Arc e : adj.get(u)) if (!cote[e.vers] && e.residuel() > 0) { cote[e.vers] = true; file.add(e.vers); }
        }
        return total;
    }

    /** @return vrai si le dernier flot calculé est illimité (accès sans remontée) */
    public boolean estIllimite() { return illimite; }

    /**
     * @return les remontées de la coupe minimale du dernier calcul (les goulots), triées par identifiant ;
     * vide si le flot est illimité ou nul faute de remontée ouverte
     */
    public List<Remontee> coupeMinimale() {
        if (adj == null) throw new IllegalStateException("appeler calculer() d'abord");
        List<Remontee> l = new ArrayList<>();
        if (illimite) return l;
        for (int u = 0; u < adj.size(); u++)
            if (cote[u])
                for (Arc e : adj.get(u))
                    if (e.liaison instanceof Remontee r && e.capacite > 0 && !cote[e.vers]) l.add(r);
        l.sort(Comparator.comparingInt((Remontee r) -> r.getId().length()).thenComparing(Remontee::getId));
        return l;
    }

    private void ajouter(int u, int v, long cap, Liaison l) {
        Arc e = new Arc(v, cap, l), r = new Arc(u, 0, null);
        e.inverse = r;
        r.inverse = e;
        adj.get(u).add(e);
        adj.get(v).add(r);
    }
}
