package snowride;

import snowride.controleur.ControleurPrincipal;
import snowride.vue.Vue;
import snowride.vue.VueConsole;
import snowride.vue.VueFenetre;

import java.io.BufferedReader;
import java.io.Console;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.file.Path;
import java.util.List;

/**
 * Point d'entrée de SnowRide : crée la vue (console ou fenêtre) et le contrôleur, puis lance l'accueil.
 *
 * <p>Usage : {@code java snowride.Main [dossier des données] [fichier de domaine]}
 * (par défaut : {@code donnees} et {@code domaine_exemple.txt}). Option {@code --echo} : réafficher les saisies,
 * utile quand elles viennent d'un fichier. Option {@code --fenetre} : ouvrir une fenêtre au lieu de la console.
 */
public final class Main {

    private Main() { }

    /** Lance le programme ; args : dossier des données, fichier de domaine, options --echo et --fenetre. */
    public static void main(String[] args) {
        String dossier = "donnees", domaine = "domaine_exemple.txt";
        boolean echo = false, fenetre = false;
        int k = 0;
        for (String a : args) {
            if (a.equals("--echo")) echo = true;
            else if (a.equals("--fenetre")) fenetre = true;
            else if (k++ == 0) dossier = a;
            else domaine = a;
        }
        Console console = System.console();
        Charset cs = console != null ? console.charset() : Charset.forName(System.getProperty("stdin.encoding",
                Charset.defaultCharset().name()));
        BufferedReader entree = new BufferedReader(new InputStreamReader(System.in, cs));
        Vue vue = fenetre ? new VueFenetre() : new VueConsole(entree, System.out, echo);
        ControleurPrincipal c = new ControleurPrincipal(vue, Path.of(dossier));
        if (!c.initialiser(domaine)) {
            vue.afficherMessage("Démarrage impossible : vérifiez le dossier des données (" + dossier + ").");
            if (fenetre) vue.choisir("Démarrage impossible", List.of(), "Quitter");
            System.exit(1);
        }
        c.demarrer();
        System.exit(0);   // ferme aussi la fenêtre
    }
}
