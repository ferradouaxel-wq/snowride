package snowride.algo;

import snowride.modele.*;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.PriorityQueue;
import java.util.function.Predicate;

/**
 * Plus courts chemins de Dijkstra avec un tas binaire ({@link PriorityQueue}, suppression paresseuse) :
 * P1 (le plus rapide), P2 (sous contraintes, critère au choix) et P5 (service le plus proche).
 *
 * <p>Les durées sont positives, donc un point sorti du tas a sa valeur définitive. Pour « le moins de remontées »
 * ou « la plus courte distance », on compare le couple (critère, durée) dans l'ordre lexicographique :
 * les deux composantes sont positives, l'ordre reste compatible avec Dijkstra.
 * Complexité : O((n + m) log n).
 */
public class Dijkstra {
    private static final double EPS = 1e-9;

    private final Graphe g;
    private final ParametresDuree parametres;
    private final NiveauSkieur niveau;

    /** Crée une recherche dans le graphe g, pour un skieur de ce niveau. */
    public Dijkstra(Graphe g, ParametresDuree parametres, NiveauSkieur niveau) {
        this.g = g;
        this.parametres = parametres;
        this.niveau = niveau;
    }

    /** Arborescence des plus courts chemins calculée depuis un point. */
    public final class Arbre {
        private final Point depart;
        private final double[] cle;
        private final double[] duree;
        private final Liaison[] arrivee;
        private Point atteint;

        private Arbre(Point depart) {
            this.depart = depart;
            int n = g.nbSommets();
            cle = new double[n];
            duree = new double[n];
            arrivee = new Liaison[n];
            Arrays.fill(cle, Double.POSITIVE_INFINITY);
            Arrays.fill(duree, Double.POSITIVE_INFINITY);
        }

        /** Durée du meilleur chemin vers p (infinie si p n'est pas atteint). */
        public double duree(Point p) { return duree[p.getIndice()]; }

        /** Vrai si p est atteint. */
        public boolean atteint(Point p) { return duree[p.getIndice()] < Double.POSITIVE_INFINITY; }

        /** Premier point cible sorti du tas (recherche avec arrêt), ou null. */
        public Point getAtteint() { return atteint; }

        /** Itinéraire vers p, ou null si p n'est pas atteint. */
        public Itineraire itineraire(Point p) {
            if (!atteint(p)) return null;
            LinkedList<Liaison> l = new LinkedList<>();
            for (int v = p.getIndice(); v != depart.getIndice(); v = arrivee[v].getOrigine().getIndice())
                l.addFirst(arrivee[v]);
            return new Itineraire(depart, l, duree(p));
        }
    }

    /** Point en attente dans le tas, avec sa valeur au moment de l'ajout. */
    private record Entree(double cle, double duree, int sommet) { }

    /** Coût d'une liaison de durée d pour le critère c. */
    private static double cle(Liaison l, Critere c, double d) {
        return switch (c) {
            case DUREE -> d;
            case REMONTEES -> l instanceof Remontee ? 1 : 0;
            case DISTANCE -> l.getLongueur();
        };
    }

    /** Compare (critère, durée) : la durée départage les critères égaux. */
    private static int comparer(double c1, double d1, double c2, double d2) {
        if (Math.abs(c1 - c2) > EPS) return Double.compare(c1, c2);
        return Math.abs(d1 - d2) > EPS ? Double.compare(d1, d2) : 0;
    }

    /**
     * Arborescence des plus courts chemins depuis s dans le graphe partiel du filtre, pour le critère c (à égalité, la
     * durée départage). S'arrête dès qu'un point qui vérifie « arret » sort du tas (null : pas d'arrêt).
     */
    public Arbre depuis(Point s, FiltreLiaison filtre, Critere c, Predicate<Point> arret) {
        Arbre a = new Arbre(s);
        int i0 = s.getIndice();
        a.cle[i0] = 0;
        a.duree[i0] = 0;
        PriorityQueue<Entree> tas = new PriorityQueue<>((x, y) -> comparer(x.cle, x.duree, y.cle, y.duree));
        tas.add(new Entree(0, 0, i0));
        while (!tas.isEmpty()) {
            Entree e = tas.poll();
            int u = e.sommet;
            if (comparer(e.cle, e.duree, a.cle[u], a.duree[u]) > 0) continue;   // entrée périmée
            if (arret != null && arret.test(g.sommet(u))) { a.atteint = g.sommet(u); break; }
            for (Liaison l : g.successeurs(u)) {
                if (!filtre.accepte(l)) continue;
                int v = l.getExtremite().getIndice();
                double dl = l.duree(niveau, parametres);
                double nc = a.cle[u] + cle(l, c, dl), nd = a.duree[u] + dl;
                if (comparer(nc, nd, a.cle[v], a.duree[v]) < 0) {
                    a.cle[v] = nc;
                    a.duree[v] = nd;
                    a.arrivee[v] = l;
                    tas.add(new Entree(nc, nd, v));
                }
            }
        }
        return a;
    }

    /** P1 / P2 : meilleur itinéraire de s à t selon le critère c, ou null s'il n'en existe aucun. */
    public Itineraire plusCourtChemin(Point s, Point t, FiltreLiaison filtre, Critere c) {
        return depuis(s, filtre, c, p -> p == t).itineraire(t);
    }

    /** P5 : itinéraire le plus rapide vers le point le plus proche qui vérifie le test « cible », ou null (Dijkstra multi-cibles). */
    public Itineraire plusProche(Point s, Predicate<Point> cible, FiltreLiaison filtre) {
        Arbre a = depuis(s, filtre, Critere.DUREE, cible);
        return a.getAtteint() == null ? null : a.itineraire(a.getAtteint());
    }

    /**
     * Durée du plus court chemin de chaque point vers t (infinie si t est inaccessible) : Dijkstra sur les prédécesseurs,
     * sans construire le graphe inverse. Sert à élaguer la recherche de parcours de glisse.
     */
    public double[] dureesVers(Point t, FiltreLiaison filtre) {
        double[] d = new double[g.nbSommets()];
        Arrays.fill(d, Double.POSITIVE_INFINITY);
        d[t.getIndice()] = 0;
        PriorityQueue<double[]> tas = new PriorityQueue<>((x, y) -> Double.compare(x[0], y[0]));
        tas.add(new double[]{0, t.getIndice()});
        while (!tas.isEmpty()) {
            double[] e = tas.poll();
            int v = (int) e[1];
            if (e[0] > d[v]) continue;
            for (Liaison l : g.predecesseurs(v)) {
                if (!filtre.accepte(l)) continue;
                int u = l.getOrigine().getIndice();
                double nd = d[v] + l.duree(niveau, parametres);
                if (nd < d[u] - EPS) { d[u] = nd; tas.add(new double[]{nd, u}); }
            }
        }
        return d;
    }
}
