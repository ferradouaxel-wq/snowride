package snowride.vue;

import snowride.modele.Chemin;
import snowride.modele.Liaison;
import snowride.modele.NiveauSkieur;
import snowride.modele.ParametresDuree;
import snowride.modele.ParcoursDeGlisse;

import javax.swing.*;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.function.Supplier;

/**
 * Vue en fenêtre (Swing) : à gauche la question posée (boutons ou champ de saisie), à droite les résultats, écrits
 * en HTML, et le profil d'altitude du dernier itinéraire. Elle remplace {@link VueConsole} sans toucher au contrôleur.
 *
 * <p>Deux fils d'exécution : le contrôleur pose une question puis attend dans {@link #attendre()} ; Swing dessine la
 * fenêtre et, au clic, dépose la réponse dans la file. Tout ce qui touche à la fenêtre passe par
 * {@link SwingUtilities#invokeLater}, car Swing n'accepte les changements que depuis son propre fil.
 */
public class VueFenetre implements Vue {
    private static final Color ENCRE = new Color(0x101820), NEIGE = new Color(0xF3F8FB), TRAIT = new Color(0xC4CED5);
    private static final String STYLE = "<html><head><style>body{font-family:'Segoe UI';font-size:16pt;color:#101820;margin:20px}"
            + "h2{font-size:22pt;margin:0 0 8px 0}p{margin:4px 0}.erreur{color:#B3261E}td,th{padding:5px 9px;text-align:left}"
            + "th{background-color:#F3F8FB}</style></head><body>";

    private final JPanel question = new JPanel();
    private final JEditorPane resultats = new JEditorPane("text/html", "");
    private final ProfilAltitude profil = new ProfilAltitude();
    private final BlockingQueue<String> reponses = new LinkedBlockingQueue<>();
    private final StringBuilder page = new StringBuilder();
    private boolean nouvellePage;   // vrai après un choix dans un menu : le prochain affichage efface les anciens résultats

    /** Crée et affiche la fenêtre. */
    public VueFenetre() { SwingUtilities.invokeLater(this::construire); }

    private void construire() {
        question.setLayout(new BoxLayout(question, BoxLayout.Y_AXIS));
        question.setBackground(Color.WHITE);
        question.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        JPanel haut = new JPanel(new BorderLayout());   // garde les boutons en haut de la colonne
        haut.setBackground(Color.WHITE);
        haut.add(question, BorderLayout.NORTH);
        JScrollPane gauche = new JScrollPane(haut, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        gauche.setPreferredSize(new Dimension(360, 0));
        gauche.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, TRAIT));
        gauche.getVerticalScrollBar().setUnitIncrement(20);
        resultats.setEditable(false);
        JScrollPane centre = new JScrollPane(resultats);
        centre.setBorder(null);
        JPanel droite = new JPanel(new BorderLayout());
        droite.add(centre, BorderLayout.CENTER);
        droite.add(profil, BorderLayout.SOUTH);
        JFrame f = new JFrame("SnowRide");
        f.add(gauche, BorderLayout.WEST);
        f.add(droite, BorderLayout.CENTER);
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.setSize(1280, 860);
        f.setLocationRelativeTo(null);
        f.setVisible(true);
    }

    // ------------------------------------------------------------------ questions (colonne de gauche)

    /** Attend la réponse de l'utilisateur (appelé par le contrôleur). */
    private String attendre() {
        try {
            return reponses.take();
        } catch (InterruptedException e) {
            throw new FinDeSaisieException();
        }
    }

    /** Envoie la réponse au contrôleur et bloque les boutons : on ne répond qu'une fois à chaque question. */
    private void repondre(String reponse) {
        for (Component c : question.getComponents()) c.setEnabled(false);
        reponses.add(reponse);
    }

    /** Remplace le contenu de la colonne de gauche par un texte et des éléments de saisie. */
    private void poser(String texte, List<JComponent> elements) {
        question.removeAll();
        JLabel titre = new JLabel(enLignes(texte));
        titre.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titre.setForeground(ENCRE);
        question.add(titre);
        for (JComponent c : elements) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
            c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
            question.add(Box.createVerticalStrut(6));
            question.add(c);
        }
        question.revalidate();
        question.repaint();
        elements.get(0).requestFocusInWindow();
    }

    private JButton bouton(String texte, boolean principal, Supplier<String> reponse) {
        JButton b = new JButton(enLignes(texte));
        b.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setBackground(principal ? NEIGE : Color.WHITE);
        b.setForeground(ENCRE);
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(TRAIT), BorderFactory.createEmptyBorder(6, 12, 6, 12)));
        b.addActionListener(e -> repondre(reponse.get()));
        return b;
    }

    private String saisir(String texte, JTextField champ) {
        SwingUtilities.invokeLater(() -> {
            champ.setFont(new Font("Segoe UI", Font.PLAIN, 16));
            champ.addActionListener(e -> repondre(champ.getText().strip()));   // touche Entrée
            poser(texte, List.of(champ, bouton("Valider", true, () -> champ.getText().strip())));
        });
        return attendre();
    }

    @Override
    public void afficherMenu(String titre, List<String> options, String optionZero) {
        SwingUtilities.invokeLater(() -> {
            List<JComponent> boutons = new ArrayList<>();
            for (int i = 0; i < options.size(); i++) {
                String numero = String.valueOf(i + 1);
                boutons.add(bouton(options.get(i), true, () -> numero));
            }
            boutons.add(bouton(optionZero, false, () -> "0"));
            poser(titre, boutons);
        });
    }

    @Override
    public int lireChoix(int min, int max) {
        int c = Integer.parseInt(attendre());
        nouvellePage = true;
        return c;
    }

    @Override
    public String lireTexte(String texte) { return saisir(texte, new JTextField()); }

    @Override
    public String lireMotDePasse(String texte) { return saisir(texte, new JPasswordField()); }

    @Override
    public boolean confirmer(String texte) {
        afficherMenu(texte, List.of("Oui"), "Non");
        return attendre().equals("1");
    }

    // ------------------------------------------------------------------ résultats (à droite)

    /** Ajoute du HTML à la page de résultats, ou en commence une nouvelle après un choix dans un menu. */
    private void ecrire(String html) {
        if (nouvellePage) {
            page.setLength(0);
            SwingUtilities.invokeLater(() -> profil.setVisible(false));
            nouvellePage = false;
        }
        String contenu = STYLE + page.append(html);
        SwingUtilities.invokeLater(() -> {
            resultats.setText(contenu);
            resultats.setCaretPosition(0);
        });
    }

    /** Remplace les caractères spéciaux du HTML. */
    private static String texte(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"); }

    /** Texte d'un bouton ou d'une question, coupé en plusieurs lignes s'il est trop long pour la colonne. */
    private static String enLignes(String s) { return s.length() < 34 ? s : "<html><div style='width:215px'>" + texte(s) + "</div>"; }

    @Override
    public void afficherTitre(String titre) { ecrire("<h2>" + texte(titre) + "</h2>"); }

    @Override
    public void afficherMessage(String message) { ecrire("<p>" + texte(message) + "</p>"); }

    @Override
    public void afficherErreur(String message) { ecrire("<p class='erreur'>" + texte(message) + "</p>"); }

    @Override
    public void afficherTableau(String[] entetes, List<String[]> lignes) {
        StringBuilder s = new StringBuilder("<table cellspacing='0'><tr>");
        for (String e : entetes) s.append("<th align='left'>").append(texte(e)).append("</th>");
        for (String[] ligne : lignes) {
            s.append("</tr><tr>");
            for (String c : ligne) s.append(c.startsWith("FERMÉ") ? "<td class='erreur'>" : "<td>").append(texte(c)).append("</td>");
        }
        ecrire(s + "</tr></table>");
    }

    @Override
    public void afficherChemin(String titre, Chemin chemin, NiveauSkieur niveau, ParametresDuree parametres) {
        afficherTitre(titre);
        if (chemin.estVide()) {
            afficherMessage("Vous êtes déjà à " + chemin.getDepart().getNom() + " : aucun déplacement (0 min).");
            return;
        }
        StringBuilder s = new StringBuilder("<p>Départ : " + texte(chemin.getDepart().getNom()) + "</p><table cellspacing='0'>"
                + "<tr><th></th><th align='left'>Étape</th><th align='left'>Jusqu'à</th><th align='left'>Durée</th></tr>");
        for (Liaison l : chemin.getLiaisons())
            s.append(String.format(Locale.FRANCE, "<tr><td bgcolor='#%06X'><font color='white'><b>%s</b></font></td><td>%s</td><td>%s</td><td>%.1f min</td></tr>",
                    ProfilAltitude.couleur(l).getRGB() & 0xFFFFFF, l.getId(), texte(l.description()), texte(l.getExtremite().getNom()),
                    l.duree(niveau, parametres)));
        ecrire(s + "</table>");
        afficherMessage(String.format(Locale.FRANCE, "Arrivée : %s. Durée totale : %.1f min ; %s m de piste ; %s m de dénivelé descendu ; %d remontée(s).",
                chemin.getArrivee().getNom(), chemin.getDuree(), Vue.nombre(chemin.longueurPistes()), Vue.nombre(chemin.denivele()), chemin.nbRemontees()));
        if (chemin instanceof ParcoursDeGlisse p)
            afficherMessage(p.nbDescentes() + " descente(s) sur " + p.nbPistesDistinctes() + " piste(s) différente(s).");
        SwingUtilities.invokeLater(() -> profil.montrer(chemin, niveau, parametres));
    }
}
