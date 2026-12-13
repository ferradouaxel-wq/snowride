package snowride.modele;

/** Profil de l'usager d'une borne : son niveau de ski, qui règle les durées. */
public class ProfilUsager {
    private NiveauSkieur niveau;

    /** Crée un profil. */
    public ProfilUsager(NiveauSkieur niveau) { this.niveau = niveau; }

    public NiveauSkieur getNiveau() { return niveau; }
    public void setNiveau(NiveauSkieur niveau) { this.niveau = niveau; }
}
