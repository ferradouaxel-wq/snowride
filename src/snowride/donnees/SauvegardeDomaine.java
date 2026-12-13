package snowride.donnees;

import snowride.modele.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Écrit un domaine dans le format v1, avec son état courant (F08) : le fichier écrit se recharge
 * avec {@link ChargeurDomaine} et donne le même domaine.
 */
public class SauvegardeDomaine {

    /**
     * Écrit le domaine d dans le fichier (remplacé s'il existe).
     *
     * @throws IOException si l'écriture échoue
     */
    public void sauvegarder(DomaineSkiable d, Path fichier) throws IOException {
        List<String> l = new ArrayList<>();
        l.add("# SnowRide - fichier de domaine (format v1, encodage UTF-8), écrit par le programme");
        l.add(ligne("DOMAINE", d.getNom()));
        l.add("");
        for (Zone z : d.getZones()) l.add(ligne("ZONE", z.id(), z.nom()));
        l.add("");
        for (Point p : d.getPoints()) l.add(ligne("POINT", p.getId(), p.getNom(), p.getAltitude(), p.getType(), p.getZone().id()));
        l.add("");
        for (Piste p : d.getPistes()) l.add(ligne("PISTE", p.getId(), p.getNom(), p.getNiveau(), p.getType(), etat(p.estOuverte())));
        l.add("");
        Liaison aller = null;   // les deux sens d'une liaison piétonne se suivent : on les écrit sur une seule ligne
        for (Liaison x : d.getLiaisons()) {
            String de = x.getOrigine().getId(), vers = x.getExtremite().getId();
            if (x instanceof TronconDePiste t)
                l.add(ligne("TRONCON", t.getId(), t.getPiste().getId(), de, vers, t.getLongueur()) + (t.estOuvert() ? "" : ";FERMEE"));
            else if (x instanceof Remontee r)
                l.add(ligne("REMONTEE", r.getId(), r.getNom(), r.getType(), de, vers, r.getLongueur(), r.getDureeTrajet(),
                        r.getDebit(), etat(r.estOuverte())));
            else if (aller == null) aller = x;
            else {
                l.add(ligne("PIETON", aller.getId(), x.getId(), vers, de, x.getLongueur()));
                aller = null;
            }
        }
        l.add("");
        for (Service s : d.getServices())
            l.add(ligne("SERVICE", s.getId(), s.getNom(), s.getType(), s.getPoint().getId(), s.estOuvert() ? "OUVERT" : "FERME"));
        for (Borne b : d.getBornes()) l.add(ligne("BORNE", b.id(), b.nom(), b.point().getId()));
        Files.write(fichier, l, StandardCharsets.UTF_8);
    }

    private static String etat(boolean ouverte) { return ouverte ? "OUVERTE" : "FERMEE"; }

    /** Assemble les champs d'une ligne avec des « ; » ; un nombre entier s'écrit sans décimale (900 et non 900.0). */
    private static String ligne(Object... champs) {
        return Stream.of(champs).map(x -> x instanceof Double n && n % 1 == 0 ? n.longValue() : x)
                .map(String::valueOf).collect(Collectors.joining(";"));
    }
}
