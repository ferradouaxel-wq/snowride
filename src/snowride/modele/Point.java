package snowride.modele;

/**
 * Sommet du graphe : gare, croisement, sommet ou pied de station.
 * L'indice (0 à n - 1) est donné à l'ajout dans le domaine ; il sert d'index dans les tableaux des algorithmes.
 */
public class Point {
    private final String id;
    private final String nom;
    private final int altitude;
    private final TypePoint type;
    private final Zone zone;
    private int indice = -1;

    /** Crée un point ; l'altitude est en mètres. */
    public Point(String id, String nom, int altitude, TypePoint type, Zone zone) {
        this.id = id;
        this.nom = nom;
        this.altitude = altitude;
        this.type = type;
        this.zone = zone;
    }

    public String getId() { return id; }
    public String getNom() { return nom; }
    public int getAltitude() { return altitude; }
    public TypePoint getType() { return type; }
    public Zone getZone() { return zone; }
    public int getIndice() { return indice; }

    void setIndice(int indice) { this.indice = indice; }
}
