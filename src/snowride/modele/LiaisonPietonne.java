package snowride.modele;

import java.util.Map;

/** Passage à pied, skis à la main ; une ligne du fichier crée deux liaisons opposées. */
public class LiaisonPietonne extends Liaison {

    /**
     * @param id        identifiant unique
     * @param origine   point de départ
     * @param extremite point d'arrivée
     * @param longueur  longueur en mètres
     */
    public LiaisonPietonne(String id, Point origine, Point extremite, double longueur) {
        super(id, origine, extremite, longueur);
    }

    /** Un passage à pied est toujours praticable. */
    @Override
    public boolean estPraticable() { return true; }

    /** Durée = longueur ÷ vitesse à pied. */
    @Override
    public double duree(NiveauSkieur niveau, ParametresDuree parametres) {
        return getLongueur() / 1000.0 / parametres.getVitessePieton() * 60.0;
    }

    @Override
    public long capacite() { return CAPACITE_INFINIE; }

    @Override
    public String description() { return "à pied (" + Math.round(getLongueur()) + " m)"; }

    @Override
    Liaison copier(Map<Point, Point> points, Map<Piste, Piste> pistes) {
        return new LiaisonPietonne(getId(), points.get(getOrigine()), points.get(getExtremite()), getLongueur());
    }
}
