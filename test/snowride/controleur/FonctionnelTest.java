package snowride.controleur;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import snowride.Jeux;
import snowride.modele.Remontee;
import snowride.vue.VueConsole;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests fonctionnels en console (plan de tests, sections 3.7 et 3.8 : F1 à F7, CL1 à CL7).
 * Une suite de saisies est envoyée au vrai programme (vue console) ; la sortie est vérifiée puis enregistrée
 * dans captures/ pour les captures d'écran du rapport.
 */
class FonctionnelTest {
    private static final Path CAPTURES = Path.of("captures");
    private ControleurPrincipal controleur;

    /** Lance le programme avec les saisies données (une par ligne) et renvoie tout ce qu'il affiche. */
    private String executer(String id, Path dossier, String domaine, String... saisies) throws IOException {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        PrintStream ps = new PrintStream(sortie, true, StandardCharsets.UTF_8);
        BufferedReader entree = new BufferedReader(new StringReader(String.join("\n", saisies) + "\n"));
        controleur = new ControleurPrincipal(new VueConsole(entree, ps, true), dossier);
        if (controleur.initialiser(domaine)) controleur.demarrer();
        String texte = sortie.toString(StandardCharsets.UTF_8);
        Files.createDirectories(CAPTURES);
        Files.writeString(CAPTURES.resolve(id + ".txt"), texte, StandardCharsets.UTF_8);
        return texte;
    }

    private String executer(String id, String domaine, String... saisies) throws IOException {
        return executer(id, Jeux.DOSSIER, domaine, saisies);
    }

    @Test
    @DisplayName("F1 - UC1 itinéraire : borne en A, arrivée « sommet » -> étapes R1 R2, durée 26,0 min")
    void f1() throws IOException {
        String s = executer("F1", "domaine_exemple.txt", "1", "1", "2", "1", "sommet", "1", "n", "0", "0");
        assertTrue(s.contains("-> Sommet du Grand Pic"));
        assertTrue(s.contains("R1   télécabine"));
        assertTrue(s.contains("R2   télésiège"));
        assertTrue(s.contains("Durée totale : 26,0 min"));
    }

    @Test
    @DisplayName("F2 - UC2 parcours de glisse depuis B, retour, 45 min : R2 T4 T7 R3 T6, 38,8 min, 3 pistes, 820 m")
    void f2() throws IOException {
        String s = executer("F2", "domaine_exemple.txt", "1", "2", "2", "2", "45", "o", "n", "0", "0");
        assertTrue(s.matches("(?s).*R2 .*T4 .*T7 .*R3 .*T6 .*"));
        assertTrue(s.contains("Durée totale : 38,8 min"));
        assertTrue(s.contains("820 m de dénivelé"));
        assertTrue(s.contains("2 descente(s) sur 3 piste(s) différente(s)"));
    }

    @Test
    @DisplayName("F3 - UC3 fermer la piste Le Pic : confirmation demandée, puis état enregistré")
    void f3() throws IOException {
        String s = executer("F3", "domaine_exemple.txt", "2", "admin", "gestion", "7", "Le Pic", "2", "o", "0", "0");
        assertTrue(s.contains("Confirmez-vous : fermer la piste Le Pic"));
        assertTrue(s.contains("maintenant fermé"));
        assertFalse(controleur.getDomaine().getPiste("P4").estOuverte());
    }

    @Test
    @DisplayName("F4 - UC4 accessibilité avec fermeture simulée de R1 : Les Loges et Grand Pic inaccessibles, domaine inchangé")
    void f4() throws IOException {
        String s = executer("F4", "domaine_exemple.txt", "2", "admin", "gestion", "8", "Pied", "R1", "0", "0");
        assertTrue(s.contains("Zones inaccessibles : Les Loges, Grand Pic."));
        assertTrue(((Remontee) controleur.getDomaine().getLiaison("R1")).estOuverte());
    }

    @Test
    @DisplayName("F5 - UC5 charger D2 : refus avec les lignes fautives ; le domaine précédent reste actif")
    void f5() throws IOException {
        int autre = new ControleurPrincipal(new snowride.vue.VueTest(), Jeux.DOSSIER).fichiersDeDomaine().size() + 1;
        String s = executer("F5", "domaine_exemple.txt", "2", "admin", "gestion", "11", String.valueOf(autre),
                "test_erreurs_format.txt", "0", "0");
        assertTrue(s.contains("Fichier refusé"));
        assertTrue(s.contains("ligne 7 : altitude « deux mille » n'est pas un entier"));
        assertTrue(s.contains("Le domaine « Domaine exemple » reste actif."));
        assertEquals("Domaine exemple", controleur.getDomaine().getNom());
    }

    @Test
    @DisplayName("F6 - Authentification : 3 mots de passe faux -> refus, retour à l'accueil")
    void f6() throws IOException {
        String s = executer("F6", "domaine_exemple.txt", "2", "admin", "a", "admin", "b", "admin", "c", "0");
        assertTrue(s.contains("essai 3 sur 3"));
        assertTrue(s.contains("Trop d'essais : retour à l'accueil."));
        assertFalse(s.contains("Gestion du domaine"));
    }

    @Test
    @DisplayName("F7 - F20 et F21 sur D6 : goulots R7 et R15, puis R7 remplacé -> 4400 vers les crêtes")
    void f7() throws IOException {
        String s = executer("F7", "domaine_lioran.txt", "2", "admin", "gestion", "9",
                "10", "R7", "2", "4", "2400", "6", "n", "0", "0");
        assertTrue(s.matches("(?s).*Crêtes \\(plus de 1650 m\\)\\s*\\|\\s*2800\\s*\\|\\s*R7, R15.*"));
        assertTrue(s.contains("R7, R15"));
        assertTrue(s.contains("4400 (+1600)"));
    }

    @Test
    @DisplayName("CL1 - D4, de A vers G (autre secteur) : aucun itinéraire, avec la cause")
    void cl1() throws IOException {
        String s = executer("CL1", "test_non_connexe.txt", "2", "admin", "gestion", "1", "Pied ouest", "Sommet est", "1", "n", "0", "0");
        assertTrue(s.contains("Aucun itinéraire de Pied ouest à Sommet est : ces deux points ne sont pas reliés"));
    }

    @Test
    @DisplayName("CL2 - Point inconnu « Sommett » : message et proposition « Sommet du Grand Pic »")
    void cl2() throws IOException {
        String s = executer("CL2", "domaine_exemple.txt", "1", "1", "2", "1", "Sommett", "1", "1", "n", "0", "0");
        assertTrue(s.contains("Point « Sommett » inconnu."));
        assertTrue(s.contains("Vouliez-vous dire"));
        assertTrue(s.contains("1. Sommet du Grand Pic"));
        assertTrue(s.contains("Durée totale : 26,0 min"));
    }

    @Test
    @DisplayName("CL3 - Saisie invalide « abc » puis 99 dans un menu : message, question reposée, pas d'arrêt")
    void cl3() throws IOException {
        String s = executer("CL3", "domaine_exemple.txt", "abc", "99", "0");
        assertTrue(s.contains("« abc » n'est pas un numéro"));
        assertTrue(s.contains("Choix « 99 » hors de la liste"));
        assertTrue(s.contains("Au revoir."));
    }

    @Test
    @DisplayName("CL4 - Parcours depuis B en 5 min au plus : message et parcours le plus court possible")
    void cl4() throws IOException {
        String s = executer("CL4", "domaine_exemple.txt", "1", "2", "2", "2", "5", "o", "n", "0", "0");
        assertTrue(s.contains("Aucun parcours de 5 min au plus n'est possible depuis Les Loges."));
        assertTrue(s.contains("Parcours le plus court possible (18,9 min)"));
    }

    @Test
    @DisplayName("CL5 - D4, départ du point isolé H : impossible de partir de ce point")
    void cl5() throws IOException {
        String s = executer("CL5", "test_non_connexe.txt", "2", "admin", "gestion", "1", "H", "Pied ouest", "1", "n", "0", "0");
        assertTrue(s.contains("impossible de partir de ce point"));
    }

    @Test
    @DisplayName("CL6 - Fermer R2 déjà fermée : message, aucun changement")
    void cl6() throws IOException {
        String s = executer("CL6", "domaine_exemple.txt", "2", "admin", "gestion", "7", "R2", "2", "o", "7", "R2", "2", "o", "0", "0");
        assertTrue(s.contains("est maintenant fermé"));
        assertTrue(s.contains("est déjà fermé(e) : aucun changement."));
    }

    @Test
    @DisplayName("CL7 - Domaine vide : avertissement, le programme reste utilisable")
    void cl7(@TempDir Path dir) throws IOException {
        Files.copy(Jeux.DOSSIER.resolve("parametres.txt"), dir.resolve("parametres.txt"));
        Files.copy(Jeux.DOSSIER.resolve("comptes.txt"), dir.resolve("comptes.txt"));
        Files.writeString(dir.resolve("vide.txt"), "DOMAINE;Domaine vide\n", StandardCharsets.UTF_8);
        String s = executer("CL7", dir, "vide.txt", "1", "0");
        assertTrue(s.contains("Avertissement : domaine vide : aucun point"));
        assertTrue(s.contains("Le domaine est vide"));
        assertTrue(s.contains("Au revoir."));
    }
}
