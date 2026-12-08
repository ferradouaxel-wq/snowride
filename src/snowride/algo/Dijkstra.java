package snowride.algo;

import snowride.modele.Critere;
import snowride.modele.Graphe;
import snowride.modele.Itineraire;
import snowride.modele.Liaison;
import snowride.modele.NiveauSkieur;
import snowride.modele.ParametresDuree;
import snowride.modele.Point;
import snowride.modele.Remontee;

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

    /**
     * @param g          graphe du domaine
     * @param parametres paramètres de durée
     * @param niveau     niveau du skieur
     */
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

        /** @return la durée du meilleur chemin vers p (infinie si p n'est pas atteint) */
        public double duree(Point p) { return duree[p.getIndice()]; }

        /** @return vrai si p est atteint */
        public boolean atteint(Point p) { return duree[p.getIndice()] < Double.POSITIVE_INFINITY; }

        /** @return le premier point cible sorti du tas (recherche avec arrêt), ou null */
        public Point getAtteint() { return atteint; }

        /**
         * @param p point d'arrivée
         * @return l'itinéraire vers p, ou null si p n'est pas atteint
         */
        public Itineraire itineraire(Point p) {
            if (!atteint(p)) return null;
            LinkedList<Liaison> l = new LinkedList<>();
            for (int v = p.getIndice(); v != depart.getIndice(); v = arrivee[v].getOrigine().getIndice())
                l.addFirst(arrivee[v]);
            return new Itineraire(depart, l, duree(p));
        }
    }

    private record Entree(double cle, double duree, int sommet) { }

    private double cle(Liaison l, Critere c, double d) {
        return switch (c) {
            case DUREE -> d;
            case REMONTEES -> l instanceof Remontee ? 1 : 0;
            case DISTANCE -> l.getLongueur();
        };
    }

    private static int comparer(double c1, double d1, double c2, double d2) {
        if (Math.abs(c1 - c2) > EPS) return Double.compare(c1, c2);
        if (Math.abs(d1 - d2) > EPS) return Double.compare(d1, d2);
        return 0;
    }

    /**
     * Calcule l'arborescence des plus courts chemins depuis s.
     *
     * @param s      point de départ
     * @param filtre graphe partiel utilisé
     * @param c      critère optimisé (à égalité, la durée départage)
     * @param arret  arrêt dès qu'un point qui vérifie ce test sort du tas (null : pas d'arrêt)
     * @return l'arborescence obtenue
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

    /**
     * P1 / P2 : meilleur itinéraire de s à t.
     *
     * @param s      départ
     * @param t      arrivée
     * @param filtre graphe partiel (G_ouv ou G_c)
     * @param c      critère
     * @return l'itinéraire, ou null s'il n'en existe aucun
     */
    public Itineraire plusCourtChemin(Point s, Point t, FiltreLiaison filtre, Critere c) {
        return depuis(s, filtre, c, p -> p == t).itineraire(t);
    }

    /**
     * P5 : itinéraire le plus rapide vers le point le plus proche qui vérifie un test (Dijkstra multi-cibles).
     *
     * @param s      départ
     * @param cible  test des points recherchés (par exemple : porte un poste de secours ouvert)
     * @param filtre graphe partiel
     * @return l'itinéraire vers la cible la plus proche, ou null si aucune n'est accessible
     */
    public Itineraire plusProche(Point s, Predicate<Point> cible, FiltreLiaison filtre) {
        Arbre a = depuis(s, filtre, Critere.DUREE, cible);
        return a.getAtteint() == null ? null : a.itineraire(a.getAtteint());
    }

    /**
     * Durée du plus court chemin de chaque point vers t (Dijkstra sur les prédécesseurs, sans construire
     * le graphe inverse). Sert à élaguer la recherche de parcours de glisse.
     *
     * @param t      point d'arrivée
     * @param filtre graphe partiel
     * @return tableau indexé par l'indice des points (infini si t est inaccessible depuis ce point)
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
