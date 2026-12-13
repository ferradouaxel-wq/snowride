package snowride.controleur;

import snowride.modele.DomaineSkiable;
import snowride.modele.Point;
import snowride.vue.Vue;

import java.util.List;

/**
 * Demande un point à l'utilisateur par son nom (ou une partie du nom, ou son identifiant).
 * Plusieurs réponses : liste de choix. Aucune : propositions proches en cas de faute de frappe.
 */
class SelecteurPoint {
    private final Vue vue;
    private final DomaineSkiable domaine;

    SelecteurPoint(Vue vue, DomaineSkiable domaine) {
        this.vue = vue;
        this.domaine = domaine;
    }

    /** Pose la question jusqu'à obtenir un point ; null si l'utilisateur abandonne (saisie vide). */
    Point choisir(String question) {
        while (true) {
            String texte = vue.lireTexte(question + " (nom ou partie du nom, ? pour la liste, vide pour annuler)");
            if (texte.isEmpty()) return null;
            List<Point> trouves = texte.equals("?") ? List.copyOf(domaine.getPoints()) : domaine.rechercherPoints(texte);
            String titre = "Plusieurs points correspondent :";
            if (trouves.size() == 1) {
                vue.afficherMessage("  -> " + trouves.get(0).getNom());
                return trouves.get(0);
            }
            if (trouves.isEmpty()) {
                trouves = domaine.suggestions(texte);
                titre = "Vouliez-vous dire :";
                vue.afficherErreur(trouves.isEmpty() ? "Aucun point ne s'appelle « " + texte + " ». Tapez ? pour voir la liste."
                        : "Point « " + texte + " » inconnu.");
                if (trouves.isEmpty()) continue;
            }
            List<String> noms = trouves.stream().map(p -> p.getNom() + " (" + p.getAltitude() + " m)").toList();
            int c = vue.choisir(titre, noms, "Aucun : saisir à nouveau");
            if (c > 0) return trouves.get(c - 1);
        }
    }
}
