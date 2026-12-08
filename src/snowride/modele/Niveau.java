package snowride.modele;

/** Niveau de difficulté d'une piste, du plus facile au plus difficile. */
public enum Niveau {
    VERT("verte"), BLEU("bleue"), ROUGE("rouge"), NOIR("noire");

    private final String libelle;

    Niveau(String libelle) { this.libelle = libelle; }

    /** @return le nom de la couleur au féminin (« piste rouge »). */
    public String libelle() { return libelle; }

    /** @return vrai si ce niveau ne dépasse pas {@code max}. */
    public boolean auPlus(Niveau max) { return compareTo(max) <= 0; }
}
