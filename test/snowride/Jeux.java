package snowride;

import snowride.algo.Dijkstra;
import snowride.algo.FiltreLiaison;
import snowride.donnees.ChargeurDomaine;
import snowride.donnees.ChargeurParametres;
import snowride.modele.Critere;
import snowride.modele.DomaineSkiable;
import snowride.modele.Itineraire;
import snowride.modele.NiveauSkieur;
import snowride.modele.ParametresDuree;

import java.nio.file.Path;
import java.util.Locale;

/** Accès aux jeux de données D1 à D6 du dossier donnees/ pour les tests. */
public final class Jeux {
    /** Dossier des données (les tests se lancent depuis la racine du projet). */
    public static final Path DOSSIER = Path.of("donnees");

    private static ParametresDuree parametres;

    private Jeux() { }

    /** @return les paramètres de parametres.txt */
    public static ParametresDuree parametres() {
        if (parametres == null) {
            try {
                parametres = new ChargeurParametres().charger(DOSSIER.resolve("parametres.txt"));
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }
        return parametres;
    }

    /** @return le domaine du fichier donné, chargé à neuf */
    public static DomaineSkiable charger(String fichier) {
        try {
            return new ChargeurDomaine(parametres()).charger(DOSSIER.resolve(fichier));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** @return le domaine exemple D1 */
    public static DomaineSkiable d1() { return charger("domaine_exemple.txt"); }

    /** @return l'itinéraire le plus rapide (skieur intermédiaire, G_ouv) au format « T4 T6 T3 23,0 », ou « aucun » */
    public static String itineraire(DomaineSkiable d, String de, String vers) {
        return texte(new Dijkstra(d.getGraphe(), parametres(), NiveauSkieur.INTERMEDIAIRE)
                .plusCourtChemin(d.getPoint(de), d.getPoint(vers), FiltreLiaison.ouvertes(), Critere.DUREE));
    }

    /** @return l'itinéraire au format « T4 T6 T3 23,0 », ou « aucun » */
    public static String texte(Itineraire it) {
        return it == null ? "aucun" : (it.identifiants() + " " + fr(it.getDuree())).strip();
    }

    /** @return x avec une décimale, à la française (23,0) */
    public static String fr(double x) { return String.format(Locale.FRANCE, "%.1f", x); }
}
