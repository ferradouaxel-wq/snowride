package snowride.modele;

/** Secteur du domaine (ex. « Front de neige ») ; chaque point appartient à une zone. */
public class Zone {
    private final String id;
    private final String nom;

    /**
     * @param id  identifiant unique
     * @param nom nom affiché
     */
    public Zone(String id, String nom) {
        this.id = id;
        this.nom = nom;
    }

    public String getId() { return id; }

    public String getNom() { return nom; }

    @Override
    public String toString() { return nom; }
}
