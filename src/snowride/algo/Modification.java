package snowride.algo;

import snowride.modele.DomaineSkiable;
import snowride.modele.Remontee;
import snowride.modele.TypeRemontee;

/**
 * Stratégie d'amélioration d'une remontée (F21), appliquée sur une copie du domaine.
 * Trois stratégies du client : augmenter le débit, remplacer l'appareil, doubler la remontée.
 */
public interface Modification {

    /** @param d domaine (une copie de travail) à modifier */
    void appliquer(DomaineSkiable d);

    /** @return la description de la modification, pour l'affichage */
    String description();

    /**
     * @param id    remontée concernée
     * @param debit nouveau débit (skieurs/h)
     * @return la modification « augmenter le débit »
     */
    static Modification augmenter(String id, int debit) {
        return new Modification() {
            public void appliquer(DomaineSkiable d) { d.getRemontee(id).setDebit(debit); }
            public String description() { return id + " portée à " + debit + " skieurs/h"; }
        };
    }

    /**
     * @param id          remontée concernée
     * @param type        nouveau type d'appareil
     * @param debit       nouveau débit (skieurs/h)
     * @param dureeTrajet nouvelle durée du trajet (min)
     * @return la modification « remplacer »
     */
    static Modification remplacer(String id, TypeRemontee type, int debit, double dureeTrajet) {
        return new Modification() {
            public void appliquer(DomaineSkiable d) { d.getRemontee(id).remplacer(type, debit, dureeTrajet); }
            public String description() { return id + " remplacée (" + type + ", " + debit + " skieurs/h)"; }
        };
    }

    /**
     * Doubler = ajouter une remontée parallèle identique : le multigraphe l'accepte sans autre changement.
     *
     * @param id remontée à doubler
     * @return la modification « doubler »
     */
    static Modification doubler(String id) {
        return new Modification() {
            public void appliquer(DomaineSkiable d) {
                Remontee r = d.getRemontee(id);
                String nouvel = id + "bis";
                for (int k = 2; d.getLiaison(nouvel) != null; k++) nouvel = id + "bis" + k;
                d.ajouter(r.jumelle(nouvel));
            }
            public String description() { return id + " doublée"; }
        };
    }
}
