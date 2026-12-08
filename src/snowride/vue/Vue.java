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

    /** @param titre titre d'un écran */
    void afficherTitre(String titre);

    /** @param message information pour l'utilisateur */
    void afficherMessage(String message);

    /** @param message erreur ou refus, expliqué simplement */
    void afficherErreur(String message);

    /**
     * Affiche un menu numéroté à partir de 1, puis l'option 0.
     *
     * @param titre    titre du menu
     * @param options  libellés des options 1 à n
     * @param optionZero libellé de l'option 0 (retour ou quitter)
     */
    void afficherMenu(String titre, List<String> options, String optionZero);

    /**
     * Lit un entier entre min et max ; repose la question tant que la saisie est invalide.
     *
     * @param min plus petite valeur acceptée
     * @param max plus grande valeur acceptée
     * @return le choix
     */
    int lireChoix(int min, int max);

    /**
     * @param question question posée
     * @return le texte saisi, sans espaces autour (chaîne vide possible)
     */
    String lireTexte(String question);

    /**
     * @param question question posée
     * @return le mot de passe saisi (masqué si la console le permet)
     */
    String lireMotDePasse(String question);

    /**
     * Lit un nombre entre min et max ; repose la question tant que la saisie est invalide.
     *
     * @param question question posée
     * @param min      plus petite valeur acceptée
     * @param max      plus grande valeur acceptée
     * @return le nombre saisi
     */
    double lireNombre(String question, double min, double max);

    /**
     * @param question question fermée
     * @return vrai si l'utilisateur répond oui
     */
    boolean confirmer(String question);

    /**
     * Affiche un tableau.
     *
     * @param entetes titres des colonnes
     * @param lignes  contenu, une ligne par tableau de chaînes
     */
    void afficherTableau(String[] entetes, List<String[]> lignes);

    /**
     * Affiche les étapes d'un itinéraire ou d'un parcours, puis ses totaux.
     *
     * @param titre      titre du résultat
     * @param chemin     itinéraire ou parcours
     * @param niveau     niveau du skieur (durée de chaque étape)
     * @param parametres paramètres de durée
     */
    void afficherChemin(String titre, Chemin chemin, NiveauSkieur niveau, ParametresDuree parametres);
}
