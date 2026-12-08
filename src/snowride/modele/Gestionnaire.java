package snowride.modele;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Compte d'un gestionnaire du domaine ; seule l'empreinte SHA-256 du mot de passe est conservée. */
public class Gestionnaire {
    private final String identifiant;
    private final String empreinte;

    /**
     * @param identifiant identifiant de connexion
     * @param empreinte   empreinte SHA-256 du mot de passe, en hexadécimal
     */
    public Gestionnaire(String identifiant, String empreinte) {
        this.identifiant = identifiant;
        this.empreinte = empreinte.toLowerCase();
    }

    public String getIdentifiant() { return identifiant; }

    /**
     * @param motDePasse mot de passe saisi
     * @return vrai si son empreinte est celle du compte
     */
    public boolean verifier(String motDePasse) {
        return MessageDigest.isEqual(empreinte(motDePasse).getBytes(StandardCharsets.US_ASCII),
                empreinte.getBytes(StandardCharsets.US_ASCII));
    }

    /**
     * @param motDePasse texte à hacher
     * @return l'empreinte SHA-256 en hexadécimal minuscule
     */
    public static String empreinte(String motDePasse) {
        try {
            byte[] h = MessageDigest.getInstance("SHA-256").digest(motDePasse.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(h);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }
}
