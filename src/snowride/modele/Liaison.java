package snowride.modele;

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

    /** Crée un arc de l'origine vers l'extrémité ; la longueur est en mètres. */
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

    /** Vrai si un skieur peut emprunter la liaison maintenant (elle appartient à G_ouv). */
    public abstract boolean estPraticable();

    /** Durée de parcours en minutes, pour un skieur de ce niveau. */
    public abstract double duree(NiveauSkieur niveau, ParametresDuree parametres);

    /** Nombre maximal de skieurs par heure ; 0 si la liaison n'est pas praticable. */
    public abstract long capacite();

    /** Description courte pour l'affichage (« piste Le Couloir (noire) »). */
    public abstract String description();

    /** Dénivelé, positif si la liaison descend. */
    public int denivele() { return origine.getAltitude() - extremite.getAltitude(); }

    /** Crée la même liaison dans un autre domaine, qui contient déjà ses points et sa piste (copie de travail). */
    abstract Liaison copier(DomaineSkiable d);
}
