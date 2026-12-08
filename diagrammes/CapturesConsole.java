import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dessine les captures d'écran de la console à partir des sorties réelles du programme
 * (fichiers captures/*.txt écrits par les tests fonctionnels). Les saisies de l'utilisateur sont en vert,
 * les erreurs en jaune, les titres en bleu.
 * Lancement : java diagrammes/CapturesConsole.java captures livrable5/images
 */
public class CapturesConsole {
    static final Pattern SAISIE = Pattern.compile("^(Votre choix \\(.*?\\)|.*\\(o/n\\)|Identifiant|Mot de passe|Point d'arrivée.*?"
            + "|Point de départ.*?|Durée maximale du parcours \\(minutes\\)|Débit \\(sk/h\\)|Durée du trajet \\(min\\)"
            + "|Remontée à améliorer.*?|Chemin du fichier|Fermetures à simuler.*?|Élément.*?) : (.*)$");
    static final Color FOND = new Color(12, 12, 12), TEXTE = new Color(204, 204, 204), VERT = new Color(22, 198, 12),
            JAUNE = new Color(249, 241, 165), BLEU = new Color(97, 214, 214), BARRE = new Color(240, 240, 240);
    static final int ECHELLE = 2, TAILLE = 14;

    public static void main(String[] a) throws Exception {
        Path dossier = Path.of(a[0]), sortie = Path.of(a[1]);
        Files.createDirectories(sortie);
        // fichier de sortie, capture, plages de lignes (« - » = lignes coupées)
        String[][] figures = {
                {"cap_F1.png", "F1", "23-47"},
                {"cap_F2.png", "F2", "31-44"},
                {"cap_CL2.png", "CL2", "31-38", "48-52"},
                {"cap_F4.png", "F4", "28-38"},
                {"cap_F5.png", "F5", "39-48"},
                {"cap_F6.png", "F6", "9-19", "CL3:3-12"},
                {"cap_CL4.png", "CL4", "31-43"},
                {"cap_F7a.png", "F7", "29-61"},
                {"cap_F7b.png", "F7", "77-78", "94-106"},
                {"cap_junit.png", "junit_resultats", "1-12", "72-88"},
        };
        for (String[] f : figures) {
            List<String> l = Files.readAllLines(dossier.resolve(f[1] + ".txt"), StandardCharsets.UTF_8);
            List<String> extrait = new ArrayList<>();
            for (int k = 2; k < f.length; k++) {
                List<String> src = l;
                String plage = f[k];
                if (plage.contains(":")) {
                    src = Files.readAllLines(dossier.resolve(plage.split(":")[0] + ".txt"), StandardCharsets.UTF_8);
                    plage = plage.split(":")[1];
                }
                String[] p = plage.split("-");
                if (k > 2) extrait.add("   [...]");
                for (int i = Integer.parseInt(p[0]); i <= Math.min(Integer.parseInt(p[1]), src.size()); i++) extrait.add(src.get(i - 1));
            }
            dessiner(extrait, sortie.resolve(f[0]), f[1].startsWith("junit") ? "Invite de commandes - tester.ps1 (JUnit 5)"
                    : "Invite de commandes - java snowride.Main donnees");
            System.out.println(f[0] + " : " + extrait.size() + " lignes");
        }
    }

    static void dessiner(List<String> lignes, Path fichier, String titre) throws Exception {
        Font mono = new Font("Consolas", Font.PLAIN, TAILLE * ECHELLE), secours = new Font("Segoe UI Symbol", Font.PLAIN, TAILLE * ECHELLE);
        BufferedImage tmp = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        FontMetrics fm = tmp.createGraphics().getFontMetrics(mono);
        int cw = fm.charWidth('M'), lh = (int) (fm.getHeight() * 1.05), marge = 12 * ECHELLE, barre = 30 * ECHELLE;
        int maxc = 0;
        for (String s : lignes) maxc = Math.max(maxc, s.length());
        int w = Math.max(maxc * cw + 2 * marge, 420 * ECHELLE), h = barre + lignes.size() * lh + 2 * marge;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_LCD_HRGB);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(FOND);
        g.fillRect(0, 0, w, h);
        g.setColor(BARRE);
        g.fillRect(0, 0, w, barre);
        g.setColor(new Color(60, 60, 60));
        g.setFont(new Font("Segoe UI", Font.PLAIN, 12 * ECHELLE));
        g.drawString(titre, marge, barre / 2 + 5 * ECHELLE);
        int bx = w - 3 * 46 * ECHELLE;
        String[] boutons = {"\u2013", "\u25A1", "\u2715"};
        g.setFont(new Font("Segoe UI Symbol", Font.PLAIN, 11 * ECHELLE));
        for (int i = 0; i < 3; i++) g.drawString(boutons[i], bx + i * 46 * ECHELLE + 18 * ECHELLE, barre / 2 + 5 * ECHELLE);
        int y = barre + marge + fm.getAscent();
        for (String s : lignes) {
            Matcher m = SAISIE.matcher(s);
            if (m.matches()) {
                int coupe = s.length() - m.group(2).length();
                ecrire(g, s.substring(0, coupe), marge, y, cw, mono, secours, TEXTE);
                ecrire(g, s.substring(coupe), marge + coupe * cw, y, cw, mono, secours, VERT);
            } else {
                Color c = s.startsWith("[!]") ? JAUNE : s.startsWith("===") ? BLEU : s.contains("\u2714") || s.contains("tests successful") ? TEXTE : TEXTE;
                ecrire(g, s, marge, y, cw, mono, secours, c);
            }
            y += lh;
        }
        g.dispose();
        ImageIO.write(img, "png", fichier.toFile());
    }

    /** Écrit caractère par caractère (largeur fixe) ; les symboles absents de Consolas prennent une police de secours. */
    static void ecrire(Graphics2D g, String s, int x, int y, int cw, Font mono, Font secours, Color c) {
        g.setColor(c);
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\u2714') g.setColor(VERT);
            g.setFont(mono.canDisplay(ch) ? mono : secours);
            g.drawString(String.valueOf(ch), x + i * cw, y);
            if (ch == '\u2714') g.setColor(c);
        }
    }
}
