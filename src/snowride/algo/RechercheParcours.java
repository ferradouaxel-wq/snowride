package snowride.algo;

import snowride.modele.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * P3 : meilleur parcours de glisse de durée limitée, par une recherche en profondeur bornée avec élagage
 * (séparation et évaluation).
 *
 * <p>Un parcours est meilleur s'il emprunte plus de pistes différentes ; à égalité, s'il descend plus de
 * dénivelé ; puis s'il est plus court. On prolonge un chemin tant que sa durée, augmentée de la durée minimale
 * du retour au départ, reste inférieure ou égale à la durée maximale. Le problème est proche de
 * l'« orienteering problem », NP-difficile : au-delà d'un nombre d'étapes fixé, on garde le meilleur parcours
 * trouvé et {@link #estTronquee()} le signale. Complexité au pire O(d^k) (d degré sortant, k longueur).
 */
public class RechercheParcours {
    /** Nombre maximal d'arcs essayés avant d'arrêter la recherche. */
    public static final long LIMITE_ETAPES = 3_000_000L;

    private final Graphe g;
    private final ParametresDuree parametres;
    private final NiveauSkieur niveau;

    // état de la recherche en cours
    private FiltreLiaison filtre;
    private double dureeMax;
    private boolean retour;
    private Point depart;
    private double[] retourMin;
    private final List<Liaison> chemin = new ArrayList<>();
    private final Map<Piste, Integer> usages = new HashMap<>();
    private List<Liaison> meilleur;
    private int meilleurPistes;
    private int meilleurDenivele;
    private double meilleureDuree;
    private long etapes;
    private boolean tronquee;

    /** Crée une recherche dans le graphe g, pour un skieur de ce niveau. */
    public RechercheParcours(Graphe g, ParametresDuree parametres, NiveauSkieur niveau) {
        this.g = g;
        this.parametres = parametres;
        this.niveau = niveau;
    }

    /**
     * Meilleur parcours depuis s (au moins une descente) selon les critères : préférences, durée maximale, retour au départ.
     * Renvoie null s'il n'y en a aucun.
     */
    public ParcoursDeGlisse meilleurParcours(Point s, CriteresRecherche criteres) {
        filtre = FiltreLiaison.selon(criteres);
        dureeMax = criteres.getDureeMax();
        retour = criteres.isRetourAuDepart();
        depart = s;
        retourMin = retour ? new Dijkstra(g, parametres, niveau).dureesVers(s, filtre) : null;
        chemin.clear();
        usages.clear();
        meilleur = null;
        meilleurPistes = 0;
        meilleurDenivele = 0;
        meilleureDuree = Double.POSITIVE_INFINITY;
        etapes = 0;
        tronquee = false;
        if (Double.isFinite(dureeMax)) explorer(s, 0, 0);
        return meilleur == null ? null : new ParcoursDeGlisse(s, meilleur, meilleureDuree);
    }

    /** Vrai si la dernière recherche a atteint {@link #LIMITE_ETAPES} (résultat possiblement non optimal). */
    public boolean estTronquee() { return tronquee; }

    /** Prolonge le chemin en cours depuis u par toutes les liaisons possibles (recherche en profondeur). */
    private void explorer(Point u, double duree, int denivele) {
        if (!chemin.isEmpty() && !usages.isEmpty() && (!retour || u == depart)) evaluer(duree, denivele);
        for (Liaison l : g.successeurs(u.getIndice())) {
            if (!filtre.accepte(l)) continue;
            if (++etapes > LIMITE_ETAPES) { tronquee = true; return; }
            double nd = duree + l.duree(niveau, parametres);
            Point v = l.getExtremite();
            double reste = retour ? retourMin[v.getIndice()] : 0;
            if (nd + reste > dureeMax + 1e-9) continue;                     // élagage : le retour ne tiendrait pas
            chemin.add(l);
            Piste p = l instanceof TronconDePiste t ? t.getPiste() : null;
            if (p != null) usages.merge(p, 1, Integer::sum);
            explorer(v, nd, denivele + (p != null ? l.denivele() : 0));
            if (p != null && usages.merge(p, -1, Integer::sum) == 0) usages.remove(p);
            chemin.remove(chemin.size() - 1);
            if (tronquee) return;
        }
    }

    /** Garde le chemin en cours s'il est meilleur : plus de pistes, puis plus de dénivelé, puis moins de temps. */
    private void evaluer(double duree, int denivele) {
        int ecart = usages.size() != meilleurPistes ? usages.size() - meilleurPistes : denivele - meilleurDenivele;
        if (ecart < 0 || ecart == 0 && duree >= meilleureDuree - 1e-9) return;
        meilleur = new ArrayList<>(chemin);
        meilleurPistes = usages.size();
        meilleurDenivele = denivele;
        meilleureDuree = duree;
    }

    /**
     * Parcours de remplacement quand aucun parcours ne tient dans la durée demandée : la plus courte boucle (ou la plus
     * courte descente sans retour) qui emprunte au moins un tronçon. Renvoie null si aucune descente n'est possible.
     */
    public ParcoursDeGlisse plusCourtParcours(Point s, CriteresRecherche criteres) {
        FiltreLiaison f = FiltreLiaison.selon(criteres);
        Dijkstra dj = new Dijkstra(g, parametres, niveau);
        Dijkstra.Arbre aller = dj.depuis(s, f, Critere.DUREE, null);
        double[] versS = criteres.isRetourAuDepart() ? dj.dureesVers(s, f) : null;
        TronconDePiste choisi = null;
        double min = Double.POSITIVE_INFINITY;
        for (int i = 0; i < g.nbSommets(); i++)
            for (Liaison l : g.successeurs(i)) {
                if (!(l instanceof TronconDePiste t) || !f.accepte(t)) continue;
                double total = aller.duree(t.getOrigine()) + t.duree(niveau, parametres)
                        + (versS == null ? 0 : versS[t.getExtremite().getIndice()]);
                if (total < min) { min = total; choisi = t; }
            }
        if (choisi == null) return null;
        List<Liaison> l = new ArrayList<>(aller.itineraire(choisi.getOrigine()).getLiaisons());
        l.add(choisi);
        if (versS != null) l.addAll(dj.plusCourtChemin(choisi.getExtremite(), s, f, Critere.DUREE).getLiaisons());
        return new ParcoursDeGlisse(s, l, min);
    }
}
