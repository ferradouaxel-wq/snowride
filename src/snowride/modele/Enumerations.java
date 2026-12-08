package snowride.modele;

/**
 * Regroupe les valeurs d'énumération lues dans les fichiers.
 * Chaque énumération est une classe publique de son propre fichier ; cette classe ne sert qu'à
 * convertir un texte en valeur avec un message d'erreur lisible.
 */
public final class Enumerations {

    private Enumerations() { }

    /**
     * Convertit un texte en valeur d'énumération.
     *
     * @param type  classe de l'énumération
     * @param texte texte lu (par exemple « TELESIEGE »)
     * @param champ nom du champ, pour le message d'erreur
     * @param <E>   type de l'énumération
     * @return la valeur correspondante
     * @throws IllegalArgumentException si le texte ne correspond à aucune valeur
     */
    public static <E extends Enum<E>> E lire(Class<E> type, String texte, String champ) {
        for (E e : type.getEnumConstants()) if (e.name().equals(texte)) return e;
        StringBuilder valeurs = new StringBuilder();
        for (E e : type.getEnumConstants()) valeurs.append(valeurs.length() > 0 ? ", " : "").append(e.name());
        throw new IllegalArgumentException(champ + " « " + texte + " » inconnu (attendu : " + valeurs + ")");
    }
}
