package snowride.modele;

import java.util.List;

/** Parcours de ski à durée limitée, souvent une boucle qui revient au départ (P3). */
public class ParcoursDeGlisse extends Chemin {
    private final double duree;

    /**
     * @param depart   point de départ
     * @param liaisons liaisons dans l'ordre
     * @param duree    durée totale (min)
     */
    public ParcoursDeGlisse(Point depart, List<Liaison> liaisons, double duree) {
        super(depart, liaisons);
        this.duree = duree;
    }

    public double getDuree() { return duree; }

    /** @return le nombre de descentes : suites de tronçons consécutifs, sans remontée entre eux */
    public int nbDescentes() {
        int n = 0;
        boolean enDescente = false;
        for (Liaison l : getLiaisons()) {
            boolean t = l instanceof TronconDePiste;
            if (t && !enDescente) n++;
            if (t) enDescente = true;
            else if (l instanceof Remontee) enDescente = false;
        }
        return n;
    }

    /** @return le nombre de pistes différentes empruntées */
    public int nbPistesDistinctes() { return pistes().size(); }
}
