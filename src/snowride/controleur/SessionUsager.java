package snowride.controleur;

import snowride.algo.Dijkstra;
import snowride.algo.FiltreLiaison;
import snowride.algo.Multicritere;
import snowride.algo.ParcoursLargeur;
import snowride.algo.RechercheParcours;
import snowride.modele.Critere;
import snowride.modele.CriteresRecherche;
import snowride.modele.DomaineSkiable;
import snowride.modele.Itineraire;
import snowride.modele.Liaison;
import snowride.modele.Niveau;
import snowride.modele.ParcoursDeGlisse;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.ProfilUsager;
import snowride.modele.Remontee;
import snowride.modele.Service;
import snowride.modele.TronconDePiste;
import snowride.modele.TypeRemontee;
import snowride.modele.TypeService;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Session de l'usager d'une borne : itinéraire (P1, P2), parcours de glisse (P3), service le plus proche (P5),
 * comparaison durée / difficulté (P6), consultation du domaine. Le départ est le point de la borne.
 */
public class SessionUsager extends Session {
    private final Point borne;

    /**
     * @param controleur contrôleur principal
     * @param borne      point où se trouve la borne (départ des recherches), null pour le demander à chaque fois
     * @param profil     niveau de l'usager
     */
    public SessionUsager(ControleurPrincipal controleur, Point borne, ProfilUsager profil) {
        super(controleur, profil);
        this.borne = borne;
    }

    @Override
    protected String titre() {
        return "Borne SnowRide - vous êtes à : " + borne.getNom() + " (niveau " + profil.getNiveau().libelle() + ")";
    }

    @Override
    protected List<String> options() {
        return new ArrayList<>(List.of("Rechercher un itinéraire", "Proposer un parcours de glisse",
                "Trouver le service le plus proche", "Comparer les itinéraires (durée / difficulté)",
                "Consulter le domaine", "Changer mon niveau de ski"));
    }

    @Override
    public void executer(int choix) {
        switch (choix) {
            case 1 -> rechercherItineraire();
            case 2 -> proposerParcours();
            case 3 -> serviceLePlusProche();
            case 4 -> comparerItineraires();
            case 5 -> consulterDomaine();
            case 6 -> profil.setNiveau(controleur.choisirNiveau());
            default -> throw new IllegalArgumentException("action inconnue : " + choix);
        }
    }

    /** @return le point de départ des recherches (la borne pour l'usager) */
    protected Point depart() {
        return domaine().getPoint(borne.getId()) != null ? domaine().getPoint(borne.getId()) : borne;
    }

    /** @return un point choisi par son nom, ou null si l'utilisateur annule */
    protected Point choisirPoint(String question) { return new SelecteurPoint(vue, domaine()).choisir(question); }

    // ------------------------------------------------------------------ P1, P2 : itinéraire

    /** UC1 : itinéraire vers un point, selon un critère et des préférences. */
    public void rechercherItineraire() {
        Point s = depart();
        if (s == null) return;
        Point t = choisirPoint("Point d'arrivée");
        if (t == null) return;
        vue.afficherMenu("Critère", List.of("Le plus rapide", "Le moins de remontées", "Le plus court en distance"), "Le plus rapide");
        int c = vue.lireChoix(0, 3);
        CriteresRecherche cr = new CriteresRecherche().critere(c <= 1 ? Critere.DUREE : c == 2 ? Critere.REMONTEES : Critere.DISTANCE);
        if (vue.confirmer("Ajouter des préférences (niveau maximal, remontées ou pistes à éviter) ?")) lirePreferences(cr);
        Dijkstra dj = new Dijkstra(domaine().getGraphe(), parametres(), profil.getNiveau());
        Itineraire it = dj.plusCourtChemin(s, t, FiltreLiaison.selon(cr), cr.getCritere());
        if (it == null) {
            vue.afficherErreur("Aucun itinéraire de " + s.getNom() + " à " + t.getNom() + " : " + cause(s, t, cr));
            return;
        }
        vue.afficherChemin("Itinéraire " + cr.getCritere().libelle() + " : " + s.getNom() + " -> " + t.getNom(),
                it, profil.getNiveau(), parametres());
    }

    /** Explique pourquoi aucun itinéraire n'existe (CL1, CL5). */
    protected String cause(Point s, Point t, CriteresRecherche cr) {
        DomaineSkiable d = domaine();
        if (d.getGraphe().successeurs(s.getIndice()).isEmpty())
            return "impossible de partir de ce point, aucune piste ni remontée n'en part.";
        if (!ParcoursLargeur.descendants(d.getGraphe(), s, FiltreLiaison.toutes()).contains(t))
            return "ces deux points ne sont pas reliés dans le domaine (secteurs séparés).";
        if (!ParcoursLargeur.descendants(d.getGraphe(), s, FiltreLiaison.ouvertes()).contains(t))
            return "des pistes ou remontées fermées coupent le passage.";
        return "aucun chemin ne respecte vos préférences" + (cr.getNiveauMax() != Niveau.NOIR
                ? " (niveau maximal : " + cr.getNiveauMax().libelle() + ")." : ".");
    }

    /** Lit le niveau maximal, les types de remontées et les pistes à éviter. */
    protected void lirePreferences(CriteresRecherche cr) {
        vue.afficherMenu("Pistes les plus difficiles acceptées", List.of("Vertes", "Bleues", "Rouges", "Noires"), "Toutes");
        int n = vue.lireChoix(0, 4);
        if (n > 0) cr.niveauMax(Niveau.values()[n - 1]);
        String types = vue.lireTexte("Remontées à éviter (TAPIS, TELESKI, TELESIEGE, TELECABINE, TELEPHERIQUE ; séparées par des virgules, vide = aucune)");
        for (String x : types.split(",")) {
            if (x.isBlank()) continue;
            try {
                cr.exclure(TypeRemontee.valueOf(x.strip().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException e) {
                vue.afficherErreur("Type de remontée « " + x.strip() + " » inconnu : ignoré.");
            }
        }
        String pistes = vue.lireTexte("Pistes à éviter (noms ou identifiants séparés par des virgules, vide = aucune)");
        for (String x : pistes.split(",")) {
            if (x.isBlank()) continue;
            Piste p = trouverPiste(x.strip());
            if (p == null) vue.afficherErreur("Piste « " + x.strip() + " » inconnue : ignorée.");
            else cr.eviter(p.getId());
        }
    }

    /** @return la piste d'identifiant ou de nom donné, ou null */
    protected Piste trouverPiste(String texte) {
        Piste p = domaine().getPiste(texte);
        if (p != null) return p;
        for (Piste x : domaine().getPistes()) if (x.getNom().equalsIgnoreCase(texte)) return x;
        return null;
    }

    // ------------------------------------------------------------------ P3 : parcours de glisse

    /** UC2 : meilleur parcours de durée limitée, avec retour au départ si demandé. */
    public void proposerParcours() {
        Point s = depart();
        if (s == null) return;
        double max = vue.lireNombre("Durée maximale du parcours (minutes)", 1, 480);
        CriteresRecherche cr = new CriteresRecherche().dureeMax(max)
                .retourAuDepart(vue.confirmer("Revenir au point de départ à la fin ?"));
        if (vue.confirmer("Ajouter des préférences (niveau maximal, remontées ou pistes à éviter) ?")) lirePreferences(cr);
        RechercheParcours r = new RechercheParcours(domaine().getGraphe(), parametres(), profil.getNiveau());
        ParcoursDeGlisse p = r.meilleurParcours(s, cr);
        if (p == null) {
            vue.afficherErreur(String.format(Locale.FRANCE, "Aucun parcours de %.0f min au plus n'est possible depuis %s.", max, s.getNom()));
            ParcoursDeGlisse proche = r.plusCourtParcours(s, cr);
            if (proche != null)
                vue.afficherChemin(String.format(Locale.FRANCE, "Parcours le plus court possible (%.1f min)", proche.getDuree()),
                        proche, profil.getNiveau(), parametres());
            return;
        }
        vue.afficherChemin(String.format(Locale.FRANCE, "Parcours de glisse proposé (%.0f min au plus)", max), p, profil.getNiveau(), parametres());
        if (r.estTronquee())
            vue.afficherMessage("(Recherche arrêtée après " + RechercheParcours.LIMITE_ETAPES + " étapes : meilleur parcours trouvé.)");
    }

    // ------------------------------------------------------------------ P5 : service le plus proche

    /** Itinéraire le plus rapide vers le service ouvert le plus proche du type choisi. */
    public void serviceLePlusProche() {
        Point s = depart();
        if (s == null) return;
        List<String> types = new ArrayList<>();
        for (TypeService t : TypeService.values()) types.add(t.libelle());
        vue.afficherMenu("Type de service", types, "Retour");
        int c = vue.lireChoix(0, types.size());
        if (c == 0) return;
        TypeService type = TypeService.values()[c - 1];
        Dijkstra dj = new Dijkstra(domaine().getGraphe(), parametres(), profil.getNiveau());
        Itineraire it = dj.plusProche(s, p -> serviceOuvert(p, type) != null, FiltreLiaison.ouvertes());
        if (it == null) {
            vue.afficherErreur("Aucun service « " + type.libelle() + " » ouvert n'est accessible depuis " + s.getNom() + ".");
            return;
        }
        Service sv = serviceOuvert(it.getArrivee(), type);
        vue.afficherChemin(String.format(Locale.FRANCE, "%s le plus proche : %s (%.1f min)", type.libelle(), sv.getNom(), it.getDuree()),
                it, profil.getNiveau(), parametres());
    }

    private Service serviceOuvert(Point p, TypeService type) {
        for (Service s : domaine().getServices())
            if (s.getPoint() == p && s.getType() == type && s.estOuvert()) return s;
        return null;
    }

    // ------------------------------------------------------------------ P6 : front de Pareto

    /** Itinéraires non dominés (durée, difficulté) vers un point. */
    public void comparerItineraires() {
        Point s = depart();
        if (s == null) return;
        Point t = choisirPoint("Point d'arrivée");
        if (t == null) return;
        List<Itineraire> front = Multicritere.frontPareto(domaine().getGraphe(), parametres(), profil.getNiveau(),
                s, t, FiltreLiaison.ouvertes());
        if (front.isEmpty()) {
            vue.afficherErreur("Aucun itinéraire de " + s.getNom() + " à " + t.getNom() + " : " + cause(s, t, new CriteresRecherche()));
            return;
        }
        vue.afficherTitre("Compromis durée / difficulté : " + s.getNom() + " -> " + t.getNom());
        List<String[]> lignes = new ArrayList<>();
        for (Itineraire it : front)
            lignes.add(new String[]{String.format(Locale.FRANCE, "%.1f min", it.getDuree()),
                    it.niveauMax() == null ? "aucune piste" : it.niveauMax().libelle(), it.identifiants()});
        vue.afficherTableau(new String[]{"Durée", "Piste la plus difficile", "Étapes"}, lignes);
        vue.afficherMessage("Aucun de ces itinéraires n'est à la fois plus rapide et plus facile qu'un autre.");
    }

    // ------------------------------------------------------------------ consultation

    /** Affiche les remontées, les pistes, les points ou les services, avec leur état. */
    public void consulterDomaine() {
        DomaineSkiable d = domaine();
        vue.afficherMenu("Domaine « " + d.getNom() + " »", List.of("Remontées", "Pistes", "Points", "Services"), "Retour");
        int c = vue.lireChoix(0, 4);
        List<String[]> l = new ArrayList<>();
        switch (c) {
            case 1 -> {
                for (Remontee r : d.getRemontees())
                    l.add(new String[]{r.getId(), r.getNom(), r.nomType(), r.getOrigine().getNom() + " -> " + r.getExtremite().getNom(),
                            r.getDebit() + " sk/h", r.estOuverte() ? "ouverte" : "FERMÉE"});
                vue.afficherTableau(new String[]{"Id", "Nom", "Type", "Trajet", "Débit", "État"}, l);
            }
            case 2 -> {
                for (Piste p : d.getPistes()) {
                    StringBuilder t = new StringBuilder();
                    for (TronconDePiste x : p.getTroncons())
                        t.append(t.length() > 0 ? " " : "").append(x.getId()).append(x.estOuvert() ? "" : "(fermé)");
                    l.add(new String[]{p.getId(), p.getNom(), p.getNiveau().libelle(), t.toString(), p.estOuverte() ? "ouverte" : "FERMÉE"});
                }
                vue.afficherTableau(new String[]{"Id", "Nom", "Niveau", "Tronçons", "État"}, l);
            }
            case 3 -> {
                for (Point p : d.getPoints())
                    l.add(new String[]{p.getId(), p.getNom(), p.getAltitude() + " m", p.getZone().getNom(),
                            String.valueOf(d.getGraphe().successeurs(p.getIndice()).size())});
                vue.afficherTableau(new String[]{"Id", "Nom", "Altitude", "Zone", "Départs"}, l);
            }
            case 4 -> {
                for (Service s : d.getServices())
                    l.add(new String[]{s.getId(), s.getNom(), s.getType().libelle(), s.getPoint().getNom(), s.estOuvert() ? "ouvert" : "FERMÉ"});
                vue.afficherTableau(new String[]{"Id", "Nom", "Type", "Lieu", "État"}, l);
            }
            default -> { }
        }
    }

    /** @return la description d'une liste de liaisons (« R1, T1 ») */
    protected static String ids(List<? extends Liaison> l) {
        List<String> s = new ArrayList<>();
        for (Liaison x : l) s.add(x.getId());
        return s.isEmpty() ? "aucune" : String.join(", ", s);
    }
}
