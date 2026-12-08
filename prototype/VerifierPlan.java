import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Exécute les tests du plan de tests (livrable 4) que le prototype permet déjà de vérifier,
 * et compare chaque résultat obtenu au résultat attendu.
 * Réutilise les méthodes de ExperienceCapacite (même dossier).
 * Lancement : java prototype/VerifierPlan.java donnees
 */
public class VerifierPlan {
    static Path dossier;
    static ExperienceCapacite.Parametres p;
    static int ok = 0, ko = 0;
    static final List<String> lignes = new ArrayList<>();

    public static void main(String[] args) throws Exception {
        dossier = Path.of(args.length > 0 ? args[0] : "donnees");
        p = ExperienceCapacite.chargerParametres(dossier.resolve("parametres.txt"));

        // ---------------------------------------------------------------- chargement et validation
        ExperienceCapacite.Domaine d1 = charger("domaine_exemple.txt");
        verifier("CH1", "D1 accepté : 6 points, 12 arcs, 3 remontées", "6/12/3",
                d1.points.size() + "/" + d1.arcs.size() + "/" + nbRemontees(d1));
        verifier("CH2", "D2 refusé, erreurs aux lignes 7, 9, 11, 13, 15, 17", "[7, 9, 11, 13, 15, 17]", lignesErreurs("test_erreurs_format.txt"));
        verifier("CH3", "D3 refusé avec 7 incohérences", "7", String.valueOf(nbErreurs("test_incoherences.txt")));
        ExperienceCapacite.Domaine d4 = charger("test_non_connexe.txt");
        verifier("CH4", "D4 accepté avec 2 avertissements (morceaux, point isolé H)", "2 avertissements, H isolé",
                d4.avertissements.size() + " avertissements" + (d4.avertissements.toString().contains("isolé : H") ? ", H isolé" : ""));
        ExperienceCapacite.Domaine d5 = charger("domaine_deux_vallees.txt");
        verifier("CH5", "D5 accepté : 8 points, 7 remontées", "8/7", d5.points.size() + "/" + nbRemontees(d5));
        ExperienceCapacite.Domaine d6 = charger("domaine_lioran.txt");
        verifier("CH6", "D6 (Le Lioran) accepté : 119 points, 19 remontées", "119/19", d6.points.size() + "/" + nbRemontees(d6));
        Path tmp = Files.createTempFile("snowride", ".txt");
        Files.writeString(tmp, "DOMAINE;t\nZONE;Z;z\nPOINT;A;a;1000;PIED_DE_STATION;Z\nPOINT;B;b;1500;SOMMET;Z\n"
                + "REMONTEE;R;r;TELESKI;A;B;900;5;;OUVERTE\n", StandardCharsets.UTF_8);
        ExperienceCapacite.Domaine dt = ExperienceCapacite.chargerDomaine(tmp, p.debitDefaut);
        verifier("CH7", "Débit absent : débit par défaut du type (téléski)", "900", String.valueOf(dt.arc("R").debit));
        String introuvable;
        try { ExperienceCapacite.chargerDomaine(dossier.resolve("absent.txt"), p.debitDefaut); introuvable = "chargé"; }
        catch (NoSuchFileException e) { introuvable = "NoSuchFileException"; }
        verifier("CH8", "Fichier introuvable : exception, rien n'est chargé", "NoSuchFileException", introuvable);

        // ---------------------------------------------------------------- algorithmes (domaine D1)
        verifier("AL1", "P1 : itinéraire le plus rapide D → A", "T4 T6 T3 23,0", itineraire(d1, "D", "A"));
        verifier("AL2", "P1 : itinéraire le plus rapide A → D", "R1 R2 26,0", itineraire(d1, "A", "D"));
        verifier("AL3", "P2 : D → A, niveau maximal rouge", "T5 T6 T3 23,6", itineraire(niveauMax(d1, "ROUGE"), "D", "A"));
        verifier("AL4", "P2 : D → A, niveau maximal bleu : aucune solution", "aucun", itineraire(niveauMax(d1, "BLEU"), "D", "A"));
        verifier("AL5", "Départ = arrivée : itinéraire vide", " 0,0", itineraire(d1, "B", "B"));
        verifier("AL6", "P4 : Desc(A) si R2 est fermée", "[A, B, C, E, F]", descendants(fermer(d1, "R2"), "A").toString());
        verifier("AL7", "P4 : arcs critiques depuis A", "[R1, T1, R2]", arcsCritiques(d1, "A").toString());
        verifier("AL8", "P5 : poste de secours le plus proche de E (postes en A et D)", "A 17,6", plusProche(d1, "E", "A", "D"));

        // ---------------------------------------------------------------- modification de l'état du domaine
        verifier("EM1", "Fermer le tronçon T4 : D → A", "T5 T6 T3 23,6", itineraire(fermer(d1, "T4"), "D", "A"));
        verifier("EM2", "Fermer la piste Le Pic (T5, T6) : D → A", "T4 T7 L2 T3 23,6", itineraire(fermerPiste(d1, "P4"), "D", "A"));
        ExperienceCapacite.Domaine sansR2 = fermer(d1, "R2");
        verifier("EM3", "Fermer R2 : A → D impossible", "aucun", itineraire(sansR2, "A", "D"));
        sansR2.arc("R2").ouvert = true;
        verifier("EM4", "Rouvrir R2 : A → D redevient possible", "R1 R2 26,0", itineraire(sansR2, "A", "D"));
        verifier("EM5", "Fermer le poste de secours de A : le plus proche de E devient D", "D 19,9", plusProche(d1, "E", "D"));
        verifier("EM6", "Fermer R1 : plus aucun skieur ne monte au Grand Pic", "0", String.valueOf(ExperienceCapacite.flotVersZone(fermer(d1, "R1"), "Z3").flot()));

        // ---------------------------------------------------------------- capacité et goulots (P7)
        verifier("CA1", "D1 : flot vers le Grand Pic et goulot", "2000 [R1]", coupe(d1, "Z3"));
        verifier("CA2", "D1 : R1 portée à 3000 : flot vers le Grand Pic", "2400 [R2, R3]",
                coupe(modifier(d1, ExperienceCapacite.remplacer("R1", "TELECABINE", 3000, 7)), "Z3"));
        verifier("CA3", "D1 : R2 doublée : aucun gain", "2000 [R1]", coupe(modifier(d1, ExperienceCapacite.doubler("R2")), "Z3"));
        verifier("CA4", "D5 : flot vers le col et goulots", "2000 [RE, RF]", coupe(d5, "ZC"));
        verifier("CA5", "D5 : RD remplacée et RF doublée : flot vers le col", "2800",
                String.valueOf(ExperienceCapacite.flotVersZone(modifier(d5, ExperienceCapacite.remplacer("RD", "TELESIEGE", 2000, 5),
                        ExperienceCapacite.doubler("RF")), "ZC").flot()));
        verifier("CA6", "D6 : flot vers les crêtes et goulots", "2800 [R7, R15]", coupe(d6, "Z3"));

        // ---------------------------------------------------------------- cas limites
        verifier("CL1", "D4 : A → G (autre secteur) : aucune solution", "aucun", itineraire(d4, "A", "G"));

        lignes.add("");
        lignes.add(ok + " test(s) réussi(s), " + ko + " échec(s)");
        Path sortie = dossier.resolve("resultats_plan_de_tests.txt");
        Files.write(sortie, lignes, StandardCharsets.UTF_8);
        System.out.println(ok + " réussi(s), " + ko + " échec(s) ; détail dans " + sortie);
    }

    // ---------------------------------------------------------------- outils

    static void verifier(String id, String objectif, String attendu, String obtenu) {
        boolean bon = attendu.trim().equals(obtenu.trim());
        if (bon) ok++; else ko++;
        lignes.add(String.format("%-4s %-6s %-62s attendu : %-22s obtenu : %s", id, bon ? "OK" : "ÉCHEC", objectif, attendu, obtenu));
    }

    static ExperienceCapacite.Domaine charger(String f) throws Exception {
        return ExperienceCapacite.chargerDomaine(dossier.resolve(f), p.debitDefaut);
    }

    static long nbRemontees(ExperienceCapacite.Domaine d) {
        return d.arcs.stream().filter(a -> a.sorte == ExperienceCapacite.Sorte.REMONTEE).count();
    }

    static List<String> erreurs(String f) throws Exception {
        try { charger(f); return List.of(); } catch (ExperienceCapacite.FichierInvalideException e) { return e.erreurs; }
    }

    static String lignesErreurs(String f) throws Exception {
        List<Integer> l = new ArrayList<>();
        for (String e : erreurs(f)) l.add(Integer.parseInt(e.replaceAll("^ligne (\\d+).*$", "$1")));
        return l.toString();
    }

    static int nbErreurs(String f) throws Exception { return erreurs(f).size(); }

    static String itineraire(ExperienceCapacite.Domaine d, String de, String vers) {
        double[] dist = new double[d.points.size()];
        int s = d.points.get(de).indice, t = d.points.get(vers).indice;
        ExperienceCapacite.Arc[] arr = ExperienceCapacite.dijkstra(d, p, ExperienceCapacite.successeurs(d), s, "INTERMEDIAIRE", dist);
        if (Double.isInfinite(dist[t])) return "aucun";
        StringBuilder sb = new StringBuilder();
        for (ExperienceCapacite.Arc a : ExperienceCapacite.chemin(arr, s, t)) sb.append(sb.length() > 0 ? " " : "").append(a.id);
        return sb + String.format(Locale.FRANCE, " %.1f", dist[t]);
    }

    static String plusProche(ExperienceCapacite.Domaine d, String de, String... cibles) {
        double[] dist = new double[d.points.size()];
        ExperienceCapacite.dijkstra(d, p, ExperienceCapacite.successeurs(d), d.points.get(de).indice, "INTERMEDIAIRE", dist);
        String meilleur = null;
        for (String c : cibles) if (meilleur == null || dist[d.points.get(c).indice] < dist[d.points.get(meilleur).indice]) meilleur = c;
        return meilleur + String.format(Locale.FRANCE, " %.1f", dist[d.points.get(meilleur).indice]);
    }

    static ExperienceCapacite.Domaine fermer(ExperienceCapacite.Domaine d, String id) {
        ExperienceCapacite.Domaine c = d.copie();
        c.arc(id).ouvert = false;
        return c;
    }

    static ExperienceCapacite.Domaine fermerPiste(ExperienceCapacite.Domaine d, String piste) {
        ExperienceCapacite.Domaine c = d.copie();
        for (ExperienceCapacite.Arc a : c.arcs) if (piste.equals(a.piste)) a.ouvert = false;
        return c;
    }

    /** G_c pour un niveau maximal : les tronçons plus difficiles sont retirés. */
    static ExperienceCapacite.Domaine niveauMax(ExperienceCapacite.Domaine d, String max) {
        List<String> ordre = List.of("VERT", "BLEU", "ROUGE", "NOIR");
        ExperienceCapacite.Domaine c = d.copie();
        for (ExperienceCapacite.Arc a : c.arcs)
            if (a.sorte == ExperienceCapacite.Sorte.TRONCON && ordre.indexOf(c.niveauPiste.get(a.piste)) > ordre.indexOf(max)) a.ouvert = false;
        return c;
    }

    @SafeVarargs
    static ExperienceCapacite.Domaine modifier(ExperienceCapacite.Domaine d, ExperienceCapacite.Modification... m) {
        ExperienceCapacite.Domaine c = d.copie();
        for (ExperienceCapacite.Modification x : m) x.appliquer(c);
        return c;
    }

    static String coupe(ExperienceCapacite.Domaine d, String zone) {
        ExperienceCapacite.Coupe c = ExperienceCapacite.flotVersZone(d, zone);
        List<String> g = new ArrayList<>(c.goulots());
        Collections.sort(g, Comparator.comparingInt(String::length).thenComparing(Comparator.naturalOrder()));
        return c.flot() + " " + g;
    }

    /** BFS sur les arcs ouverts ; renvoie les points atteints (triés) et, si demandé, les arcs de l'arborescence. */
    static List<String> descendants(ExperienceCapacite.Domaine d, String de) { return bfs(d, de, null); }

    static List<String> bfs(ExperienceCapacite.Domaine d, String de, List<ExperienceCapacite.Arc> arbre) {
        List<List<ExperienceCapacite.Arc>> succ = ExperienceCapacite.successeurs(d);
        boolean[] vu = new boolean[d.points.size()];
        ArrayDeque<Integer> f = new ArrayDeque<>();
        int s = d.points.get(de).indice;
        vu[s] = true; f.add(s);
        while (!f.isEmpty()) {
            int u = f.poll();
            for (ExperienceCapacite.Arc a : succ.get(u)) {
                if (!a.ouvert || vu[a.extremite.indice]) continue;
                vu[a.extremite.indice] = true; f.add(a.extremite.indice);
                if (arbre != null) arbre.add(a);
            }
        }
        List<String> l = new ArrayList<>();
        for (ExperienceCapacite.Point pt : d.points.values()) if (vu[pt.indice]) l.add(pt.id);
        Collections.sort(l);
        return l;
    }

    /** Arcs critiques : seuls les arcs de l'arborescence du BFS peuvent réduire Desc(s). */
    static List<String> arcsCritiques(ExperienceCapacite.Domaine d, String de) {
        List<ExperienceCapacite.Arc> arbre = new ArrayList<>();
        int avant = bfs(d, de, arbre).size();
        List<String> l = new ArrayList<>();
        for (ExperienceCapacite.Arc a : arbre) if (bfs(fermer(d, a.id), de, null).size() < avant) l.add(a.id);
        return l;
    }
}
