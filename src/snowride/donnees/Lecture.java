package snowride.donnees;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Outils communs aux chargeurs : découpage des lignes et conversion des champs. */
final class Lecture {

    private Lecture() { }

    /** Ligne utile d'un fichier : numéro et champs (sans espaces autour). */
    record Ligne(int numero, String[] champs) {
        String type() { return champs[0]; }
    }

    /**
     * Lit un fichier UTF-8 et renvoie ses lignes utiles (les lignes vides et « # » sont ignorées).
     *
     * @throws IOException si le fichier est introuvable ou illisible
     */
    static List<Ligne> lignes(Path fichier) throws IOException {
        List<String> brutes = Files.readAllLines(fichier, StandardCharsets.UTF_8);
        List<Ligne> l = new ArrayList<>();
        for (int i = 0; i < brutes.size(); i++) {
            String s = brutes.get(i).strip();
            if (i == 0 && s.startsWith("﻿")) s = s.substring(1);
            if (s.isEmpty() || s.startsWith("#")) continue;
            String[] c = s.split(";", -1);
            for (int k = 0; k < c.length; k++) c[k] = c[k].strip();
            l.add(new Ligne(i + 1, c));
        }
        return l;
    }

    static int entier(String s, String champ) {
        try { return Integer.parseInt(s); }
        catch (NumberFormatException e) { throw new IllegalArgumentException(champ + " « " + s + " » n'est pas un entier"); }
    }

    static double reel(String s, String champ) {
        try { return Double.parseDouble(s); }
        catch (NumberFormatException e) { throw new IllegalArgumentException(champ + " « " + s + " » n'est pas un nombre"); }
    }

    /** Lit un état : OUVERTE / OUVERT ou FERMEE / FERME. */
    static boolean etat(String s) {
        return switch (s) {
            case "OUVERTE", "OUVERT" -> true;
            case "FERMEE", "FERME" -> false;
            default -> throw new IllegalArgumentException("état « " + s + " » inconnu (OUVERTE ou FERMEE)");
        };
    }
}
