package snowride.modele;

/** Type d'un service rattaché à un point. */
public enum TypeService {
    RESTAURATION("restauration"), TOILETTES("toilettes"), SALLE_HORS_SAC("salle hors-sac"),
    POSTE_DE_SECOURS("poste de secours");

    private final String libelle;

    TypeService(String libelle) { this.libelle = libelle; }

    /** @return le nom lisible du type. */
    public String libelle() { return libelle; }
}
