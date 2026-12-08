package snowride.modele;

/** Niveau du skieur : il fixe le coefficient appliqué à la vitesse sur les pistes. */
public enum NiveauSkieur {
    DEBUTANT("débutant"), INTERMEDIAIRE("intermédiaire"), CONFIRME("confirmé"), EXPERT("expert");

    private final String libelle;

    NiveauSkieur(String libelle) { this.libelle = libelle; }

    /** @return le niveau en clair (« intermédiaire ») */
    public String libelle() { return libelle; }
}
