package snowride;

import snowride.controleur.ControleurPrincipal;
import snowride.vue.VueConsole;

import java.io.BufferedReader;
import java.io.Console;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.file.Path;

/**
 * Point d'entrée de SnowRide : crée la vue console et le contrôleur, puis lance l'accueil.
 *
 * <p>Usage : {@code java snowride.Main [dossier des données] [fichier de domaine]}
 * (par défaut : {@code donnees} et {@code domaine_exemple.txt}). Option {@code --echo} : réafficher les saisies,
 * utile quand elles viennent d'un fichier.
 */
public final class Main {

    private Main() { }

    /** Lance le programme ; args : dossier des données, fichier de domaine, option --echo. */
    public static void main(String[] args) {
        String dossier = "donnees", domaine = "domaine_exemple.txt";
        boolean echo = false;
        int k = 0;
        for (String a : args) {
            if (a.equals("--echo")) echo = true;
            else if (k++ == 0) dossier = a;
            else domaine = a;
        }
        Console console = System.console();
        Charset cs = console != null ? console.charset() : Charset.forName(System.getProperty("stdin.encoding",
                Charset.defaultCharset().name()));
        BufferedReader entree = new BufferedReader(new InputStreamReader(System.in, cs));
        ControleurPrincipal c = new ControleurPrincipal(new VueConsole(entree, System.out, echo), Path.of(dossier));
        if (!c.initialiser(domaine)) {
            System.out.println("Démarrage impossible : vérifiez le dossier des données (" + dossier + ").");
            System.exit(1);
        }
        c.demarrer();
    }
}
