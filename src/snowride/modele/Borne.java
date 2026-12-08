package snowride.modele;

/** Borne interactive installée à un point : c'est le point de départ de l'usager qui l'utilise. */
public class Borne {
    private final String id;
    private final String nom;
    private final Point point;

    /**
     * @param id    identifiant unique
     * @param nom   nom affiché
     * @param point point où se trouve la borne
     */
    public Borne(String id, String nom, Point point) {
        this.id = id;
        this.nom = nom;
        this.point = point;
    }

    public String getId() { return id; }

    public String getNom() { return nom; }

    public Point getPoint() { return point; }

    @Override
    public String toString() { return nom; }
}
