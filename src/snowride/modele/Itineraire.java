package snowride.modele;

import java.util.List;

/** Chemin d'un point de départ à un point d'arrivée, résultat d'une recherche (P1, P2, P5, P6). */
public class Itineraire extends Chemin {
    private final double duree;

    /**
     * @param depart   point de départ
     * @param liaisons liaisons dans l'ordre
     * @param duree    durée totale (min) pour le profil utilisé lors de la recherche
     */
    public Itineraire(Point depart, List<Liaison> liaisons, double duree) {
        super(depart, liaisons);
        this.duree = duree;
    }

    /** @return la durée totale (min) calculée lors de la recherche */
    public double getDuree() { return duree; }
}
