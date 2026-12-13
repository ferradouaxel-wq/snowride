package snowride.donnees;

import snowride.donnees.Lecture.Ligne;
import snowride.modele.*;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/**
 * Lit un fichier de domaine (format v1, UTF-8, champs séparés par « ; »), en trois étapes :
 * <ol>
 *   <li>format de chaque ligne : nombre de champs, nombres, valeurs d'énumération, identifiants uniques ;</li>
 *   <li>cohérence : points existants, tronçon qui descend, remontée qui monte, tronçons consécutifs,
 *       longueur et débit strictement positifs ;</li>
 *   <li>construction du domaine.</li>
 * </ol>
 * Toute erreur fait refuser le fichier, avec la liste des lignes fautives. Un domaine non connexe,
 * un point isolé ou l'absence de pied de station sont acceptés avec un avertissement.
 */
public class ChargeurDomaine {
    private static final Map<String, Integer> NB_CHAMPS = Map.of("DOMAINE", 2, "ZONE", 3, "POINT", 6, "PISTE", 6,
            "TRONCON", 6, "REMONTEE", 10, "PIETON", 6, "SERVICE", 6, "BORNE", 4);

    /** Arc lu dans le fichier : sa ligne, ses deux points et sa longueur (une ligne PIETON donne deux arcs). */
    private record Arc(Ligne ligne, String de, String vers, double longueur) { }

    private final ParametresDuree parametres;

    // lignes lues, rangées par identifiant dans l'ordre du fichier
    private final Map<String, Ligne> zones = new LinkedHashMap<>(), points = new LinkedHashMap<>(), pistes = new LinkedHashMap<>(),
            services = new LinkedHashMap<>(), bornes = new LinkedHashMap<>();
    private final Map<String, Arc> arcs = new LinkedHashMap<>();
    private final List<String> erreurs = new ArrayList<>();
    private String nom;

    /** Crée un chargeur ; les paramètres donnent le débit par défaut de chaque type de remontée. */
    public ChargeurDomaine(ParametresDuree parametres) { this.parametres = parametres; }

    /**
     * Charge un domaine, avec ses avertissements éventuels.
     *
     * @throws IOException                  si le fichier est introuvable ou illisible
     * @throws FichierInvalideException     si une ligne est mal formée (étape 1)
     * @throws DonneesIncoherentesException si les données sont incohérentes (étape 2)
     */
    public DomaineSkiable charger(Path fichier) throws IOException, FichierInvalideException {
        for (Map<?, ?> m : List.of(zones, points, pistes, arcs, services, bornes)) m.clear();
        erreurs.clear();
        nom = fichier.getFileName().toString();
        for (Ligne l : Lecture.lignes(fichier)) {
            try {
                lire(l);
            } catch (IllegalArgumentException e) {
                erreur(l, e.getMessage());
            }
        }
        if (!erreurs.isEmpty()) throw new FichierInvalideException("format incorrect", erreurs);
        verifier();
        if (!erreurs.isEmpty()) throw new DonneesIncoherentesException(erreurs);
        DomaineSkiable d = construire();
        avertir(d);
        return d;
    }

    private void erreur(Ligne l, String message) { erreurs.add("ligne " + l.numero() + " : " + message); }

    // ------------------------------------------------------------------ étape 1 : format

    /** Vérifie le format d'une ligne et la range. */
    private void lire(Ligne l) {
        String[] c = l.champs();
        Integer attendu = NB_CHAMPS.get(l.type());
        if (attendu == null) throw new IllegalArgumentException("type de ligne inconnu « " + l.type() + " »");
        boolean tronconAvecEtat = l.type().equals("TRONCON") && c.length == 7;
        if (c.length != attendu && !tronconAvecEtat)
            throw new IllegalArgumentException(l.type() + " attend " + attendu + " champs, " + c.length + " trouvés");
        switch (l.type()) {
            case "DOMAINE" -> nom = c[1];
            case "ZONE" -> ranger(zones, "zone", c[1], l);
            case "POINT" -> {
                Lecture.entier(c[3], "altitude");
                Enumerations.lire(TypePoint.class, c[4], "type de point");
                ranger(points, "point", c[1], l);
            }
            case "PISTE" -> {
                Enumerations.lire(Niveau.class, c[3], "niveau");
                Enumerations.lire(TypePiste.class, c[4], "type de piste");
                Lecture.etat(c[5]);
                ranger(pistes, "piste", c[1], l);
            }
            case "TRONCON" -> {
                if (tronconAvecEtat) Lecture.etat(c[6]);
                ranger(arcs, "liaison", c[1], new Arc(l, c[3], c[4], Lecture.reel(c[5], "longueur")));
            }
            case "REMONTEE" -> {
                Enumerations.lire(TypeRemontee.class, c[3], "type de remontée");
                Lecture.reel(c[7], "durée du trajet");
                debit(c);
                Lecture.etat(c[9]);
                ranger(arcs, "liaison", c[1], new Arc(l, c[4], c[5], Lecture.reel(c[6], "longueur")));
            }
            case "PIETON" -> {
                double longueur = Lecture.reel(c[5], "longueur");
                ranger(arcs, "liaison", c[1], new Arc(l, c[3], c[4], longueur));
                ranger(arcs, "liaison", c[2], new Arc(l, c[4], c[3], longueur));
            }
            case "SERVICE" -> {
                Enumerations.lire(TypeService.class, c[3], "type de service");
                Lecture.etat(c[5]);
                ranger(services, "service", c[1], l);
            }
            default -> ranger(bornes, "borne", c[1], l);
        }
    }

    private static <T> void ranger(Map<String, T> m, String quoi, String id, T element) {
        if (m.putIfAbsent(id, element) != null)
            throw new IllegalArgumentException(quoi + " « " + id + " » déjà défini" + (quoi.matches("point|service") ? "" : "e"));
    }

    /** Débit d'une ligne REMONTEE, ou celui par défaut de son type si le champ est vide. */
    private int debit(String[] c) {
        return c[8].isEmpty() ? parametres.debitDefaut(TypeRemontee.valueOf(c[3])) : Lecture.entier(c[8], "débit");
    }

    // ------------------------------------------------------------------ étape 2 : cohérence

    private int altitude(String idPoint) { return Integer.parseInt(points.get(idPoint).champs()[3]); }

    private void verifier() {
        for (Ligne p : points.values())
            if (!zones.containsKey(p.champs()[5])) erreur(p, "zone « " + p.champs()[5] + " » inexistante");
        Map<String, String> dernierTroncon = new HashMap<>();
        arcs.forEach((id, a) -> verifier(id, a, dernierTroncon));
        for (Ligne s : services.values())
            if (!points.containsKey(s.champs()[4]))
                erreur(s, "service rattaché à un point inexistant (« " + s.champs()[4] + " »)");
        for (Ligne b : bornes.values())
            if (!points.containsKey(b.champs()[3])) erreur(b, "borne placée sur un point inexistant (« " + b.champs()[3] + " »)");
    }

    /** Vérifie un arc ; dernierTroncon donne, pour chaque piste, l'identifiant de son tronçon précédent. */
    private void verifier(String id, Arc a, Map<String, String> dernierTroncon) {
        Ligne l = a.ligne();
        String[] c = l.champs();
        if (!points.containsKey(a.de())) { erreur(l, id + " part d'un point inexistant (« " + a.de() + " »)"); return; }
        if (!points.containsKey(a.vers())) { erreur(l, id + " arrive à un point inexistant (« " + a.vers() + " »)"); return; }
        if (a.de().equals(a.vers())) erreur(l, id + " relie un point à lui-même");
        if (a.longueur() <= 0) erreur(l, id + " a une longueur négative ou nulle");
        int z1 = altitude(a.de()), z2 = altitude(a.vers());
        if (l.type().equals("TRONCON")) {
            if (!pistes.containsKey(c[2])) erreur(l, id + " appartient à une piste inexistante (« " + c[2] + " »)");
            if (z2 >= z1) erreur(l, id + " monte de " + z1 + " à " + z2 + " m");
            String precedent = dernierTroncon.put(c[2], id);
            if (precedent != null && !arcs.get(precedent).vers().equals(a.de()))
                erreur(l, id + " ne part pas de l'extrémité du tronçon précédent " + precedent);
        } else if (l.type().equals("REMONTEE")) {
            if (z2 <= z1) erreur(l, id + " descend de " + z1 + " à " + z2 + " m");
            if (Lecture.reel(c[7], "durée") <= 0) erreur(l, id + " a une durée de trajet négative ou nulle");
            if (debit(c) <= 0) erreur(l, id + " a un débit négatif ou nul");
        }
    }

    // ------------------------------------------------------------------ étape 3 : construction

    private DomaineSkiable construire() {
        DomaineSkiable d = new DomaineSkiable(nom);
        for (Ligne l : zones.values()) d.ajouter(new Zone(l.champs()[1], l.champs()[2]));
        for (Ligne l : points.values()) {
            String[] c = l.champs();
            d.ajouter(new Point(c[1], c[2], altitude(c[1]), TypePoint.valueOf(c[4]), d.getZone(c[5])));
        }
        for (Ligne l : pistes.values()) {
            String[] c = l.champs();
            d.ajouter(new Piste(c[1], c[2], Niveau.valueOf(c[3]), TypePiste.valueOf(c[4]), Lecture.etat(c[5])));
        }
        arcs.forEach((id, a) -> d.ajouter(liaison(d, id, a)));
        for (Ligne l : services.values()) {
            String[] c = l.champs();
            d.ajouter(new Service(c[1], c[2], TypeService.valueOf(c[3]), d.getPoint(c[4]), Lecture.etat(c[5])));
        }
        for (Ligne l : bornes.values()) d.ajouter(new Borne(l.champs()[1], l.champs()[2], d.getPoint(l.champs()[3])));
        return d;
    }

    private Liaison liaison(DomaineSkiable d, String id, Arc a) {
        String[] c = a.ligne().champs();
        Point de = d.getPoint(a.de()), vers = d.getPoint(a.vers());
        switch (a.ligne().type()) {
            case "TRONCON" -> {
                TronconDePiste t = new TronconDePiste(id, d.getPiste(c[2]), de, vers, a.longueur());
                if (c.length == 7) t.setOuvert(Lecture.etat(c[6]));
                return t;
            }
            case "REMONTEE" -> {
                return new Remontee(id, c[2], TypeRemontee.valueOf(c[3]), de, vers, a.longueur(),
                        Lecture.reel(c[7], "durée du trajet"), debit(c), Lecture.etat(c[9]));
            }
            default -> { return new LiaisonPietonne(id, de, vers, a.longueur()); }
        }
    }

    /** Ajoute les avertissements : domaine vide, pas de pied de station, plusieurs morceaux (union-find), points isolés. */
    private static void avertir(DomaineSkiable d) {
        if (d.estVide()) { d.avertir("domaine vide : aucun point"); return; }
        if (d.piedsDeStation().isEmpty()) d.avertir("aucun point de type PIED_DE_STATION");
        Graphe g = d.getGraphe();
        int morceaux = g.nbSommets();
        int[] parent = IntStream.range(0, morceaux).toArray();
        for (Liaison l : d.getLiaisons()) {
            int x = racine(parent, l.getOrigine().getIndice()), y = racine(parent, l.getExtremite().getIndice());
            if (x != y) { parent[x] = y; morceaux--; }
        }
        if (morceaux > 1) d.avertir("domaine en " + morceaux + " morceaux (non faiblement connexe)");
        for (Point p : d.getPoints())
            if (g.successeurs(p.getIndice()).isEmpty() && g.predecesseurs(p.getIndice()).isEmpty())
                d.avertir("point isolé : " + p.getId() + " (" + p.getNom() + ")");
    }

    private static int racine(int[] p, int i) {
        while (p[i] != i) i = p[i] = p[p[i]];
        return i;
    }
}
