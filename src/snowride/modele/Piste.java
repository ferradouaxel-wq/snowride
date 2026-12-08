package snowride.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Piste de ski : elle agrège ses tronçons, dans l'ordre de la descente. */
public class Piste {
    private final String id;
    private final String nom;
    private final Niveau niveau;
    private final TypePiste type;
    private boolean ouverte;
    private final List<TronconDePiste> troncons = new ArrayList<>();

    /**
     * @param id      identifiant unique
     * @param nom     nom affiché
     * @param niveau  couleur de la piste
     * @param type    type de piste
     * @param ouverte état initial
     */
    public Piste(String id, String nom, Niveau niveau, TypePiste type, boolean ouverte) {
        this.id = id;
        this.nom = nom;
        this.niveau = niveau;
        this.type = type;
        this.ouverte = ouverte;
    }

    public String getId() { return id; }

    public String getNom() { return nom; }

    public Niveau getNiveau() { return niveau; }

    public TypePiste getType() { return type; }

    public boolean estOuverte() { return ouverte; }

    public void setOuverte(boolean ouverte) { this.ouverte = ouverte; }

    /** @return les tronçons de la piste, en lecture seule. */
    public List<TronconDePiste> getTroncons() { return Collections.unmodifiableList(troncons); }

    void ajouterTroncon(TronconDePiste t) { troncons.add(t); }

    @Override
    public String toString() { return nom + " (" + niveau.libelle() + ")"; }
}
