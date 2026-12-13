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

    /** Vitesse d'un skieur sur une piste, en km/h : vitesse de base × coefficient du skieur. */
    public double vitesse(Niveau niveauPiste, NiveauSkieur niveauSkieur) {
        return vitesse.get(niveauPiste) * coefficient.get(niveauSkieur);
    }

    /** Attente moyenne au départ d'une remontée de ce type, en minutes. */
    public double attente(TypeRemontee type) { return attente.getOrDefault(type, 0.0); }

    /** Débit utilisé quand le fichier de domaine n'en donne pas. */
    public int debitDefaut(TypeRemontee type) { return debitDefaut.getOrDefault(type, 0); }

    public double getVitessePieton() { return vitessePieton; }
    public void setVitesse(Niveau n, double kmh) { vitesse.put(n, kmh); }
    public void setCoefficient(NiveauSkieur n, double c) { coefficient.put(n, c); }
    public void setAttente(TypeRemontee t, double minutes) { attente.put(t, minutes); }
    public void setDebitDefaut(TypeRemontee t, int debit) { debitDefaut.put(t, debit); }
    public void setVitessePieton(double kmh) { vitessePieton = kmh; }

    /** Vrai si une vitesse est définie pour ce niveau de piste. */
    public boolean aVitesse(Niveau n) { return vitesse.containsKey(n); }

    /** Vrai si un coefficient est défini pour ce niveau de skieur. */
    public boolean aCoefficient(NiveauSkieur n) { return coefficient.containsKey(n); }
}
