package snowride.algo;

import snowride.modele.Critere;
import snowride.modele.DomaineSkiable;
import snowride.modele.Liaison;
import snowride.modele.NiveauSkieur;
import snowride.modele.ParametresDuree;
import snowride.modele.Point;
import snowride.modele.Remontee;
import snowride.modele.Zone;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * F20 et F21 : capacité des remontées et goulots d'étranglement.
 *
 * <p>Pour chaque zone sans pied de station, on calcule le flot maximal depuis les pieds de station et la coupe
 * minimale. Trois indicateurs par remontée :
 * <ul>
 *   <li>I1 (goulot) : nombre de zones dont la remontée fait partie de la coupe minimale ;</li>
 *   <li>I2 (sollicitation) : part des itinéraires les plus rapides, sur tous les couples de points, qui l'empruntent ;</li>
 *   <li>I3 (gain marginal) : hausse du flot total si son débit augmente de {@value #HAUSSE_I3} skieurs/h.</li>
 * </ul>
 */
public class AnalyseCapacite {
    /** Hausse de débit utilisée pour l'indicateur I3. */
    public static final int HAUSSE_I3 = 500;

    private final ParametresDuree parametres;

    /** @param parametres paramètres de durée (pour I2) */
    public AnalyseCapacite(ParametresDuree parametres) { this.parametres = parametres; }

    /** Flot maximal vers une zone et remontées de la coupe minimale. */
    public record ResultatZone(Zone zone, long flot, List<Remontee> goulots) {
        /** @return vrai si la zone est accessible sans remontée (flot illimité) */
        public boolean illimite() { return flot >= Liaison.CAPACITE_INFINIE; }
    }

    /** Indicateurs d'une remontée. */
    public record Indicateurs(Remontee remontee, int i1, double i2, long i3) { }

    /** Résultat complet de l'analyse d'un domaine. */
    public record Rapport(List<ResultatZone> zones, List<Indicateurs> remontees, int nbCouples) { }

    /**
     * @param d domaine
     * @return les zones étudiées : toutes sauf celles qui contiennent un pied de station
     */
    public List<Zone> zonesCibles(DomaineSkiable d) {
        Set<Zone> bas = new HashSet<>();
        for (Point p : d.piedsDeStation()) bas.add(p.getZone());
        List<Zone> l = new ArrayList<>();
        for (Zone z : d.getZones()) if (!bas.contains(z)) l.add(z);
        return l;
    }

    /**
     * @param d domaine
     * @param z zone à atteindre
     * @return le flot maximal depuis les pieds de station vers les points de z, et ses goulots
     */
    public ResultatZone flotVers(DomaineSkiable d, Zone z) {
        FlotMaximal f = new FlotMaximal(d.getGraphe());
        long flot = f.calculer(d.piedsDeStation(), d.pointsDe(z));
        return new ResultatZone(z, flot, f.coupeMinimale());
    }

    /**
     * @param d domaine
     * @return le flot vers chaque zone étudiée, dans l'ordre du fichier
     */
    public Map<Zone, ResultatZone> flots(DomaineSkiable d) {
        Map<Zone, ResultatZone> m = new LinkedHashMap<>();
        for (Zone z : zonesCibles(d)) m.put(z, flotVers(d, z));
        return m;
    }

    /**
     * F20 : flots, goulots et indicateurs I1 à I3. Le domaine n'est pas modifié (I3 travaille sur des copies).
     *
     * @param d domaine
     * @return le rapport d'analyse
     */
    public Rapport analyser(DomaineSkiable d) {
        Map<Zone, ResultatZone> base = flots(d);
        // I2 : un Dijkstra depuis chaque point, sur G_ouv, skieur intermédiaire
        Map<Remontee, Integer> usage = new HashMap<>();
        int couples = 0;
        Dijkstra dj = new Dijkstra(d.getGraphe(), parametres, NiveauSkieur.INTERMEDIAIRE);
        for (Point s : d.getPoints()) {
            Dijkstra.Arbre a = dj.depuis(s, FiltreLiaison.ouvertes(), Critere.DUREE, null);
            for (Point t : d.getPoints()) {
                if (t == s || !a.atteint(t)) continue;
                couples++;
                for (Liaison l : a.itineraire(t).getLiaisons())
                    if (l instanceof Remontee r) usage.merge(r, 1, Integer::sum);
            }
        }
        List<Indicateurs> ind = new ArrayList<>();
        for (Remontee r : d.getRemontees()) {
            int i1 = 0;
            for (ResultatZone z : base.values()) if (z.goulots().contains(r)) i1++;
            DomaineSkiable plus = d.copie();
            Remontee rp = plus.getRemontee(r.getId());
            rp.setDebit(rp.getDebit() + HAUSSE_I3);
            long gain = 0;
            for (Zone z : base.keySet()) {
                ResultatZone avant = base.get(z);
                if (avant.illimite()) continue;
                gain += flotVers(plus, plus.getZone(z.getId())).flot() - avant.flot();
            }
            double i2 = couples == 0 ? 0 : (double) usage.getOrDefault(r, 0) / couples;
            ind.add(new Indicateurs(r, i1, i2, gain));
        }
        return new Rapport(new ArrayList<>(base.values()), ind, couples);
    }

    /**
     * F21 : applique des modifications sur une copie du domaine (le domaine réel ne change pas).
     *
     * @param d             domaine réel
     * @param modifications stratégies à appliquer, dans l'ordre
     * @return la copie modifiée
     */
    public DomaineSkiable simuler(DomaineSkiable d, List<Modification> modifications) {
        DomaineSkiable c = d.copie();
        for (Modification m : modifications) m.appliquer(c);
        return c;
    }
}
