package snowride.modele;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Compte d'un gestionnaire du domaine ; seule l'empreinte SHA-256 du mot de passe est conservée. */
public class Gestionnaire {
    private final String identifiant;
    private final byte[] empreinte;

    /** Crée un compte à partir de l'empreinte SHA-256 du mot de passe, en hexadécimal. */
    public Gestionnaire(String identifiant, String empreinte) {
        this.identifiant = identifiant;
        this.empreinte = HexFormat.of().parseHex(empreinte);
    }

    public String getIdentifiant() { return identifiant; }

    /** Vrai si l'empreinte du mot de passe saisi est celle du compte. */
    public boolean verifier(String motDePasse) {
        try {
            byte[] saisie = MessageDigest.getInstance("SHA-256").digest(motDePasse.getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(saisie, empreinte);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }
}
