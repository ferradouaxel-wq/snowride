import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import javax.imageio.ImageIO;

/**
 * Transforme le texte source d'un livrable (balisage simple) en word/document.xml, avec le style du livrable 2.
 *
 * Balisage : "# " titre 1, "## " titre 2, "- " puce, "|| 20,30,50" début de tableau (largeurs en %),
 * "| a | b" ligne de tableau (la première est l'en-tête), "!KICKER", "!TITLE", "!EQUIPE", "!IMG fichier|largeur cm|légende",
 * "!CODE" ... "!ENDCODE", "!PAGEBREAK". En ligne : **gras**, `code`.
 *
 * Lancement : java GenererDocx.java source.txt gabarit_document.xml gabarit_rels.xml dossier_images dossier_sortie
 */
public class GenererDocx {
    static final int LARGEUR = 9638;                       // largeur utile de la page (twips)
    static StringBuilder sb = new StringBuilder();
    static int idImage = 100, idDessin = 10;
    static boolean sources = false;
    static List<String[]> images = new ArrayList<>();      // {rId, nomMedia, cheminSource}

    public static void main(String[] a) throws Exception {
        List<String> src = Files.readAllLines(Path.of(a[0]), StandardCharsets.UTF_8);
        String gabarit = Files.readString(Path.of(a[1]), StandardCharsets.UTF_8);
        String rels = Files.readString(Path.of(a[2]), StandardCharsets.UTF_8);
        Path dossierImages = Path.of(a[3]), sortie = Path.of(a[4]);
        Files.createDirectories(sortie.resolve("media"));

        for (int i = 0; i < src.size(); i++) {
            String l = src.get(i);
            if (l.isBlank()) continue;
            if (l.startsWith("|| ")) {                     // tableau
                String[] pc = l.substring(3).split(",");
                List<String[]> lignes = new ArrayList<>();
                while (i + 1 < src.size() && src.get(i + 1).startsWith("| ")) {
                    i++;
                    String[] c = src.get(i).substring(2).split(" \\| ", -1);
                    lignes.add(c);
                }
                tableau(pc, lignes);
            } else if (l.startsWith("!CODE")) {
                List<String> code = new ArrayList<>();
                while (!src.get(++i).startsWith("!ENDCODE")) code.add(src.get(i));
                for (int k = 0; k < code.size(); k++) codeLigne(code.get(k), k == 0, k == code.size() - 1);
            } else if (l.startsWith("!KICKER ")) {
                sb.append("<w:p><w:pPr><w:spacing w:after=\"120\"/></w:pPr><w:r><w:rPr><w:b/><w:bCs/><w:color w:val=\"000000\"/><w:spacing w:val=\"20\"/><w:sz w:val=\"20\"/><w:szCs w:val=\"20\"/></w:rPr><w:t>")
                  .append(esc(l.substring(8))).append("</w:t></w:r></w:p>");
            } else if (l.startsWith("!TITLE ")) {
                sb.append("<w:p><w:pPr><w:pStyle w:val=\"Titre\"/></w:pPr><w:r><w:t>").append(esc(l.substring(7))).append("</w:t></w:r></w:p>");
            } else if (l.startsWith("!EQUIPE ")) {
                sb.append("<w:p><w:pPr><w:spacing w:after=\"120\" w:line=\"276\" w:lineRule=\"auto\"/></w:pPr><w:r><w:rPr><w:color w:val=\"6B6B6B\"/></w:rPr><w:t>")
                  .append(esc(l.substring(8))).append("</w:t></w:r></w:p>");
            } else if (l.startsWith("!PAGEBREAK")) {
                sb.append("<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>");
            } else if (l.startsWith("!IMG ")) {
                String[] p = l.substring(5).split("\\|");
                image(dossierImages.resolve(p[0]), sortie, Double.parseDouble(p[1]), p[2]);
            } else if (l.startsWith("## ")) {
                sb.append("<w:p><w:pPr><w:pStyle w:val=\"Titre2\"/></w:pPr>").append(runs(l.substring(3), null)).append("</w:p>");
            } else if (l.startsWith("# ")) {
                sources = l.substring(2).trim().equals("Sources");
                sb.append("<w:p><w:pPr><w:pStyle w:val=\"Titre1\"/></w:pPr>").append(runs(l.substring(2), null)).append("</w:p>");
            } else if (l.startsWith("- ") && sources) {     // sources : puces serrées, en petit
                sb.append("<w:p><w:pPr><w:pStyle w:val=\"Paragraphedeliste\"/><w:numPr><w:ilvl w:val=\"0\"/><w:numId w:val=\"2\"/></w:numPr><w:spacing w:after=\"0\" w:line=\"240\" w:lineRule=\"auto\"/></w:pPr>")
                  .append(runs(l.substring(2), "")).append("</w:p>");
            } else if (l.startsWith("- ")) {
                sb.append("<w:p><w:pPr><w:pStyle w:val=\"Paragraphedeliste\"/><w:numPr><w:ilvl w:val=\"0\"/><w:numId w:val=\"2\"/></w:numPr><w:spacing w:after=\"60\" w:line=\"264\" w:lineRule=\"auto\"/><w:jc w:val=\"both\"/></w:pPr>")
                  .append(runs(l.substring(2), null)).append("</w:p>");
            } else {
                sb.append("<w:p><w:pPr><w:spacing w:after=\"120\" w:line=\"276\" w:lineRule=\"auto\"/><w:jc w:val=\"both\"/></w:pPr>")
                  .append(runs(l, null)).append("</w:p>");
            }
        }

        // document.xml : en-tête et sectPr repris du gabarit (en-tête avec logo, pied de page)
        int debut = gabarit.indexOf("<w:body>") + "<w:body>".length();
        Matcher m = Pattern.compile("<w:sectPr[^>]*>(?:(?!<w:sectPr).)*?</w:sectPr>\\s*</w:body>", Pattern.DOTALL).matcher(gabarit);
        String sect = null;
        while (m.find()) sect = m.group();
        String doc = gabarit.substring(0, debut) + sb + sect + gabarit.substring(gabarit.indexOf("</w:body>") + "</w:body>".length());
        Files.writeString(sortie.resolve("document.xml"), doc, StandardCharsets.UTF_8);

        // relations : on retire les images du livrable 2, on ajoute les nôtres
        rels = rels.replaceAll("<Relationship [^>]*Target=\"media/image[13]\\.png\"/>", "");
        StringBuilder nouv = new StringBuilder();
        for (String[] im : images)
            nouv.append("<Relationship Id=\"").append(im[0]).append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" Target=\"media/")
                .append(im[1]).append("\"/>");
        rels = rels.replace("</Relationships>", nouv + "</Relationships>");
        Files.writeString(sortie.resolve("document.xml.rels"), rels, StandardCharsets.UTF_8);
        System.out.println("ok : " + images.size() + " image(s)");
    }

    // --------------------------------------------------------------------------------- blocs

    static void tableau(String[] pc, List<String[]> lignes) {
        int n = pc.length;
        int[] w = new int[n];
        int total = 0;
        for (int k = 0; k < n; k++) { w[k] = (int) Math.round(LARGEUR * Double.parseDouble(pc[k].trim()) / 100.0); total += w[k]; }
        w[n - 1] += LARGEUR - total;
        sb.append("<w:tbl><w:tblPr><w:tblW w:w=\"").append(LARGEUR).append("\" w:type=\"dxa\"/><w:tblBorders>");
        for (String b : List.of("top", "left", "bottom", "right", "insideH", "insideV"))
            sb.append("<w:").append(b).append(" w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"BFBFBF\"/>");
        sb.append("</w:tblBorders><w:tblLayout w:type=\"fixed\"/><w:tblCellMar><w:left w:w=\"10\" w:type=\"dxa\"/><w:right w:w=\"10\" w:type=\"dxa\"/></w:tblCellMar><w:tblLook w:val=\"0000\" w:firstRow=\"0\" w:lastRow=\"0\" w:firstColumn=\"0\" w:lastColumn=\"0\" w:noHBand=\"0\" w:noVBand=\"0\"/></w:tblPr><w:tblGrid>");
        for (int x : w) sb.append("<w:gridCol w:w=\"").append(x).append("\"/>");
        sb.append("</w:tblGrid>");
        for (int r = 0; r < lignes.size(); r++) {
            boolean entete = r == 0;
            String[] c = lignes.get(r);
            if (c.length != n) throw new IllegalStateException("ligne de tableau à " + c.length + " cellules au lieu de " + n + " : " + String.join(" | ", c));
            sb.append("<w:tr><w:trPr><w:cantSplit/>").append(entete ? "<w:tblHeader/>" : "").append("</w:trPr>");
            for (int k = 0; k < n; k++) {
                sb.append("<w:tc><w:tcPr><w:tcW w:w=\"").append(w[k]).append("\" w:type=\"dxa\"/><w:tcBorders>");
                for (String b : List.of("top", "left", "bottom", "right"))
                    sb.append("<w:").append(b).append(" w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"BFBFBF\"/>");
                sb.append("</w:tcBorders>");
                if (entete) sb.append("<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"EEF0E8\"/>");
                sb.append("<w:tcMar><w:top w:w=\"50\" w:type=\"dxa\"/><w:left w:w=\"90\" w:type=\"dxa\"/><w:bottom w:w=\"50\" w:type=\"dxa\"/><w:right w:w=\"90\" w:type=\"dxa\"/></w:tcMar></w:tcPr>");
                sb.append("<w:p><w:pPr><w:spacing w:after=\"20\" w:line=\"245\" w:lineRule=\"auto\"/></w:pPr>")
                  .append(runs(c[k].trim(), entete ? "b" : "")).append("</w:p></w:tc>");
            }
            sb.append("</w:tr>");
        }
        sb.append("</w:tbl><w:p><w:pPr><w:spacing w:after=\"80\"/></w:pPr></w:p>");
    }

    static void codeLigne(String t, boolean premier, boolean dernier) {
        sb.append("<w:p><w:pPr><w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"F3F4EF\"/><w:spacing w:before=\"")
          .append(premier ? 60 : 0).append("\" w:after=\"").append(dernier ? 140 : 0).append("\" w:line=\"240\" w:lineRule=\"auto\"/><w:ind w:left=\"120\"/></w:pPr>")
          .append("<w:r><w:rPr><w:rFonts w:ascii=\"Consolas\" w:hAnsi=\"Consolas\" w:cs=\"Consolas\"/><w:sz w:val=\"17\"/><w:szCs w:val=\"17\"/></w:rPr><w:t xml:space=\"preserve\">")
          .append(esc(t)).append("</w:t></w:r></w:p>");
    }

    static void image(Path fichier, Path sortie, double largeurCm, String legende) throws Exception {
        BufferedImage img = ImageIO.read(fichier.toFile());
        long cx = Math.round(largeurCm * 360000), cy = Math.round(cx * (double) img.getHeight() / img.getWidth());
        String rid = "rId" + (idImage++), nom = "livrable3_" + fichier.getFileName();
        Files.copy(fichier, sortie.resolve("media").resolve(nom), StandardCopyOption.REPLACE_EXISTING);
        images.add(new String[]{rid, nom});
        int id = idDessin++;
        sb.append("<w:p><w:pPr><w:keepNext/><w:spacing w:before=\"120\" w:after=\"60\"/><w:jc w:val=\"center\"/></w:pPr><w:r><w:rPr><w:noProof/></w:rPr><w:drawing>")
          .append("<wp:inline distT=\"0\" distB=\"0\" distL=\"0\" distR=\"0\"><wp:extent cx=\"").append(cx).append("\" cy=\"").append(cy).append("\"/>")
          .append("<wp:effectExtent l=\"0\" t=\"0\" r=\"0\" b=\"0\"/><wp:docPr id=\"").append(id).append("\" name=\"Image ").append(id).append("\"/>")
          .append("<wp:cNvGraphicFramePr><a:graphicFrameLocks xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" noChangeAspect=\"1\"/></wp:cNvGraphicFramePr>")
          .append("<a:graphic xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\"><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">")
          .append("<pic:pic xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">")
          .append("<pic:nvPicPr><pic:cNvPr id=\"0\" name=\"").append(esc(nom)).append("\"/><pic:cNvPicPr><a:picLocks noChangeAspect=\"1\" noChangeArrowheads=\"1\"/></pic:cNvPicPr></pic:nvPicPr>")
          .append("<pic:blipFill><a:blip r:embed=\"").append(rid).append("\"/><a:srcRect/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>")
          .append("<pic:spPr bwMode=\"auto\"><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"").append(cx).append("\" cy=\"").append(cy).append("\"/></a:xfrm>")
          .append("<a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></pic:spPr></pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>");
        sb.append("<w:p><w:pPr><w:spacing w:before=\"60\" w:after=\"200\"/><w:jc w:val=\"center\"/></w:pPr><w:r><w:rPr><w:i/><w:iCs/><w:color w:val=\"6B6B6B\"/><w:sz w:val=\"19\"/><w:szCs w:val=\"19\"/></w:rPr><w:t>")
          .append(esc(insecables(legende))).append("</w:t></w:r></w:p>");
    }

    // --------------------------------------------------------------------------------- texte en ligne

    static final Pattern INLINE = Pattern.compile("\\*\\*(.+?)\\*\\*|`([^`]+)`");

    /** Découpe une ligne en runs : **gras**, `code` ; mode "b" = tout en gras, "" = taille de tableau, null = normal. */
    static String runs(String t, String mode) {
        StringBuilder r = new StringBuilder();
        Matcher m = INLINE.matcher(t);
        int pos = 0;
        while (m.find()) {
            if (m.start() > pos) r.append(run(t.substring(pos, m.start()), mode, false, false));
            if (m.group(1) != null) r.append(run(m.group(1), mode, true, false));
            else r.append(run(m.group(2), mode, false, true));
            pos = m.end();
        }
        if (pos < t.length()) r.append(run(t.substring(pos), mode, false, false));
        return r.toString();
    }

    static String run(String t, String mode, boolean gras, boolean code) {
        StringBuilder p = new StringBuilder();
        if (gras || "b".equals(mode)) p.append("<w:b/><w:bCs/>");
        if (code) p.append("<w:rFonts w:ascii=\"Consolas\" w:hAnsi=\"Consolas\" w:cs=\"Consolas\"/>");
        if (mode != null) p.append("<w:sz w:val=\"").append(code ? 17 : 19).append("\"/><w:szCs w:val=\"").append(code ? 17 : 19).append("\"/>");
        else if (code) p.append("<w:sz w:val=\"19\"/><w:szCs w:val=\"19\"/>");
        String texte = code ? t : insecables(t);
        return "<w:r>" + (p.length() > 0 ? "<w:rPr>" + p + "</w:rPr>" : "") + "<w:t xml:space=\"preserve\">" + esc(texte) + "</w:t></w:r>";
    }

    /** Typographie française : espace insécable avant « : ; ? ! % » et à l'intérieur des guillemets. */
    static String insecables(String t) {
        return t.replace(" :", " :").replace(" ;", " ;").replace(" ?", " ?").replace(" !", " !")
                .replace(" %", " %").replace("« ", "« ").replace(" »", " »");
    }

    static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
