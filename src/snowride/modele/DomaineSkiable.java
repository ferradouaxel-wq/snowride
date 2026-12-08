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
    private String nom;
    private final Map<String, Zone> zones = new LinkedHashMap<>();
    private final Map<String, Point> points = new LinkedHashMap<>();
    private final Map<String, Piste> pistes = new LinkedHashMap<>();
    private final Map<String, Liaison> liaisons = new LinkedHashMap<>();
    private final List<Service> services = new ArrayList<>();
    private final List<Borne> bornes = new ArrayList<>();
    private final List<String> avertissements = new ArrayList<>();
    private final Graphe graphe = new Graphe();

    /** @param nom nom du domaine */
    public DomaineSkiable(String nom) { this.nom = nom; }

    // ------------------------------------------------------------------ construction

    /** @param z zone à ajouter (identifiant unique) */
    public void ajouter(Zone z) { unique(zones, z.getId(), "zone"); zones.put(z.getId(), z); }

    /** @param p point à ajouter : il devient un sommet du graphe */
    public void ajouter(Point p) {
        unique(points, p.getId(), "point");
        points.put(p.getId(), p);
        graphe.ajouterSommet(p);
    }

    /** @param p piste à ajouter (ses tronçons sont ajoutés ensuite avec {@link #ajouter(Liaison)}) */
    public void ajouter(Piste p) { unique(pistes, p.getId(), "piste"); pistes.put(p.getId(), p); }

    /** @param l liaison à ajouter : elle devient un arc du graphe ; un tronçon est aussi rangé dans sa piste */
    public void ajouter(Liaison l) {
        unique(liaisons, l.getId(), "liaison");
        liaisons.put(l.getId(), l);
        graphe.ajouterArc(l);
        if (l instanceof TronconDePiste t) t.getPiste().ajouterTroncon(t);
    }

    /** @param s service à ajouter */
    public void ajouter(Service s) { services.add(s); }

    /** @param b borne à ajouter */
    public void ajouter(Borne b) { bornes.add(b); }

    /** @param message avertissement à conserver (domaine accepté malgré tout) */
    public void avertir(String message) { avertissements.add(message); }

    private static void unique(Map<String, ?> m, String id, String quoi) {
        if (m.containsKey(id)) throw new IllegalArgumentException(quoi + " « " + id + " » déjà défini(e)");
    }

    // ------------------------------------------------------------------ consultation

    public String getNom() { return nom; }

    public Graphe getGraphe() { return graphe; }

    /** @return le point d'identifiant donné, ou null */
    public Point getPoint(String id) { return points.get(id); }

    /** @return la liaison d'identifiant donné, ou null */
    public Liaison getLiaison(String id) { return liaisons.get(id); }

    /** @return la piste d'identifiant donné, ou null */
    public Piste getPiste(String id) { return pistes.get(id); }

    /** @return la zone d'identifiant donné, ou null */
    public Zone getZone(String id) { return zones.get(id); }

    public Collection<Point> getPoints() { return Collections.unmodifiableCollection(points.values()); }

    public Collection<Zone> getZones() { return Collections.unmodifiableCollection(zones.values()); }

    public Collection<Piste> getPistes() { return Collections.unmodifiableCollection(pistes.values()); }

    public Collection<Liaison> getLiaisons() { return Collections.unmodifiableCollection(liaisons.values()); }

    public List<Service> getServices() { return Collections.unmodifiableList(services); }

    public List<Borne> getBornes() { return Collections.unmodifiableList(bornes); }

    public List<String> getAvertissements() { return Collections.unmodifiableList(avertissements); }

    /** @return les remontées, dans l'ordre du fichier */
    public List<Remontee> getRemontees() {
        List<Remontee> l = new ArrayList<>();
        for (Liaison x : liaisons.values()) if (x instanceof Remontee r) l.add(r);
        return l;
    }

    /** @return la remontée d'identifiant donné */
    public Remontee getRemontee(String id) {
        if (liaisons.get(id) instanceof Remontee r) return r;
        throw new IllegalArgumentException("remontée inconnue : " + id);
    }

    /** @return les points de type pied de station (départ des skieurs pour l'étude de capacité) */
    public List<Point> piedsDeStation() {
        List<Point> l = new ArrayList<>();
        for (Point p : points.values()) if (p.getType() == TypePoint.PIED_DE_STATION) l.add(p);
        return l;
    }

    /** @return les points de la zone donnée */
    public List<Point> pointsDe(Zone z) {
        List<Point> l = new ArrayList<>();
        for (Point p : points.values()) if (p.getZone() == z) l.add(p);
        return l;
    }

    /** @return vrai si le domaine ne contient aucun point */
    public boolean estVide() { return points.isEmpty(); }

    // ------------------------------------------------------------------ modification de l'état

    /**
     * Ouvre ou ferme une piste, un tronçon, une remontée ou un service.
     *
     * @param id     identifiant de l'élément
     * @param ouvert nouvel état
     * @return vrai si l'état a changé, faux s'il était déjà dans cet état
     * @throws IllegalArgumentException si l'élément n'existe pas ou ne peut pas être fermé
     */
    public boolean changerEtat(String id, boolean ouvert) {
        Piste p = pistes.get(id);
        if (p != null) {
            if (p.estOuverte() == ouvert) return false;
            p.setOuverte(ouvert);
            return true;
        }
        Liaison l = liaisons.get(id);
        if (l instanceof Remontee r) {
            if (r.estOuverte() == ouvert) return false;
            r.setOuverte(ouvert);
            return true;
        }
        if (l instanceof TronconDePiste t) {
            if (t.estOuvert() == ouvert) return false;
            t.setOuvert(ouvert);
            return true;
        }
        if (l instanceof LiaisonPietonne)
            throw new IllegalArgumentException(id + " est un passage à pied : il ne se ferme pas");
        for (Service s : services)
            if (s.getId().equals(id)) {
                if (s.estOuvert() == ouvert) return false;
                s.setOuvert(ouvert);
                return true;
            }
        throw new IllegalArgumentException("aucune piste, remontée, tronçon ou service « " + id + " »");
    }

    /** @return le nom de l'élément (piste, liaison ou service) d'identifiant donné, ou l'identifiant */
    public String nomElement(String id) {
        if (pistes.containsKey(id)) return "la piste " + pistes.get(id);
        Liaison l = liaisons.get(id);
        if (l instanceof Remontee r) return "la remontée " + r.getNom();
        if (l != null) return "le tronçon " + id + " (" + l.description() + ")";
        for (Service s : services) if (s.getId().equals(id)) return "le service " + s.getNom();
        return id;
    }

    // ------------------------------------------------------------------ recherche d'un point par son nom

    /**
     * Cherche les points dont l'identifiant est le texte ou dont le nom le contient
     * (sans tenir compte des majuscules ni des accents).
     *
     * @param texte texte saisi
     * @return les points trouvés (vide si aucun)
     */
    public List<Point> rechercherPoints(String texte) {
        String t = normaliser(texte);
        List<Point> l = new ArrayList<>();
        if (t.isEmpty()) return l;
        for (Point p : points.values()) if (p.getId().equalsIgnoreCase(texte.strip())) return List.of(p);
        for (Point p : points.values()) if (normaliser(p.getNom()).contains(t)) l.add(p);
        return l;
    }

    /**
     * Propose les points dont le nom ressemble au texte (faute de frappe) : distance d'édition
     * au plus 2 avec le début du nom ou l'un de ses mots.
     *
     * @param texte texte saisi
     * @return les points proposés, du plus ressemblant au moins ressemblant
     */
    public List<Point> suggestions(String texte) {
        String t = normaliser(texte);
        Map<Point, Integer> score = new HashMap<>();
        for (Point p : points.values()) {
            String n = normaliser(p.getNom());
            int best = levenshtein(t, n);
            for (int k = Math.max(1, t.length() - 1); k <= t.length() + 1; k++)
                best = Math.min(best, levenshtein(t, n.substring(0, Math.min(k, n.length()))));
            for (String mot : n.split(" ")) best = Math.min(best, levenshtein(t, mot));
            if (best <= 2) score.put(p, best);
        }
        List<Point> l = new ArrayList<>(score.keySet());
        l.sort(Comparator.comparing(score::get));
        return l;
    }

    static String normaliser(String s) {
        String d = Normalizer.normalize(s.strip().toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return d.replaceAll("\\p{M}", "").replaceAll("[^a-z0-9]+", " ").strip();
    }

    static int levenshtein(String a, String b) {
        int[] prec = new int[b.length() + 1], cour = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prec[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cour[0] = i;
            for (int j = 1; j <= b.length(); j++)
                cour[j] = Math.min(Math.min(cour[j - 1], prec[j]) + 1, prec[j - 1] + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
            int[] x = prec; prec = cour; cour = x;
        }
        return prec[b.length()];
    }

    // ------------------------------------------------------------------ copie de travail

    /**
     * Copie complète et indépendante du domaine : modifier la copie ne change pas l'original.
     * Sert à simuler une fermeture ou une amélioration (F07, F21) sans toucher au domaine réel.
     *
     * @return la copie
     */
    public DomaineSkiable copie() {
        DomaineSkiable c = new DomaineSkiable(nom);
        Map<Zone, Zone> mz = new HashMap<>();
        for (Zone z : zones.values()) { Zone n = new Zone(z.getId(), z.getNom()); mz.put(z, n); c.ajouter(n); }
        Map<Point, Point> mp = new HashMap<>();
        for (Point p : points.values()) {
            Point n = new Point(p.getId(), p.getNom(), p.getAltitude(), p.getType(), mz.get(p.getZone()));
            mp.put(p, n);
            c.ajouter(n);
        }
        Map<Piste, Piste> mpi = new HashMap<>();
        for (Piste p : pistes.values()) {
            Piste n = new Piste(p.getId(), p.getNom(), p.getNiveau(), p.getType(), p.estOuverte());
            mpi.put(p, n);
            c.ajouter(n);
        }
        for (Liaison l : liaisons.values()) c.ajouter(l.copier(mp, mpi));
        for (Service s : services) c.ajouter(new Service(s.getId(), s.getNom(), s.getType(), mp.get(s.getPoint()), s.estOuvert()));
        for (Borne b : bornes) c.ajouter(new Borne(b.getId(), b.getNom(), mp.get(b.getPoint())));
        c.avertissements.addAll(avertissements);
        return c;
    }

    @Override
    public String toString() { return nom; }
}
