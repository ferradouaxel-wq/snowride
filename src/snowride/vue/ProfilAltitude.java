package snowride.vue;

import snowride.modele.Chemin;
import snowride.modele.Liaison;
import snowride.modele.NiveauSkieur;
import snowride.modele.ParametresDuree;
import snowride.modele.Point;
import snowride.modele.TronconDePiste;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;

/** Dessine un itinéraire : le temps de gauche à droite, l'altitude de bas en haut, les pistes dans leur couleur. */
class ProfilAltitude extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int MARGE = 70;

    private transient Chemin chemin;
    private transient NiveauSkieur niveau;
    private transient ParametresDuree parametres;

    ProfilAltitude() {
        setPreferredSize(new Dimension(0, 250));
        setBackground(Color.WHITE);
        setVisible(false);
    }

    /** Affiche le profil d'un chemin, pour un skieur de ce niveau. */
    void montrer(Chemin chemin, NiveauSkieur niveau, ParametresDuree parametres) {
        this.chemin = chemin;
        this.niveau = niveau;
        this.parametres = parametres;
        setVisible(true);
        repaint();
    }

    /** Couleur d'une liaison : celle de la piste, ou gris pour une remontée ou un passage à pied. */
    static Color couleur(Liaison l) {
        if (!(l instanceof TronconDePiste t)) return new Color(0x55646E);
        return switch (t.getPiste().getNiveau()) {
            case VERT -> new Color(0x2E8B3A);
            case BLEU -> new Color(0x1E6BC8);
            case ROUGE -> new Color(0xD02B2B);
            case NOIR -> new Color(0x222222);
        };
    }

    @Override
    protected void paintComponent(Graphics dessin) {
        super.paintComponent(dessin);
        if (chemin == null) return;
        Graphics2D g = (Graphics2D) dessin;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        int bas = chemin.getDepart().getAltitude(), haut = bas;
        for (Liaison l : chemin.getLiaisons()) {
            bas = Math.min(bas, l.getExtremite().getAltitude());
            haut = Math.max(haut, l.getExtremite().getAltitude());
        }
        double parMinute = (getWidth() - 2.0 * MARGE) / chemin.dureeTotale(niveau, parametres);
        double parMetre = (getHeight() - 2.0 * MARGE) / Math.max(1, haut - bas);
        double temps = 0;
        List<Liaison> liaisons = chemin.getLiaisons();
        int finNom = nommer(g, null, liaisons.get(0), MARGE, hauteur(chemin.getDepart(), bas, parMetre), 0);
        for (int i = 0; i < liaisons.size(); i++) {
            Liaison l = liaisons.get(i);
            int x1 = (int) (MARGE + temps * parMinute), y1 = hauteur(l.getOrigine(), bas, parMetre);
            temps += l.duree(niveau, parametres);
            int x2 = (int) (MARGE + temps * parMinute), y2 = hauteur(l.getExtremite(), bas, parMetre);
            g.setColor(couleur(l));
            float[] tirets = l instanceof TronconDePiste ? null : new float[]{8, 7};
            g.setStroke(new BasicStroke(4, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1, tirets, 0));
            g.drawLine(x1, y1, x2, y2);
            finNom = nommer(g, l, i + 1 < liaisons.size() ? liaisons.get(i + 1) : null, x2, y2, finNom);
        }
    }

    private int hauteur(Point p, int bas, double parMetre) { return (int) (getHeight() - MARGE - (p.getAltitude() - bas) * parMetre); }

    /**
     * Marque le point situé entre deux liaisons (null au départ et à l'arrivée) ; les simples croisements de pistes sont
     * ignorés. Le nom va du côté où aucun trait ne passe, s'il reste de la place. Renvoie la fin du dernier nom écrit.
     */
    private int nommer(Graphics2D g, Liaison avant, Liaison apres, int x, int y, int finNom) {
        if (avant instanceof TronconDePiste && apres instanceof TronconDePiste) return finNom;
        Point p = avant != null ? avant.getExtremite() : apres.getOrigine();
        int venu = avant == null ? 0 : avant.getOrigine().getAltitude() - p.getAltitude();
        int suite = apres == null ? 0 : apres.getExtremite().getAltitude() - p.getAltitude();
        g.setColor(new Color(0x101820));
        g.fillOval(x - 5, y - 5, 10, 10);
        int largeur = Math.max(g.getFontMetrics().stringWidth(p.getNom()), 50);
        int debut = x - largeur / 2;                                // creux ou sommet : centré
        if (venu > 0 && suite < 0) debut = x + 8;                   // en pleine descente : à droite
        else if (venu < 0 && suite > 0) debut = x - largeur - 8;    // en pleine montée : à gauche
        debut = Math.max(8, Math.min(debut, getWidth() - largeur - 8));
        if (debut < finNom + 10) return finNom;
        boolean dessous = venu >= 0 && suite >= 0;
        g.drawString(p.getNom(), debut, dessous ? y + 22 : y - 28);
        g.drawString(p.getAltitude() + " m", debut, dessous ? y + 39 : y - 12);
        return debut + largeur;
    }
}
