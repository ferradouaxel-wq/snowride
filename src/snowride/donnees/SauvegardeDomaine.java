package snowride.donnees;

import snowride.modele.Borne;
import snowride.modele.DomaineSkiable;
import snowride.modele.Liaison;
import snowride.modele.LiaisonPietonne;
import snowride.modele.Piste;
import snowride.modele.Point;
import snowride.modele.Remontee;
import snowride.modele.Service;
import snowride.modele.TronconDePiste;
import snowride.modele.Zone;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Écrit un domaine dans le format v1, avec son état courant (F08) : le fichier écrit se recharge
 * avec {@link ChargeurDomaine} et donne le même domaine.
 */
public class SauvegardeDomaine {

    /**
     * @param d       domaine à écrire
     * @param fichier fichier de destination (remplacé s'il existe)
     * @throws IOException si l'écriture échoue
     */
    public void sauvegarder(DomaineSkiable d, Path fichier) throws IOException {
        List<String> l = new ArrayList<>();
        l.add("# SnowRide - fichier de domaine (format v1, encodage UTF-8), écrit par le programme");
        l.add("DOMAINE;" + d.getNom());
        l.add("");
        for (Zone z : d.getZones()) l.add("ZONE;" + z.getId() + ";" + z.getNom());
        l.add("");
        for (Point p : d.getPoints())
            l.add(String.join(";", "POINT", p.getId(), p.getNom(), String.valueOf(p.getAltitude()), p.getType().name(), p.getZone().getId()));
        l.add("");
        for (Piste p : d.getPistes())
            l.add(String.join(";", "PISTE", p.getId(), p.getNom(), p.getNiveau().name(), p.getType().name(), p.estOuverte() ? "OUVERTE" : "FERMEE"));
        l.add("");
        Set<String> dejaEcrits = new HashSet<>();
        for (Liaison x : d.getLiaisons()) {
            if (x instanceof TronconDePiste t) {
                String ligne = String.join(";", "TRONCON", t.getId(), t.getPiste().getId(), t.getOrigine().getId(),
                        t.getExtremite().getId(), nombre(t.getLongueur()));
                l.add(t.estOuvert() ? ligne : ligne + ";FERMEE");
            } else if (x instanceof Remontee r) {
                l.add(String.join(";", "REMONTEE", r.getId(), r.getNom(), r.getType().name(), r.getOrigine().getId(),
                        r.getExtremite().getId(), nombre(r.getLongueur()), nombre(r.getDureeTrajet()),
                        String.valueOf(r.getDebit()), r.estOuverte() ? "OUVERTE" : "FERMEE"));
            } else if (x instanceof LiaisonPietonne p && !dejaEcrits.contains(p.getId())) {
                LiaisonPietonne retour = retour(d, p, dejaEcrits);
                dejaEcrits.add(p.getId());
                if (retour != null) {
                    dejaEcrits.add(retour.getId());
                    l.add(String.join(";", "PIETON", p.getId(), retour.getId(), p.getOrigine().getId(),
                            p.getExtremite().getId(), nombre(p.getLongueur())));
                }
            }
        }
        l.add("");
        for (Service s : d.getServices())
            l.add(String.join(";", "SERVICE", s.getId(), s.getNom(), s.getType().name(), s.getPoint().getId(), s.estOuvert() ? "OUVERT" : "FERME"));
        for (Borne b : d.getBornes()) l.add(String.join(";", "BORNE", b.getId(), b.getNom(), b.getPoint().getId()));
        Files.write(fichier, l, StandardCharsets.UTF_8);
    }

    /** Cherche le sens retour d'une liaison piétonne (même longueur, points inversés). */
    private static LiaisonPietonne retour(DomaineSkiable d, LiaisonPietonne p, Set<String> dejaEcrits) {
        for (Liaison x : d.getGraphe().successeurs(p.getExtremite().getIndice()))
            if (x instanceof LiaisonPietonne r && r != p && !dejaEcrits.contains(r.getId())
                    && r.getExtremite() == p.getOrigine() && r.getLongueur() == p.getLongueur()) return r;
        return null;
    }

    private static String nombre(double x) {
        return x == Math.rint(x) ? String.valueOf((long) x) : String.format(Locale.ROOT, "%s", x);
    }
}
