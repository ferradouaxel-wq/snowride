package snowride.modele;

import java.util.List;

/** Parcours de ski à durée limitée, souvent une boucle qui revient au départ (P3). */
public class ParcoursDeGlisse extends Chemin {

    /** Crée un parcours ; la durée est en minutes. */
    public ParcoursDeGlisse(Point depart, List<Liaison> liaisons, double duree) { super(depart, liaisons, duree); }

    /** Nombre de descentes : suites de tronçons sans remontée entre eux. */
    public int nbDescentes() {
        int n = 0;
        boolean enDescente = false;
        for (Liaison l : getLiaisons()) {
            if (l instanceof TronconDePiste && !enDescente) { n++; enDescente = true; }
            if (l instanceof Remontee) enDescente = false;
        }
        return n;
    }

    /** Nombre de pistes différentes empruntées. */
    public int nbPistesDistinctes() { return pistes().size(); }
}
