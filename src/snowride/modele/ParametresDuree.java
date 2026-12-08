package snowride.modele;

import java.util.EnumMap;
import java.util.Map;

/** Paramètres de calcul des durées et débits par défaut (fichier parametres.txt). */
public class ParametresDuree {
    private final Map<Niveau, Double> vitesse = new EnumMap<>(Niveau.class);
    private final Map<NiveauSkieur, Double> coefficient = new EnumMap<>(NiveauSkieur.class);
    private final Map<TypeRemontee, Double> attente = new EnumMap<>(TypeRemontee.class);
    private final Map<TypeRemontee, Integer> debitDefaut = new EnumMap<>(TypeRemontee.class);
    private double vitessePieton = 3;

    /**
     * Vitesse d'un skieur sur une piste.
     *
     * @param niveauPiste  couleur de la piste
     * @param niveauSkieur niveau du skieur
     * @return vitesse en km/h = vitesse de base × coefficient
     */
    public double vitesse(Niveau niveauPiste, NiveauSkieur niveauSkieur) {
        return vitesse.get(niveauPiste) * coefficient.get(niveauSkieur);
    }

    /** @return l'attente moyenne (min) au départ d'une remontée de ce type. */
    public double attente(TypeRemontee type) { return attente.getOrDefault(type, 0.0); }

    /** @return le débit utilisé quand le fichier de domaine n'en donne pas. */
    public int debitDefaut(TypeRemontee type) { return debitDefaut.getOrDefault(type, 0); }

    public double getVitessePieton() { return vitessePieton; }

    public void setVitesse(Niveau n, double kmh) { vitesse.put(n, kmh); }

    public void setCoefficient(NiveauSkieur n, double c) { coefficient.put(n, c); }

    public void setAttente(TypeRemontee t, double minutes) { attente.put(t, minutes); }

    public void setDebitDefaut(TypeRemontee t, int debit) { debitDefaut.put(t, debit); }

    public void setVitessePieton(double kmh) { vitessePieton = kmh; }

    /** @return vrai si une vitesse est définie pour ce niveau de piste. */
    public boolean aVitesse(Niveau n) { return vitesse.containsKey(n); }

    /** @return vrai si un coefficient est défini pour ce niveau de skieur. */
    public boolean aCoefficient(NiveauSkieur n) { return coefficient.containsKey(n); }

    /** @return des paramètres identiques à ceux du fichier fourni (utile hors fichier, par exemple en test). */
    public static ParametresDuree parDefaut() {
        ParametresDuree p = new ParametresDuree();
        p.setVitesse(Niveau.VERT, 18); p.setVitesse(Niveau.BLEU, 16);
        p.setVitesse(Niveau.ROUGE, 13); p.setVitesse(Niveau.NOIR, 10);
        p.setCoefficient(NiveauSkieur.DEBUTANT, 0.7); p.setCoefficient(NiveauSkieur.INTERMEDIAIRE, 1.0);
        p.setCoefficient(NiveauSkieur.CONFIRME, 1.25); p.setCoefficient(NiveauSkieur.EXPERT, 1.5);
        p.setAttente(TypeRemontee.TAPIS, 1); p.setAttente(TypeRemontee.TELESKI, 3);
        p.setAttente(TypeRemontee.TELESIEGE, 4); p.setAttente(TypeRemontee.TELECABINE, 5);
        p.setAttente(TypeRemontee.TELEPHERIQUE, 8);
        p.setDebitDefaut(TypeRemontee.TAPIS, 600); p.setDebitDefaut(TypeRemontee.TELESKI, 900);
        p.setDebitDefaut(TypeRemontee.TELESIEGE, 2000); p.setDebitDefaut(TypeRemontee.TELECABINE, 2000);
        p.setDebitDefaut(TypeRemontee.TELEPHERIQUE, 1000);
        return p;
    }
}
