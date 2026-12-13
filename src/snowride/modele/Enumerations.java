package snowride.modele;

import java.util.Arrays;

/** Convertit un texte lu dans un fichier en valeur d'énumération, avec un message d'erreur lisible. */
public final class Enumerations {

    private Enumerations() { }

    /** Renvoie la valeur nommée {@code texte} ; {@code champ} sert au message d'erreur si elle n'existe pas. */
    public static <E extends Enum<E>> E lire(Class<E> type, String texte, String champ) {
        E[] valeurs = type.getEnumConstants();
        for (E e : valeurs) if (e.name().equals(texte)) return e;
        String attendu = Arrays.toString(valeurs).replaceAll("[\\[\\]]", "");
        throw new IllegalArgumentException(champ + " « " + texte + " » inconnu (attendu : " + attendu + ")");
    }
}
