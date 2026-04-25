// ── Main ──────────────────────────────────────────────────────────────────
import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.*;
import java.security.spec.*;
import java.util.Base64;

// ── Main ──────────────────────────────────────────────────────────────────

public static void main(String[] args) throws Exception {

    // ── Create participants ───────────────────────────────────────────────
    Participant alice = new Participant("Alice");
    Participant bob = new Participant("Bob");

    System.out.println("  Alice created  - RSA-2048 key pair generated");
    System.out.println("  Bob   created  - RSA-2048 key pair generated");

    // ================================================================
    //  DEMO 1 - Symmetric Encryption  (AES-256 / GCM / NoPadding)
    // ================================================================
    CryptoDemo.banner("DEMO 1 - Symmetric Encryption  (AES-256 / GCM / NoPadding)");

    // Step 1a: Alice generates the shared AES key
    SecretKey sharedKey = alice.generateAESKey();
    // Step 1b: Simulate secure key exchange (in production, wrap with RSA - see Demo 2)
    bob.receiveAESKey(sharedKey);
    System.out.println("\n[Key Exchange]");
    System.out.println("  Alice generated AES-256 key : " + CryptoDemo.b64(sharedKey.getEncoded()));
    System.out.println("  Bob received the shared key");

    // Step 2: Alice encrypts a message for Bob
    String aliceMessage = "Hello Bob! This is a secret message from Alice.";
    byte[] encrypted = CryptoDemo.aesEncrypt(aliceMessage, alice.getAESKey());

    System.out.println("\n[Alice -> Bob]");
    System.out.println("  Plaintext  : " + aliceMessage);
    System.out.println("  Ciphertext : " + CryptoDemo.b64(encrypted));

    // Step 3: Bob decrypts the message
    String decrypted = CryptoDemo.aesDecrypt(encrypted, bob.getAESKey());
    System.out.println("\n[Bob decrypts]");
    System.out.println("  Decrypted  : " + decrypted);
    System.out.println("  Match      : " + aliceMessage.equals(decrypted));

    // ================================================================
        //  DEMO 2 - Asymmetric Encryption  (RSA-2048 / ECB / PKCS1Padding)
        // ================================================================
        CryptoDemo.banner("DEMO 2 - Asymmetric Encryption  (RSA-2048 / ECB / PKCS1Padding)");

        // Bob encrypts with Alice's public key -> only Alice's private key can decrypt
        String bobMessage   = "Hi Alice! Got your message. Here's my RSA-encrypted reply.";
        byte[] rsaEncrypted = CryptoDemo.rsaEncrypt(bobMessage, alice.getRSAPublicKey());

        System.out.println("\n[Bob -> Alice]");
        System.out.println("  Plaintext  : " + bobMessage);
        System.out.println("  Encrypted with Alice's public key:");
        System.out.println("  Ciphertext : " + CryptoDemo.b64(rsaEncrypted));

        // Alice decrypts with her private key
        String rsaDecrypted = CryptoDemo.rsaDecrypt(rsaEncrypted, alice.getRSAPrivateKey());
        System.out.println("\n[Alice decrypts]");
        System.out.println("  Decrypted  : " + rsaDecrypted);
        System.out.println("  Match      : " + bobMessage.equals(rsaDecrypted));

        // ================================================================
        //  DEMO 3 - Digital Signatures  (SHA256withRSA)
        // ================================================================
    CryptoDemo.banner("DEMO 3 - Digital Signatures  (SHA256withRSA)");

        // Alice signs a message with her private key
        String signedMessage = "I, Alice, hereby confirm this transaction. - Alice";
        byte[] signature     = CryptoDemo.signMessage(signedMessage, alice.getRSAPrivateKey());

        System.out.println("\n[Alice signs a message]");
        System.out.println("  Message   : " + signedMessage);
        System.out.println("  Signature : " + CryptoDemo.b64(signature));

        // Bob verifies using Alice's public key
        boolean valid = CryptoDemo.verifySignature(signedMessage, signature, alice.getRSAPublicKey());
        System.out.println("\n[Bob verifies the signature]");
        System.out.println("  Valid      : " + valid);

        // Tamper test - demonstrate that any change invalidates the signature
        String  tamperedMessage = signedMessage.replace("Alice", "Eve");
        boolean invalid         = CryptoDemo.verifySignature(tamperedMessage, signature, alice.getRSAPublicKey());
        System.out.println("\n[Tamper test - message altered by Eve]");
        System.out.println("  Tampered   : " + tamperedMessage);
        System.out.println("  Valid      : " + invalid + "  <- correctly rejected");

        System.out.println("\n" + "=".repeat(60));
        System.out.println("  All demonstrations completed successfully.");
        System.out.println("=".repeat(60) + "\n");
    }

