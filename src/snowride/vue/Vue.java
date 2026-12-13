package snowride.vue;

import snowride.modele.Chemin;
import snowride.modele.NiveauSkieur;
import snowride.modele.ParametresDuree;

import java.util.List;

/**
 * Affichage et saisie, sans logique métier (patron MVC). Le contrôleur ne connaît que cette interface :
 * on peut remplacer la console par une interface graphique, ou par une vue de test, sans le modifier.
 */
public interface Vue {

    /** Affiche le titre d'un écran. */
    void afficherTitre(String titre);

    /** Affiche une information. */
    void afficherMessage(String message);

    /** Affiche une erreur ou un refus, expliqué simplement. */
    void afficherErreur(String message);

    /** Affiche un menu numéroté à partir de 1, puis l'option 0 (retour ou quitter). */
    void afficherMenu(String titre, List<String> options, String optionZero);

    /** Lit un entier entre min et max ; repose la question tant que la saisie est invalide. */
    int lireChoix(int min, int max);

    /** Affiche un menu et lit le choix (0 pour l'option 0). */
    default int choisir(String titre, List<String> options, String optionZero) {
        afficherMenu(titre, options, optionZero);
        return lireChoix(0, options.size());
    }

    /** Lit un texte, sans espaces autour (chaîne vide possible). */
    String lireTexte(String question);

    /** Lit un mot de passe (masqué si la console le permet). */
    String lireMotDePasse(String question);

    /** Lit un nombre entre min et max ; repose la question tant que la saisie est invalide. */
    double lireNombre(String question, double min, double max);

    /** Pose une question fermée ; vrai si l'utilisateur répond oui. */
    boolean confirmer(String question);

    /** Affiche un tableau : titres des colonnes, puis une ligne par tableau de chaînes. */
    void afficherTableau(String[] entetes, List<String[]> lignes);

    /** Affiche les étapes d'un itinéraire ou d'un parcours, puis ses totaux, pour un skieur de ce niveau. */
    void afficherChemin(String titre, Chemin chemin, NiveauSkieur niveau, ParametresDuree parametres);
}
