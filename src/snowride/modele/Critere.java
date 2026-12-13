package snowride.modele;

/** Critère optimisé par une recherche d'itinéraire ; à égalité, la durée départage. */
public enum Critere {
    DUREE("le plus rapide"), REMONTEES("le moins de remontées"), DISTANCE("le plus court en distance");

    private final String libelle;

    Critere(String libelle) { this.libelle = libelle; }

    /** Description du critère. */
    public String libelle() { return libelle; }
}
