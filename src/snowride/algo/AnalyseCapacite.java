package snowride.algo;

import snowride.modele.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

    /** Crée l'analyse ; les paramètres de durée servent à I2. */
    public AnalyseCapacite(ParametresDuree parametres) { this.parametres = parametres; }

    /** Flot maximal vers une zone et remontées de la coupe minimale. */
    public record ResultatZone(Zone zone, long flot, List<Remontee> goulots) {
        /** Vrai si la zone est accessible sans remontée (flot illimité). */
        public boolean illimite() { return flot >= Liaison.CAPACITE_INFINIE; }
    }

    /** Indicateurs d'une remontée. */
    public record Indicateurs(Remontee remontee, int i1, double i2, long i3) { }

    /** Résultat complet de l'analyse d'un domaine. */
    public record Rapport(List<ResultatZone> zones, List<Indicateurs> remontees, int nbCouples) { }

    /** Flot maximal depuis les pieds de station vers les points de la zone z, et ses goulots. */
    public ResultatZone flotVers(DomaineSkiable d, Zone z) {
        FlotMaximal f = new FlotMaximal(d.getGraphe());
        long flot = f.calculer(d.piedsDeStation(), d.pointsDe(z));
        return new ResultatZone(z, flot, f.coupeMinimale());
    }

    /** Flot vers chaque zone qui ne contient pas de pied de station, dans l'ordre du fichier. */
    public Map<Zone, ResultatZone> flots(DomaineSkiable d) {
        List<Zone> enBas = d.piedsDeStation().stream().map(Point::getZone).toList();
        Map<Zone, ResultatZone> m = new LinkedHashMap<>();
        for (Zone z : d.getZones()) if (!enBas.contains(z)) m.put(z, flotVers(d, z));
        return m;
    }

    /** F20 : flots, goulots et indicateurs I1 à I3. Le domaine n'est pas modifié (I3 travaille sur des copies). */
    public Rapport analyser(DomaineSkiable d) {
        List<ResultatZone> base = List.copyOf(flots(d).values());
        // I2 : un Dijkstra depuis chaque point, sur G_ouv, skieur intermédiaire
        Map<Liaison, Integer> usage = new HashMap<>();
        int couples = 0;
        Dijkstra dj = new Dijkstra(d.getGraphe(), parametres, NiveauSkieur.INTERMEDIAIRE);
        for (Point s : d.getPoints()) {
            Dijkstra.Arbre a = dj.depuis(s, FiltreLiaison.ouvertes(), Critere.DUREE, null);
            for (Point t : d.getPoints()) {
                if (t == s || !a.atteint(t)) continue;
                couples++;
                for (Liaison l : a.itineraire(t).getLiaisons()) usage.merge(l, 1, Integer::sum);
            }
        }
        List<Indicateurs> ind = new ArrayList<>();
        for (Remontee r : d.getRemontees()) {
            DomaineSkiable plus = simuler(d, List.of(Modification.augmenter(r.getId(), r.getDebit() + HAUSSE_I3)));
            int i1 = 0;
            long i3 = 0;
            for (ResultatZone avant : base) {
                if (avant.goulots().contains(r)) i1++;
                if (!avant.illimite()) i3 += flotVers(plus, avant.zone()).flot() - avant.flot();
            }
            ind.add(new Indicateurs(r, i1, couples == 0 ? 0 : (double) usage.getOrDefault(r, 0) / couples, i3));
        }
        return new Rapport(base, ind, couples);
    }

    /** F21 : applique des modifications, dans l'ordre, sur une copie du domaine (le domaine réel ne change pas). */
    public DomaineSkiable simuler(DomaineSkiable d, List<Modification> modifications) {
        DomaineSkiable c = d.copie();
        for (Modification m : modifications) m.appliquer(c);
        return c;
    }
}
