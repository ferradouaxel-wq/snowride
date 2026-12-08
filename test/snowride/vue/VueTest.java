package snowride.vue;

import snowride.modele.Chemin;
import snowride.modele.NiveauSkieur;
import snowride.modele.ParametresDuree;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/**
 * Vue de test, sans console : les réponses sont données à l'avance, et tout ce que le contrôleur
 * affiche est enregistré pour être vérifié. Elle montre que la vue est remplaçable (MVC).
 */
public class VueTest implements Vue {
    private final Deque<String> reponses;
    /** Messages et erreurs affichés, dans l'ordre. */
    public final List<String> affichages = new ArrayList<>();
    /** Chemins reçus par {@link #afficherChemin}. */
    public final List<Chemin> chemins = new ArrayList<>();
    /** Tableaux reçus par {@link #afficherTableau}. */
    public final List<List<String[]>> tableaux = new ArrayList<>();

    /** @param reponses réponses successives de l'utilisateur */
    public VueTest(String... reponses) { this.reponses = new ArrayDeque<>(Arrays.asList(reponses)); }

    private String suivante() {
        if (reponses.isEmpty()) throw new FinDeSaisieException();
        return reponses.poll();
    }

    /** @return tout le texte affiché, une ligne par message */
    public String texte() { return String.join("\n", affichages); }

    @Override public void afficherTitre(String titre) { affichages.add("=== " + titre); }

    @Override public void afficherMessage(String message) { affichages.add(message); }

    @Override public void afficherErreur(String message) { affichages.add("[!] " + message); }

    @Override public void afficherMenu(String titre, List<String> options, String optionZero) { affichages.add("menu " + titre); }

    @Override public int lireChoix(int min, int max) { return Integer.parseInt(suivante()); }

    @Override public String lireTexte(String question) { return suivante(); }

    @Override public String lireMotDePasse(String question) { return suivante(); }

    @Override public double lireNombre(String question, double min, double max) { return Double.parseDouble(suivante()); }

    @Override public boolean confirmer(String question) { return suivante().equals("o"); }

    @Override public void afficherTableau(String[] entetes, List<String[]> lignes) { tableaux.add(lignes); }

    @Override
    public void afficherChemin(String titre, Chemin chemin, NiveauSkieur niveau, ParametresDuree parametres) {
        affichages.add("=== " + titre);
        chemins.add(chemin);
    }
}
