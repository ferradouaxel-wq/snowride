package snowride.modele;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Domaine skiable : points, zones, pistes, liaisons, services et bornes, avec le graphe qui les relie.
 * C'est l'état partagé par toutes les sessions ; seul le contrôleur le modifie.
 */
public class DomaineSkiable {
    private final String nom;
    private final Map<String, Zone> zones = new LinkedHashMap<>();
    private final Map<String, Point> points = new LinkedHashMap<>();
    private final Map<String, Piste> pistes = new LinkedHashMap<>();
    private final Map<String, Liaison> liaisons = new LinkedHashMap<>();
    private final Map<String, Service> services = new LinkedHashMap<>();
    private final List<Borne> bornes = new ArrayList<>();
    private final List<String> avertissements = new ArrayList<>();
    private final Graphe graphe = new Graphe();

    /** Crée un domaine vide. */
    public DomaineSkiable(String nom) { this.nom = nom; }

    // ------------------------------------------------------------------ construction

    /** Range un élément par identifiant, et refuse un identifiant déjà pris. */
    private static <T> void ranger(Map<String, T> m, String id, T element) {
        if (m.putIfAbsent(id, element) != null) throw new IllegalArgumentException("« " + id + " » est déjà défini(e)");
    }

    /** Ajoute une zone. */
    public void ajouter(Zone z) { ranger(zones, z.id(), z); }

    /** Ajoute un point : il devient un sommet du graphe. */
    public void ajouter(Point p) {
        ranger(points, p.getId(), p);
        graphe.ajouterSommet(p);
    }

    /** Ajoute une piste, sans ses tronçons (ils s'ajoutent ensuite comme liaisons). */
    public void ajouter(Piste p) { ranger(pistes, p.getId(), p); }

    /** Ajoute une liaison : elle devient un arc du graphe ; un tronçon est aussi rangé dans sa piste. */
    public void ajouter(Liaison l) {
        ranger(liaisons, l.getId(), l);
        graphe.ajouterArc(l);
        if (l instanceof TronconDePiste t) t.getPiste().ajouterTroncon(t);
    }

    /** Ajoute un service. */
    public void ajouter(Service s) { ranger(services, s.getId(), s); }

    /** Ajoute une borne. */
    public void ajouter(Borne b) { bornes.add(b); }

    /** Conserve un avertissement (domaine accepté malgré tout). */
    public void avertir(String message) { avertissements.add(message); }

    // ------------------------------------------------------------------ consultation (null si l'identifiant est inconnu)

    public String getNom() { return nom; }
    public Graphe getGraphe() { return graphe; }
    public Zone getZone(String id) { return zones.get(id); }
    public Point getPoint(String id) { return points.get(id); }
    public Piste getPiste(String id) { return pistes.get(id); }
    public Liaison getLiaison(String id) { return liaisons.get(id); }
    public Service getService(String id) { return services.get(id); }
    public Collection<Zone> getZones() { return Collections.unmodifiableCollection(zones.values()); }
    public Collection<Point> getPoints() { return Collections.unmodifiableCollection(points.values()); }
    public Collection<Piste> getPistes() { return Collections.unmodifiableCollection(pistes.values()); }
    public Collection<Liaison> getLiaisons() { return Collections.unmodifiableCollection(liaisons.values()); }
    public Collection<Service> getServices() { return Collections.unmodifiableCollection(services.values()); }
    public List<Borne> getBornes() { return Collections.unmodifiableList(bornes); }
    public List<String> getAvertissements() { return Collections.unmodifiableList(avertissements); }

    /** Les remontées, dans l'ordre du fichier. */
    public List<Remontee> getRemontees() {
        List<Remontee> l = new ArrayList<>();
        for (Liaison x : liaisons.values()) if (x instanceof Remontee r) l.add(r);
        return l;
    }

    /** La remontée d'identifiant donné ; erreur si elle n'existe pas. */
    public Remontee getRemontee(String id) {
        if (liaisons.get(id) instanceof Remontee r) return r;
        throw new IllegalArgumentException("remontée inconnue : " + id);
    }

    /** Les pieds de station (départ des skieurs pour l'étude de capacité). */
    public List<Point> piedsDeStation() {
        return points.values().stream().filter(p -> p.getType() == TypePoint.PIED_DE_STATION).toList();
    }

    /** Les points d'une zone. */
    public List<Point> pointsDe(Zone z) { return points.values().stream().filter(p -> p.getZone() == z).toList(); }

    /** Vrai si le domaine ne contient aucun point. */
    public boolean estVide() { return points.isEmpty(); }

    // ------------------------------------------------------------------ modification de l'état

    /**
     * Ouvre ou ferme une piste, un tronçon, une remontée ou un service. Renvoie vrai si l'état a changé ;
     * erreur si l'élément n'existe pas ou ne peut pas être fermé.
     */
    public boolean changerEtat(String id, boolean ouvert) {
        Piste p = pistes.get(id);
        Liaison l = liaisons.get(id);
        Service s = services.get(id);
        boolean avant;
        if (p != null) { avant = p.estOuverte(); p.setOuverte(ouvert); }
        else if (l instanceof Remontee r) { avant = r.estOuverte(); r.setOuverte(ouvert); }
        else if (l instanceof TronconDePiste t) { avant = t.estOuvert(); t.setOuvert(ouvert); }
        else if (l != null) throw new IllegalArgumentException(id + " est un passage à pied : il ne se ferme pas");
        else if (s != null) { avant = s.estOuvert(); s.setOuvert(ouvert); }
        else throw new IllegalArgumentException("aucune piste, remontée, tronçon ou service « " + id + " »");
        return avant != ouvert;
    }

    /** Le nom de l'élément (piste, liaison ou service), ou l'identifiant s'il est inconnu. */
    public String nomElement(String id) {
        if (pistes.containsKey(id)) return "la piste " + pistes.get(id);
        Liaison l = liaisons.get(id);
        if (l instanceof Remontee r) return "la remontée " + r.getNom();
        if (l != null) return "le tronçon " + id + " (" + l.description() + ")";
        return services.containsKey(id) ? "le service " + services.get(id).getNom() : id;
    }

    // ------------------------------------------------------------------ recherche d'un point par son nom

    /** Les points dont l'identifiant est le texte, ou dont le nom le contient (sans majuscules ni accents). */
    public List<Point> rechercherPoints(String texte) {
        String t = normaliser(texte);
        if (t.isEmpty()) return List.of();
        for (Point p : points.values()) if (p.getId().equalsIgnoreCase(texte.strip())) return List.of(p);
        return points.values().stream().filter(p -> normaliser(p.getNom()).contains(t)).toList();
    }

    /**
     * Les points dont le nom ressemble au texte (faute de frappe), du plus ressemblant au moins ressemblant :
     * distance d'édition au plus 2 avec le début du nom ou l'un de ses mots.
     */
    public List<Point> suggestions(String texte) {
        String t = normaliser(texte);
        Map<Point, Integer> ecart = new HashMap<>();
        for (Point p : points.values()) {
            String n = normaliser(p.getNom());
            int min = levenshtein(t, n);
            for (int k = Math.max(1, t.length() - 1); k <= t.length() + 1; k++)
                min = Math.min(min, levenshtein(t, n.substring(0, Math.min(k, n.length()))));
            for (String mot : n.split(" ")) min = Math.min(min, levenshtein(t, mot));
            if (min <= 2) ecart.put(p, min);
        }
        return points.values().stream().filter(ecart::containsKey).sorted(Comparator.comparing(ecart::get)).toList();
    }

    private static String normaliser(String s) {
        String d = Normalizer.normalize(s.strip().toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return d.replaceAll("\\p{M}", "").replaceAll("[^a-z0-9]+", " ").strip();
    }

    /** Distance d'édition : nombre minimal de lettres à ajouter, retirer ou changer pour passer de a à b. */
    private static int levenshtein(String a, String b) {
        int[][] d = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++)
            for (int j = 0; j <= b.length(); j++)
                if (i == 0 || j == 0) d[i][j] = i + j;
                else d[i][j] = Math.min(Math.min(d[i - 1][j], d[i][j - 1]) + 1,
                        d[i - 1][j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
        return d[a.length()][b.length()];
    }

    // ------------------------------------------------------------------ copie de travail

    /**
     * Copie indépendante du domaine : modifier la copie ne change pas l'original.
     * Sert à simuler une fermeture ou une amélioration (F07, F21). Les zones, qui ne changent jamais, sont partagées.
     */
    public DomaineSkiable copie() {
        DomaineSkiable c = new DomaineSkiable(nom);
        for (Zone z : zones.values()) c.ajouter(z);
        for (Point p : points.values()) c.ajouter(new Point(p.getId(), p.getNom(), p.getAltitude(), p.getType(), p.getZone()));
        for (Piste p : pistes.values()) c.ajouter(new Piste(p.getId(), p.getNom(), p.getNiveau(), p.getType(), p.estOuverte()));
        for (Liaison l : liaisons.values()) c.ajouter(l.copier(c));
        for (Service s : services.values())
            c.ajouter(new Service(s.getId(), s.getNom(), s.getType(), c.getPoint(s.getPoint().getId()), s.estOuvert()));
        for (Borne b : bornes) c.ajouter(new Borne(b.id(), b.nom(), c.getPoint(b.point().getId())));
        c.avertissements.addAll(avertissements);
        return c;
    }
}
