package snowride.vue;

import snowride.modele.Chemin;
import snowride.modele.Liaison;
import snowride.modele.NiveauSkieur;
import snowride.modele.ParametresDuree;
import snowride.modele.ParcoursDeGlisse;

import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.io.PrintStream;
import java.util.List;
import java.util.Locale;

/** Vue en mode console : menus numérotés, questions et tableaux en texte. */
public class VueConsole implements Vue {
    private final BufferedReader entree;
    private final PrintStream sortie;
    private final boolean echo;

    /**
     * @param entree lecteur des saisies
     * @param sortie flux d'affichage
     * @param echo   vrai pour réafficher chaque saisie (utile quand les saisies viennent d'un fichier)
     */
    public VueConsole(BufferedReader entree, PrintStream sortie, boolean echo) {
        this.entree = entree;
        this.sortie = sortie;
        this.echo = echo;
    }

    private String lireLigne() {
        try {
            String s = entree.readLine();
            if (s == null) throw new FinDeSaisieException();
            if (echo) sortie.println(s);
            return s.strip();
        } catch (IOException e) {
            throw new FinDeSaisieException();
        }
    }

    @Override
    public void afficherTitre(String titre) {
        sortie.println();
        sortie.println("=== " + titre + " ===");
    }

    @Override
    public void afficherMessage(String message) { sortie.println(message); }

    @Override
    public void afficherErreur(String message) { sortie.println("[!] " + message); }

    @Override
    public void afficherMenu(String titre, List<String> options, String optionZero) {
        afficherTitre(titre);
        for (int i = 0; i < options.size(); i++) sortie.printf("%2d. %s%n", i + 1, options.get(i));
        sortie.printf("%2d. %s%n", 0, optionZero);
    }

    @Override
    public int lireChoix(int min, int max) {
        while (true) {
            sortie.print("Votre choix (" + min + " à " + max + ") : ");
            String s = lireLigne();
            try {
                int c = Integer.parseInt(s);
                if (c >= min && c <= max) return c;
                afficherErreur("Choix « " + s + " » hors de la liste : tapez un nombre de " + min + " à " + max + ".");
            } catch (NumberFormatException e) {
                afficherErreur("« " + s + " » n'est pas un numéro : tapez un nombre de " + min + " à " + max + ".");
            }
        }
    }

    @Override
    public String lireTexte(String question) {
        sortie.print(question + " : ");
        return lireLigne();
    }

    @Override
    public String lireMotDePasse(String question) {
        Console c = System.console();
        if (c != null && !echo) {
            char[] mdp = c.readPassword(question + " : ");
            if (mdp == null) throw new FinDeSaisieException();
            return new String(mdp);
        }
        sortie.print(question + " : ");
        String s = lireSansEcho();
        if (echo) sortie.println("********");
        return s;
    }

    private String lireSansEcho() {
        try {
            String s = entree.readLine();
            if (s == null) throw new FinDeSaisieException();
            return s.strip();
        } catch (IOException e) {
            throw new FinDeSaisieException();
        }
    }

    @Override
    public double lireNombre(String question, double min, double max) {
        while (true) {
            String s = lireTexte(question).replace(',', '.');
            try {
                double x = Double.parseDouble(s);
                if (x >= min && x <= max) return x;
                afficherErreur("Valeur hors limites : entre " + nombre(min) + " et " + nombre(max) + ".");
            } catch (NumberFormatException e) {
                afficherErreur("« " + s + " » n'est pas un nombre.");
            }
        }
    }

    @Override
    public boolean confirmer(String question) {
        while (true) {
            String s = lireTexte(question + " (o/n)").toLowerCase(Locale.ROOT);
            if (s.equals("o") || s.equals("oui")) return true;
            if (s.equals("n") || s.equals("non")) return false;
            afficherErreur("Répondez par o (oui) ou n (non).");
        }
    }

    @Override
    public void afficherTableau(String[] entetes, List<String[]> lignes) {
        int[] l = new int[entetes.length];
        for (int j = 0; j < entetes.length; j++) l[j] = entetes[j].length();
        for (String[] ligne : lignes) for (int j = 0; j < ligne.length; j++) l[j] = Math.max(l[j], ligne[j].length());
        StringBuilder sep = new StringBuilder();
        for (int x : l) sep.append("+").append("-".repeat(x + 2));
        sep.append("+");
        sortie.println(sep);
        sortie.println(ligne(entetes, l));
        sortie.println(sep);
        for (String[] ligne : lignes) sortie.println(ligne(ligne, l));
        sortie.println(sep);
    }

    private static String ligne(String[] c, int[] l) {
        StringBuilder sb = new StringBuilder();
        for (int j = 0; j < l.length; j++) sb.append("| ").append(String.format("%-" + l[j] + "s", j < c.length ? c[j] : "")).append(" ");
        return sb.append("|").toString();
    }

    @Override
    public void afficherChemin(String titre, Chemin chemin, NiveauSkieur niveau, ParametresDuree parametres) {
        afficherTitre(titre);
        if (chemin.estVide()) {
            sortie.println("Vous êtes déjà à " + chemin.getDepart().getNom() + " : aucun déplacement (0 min).");
            return;
        }
        sortie.println("Départ : " + chemin.getDepart().getNom());
        int k = 1;
        double cumul = 0;
        for (Liaison l : chemin.getLiaisons()) {
            double d = l.duree(niveau, parametres);
            cumul += d;
            sortie.printf(Locale.FRANCE, "%2d. %-4s %-42s -> %-28s %5.1f min  (cumul %5.1f)%n", k++, l.getId(),
                    l.description(), l.getExtremite().getNom(), d, cumul);
        }
        sortie.printf(Locale.FRANCE, "Arrivée : %s. Durée totale : %.1f min ; %s m de piste ; %s m de dénivelé descendu ; %d remontée(s).%n",
                chemin.getArrivee().getNom(), cumul, nombre(chemin.longueurPistes()), nombre(chemin.denivele()), chemin.nbRemontees());
        if (chemin instanceof ParcoursDeGlisse p)
            sortie.printf("%d descente(s) sur %d piste(s) différente(s).%n", p.nbDescentes(), p.nbPistesDistinctes());
    }

    private static String nombre(double x) {
        return x == Math.rint(x) ? String.format(Locale.FRANCE, "%,d", (long) x).replace(' ', ' ').replace(' ', ' ')
                : String.format(Locale.FRANCE, "%.1f", x);
    }
}
