package snowride.modele;

/** Portion de piste entre deux points ; elle descend toujours. */
public class TronconDePiste extends Liaison {
    private final Piste piste;
    private boolean ouvert = true;

    /** Crée un tronçon ouvert, du point haut vers le point bas. */
    public TronconDePiste(String id, Piste piste, Point origine, Point extremite, double longueur) {
        super(id, origine, extremite, longueur);
        this.piste = piste;
    }

    public Piste getPiste() { return piste; }

    /** État propre du tronçon, indépendamment de sa piste. */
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
    public String description() { return "piste " + piste; }

    @Override
    Liaison copier(DomaineSkiable d) {
        TronconDePiste t = new TronconDePiste(getId(), d.getPiste(piste.getId()), d.getPoint(getOrigine().getId()),
                d.getPoint(getExtremite().getId()), getLongueur());
        t.ouvert = ouvert;
        return t;
    }
}
