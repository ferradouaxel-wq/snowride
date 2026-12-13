package snowride.algo;

import snowride.modele.DomaineSkiable;
import snowride.modele.TypeRemontee;

import java.util.function.Consumer;

/**
 * Stratégie d'amélioration d'une remontée (F21) : sa description et l'action à faire sur une copie du domaine.
 * Trois stratégies du client : augmenter le débit, remplacer l'appareil, doubler la remontée.
 */
public record Modification(String description, Consumer<DomaineSkiable> action) {

    /** Applique la modification au domaine (une copie de travail). */
    public void appliquer(DomaineSkiable d) { action.accept(d); }

    /** Augmenter le débit (skieurs/h). */
    public static Modification augmenter(String id, int debit) {
        return new Modification(id + " portée à " + debit + " skieurs/h", d -> d.getRemontee(id).setDebit(debit));
    }

    /** Remplacer l'appareil : type, débit (skieurs/h) et durée du trajet (min). */
    public static Modification remplacer(String id, TypeRemontee type, int debit, double dureeTrajet) {
        return new Modification(id + " remplacée (" + type + ", " + debit + " skieurs/h)",
                d -> d.getRemontee(id).remplacer(type, debit, dureeTrajet));
    }

    /** Doubler : ajouter une remontée parallèle identique (R2bis ; R2bis2 si R2bis existe déjà). */
    public static Modification doubler(String id) {
        return new Modification(id + " doublée", d -> {
            String nouvel = id + "bis";
            for (int k = 2; d.getLiaison(nouvel) != null; k++) nouvel = id + "bis" + k;
            d.ajouter(d.getRemontee(id).jumelle(nouvel));
        });
    }
}
