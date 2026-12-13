package snowride.modele;

import java.util.List;

/** Chemin d'un point de départ à un point d'arrivée, résultat d'une recherche (P1, P2, P5, P6). */
public class Itineraire extends Chemin {

    /** Crée un itinéraire ; la durée (min) est celle du profil utilisé lors de la recherche. */
    public Itineraire(Point depart, List<Liaison> liaisons, double duree) { super(depart, liaisons, duree); }
}
