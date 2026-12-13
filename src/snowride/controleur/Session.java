package snowride.controleur;

import snowride.modele.DomaineSkiable;
import snowride.modele.ParametresDuree;
import snowride.modele.ProfilUsager;
import snowride.vue.Vue;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Session d'un acteur : le menu de ses actions et leur exécution. Le domaine est toujours lu auprès du
 * contrôleur : une fermeture faite par le gestionnaire est vue tout de suite par les usagers.
 */
public abstract class Session {
    protected final ControleurPrincipal controleur;
    protected final Vue vue;
    protected final ProfilUsager profil;

    /** Crée une session ; le profil (niveau) sert au calcul des durées. */
    protected Session(ControleurPrincipal controleur, ProfilUsager profil) {
        this.controleur = controleur;
        this.vue = controleur.getVue();
        this.profil = profil;
    }

    /** Le titre du menu. */
    protected abstract String titre();

    /** Les libellés des actions, numérotées à partir de 1. */
    protected abstract List<String> options();

    /** Exécute l'action de ce numéro (1 à n). */
    public abstract void executer(int choix);

    /** Boucle du menu, jusqu'au choix 0. Une erreur dans une action est affichée sans arrêter le programme. */
    public void lancer() {
        while (true) {
            int c = vue.choisir(titre(), options(), "Retour à l'accueil");
            if (c == 0) return;
            try {
                executer(c);
            } catch (IllegalArgumentException | IllegalStateException e) {
                vue.afficherErreur(e.getMessage());
            }
        }
    }

    protected DomaineSkiable domaine() { return controleur.getDomaine(); }

    protected ParametresDuree parametres() { return controleur.getParametres(); }

    // ------------------------------------------------------------------ outils de texte

    /** Met en forme un texte avec des nombres à la française (26,0). */
    protected static String format(String modele, Object... valeurs) { return String.format(Locale.FRANCE, modele, valeurs); }

    /** Découpe une saisie « a, b, c » et ignore les morceaux vides. */
    protected static List<String> decouper(String saisie) {
        return Stream.of(saisie.split(",")).map(String::strip).filter(x -> !x.isEmpty()).toList();
    }

    /** Écrit une liste « a, b, c », ou « aucune » si elle est vide ; nom donne le texte de chaque élément. */
    protected static <T> String enumerer(Collection<T> liste, Function<? super T, String> nom) {
        return liste.isEmpty() ? "aucune" : liste.stream().map(nom).collect(Collectors.joining(", "));
    }
}
