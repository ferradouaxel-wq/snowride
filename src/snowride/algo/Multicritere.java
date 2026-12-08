package snowride.algo;

import snowride.modele.Critere;
import snowride.modele.Graphe;
import snowride.modele.Itineraire;
import snowride.modele.Niveau;
import snowride.modele.NiveauSkieur;
import snowride.modele.ParametresDuree;
import snowride.modele.Point;

import java.util.ArrayList;
import java.util.List;

/**
 * P6 (extension) : itinéraires non dominés pour deux critères, la durée et la difficulté
 * (couleur de la piste la plus difficile empruntée).
 *
 * <p>Méthode ε-contrainte : la difficulté d'un chemin est un maximum, elle ne prend que 4 valeurs. Pour chaque
 * niveau maximal autorisé, du plus facile au plus difficile, un Dijkstra donne l'itinéraire le plus rapide ;
 * on ne le garde que s'il est strictement plus rapide que les précédents (sinon il est dominé).
 * Complexité : 4 × O((n + m) log n).
 */
public final class Multicritere {

    private Multicritere() { }

    /**
     * @param g          graphe
     * @param parametres paramètres de durée
     * @param niveau     niveau du skieur
     * @param s          départ
     * @param t          arrivée
     * @param base       graphe partiel de départ (G_ouv ou G_c)
     * @return le front de Pareto, du plus rapide au plus facile (vide si aucun itinéraire)
     */
    public static List<Itineraire> frontPareto(Graphe g, ParametresDuree parametres, NiveauSkieur niveau,
                                               Point s, Point t, FiltreLiaison base) {
        Dijkstra dj = new Dijkstra(g, parametres, niveau);
        List<Itineraire> front = new ArrayList<>();
        double meilleure = Double.POSITIVE_INFINITY;
        for (Niveau max : Niveau.values()) {
            Itineraire it = dj.plusCourtChemin(s, t, base.et(FiltreLiaison.niveauAuPlus(max)), Critere.DUREE);
            if (it != null && it.getDuree() < meilleure - 1e-9) {
                front.add(0, it);
                meilleure = it.getDuree();
            }
        }
        return front;
    }
}
