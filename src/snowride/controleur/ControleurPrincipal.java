package snowride.controleur;

import snowride.donnees.ChargeurComptes;
import snowride.donnees.ChargeurDomaine;
import snowride.donnees.ChargeurParametres;
import snowride.donnees.FichierInvalideException;
import snowride.donnees.SauvegardeDomaine;
import snowride.modele.Borne;
import snowride.modele.DomaineSkiable;
import snowride.modele.Gestionnaire;
import snowride.modele.NiveauSkieur;
import snowride.modele.ParametresDuree;
import snowride.modele.Point;
import snowride.modele.ProfilUsager;
import snowride.vue.FinDeSaisieException;
import snowride.vue.Vue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Contrôleur principal : charge les fichiers, affiche l'accueil, ouvre la session de l'usager ou du gestionnaire,
 * charge et sauvegarde le domaine. Il détient le domaine actif, partagé par toutes les sessions.
 */
public class ControleurPrincipal {
    /** Nombre d'essais de mot de passe avant le retour à l'accueil. */
    public static final int ESSAIS_MAX = 3;

    private final Vue vue;
    private final Path dossier;
    private ParametresDuree parametres;
    private Map<String, Gestionnaire> comptes;
    private DomaineSkiable domaine;
    private Path fichierDomaine;

    /**
     * @param vue     vue utilisée pour tout affichage et toute saisie
     * @param dossier dossier qui contient parametres.txt, comptes.txt et les domaines
     */
    public ControleurPrincipal(Vue vue, Path dossier) {
        this.vue = vue;
        this.dossier = dossier;
    }

    /**
     * Charge les paramètres, les comptes et le domaine de départ.
     *
     * @param nomFichierDomaine fichier de domaine (dans le dossier des données, ou chemin complet)
     * @return faux si un fichier indispensable est absent ou refusé (le programme ne peut pas démarrer)
     */
    public boolean initialiser(String nomFichierDomaine) {
        try {
            parametres = new ChargeurParametres().charger(dossier.resolve("parametres.txt"));
            comptes = new ChargeurComptes().charger(dossier.resolve("comptes.txt"));
        } catch (NoSuchFileException e) {
            vue.afficherErreur("Fichier introuvable : " + e.getFile());
            return false;
        } catch (IOException e) {
            vue.afficherErreur("Lecture impossible : " + e.getMessage());
            return false;
        } catch (FichierInvalideException e) {
            vue.afficherErreur(e.getMessage());
            for (String err : e.getErreurs()) vue.afficherErreur("  " + err);
            return false;
        }
        return chargerDomaine(resoudre(nomFichierDomaine));
    }

    /** Boucle de l'accueil : choix du rôle, jusqu'à « Quitter » ou la fin de la saisie. */
    public void demarrer() {
        try {
            while (true) {
                vue.afficherMenu("SnowRide - " + domaine.getNom(),
                        List.of("Usager (borne interactive)", "Gestionnaire du domaine"), "Quitter");
                int c = vue.lireChoix(0, 2);
                if (c == 0) break;
                Session s = changerSession(c);
                if (s != null) s.lancer();
            }
            vue.afficherMessage("Au revoir.");
        } catch (FinDeSaisieException e) {
            vue.afficherMessage("Fin de la saisie : arrêt du programme.");
        }
    }

    /**
     * Ouvre la session du rôle choisi.
     *
     * @param role 1 = usager, 2 = gestionnaire
     * @return la session, ou null si l'authentification a échoué
     */
    public Session changerSession(int role) {
        if (role == 1) {
            Point depart = choisirBorne();
            if (depart == null) return null;
            return new SessionUsager(this, depart, new ProfilUsager(choisirNiveau()));
        }
        Gestionnaire g = authentifier();
        return g == null ? null : new SessionGestionnaire(this, g, new ProfilUsager(NiveauSkieur.INTERMEDIAIRE));
    }

    private Point choisirBorne() {
        List<Borne> bornes = domaine.getBornes();
        if (domaine.estVide()) {
            vue.afficherErreur("Le domaine est vide : aucune recherche n'est possible. Chargez un autre domaine (gestionnaire).");
            return null;
        }
        if (bornes.isEmpty()) {
            vue.afficherMessage("Ce domaine n'a pas de borne : indiquez votre position.");
            return new SelecteurPoint(vue, domaine).choisir("Où êtes-vous ?");
        }
        List<String> noms = new ArrayList<>();
        for (Borne b : bornes) noms.add(b.getNom() + " - " + b.getPoint().getNom());
        vue.afficherMenu("Choix de la borne", noms, "Retour");
        int c = vue.lireChoix(0, bornes.size());
        return c == 0 ? null : bornes.get(c - 1).getPoint();
    }

    /** @return le niveau choisi par l'usager */
    NiveauSkieur choisirNiveau() {
        vue.afficherMenu("Votre niveau de ski", List.of("Débutant", "Intermédiaire", "Confirmé", "Expert"), "Intermédiaire (par défaut)");
        int c = vue.lireChoix(0, 4);
        return c == 0 ? NiveauSkieur.INTERMEDIAIRE : NiveauSkieur.values()[c - 1];
    }

    private Gestionnaire authentifier() {
        vue.afficherTitre("Connexion du gestionnaire");
        for (int essai = 1; essai <= ESSAIS_MAX; essai++) {
            String id = vue.lireTexte("Identifiant");
            String mdp = vue.lireMotDePasse("Mot de passe");
            Gestionnaire g = comptes.get(id);
            if (g != null && g.verifier(mdp)) {
                vue.afficherMessage("Bienvenue, " + id + ".");
                return g;
            }
            vue.afficherErreur("Identifiant ou mot de passe incorrect (essai " + essai + " sur " + ESSAIS_MAX + ").");
        }
        vue.afficherErreur("Trop d'essais : retour à l'accueil.");
        return null;
    }

    /**
     * Charge un domaine. En cas d'échec, les erreurs sont affichées et le domaine précédent reste actif.
     *
     * @param chemin fichier à charger
     * @return vrai si le domaine a été chargé
     */
    public boolean chargerDomaine(Path chemin) {
        try {
            DomaineSkiable d = new ChargeurDomaine(parametres).charger(chemin);
            domaine = d;
            fichierDomaine = chemin;
            vue.afficherMessage(String.format("Domaine « %s » chargé : %d points, %d liaisons, %d pistes, %d remontées.",
                    d.getNom(), d.getGraphe().nbSommets(), d.getGraphe().nbArcs(), d.getPistes().size(), d.getRemontees().size()));
            for (String w : d.getAvertissements()) vue.afficherMessage("  Avertissement : " + w);
            return true;
        } catch (NoSuchFileException e) {
            vue.afficherErreur("Fichier introuvable : " + e.getFile());
        } catch (IOException e) {
            vue.afficherErreur("Lecture impossible : " + e.getMessage());
        } catch (FichierInvalideException e) {
            vue.afficherErreur("Fichier refusé (" + e.getMessage() + ") :");
            for (String err : e.getErreurs()) vue.afficherErreur("  " + err);
        }
        if (domaine != null) vue.afficherMessage("Le domaine « " + domaine.getNom() + " » reste actif.");
        return false;
    }

    /**
     * @param chemin fichier de destination
     * @return vrai si l'écriture a réussi
     */
    public boolean sauvegarderDomaine(Path chemin) {
        try {
            new SauvegardeDomaine().sauvegarder(domaine, chemin);
            vue.afficherMessage("Domaine sauvegardé dans " + chemin + ".");
            return true;
        } catch (IOException e) {
            vue.afficherErreur("Écriture impossible : " + e.getMessage());
            return false;
        }
    }

    /**
     * @param nom nom de fichier (cherché dans le dossier des données) ou chemin complet
     * @return le chemin à utiliser
     */
    public Path resoudre(String nom) {
        Path p = Path.of(nom);
        return p.isAbsolute() || Files.exists(p) ? p : dossier.resolve(nom);
    }

    /** @return les fichiers de domaine du dossier des données (sauf paramètres, comptes et résultats) */
    public List<Path> fichiersDeDomaine() {
        List<Path> l = new ArrayList<>();
        try (Stream<Path> s = Files.list(dossier)) {
            s.filter(p -> p.toString().endsWith(".txt"))
                    .filter(p -> !List.of("parametres.txt", "comptes.txt").contains(p.getFileName().toString()))
                    .filter(p -> !p.getFileName().toString().startsWith("resultats"))
                    .sorted().forEach(l::add);
        } catch (IOException e) {
            vue.afficherErreur("Dossier illisible : " + dossier);
        }
        return l;
    }

    public Vue getVue() { return vue; }

    /** @return le domaine actif (le même objet pour toutes les sessions) */
    public DomaineSkiable getDomaine() { return domaine; }

    public ParametresDuree getParametres() { return parametres; }

    public Path getFichierDomaine() { return fichierDomaine; }
}
