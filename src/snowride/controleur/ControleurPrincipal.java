package snowride.controleur;

import snowride.donnees.*;
import snowride.modele.*;
import snowride.vue.FinDeSaisieException;
import snowride.vue.Vue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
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

    /** Crée le contrôleur ; le dossier contient parametres.txt, comptes.txt et les domaines. */
    public ControleurPrincipal(Vue vue, Path dossier) {
        this.vue = vue;
        this.dossier = dossier;
    }

    /** Charge les paramètres, les comptes et le domaine de départ ; faux si un fichier est absent ou refusé. */
    public boolean initialiser(String nomFichierDomaine) {
        try {
            parametres = new ChargeurParametres().charger(dossier.resolve("parametres.txt"));
            comptes = new ChargeurComptes().charger(dossier.resolve("comptes.txt"));
        } catch (IOException | FichierInvalideException e) {
            expliquer(e);
            return false;
        }
        return chargerDomaine(resoudre(nomFichierDomaine));
    }

    /** Affiche pourquoi un fichier n'a pas pu être chargé, avec toutes ses lignes fautives. */
    private void expliquer(Exception e) {
        if (e instanceof NoSuchFileException f) vue.afficherErreur("Fichier introuvable : " + f.getFile());
        else if (e instanceof FichierInvalideException f) {
            vue.afficherErreur("Fichier refusé (" + f.getMessage() + ") :");
            for (String erreur : f.getErreurs()) vue.afficherErreur("  " + erreur);
        } else vue.afficherErreur("Lecture impossible : " + e.getMessage());
    }

    /** Boucle de l'accueil : choix du rôle, jusqu'à « Quitter » ou la fin de la saisie. */
    public void demarrer() {
        try {
            while (true) {
                int c = vue.choisir("SnowRide - " + domaine.getNom(),
                        List.of("Usager (borne interactive)", "Gestionnaire du domaine"), "Quitter");
                if (c == 0) break;
                Session s = changerSession(c);
                if (s != null) s.lancer();
            }
            vue.afficherMessage("Au revoir.");
        } catch (FinDeSaisieException e) {
            vue.afficherMessage("Fin de la saisie : arrêt du programme.");
        }
    }

    /** Ouvre la session du rôle choisi (1 = usager, 2 = gestionnaire) ; null si l'utilisateur annule ou échoue. */
    public Session changerSession(int role) {
        if (role == 1) {
            Point depart = choisirBorne();
            return depart == null ? null : new SessionUsager(this, depart, new ProfilUsager(choisirNiveau()));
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
        int c = vue.choisir("Choix de la borne", bornes.stream().map(b -> b.nom() + " - " + b.point().getNom()).toList(), "Retour");
        return c == 0 ? null : bornes.get(c - 1).point();
    }

    /** Demande à l'usager son niveau de ski. */
    NiveauSkieur choisirNiveau() {
        int c = vue.choisir("Votre niveau de ski", List.of("Débutant", "Intermédiaire", "Confirmé", "Expert"), "Intermédiaire (par défaut)");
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

    /** Charge un domaine ; en cas d'échec, les erreurs sont affichées et le domaine précédent reste actif. */
    public boolean chargerDomaine(Path chemin) {
        try {
            domaine = new ChargeurDomaine(parametres).charger(chemin);
            fichierDomaine = chemin;
            vue.afficherMessage(String.format("Domaine « %s » chargé : %d points, %d liaisons, %d pistes, %d remontées.", domaine.getNom(),
                    domaine.getPoints().size(), domaine.getLiaisons().size(), domaine.getPistes().size(), domaine.getRemontees().size()));
            for (String a : domaine.getAvertissements()) vue.afficherMessage("  Avertissement : " + a);
            return true;
        } catch (IOException | FichierInvalideException e) {
            expliquer(e);
            if (domaine != null) vue.afficherMessage("Le domaine « " + domaine.getNom() + " » reste actif.");
            return false;
        }
    }

    /** Écrit le domaine actif dans un fichier ; faux si l'écriture a échoué. */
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

    /** Chemin d'un fichier donné par son nom (cherché dans le dossier des données) ou par son chemin complet. */
    public Path resoudre(String nom) {
        Path p = Path.of(nom);
        return p.isAbsolute() || Files.exists(p) ? p : dossier.resolve(nom);
    }

    /** Les fichiers de domaine du dossier des données (sauf paramètres, comptes et résultats). */
    public List<Path> fichiersDeDomaine() {
        try (Stream<Path> s = Files.list(dossier)) {
            return s.filter(p -> p.getFileName().toString().matches("(?!parametres\\.|comptes\\.|resultats).*\\.txt")).sorted().toList();
        } catch (IOException e) {
            vue.afficherErreur("Dossier illisible : " + dossier);
            return List.of();
        }
    }

    public Vue getVue() { return vue; }

    /** Le domaine actif (le même objet pour toutes les sessions). */
    public DomaineSkiable getDomaine() { return domaine; }
    public ParametresDuree getParametres() { return parametres; }
    public Path getFichierDomaine() { return fichierDomaine; }
}
