///  this holds Bob and Alice and the methods necessary for generating/exchanging keys
///


import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.*;
import java.security.spec.*;
import java.util.Base64;

public class Participant {
    final String name;

    // Symmetric (AES-256 / GCM)
    private SecretKey aesKey;               // shared after key-exchange step

    // Asymmetric (RSA-2048)
    private final PublicKey  rsaPublicKey;
    private final PrivateKey rsaPrivateKey;

    // ── Constructor: generates an RSA-2048 key pair on creation ──────────────
    Participant(String name) throws NoSuchAlgorithmException {
        this.name = name;
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("RSA");
        kpg.initialize(2048);
        KeyPair kp = kpg.generateKeyPair();
        this.rsaPublicKey  = kp.getPublic();
        this.rsaPrivateKey = kp.getPrivate();
    }

    // ── AES shared-key helpers ────────────────────────────────────────────────
    /** Generate a fresh AES-256 key (called by whichever party initiates). */
    SecretKey generateAESKey() throws NoSuchAlgorithmException {
        KeyGenerator kg = KeyGenerator.getInstance("AES");
        kg.init(256);
        this.aesKey = kg.generateKey();
        return this.aesKey;
    }

    /** Accept an AES key received (e.g. decrypted) from the other party. */
    void receiveAESKey(SecretKey key) { this.aesKey = key; }

    // ── RSA accessors ─────────────────────────────────────────────────────────
    PublicKey  getRSAPublicKey()  { return rsaPublicKey;  }
    PrivateKey getRSAPrivateKey() { return rsaPrivateKey; }
    SecretKey  getAESKey()        { return aesKey;        }
}
