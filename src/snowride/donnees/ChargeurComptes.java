package snowride.donnees;

import snowride.modele.Gestionnaire;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Lit le fichier comptes.txt : lignes GESTIONNAIRE;identifiant;empreinte SHA-256 du mot de passe. */
public class ChargeurComptes {

    /**
     * @param fichier chemin du fichier
     * @return les comptes, rangés par identifiant
     * @throws IOException              si le fichier est introuvable ou illisible
     * @throws FichierInvalideException si une ligne est fausse
     */
    public Map<String, Gestionnaire> charger(Path fichier) throws IOException, FichierInvalideException {
        Map<String, Gestionnaire> comptes = new LinkedHashMap<>();
        List<String> erreurs = new ArrayList<>();
        for (Lecture.Ligne l : Lecture.lignes(fichier)) {
            String[] c = l.champs();
            if (!l.type().equals("GESTIONNAIRE")) erreurs.add("ligne " + l.numero() + " : type de ligne inconnu « " + l.type() + " »");
            else if (c.length != 3) erreurs.add("ligne " + l.numero() + " : GESTIONNAIRE attend 3 champs");
            else if (!c[2].matches("[0-9a-fA-F]{64}")) erreurs.add("ligne " + l.numero() + " : empreinte SHA-256 invalide");
            else if (comptes.containsKey(c[1])) erreurs.add("ligne " + l.numero() + " : compte « " + c[1] + " » déjà défini");
            else comptes.put(c[1], new Gestionnaire(c[1], c[2]));
        }
        if (!erreurs.isEmpty()) throw new FichierInvalideException("comptes refusés", erreurs);
        return comptes;
    }
}
