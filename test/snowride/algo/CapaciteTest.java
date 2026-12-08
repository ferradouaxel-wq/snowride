package snowride.algo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.Jeux;
import snowride.modele.DomaineSkiable;
import snowride.modele.Remontee;
import snowride.modele.TypeRemontee;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Capacité et goulots, nouveau besoin du client (plan de tests, section 3.5 : CA1 à CA6). */
class CapaciteTest {
    private final AnalyseCapacite ac = new AnalyseCapacite(Jeux.parametres());

    /** @return « flot [goulots] », par exemple « 2000 [R1] » */
    private String coupe(DomaineSkiable d, String zone) {
        AnalyseCapacite.ResultatZone r = ac.flotVers(d, d.getZone(zone));
        List<String> ids = new ArrayList<>();
        for (Remontee x : r.goulots()) ids.add(x.getId());
        return r.flot() + " " + ids;
    }

    @Test
    @DisplayName("CA1 - D1 vers le Grand Pic : 2000 skieurs/h, goulot R1")
    void ca1() { assertEquals("2000 [R1]", coupe(Jeux.d1(), "Z3")); }

    @Test
    @DisplayName("CA2 - D1, R1 remplacée (3000) : 2400 vers le Grand Pic, nouveaux goulots R2 et R3")
    void ca2() {
        DomaineSkiable d = Jeux.d1();
        DomaineSkiable s = ac.simuler(d, List.of(Modification.remplacer("R1", TypeRemontee.TELECABINE, 3000, 7)));
        assertEquals("2400 [R2, R3]", coupe(s, "Z3"));
        assertEquals("2000 [R1]", coupe(d, "Z3"), "le domaine réel n'est pas modifié");
    }

    @Test
    @DisplayName("CA3 - D1, R2 doublée : toujours 2000, goulot R1 (doubler R2 ne sert à rien)")
    void ca3() {
        DomaineSkiable s = ac.simuler(Jeux.d1(), List.of(Modification.doubler("R2")));
        assertEquals(4, s.getRemontees().size());
        assertEquals("2000 [R1]", coupe(s, "Z3"));
    }

    @Test
    @DisplayName("CA4 - D5 vers le col : 2000, goulots RE et RF")
    void ca4() { assertEquals("2000 [RE, RF]", coupe(Jeux.charger("domaine_deux_vallees.txt"), "ZC")); }

    @Test
    @DisplayName("CA5 - D5, RD remplacée et RF doublée : 2800 vers le col (goulots successifs)")
    void ca5() {
        DomaineSkiable s = ac.simuler(Jeux.charger("domaine_deux_vallees.txt"),
                List.of(Modification.remplacer("RD", TypeRemontee.TELESIEGE, 2000, 5), Modification.doubler("RF")));
        assertEquals(2800, ac.flotVers(s, s.getZone("ZC")).flot());
    }

    @Test
    @DisplayName("CA6 - D6 Le Lioran vers les crêtes : 2800, goulots R7 et R15")
    void ca6() { assertEquals("2800 [R7, R15]", coupe(Jeux.charger("domaine_lioran.txt"), "Z3")); }

    @Test
    @DisplayName("CA - Indicateurs D1 : R1 a I1 = 2 et I3 = +900 ; R2 et R3 ont I3 = 0")
    void indicateurs() {
        AnalyseCapacite.Rapport r = ac.analyser(Jeux.d1());
        AnalyseCapacite.Indicateurs r1 = r.remontees().get(0);
        assertEquals("R1", r1.remontee().getId());
        assertEquals(2, r1.i1());
        assertEquals(900, r1.i3());
        assertEquals(0, r.remontees().get(1).i3());
        assertEquals(0, r.remontees().get(2).i3());
    }
}
