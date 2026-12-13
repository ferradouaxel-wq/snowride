package snowride.controleur;

import snowride.algo.*;
import snowride.modele.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Session du gestionnaire : toutes les actions de l'usager (départ au choix), plus l'ouverture et la fermeture
 * des éléments (UC3), l'accessibilité (UC4, P4), les goulots (F20), la simulation d'améliorations (F21),
 * le chargement (UC5) et la sauvegarde du domaine.
 */
public class SessionGestionnaire extends SessionUsager {
    private final Gestionnaire gestionnaire;

    /** Crée la session du compte connecté. */
    public SessionGestionnaire(ControleurPrincipal controleur, Gestionnaire gestionnaire, ProfilUsager profil) {
        super(controleur, null, profil);
        this.gestionnaire = gestionnaire;
    }

    @Override
    protected String titre() { return "Gestion du domaine « " + domaine().getNom() + " » (" + gestionnaire.getIdentifiant() + ")"; }

    @Override
    protected List<String> options() {
        List<String> o = new ArrayList<>(super.options());
        o.addAll(List.of("Ouvrir ou fermer une piste, un tronçon, une remontée ou un service",
                "Analyser l'accessibilité (avec fermetures simulées)", "Analyser les goulots (capacité des remontées)",
                "Simuler une amélioration de remontée", "Charger un autre domaine", "Sauvegarder le domaine"));
        return o;
    }

    @Override
    public void executer(int choix) {
        switch (choix) {
            case 7 -> changerEtat();
            case 8 -> analyserAccessibilite();
            case 9 -> analyserGoulots();
            case 10 -> simulerAmelioration();
            case 11 -> chargerDomaine();
            case 12 -> sauvegarder();
            default -> super.executer(choix);
        }
    }

    /** Le gestionnaire choisit le point de départ à chaque recherche. */
    @Override
    protected Point depart() {
        if (!domaine().estVide()) return choisirPoint("Point de départ");
        vue.afficherErreur("Le domaine est vide.");
        return null;
    }

    // ------------------------------------------------------------------ UC3 : ouvrir ou fermer

    /** Ouvre ou ferme un élément, après confirmation. Le changement est pris en compte dès la recherche suivante. */
    public void changerEtat() {
        String id = choisirElement(vue.lireTexte("Élément (identifiant ou nom de piste, remontée, service)"));
        if (id == null) return;
        String nom = domaine().nomElement(id);
        int c = vue.choisir("Que faire de " + nom + " ?", List.of("Ouvrir", "Fermer"), "Annuler");
        if (c == 0) return;
        boolean ouvrir = c == 1;
        String etat = ouvrir ? "ouvert(e)" : "fermé(e)";
        if (!vue.confirmer("Confirmez-vous : " + (ouvrir ? "ouvrir " : "fermer ") + nom + " ?")) vue.afficherMessage("Aucun changement.");
        else if (domaine().changerEtat(id, ouvrir))
            vue.afficherMessage("C'est fait : " + nom + " est maintenant " + etat + ". Les recherches en tiennent compte immédiatement.");
        else vue.afficherErreur(nom + " est déjà " + etat + " : aucun changement.");
    }

    /** Identifiant de l'élément désigné par un identifiant ou une partie de son nom, ou null. */
    private String choisirElement(String texte) {
        DomaineSkiable d = domaine();
        if (texte.isEmpty()) return null;
        if (d.getPiste(texte) != null || d.getLiaison(texte) != null || d.getService(texte) != null) return texte;
        Map<String, String> trouves = new LinkedHashMap<>();   // identifiant -> nom affiché
        for (Piste p : d.getPistes()) if (contient(p.getNom(), texte)) trouves.put(p.getId(), "piste " + p);
        for (Remontee r : d.getRemontees()) if (contient(r.getNom(), texte)) trouves.put(r.getId(), r.description());
        for (Service s : d.getServices()) if (contient(s.getNom(), texte)) trouves.put(s.getId(), "service " + s.getNom());
        List<String> ids = List.copyOf(trouves.keySet());
        if (ids.isEmpty()) {
            vue.afficherErreur("Aucun élément « " + texte + " ».");
            return null;
        }
        if (ids.size() == 1) return ids.get(0);
        int c = vue.choisir("Plusieurs éléments correspondent", List.copyOf(trouves.values()), "Annuler");
        return c == 0 ? null : ids.get(c - 1);
    }

    private static boolean contient(String nom, String texte) {
        return nom.toLowerCase(Locale.ROOT).contains(texte.toLowerCase(Locale.ROOT));
    }

    // ------------------------------------------------------------------ UC4 : accessibilité

    /** Points et zones accessibles depuis un point, arcs critiques, avec des fermetures simulées sur une copie. */
    public void analyserAccessibilite() {
        Point choisi = depart();
        if (choisi == null) return;
        DomaineSkiable d = domaine().copie();
        List<String> simulees = new ArrayList<>();
        for (String x : decouper(vue.lireTexte("Fermetures à simuler (identifiants ou noms séparés par des virgules, vide = aucune)"))) {
            String id = choisirElement(x);
            if (id == null) continue;
            d.changerEtat(id, false);
            simulees.add(d.nomElement(id));
        }
        Graphe g = d.getGraphe();
        Point s = d.getPoint(choisi.getId());
        FiltreLiaison ouvertes = FiltreLiaison.ouvertes();
        Set<Point> acces = ParcoursLargeur.descendants(g, s, ouvertes);
        vue.afficherTitre("Accessibilité depuis " + s.getNom()
                + (simulees.isEmpty() ? "" : " (fermeture simulée : " + String.join(", ", simulees) + ")"));
        vue.afficherMessage("Points accessibles : " + acces.size() + " sur " + g.nbSommets()
                + " ; points d'où l'on peut revenir ici : " + ParcoursLargeur.ascendants(g, s, ouvertes).size() + ".");
        List<Zone> coupees = d.getZones().stream().filter(z -> d.pointsDe(z).stream().noneMatch(acces::contains)).toList();
        vue.afficherMessage("Zones inaccessibles : " + enumerer(coupees, Zone::nom) + ".");
        if (acces.size() < g.nbSommets() && acces.size() <= 30)
            vue.afficherMessage("Points atteints : " + enumerer(acces, Point::getNom) + ".");
        vue.afficherMessage("Liaisons critiques (leur fermeture couperait l'accès à des points) : "
                + enumerer(ParcoursLargeur.arcsCritiques(g, s, ouvertes), l -> l.getId() + " (" + l.description() + ")") + ".");
        if (!simulees.isEmpty()) vue.afficherMessage("Simulation seulement : le domaine réel n'est pas modifié.");
    }

    // ------------------------------------------------------------------ F20 : goulots

    /** Flot maximal par zone, goulots (coupe minimale) et indicateurs I1 à I3. */
    public void analyserGoulots() {
        if (domaine().piedsDeStation().isEmpty()) {
            vue.afficherErreur("Aucun pied de station : impossible de savoir d'où partent les skieurs.");
            return;
        }
        AnalyseCapacite.Rapport r = new AnalyseCapacite(parametres()).analyser(domaine());
        vue.afficherTitre("Capacité : skieurs/h qui peuvent rejoindre chaque zone depuis le pied de station");
        List<String[]> l = new ArrayList<>();
        for (AnalyseCapacite.ResultatZone z : r.zones())
            l.add(new String[]{z.zone().nom(), z.illimite() ? "illimité (sans remontée)" : "" + z.flot(), enumerer(z.goulots(), Liaison::getId)});
        vue.afficherTableau(new String[]{"Zone", "Débit maximal (sk/h)", "Goulots (coupe minimale)"}, l);
        vue.afficherMessage("I1 = nombre de zones dont la remontée est un goulot ; I2 = part des " + r.nbCouples()
                + " itinéraires les plus rapides qui l'empruntent ; I3 = gain total si son débit augmente de "
                + AnalyseCapacite.HAUSSE_I3 + " sk/h.");
        l.clear();
        for (AnalyseCapacite.Indicateurs i : r.remontees())
            l.add(new String[]{i.remontee().getId(), i.remontee().getNom(), "" + i.remontee().getDebit(), "" + i.i1(),
                    format("%.0f %%", 100 * i.i2()), signe(i.i3())});
        vue.afficherTableau(new String[]{"Id", "Remontée", "Débit", "I1", "I2", "I3"}, l);
    }

    /** Un gain avec son signe : +900, 0 ou -200. */
    private static String signe(long gain) { return (gain > 0 ? "+" : "") + gain; }

    // ------------------------------------------------------------------ F21 : simulation

    /** Applique une ou plusieurs stratégies sur une copie et compare les flots avant et après. */
    public void simulerAmelioration() {
        List<Modification> mods = new ArrayList<>();
        do {
            String id = vue.lireTexte("Remontée à améliorer (identifiant, vide pour terminer)");
            if (id.isEmpty()) break;
            if (domaine().getLiaison(id) instanceof Remontee r) {
                Modification m = lireModification(r);
                if (m != null) mods.add(m);
            } else vue.afficherErreur("« " + id + " » n'est pas une remontée.");
        } while (vue.confirmer("Ajouter une autre modification ?"));
        if (mods.isEmpty()) {
            vue.afficherMessage("Aucune modification : rien à simuler.");
            return;
        }
        AnalyseCapacite ac = new AnalyseCapacite(parametres());
        DomaineSkiable copie = ac.simuler(domaine(), mods);
        vue.afficherTitre("Simulation : " + String.join(" ; ", mods.stream().map(Modification::description).toList()));
        List<String[]> l = new ArrayList<>();
        for (AnalyseCapacite.ResultatZone avant : ac.flots(domaine()).values()) {
            AnalyseCapacite.ResultatZone apres = ac.flotVers(copie, avant.zone());
            long gain = avant.illimite() || apres.illimite() ? 0 : apres.flot() - avant.flot();
            l.add(new String[]{avant.zone().nom(), avant.illimite() ? "illimité" : "" + avant.flot(),
                    (apres.illimite() ? "illimité" : "" + apres.flot()) + (gain == 0 ? "" : " (" + signe(gain) + ")"),
                    enumerer(apres.goulots(), Liaison::getId)});
        }
        vue.afficherTableau(new String[]{"Zone", "Avant (sk/h)", "Après (sk/h)", "Nouveaux goulots"}, l);
        vue.afficherMessage("Simulation seulement : le domaine réel n'est pas modifié.");
    }

    /** Lit la stratégie à appliquer à une remontée, ou null si le gestionnaire annule. */
    private Modification lireModification(Remontee r) {
        String id = r.getId();
        switch (vue.choisir("Stratégie pour " + r.description() + " (" + r.getDebit() + " sk/h)",
                List.of("Augmenter le débit", "Remplacer l'appareil", "Doubler (remontée parallèle)"), "Annuler")) {
            case 1: return Modification.augmenter(id, (int) vue.lireNombre("Nouveau débit (sk/h)", 1, 100000));
            case 2:
                int t = vue.choisir("Nouveau type", List.of("Tapis", "Téléski", "Télésiège", "Télécabine", "Téléphérique"), "Annuler");
                if (t == 0) return null;
                int debit = (int) vue.lireNombre("Débit (sk/h)", 1, 100000);
                return Modification.remplacer(id, TypeRemontee.values()[t - 1], debit, vue.lireNombre("Durée du trajet (min)", 0.5, 120));
            case 3: return Modification.doubler(id);
            default: return null;
        }
    }

    // ------------------------------------------------------------------ UC5 : charger, sauvegarder

    /** Charge un domaine ; en cas de refus, le domaine précédent reste actif. */
    public void chargerDomaine() {
        List<Path> fichiers = controleur.fichiersDeDomaine();
        List<String> noms = new ArrayList<>(fichiers.stream().map(p -> p.getFileName().toString()).toList());
        noms.add("Autre fichier (saisir le chemin)");
        int c = vue.choisir("Domaine à charger", noms, "Annuler");
        if (c == 0) return;
        controleur.chargerDomaine(c <= fichiers.size() ? fichiers.get(c - 1) : controleur.resoudre(vue.lireTexte("Chemin du fichier")));
    }

    /** Écrit le domaine actif, avec son état, dans un fichier au même format. */
    public void sauvegarder() {
        String nom = vue.lireTexte("Nom du fichier (vide = " + controleur.getFichierDomaine().getFileName() + ")");
        Path p = nom.isEmpty() ? controleur.getFichierDomaine() : controleur.resoudre(nom);
        if (Files.exists(p) && !vue.confirmer("Le fichier " + p.getFileName() + " existe : le remplacer ?"))
            vue.afficherMessage("Sauvegarde annulée.");
        else controleur.sauvegarderDomaine(p);
    }
}
