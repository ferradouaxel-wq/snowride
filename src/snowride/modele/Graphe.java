package snowride.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Représentation mémoire du graphe : listes de successeurs et de prédécesseurs indexées par l'indice des points.
 * Mémoire O(n + m) ; les successeurs d'un point s'obtiennent en O(d⁺(x)). Les arcs restent des objets
 * {@link Liaison}, ce qui conserve l'identité des arcs parallèles du multigraphe.
 */
public class Graphe {
    private final List<Point> sommets = new ArrayList<>();
    private final List<List<Liaison>> succ = new ArrayList<>();
    private final List<List<Liaison>> pred = new ArrayList<>();
    private int nbArcs;

    /**
     * Ajoute un sommet et lui donne l'indice suivant.
     *
     * @param p point à ajouter
     */
    public void ajouterSommet(Point p) {
        p.setIndice(sommets.size());
        sommets.add(p);
        succ.add(new ArrayList<>());
        pred.add(new ArrayList<>());
    }

    /**
     * Ajoute un arc : O(1).
     *
     * @param l liaison dont l'origine et l'extrémité sont déjà des sommets du graphe
     */
    public void ajouterArc(Liaison l) {
        verifierSommet(l.getOrigine());
        verifierSommet(l.getExtremite());
        succ.get(l.getOrigine().getIndice()).add(l);
        pred.get(l.getExtremite().getIndice()).add(l);
        nbArcs++;
    }

    private void verifierSommet(Point p) {
        int i = p.getIndice();
        if (i < 0 || i >= sommets.size() || sommets.get(i) != p)
            throw new IllegalArgumentException("le point " + p.getId() + " n'est pas un sommet de ce graphe");
    }

    /** @return les arcs sortants du sommet d'indice i. */
    public List<Liaison> successeurs(int i) { return Collections.unmodifiableList(succ.get(i)); }

    /** @return les arcs entrants du sommet d'indice i. */
    public List<Liaison> predecesseurs(int i) { return Collections.unmodifiableList(pred.get(i)); }

    /** @return le point d'indice i. */
    public Point sommet(int i) { return sommets.get(i); }

    /** @return la liste des sommets, dans l'ordre des indices. */
    public List<Point> getSommets() { return Collections.unmodifiableList(sommets); }

    public int nbSommets() { return sommets.size(); }

    public int nbArcs() { return nbArcs; }
}
