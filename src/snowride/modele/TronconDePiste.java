package snowride.modele;

import java.util.Map;

/** Portion de piste entre deux points ; elle descend toujours. */
public class TronconDePiste extends Liaison {
    private final Piste piste;
    private boolean ouvert = true;

    /**
     * @param id        identifiant unique
     * @param piste     piste à laquelle appartient le tronçon
     * @param origine   point haut
     * @param extremite point bas
     * @param longueur  longueur en mètres
     */
    public TronconDePiste(String id, Piste piste, Point origine, Point extremite, double longueur) {
        super(id, origine, extremite, longueur);
        this.piste = piste;
    }

    public Piste getPiste() { return piste; }

    /** @return l'état propre du tronçon (indépendamment de sa piste). */
    public boolean estOuvert() { return ouvert; }

    public void setOuvert(boolean ouvert) { this.ouvert = ouvert; }

    /** Un tronçon est praticable si lui-même et sa piste sont ouverts. */
    @Override
    public boolean estPraticable() { return ouvert && piste.estOuverte(); }

    /** Durée = longueur ÷ (vitesse du niveau de la piste × coefficient du skieur). */
    @Override
    public double duree(NiveauSkieur niveau, ParametresDuree parametres) {
        return getLongueur() / 1000.0 / parametres.vitesse(piste.getNiveau(), niveau) * 60.0;
    }

    /** Une piste absorbe tous les skieurs (hypothèse Q22) : capacité infinie si praticable. */
    @Override
    public long capacite() { return estPraticable() ? CAPACITE_INFINIE : 0; }

    @Override
    public String description() { return "piste " + piste.getNom() + " (" + piste.getNiveau().libelle() + ")"; }

    @Override
    Liaison copier(Map<Point, Point> points, Map<Piste, Piste> pistes) {
        TronconDePiste t = new TronconDePiste(getId(), pistes.get(piste), points.get(getOrigine()),
                points.get(getExtremite()), getLongueur());
        t.ouvert = ouvert;
        return t;
    }
}
