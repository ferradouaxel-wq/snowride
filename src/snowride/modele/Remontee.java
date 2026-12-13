package snowride.modele;

/** Remontée mécanique : elle monte toujours ; son débit limite le nombre de skieurs transportés. */
public class Remontee extends Liaison {
    private final String nom;
    private TypeRemontee type;
    private double dureeTrajet;
    private int debit;
    private boolean ouverte;

    /** Crée une remontée ; durée du trajet en minutes (sans l'attente), débit en skieurs par heure. */
    public Remontee(String id, String nom, TypeRemontee type, Point origine, Point extremite, double longueur,
                    double dureeTrajet, int debit, boolean ouverte) {
        super(id, origine, extremite, longueur);
        this.nom = nom;
        this.type = type;
        this.dureeTrajet = dureeTrajet;
        this.debit = debit;
        this.ouverte = ouverte;
    }

    public String getNom() { return nom; }
    public TypeRemontee getType() { return type; }
    public double getDureeTrajet() { return dureeTrajet; }
    public int getDebit() { return debit; }
    public boolean estOuverte() { return ouverte; }
    public void setOuverte(boolean ouverte) { this.ouverte = ouverte; }

    /** Modifie le débit (stratégie « augmenter »). */
    public void setDebit(int debit) {
        if (debit <= 0) throw new IllegalArgumentException("le débit doit être strictement positif");
        this.debit = debit;
    }

    /** Remplace l'appareil (stratégie « remplacer ») : nouveau type, nouveau débit, nouvelle durée de trajet. */
    public void remplacer(TypeRemontee type, int debit, double dureeTrajet) {
        if (dureeTrajet <= 0) throw new IllegalArgumentException("la durée du trajet doit être strictement positive");
        setDebit(debit);
        this.type = type;
        this.dureeTrajet = dureeTrajet;
    }

    @Override
    public boolean estPraticable() { return ouverte; }

    /** Durée = trajet + attente moyenne du type de remontée. */
    @Override
    public double duree(NiveauSkieur niveau, ParametresDuree parametres) {
        return dureeTrajet + parametres.attente(type);
    }

    /** Une remontée fermée a une capacité nulle (hypothèse Q24). */
    @Override
    public long capacite() { return ouverte ? debit : 0; }

    @Override
    public String description() { return type.libelle() + " « " + nom + " »"; }

    /** Crée une remontée parallèle identique (stratégie « doubler ») : le multigraphe l'accepte sans autre changement. */
    public Remontee jumelle(String nouvelId) {
        return new Remontee(nouvelId, nom + " (bis)", type, getOrigine(), getExtremite(), getLongueur(),
                dureeTrajet, debit, ouverte);
    }

    @Override
    Liaison copier(DomaineSkiable d) {
        return new Remontee(getId(), nom, type, d.getPoint(getOrigine().getId()), d.getPoint(getExtremite().getId()), getLongueur(),
                dureeTrajet, debit, ouverte);
    }
}
