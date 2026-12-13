package snowride.modele;

/** Type d'une remontée mécanique. */
public enum TypeRemontee {
    TAPIS("tapis"), TELESKI("téléski"), TELESIEGE("télésiège"), TELECABINE("télécabine"), TELEPHERIQUE("téléphérique");

    private final String libelle;

    TypeRemontee(String libelle) { this.libelle = libelle; }

    /** Le type en clair (« télésiège »). */
    public String libelle() { return libelle; }
}
