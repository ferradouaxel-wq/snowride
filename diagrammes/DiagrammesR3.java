import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Diagrammes du livrable 3 (Java2D) :
 * figure 2 = architecture en packages (MVC), figure 3 = classes du modèle orientées implémentation.
 * Lancement : java DiagrammesR3.java <dossier de sortie>
 */
public class DiagrammesR3 {
    static final double S = 1.548;                       // facteur d'échelle (coordonnées de travail -> pixels)
    static final Color LINE = new Color(0x55, 0x55, 0x55);
    static final Color HEAD = new Color(0xEC, 0xEE, 0xE6);
    static final Color PKG = new Color(0xF7, 0xF8, 0xF4);
    static final Color MULT = new Color(0x55, 0x66, 0x2B);
    static final Color TXT = new Color(0x22, 0x22, 0x22);
    static final Color NEW = new Color(0xB4, 0x4B, 0x0A);  // ajouts dus au besoin « capacité »
    static final String FONT = "Calibri";
    static final double HEADER = 44, HEADER_ABS = 60, ROW = 35.5, PAD = 6, EMPTY = 30;
    static Graphics2D g;

    public static void main(String[] args) throws Exception {
        String dir = args.length > 0 ? args[0] : ".";
        packages(dir + "/fig_packages.png");
        modele(dir + "/fig_modele_implementation.png");
        System.out.println("ok");
    }

    static BufferedImage canvas(double w, double h) {
        BufferedImage img = new BufferedImage((int) (w * S), (int) (h * S), BufferedImage.TYPE_INT_RGB);
        g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, img.getWidth(), img.getHeight());
        g.scale(S, S);
        return img;
    }

    // =====================================================================  figure 2 : packages

    static void packages(String fichier) throws Exception {
        BufferedImage img = canvas(2000, 1330);

        // dépendances d'abord (les cadres passent par-dessus les extrémités)
        dashedArrow(700, 200, 600, 200, "affiche");                     // controleur -> vue
        dashedArrow(1420, 200, 1300, 200, "lance");                      // Main -> controleur
        dashedArrow(830, 360, 700, 470, "appelle");                      // controleur -> algo
        dashedArrow(1170, 360, 1300, 470, "appelle");                    // controleur -> donnees
        dashedArrow(990, 360, 990, 920, "modifie");                      // controleur -> modele
        dashedArrow(500, 800, 500, 920, "lit");                          // algo -> modele
        dashedArrow(1500, 800, 1500, 920, "construit");                  // donnees -> modele
        dashedPoly(new double[][]{{70, 360}, {70, 884}}, "lit", 80, 640);  // vue -> modele

        pkg("snowride.vue", 40, 60, 560, 300);
        cls("Vue", "«interface»", 70, 120, 230, false);
        cls("VueConsole", null, 330, 120, 230, false);
        clsDashed("VueGraphique (extension)", 70, 230, 490);

        pkg("snowride.controleur", 700, 60, 600, 300);
        cls("ControleurPrincipal", null, 730, 120, 260, false);
        cls("Session", "«abstract»", 1010, 120, 260, false);
        cls("SessionUsager", null, 730, 240, 260, false);
        cls("SessionGestionnaire", null, 1010, 240, 260, false);

        pkg("snowride", 1420, 60, 540, 300);
        cls("Main", null, 1560, 160, 260, false);

        pkg("snowride.algo", 120, 470, 840, 330);
        cls("FiltreLiaison", "«interface»", 150, 530, 250, false);
        cls("Dijkstra", null, 420, 530, 250, false);
        cls("ParcoursLargeur", null, 690, 530, 240, false);
        cls("RechercheParcours", null, 150, 640, 250, false);
        cls("Multicritere", null, 420, 640, 250, false);
        cls("FlotMaximal", "«nouveau»", 690, 640, 240, true);
        cls("AnalyseCapacite", "«nouveau»", 420, 720, 250, true);

        pkg("snowride.donnees", 1040, 470, 920, 330);
        cls("ChargeurDomaine", null, 1070, 530, 270, false);
        cls("ChargeurParametres", null, 1360, 530, 270, false);
        cls("ChargeurComptes", null, 1650, 530, 280, false);
        cls("SauvegardeDomaine", null, 1070, 640, 270, false);
        cls("FichierInvalideException", null, 1360, 640, 570, false);
        cls("DonneesIncoherentesException", null, 1360, 720, 570, false);

        pkg("snowride.modele", 40, 920, 1920, 380);
        String[][] m = {
                {"DomaineSkiable", "Graphe", "Point", "Zone", "Piste", "ParametresDuree"},
                {"Liaison «abstract»", "TronconDePiste", "Remontee", "LiaisonPietonne", "Service", "Borne"},
                {"Chemin «abstract»", "Itineraire", "ParcoursDeGlisse", "CriteresRecherche", "ProfilUsager", "Gestionnaire"}};
        for (int r = 0; r < m.length; r++)
            for (int c = 0; c < m[r].length; c++)
                cls(m[r][c], null, 70 + c * 312, 985 + r * 100, 290, false);
        text("+ 7 énumérations (Niveau, TypePiste, TypeRemontee, TypePoint, TypeService, NiveauSkieur, Critere)",
                70, 1280, new Font(FONT, Font.ITALIC, 17), new Color(0x44, 0x44, 0x44), false);

        g.dispose();
        ImageIO.write(img, "png", new File(fichier));
    }

    static void pkg(String nom, double x, double y, double w, double h) {
        Font f = new Font(FONT, Font.BOLD, 20);
        g.setFont(f);
        double tw = g.getFontMetrics().stringWidth(nom) + 24;
        g.setColor(PKG);
        g.fill(new Rectangle2D.Double(x, y, w, h));
        g.fill(new Rectangle2D.Double(x, y - 34, tw, 34));
        g.setColor(LINE);
        g.setStroke(new BasicStroke(1.8f));
        g.draw(new Rectangle2D.Double(x, y, w, h));
        g.draw(new Rectangle2D.Double(x, y - 34, tw, 34));
        text(nom, x + 12, y - 17, f, TXT, false);
    }

    static void cls(String nom, String stereo, double x, double y, double w, boolean nouveau) {
        double h = stereo == null ? 46 : 62;
        g.setColor(nouveau ? new Color(0xFB, 0xEE, 0xE4) : HEAD);
        g.fill(new Rectangle2D.Double(x, y, w, h));
        g.setColor(nouveau ? NEW : LINE);
        g.setStroke(new BasicStroke(1.6f));
        g.draw(new Rectangle2D.Double(x, y, w, h));
        boolean italique = nom.contains("«abstract»") || "«abstract»".equals(stereo) || "«interface»".equals(stereo);
        String n = nom.replace(" «abstract»", "");
        if (stereo != null) {
            text(stereo, x + w / 2, y + 16, new Font(FONT, Font.PLAIN, 15), nouveau ? NEW : new Color(0x44, 0x44, 0x44), true);
            text(n, x + w / 2, y + 40, new Font(FONT, italique ? Font.BOLD | Font.ITALIC : Font.BOLD, 19), TXT, true);
        } else {
            text(n, x + w / 2, y + h / 2, new Font(FONT, italique ? Font.BOLD | Font.ITALIC : Font.BOLD, 19), TXT, true);
        }
    }

    static void clsDashed(String nom, double x, double y, double w) {
        g.setColor(new Color(0x88, 0x88, 0x88));
        g.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{8, 6}, 0));
        g.draw(new Rectangle2D.Double(x, y, w, 46));
        text(nom, x + w / 2, y + 23, new Font(FONT, Font.ITALIC, 18), new Color(0x66, 0x66, 0x66), true);
    }

    // =====================================================================  figure 3 : modèle

    static final class Box {
        String name, stereo; double x, y, w; List<String> attrs, ops; Set<Integer> newAttr = new HashSet<>(), newOp = new HashSet<>();
        Box(String name, String stereo, double x, double y, double w, List<String> attrs, List<String> ops) {
            this.name = name; this.stereo = stereo; this.x = x; this.y = y; this.w = w; this.attrs = attrs; this.ops = ops;
        }
        double h() {
            double hh = stereo != null ? HEADER_ABS : HEADER;
            hh += attrs.isEmpty() ? EMPTY : attrs.size() * ROW + PAD;
            if (ops != null) hh += ops.isEmpty() ? EMPTY : ops.size() * ROW + PAD;
            return hh;
        }
        double b() { return y + h(); }
        double r() { return x + w; }
    }

    static List<String> L(String... s) { return Arrays.asList(s); }

    static void modele(String fichier) throws Exception {
        BufferedImage img = canvas(2000, 2640);

        Box gest = new Box("Gestionnaire", null, 40, 40, 420, L("- identifiant : String", "- empreinte : String"),
                L("+ verifier(motDePasse : String) : boolean"));
        Box dom = new Box("DomaineSkiable", null, 560, 40, 480, L("- nom : String", "- points : Map<String, Point>",
                "- liaisons : Map<String, Liaison>", "- pistes : Map<String, Piste>", "- zones : Map<String, Zone>",
                "- services : List<Service>", "- bornes : List<Borne>", "- graphe : Graphe"),
                L("+ getPoint(id : String) : Point", "+ getLiaison(id : String) : Liaison", "+ ajouter(l : Liaison) : void",
                        "+ changerEtat(id : String, ouvert : boolean) : void", "+ copie() : DomaineSkiable"));
        dom.newOp.add(4);
        Box gra = new Box("Graphe", null, 1180, 40, 440, L("- sommets : List<Point>", "- succ : List<List<Liaison>>",
                "- pred : List<List<Liaison>>"), L("+ ajouterArc(l : Liaison) : void", "+ successeurs(i : int) : List<Liaison>",
                "+ predecesseurs(i : int) : List<Liaison>", "+ nbSommets() : int"));
        Box par = new Box("ParametresDuree", null, 1440, 430, 520, L("- vitesse : EnumMap<Niveau, Double>",
                "- coefficient : EnumMap<NiveauSkieur, Double>", "- attente : EnumMap<TypeRemontee, Double>",
                "- debitDefaut : EnumMap<TypeRemontee, Integer>", "- vitessePieton : double"),
                L("+ vitesse(n : Niveau, s : NiveauSkieur) : double"));
        par.newAttr.add(3);
        Box zone = new Box("Zone", null, 40, 640, 330, L("- id : String", "- nom : String", "- points : List<Point>"), null);
        Box pt = new Box("Point", null, 480, 700, 320, L("- id : String", "- nom : String", "- altitude : int",
                "- type : TypePoint", "- zone : Zone", "- indice : int"), null);
        Box serv = new Box("Service", null, 40, 1000, 330, L("- id : String", "- nom : String", "- type : TypeService",
                "- point : Point", "- ouvert : boolean"), null);
        Box borne = new Box("Borne", null, 40, 1300, 330, L("- id : String", "- nom : String", "- point : Point"), null);
        Box liai = new Box("Liaison", "«abstract»", 840, 1100, 560, L("- id : String", "- origine : Point",
                "- extremite : Point", "- longueur : double"), L("+ estPraticable() : boolean {abstract}",
                "+ duree(p : ProfilUsager, pd : ParametresDuree) : double {abstract}", "+ capacite() : int"));
        liai.newOp.add(2);
        Box piste = new Box("Piste", null, 1500, 1080, 400, L("- id : String", "- nom : String", "- niveau : Niveau",
                "- type : TypePiste", "- ouverte : boolean", "- troncons : List<TronconDePiste>"), null);
        Box piet = new Box("LiaisonPietonne", null, 520, 1650, 270, L(), L("+ estPraticable() : boolean"));
        Box rem = new Box("Remontee", null, 870, 1650, 380, L("- nom : String", "- type : TypeRemontee",
                "- dureeTrajet : double", "- debit : int  (skieurs/h)", "- ouverte : boolean"),
                L("+ estPraticable() : boolean", "+ capacite() : int"));
        rem.newAttr.add(3); rem.newOp.add(1);
        Box tron = new Box("TronconDePiste", null, 1300, 1650, 360, L("- piste : Piste"),
                L("+ estPraticable() : boolean", "+ denivele() : int"));
        Box crit = new Box("CriteresRecherche", null, 40, 1560, 450, L("- niveauMax : Niveau",
                "- typesExclus : EnumSet<TypeRemontee>", "- pistesEvitees : Set<Piste>", "- critere : Critere",
                "- dureeMax : Double", "- nbDescentes : Integer", "- retourAuDepart : boolean"),
                L("+ accepte(l : Liaison) : boolean"));
        Box prof = new Box("ProfilUsager", null, 40, 1990, 300, L("- niveau : NiveauSkieur"), null);
        Box chem = new Box("Chemin", "«abstract»", 700, 2080, 620, L("- liaisons : List<Liaison>"),
                L("+ dureeTotale(p : ProfilUsager, pd : ParametresDuree) : double", "+ longueurPistes() : double",
                        "+ denivele() : int", "+ nbRemontees() : int"));
        Box iti = new Box("Itineraire", null, 700, 2440, 220, L(), null);
        Box parc = new Box("ParcoursDeGlisse", null, 1000, 2440, 360, L(), L("+ nbDescentes() : int", "+ nbPistesDistinctes() : int"));

        // ---- associations (dessinées avant les classes)
        diamondLine(1040, 120, 1180, 120, true); mult("1", 1162, 104);
        diamondLine(660, dom.b(), 640, pt.y, true); mult("1..*", 676, 680);
        diamondLine(590, dom.b(), 300, zone.y, true); mult("0..*", 330, 624);
        diamondLine(900, dom.b(), 1000, liai.y, true); mult("0..*", 1036, 1084);
        diamondLine(1000, dom.b(), 1640, piste.y, true); mult("0..*", 1676, 1064);
        line(480, 760, 370, 720); label("zone / points", 425, 696); mult("1", 384, 746); mult("1..*", 462, 784);
        arrow(370, 1060, 520, pt.b()); label("point", 455, 1000); mult("1", 500, 985);
        arrow(370, 1340, 620, pt.b()); label("point", 520, 1160); mult("1", 640, 985);
        arrow(1300, gra.b(), 1250, liai.y); label("succ / pred", 1290, 700); mult("0..*", 1222, 1084);
        arrow(840, 1180, 800, 900); label("origine, extremite", 760, 1040); mult("1", 822, 925);
        dashedArrow(1380, liai.y, 1600, par.b(), "utilise");
        inherit(655, piet.y, 900, liai.b());
        inherit(1060, rem.y, 1100, liai.b());
        inherit(1420, tron.y, 1320, liai.b());
        diamondLine(1720, piste.b(), 1600, tron.y, false); mult("1", 1745, piste.b() + 26); mult("1..* {ordonné}", 1660, 1625);
        arrow(810, chem.y, 862, liai.b()); label("liaisons", 870, 1980); mult("0..* {ordonné, non unique}", 690, 1455);
        inherit(810, iti.y, 850, chem.b());
        inherit(1180, parc.y, 1150, chem.b());

        for (Box b : L2(gest, dom, gra, par, zone, pt, serv, borne, liai, piste, piet, rem, tron, crit, prof, chem, iti, parc)) draw(b);

        g.dispose();
        ImageIO.write(img, "png", new File(fichier));
    }

    @SafeVarargs static <T> List<T> L2(T... t) { return Arrays.asList(t); }

    static void draw(Box b) {
        Font rowF = new Font(FONT, Font.PLAIN, 19);
        g.setFont(rowF);
        FontMetrics fm = g.getFontMetrics();
        double need = 0;
        for (String s : b.attrs) need = Math.max(need, fm.stringWidth(s));
        if (b.ops != null) for (String s : b.ops) need = Math.max(need, fm.stringWidth(s));
        if (need + 18 > b.w) System.out.println("ATTENTION largeur " + b.name + " : " + (need + 18) + " > " + b.w);
        double hh = b.stereo != null ? HEADER_ABS : HEADER, h = b.h();
        Rectangle2D r = new Rectangle2D.Double(b.x, b.y, b.w, h);
        g.setColor(Color.WHITE); g.fill(r);
        g.setColor(HEAD); g.fill(new Rectangle2D.Double(b.x, b.y, b.w, hh));
        double cx = b.x + b.w / 2;
        if (b.stereo != null) {
            text(b.stereo, cx, b.y + 17, new Font(FONT, Font.PLAIN, 16), new Color(0x44, 0x44, 0x44), true);
            text(b.name, cx, b.y + 39, new Font(FONT, Font.BOLD | Font.ITALIC, 21), TXT, true);
        } else text(b.name, cx, b.y + hh / 2, new Font(FONT, Font.BOLD, 21), TXT, true);
        g.setColor(LINE); g.setStroke(new BasicStroke(1.6f));
        g.draw(new Line2D.Double(b.x, b.y + hh, b.r(), b.y + hh));
        double y = b.y + hh;
        for (int i = 0; i < b.attrs.size(); i++) {
            text(b.attrs.get(i), b.x + 9, y + ROW / 2 + 1, rowF, b.newAttr.contains(i) ? NEW : TXT, false); y += ROW;
        }
        y += b.attrs.isEmpty() ? EMPTY : PAD;
        if (b.ops != null) {
            g.setColor(LINE); g.draw(new Line2D.Double(b.x, y, b.r(), y));
            for (int i = 0; i < b.ops.size(); i++) {
                text(b.ops.get(i), b.x + 9, y + ROW / 2 + 1, rowF, b.newOp.contains(i) ? NEW : TXT, false); y += ROW;
            }
        }
        g.setColor(LINE); g.setStroke(new BasicStroke(1.8f)); g.draw(r);
    }

    // =====================================================================  primitives

    static void stroke() { g.setColor(LINE); g.setStroke(new BasicStroke(1.4f)); }

    static void line(double x1, double y1, double x2, double y2) { stroke(); g.draw(new Line2D.Double(x1, y1, x2, y2)); }

    static void head(double x1, double y1, double x2, double y2) {
        double a = Math.atan2(y2 - y1, x2 - x1), len = 16, sp = Math.toRadians(24);
        Path2D p = new Path2D.Double();
        p.moveTo(x2 - len * Math.cos(a - sp), y2 - len * Math.sin(a - sp));
        p.lineTo(x2, y2);
        p.lineTo(x2 - len * Math.cos(a + sp), y2 - len * Math.sin(a + sp));
        g.setColor(LINE); g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)); g.draw(p);
    }

    static void arrow(double x1, double y1, double x2, double y2) { line(x1, y1, x2, y2); head(x1, y1, x2, y2); }

    static Stroke dash() { return new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, new float[]{9, 6}, 0); }

    static void dashedArrow(double x1, double y1, double x2, double y2, String lab) {
        g.setColor(LINE); g.setStroke(dash()); g.draw(new Line2D.Double(x1, y1, x2, y2));
        head(x1, y1, x2, y2);
        if (lab != null) label("«" + lab + "»", (x1 + x2) / 2 + 8, (y1 + y2) / 2 - 12);
    }

    static void dashedPoly(double[][] pts, String lab, double lx, double ly) {
        g.setColor(LINE); g.setStroke(dash());
        for (int i = 0; i + 1 < pts.length; i++) g.draw(new Line2D.Double(pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1]));
        int k = pts.length - 1;
        head(pts[k - 1][0], pts[k - 1][1], pts[k][0], pts[k][1]);
        labelLeft("«" + lab + "»", lx, ly);
    }

    static void diamondLine(double x1, double y1, double x2, double y2, boolean filled) {
        double a = Math.atan2(y2 - y1, x2 - x1), len = 24, half = 7, cx = Math.cos(a), cy = Math.sin(a);
        double mx = x1 + cx * len / 2, my = y1 + cy * len / 2;
        Path2D p = new Path2D.Double();
        p.moveTo(x1, y1); p.lineTo(mx - cy * half, my + cx * half); p.lineTo(x1 + cx * len, y1 + cy * len);
        p.lineTo(mx + cy * half, my - cx * half); p.closePath();
        line(x1 + cx * len, y1 + cy * len, x2, y2);
        g.setColor(filled ? LINE : Color.WHITE); g.fill(p); stroke(); g.draw(p);
    }

    static void inherit(double x1, double y1, double x2, double y2) {
        double a = Math.atan2(y2 - y1, x2 - x1), len = 18, half = 9, cx = Math.cos(a), cy = Math.sin(a);
        double bx = x2 - cx * len, by = y2 - cy * len;
        line(x1, y1, bx, by);
        Path2D p = new Path2D.Double();
        p.moveTo(x2, y2); p.lineTo(bx - cy * half, by + cx * half); p.lineTo(bx + cy * half, by - cx * half); p.closePath();
        g.setColor(Color.WHITE); g.fill(p); stroke(); g.draw(p);
    }

    static void text(String s, double cx, double cy, Font f, Color c, boolean center) {
        g.setFont(f); g.setColor(c);
        FontMetrics fm = g.getFontMetrics();
        double w = fm.stringWidth(s), x = center ? cx - w / 2 : cx, y = cy + (fm.getAscent() - fm.getDescent()) / 2.0;
        g.drawString(s, (float) x, (float) y);
    }

    static void label(String s, double cx, double cy) {
        Font f = new Font(FONT, Font.PLAIN, 17); g.setFont(f);
        double w = g.getFontMetrics().stringWidth(s);
        g.setColor(Color.WHITE); g.fill(new Rectangle2D.Double(cx - w / 2 - 3, cy - 10, w + 6, 20));
        text(s, cx, cy, f, new Color(0x44, 0x44, 0x44), true);
    }

    static void labelLeft(String s, double x, double cy) {
        Font f = new Font(FONT, Font.PLAIN, 17); g.setFont(f);
        double w = g.getFontMetrics().stringWidth(s);
        g.setColor(Color.WHITE); g.fill(new Rectangle2D.Double(x - 3, cy - 10, w + 6, 20));
        text(s, x, cy, f, new Color(0x44, 0x44, 0x44), false);
    }

    static void mult(String s, double cx, double cy) { text(s, cx, cy, new Font(FONT, Font.PLAIN, 16), MULT, true); }
}
