import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Carte d'un domaine réel à partir du fichier de tracé produit par outils/osm_vers_domaine.py :
 * pistes colorées par niveau, remontées en tirets, goulots en orange.
 * Lancement : java CarteDomaine.java trace.txt sortie.png "R7,R15"
 */
public class CarteDomaine {
    public static void main(String[] a) throws Exception {
        List<String> lignes = Files.readAllLines(Path.of(a[0]), StandardCharsets.UTF_8);
        Set<String> goulots = new HashSet<>(Arrays.asList(a.length > 2 ? a[2].split(",") : new String[0]));
        double minX = 1e9, maxX = -1e9, minY = 1e9, maxY = -1e9;
        for (String l : lignes) {
            String[] c = l.split(";");
            if (c[0].equals("N")) {
                double x = Double.parseDouble(c[2]), y = Double.parseDouble(c[3]);
                minX = Math.min(minX, x); maxX = Math.max(maxX, x); minY = Math.min(minY, y); maxY = Math.max(maxY, y);
            }
        }
        double marge = 250, W = 3000;
        double ech = (W - 2 * marge) / (maxX - minX), H = (maxY - minY) * ech + 2 * marge + 160;
        BufferedImage img = new BufferedImage((int) W, (int) H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(Color.WHITE); g.fillRect(0, 0, (int) W, (int) H);
        final double fx = minX, fy = maxY, fe = ech, fm = marge;
        java.util.function.Function<String, double[]> pt = s -> {
            String[] xy = s.split(",");
            return new double[]{fm + (Double.parseDouble(xy[0]) - fx) * fe, fm + (fy - Double.parseDouble(xy[1])) * fe};
        };
        Map<String, Color> couleur = Map.of("VERT", new Color(0x2E, 0x8B, 0x3A), "BLEU", new Color(0x1E, 0x6B, 0xC8),
                "ROUGE", new Color(0xD0, 0x2B, 0x2B), "NOIR", new Color(0x22, 0x22, 0x22));
        for (String l : lignes) {                 // pistes
            String[] c = l.split(";");
            if (!c[0].equals("P")) continue;
            g.setColor(couleur.get(c[1]));
            g.setStroke(new BasicStroke(6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(poly(c[2], pt));
        }
        Font f = new Font("Calibri", Font.BOLD, 34);
        List<String> nomsGoulots = new ArrayList<>();
        for (String l : lignes) {                 // remontées
            String[] c = l.split(";");
            if (!c[0].equals("R")) continue;
            boolean gl = goulots.contains(c[1]);
            g.setColor(gl ? new Color(0xE0, 0x6A, 0x10) : new Color(0x55, 0x55, 0x55));
            g.setStroke(new BasicStroke(gl ? 11f : 6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, new float[]{22, 12}, 0));
            Path2D p = poly(c[4], pt);
            g.draw(p);
            String[] pts = c[4].split(" ");
            double[] m = pt.apply(pts[pts.length / 2]), h = pt.apply(pts[pts.length - 1]);
            if (gl) { etiquette(g, c[1], h[0] + 14, h[1] - 14, f, new Color(0xB4, 0x4B, 0x0A)); nomsGoulots.add(c[1] + " " + c[3]); }
            else etiquette(g, c[1], m[0] + 10, m[1], new Font("Calibri", Font.PLAIN, 26), new Color(0x44, 0x44, 0x44));
        }
        for (String l : lignes) {                 // pieds de station
            String[] c = l.split(";");
            if (!c[0].equals("N") || !c[5].equals("PIED_DE_STATION")) continue;
            double[] q = pt.apply(c[2] + "," + c[3]);
            g.setColor(new Color(0x11, 0x11, 0x11));
            g.fill(new Ellipse2D.Double(q[0] - 11, q[1] - 11, 22, 22));
        }
        // légende
        double ly = H - 120, lx = marge;
        String[][] leg = {{"VERT", "piste verte"}, {"BLEU", "bleue"}, {"ROUGE", "rouge"}, {"NOIR", "noire"}};
        g.setFont(new Font("Calibri", Font.PLAIN, 32));
        for (String[] e : leg) {
            g.setColor(couleur.get(e[0])); g.setStroke(new BasicStroke(8f)); g.draw(new Line2D.Double(lx, ly, lx + 60, ly));
            g.setColor(Color.DARK_GRAY); g.drawString(e[1], (float) (lx + 72), (float) (ly + 11)); lx += 260;
        }
        g.setColor(new Color(0x55, 0x55, 0x55));
        g.setStroke(new BasicStroke(6f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, new float[]{22, 12}, 0));
        g.draw(new Line2D.Double(lx, ly, lx + 80, ly)); g.drawString("remontée", (float) (lx + 92), (float) (ly + 11)); lx += 300;
        g.setColor(new Color(0xE0, 0x6A, 0x10));
        g.setStroke(new BasicStroke(11f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 10, new float[]{22, 12}, 0));
        g.draw(new Line2D.Double(lx, ly, lx + 80, ly)); g.setColor(Color.DARK_GRAY);
        g.drawString("goulot des crêtes", (float) (lx + 92), (float) (ly + 11)); lx += 360;
        g.setColor(new Color(0xB4, 0x4B, 0x0A));
        g.drawString("Goulots : " + String.join(" ; ", nomsGoulots), (float) marge, (float) (ly + 70));
        g.setColor(new Color(0x11, 0x11, 0x11)); g.fill(new Ellipse2D.Double(lx, ly - 11, 22, 22));
        g.setColor(Color.DARK_GRAY); g.drawString("pied de station", (float) (lx + 34), (float) (ly + 11));
        // échelle 500 m
        double e5 = 500 * ech, ex = W - marge - e5, ey = H - 120;
        g.setColor(Color.DARK_GRAY); g.setStroke(new BasicStroke(5f));
        g.draw(new Line2D.Double(ex, ey, ex + e5, ey));
        g.draw(new Line2D.Double(ex, ey - 12, ex, ey + 12)); g.draw(new Line2D.Double(ex + e5, ey - 12, ex + e5, ey + 12));
        g.drawString("500 m", (float) (ex + e5 / 2 - 40), (float) (ey - 22));
        g.drawString("N ↑", (float) (W - marge - 40), (float) (marge - 120));
        g.dispose();
        ImageIO.write(img, "png", new File(a[1]));
        System.out.println("ok " + a[1]);
    }

    static Path2D poly(String coords, java.util.function.Function<String, double[]> pt) {
        Path2D p = new Path2D.Double();
        boolean premier = true;
        for (String s : coords.split(" ")) {
            double[] q = pt.apply(s);
            if (premier) p.moveTo(q[0], q[1]); else p.lineTo(q[0], q[1]);
            premier = false;
        }
        return p;
    }

    static void etiquette(Graphics2D g, String s, double x, double y, Font f, Color c) {
        g.setFont(f);
        FontMetrics fm = g.getFontMetrics();
        g.setColor(new Color(255, 255, 255, 220));
        g.fill(new Rectangle2D.Double(x - 4, y - fm.getAscent(), fm.stringWidth(s) + 8, fm.getAscent() + fm.getDescent()));
        g.setColor(c);
        g.drawString(s, (float) x, (float) y);
    }
}
