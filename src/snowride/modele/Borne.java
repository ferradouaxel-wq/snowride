package snowride.modele;

/** Borne interactive installée à un point : c'est le point de départ de l'usager qui l'utilise. */
public record Borne(String id, String nom, Point point) { }
