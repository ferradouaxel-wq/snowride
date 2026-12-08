package snowride.controleur;

import snowride.modele.DomaineSkiable;
import snowride.modele.Point;
import snowride.vue.Vue;

import java.util.ArrayList;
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

    /**
     * @param question question posée
     * @return le point choisi, ou null si l'utilisateur abandonne (saisie vide)
     */
    Point choisir(String question) {
        while (true) {
            String texte = vue.lireTexte(question + " (nom ou partie du nom, ? pour la liste, vide pour annuler)");
            if (texte.isEmpty()) return null;
            List<Point> trouves = texte.equals("?") ? new ArrayList<>(domaine.getPoints()) : domaine.rechercherPoints(texte);
            if (trouves.size() == 1) {
                vue.afficherMessage("  -> " + trouves.get(0).getNom());
                return trouves.get(0);
            }
            if (trouves.isEmpty()) {
                List<Point> proches = domaine.suggestions(texte);
                if (proches.isEmpty()) {
                    vue.afficherErreur("Aucun point ne s'appelle « " + texte + " ». Tapez ? pour voir la liste.");
                    continue;
                }
                vue.afficherErreur("Point « " + texte + " » inconnu.");
                Point p = liste("Vouliez-vous dire :", proches);
                if (p != null) return p;
                continue;
            }
            Point p = liste("Plusieurs points correspondent :", trouves);
            if (p != null) return p;
        }
    }

    private Point liste(String titre, List<Point> points) {
        List<String> noms = new ArrayList<>();
        for (Point p : points) noms.add(p.getNom() + " (" + p.getAltitude() + " m)");
        vue.afficherMenu(titre, noms, "Aucun : saisir à nouveau");
        int c = vue.lireChoix(0, points.size());
        return c == 0 ? null : points.get(c - 1);
    }
}
