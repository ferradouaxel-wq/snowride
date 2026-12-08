package snowride.donnees;

import snowride.modele.Enumerations;
import snowride.modele.Niveau;
import snowride.modele.NiveauSkieur;
import snowride.modele.ParametresDuree;
import snowride.modele.TypeRemontee;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Lit le fichier parametres.txt : lignes VITESSE, COEFFICIENT, ATTENTE, DEBIT_DEFAUT et VITESSE_PIETON.
 * Le fichier est refusé si une ligne est fausse ou si une vitesse ou un coefficient manque.
 */
public class ChargeurParametres {

    /**
     * @param fichier chemin du fichier
     * @return les paramètres lus
     * @throws IOException              si le fichier est introuvable ou illisible
     * @throws FichierInvalideException si une ligne est fausse ou une valeur manque
     */
    public ParametresDuree charger(Path fichier) throws IOException, FichierInvalideException {
        ParametresDuree p = new ParametresDuree();
        List<String> erreurs = new ArrayList<>();
        for (Lecture.Ligne l : Lecture.lignes(fichier)) {
            String[] c = l.champs();
            try {
                int attendu = l.type().equals("VITESSE_PIETON") ? 2 : 3;
                if (c.length != attendu)
                    throw new IllegalArgumentException(l.type() + " attend " + attendu + " champs, " + c.length + " trouvés");
                switch (l.type()) {
                    case "VITESSE" -> p.setVitesse(Enumerations.lire(Niveau.class, c[1], "niveau"), positif(c[2], "vitesse"));
                    case "COEFFICIENT" -> p.setCoefficient(Enumerations.lire(NiveauSkieur.class, c[1], "niveau du skieur"),
                            positif(c[2], "coefficient"));
                    case "ATTENTE" -> p.setAttente(Enumerations.lire(TypeRemontee.class, c[1], "type"), Lecture.reel(c[2], "attente"));
                    case "DEBIT_DEFAUT" -> p.setDebitDefaut(Enumerations.lire(TypeRemontee.class, c[1], "type"),
                            (int) positif(c[2], "débit"));
                    case "VITESSE_PIETON" -> p.setVitessePieton(positif(c[1], "vitesse"));
                    default -> throw new IllegalArgumentException("type de ligne inconnu « " + l.type() + " »");
                }
            } catch (IllegalArgumentException e) {
                erreurs.add("ligne " + l.numero() + " : " + e.getMessage());
            }
        }
        for (Niveau n : Niveau.values()) if (!p.aVitesse(n)) erreurs.add("vitesse manquante pour le niveau " + n);
        for (NiveauSkieur n : NiveauSkieur.values()) if (!p.aCoefficient(n)) erreurs.add("coefficient manquant pour " + n);
        if (!erreurs.isEmpty()) throw new FichierInvalideException("paramètres refusés", erreurs);
        return p;
    }

    private static double positif(String s, String champ) {
        double v = Lecture.reel(s, champ);
        if (v <= 0) throw new IllegalArgumentException(champ + " doit être strictement positif(ve)");
        return v;
    }
}
