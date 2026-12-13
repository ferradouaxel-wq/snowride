package snowride.modele;

/** Service (restaurant, toilettes, salle hors-sac, poste de secours) situé à un point du domaine. */
public class Service {
    private final String id;
    private final String nom;
    private final TypeService type;
    private final Point point;
    private boolean ouvert;

    /** Crée un service dans l'état donné. */
    public Service(String id, String nom, TypeService type, Point point, boolean ouvert) {
        this.id = id;
        this.nom = nom;
        this.type = type;
        this.point = point;
        this.ouvert = ouvert;
    }

    public String getId() { return id; }
    public String getNom() { return nom; }
    public TypeService getType() { return type; }
    public Point getPoint() { return point; }
    public boolean estOuvert() { return ouvert; }
    public void setOuvert(boolean ouvert) { this.ouvert = ouvert; }
}
