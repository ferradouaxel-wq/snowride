package snowride.algo;

import snowride.modele.CriteresRecherche;
import snowride.modele.Liaison;
import snowride.modele.Niveau;

/**
 * Définit un graphe partiel (G_ouv, G_c...) sans le recopier : les algorithmes testent le filtre
 * sur chaque arc, en O(1). Une fermeture est donc prise en compte dès la recherche suivante.
 */
@FunctionalInterface
public interface FiltreLiaison {

    /** Vrai si la liaison fait partie du graphe partiel. */
    boolean accepte(Liaison l);

    /** Le graphe complet G. */
    static FiltreLiaison toutes() { return l -> true; }

    /** Le graphe G_ouv : liaisons praticables. */
    static FiltreLiaison ouvertes() { return Liaison::estPraticable; }

    /** Le graphe G_c : liaisons praticables qui respectent les préférences. */
    static FiltreLiaison selon(CriteresRecherche c) { return l -> l.estPraticable() && c.accepte(l); }

    /** Refuse les tronçons plus difficiles que max. */
    static FiltreLiaison niveauAuPlus(Niveau max) { return new CriteresRecherche().niveauMax(max)::accepte; }

    /** Ce filtre et un second. */
    default FiltreLiaison et(FiltreLiaison autre) { return l -> accepte(l) && autre.accepte(l); }

    /** Ce filtre, sans la liaison donnée (fermeture simulée). */
    default FiltreLiaison sauf(Liaison retiree) { return l -> l != retiree && accepte(l); }
}
