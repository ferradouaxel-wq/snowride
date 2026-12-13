package snowride.modele;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Suite ordonnée de liaisons consécutives (une même liaison peut revenir plusieurs fois), avec sa durée. */
public abstract class Chemin {
    private final Point depart;
    private final List<Liaison> liaisons;
    private final double duree;

    /** Crée un chemin et vérifie que chaque liaison part de l'extrémité de la précédente ; durée en minutes. */
    protected Chemin(Point depart, List<Liaison> liaisons, double duree) {
        this.depart = depart;
        this.liaisons = List.copyOf(liaisons);
        this.duree = duree;
        Point courant = depart;
        for (Liaison l : liaisons) {
            if (l.getOrigine() != courant)
                throw new IllegalArgumentException("chemin non consécutif : " + l.getId() + " ne part pas de " + courant.getId());
            courant = l.getExtremite();
        }
    }

    public Point getDepart() { return depart; }
    public Point getArrivee() { return estVide() ? depart : liaisons.get(liaisons.size() - 1).getExtremite(); }
    public List<Liaison> getLiaisons() { return liaisons; }

    /** Durée totale (min) calculée lors de la recherche. */
    public double getDuree() { return duree; }

    /** Vrai si le chemin ne contient aucune liaison. */
    public boolean estVide() { return liaisons.isEmpty(); }

    /** Durée totale (min) recalculée pour un niveau de skieur. */
    public double dureeTotale(NiveauSkieur niveau, ParametresDuree parametres) {
        double d = 0;
        for (Liaison l : liaisons) d += l.duree(niveau, parametres);
        return d;
    }

    /** Longueur skiée, en mètres (tronçons de piste seulement). */
    public double longueurPistes() {
        double s = 0;
        for (Liaison l : liaisons) if (l instanceof TronconDePiste) s += l.getLongueur();
        return s;
    }

    /** Dénivelé descendu à ski, en mètres. */
    public int denivele() {
        int s = 0;
        for (Liaison l : liaisons) if (l instanceof TronconDePiste) s += l.denivele();
        return s;
    }

    /** Nombre de remontées empruntées. */
    public int nbRemontees() {
        int n = 0;
        for (Liaison l : liaisons) if (l instanceof Remontee) n++;
        return n;
    }

    /** Pistes empruntées, dans l'ordre de première apparition. */
    public Set<Piste> pistes() {
        Set<Piste> s = new LinkedHashSet<>();
        for (Liaison l : liaisons) if (l instanceof TronconDePiste t) s.add(t.getPiste());
        return s;
    }

    /** Couleur de la piste la plus difficile empruntée, ou null s'il n'y en a pas. */
    public Niveau niveauMax() { return pistes().stream().map(Piste::getNiveau).max(Niveau::compareTo).orElse(null); }

    /** Identifiants des liaisons, séparés par des espaces (« T4 T6 T3 »). */
    public String identifiants() { return liaisons.stream().map(Liaison::getId).collect(Collectors.joining(" ")); }
}
