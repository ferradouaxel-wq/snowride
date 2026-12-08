package snowride.donnees;

import java.util.List;

/**
 * Levée quand un fichier est refusé pour une erreur de format (nombre de champs, nombre mal écrit,
 * valeur inconnue, identifiant répété). Elle contient toutes les erreurs trouvées, chacune avec sa ligne.
 */
public class FichierInvalideException extends Exception {
    private static final long serialVersionUID = 1L;
    private final transient List<String> erreurs;

    /**
     * @param resume  phrase de résumé
     * @param erreurs détail des erreurs (« ligne 7 : ... »)
     */
    public FichierInvalideException(String resume, List<String> erreurs) {
        super(resume + " : " + erreurs.size() + " erreur(s)");
        this.erreurs = List.copyOf(erreurs);
    }

    /** @return la liste des erreurs, dans l'ordre du fichier */
    public List<String> getErreurs() { return erreurs; }
}
