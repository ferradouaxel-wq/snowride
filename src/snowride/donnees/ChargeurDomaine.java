package snowride.donnees;

import snowride.modele.Borne;
import snowride.modele.DomaineSkiable;
import snowride.modele.Enumerations;
import snowride.modele.LiaisonPietonne;
import snowride.modele.Niveau;
import snowride.modele.ParametresDuree;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.Remontee;
import snowride.modele.Service;
import snowride.modele.TronconDePiste;
import snowride.modele.TypePiste;
import snowride.modele.TypePoint;
import snowride.modele.TypeRemontee;
import snowride.modele.TypeService;
import snowride.modele.Zone;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Lit un fichier de domaine (format v1, UTF-8, champs séparés par « ; »).
 *
 * <p>Le chargement se fait en deux passes :
 * <ol>
 *   <li>format de chaque ligne : nombre de champs, nombres, valeurs d'énumération, identifiants uniques ;</li>
 *   <li>références et cohérence : points existants, tronçon qui descend, remontée qui monte,
 *       tronçons consécutifs, longueur et débit strictement positifs.</li>
 * </ol>
 * Toute erreur fait refuser le fichier, avec la liste des lignes fautives. Un domaine non connexe,
 * un point isolé ou l'absence de pied de station sont acceptés avec un avertissement.
 */
public class ChargeurDomaine {

    private static final Map<String, Integer> NB_CHAMPS = Map.of("DOMAINE", 2, "ZONE", 3, "POINT", 6, "PISTE", 6,
            "TRONCON", 6, "REMONTEE", 10, "PIETON", 6, "SERVICE", 6, "BORNE", 4);

    private final ParametresDuree parametres;

    /** @param parametres paramètres qui donnent le débit par défaut de chaque type de remontée */
    public ChargeurDomaine(ParametresDuree parametres) { this.parametres = parametres; }

    /** Données d'un point lues en première passe. */
    private record PointLu(int ligne, String id, String nom, int altitude, TypePoint type, String zone) { }

    /** Données d'un arc lues en première passe (tronçon, remontée ou sens d'une liaison piétonne). */
    private static final class ArcLu {
        int ligne; String sorte, id, nom, piste, de, vers; double longueur, dureeTrajet;
        TypeRemontee type; int debit; boolean ouvert = true;
    }

    /**
     * Charge un domaine.
     *
     * @param fichier chemin du fichier
     * @return le domaine construit, avec ses avertissements éventuels
     * @throws IOException                  si le fichier est introuvable ou illisible
     * @throws FichierInvalideException     si une ligne est mal formée (première passe)
     * @throws DonneesIncoherentesException si les données sont incohérentes (seconde passe)
     */
    public DomaineSkiable charger(Path fichier) throws IOException, FichierInvalideException, DonneesIncoherentesException {
        List<Lecture.Ligne> lignes = Lecture.lignes(fichier);
        List<String> erreurs = new ArrayList<>();
        String nom = fichier.getFileName().toString();
        Map<String, String> zones = new LinkedHashMap<>();
        Map<String, PointLu> points = new LinkedHashMap<>();
        Map<String, String[]> pistes = new LinkedHashMap<>();
        List<ArcLu> arcs = new ArrayList<>();
        Set<String> idsArcs = new HashSet<>(), idsServices = new HashSet<>(), idsBornes = new HashSet<>();
        List<Lecture.Ligne> services = new ArrayList<>(), bornes = new ArrayList<>();

        // ---------------------------------------------------------------- première passe : format
        for (Lecture.Ligne l : lignes) {
            String[] c = l.champs();
            Integer attendu = NB_CHAMPS.get(l.type());
            if (attendu == null) {
                erreurs.add("ligne " + l.numero() + " : type de ligne inconnu « " + l.type() + " »");
                continue;
            }
            boolean tronconAvecEtat = l.type().equals("TRONCON") && c.length == 7;
            if (c.length != attendu && !tronconAvecEtat) {
                erreurs.add("ligne " + l.numero() + " : " + l.type() + " attend " + attendu + " champs, " + c.length + " trouvés");
                continue;
            }
            try {
                switch (l.type()) {
                    case "DOMAINE" -> nom = c[1];
                    case "ZONE" -> {
                        if (zones.containsKey(c[1])) throw new IllegalArgumentException("zone « " + c[1] + " » déjà définie");
                        zones.put(c[1], c[2]);
                    }
                    case "POINT" -> {
                        if (points.containsKey(c[1])) throw new IllegalArgumentException("point « " + c[1] + " » déjà défini");
                        points.put(c[1], new PointLu(l.numero(), c[1], c[2], Lecture.entier(c[3], "altitude"),
                                Enumerations.lire(TypePoint.class, c[4], "type de point"), c[5]));
                    }
                    case "PISTE" -> {
                        if (pistes.containsKey(c[1])) throw new IllegalArgumentException("piste « " + c[1] + " » déjà définie");
                        Enumerations.lire(Niveau.class, c[3], "niveau");
                        Enumerations.lire(TypePiste.class, c[4], "type de piste");
                        Lecture.etat(c[5]);
                        pistes.put(c[1], c);
                    }
                    case "TRONCON" -> {
                        ArcLu a = arc(l.numero(), "TRONCON", c[1], c[3], c[4], Lecture.reel(c[5], "longueur"), idsArcs);
                        a.piste = c[2];
                        if (tronconAvecEtat) a.ouvert = Lecture.etat(c[6]);
                        arcs.add(a);
                    }
                    case "REMONTEE" -> {
                        ArcLu a = arc(l.numero(), "REMONTEE", c[1], c[4], c[5], Lecture.reel(c[6], "longueur"), idsArcs);
                        a.nom = c[2];
                        a.type = Enumerations.lire(TypeRemontee.class, c[3], "type de remontée");
                        a.dureeTrajet = Lecture.reel(c[7], "durée du trajet");
                        a.debit = c[8].isEmpty() ? parametres.debitDefaut(a.type) : Lecture.entier(c[8], "débit");
                        a.ouvert = Lecture.etat(c[9]);
                        arcs.add(a);
                    }
                    case "PIETON" -> {
                        double lg = Lecture.reel(c[5], "longueur");
                        arcs.add(arc(l.numero(), "PIETON", c[1], c[3], c[4], lg, idsArcs));
                        arcs.add(arc(l.numero(), "PIETON", c[2], c[4], c[3], lg, idsArcs));
                    }
                    case "SERVICE" -> {
                        if (!idsServices.add(c[1])) throw new IllegalArgumentException("service « " + c[1] + " » déjà défini");
                        Enumerations.lire(TypeService.class, c[3], "type de service");
                        Lecture.etat(c[5]);
                        services.add(l);
                    }
                    case "BORNE" -> {
                        if (!idsBornes.add(c[1])) throw new IllegalArgumentException("borne « " + c[1] + " » déjà définie");
                        bornes.add(l);
                    }
                    default -> throw new IllegalStateException("type non traité : " + l.type());
                }
            } catch (IllegalArgumentException e) {
                erreurs.add("ligne " + l.numero() + " : " + e.getMessage());
            }
        }
        if (!erreurs.isEmpty()) throw new FichierInvalideException("format incorrect", erreurs);

        // ---------------------------------------------------------------- seconde passe : cohérence
        for (PointLu p : points.values())
            if (!zones.containsKey(p.zone())) erreurs.add("ligne " + p.ligne() + " : zone « " + p.zone() + " » inexistante");
        Map<String, ArcLu> dernierTroncon = new HashMap<>();
        for (ArcLu a : arcs) {
            String quoi = "ligne " + a.ligne + " : " + a.id;
            PointLu o = points.get(a.de), e = points.get(a.vers);
            if (o == null) { erreurs.add(quoi + " part d'un point inexistant (« " + a.de + " »)"); continue; }
            if (e == null) { erreurs.add(quoi + " arrive à un point inexistant (« " + a.vers + " »)"); continue; }
            if (o == e) erreurs.add(quoi + " relie un point à lui-même");
            if (a.longueur <= 0) erreurs.add(quoi + " a une longueur négative ou nulle");
            int dz = e.altitude() - o.altitude();
            switch (a.sorte) {
                case "TRONCON" -> {
                    if (!pistes.containsKey(a.piste)) erreurs.add(quoi + " appartient à une piste inexistante (« " + a.piste + " »)");
                    if (dz >= 0) erreurs.add(quoi + " monte de " + o.altitude() + " à " + e.altitude() + " m");
                    ArcLu prec = dernierTroncon.put(a.piste, a);
                    if (prec != null && !prec.vers.equals(a.de))
                        erreurs.add(quoi + " ne part pas de l'extrémité du tronçon précédent " + prec.id);
                }
                case "REMONTEE" -> {
                    if (dz <= 0) erreurs.add(quoi + " descend de " + o.altitude() + " à " + e.altitude() + " m");
                    if (a.dureeTrajet <= 0) erreurs.add(quoi + " a une durée de trajet négative ou nulle");
                    if (a.debit <= 0) erreurs.add(quoi + " a un débit négatif ou nul");
                }
                default -> { }
            }
        }
        for (Lecture.Ligne s : services)
            if (!points.containsKey(s.champs()[4]))
                erreurs.add("ligne " + s.numero() + " : service rattaché à un point inexistant (« " + s.champs()[4] + " »)");
        for (Lecture.Ligne b : bornes)
            if (!points.containsKey(b.champs()[3]))
                erreurs.add("ligne " + b.numero() + " : borne placée sur un point inexistant (« " + b.champs()[3] + " »)");
        if (!erreurs.isEmpty()) throw new DonneesIncoherentesException(erreurs);

        // ---------------------------------------------------------------- construction du domaine
        DomaineSkiable d = new DomaineSkiable(nom);
        for (Map.Entry<String, String> z : zones.entrySet()) d.ajouter(new Zone(z.getKey(), z.getValue()));
        for (PointLu p : points.values())
            d.ajouter(new Point(p.id(), p.nom(), p.altitude(), p.type(), d.getZone(p.zone())));
        for (String[] c : pistes.values())
            d.ajouter(new Piste(c[1], c[2], Niveau.valueOf(c[3]), TypePiste.valueOf(c[4]), Lecture.etat(c[5])));
        for (ArcLu a : arcs) {
            Point o = d.getPoint(a.de), e = d.getPoint(a.vers);
            switch (a.sorte) {
                case "TRONCON" -> {
                    TronconDePiste t = new TronconDePiste(a.id, d.getPiste(a.piste), o, e, a.longueur);
                    t.setOuvert(a.ouvert);
                    d.ajouter(t);
                }
                case "REMONTEE" -> d.ajouter(new Remontee(a.id, a.nom, a.type, o, e, a.longueur, a.dureeTrajet, a.debit, a.ouvert));
                default -> d.ajouter(new LiaisonPietonne(a.id, o, e, a.longueur));
            }
        }
        for (Lecture.Ligne s : services) {
            String[] c = s.champs();
            d.ajouter(new Service(c[1], c[2], TypeService.valueOf(c[3]), d.getPoint(c[4]), Lecture.etat(c[5])));
        }
        for (Lecture.Ligne b : bornes) {
            String[] c = b.champs();
            d.ajouter(new Borne(c[1], c[2], d.getPoint(c[3])));
        }
        avertir(d);
        return d;
    }

    private static ArcLu arc(int ligne, String sorte, String id, String de, String vers, double longueur, Set<String> ids) {
        if (!ids.add(id)) throw new IllegalArgumentException("liaison « " + id + " » déjà définie");
        ArcLu a = new ArcLu();
        a.ligne = ligne; a.sorte = sorte; a.id = id; a.nom = id; a.de = de; a.vers = vers; a.longueur = longueur;
        return a;
    }

    /** Ajoute les avertissements : domaine vide, pas de pied de station, plusieurs morceaux, points isolés. */
    private static void avertir(DomaineSkiable d) {
        if (d.estVide()) { d.avertir("domaine vide : aucun point"); return; }
        if (d.piedsDeStation().isEmpty()) d.avertir("aucun point de type PIED_DE_STATION");
        int n = d.getGraphe().nbSommets();
        int[] parent = new int[n];
        for (int i = 0; i < n; i++) parent[i] = i;
        boolean[] relie = new boolean[n];
        for (var l : d.getLiaisons()) {
            int x = racine(parent, l.getOrigine().getIndice()), y = racine(parent, l.getExtremite().getIndice());
            parent[x] = y;
            relie[l.getOrigine().getIndice()] = relie[l.getExtremite().getIndice()] = true;
        }
        int nb = 0;
        for (int i = 0; i < n; i++) if (racine(parent, i) == i) nb++;
        if (nb > 1) d.avertir("domaine en " + nb + " morceaux (non faiblement connexe)");
        for (Point p : d.getPoints())
            if (!relie[p.getIndice()]) d.avertir("point isolé : " + p.getId() + " (" + p.getNom() + ")");
    }

    private static int racine(int[] p, int i) {
        while (p[i] != i) i = p[i] = p[p[i]];
        return i;
    }
}
