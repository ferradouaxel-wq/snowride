package snowride.controleur;

import snowride.algo.*;
import snowride.modele.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Session de l'usager d'une borne : itinéraire (P1, P2), parcours de glisse (P3), service le plus proche (P5),
 * comparaison durée / difficulté (P6), consultation du domaine. Le départ est le point de la borne.
 */
public class SessionUsager extends Session {
    private final Point borne;

    /** Crée la session d'un usager ; borne est le point de départ des recherches (null pour le gestionnaire). */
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
        return List.of("Rechercher un itinéraire", "Proposer un parcours de glisse", "Trouver le service le plus proche",
                "Comparer les itinéraires (durée / difficulté)", "Consulter le domaine", "Changer mon niveau de ski");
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

    /** Point de départ des recherches : la borne pour l'usager. */
    protected Point depart() { return borne; }

    /** Point choisi par son nom, ou null si l'utilisateur annule. */
    protected Point choisirPoint(String question) { return new SelecteurPoint(vue, domaine()).choisir(question); }

    private Dijkstra dijkstra() { return new Dijkstra(domaine().getGraphe(), parametres(), profil.getNiveau()); }

    private void afficher(String titre, Chemin c) { vue.afficherChemin(titre, c, profil.getNiveau(), parametres()); }

    // ------------------------------------------------------------------ P1, P2 : itinéraire

    /** UC1 : itinéraire vers un point, selon un critère et des préférences. */
    public void rechercherItineraire() {
        Point s = depart();
        Point t = s == null ? null : choisirPoint("Point d'arrivée");
        if (t == null) return;
        int c = vue.choisir("Critère", List.of("Le plus rapide", "Le moins de remontées", "Le plus court en distance"), "Le plus rapide");
        CriteresRecherche cr = lirePreferences().critere(Critere.values()[Math.max(0, c - 1)]);
        Itineraire it = dijkstra().plusCourtChemin(s, t, FiltreLiaison.selon(cr), cr.getCritere());
        if (it == null) expliquerEchec(s, t, cr);
        else afficher("Itinéraire " + cr.getCritere().libelle() + " : " + s.getNom() + " -> " + t.getNom(), it);
    }

    /** Explique pourquoi aucun itinéraire ne va de s à t (CL1, CL5). */
    private void expliquerEchec(Point s, Point t, CriteresRecherche cr) {
        Graphe g = domaine().getGraphe();
        String cause;
        if (g.successeurs(s.getIndice()).isEmpty())
            cause = "impossible de partir de ce point, aucune piste ni remontée n'en part.";
        else if (!ParcoursLargeur.descendants(g, s, FiltreLiaison.toutes()).contains(t))
            cause = "ces deux points ne sont pas reliés dans le domaine (secteurs séparés).";
        else if (!ParcoursLargeur.descendants(g, s, FiltreLiaison.ouvertes()).contains(t))
            cause = "des pistes ou remontées fermées coupent le passage.";
        else cause = "aucun chemin ne respecte vos préférences"
                    + (cr.getNiveauMax() == Niveau.NOIR ? "." : " (niveau maximal : " + cr.getNiveauMax().libelle() + ").");
        vue.afficherErreur("Aucun itinéraire de " + s.getNom() + " à " + t.getNom() + " : " + cause);
    }

    /** Lit, si l'utilisateur le souhaite, le niveau maximal, les types de remontées et les pistes à éviter. */
    private CriteresRecherche lirePreferences() {
        CriteresRecherche cr = new CriteresRecherche();
        if (!vue.confirmer("Ajouter des préférences (niveau maximal, remontées ou pistes à éviter) ?")) return cr;
        int n = vue.choisir("Pistes les plus difficiles acceptées", List.of("Vertes", "Bleues", "Rouges", "Noires"), "Toutes");
        if (n > 0) cr.niveauMax(Niveau.values()[n - 1]);
        for (String x : decouper(vue.lireTexte("Remontées à éviter (TAPIS, TELESKI, TELESIEGE, TELECABINE, TELEPHERIQUE ; "
                + "séparées par des virgules, vide = aucune)")))
            try {
                cr.exclure(TypeRemontee.valueOf(x.toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException e) {
                vue.afficherErreur("Type de remontée « " + x + " » inconnu : ignoré.");
            }
        for (String x : decouper(vue.lireTexte("Pistes à éviter (noms ou identifiants séparés par des virgules, vide = aucune)")))
            domaine().getPistes().stream().filter(p -> p.getId().equals(x) || p.getNom().equalsIgnoreCase(x)).findFirst()
                    .ifPresentOrElse(p -> cr.eviter(p.getId()), () -> vue.afficherErreur("Piste « " + x + " » inconnue : ignorée."));
        return cr;
    }

    // ------------------------------------------------------------------ P3 : parcours de glisse

    /** UC2 : meilleur parcours de durée limitée, avec retour au départ si demandé. */
    public void proposerParcours() {
        Point s = depart();
        if (s == null) return;
        double max = vue.lireNombre("Durée maximale du parcours (minutes)", 1, 480);
        boolean retour = vue.confirmer("Revenir au point de départ à la fin ?");
        CriteresRecherche cr = lirePreferences().dureeMax(max).retourAuDepart(retour);
        RechercheParcours r = new RechercheParcours(domaine().getGraphe(), parametres(), profil.getNiveau());
        ParcoursDeGlisse p = r.meilleurParcours(s, cr);
        if (p != null) {
            afficher(format("Parcours de glisse proposé (%.0f min au plus)", max), p);
            if (r.estTronquee())
                vue.afficherMessage("(Recherche arrêtée après " + RechercheParcours.LIMITE_ETAPES + " étapes : meilleur parcours trouvé.)");
            return;
        }
        vue.afficherErreur(format("Aucun parcours de %.0f min au plus n'est possible depuis %s.", max, s.getNom()));
        ParcoursDeGlisse proche = r.plusCourtParcours(s, cr);
        if (proche != null) afficher(format("Parcours le plus court possible (%.1f min)", proche.getDuree()), proche);
    }

    // ------------------------------------------------------------------ P5 : service le plus proche

    /** Itinéraire le plus rapide vers le service ouvert le plus proche du type choisi. */
    public void serviceLePlusProche() {
        Point s = depart();
        if (s == null) return;
        int c = vue.choisir("Type de service", Stream.of(TypeService.values()).map(TypeService::libelle).toList(), "Retour");
        if (c == 0) return;
        TypeService type = TypeService.values()[c - 1];
        Itineraire it = dijkstra().plusProche(s, p -> serviceOuvert(p, type) != null, FiltreLiaison.ouvertes());
        if (it == null)
            vue.afficherErreur("Aucun service « " + type.libelle() + " » ouvert n'est accessible depuis " + s.getNom() + ".");
        else afficher(format("%s le plus proche : %s (%.1f min)", type.libelle(),
                serviceOuvert(it.getArrivee(), type).getNom(), it.getDuree()), it);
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
        Point t = s == null ? null : choisirPoint("Point d'arrivée");
        if (t == null) return;
        List<Itineraire> front = Multicritere.frontPareto(domaine().getGraphe(), parametres(), profil.getNiveau(),
                s, t, FiltreLiaison.ouvertes());
        if (front.isEmpty()) {
            expliquerEchec(s, t, new CriteresRecherche());
            return;
        }
        vue.afficherTitre("Compromis durée / difficulté : " + s.getNom() + " -> " + t.getNom());
        List<String[]> l = new ArrayList<>();
        for (Itineraire it : front)
            l.add(new String[]{format("%.1f min", it.getDuree()),
                    it.niveauMax() == null ? "aucune piste" : it.niveauMax().libelle(), it.identifiants()});
        vue.afficherTableau(new String[]{"Durée", "Piste la plus difficile", "Étapes"}, l);
        vue.afficherMessage("Aucun de ces itinéraires n'est à la fois plus rapide et plus facile qu'un autre.");
    }

    // ------------------------------------------------------------------ consultation

    /** Affiche les remontées, les pistes, les points ou les services, avec leur état. */
    public void consulterDomaine() {
        DomaineSkiable d = domaine();
        int c = vue.choisir("Domaine « " + d.getNom() + " »", List.of("Remontées", "Pistes", "Points", "Services"), "Retour");
        if (c == 0) return;
        List<String[]> l = new ArrayList<>();
        String[] entetes = switch (c) {
            case 1 -> {
                for (Remontee r : d.getRemontees())
                    l.add(new String[]{r.getId(), r.getNom(), r.getType().libelle(), r.getOrigine().getNom() + " -> " + r.getExtremite().getNom(),
                            r.getDebit() + " sk/h", r.estOuverte() ? "ouverte" : "FERMÉE"});
                yield new String[]{"Id", "Nom", "Type", "Trajet", "Débit", "État"};
            }
            case 2 -> {
                for (Piste p : d.getPistes())
                    l.add(new String[]{p.getId(), p.getNom(), p.getNiveau().libelle(),
                            String.join(" ", p.getTroncons().stream().map(t -> t.getId() + (t.estOuvert() ? "" : "(fermé)")).toList()),
                            p.estOuverte() ? "ouverte" : "FERMÉE"});
                yield new String[]{"Id", "Nom", "Niveau", "Tronçons", "État"};
            }
            case 3 -> {
                for (Point p : d.getPoints())
                    l.add(new String[]{p.getId(), p.getNom(), p.getAltitude() + " m", p.getZone().nom(),
                            "" + d.getGraphe().successeurs(p.getIndice()).size()});
                yield new String[]{"Id", "Nom", "Altitude", "Zone", "Départs"};
            }
            default -> {
                for (Service s : d.getServices())
                    l.add(new String[]{s.getId(), s.getNom(), s.getType().libelle(), s.getPoint().getNom(), s.estOuvert() ? "ouvert" : "FERMÉ"});
                yield new String[]{"Id", "Nom", "Type", "Lieu", "État"};
            }
        };
        vue.afficherTableau(entetes, l);
    }
}
