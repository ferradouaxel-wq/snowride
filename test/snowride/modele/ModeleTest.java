package snowride.modele;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.Jeux;
import snowride.donnees.ChargeurComptes;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Tests unitaires du modèle (plan de tests, section 3.1 : U1 à U10), sur le domaine exemple D1. */
class ModeleTest {
    private DomaineSkiable d;
    private ParametresDuree p;

    @BeforeEach
    void charger() {
        d = Jeux.d1();
        p = Jeux.parametres();
    }

    @Test
    @DisplayName("U1 - Durée d'un tronçon : T4 (900 m, noire) = 5,4 min (intermédiaire), 3,6 min (expert)")
    void u1() {
        Liaison t4 = d.getLiaison("T4");
        assertEquals(5.4, t4.duree(NiveauSkieur.INTERMEDIAIRE, p), 1e-9);
        assertEquals(3.6, t4.duree(NiveauSkieur.EXPERT, p), 1e-9);
    }

    @Test
    @DisplayName("U2 - Durée d'une remontée : R1 = 8 min + 5 min d'attente = 13 min")
    void u2() { assertEquals(13.0, d.getLiaison("R1").duree(NiveauSkieur.INTERMEDIAIRE, p), 1e-9); }

    @Test
    @DisplayName("U3 - Durée à pied : L1 (150 m à 3 km/h) = 3 min")
    void u3() { assertEquals(3.0, d.getLiaison("L1").duree(NiveauSkieur.DEBUTANT, p), 1e-9); }

    @Test
    @DisplayName("U4 - Praticabilité : piste Le Pic fermée => T5 et T6 non praticables ; L1 toujours praticable")
    void u4() {
        d.getPiste("P4").setOuverte(false);
        assertFalse(d.getLiaison("T5").estPraticable());
        assertFalse(d.getLiaison("T6").estPraticable());
        assertTrue(d.getLiaison("T4").estPraticable());
        assertTrue(d.getLiaison("L1").estPraticable());
    }

    @Test
    @DisplayName("U5 - Capacité : R1 = 2000 ; T4 = infinie ; R1 fermée = 0")
    void u5() {
        assertEquals(2000, d.getLiaison("R1").capacite());
        assertEquals(Liaison.CAPACITE_INFINIE, d.getLiaison("T4").capacite());
        d.changerEtat("R1", false);
        assertEquals(0, d.getLiaison("R1").capacite());
    }

    @Test
    @DisplayName("U6 - Multigraphe : succ(D) contient T4 et T5, deux arcs distincts de D vers E")
    void u6() {
        List<Liaison> succ = d.getGraphe().successeurs(d.getPoint("D").getIndice());
        assertTrue(succ.contains(d.getLiaison("T4")) && succ.contains(d.getLiaison("T5")));
        assertNotSame(d.getLiaison("T4"), d.getLiaison("T5"));
        assertSame(d.getLiaison("T4").getExtremite(), d.getLiaison("T5").getExtremite());
    }

    @Test
    @DisplayName("U7 - Filtre des critères : niveau max rouge => T4 refusé, T5 accepté ; téléski exclu => R3 refusé")
    void u7() {
        CriteresRecherche c = new CriteresRecherche().niveauMax(Niveau.ROUGE).exclure(TypeRemontee.TELESKI);
        assertFalse(c.accepte(d.getLiaison("T4")));
        assertTrue(c.accepte(d.getLiaison("T5")));
        assertFalse(c.accepte(d.getLiaison("R3")));
        assertTrue(c.accepte(d.getLiaison("R1")));
    }

    @Test
    @DisplayName("U8 - Totaux d'un chemin T4 T6 T3 : 23,0 min ; 5 600 m ; 1 150 m de dénivelé ; 0 remontée")
    void u8() {
        Itineraire it = new Itineraire(d.getPoint("D"),
                List.of(d.getLiaison("T4"), d.getLiaison("T6"), d.getLiaison("T3")), 0);
        assertEquals("23,0", Jeux.fr(it.dureeTotale(NiveauSkieur.INTERMEDIAIRE, p)));
        assertEquals(5600, it.longueurPistes(), 1e-9);
        assertEquals(1150, it.denivele());
        assertEquals(0, it.nbRemontees());
        assertThrows(IllegalArgumentException.class,
                () -> new Itineraire(d.getPoint("D"), List.of(d.getLiaison("T6")), 0), "chemin non consécutif refusé");
    }

    @Test
    @DisplayName("U9 - Mot de passe : admin / gestion => vrai ; admin / autre => faux")
    void u9() throws Exception {
        Map<String, Gestionnaire> comptes = new ChargeurComptes().charger(Jeux.DOSSIER.resolve("comptes.txt"));
        assertTrue(comptes.get("admin").verifier("gestion"));
        assertFalse(comptes.get("admin").verifier("autre"));
    }

    @Test
    @DisplayName("U10 - Copie de travail : fermer R1 sur la copie laisse le domaine d'origine inchangé")
    void u10() {
        DomaineSkiable c = d.copie();
        c.changerEtat("R1", false);
        assertFalse(((Remontee) c.getLiaison("R1")).estOuverte());
        assertTrue(((Remontee) d.getLiaison("R1")).estOuverte());
        assertEquals(d.getGraphe().nbArcs(), c.getGraphe().nbArcs());
        assertNotSame(d.getPoint("A"), c.getPoint("A"));
    }
}
