package snowride.vue;

/** Levée quand l'entrée est terminée (fin de fichier) : le programme s'arrête proprement. */
public class FinDeSaisieException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    /** Crée l'exception. */
    public FinDeSaisieException() { super("fin de la saisie"); }
}
