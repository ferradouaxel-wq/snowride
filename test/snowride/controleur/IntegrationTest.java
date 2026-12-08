package snowride.controleur;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.Jeux;
import snowride.algo.Dijkstra;
import snowride.algo.FiltreLiaison;
import snowride.donnees.ChargeurDomaine;
import snowride.donnees.ChargeurParametres;
import snowride.modele.Critere;
import snowride.modele.DomaineSkiable;
import snowride.modele.Itineraire;
import snowride.modele.NiveauSkieur;
import snowride.modele.ParametresDuree;
import snowride.modele.ProfilUsager;
import snowride.vue.VueTest;

import static org.junit.jupiter.api.Assertions.*;

/** Tests d'intégration (plan de tests, section 3.6 : I1 à I4). */
class IntegrationTest {

    private static ControleurPrincipal controleur(VueTest vue, String domaine) {
        ControleurPrincipal c = new ControleurPrincipal(vue, Jeux.DOSSIER);
        assertTrue(c.initialiser(domaine));
        return c;
    }

    @Test
    @DisplayName("I1 - Chaîne fichier -> graphe -> algorithme : charger D1 puis D -> A = T4 T6 T3, 23,0 min")
    void i1() throws Exception {
        ParametresDuree p = new ChargeurParametres().charger(Jeux.DOSSIER.resolve("parametres.txt"));
        DomaineSkiable d = new ChargeurDomaine(p).charger(Jeux.DOSSIER.resolve("domaine_exemple.txt"));
        Itineraire it = new Dijkstra(d.getGraphe(), p, NiveauSkieur.INTERMEDIAIRE)
                .plusCourtChemin(d.getPoint("D"), d.getPoint("A"), FiltreLiaison.ouvertes(), Critere.DUREE);
        assertEquals("T4 T6 T3 23,0", Jeux.texte(it));
    }

    @Test
    @DisplayName("I2 - Vue remplaçable (MVC) : avec une vue de test sans console, la vue reçoit T4 T6 T3")
    void i2() {
        // gestionnaire : identifiant, mot de passe, action 1 (itinéraire), départ, arrivée, critère 1, pas de préférences
        VueTest vue = new VueTest("2", "admin", "gestion", "1", "Sommet du Grand Pic", "Pied de station", "1", "n", "0", "0");
        controleur(vue, "domaine_exemple.txt").demarrer();
        assertEquals(1, vue.chemins.size());
        assertEquals("T4 T6 T3", vue.chemins.get(0).identifiants());
    }

    @Test
    @DisplayName("I3 - État partagé : le gestionnaire ferme T4, puis un usager au sommet cherche D -> A : T5 T6 T3, sans redémarrer")
    void i3() {
        VueTest vue = new VueTest(
                "2", "admin", "gestion", "7", "T4", "2", "o", "0", "0",   // session gestionnaire : fermer T4, quitter
                "Pied de station", "1", "n");                              // session usager (borne en D) : vers A
        ControleurPrincipal c = controleur(vue, "domaine_exemple.txt");
        c.demarrer();
        new SessionUsager(c, c.getDomaine().getPoint("D"), new ProfilUsager(NiveauSkieur.INTERMEDIAIRE)).rechercherItineraire();
        assertEquals("T5 T6 T3", vue.chemins.get(0).identifiants());
    }

    @Test
    @DisplayName("I4 - Changer de domaine : après D1 puis D6, les recherches portent sur D6")
    void i4() {
        VueTest vue = new VueTest("N1", "1", "n");
        ControleurPrincipal c = controleur(vue, "domaine_exemple.txt");
        assertTrue(c.chargerDomaine(Jeux.DOSSIER.resolve("domaine_lioran.txt")));
        assertEquals("Le Lioran (Cantal)", c.getDomaine().getNom());
        new SessionUsager(c, c.getDomaine().piedsDeStation().get(0), new ProfilUsager(NiveauSkieur.INTERMEDIAIRE)).rechercherItineraire();
        assertEquals(1, vue.chemins.size());
        assertSame(c.getDomaine().getPoint("N1"), vue.chemins.get(0).getArrivee());
    }
}
