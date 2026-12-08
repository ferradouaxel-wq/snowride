package snowride.controleur;

import snowride.modele.DomaineSkiable;
import snowride.modele.ParametresDuree;
import snowride.modele.ProfilUsager;
import snowride.vue.Vue;

import java.util.List;

/**
 * Session d'un acteur : le menu de ses actions et leur exécution. Le domaine est toujours lu auprès du
 * contrôleur : une fermeture faite par le gestionnaire est vue tout de suite par les usagers.
 */
public abstract class Session {
    protected final ControleurPrincipal controleur;
    protected final Vue vue;
    protected final ProfilUsager profil;

    /**
     * @param controleur contrôleur principal
     * @param profil     profil (niveau) utilisé pour les durées
     */
    protected Session(ControleurPrincipal controleur, ProfilUsager profil) {
        this.controleur = controleur;
        this.vue = controleur.getVue();
        this.profil = profil;
    }

    /** @return le titre du menu */
    protected abstract String titre();

    /** @return les libellés des actions, numérotées à partir de 1 */
    protected abstract List<String> options();

    /**
     * Exécute une action du menu.
     *
     * @param choix numéro de l'action (1 à n)
     */
    public abstract void executer(int choix);

    /** Boucle du menu, jusqu'au choix 0. Une erreur dans une action est affichée sans arrêter le programme. */
    public void lancer() {
        while (true) {
            List<String> o = options();
            vue.afficherMenu(titre(), o, "Retour à l'accueil");
            int c = vue.lireChoix(0, o.size());
            if (c == 0) return;
            try {
                executer(c);
            } catch (IllegalArgumentException | IllegalStateException e) {
                vue.afficherErreur(e.getMessage());
            }
        }
    }

    /** @return le domaine actif */
    protected DomaineSkiable domaine() { return controleur.getDomaine(); }

    /** @return les paramètres de durée */
    protected ParametresDuree parametres() { return controleur.getParametres(); }
}
