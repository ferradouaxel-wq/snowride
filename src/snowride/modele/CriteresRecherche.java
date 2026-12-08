package snowride.modele;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/**
 * Préférences de l'usager pour une recherche : elles définissent le graphe partiel G_c
 * (arcs acceptés) et le critère optimisé.
 */
public class CriteresRecherche {
    private Niveau niveauMax = Niveau.NOIR;
    private final Set<TypeRemontee> typesExclus = EnumSet.noneOf(TypeRemontee.class);
    private final Set<String> pistesEvitees = new HashSet<>();
    private Critere critere = Critere.DUREE;
    private double dureeMax = Double.POSITIVE_INFINITY;
    private boolean retourAuDepart = true;

    /**
     * Teste si une liaison respecte les préférences (sans regarder si elle est ouverte).
     *
     * @param l liaison à tester
     * @return vrai si la liaison peut faire partie d'un itinéraire
     */
    public boolean accepte(Liaison l) {
        if (l instanceof TronconDePiste t)
            return t.getPiste().getNiveau().auPlus(niveauMax) && !pistesEvitees.contains(t.getPiste().getId());
        if (l instanceof Remontee r) return !typesExclus.contains(r.getType());
        return true;
    }

    public Niveau getNiveauMax() { return niveauMax; }

    /** @param n niveau de piste le plus difficile accepté @return ces critères */
    public CriteresRecherche niveauMax(Niveau n) { niveauMax = n; return this; }

    /** @param t type de remontée à éviter @return ces critères */
    public CriteresRecherche exclure(TypeRemontee t) { typesExclus.add(t); return this; }

    /** @param idPiste piste à éviter @return ces critères */
    public CriteresRecherche eviter(String idPiste) { pistesEvitees.add(idPiste); return this; }

    public Set<TypeRemontee> getTypesExclus() { return typesExclus; }

    public Set<String> getPistesEvitees() { return pistesEvitees; }

    public Critere getCritere() { return critere; }

    /** @param c critère optimisé @return ces critères */
    public CriteresRecherche critere(Critere c) { critere = c; return this; }

    public double getDureeMax() { return dureeMax; }

    /** @param minutes durée maximale d'un parcours de glisse @return ces critères */
    public CriteresRecherche dureeMax(double minutes) { dureeMax = minutes; return this; }

    public boolean isRetourAuDepart() { return retourAuDepart; }

    /** @param r vrai si le parcours de glisse doit revenir au point de départ @return ces critères */
    public CriteresRecherche retourAuDepart(boolean r) { retourAuDepart = r; return this; }
}
