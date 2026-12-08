package snowride.donnees;

import java.util.List;

/**
 * Levée quand le format d'un fichier de domaine est correct mais que ses données sont incohérentes
 * (tronçon qui monte, point inexistant, débit nul...). C'est un cas particulier de fichier invalide.
 */
public class DonneesIncoherentesException extends FichierInvalideException {
    private static final long serialVersionUID = 1L;

    /**
     * @param erreurs détail des incohérences, chacune avec sa ligne
     */
    public DonneesIncoherentesException(List<String> erreurs) {
        super("données incohérentes", erreurs);
    }
}
