package snowride.modele;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

/**
 * Préférences de l'usager pour une recherche : elles définissent le graphe partiel G_c (arcs acceptés) et le
 * critère optimisé. Chaque réglage renvoie l'objet, pour les enchaîner : {@code new CriteresRecherche().dureeMax(45)}.
 */
public class CriteresRecherche {
    private Niveau niveauMax = Niveau.NOIR;
    private final Set<TypeRemontee> typesExclus = EnumSet.noneOf(TypeRemontee.class);
    private final Set<String> pistesEvitees = new HashSet<>();
    private Critere critere = Critere.DUREE;
    private double dureeMax = Double.POSITIVE_INFINITY;
    private boolean retourAuDepart = true;

    /** Vrai si la liaison respecte les préférences (sans regarder si elle est ouverte). */
    public boolean accepte(Liaison l) {
        if (l instanceof TronconDePiste t)
            return t.getPiste().getNiveau().auPlus(niveauMax) && !pistesEvitees.contains(t.getPiste().getId());
        return !(l instanceof Remontee r && typesExclus.contains(r.getType()));
    }

    /** Niveau de piste le plus difficile accepté. */
    public CriteresRecherche niveauMax(Niveau n) { niveauMax = n; return this; }

    /** Type de remontée à éviter. */
    public CriteresRecherche exclure(TypeRemontee t) { typesExclus.add(t); return this; }

    /** Identifiant d'une piste à éviter. */
    public CriteresRecherche eviter(String idPiste) { pistesEvitees.add(idPiste); return this; }

    /** Critère optimisé. */
    public CriteresRecherche critere(Critere c) { critere = c; return this; }

    /** Durée maximale d'un parcours de glisse, en minutes. */
    public CriteresRecherche dureeMax(double minutes) { dureeMax = minutes; return this; }

    /** Vrai si le parcours de glisse doit revenir au point de départ. */
    public CriteresRecherche retourAuDepart(boolean r) { retourAuDepart = r; return this; }

    public Niveau getNiveauMax() { return niveauMax; }
    public Critere getCritere() { return critere; }
    public double getDureeMax() { return dureeMax; }
    public boolean isRetourAuDepart() { return retourAuDepart; }
}
