package snowride.modele;

import java.util.Map;

/**
 * Arc du graphe orienté : tronçon de piste, remontée ou liaison piétonne.
 * Le graphe est un multigraphe : deux liaisons peuvent relier les mêmes points (T4 et T5 vont de D à E).
 * Chaque sous-classe redéfinit {@link #estPraticable()}, {@link #duree} et {@link #capacite()} (polymorphisme).
 */
public abstract class Liaison {

    /** Capacité utilisée pour « illimitée » (pistes et liaisons piétonnes, hypothèse Q22). */
    public static final long CAPACITE_INFINIE = 1_000_000_000L;

    private final String id;
    private final Point origine;
    private final Point extremite;
    private final double longueur;

    /**
     * @param id        identifiant unique
     * @param origine   point de départ
     * @param extremite point d'arrivée
     * @param longueur  longueur en mètres (strictement positive)
     */
    protected Liaison(String id, Point origine, Point extremite, double longueur) {
        this.id = id;
        this.origine = origine;
        this.extremite = extremite;
        this.longueur = longueur;
    }

    public String getId() { return id; }

    public Point getOrigine() { return origine; }

    public Point getExtremite() { return extremite; }

    public double getLongueur() { return longueur; }

    /** @return vrai si un skieur peut emprunter la liaison maintenant (elle appartient à G_ouv). */
    public abstract boolean estPraticable();

    /**
     * Durée de parcours de la liaison.
     *
     * @param niveau     niveau du skieur
     * @param parametres vitesses, coefficients et attentes
     * @return durée en minutes
     */
    public abstract double duree(NiveauSkieur niveau, ParametresDuree parametres);

    /** @return le nombre maximal de skieurs par heure ; 0 si la liaison n'est pas praticable. */
    public abstract long capacite();

    /** @return une description courte pour l'affichage (« piste Le Couloir (noire) »). */
    public abstract String description();

    /** @return le dénivelé, positif si la liaison descend (altitude de départ - altitude d'arrivée). */
    public int denivele() { return origine.getAltitude() - extremite.getAltitude(); }

    /**
     * Crée la même liaison entre les points correspondants d'un autre domaine (copie de travail).
     *
     * @param points correspondance point d'origine → point de la copie
     * @param pistes correspondance piste d'origine → piste de la copie
     * @return la liaison copiée
     */
    abstract Liaison copier(Map<Point, Point> points, Map<Piste, Piste> pistes);

    @Override
    public String toString() { return id; }
}
