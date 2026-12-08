package snowride.donnees;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import snowride.Jeux;
import snowride.modele.DomaineSkiable;
import snowride.modele.Remontee;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Chargement et validation des données (plan de tests, section 3.2 : CH1 à CH9, et CL7). */
class ChargementTest {

    private static ChargeurDomaine chargeur() { return new ChargeurDomaine(Jeux.parametres()); }

    @Test
    @DisplayName("CH1 - D1 accepté : 6 points, 12 arcs, 3 remontées, aucun avertissement")
    void ch1() {
        DomaineSkiable d = Jeux.d1();
        assertEquals(6, d.getGraphe().nbSommets());
        assertEquals(12, d.getGraphe().nbArcs());
        assertEquals(3, d.getRemontees().size());
        assertTrue(d.getAvertissements().isEmpty());
    }

    @Test
    @DisplayName("CH2 - D2 refusé pour erreurs de format, aux lignes 7, 9, 11, 13, 15, 17")
    void ch2() {
        FichierInvalideException e = assertThrows(FichierInvalideException.class,
                () -> chargeur().charger(Jeux.DOSSIER.resolve("test_erreurs_format.txt")));
        assertFalse(e instanceof DonneesIncoherentesException, "erreur de format, pas d'incohérence");
        List<Integer> lignes = new ArrayList<>();
        for (String err : e.getErreurs()) lignes.add(Integer.parseInt(err.replaceAll("^ligne (\\d+).*$", "$1")));
        assertEquals(List.of(7, 9, 11, 13, 15, 17), lignes);
    }

    @Test
    @DisplayName("CH3 - D3 refusé avec 7 incohérences listées")
    void ch3() {
        DonneesIncoherentesException e = assertThrows(DonneesIncoherentesException.class,
                () -> chargeur().charger(Jeux.DOSSIER.resolve("test_incoherences.txt")));
        assertEquals(7, e.getErreurs().size());
        assertTrue(e.getErreurs().get(0).contains("T1 monte"));
    }

    @Test
    @DisplayName("CH4 - D4 accepté avec 2 avertissements (plusieurs morceaux, point isolé H)")
    void ch4() {
        DomaineSkiable d = Jeux.charger("test_non_connexe.txt");
        assertEquals(2, d.getAvertissements().size());
        assertTrue(d.getAvertissements().get(0).contains("morceaux"));
        assertTrue(d.getAvertissements().get(1).contains("point isolé : H"));
    }

    @Test
    @DisplayName("CH5 - D5 accepté : 8 points, 7 remontées")
    void ch5() {
        DomaineSkiable d = Jeux.charger("domaine_deux_vallees.txt");
        assertEquals(8, d.getGraphe().nbSommets());
        assertEquals(7, d.getRemontees().size());
    }

    @Test
    @DisplayName("CH6 - D6 Le Lioran accepté : 119 points, 19 remontées")
    void ch6() {
        DomaineSkiable d = Jeux.charger("domaine_lioran.txt");
        assertEquals(119, d.getGraphe().nbSommets());
        assertEquals(19, d.getRemontees().size());
    }

    @Test
    @DisplayName("CH7 - Débit absent : débit par défaut du type (téléski : 900)")
    void ch7(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("t.txt");
        Files.writeString(f, "DOMAINE;t\nZONE;Z;z\nPOINT;A;a;1000;PIED_DE_STATION;Z\nPOINT;B;b;1500;SOMMET;Z\n"
                + "REMONTEE;R;r;TELESKI;A;B;900;5;;OUVERTE\n", StandardCharsets.UTF_8);
        assertEquals(900, chargeur().charger(f).getRemontee("R").getDebit());
    }

    @Test
    @DisplayName("CH8 - Fichier introuvable : NoSuchFileException, rien n'est chargé")
    void ch8() {
        assertThrows(NoSuchFileException.class, () -> chargeur().charger(Jeux.DOSSIER.resolve("absent.txt")));
    }

    @Test
    @DisplayName("CH9 - Sauvegarde puis rechargement de D1 avec R2 fermée : domaine identique, R2 toujours fermée")
    void ch9(@TempDir Path dir) throws Exception {
        DomaineSkiable d = Jeux.d1();
        d.changerEtat("R2", false);
        d.changerEtat("T4", false);
        Path f1 = dir.resolve("d1.txt"), f2 = dir.resolve("d1bis.txt");
        new SauvegardeDomaine().sauvegarder(d, f1);
        DomaineSkiable r = chargeur().charger(f1);
        assertFalse(((Remontee) r.getLiaison("R2")).estOuverte());
        assertFalse(r.getLiaison("T4").estPraticable());
        assertEquals(d.getGraphe().nbSommets(), r.getGraphe().nbSommets());
        assertEquals(d.getGraphe().nbArcs(), r.getGraphe().nbArcs());
        assertEquals(d.getServices().size(), r.getServices().size());
        assertEquals(Jeux.itineraire(d, "D", "A"), Jeux.itineraire(r, "D", "A"));
        new SauvegardeDomaine().sauvegarder(r, f2);
        assertEquals(Files.readAllLines(f1), Files.readAllLines(f2), "deuxième sauvegarde identique à la première");
    }

    @Test
    @DisplayName("CL7 - Domaine vide (seule la ligne DOMAINE) : accepté avec un avertissement")
    void cl7(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("vide.txt");
        Files.writeString(f, "DOMAINE;Vide\n", StandardCharsets.UTF_8);
        DomaineSkiable d = chargeur().charger(f);
        assertTrue(d.estVide());
        assertEquals(List.of("domaine vide : aucun point"), d.getAvertissements());
    }
}
