import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

/** Redessine le diagramme de classes conceptuel de SnowRide (coordonnées en repère 2000 x 1472). */
public class Diagram {
    static final int W = 3096, H = 2279;
    static final double S = 3096.0 / 2000.0;
    static final Color LINE = new Color(0x55, 0x55, 0x55);
    static final Color HEAD = new Color(0xEC, 0xEE, 0xE6);
    static final Color MULT = new Color(0x55, 0x66, 0x2B);
    static final Color TXT = new Color(0x22, 0x22, 0x22);
    static final String FONT = "Calibri";
    static Graphics2D g;

    static final double HEADER = 44, HEADER_ABS = 60, ROW = 35.5, PAD = 6, EMPTY = 38;

    static class Box {
        String name; boolean abs; double x, y, w; List<String> attrs; List<String> ops;
        double h;
        Box(String n, boolean a, double x, double y, double w, List<String> at, List<String> op) {
            name = n; abs = a; this.x = x; this.y = y; this.w = w; attrs = at; ops = op;
            double hh = a ? HEADER_ABS : HEADER;
            hh += attrs.isEmpty() ? EMPTY : attrs.size() * ROW + PAD;
            if (ops != null) hh += ops.size() * ROW + PAD;
            h = hh;
        }
        double bottom() { return y + h; }
    }

    static List<String> L(String... s) { return Arrays.asList(s); }

    public static void main(String[] args) throws Exception {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, W, H);
        g.scale(S, S);

        Box gest = new Box("Gestionnaire", false, 74, 46, 185, L("identifiant : texte", "motDePasse : texte"), null);
        Box dom = new Box("DomaineSkiable", false, 594, 64, 171, L("nom : texte"), null);
        Box par = new Box("ParametresDuree", false, 1125, 28, 333, L("vitessePieton : km/h"),
                L("vitesse(niveau, niveauSkieur) : km/h", "attente(typeRemontee) : min"));
        Box prof = new Box("ProfilUsager", false, 1704, 64, 202, L("niveau : NiveauSkieur"), null);
        Box crit = new Box("CriteresRecherche", false, 1561, 380, 408, L("niveauMax : Niveau",
                "typesRemontéeExclus : TypeRemontee [0..*]", "critère : Critere", "duréeMax : réel (min) [0..1]",
                "nbDescentesVisé : entier [0..1]", "retourAuDépart : booléen"), null);
        Box zone = new Box("Zone", false, 88, 478, 118, L("nom : texte"), null);
        Box point = new Box("Point", false, 449, 443, 185, L("nom : texte", "altitude : entier (m)", "type : TypePoint"), null);
        Box piste = new Box("Piste", false, 1127, 425, 171, L("nom : texte", "niveau : Niveau", "type : TypePiste", "ouverte : booléen"), null);
        Box infra = new Box("Service", false, 28, 855, 237, L("nom : texte", "type : TypeService", "ouverte : booléen"), null);
        Box borne = new Box("Borne", false, 384, 873, 117, L("nom : texte"), null);
        Box liai = new Box("Liaison", true, 740, 859, 234, L("longueur : réel (m)", "/praticable : booléen"), L("durée(profil) : réel (min)"));
        Box chem = new Box("Chemin", true, 1521, 871, 290, L("/duréeTotale : réel (min)", "/longueurPistes : réel (m)",
                "/déniveléDescendu : entier (m)", "/nbRemontées : entier"), null);
        Box rem = new Box("Remontee", false, 413, 1254, 217, L("nom : texte", "type : TypeRemontee", "duréeTrajet : réel (min)", "ouverte : booléen"), null);
        Box pieton = new Box("LiaisonPietonne", false, 792, 1307, 169, L(), null);
        Box tron = new Box("TronconDePiste", false, 1113, 1307, 198, L("/dénivelé : entier (m)"), null);
        Box itin = new Box("Itineraire", false, 1474, 1307, 108, L(), null);
        Box parc = new Box("ParcoursDeGlisse", false, 1717, 1289, 254, L("/nbDescentes : entier", "/nbPistesDistinctes : entier"), null);

        double lb = liai.bottom(), cb = chem.bottom();

        // ---- Associations simples
        line(259, 105, 594, 105); label("gère", 426, 94); mult("0..*", 287, 118); mult("1..*", 563, 91);
        line(765, 105, 1125, 105); label("utilise", 912, 94); mult("1", 794, 118); mult("1", 1096, 91);

        // ---- Compositions du domaine (losange plein côté DomaineSkiable)
        diamondLine(612, 146, 200, 478, true); mult("1", 597, 156); mult("0..*", 230, 468);
        diamondLine(664, 146, 568, 443, true); mult("1", 646, 172); mult("1..*", 589, 418);
        diamondLine(690, 146, 838, 859, true); mult("1", 682, 178); mult("0..*", 846, 828);
        diamondLine(738, 146, 1127, 467, true); mult("1", 748, 174); mult("0..*", 1109, 424);

        // ---- Zone regroupe Point (agrégation)
        diamondLine(206, 520, 449, 520, false); label("regroupe", 292, 509); mult("0..1", 236, 533); mult("1..*", 420, 506);

        // ---- Navigabilités (flèche ouverte côté cible)
        arrow(1778, 380, 1800, 146); label("pour", 1769, 253); mult("1", 1786, 173); mult("0..*", 1792, 351);
        arrow(1561, 514, 1298, 519); label("pistes évitées", 1377, 505); mult("0..*", 1530, 498); mult("0..*", 1327, 531);
        arrow(1690, 871, 1735, 639); label("calculé selon", 1663, 745); mult("1", 1719, 665); mult("0..*", 1706, 844);
        arrow(207, 855, 458, 597); label("situé à", 304, 715); mult("1", 434, 608); mult("0..*", 235, 843);
        arrow(456, 873, 521, 597); label("placée à", 456, 724); mult("1", 503, 621); mult("0..*", 472, 848);
        arrow(779, 859, 587, 597); label("origine", 653, 719); mult("1", 591, 628); mult("0..*", 768, 829);
        arrow(808, 859, 612, 597); label("extrémité", 753, 716); mult("1", 620, 628); mult("0..*", 801, 826);
        arrow(1521, 888, 634, 548); label("arrivée", 1051, 711); mult("1", 656, 569); mult("0..*", 1498, 881);
        arrow(1521, 905, 634, 565); label("départ", 1051, 739); mult("1", 656, 589); mult("0..*", 1498, 902);
        arrow(1521, 968, 974, 946); label("suite de", 1216, 947); mult("0..*", 1491, 954);
        multLeft("0..* {ordonné, non unique}", 982, 975);

        // ---- Piste regroupe ses tronçons (agrégation : losange vide)
        diamondLine(1213, piste.bottom(), 1213, 1307, false); mult("1", 1199, piste.bottom() + 29);
        multLeft("1..* {ordonné}", 1222, 1278);

        // ---- Héritages (triangle vide côté parent)
        inherit(600, 1254, 788, lb); inherit(875, 1307, 860, lb); inherit(1175, 1307, 940, lb);
        inherit(1545, 1307, 1625, cb); inherit(1815, 1289, 1720, cb);

        for (Box b : L2(gest, dom, par, prof, crit, zone, point, piste, infra, borne, liai, chem, rem, pieton, tron, itin, parc)) draw(b);

        // ---- Énumérations (zones libres : sous ParametresDuree, et sous Service)
        drawEnum("Niveau", 1050, 215, 155, L("VERT", "BLEU", "ROUGE", "NOIR"));
        drawEnum("TypeRemontee", 1222, 215, 155, L("TAPIS", "TELESKI", "TELESIEGE", "TELECABINE", "TELEPHERIQUE"));
        drawEnum("Critere", 1394, 215, 155, L("DUREE", "LONGUEUR", "NB_REMONTEES"));
        drawEnum("TypePoint", 28, 1045, 180, L("PIED_DE_STATION", "GARE", "CROISEMENT", "SOMMET"));
        drawEnum("TypePiste", 28, 1219, 180, L("CLASSIQUE", "SNOWPARK", "LIAISON"));
        drawEnum("TypeService", 222, 1045, 180, L("RESTAURATION", "TOILETTES", "SALLE_HORS_SAC", "POSTE_DE_SECOURS"));
        drawEnum("NiveauSkieur", 222, 1219, 180, L("DEBUTANT", "INTERMEDIAIRE", "CONFIRME", "EXPERT"));

        g.dispose();
        ImageIO.write(img, "png", new File(args[0]));
        System.out.println("ok " + args[0]);
    }

    @SafeVarargs static <T> List<T> L2(T... t) { return Arrays.asList(t); }

    static void stroke() { g.setColor(LINE); g.setStroke(new BasicStroke(1.4f)); }

    static void line(double x1, double y1, double x2, double y2) { stroke(); g.draw(new Line2D.Double(x1, y1, x2, y2)); }

    static void arrow(double x1, double y1, double x2, double y2) {
        line(x1, y1, x2, y2);
        double a = Math.atan2(y2 - y1, x2 - x1), len = 16, sp = Math.toRadians(24);
        Path2D p = new Path2D.Double();
        p.moveTo(x2 - len * Math.cos(a - sp), y2 - len * Math.sin(a - sp));
        p.lineTo(x2, y2);
        p.lineTo(x2 - len * Math.cos(a + sp), y2 - len * Math.sin(a + sp));
        stroke(); g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(p);
    }

    /** Ligne avec losange à l'extrémité (x1, y1). */
    static void diamondLine(double x1, double y1, double x2, double y2, boolean filled) {
        double a = Math.atan2(y2 - y1, x2 - x1), len = 24, half = 7;
        double cx = Math.cos(a), cy = Math.sin(a);
        double mx = x1 + cx * len / 2, my = y1 + cy * len / 2;
        Path2D p = new Path2D.Double();
        p.moveTo(x1, y1);
        p.lineTo(mx - cy * half, my + cx * half);
        p.lineTo(x1 + cx * len, y1 + cy * len);
        p.lineTo(mx + cy * half, my - cx * half);
        p.closePath();
        line(x1 + cx * len, y1 + cy * len, x2, y2);
        g.setColor(filled ? LINE : Color.WHITE); g.fill(p);
        stroke(); g.draw(p);
    }

    static void inherit(double x1, double y1, double x2, double y2) {
        double a = Math.atan2(y2 - y1, x2 - x1), len = 18, half = 9;
        double cx = Math.cos(a), cy = Math.sin(a);
        double bx = x2 - cx * len, by = y2 - cy * len;
        line(x1, y1, bx, by);
        Path2D p = new Path2D.Double();
        p.moveTo(x2, y2);
        p.lineTo(bx - cy * half, by + cx * half);
        p.lineTo(bx + cy * half, by - cx * half);
        p.closePath();
        g.setColor(Color.WHITE); g.fill(p); stroke(); g.draw(p);
    }

    static void text(String s, double cx, double cy, Font f, Color c, boolean center) {
        g.setFont(f); g.setColor(c);
        FontMetrics fm = g.getFontMetrics();
        double w = fm.stringWidth(s);
        double x = center ? cx - w / 2 : cx;
        double y = cy + (fm.getAscent() - fm.getDescent()) / 2.0;
        g.drawString(s, (float) x, (float) y);
    }

    static void label(String s, double cx, double cy) {
        Font f = new Font(FONT, Font.PLAIN, 17);
        g.setFont(f);
        double w = g.getFontMetrics().stringWidth(s);
        g.setColor(Color.WHITE);
        g.fill(new Rectangle2D.Double(cx - w / 2 - 3, cy - 9, w + 6, 18));
        text(s, cx, cy, f, new Color(0x44, 0x44, 0x44), true);
    }

    static void mult(String s, double cx, double cy) { text(s, cx, cy, new Font(FONT, Font.PLAIN, 16), MULT, true); }

    static void multLeft(String s, double x, double cy) { text(s, x, cy, new Font(FONT, Font.PLAIN, 16), MULT, false); }

    /** Cadre «enumeration» compact : une valeur par ligne. */
    static void drawEnum(String name, double x, double y, double w, List<String> values) {
        Font valF = new Font(FONT, Font.PLAIN, 16);
        g.setFont(valF);
        double need = 0;
        for (String s : values) need = Math.max(need, g.getFontMetrics().stringWidth(s));
        g.setFont(new Font(FONT, Font.BOLD, 19));
        need = Math.max(need, g.getFontMetrics().stringWidth(name));
        if (need + 18 > w) System.out.println("ATTENTION : " + name + " demande " + (need + 18) + " > " + w);
        double hh = 48, row = 23, h = hh + values.size() * row + 8;
        Rectangle2D r = new Rectangle2D.Double(x, y, w, h);
        g.setColor(Color.WHITE); g.fill(r);
        g.setColor(HEAD); g.fill(new Rectangle2D.Double(x, y, w, hh));
        text("«enumeration»", x + w / 2, y + 15, new Font(FONT, Font.PLAIN, 14), new Color(0x44, 0x44, 0x44), true);
        text(name, x + w / 2, y + 34, new Font(FONT, Font.BOLD, 19), TXT, true);
        g.setColor(LINE); g.setStroke(new BasicStroke(1.6f));
        g.draw(new Line2D.Double(x, y + hh, x + w, y + hh));
        double yy = y + hh + 4;
        for (String s : values) { text(s, x + 9, yy + row / 2, valF, TXT, false); yy += row; }
        g.setStroke(new BasicStroke(1.8f)); g.draw(r);
    }

    static void draw(Box b) {
        Font rowF = new Font(FONT, Font.PLAIN, 20);
        g.setFont(rowF);
        FontMetrics fm = g.getFontMetrics();
        double need = 0;
        for (String s : b.attrs) need = Math.max(need, fm.stringWidth(s));
        if (b.ops != null) for (String s : b.ops) need = Math.max(need, fm.stringWidth(s));
        b.w = Math.max(b.w, need + 18);

        double hh = b.abs ? HEADER_ABS : HEADER;
        Rectangle2D r = new Rectangle2D.Double(b.x, b.y, b.w, b.h);
        g.setColor(Color.WHITE); g.fill(r);
        g.setColor(HEAD); g.fill(new Rectangle2D.Double(b.x, b.y, b.w, hh));
        double cx = b.x + b.w / 2;
        if (b.abs) {
            text("«abstract»", cx, b.y + 17, new Font(FONT, Font.PLAIN, 16), new Color(0x44, 0x44, 0x44), true);
            text(b.name, cx, b.y + 39, new Font(FONT, Font.BOLD | Font.ITALIC, 21), TXT, true);
        } else {
            text(b.name, cx, b.y + hh / 2, new Font(FONT, Font.BOLD, 21), TXT, true);
        }
        stroke(); g.setStroke(new BasicStroke(1.6f));
        g.draw(new Line2D.Double(b.x, b.y + hh, b.x + b.w, b.y + hh));
        double y = b.y + hh;
        for (String s : b.attrs) { text(s, b.x + 9, y + ROW / 2 + 1, rowF, TXT, false); y += ROW; }
        y += b.attrs.isEmpty() ? EMPTY : PAD;
        if (b.ops != null) {
            g.setColor(LINE); g.setStroke(new BasicStroke(1.6f));
            g.draw(new Line2D.Double(b.x, y, b.x + b.w, y));
            for (String s : b.ops) { text(s, b.x + 9, y + ROW / 2 + 1, rowF, TXT, false); y += ROW; }
        }
        g.setColor(LINE); g.setStroke(new BasicStroke(1.8f)); g.draw(r);
    }
}
