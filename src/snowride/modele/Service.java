package snowride.modele;

/** Service (restaurant, toilettes, salle hors-sac, poste de secours) situé à un point du domaine. */
public class Service {
    private final String id;
    private final String nom;
    private final TypeService type;
    private final Point point;
    private boolean ouvert;

    /**
     * @param id     identifiant unique
     * @param nom    nom affiché
     * @param type   type de service
     * @param point  point où se trouve le service
     * @param ouvert état initial
     */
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

    @Override
    public String toString() { return nom + " (" + type.libelle() + ", " + (ouvert ? "ouvert" : "fermé") + ")"; }
}
