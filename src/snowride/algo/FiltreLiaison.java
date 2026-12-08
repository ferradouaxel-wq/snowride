package snowride.algo;

import snowride.modele.CriteresRecherche;
import snowride.modele.Liaison;
import snowride.modele.TronconDePiste;
import snowride.modele.Niveau;

/**
 * Définit un graphe partiel (G_ouv, G_c...) sans le recopier : les algorithmes testent le filtre
 * sur chaque arc, en O(1). Une fermeture est donc prise en compte dès la recherche suivante.
 */
@FunctionalInterface
public interface FiltreLiaison {

    /**
     * @param l liaison à tester
     * @return vrai si la liaison fait partie du graphe partiel
     */
    boolean accepte(Liaison l);

    /** @return le filtre qui accepte tous les arcs (graphe complet G) */
    static FiltreLiaison toutes() { return l -> true; }

    /** @return le filtre des liaisons praticables (graphe G_ouv) */
    static FiltreLiaison ouvertes() { return Liaison::estPraticable; }

    /**
     * @param c préférences de l'usager
     * @return le filtre du graphe G_c : liaisons praticables qui respectent les préférences
     */
    static FiltreLiaison selon(CriteresRecherche c) { return l -> l.estPraticable() && c.accepte(l); }

    /**
     * @param max niveau de piste le plus difficile accepté
     * @return le filtre qui refuse les tronçons plus difficiles que max
     */
    static FiltreLiaison niveauAuPlus(Niveau max) {
        return l -> !(l instanceof TronconDePiste t) || t.getPiste().getNiveau().auPlus(max);
    }

    /**
     * @param autre second filtre
     * @return le filtre qui exige les deux
     */
    default FiltreLiaison et(FiltreLiaison autre) { return l -> accepte(l) && autre.accepte(l); }

    /**
     * @param retiree liaison à retirer
     * @return ce filtre, sans la liaison donnée (fermeture simulée)
     */
    default FiltreLiaison sauf(Liaison retiree) { return l -> l != retiree && accepte(l); }
}
