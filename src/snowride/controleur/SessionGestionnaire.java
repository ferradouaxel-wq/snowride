package snowride.controleur;

import snowride.algo.AnalyseCapacite;
import snowride.algo.FiltreLiaison;
import snowride.algo.Modification;
import snowride.algo.ParcoursLargeur;
import snowride.modele.DomaineSkiable;
import snowride.modele.Gestionnaire;
import snowride.modele.Liaison;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.ProfilUsager;
import snowride.modele.Remontee;
import snowride.modele.Service;
import snowride.modele.TypeRemontee;
import snowride.modele.Zone;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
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

    /**
     * @param controleur   contrôleur principal
     * @param gestionnaire compte connecté
     * @param profil       niveau utilisé pour les durées
     */
    public SessionGestionnaire(ControleurPrincipal controleur, Gestionnaire gestionnaire, ProfilUsager profil) {
        super(controleur, null, profil);
        this.gestionnaire = gestionnaire;
    }

    @Override
    protected String titre() { return "Gestion du domaine « " + domaine().getNom() + " » (" + gestionnaire.getIdentifiant() + ")"; }

    @Override
    protected List<String> options() {
        List<String> o = super.options();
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
        if (domaine().estVide()) {
            vue.afficherErreur("Le domaine est vide.");
            return null;
        }
        return choisirPoint("Point de départ");
    }

    // ------------------------------------------------------------------ UC3 : ouvrir ou fermer

    /** Ouvre ou ferme un élément, après confirmation. Le changement est pris en compte dès la recherche suivante. */
    public void changerEtat() {
        String id = choisirElement(vue.lireTexte("Élément (identifiant ou nom de piste, remontée, service)"));
        if (id == null) return;
        String nom = domaine().nomElement(id);
        vue.afficherMenu("Que faire de " + nom + " ?", List.of("Ouvrir", "Fermer"), "Annuler");
        int c = vue.lireChoix(0, 2);
        if (c == 0) return;
        boolean ouvrir = c == 1;
        if (!vue.confirmer("Confirmez-vous : " + (ouvrir ? "ouvrir " : "fermer ") + nom + " ?")) {
            vue.afficherMessage("Aucun changement.");
            return;
        }
        if (domaine().changerEtat(id, ouvrir))
            vue.afficherMessage("C'est fait : " + nom + " est maintenant " + (ouvrir ? "ouvert(e)." : "fermé(e).")
                    + " Les recherches en tiennent compte immédiatement.");
        else vue.afficherErreur(nom + " est déjà " + (ouvrir ? "ouvert(e)" : "fermé(e)") + " : aucun changement.");
    }

    /** @return l'identifiant de l'élément désigné par un identifiant ou un nom, ou null */
    private String choisirElement(String texte) {
        if (texte.isEmpty()) return null;
        DomaineSkiable d = domaine();
        if (d.getPiste(texte) != null || d.getLiaison(texte) != null) return texte;
        for (Service s : d.getServices()) if (s.getId().equals(texte)) return texte;
        List<String> ids = new ArrayList<>(), noms = new ArrayList<>();
        String t = texte.toLowerCase(Locale.ROOT);
        for (Piste p : d.getPistes()) if (p.getNom().toLowerCase(Locale.ROOT).contains(t)) { ids.add(p.getId()); noms.add("piste " + p); }
        for (Remontee r : d.getRemontees()) if (r.getNom().toLowerCase(Locale.ROOT).contains(t)) { ids.add(r.getId()); noms.add(r.description()); }
        for (Service s : d.getServices()) if (s.getNom().toLowerCase(Locale.ROOT).contains(t)) { ids.add(s.getId()); noms.add("service " + s.getNom()); }
        if (ids.isEmpty()) {
            vue.afficherErreur("Aucun élément « " + texte + " ».");
            return null;
        }
        if (ids.size() == 1) return ids.get(0);
        vue.afficherMenu("Plusieurs éléments correspondent", noms, "Annuler");
        int c = vue.lireChoix(0, ids.size());
        return c == 0 ? null : ids.get(c - 1);
    }

    // ------------------------------------------------------------------ UC4 : accessibilité

    /** Points et zones accessibles depuis un point, arcs critiques, avec des fermetures simulées sur une copie. */
    public void analyserAccessibilite() {
        Point s0 = depart();
        if (s0 == null) return;
        String f = vue.lireTexte("Fermetures à simuler (identifiants ou noms séparés par des virgules, vide = aucune)");
        DomaineSkiable d = domaine().copie();
        List<String> simulees = new ArrayList<>();
        for (String x : f.split(",")) {
            if (x.isBlank()) continue;
            String id = choisirElement(x.strip());
            if (id == null) continue;
            d.changerEtat(id, false);
            simulees.add(d.nomElement(id));
        }
        Point s = d.getPoint(s0.getId());
        FiltreLiaison ouv = FiltreLiaison.ouvertes();
        Set<Point> desc = ParcoursLargeur.descendants(d.getGraphe(), s, ouv);
        Set<Point> asc = ParcoursLargeur.ascendants(d.getGraphe(), s, ouv);
        vue.afficherTitre("Accessibilité depuis " + s.getNom() + (simulees.isEmpty() ? "" : " (fermeture simulée : " + String.join(", ", simulees) + ")"));
        vue.afficherMessage("Points accessibles : " + desc.size() + " sur " + d.getGraphe().nbSommets()
                + " ; points d'où l'on peut revenir ici : " + asc.size() + ".");
        List<String> inaccessibles = new ArrayList<>();
        for (Zone z : d.getZones()) {
            boolean ok = false;
            for (Point p : d.pointsDe(z)) if (desc.contains(p)) { ok = true; break; }
            if (!ok) inaccessibles.add(z.getNom());
        }
        vue.afficherMessage("Zones inaccessibles : " + (inaccessibles.isEmpty() ? "aucune" : String.join(", ", inaccessibles)) + ".");
        if (desc.size() < d.getGraphe().nbSommets() && desc.size() <= 30) {
            List<String> l = new ArrayList<>();
            for (Point p : desc) l.add(p.getNom());
            vue.afficherMessage("Points atteints : " + String.join(", ", l) + ".");
        }
        List<Liaison> crit = ParcoursLargeur.arcsCritiques(d.getGraphe(), s, ouv);
        List<String> c = new ArrayList<>();
        for (Liaison l : crit) c.add(l.getId() + " (" + l.description() + ")");
        vue.afficherMessage("Liaisons critiques (leur fermeture couperait l'accès à des points) : "
                + (c.isEmpty() ? "aucune" : String.join(", ", c)) + ".");
        if (!simulees.isEmpty()) vue.afficherMessage("Simulation seulement : le domaine réel n'est pas modifié.");
    }

    // ------------------------------------------------------------------ F20 : goulots

    /** Flot maximal par zone, goulots (coupe minimale) et indicateurs I1 à I3. */
    public void analyserGoulots() {
        DomaineSkiable d = domaine();
        if (d.piedsDeStation().isEmpty()) {
            vue.afficherErreur("Aucun pied de station : impossible de savoir d'où partent les skieurs.");
            return;
        }
        AnalyseCapacite.Rapport r = new AnalyseCapacite(parametres()).analyser(d);
        vue.afficherTitre("Capacité : skieurs/h qui peuvent rejoindre chaque zone depuis le pied de station");
        List<String[]> l = new ArrayList<>();
        for (AnalyseCapacite.ResultatZone z : r.zones())
            l.add(new String[]{z.zone().getNom(), z.illimite() ? "illimité (sans remontée)" : String.valueOf(z.flot()), ids(z.goulots())});
        vue.afficherTableau(new String[]{"Zone", "Débit maximal (sk/h)", "Goulots (coupe minimale)"}, l);
        vue.afficherMessage("I1 = nombre de zones dont la remontée est un goulot ; I2 = part des " + r.nbCouples()
                + " itinéraires les plus rapides qui l'empruntent ; I3 = gain total si son débit augmente de "
                + AnalyseCapacite.HAUSSE_I3 + " sk/h.");
        l = new ArrayList<>();
        for (AnalyseCapacite.Indicateurs i : r.remontees())
            l.add(new String[]{i.remontee().getId(), i.remontee().getNom(), String.valueOf(i.remontee().getDebit()),
                    String.valueOf(i.i1()), String.format(Locale.FRANCE, "%.0f %%", 100 * i.i2()),
                    (i.i3() > 0 ? "+" : "") + i.i3()});
        vue.afficherTableau(new String[]{"Id", "Remontée", "Débit", "I1", "I2", "I3"}, l);
    }

    // ------------------------------------------------------------------ F21 : simulation

    /** Applique une ou plusieurs stratégies sur une copie et compare les flots avant et après. */
    public void simulerAmelioration() {
        DomaineSkiable d = domaine();
        List<Modification> mods = new ArrayList<>();
        do {
            String id = vue.lireTexte("Remontée à améliorer (identifiant, vide pour terminer)");
            if (id.isEmpty()) break;
            if (!(d.getLiaison(id) instanceof Remontee r)) {
                vue.afficherErreur("« " + id + " » n'est pas une remontée.");
                continue;
            }
            vue.afficherMenu("Stratégie pour " + r.description() + " (" + r.getDebit() + " sk/h)",
                    List.of("Augmenter le débit", "Remplacer l'appareil", "Doubler (remontée parallèle)"), "Annuler");
            switch (vue.lireChoix(0, 3)) {
                case 1 -> mods.add(Modification.augmenter(id, (int) vue.lireNombre("Nouveau débit (sk/h)", 1, 100000)));
                case 2 -> {
                    vue.afficherMenu("Nouveau type", List.of("Tapis", "Téléski", "Télésiège", "Télécabine", "Téléphérique"), "Annuler");
                    int t = vue.lireChoix(0, 5);
                    if (t == 0) continue;
                    int debit = (int) vue.lireNombre("Débit (sk/h)", 1, 100000);
                    double duree = vue.lireNombre("Durée du trajet (min)", 0.5, 120);
                    mods.add(Modification.remplacer(id, TypeRemontee.values()[t - 1], debit, duree));
                }
                case 3 -> mods.add(Modification.doubler(id));
                default -> { }
            }
        } while (vue.confirmer("Ajouter une autre modification ?"));
        if (mods.isEmpty()) {
            vue.afficherMessage("Aucune modification : rien à simuler.");
            return;
        }
        AnalyseCapacite ac = new AnalyseCapacite(parametres());
        Map<Zone, AnalyseCapacite.ResultatZone> avant = ac.flots(d);
        DomaineSkiable apres = ac.simuler(d, mods);
        List<String> desc = new ArrayList<>();
        for (Modification m : mods) desc.add(m.description());
        vue.afficherTitre("Simulation : " + String.join(" ; ", desc));
        List<String[]> l = new ArrayList<>();
        for (Zone z : avant.keySet()) {
            AnalyseCapacite.ResultatZone a = avant.get(z), b = ac.flotVers(apres, apres.getZone(z.getId()));
            long delta = b.flot() - a.flot();
            l.add(new String[]{z.getNom(), a.illimite() ? "illimité" : String.valueOf(a.flot()),
                    b.illimite() ? "illimité" : b.flot() + (delta != 0 && !a.illimite() ? " (" + (delta > 0 ? "+" : "") + delta + ")" : ""),
                    ids(b.goulots())});
        }
        vue.afficherTableau(new String[]{"Zone", "Avant (sk/h)", "Après (sk/h)", "Nouveaux goulots"}, l);
        vue.afficherMessage("Simulation seulement : le domaine réel n'est pas modifié.");
    }

    // ------------------------------------------------------------------ UC5 : charger, sauvegarder

    /** Charge un domaine ; en cas de refus, le domaine précédent reste actif. */
    public void chargerDomaine() {
        List<Path> fichiers = controleur.fichiersDeDomaine();
        List<String> noms = new ArrayList<>();
        for (Path p : fichiers) noms.add(p.getFileName().toString());
        noms.add("Autre fichier (saisir le chemin)");
        vue.afficherMenu("Domaine à charger", noms, "Annuler");
        int c = vue.lireChoix(0, noms.size());
        if (c == 0) return;
        Path p = c <= fichiers.size() ? fichiers.get(c - 1) : controleur.resoudre(vue.lireTexte("Chemin du fichier"));
        controleur.chargerDomaine(p);
    }

    /** Écrit le domaine actif, avec son état, dans un fichier au même format. */
    public void sauvegarder() {
        String nom = vue.lireTexte("Nom du fichier (vide = " + controleur.getFichierDomaine().getFileName() + ")");
        Path p = nom.isEmpty() ? controleur.getFichierDomaine() : controleur.resoudre(nom);
        if (Files.exists(p) && !vue.confirmer("Le fichier " + p.getFileName() + " existe : le remplacer ?")) {
            vue.afficherMessage("Sauvegarde annulée.");
            return;
        }
        controleur.sauvegarderDomaine(p);
    }
}
