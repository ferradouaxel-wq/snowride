package snowride.algo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.Jeux;
import snowride.modele.Critere;
import snowride.modele.CriteresRecherche;
import snowride.modele.DomaineSkiable;
import snowride.modele.Itineraire;
import snowride.modele.Liaison;
import snowride.modele.Niveau;
import snowride.modele.NiveauSkieur;
import snowride.modele.ParcoursDeGlisse;
import snowride.modele.Point;
import snowride.modele.Service;
import snowride.modele.TypeService;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/** Algorithmes P1 à P6 sur le domaine exemple D1 (plan de tests, section 3.3 : AL1 à AL11). */
class AlgorithmesTest {
    private DomaineSkiable d;
    private Dijkstra dj;

    @BeforeEach
    void charger() {
        d = Jeux.d1();
        dj = new Dijkstra(d.getGraphe(), Jeux.parametres(), NiveauSkieur.INTERMEDIAIRE);
    }

    private Point p(String id) { return d.getPoint(id); }

    @Test
    @DisplayName("AL1 - P1 plus rapide D -> A : T4 T6 T3, 23,0 min")
    void al1() { assertEquals("T4 T6 T3 23,0", Jeux.itineraire(d, "D", "A")); }

    @Test
    @DisplayName("AL2 - P1 plus rapide A -> D : R1 R2, 26,0 min")
    void al2() { assertEquals("R1 R2 26,0", Jeux.itineraire(d, "A", "D")); }

    @Test
    @DisplayName("AL3 - P2 niveau maximal rouge, D -> A : T5 T6 T3, 23,6 min")
    void al3() {
        CriteresRecherche c = new CriteresRecherche().niveauMax(Niveau.ROUGE);
        assertEquals("T5 T6 T3 23,6", Jeux.texte(dj.plusCourtChemin(p("D"), p("A"), FiltreLiaison.selon(c), Critere.DUREE)));
    }

    @Test
    @DisplayName("AL4 - P2 niveau maximal bleu, D -> A : aucun itinéraire")
    void al4() {
        CriteresRecherche c = new CriteresRecherche().niveauMax(Niveau.BLEU);
        assertNull(dj.plusCourtChemin(p("D"), p("A"), FiltreLiaison.selon(c), Critere.DUREE));
    }

    @Test
    @DisplayName("AL5 - Départ = arrivée (B -> B) : itinéraire vide, 0 min")
    void al5() {
        Itineraire it = dj.plusCourtChemin(p("B"), p("B"), FiltreLiaison.ouvertes(), Critere.DUREE);
        assertTrue(it.estVide());
        assertEquals(0, it.getDuree());
    }

    @Test
    @DisplayName("AL6 - P4 Desc(A) avec R2 fermée : {A, B, C, E, F}")
    void al6() {
        d.changerEtat("R2", false);
        TreeSet<String> ids = new TreeSet<>();
        for (Point x : ParcoursLargeur.descendants(d.getGraphe(), p("A"), FiltreLiaison.ouvertes())) ids.add(x.getId());
        assertEquals("[A, B, C, E, F]", ids.toString());
    }

    @Test
    @DisplayName("AL7 - P4 arcs critiques depuis A : R1, T1, R2")
    void al7() {
        List<String> ids = new ArrayList<>();
        for (Liaison l : ParcoursLargeur.arcsCritiques(d.getGraphe(), p("A"), FiltreLiaison.ouvertes())) ids.add(l.getId());
        assertEquals(List.of("R1", "T1", "R2"), ids);
    }

    @Test
    @DisplayName("AL8 - P5 poste de secours le plus proche de E (postes en A et D) : A, 17,6 min")
    void al8() {
        Itineraire it = dj.plusProche(p("E"), x -> aService(x, TypeService.POSTE_DE_SECOURS), FiltreLiaison.ouvertes());
        assertEquals("A", it.getArrivee().getId());
        assertEquals("17,6", Jeux.fr(it.getDuree()));
    }

    private boolean aService(Point x, TypeService t) {
        for (Service s : d.getServices()) if (s.getPoint() == x && s.getType() == t && s.estOuvert()) return true;
        return false;
    }

    @Test
    @DisplayName("AL9 - P2 moins de remontées E -> D : T6 R2, 19,9 min (égalité à 1 remontée, la durée départage)")
    void al9() {
        assertEquals("T6 R2 19,9", Jeux.texte(dj.plusCourtChemin(p("E"), p("D"), FiltreLiaison.ouvertes(), Critere.REMONTEES)));
    }

    @Test
    @DisplayName("AL10 - P3 parcours depuis B, retour, 45 min au plus : R2 T4 T7 R3 T6, 38,8 min, 3 pistes, 820 m")
    void al10() {
        RechercheParcours r = new RechercheParcours(d.getGraphe(), Jeux.parametres(), NiveauSkieur.INTERMEDIAIRE);
        ParcoursDeGlisse pg = r.meilleurParcours(p("B"), new CriteresRecherche().dureeMax(45).retourAuDepart(true));
        assertEquals("R2 T4 T7 R3 T6", pg.identifiants());
        assertEquals("38,8", Jeux.fr(pg.getDuree()));
        assertEquals(3, pg.nbPistesDistinctes());
        assertEquals(820, pg.denivele());
        assertEquals(2, pg.nbDescentes());
        assertFalse(r.estTronquee());
    }

    @Test
    @DisplayName("AL11 - P6 front de Pareto D -> A : T4 T6 T3 (23,0, noire) et T5 T6 T3 (23,6, rouge)")
    void al11() {
        List<Itineraire> f = Multicritere.frontPareto(d.getGraphe(), Jeux.parametres(), NiveauSkieur.INTERMEDIAIRE,
                p("D"), p("A"), FiltreLiaison.ouvertes());
        assertEquals(2, f.size());
        assertEquals("T4 T6 T3 23,0", Jeux.texte(f.get(0)));
        assertEquals(Niveau.NOIR, f.get(0).niveauMax());
        assertEquals("T5 T6 T3 23,6", Jeux.texte(f.get(1)));
        assertEquals(Niveau.ROUGE, f.get(1).niveauMax());
    }
}
