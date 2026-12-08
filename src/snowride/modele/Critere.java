package snowride.modele;

/** Critère optimisé par une recherche d'itinéraire. */
public enum Critere {
    /** Le plus rapide. */
    DUREE("le plus rapide"),
    /** Le moins de remontées ; à égalité, le plus rapide. */
    REMONTEES("le moins de remontées"),
    /** Le moins de distance parcourue ; à égalité, le plus rapide. */
    DISTANCE("le plus court en distance");

    private final String libelle;

    Critere(String libelle) { this.libelle = libelle; }

    /** @return la description du critère. */
    public String libelle() { return libelle; }
}
