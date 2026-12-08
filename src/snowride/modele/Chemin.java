package snowride.modele;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Suite ordonnée de liaisons consécutives (une même liaison peut revenir plusieurs fois). */
public abstract class Chemin {
    private final Point depart;
    private final List<Liaison> liaisons;

    /**
     * @param depart   point de départ (utile pour un chemin vide)
     * @param liaisons liaisons dans l'ordre ; chacune part de l'extrémité de la précédente
     */
    protected Chemin(Point depart, List<Liaison> liaisons) {
        this.depart = depart;
        this.liaisons = List.copyOf(liaisons);
        Point courant = depart;
        for (Liaison l : this.liaisons) {
            if (l.getOrigine() != courant)
                throw new IllegalArgumentException("chemin non consécutif : " + l.getId() + " ne part pas de " + courant.getId());
            courant = l.getExtremite();
        }
    }

    public Point getDepart() { return depart; }

    /** @return le dernier point du chemin */
    public Point getArrivee() { return liaisons.isEmpty() ? depart : liaisons.get(liaisons.size() - 1).getExtremite(); }

    public List<Liaison> getLiaisons() { return Collections.unmodifiableList(liaisons); }

    /** @return vrai si le chemin ne contient aucune liaison */
    public boolean estVide() { return liaisons.isEmpty(); }

    /**
     * @param niveau     niveau du skieur
     * @param parametres paramètres de durée
     * @return la durée totale en minutes
     */
    public double dureeTotale(NiveauSkieur niveau, ParametresDuree parametres) {
        double d = 0;
        for (Liaison l : liaisons) d += l.duree(niveau, parametres);
        return d;
    }

    /** @return la longueur skiée, en mètres (tronçons de piste seulement) */
    public double longueurPistes() {
        double s = 0;
        for (Liaison l : liaisons) if (l instanceof TronconDePiste) s += l.getLongueur();
        return s;
    }

    /** @return le dénivelé descendu à ski, en mètres */
    public int denivele() {
        int s = 0;
        for (Liaison l : liaisons) if (l instanceof TronconDePiste) s += l.denivele();
        return s;
    }

    /** @return le nombre de remontées empruntées */
    public int nbRemontees() {
        int n = 0;
        for (Liaison l : liaisons) if (l instanceof Remontee) n++;
        return n;
    }

    /** @return la couleur de la piste la plus difficile empruntée, ou null s'il n'y en a pas */
    public Niveau niveauMax() {
        Niveau max = null;
        for (Liaison l : liaisons)
            if (l instanceof TronconDePiste t && (max == null || t.getPiste().getNiveau().compareTo(max) > 0))
                max = t.getPiste().getNiveau();
        return max;
    }

    /** @return les pistes empruntées, dans l'ordre de première apparition */
    public Set<Piste> pistes() {
        Set<Piste> s = new LinkedHashSet<>();
        for (Liaison l : liaisons) if (l instanceof TronconDePiste t) s.add(t.getPiste());
        return s;
    }

    /** @return les identifiants des liaisons séparés par des espaces (« T4 T6 T3 ») */
    public String identifiants() {
        List<String> ids = new ArrayList<>();
        for (Liaison l : liaisons) ids.add(l.getId());
        return String.join(" ", ids);
    }

    @Override
    public String toString() { return identifiants(); }
}
