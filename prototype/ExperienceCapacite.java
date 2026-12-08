import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Prototype SnowRide (livrable 3) : première expérimentation sur la capacité des remontées.
 *
 * <p>Le programme :
 * <ol>
 *   <li>charge et valide les fichiers de domaine au format v1 (erreurs de format et incohérences) ;</li>
 *   <li>vérifie le calcul des durées par un plus court chemin (Dijkstra) ;</li>
 *   <li>calcule, pour chaque zone, le flot maximal de skieurs/h depuis le pied de station
 *       (Edmonds-Karp) et la coupe minimale associée, qui désigne les remontées goulots ;</li>
 *   <li>calcule deux indicateurs par remontée et simule des stratégies d'amélioration.</li>
 * </ol>
 *
 * <p>Lancement : {@code java ExperienceCapacite.java <dossier des données>}.
 * Ce prototype n'est pas l'application finale : il sert à valider le format et la méthode.
 */
public class ExperienceCapacite {

    // ------------------------------------------------------------------ modèle minimal

    enum Sorte { TRONCON, REMONTEE, PIETON }

    static final Set<String> TYPES_POINT = Set.of("PIED_DE_STATION", "GARE", "CROISEMENT", "SOMMET");
    static final Set<String> NIVEAUX = Set.of("VERT", "BLEU", "ROUGE", "NOIR");
    static final Set<String> TYPES_PISTE = Set.of("CLASSIQUE", "SNOWPARK", "LIAISON");
    static final Set<String> TYPES_REMONTEE = Set.of("TAPIS", "TELESKI", "TELESIEGE", "TELECABINE", "TELEPHERIQUE");
    static final Set<String> TYPES_SERVICE = Set.of("RESTAURATION", "TOILETTES", "SALLE_HORS_SAC", "POSTE_DE_SECOURS");

    /** Sommet du graphe. */
    static final class Point {
        String id, nom, type, zone;
        int altitude, indice, ligne;
    }

    /** Arc du graphe : tronçon de piste, remontée ou liaison piétonne (un objet par sens). */
    static final class Arc {
        String id, nom, piste, typeRemontee, idOrigine, idExtremite;
        Sorte sorte;
        Point origine, extremite;
        double longueur, dureeTrajet;
        int debit, ligne;
        boolean ouvert = true;

        Arc copie() {
            Arc a = new Arc();
            a.id = id; a.nom = nom; a.piste = piste; a.typeRemontee = typeRemontee; a.sorte = sorte;
            a.idOrigine = idOrigine; a.idExtremite = idExtremite; a.origine = origine; a.extremite = extremite;
            a.longueur = longueur; a.dureeTrajet = dureeTrajet; a.debit = debit; a.ligne = ligne; a.ouvert = ouvert;
            return a;
        }
    }

    /** Domaine chargé : points, zones, niveaux des pistes et arcs. */
    static final class Domaine {
        String nom = "?";
        final Map<String, String> zones = new LinkedHashMap<>();
        final Map<String, Point> points = new LinkedHashMap<>();
        final Map<String, String> niveauPiste = new LinkedHashMap<>();
        final List<Arc> arcs = new ArrayList<>();
        final List<String> avertissements = new ArrayList<>();

        Domaine copie() {
            Domaine d = new Domaine();
            d.nom = nom; d.zones.putAll(zones); d.points.putAll(points); d.niveauPiste.putAll(niveauPiste);
            for (Arc a : arcs) d.arcs.add(a.copie());
            return d;
        }

        Arc arc(String id) {
            for (Arc a : arcs) if (a.id.equals(id)) return a;
            throw new IllegalArgumentException("arc inconnu : " + id);
        }

        List<Point> piedsDeStation() {
            List<Point> l = new ArrayList<>();
            for (Point p : points.values()) if (p.type.equals("PIED_DE_STATION")) l.add(p);
            return l;
        }
    }

    /** Levée quand un fichier est refusé ; contient toutes les erreurs trouvées, avec leur ligne. */
    static final class FichierInvalideException extends Exception {
        final List<String> erreurs;
        FichierInvalideException(String quoi, List<String> erreurs) {
            super(quoi + " : " + erreurs.size() + " erreur(s)");
            this.erreurs = erreurs;
        }
    }

    // ------------------------------------------------------------------ chargement

    static final Map<String, Integer> NB_CHAMPS = Map.of("DOMAINE", 2, "ZONE", 3, "POINT", 6, "PISTE", 6,
            "TRONCON", 6, "REMONTEE", 10, "PIETON", 6, "SERVICE", 6, "BORNE", 4);

    /**
     * Charge un fichier de domaine en deux passes : la première lit et contrôle le format de chaque ligne,
     * la seconde résout les références et contrôle la cohérence. Le fichier est refusé dès qu'une erreur existe.
     */
    static Domaine chargerDomaine(Path fichier, Map<String, Integer> debitsParDefaut)
            throws IOException, FichierInvalideException {
        List<String> lignes = Files.readAllLines(fichier, StandardCharsets.UTF_8);
        Domaine d = new Domaine();
        List<String> erreurs = new ArrayList<>();
        Map<String, Integer> idsArcs = new HashMap<>(), idsServices = new HashMap<>(), idsBornes = new HashMap<>();
        List<String[]> services = new ArrayList<>(), bornes = new ArrayList<>();
        List<Integer> lignesServices = new ArrayList<>(), lignesBornes = new ArrayList<>();

        for (int i = 0; i < lignes.size(); i++) {
            int no = i + 1;
            String brute = lignes.get(i).strip();
            if (brute.isEmpty() || brute.startsWith("#")) continue;
            String[] c = brute.split(";", -1);
            for (int k = 0; k < c.length; k++) c[k] = c[k].strip();
            Integer attendu = NB_CHAMPS.get(c[0]);
            if (attendu == null) { erreurs.add("ligne " + no + " : type de ligne inconnu « " + c[0] + " »"); continue; }
            if (c.length != attendu) {
                erreurs.add("ligne " + no + " : " + c[0] + " attend " + attendu + " champs, " + c.length + " trouvés");
                continue;
            }
            try {
                switch (c[0]) {
                    case "DOMAINE" -> d.nom = c[1];
                    case "ZONE" -> {
                        if (d.zones.containsKey(c[1])) throw new IllegalArgumentException("zone « " + c[1] + " » déjà définie");
                        d.zones.put(c[1], c[2]);
                    }
                    case "POINT" -> {
                        if (d.points.containsKey(c[1])) throw new IllegalArgumentException("point « " + c[1] + " » déjà défini");
                        Point p = new Point();
                        p.id = c[1]; p.nom = c[2]; p.altitude = entier(c[3], "altitude");
                        p.type = enumeration(c[4], TYPES_POINT, "type de point"); p.zone = c[5]; p.ligne = no;
                        p.indice = d.points.size();
                        d.points.put(p.id, p);
                    }
                    case "PISTE" -> {
                        if (d.niveauPiste.containsKey(c[1])) throw new IllegalArgumentException("piste « " + c[1] + " » déjà définie");
                        d.niveauPiste.put(c[1], enumeration(c[3], NIVEAUX, "niveau"));
                        enumeration(c[4], TYPES_PISTE, "type de piste");
                        etat(c[5]);
                    }
                    case "TRONCON" -> {
                        Arc a = nouvelArc(c[1], Sorte.TRONCON, c[3], c[4], reel(c[5], "longueur"), no, idsArcs);
                        a.piste = c[2];
                        d.arcs.add(a);
                    }
                    case "REMONTEE" -> {
                        Arc a = nouvelArc(c[1], Sorte.REMONTEE, c[4], c[5], reel(c[6], "longueur"), no, idsArcs);
                        a.nom = c[2];
                        a.typeRemontee = enumeration(c[3], TYPES_REMONTEE, "type de remontée");
                        a.dureeTrajet = reel(c[7], "durée du trajet");
                        a.debit = c[8].isEmpty() ? debitsParDefaut.getOrDefault(a.typeRemontee, 0) : entier(c[8], "débit");
                        a.ouvert = etat(c[9]);
                        d.arcs.add(a);
                    }
                    case "PIETON" -> {
                        double l = reel(c[5], "longueur");
                        d.arcs.add(nouvelArc(c[1], Sorte.PIETON, c[3], c[4], l, no, idsArcs));
                        d.arcs.add(nouvelArc(c[2], Sorte.PIETON, c[4], c[3], l, no, idsArcs));
                    }
                    case "SERVICE" -> {
                        if (idsServices.put(c[1], no) != null) throw new IllegalArgumentException("service « " + c[1] + " » déjà défini");
                        enumeration(c[3], TYPES_SERVICE, "type de service");
                        etat(c[5]);
                        services.add(c); lignesServices.add(no);
                    }
                    case "BORNE" -> {
                        if (idsBornes.put(c[1], no) != null) throw new IllegalArgumentException("borne « " + c[1] + " » déjà définie");
                        bornes.add(c); lignesBornes.add(no);
                    }
                    default -> { }
                }
            } catch (IllegalArgumentException e) {
                erreurs.add("ligne " + no + " : " + e.getMessage());
            }
        }
        if (!erreurs.isEmpty()) throw new FichierInvalideException("format", erreurs);

        // ---- seconde passe : références et cohérence
        for (Point p : d.points.values())
            if (!d.zones.containsKey(p.zone)) erreurs.add("ligne " + p.ligne + " : zone « " + p.zone + " » inexistante");
        Map<String, Arc> dernierTroncon = new HashMap<>();
        for (Arc a : d.arcs) {
            String quoi = "ligne " + a.ligne + " : " + a.id;
            a.origine = d.points.get(a.idOrigine);
            a.extremite = d.points.get(a.idExtremite);
            if (a.origine == null) { erreurs.add(quoi + " part d'un point inexistant (« " + a.idOrigine + " »)"); continue; }
            if (a.extremite == null) { erreurs.add(quoi + " arrive à un point inexistant (« " + a.idExtremite + " »)"); continue; }
            if (a.origine == a.extremite) erreurs.add(quoi + " relie un point à lui-même");
            if (a.longueur <= 0) erreurs.add(quoi + " a une longueur négative ou nulle");
            int dz = a.extremite.altitude - a.origine.altitude;
            if (a.sorte == Sorte.TRONCON) {
                if (!d.niveauPiste.containsKey(a.piste)) erreurs.add(quoi + " appartient à une piste inexistante (« " + a.piste + " »)");
                if (dz >= 0) erreurs.add(quoi + " monte de " + a.origine.altitude + " à " + a.extremite.altitude + " m");
                Arc prec = dernierTroncon.put(a.piste, a);
                if (prec != null && prec.extremite != a.origine)
                    erreurs.add(quoi + " ne part pas de l'extrémité du tronçon précédent " + prec.id);
            } else if (a.sorte == Sorte.REMONTEE) {
                if (dz <= 0) erreurs.add(quoi + " descend de " + a.origine.altitude + " à " + a.extremite.altitude + " m");
                if (a.dureeTrajet <= 0) erreurs.add(quoi + " a une durée de trajet négative ou nulle");
                if (a.debit <= 0) erreurs.add(quoi + " a un débit négatif ou nul");
            }
        }
        for (int k = 0; k < services.size(); k++)
            if (!d.points.containsKey(services.get(k)[4]))
                erreurs.add("ligne " + lignesServices.get(k) + " : service rattaché à un point inexistant (« " + services.get(k)[4] + " »)");
        for (int k = 0; k < bornes.size(); k++)
            if (!d.points.containsKey(bornes.get(k)[3]))
                erreurs.add("ligne " + lignesBornes.get(k) + " : borne placée sur un point inexistant (« " + bornes.get(k)[3] + " »)");
        if (!erreurs.isEmpty()) throw new FichierInvalideException("cohérence", erreurs);

        // ---- avertissements (le domaine est accepté)
        if (d.piedsDeStation().isEmpty()) d.avertissements.add("aucun point de type PIED_DE_STATION");
        int nbBlocs = nbComposantesFaibles(d);
        if (nbBlocs > 1) d.avertissements.add("domaine en " + nbBlocs + " morceaux (non faiblement connexe)");
        for (Point p : d.points.values()) {
            boolean relie = false;
            for (Arc a : d.arcs) if (a.origine == p || a.extremite == p) { relie = true; break; }
            if (!relie) d.avertissements.add("point isolé : " + p.id + " (" + p.nom + ")");
        }
        return d;
    }

    static Arc nouvelArc(String id, Sorte s, String de, String vers, double longueur, int ligne, Map<String, Integer> ids) {
        if (ids.put(id, ligne) != null) throw new IllegalArgumentException("arc « " + id + " » déjà défini");
        Arc a = new Arc();
        a.id = id; a.nom = id; a.sorte = s; a.idOrigine = de; a.idExtremite = vers; a.longueur = longueur; a.ligne = ligne;
        return a;
    }

    static int entier(String s, String champ) {
        try { return Integer.parseInt(s); }
        catch (NumberFormatException e) { throw new IllegalArgumentException(champ + " « " + s + " » n'est pas un entier"); }
    }

    static double reel(String s, String champ) {
        try { return Double.parseDouble(s); }
        catch (NumberFormatException e) { throw new IllegalArgumentException(champ + " « " + s + " » n'est pas un nombre"); }
    }

    static String enumeration(String s, Set<String> valeurs, String champ) {
        if (!valeurs.contains(s)) throw new IllegalArgumentException(champ + " « " + s + " » inconnu (attendu : " + new TreeSet<>(valeurs) + ")");
        return s;
    }

    static boolean etat(String s) {
        return switch (s) {
            case "OUVERTE", "OUVERT" -> true;
            case "FERMEE", "FERME" -> false;
            default -> throw new IllegalArgumentException("état « " + s + " » inconnu (OUVERTE ou FERMEE)");
        };
    }

    /** Nombre de composantes faiblement connexes (union-find sur le graphe non orienté sous-jacent). */
    static int nbComposantesFaibles(Domaine d) {
        int n = d.points.size();
        int[] parent = new int[n];
        for (int i = 0; i < n; i++) parent[i] = i;
        for (Arc a : d.arcs) {
            int x = racine(parent, a.origine.indice), y = racine(parent, a.extremite.indice);
            parent[x] = y;
        }
        int nb = 0;
        for (int i = 0; i < n; i++) if (racine(parent, i) == i) nb++;
        return nb;
    }

    static int racine(int[] p, int i) { while (p[i] != i) i = p[i] = p[p[i]]; return i; }

    /** Paramètres de durée (fichier parametres.txt). */
    static final class Parametres {
        final Map<String, Double> vitesse = new HashMap<>(), coefficient = new HashMap<>(), attente = new HashMap<>();
        final Map<String, Integer> debitDefaut = new HashMap<>();
        double vitessePieton = 3;
    }

    static Parametres chargerParametres(Path fichier) throws IOException, FichierInvalideException {
        Parametres p = new Parametres();
        List<String> erreurs = new ArrayList<>();
        List<String> lignes = Files.readAllLines(fichier, StandardCharsets.UTF_8);
        for (int i = 0; i < lignes.size(); i++) {
            String l = lignes.get(i).strip();
            if (l.isEmpty() || l.startsWith("#")) continue;
            String[] c = l.split(";");
            try {
                switch (c[0]) {
                    case "VITESSE" -> p.vitesse.put(enumeration(c[1], NIVEAUX, "niveau"), reel(c[2], "vitesse"));
                    case "COEFFICIENT" -> p.coefficient.put(c[1], reel(c[2], "coefficient"));
                    case "ATTENTE" -> p.attente.put(enumeration(c[1], TYPES_REMONTEE, "type"), reel(c[2], "attente"));
                    case "DEBIT_DEFAUT" -> p.debitDefaut.put(enumeration(c[1], TYPES_REMONTEE, "type"), entier(c[2], "débit"));
                    case "VITESSE_PIETON" -> p.vitessePieton = reel(c[1], "vitesse");
                    default -> throw new IllegalArgumentException("type de ligne inconnu « " + c[0] + " »");
                }
            } catch (IllegalArgumentException | ArrayIndexOutOfBoundsException e) {
                erreurs.add("ligne " + (i + 1) + " : " + e.getMessage());
            }
        }
        if (!erreurs.isEmpty()) throw new FichierInvalideException("paramètres", erreurs);
        return p;
    }

    // ------------------------------------------------------------------ durées et Dijkstra

    /** Durée d'un arc (min) pour un skieur du niveau donné. */
    static double duree(Arc a, Domaine d, Parametres p, String niveauSkieur) {
        return switch (a.sorte) {
            case TRONCON -> a.longueur / 1000 / (p.vitesse.get(d.niveauPiste.get(a.piste)) * p.coefficient.get(niveauSkieur)) * 60;
            case REMONTEE -> a.dureeTrajet + p.attente.get(a.typeRemontee);
            case PIETON -> a.longueur / 1000 / p.vitessePieton * 60;
        };
    }

    /**
     * Dijkstra avec tas binaire (PriorityQueue, suppression paresseuse) sur les listes de successeurs.
     * Renvoie, pour chaque sommet, l'arc par lequel on y arrive dans l'arborescence des plus courts chemins.
     */
    static Arc[] dijkstra(Domaine d, Parametres p, List<List<Arc>> succ, int s, String niveau, double[] dist) {
        Arrays.fill(dist, Double.POSITIVE_INFINITY);
        Arc[] arrivee = new Arc[dist.length];
        dist[s] = 0;
        PriorityQueue<double[]> tas = new PriorityQueue<>(Comparator.comparingDouble(x -> x[0]));
        tas.add(new double[]{0, s});
        while (!tas.isEmpty()) {
            double[] t = tas.poll();
            int u = (int) t[1];
            if (t[0] > dist[u]) continue;            // entrée périmée
            for (Arc a : succ.get(u)) {
                if (!a.ouvert) continue;              // graphe partiel G_ouv
                int v = a.extremite.indice;
                double nd = dist[u] + duree(a, d, p, niveau);
                if (nd < dist[v] - 1e-9) { dist[v] = nd; arrivee[v] = a; tas.add(new double[]{nd, v}); }
            }
        }
        return arrivee;
    }

    static List<List<Arc>> successeurs(Domaine d) {
        List<List<Arc>> succ = new ArrayList<>();
        for (int i = 0; i < d.points.size(); i++) succ.add(new ArrayList<>());
        for (Arc a : d.arcs) succ.get(a.origine.indice).add(a);
        return succ;
    }

    static List<Arc> chemin(Arc[] arrivee, int s, int t) {
        LinkedList<Arc> l = new LinkedList<>();
        for (int v = t; v != s && arrivee[v] != null; v = arrivee[v].origine.indice) l.addFirst(arrivee[v]);
        return l;
    }

    // ------------------------------------------------------------------ flot maximal (Edmonds-Karp)

    static final long INFINI = 1_000_000_000L;

    /** Arc du réseau résiduel. */
    static final class ArcFlot {
        final int vers; final long capacite; long flot; ArcFlot inverse; final Arc arc;
        ArcFlot(int vers, long capacite, Arc arc) { this.vers = vers; this.capacite = capacite; this.arc = arc; }
        long residuel() { return capacite - flot; }
    }

    /** Résultat d'un calcul de flot : valeur du flot maximal et remontées de la coupe minimale. */
    record Coupe(long flot, List<String> goulots) { }

    /**
     * Flot maximal des pieds de station vers les points d'une zone : remontées de capacité = débit,
     * tronçons et liaisons piétonnes de capacité infinie (hypothèse Q24). Edmonds-Karp : chaque augmentation
     * suit un plus court chemin (en nombre d'arcs) trouvé par BFS, d'où O(n·m²).
     */
    static Coupe flotVersZone(Domaine d, String zone) {
        int n = d.points.size(), S = n, T = n + 1;
        List<List<ArcFlot>> adj = new ArrayList<>();
        for (int i = 0; i < n + 2; i++) adj.add(new ArrayList<>());
        for (Point p : d.piedsDeStation()) ajouter(adj, S, p.indice, INFINI, null);
        for (Point p : d.points.values()) if (p.zone.equals(zone)) ajouter(adj, p.indice, T, INFINI, null);
        for (Arc a : d.arcs) {
            if (!a.ouvert) continue;
            long cap = a.sorte == Sorte.REMONTEE ? a.debit : INFINI;
            ajouter(adj, a.origine.indice, a.extremite.indice, cap, a);
        }
        long total = 0;
        while (true) {
            ArcFlot[] par = new ArcFlot[n + 2];
            boolean[] vu = new boolean[n + 2];
            ArrayDeque<Integer> file = new ArrayDeque<>();
            file.add(S); vu[S] = true;
            while (!file.isEmpty() && !vu[T]) {
                int u = file.poll();
                for (ArcFlot e : adj.get(u))
                    if (!vu[e.vers] && e.residuel() > 0) { vu[e.vers] = true; par[e.vers] = e; file.add(e.vers); }
            }
            if (!vu[T]) break;
            long goulot = Long.MAX_VALUE;
            for (int v = T; v != S; v = par[v].inverse.vers) goulot = Math.min(goulot, par[v].residuel());
            if (goulot >= INFINI) return new Coupe(INFINI, List.of());   // accès sans remontée
            for (int v = T; v != S; v = par[v].inverse.vers) { par[v].flot += goulot; par[v].inverse.flot -= goulot; }
            total += goulot;
        }
        // coupe minimale : sommets encore atteignables dans le résiduel / les autres
        boolean[] cote = new boolean[n + 2];
        ArrayDeque<Integer> file = new ArrayDeque<>();
        file.add(S); cote[S] = true;
        while (!file.isEmpty()) {
            int u = file.poll();
            for (ArcFlot e : adj.get(u)) if (!cote[e.vers] && e.residuel() > 0) { cote[e.vers] = true; file.add(e.vers); }
        }
        List<String> goulots = new ArrayList<>();
        for (int u = 0; u < n + 2; u++)
            if (cote[u]) for (ArcFlot e : adj.get(u)) if (e.arc != null && e.capacite > 0 && !cote[e.vers]) goulots.add(e.arc.id);
        return new Coupe(total, goulots);
    }

    static void ajouter(List<List<ArcFlot>> adj, int u, int v, long cap, Arc arc) {
        ArcFlot e = new ArcFlot(v, cap, arc), r = new ArcFlot(u, 0, null);
        e.inverse = r; r.inverse = e;
        adj.get(u).add(e); adj.get(v).add(r);
    }

    /** Zones à étudier : toutes sauf celles qui contiennent un pied de station. */
    static List<String> zonesCibles(Domaine d) {
        Set<String> bas = new HashSet<>();
        for (Point p : d.piedsDeStation()) bas.add(p.zone);
        List<String> l = new ArrayList<>();
        for (String z : d.zones.keySet()) if (!bas.contains(z)) l.add(z);
        return l;
    }

    // ------------------------------------------------------------------ scénarios d'amélioration

    interface Modification { void appliquer(Domaine d); }

    static Modification augmenter(String id, int nouveauDebit) { return d -> d.arc(id).debit = nouveauDebit; }

    static Modification remplacer(String id, String type, int debit, double dureeTrajet) {
        return d -> { Arc a = d.arc(id); a.typeRemontee = type; a.debit = debit; a.dureeTrajet = dureeTrajet; };
    }

    /** Doubler = ajouter une remontée parallèle : le multigraphe le permet sans changer le modèle. */
    static Modification doubler(String id) {
        return d -> { Arc b = d.arc(id).copie(); b.id = id + "bis"; d.arcs.add(b); };
    }

    // ------------------------------------------------------------------ programme principal

    static PrintStream out;

    public static void main(String[] args) throws Exception {
        Path dossier = Path.of(args.length > 0 ? args[0] : "donnees");
        Path sortie = args.length > 1 ? Path.of(args[1]) : dossier.resolve("resultats_experience.txt");
        out = new PrintStream(Files.newOutputStream(sortie), true, StandardCharsets.UTF_8);

        Parametres p = chargerParametres(dossier.resolve("parametres.txt"));
        titre("1. Chargement et validation des jeux de données");
        Map<String, Domaine> charges = new LinkedHashMap<>();
        for (String f : List.of("domaine_exemple.txt", "test_erreurs_format.txt", "test_incoherences.txt",
                "test_non_connexe.txt", "domaine_deux_vallees.txt", "domaine_lioran.txt")) {
            try {
                Domaine d = chargerDomaine(dossier.resolve(f), p.debitDefaut);
                long nbRem = d.arcs.stream().filter(a -> a.sorte == Sorte.REMONTEE).count();
                out.printf("%-26s ACCEPTÉ  %d points, %d arcs dont %d remontées%n", f, d.points.size(), d.arcs.size(), nbRem);
                for (String w : d.avertissements) out.println("    avertissement : " + w);
                charges.put(f, d);
            } catch (FichierInvalideException e) {
                out.printf("%-26s REFUSÉ   (%s)%n", f, e.getMessage());
                for (String err : e.erreurs) out.println("    " + err);
            }
        }

        titre("2. Vérification des durées (Dijkstra, skieur intermédiaire)");
        Domaine ex = charges.get("domaine_exemple.txt");
        double[] dist = new double[ex.points.size()];
        Arc[] arr = dijkstra(ex, p, successeurs(ex), ex.points.get("D").indice, "INTERMEDIAIRE", dist);
        List<String> ids = new ArrayList<>();
        for (Arc a : chemin(arr, ex.points.get("D").indice, ex.points.get("A").indice)) ids.add(a.id);
        out.printf("D -> A : %s, %.1f min (attendu : T4 -> T6 -> T3, 23,0 min)%n", String.join(" -> ", ids), dist[ex.points.get("A").indice]);

        etudier(charges.get("domaine_exemple.txt"), p, new String[][]{
                {"R1 remplacée par une télécabine de 3000 sk/h"}, {"R2 doublée"}, {"R3 remplacée par un télésiège de 2000 sk/h"},
                {"R1 remplacée et R3 remplacée"}},
                List.of(List.of(remplacer("R1", "TELECABINE", 3000, 7)), List.of(doubler("R2")),
                        List.of(remplacer("R3", "TELESIEGE", 2000, 5)),
                        List.of(remplacer("R1", "TELECABINE", 3000, 7), remplacer("R3", "TELESIEGE", 2000, 5))));
        etudier(charges.get("domaine_deux_vallees.txt"), p, new String[][]{
                {"RG portée à 2000 sk/h"}, {"RD remplacée par un télésiège de 2000 sk/h"}, {"RF doublée"},
                {"RD remplacée et RF doublée"}, {"RD remplacée, RF doublée, RG portée à 2000"}},
                List.of(List.of(augmenter("RG", 2000)), List.of(remplacer("RD", "TELESIEGE", 2000, 5)), List.of(doubler("RF")),
                        List.of(remplacer("RD", "TELESIEGE", 2000, 5), doubler("RF")),
                        List.of(remplacer("RD", "TELESIEGE", 2000, 5), doubler("RF"), augmenter("RG", 2000))));
        if (charges.containsKey("domaine_lioran.txt"))
            etudier(charges.get("domaine_lioran.txt"), p, new String[][]{
                    {"R7 téléphérique remplacé par une télécabine de 2400 sk/h"}, {"R15 Combe doublée"},
                    {"R7 remplacé et R15 doublée"}},
                    List.of(List.of(remplacer("R7", "TELECABINE", 2400, 6)), List.of(doubler("R15")),
                            List.of(remplacer("R7", "TELECABINE", 2400, 6), doubler("R15"))));
        out.close();
        System.out.println("Résultats écrits dans " + sortie.toAbsolutePath());
    }

    /** Étude de capacité d'un domaine : flots par zone, indicateurs par remontée, scénarios. */
    static void etudier(Domaine d, Parametres p, String[][] noms, List<List<Modification>> scenarios) {
        titre("3. Capacité - " + d.nom);
        List<String> zones = zonesCibles(d);
        out.println("Flot maximal depuis le pied de station vers chaque zone (skieurs/h) et coupe minimale :");
        Map<String, Coupe> base = new LinkedHashMap<>();
        for (String z : zones) {
            Coupe c = flotVersZone(d, z);
            base.put(z, c);
            out.printf("  %-22s flot max = %5d   goulot(s) : %s%n", d.zones.get(z), c.flot(), String.join(", ", c.goulots()));
        }

        // indicateur I2 : part des itinéraires les plus rapides qui empruntent la remontée
        List<List<Arc>> succ = successeurs(d);
        Map<String, Integer> usage = new HashMap<>();
        int paires = 0;
        double[] dist = new double[d.points.size()];
        for (Point s : d.points.values()) {
            Arc[] arr = dijkstra(d, p, succ, s.indice, "INTERMEDIAIRE", dist);
            for (Point t : d.points.values()) {
                if (t == s || Double.isInfinite(dist[t.indice])) continue;
                paires++;
                for (Arc a : chemin(arr, s.indice, t.indice)) if (a.sorte == Sorte.REMONTEE) usage.merge(a.id, 1, Integer::sum);
            }
        }

        out.println();
        out.println("Indicateurs par remontée :");
        out.println("  I1 = nombre de zones dont elle est un goulot (coupe minimale)");
        out.println("  I2 = part des itinéraires les plus rapides qui l'empruntent (" + paires + " couples départ-arrivée)");
        out.println("  I3 = gain de flot total sur les zones si son débit augmente de 500 skieurs/h");
        out.printf("  %-5s %-28s %6s %4s %6s %6s%n", "id", "nom", "débit", "I1", "I2", "I3");
        for (Arc a : d.arcs) {
            if (a.sorte != Sorte.REMONTEE) continue;
            int i1 = 0;
            for (Coupe c : base.values()) if (c.goulots().contains(a.id)) i1++;
            Domaine plus = d.copie();
            plus.arc(a.id).debit += 500;
            long gain = 0;
            for (String z : zones) gain += flotVersZone(plus, z).flot() - base.get(z).flot();
            out.printf("  %-5s %-28s %6d %4d %5.0f%% %+6d%n", a.id, a.nom, a.debit, i1,
                    100.0 * usage.getOrDefault(a.id, 0) / paires, gain);
        }

        out.println();
        out.println("Scénarios d'amélioration (flot maximal par zone, skieurs/h) :");
        StringBuilder entete = new StringBuilder(String.format("  %-48s", "scénario"));
        for (String z : zones) entete.append(String.format(" %12s", d.zones.get(z)));
        out.println(entete);
        ligneScenario("situation actuelle", d, zones, base);
        for (int k = 0; k < scenarios.size(); k++) {
            Domaine m = d.copie();
            for (Modification mod : scenarios.get(k)) mod.appliquer(m);
            ligneScenario(noms[k][0], m, zones, base);
        }
    }

    static void ligneScenario(String nom, Domaine d, List<String> zones, Map<String, Coupe> base) {
        StringBuilder sb = new StringBuilder(String.format("  %-48s", nom));
        for (String z : zones) {
            long f = flotVersZone(d, z).flot(), delta = f - base.get(z).flot();
            sb.append(String.format(" %12s", delta == 0 ? String.valueOf(f) : f + " (" + (delta > 0 ? "+" : "") + delta + ")"));
        }
        out.println(sb);
    }

    static void titre(String t) {
        out.println();
        out.println("=".repeat(t.length()));
        out.println(t);
        out.println("=".repeat(t.length()));
    }
}
