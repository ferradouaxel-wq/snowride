package snowride.algo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.Jeux;
import snowride.modele.DomaineSkiable;
import snowride.modele.Itineraire;
import snowride.modele.NiveauSkieur;
import snowride.modele.Service;
import snowride.modele.TypeService;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Recherches après modification de l'état du domaine (plan de tests, section 3.4 : EM1 à EM6).
 * Le graphe n'est jamais reconstruit : le changement est pris en compte dès la recherche suivante.
 */
class EtatDomaineTest {
    private DomaineSkiable d;

    @BeforeEach
    void charger() { d = Jeux.d1(); }

    @Test
    @DisplayName("EM1 - Tronçon T4 fermé ; D -> A : T5 T6 T3, 23,6 min")
    void em1() {
        assertTrue(d.changerEtat("T4", false));
        assertEquals("T5 T6 T3 23,6", Jeux.itineraire(d, "D", "A"));
    }

    @Test
    @DisplayName("EM2 - Piste Le Pic fermée ; D -> A : T4 T7 L2 T3, 23,6 min")
    void em2() {
        d.changerEtat("P4", false);
        assertEquals("T4 T7 L2 T3 23,6", Jeux.itineraire(d, "D", "A"));
    }

    @Test
    @DisplayName("EM3 - Remontée R2 fermée ; A -> D : aucun itinéraire")
    void em3() {
        d.changerEtat("R2", false);
        assertEquals("aucun", Jeux.itineraire(d, "A", "D"));
    }

    @Test
    @DisplayName("EM4 - R2 rouverte ; A -> D : R1 R2, 26,0 min")
    void em4() {
        d.changerEtat("R2", false);
        assertTrue(d.changerEtat("R2", true));
        assertEquals("R1 R2 26,0", Jeux.itineraire(d, "A", "D"));
    }

    @Test
    @DisplayName("EM5 - Poste de secours de A fermé ; le plus proche de E devient D, 19,9 min")
    void em5() {
        d.changerEtat("S1", false);
        Itineraire it = new Dijkstra(d.getGraphe(), Jeux.parametres(), NiveauSkieur.INTERMEDIAIRE).plusProche(d.getPoint("E"),
                x -> {
                    for (Service s : d.getServices())
                        if (s.getPoint() == x && s.getType() == TypeService.POSTE_DE_SECOURS && s.estOuvert()) return true;
                    return false;
                }, FiltreLiaison.ouvertes());
        assertEquals("D", it.getArrivee().getId());
        assertEquals("19,9", Jeux.fr(it.getDuree()));
    }

    @Test
    @DisplayName("EM6 - R1 fermée : flot vers le Grand Pic = 0")
    void em6() {
        d.changerEtat("R1", false);
        assertEquals(0, new AnalyseCapacite(Jeux.parametres()).flotVers(d, d.getZone("Z3")).flot());
    }
}
