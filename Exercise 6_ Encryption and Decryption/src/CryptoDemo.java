import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.*;
import java.security.spec.*;
import java.util.Base64;


public class CryptoDemo {

    // ── Section 1: AES-256 / GCM (Symmetric) ─────────────────────────────────

    /**
     * Encrypts plaintext with AES/GCM/NoPadding.
     * Return layout: [ IV (12 bytes) | ciphertext+tag ]
     */
   public static byte[] aesEncrypt(String plaintext, SecretKey key) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");

        // GCM recommends a 96-bit (12-byte) IV
        byte[] iv = new byte[12];
        new SecureRandom().nextBytes(iv);
        GCMParameterSpec spec = new GCMParameterSpec(128, iv);   // 128-bit auth tag

        cipher.init(Cipher.ENCRYPT_MODE, key, spec);
        byte[] ciphertext = cipher.doFinal(plaintext.getBytes("UTF-8"));

        // Prepend the IV so the receiver can reconstruct the spec
        byte[] output = new byte[iv.length + ciphertext.length];
        System.arraycopy(iv, 0, output, 0, iv.length);
        System.arraycopy(ciphertext, 0, output, iv.length, ciphertext.length);
        return output;
    }

    /**
     * Decrypts an AES/GCM blob produced by aesEncrypt.
     */
   public static String aesDecrypt(byte[] blob, SecretKey key) throws Exception {
        byte[] iv = new byte[12];
        byte[] ciphertext = new byte[blob.length - 12];
        System.arraycopy(blob, 0, iv, 0, 12);
        System.arraycopy(blob, 12, ciphertext, 0, ciphertext.length);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));
        return new String(cipher.doFinal(ciphertext), "UTF-8");
    }

    // ── Section 2: RSA-2048 / ECB / PKCS1Padding (Asymmetric) ───────────────

    /**
     * Encrypt with the recipient's public key.
     */
    public static byte[] rsaEncrypt(String plaintext, PublicKey pubKey) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        cipher.init(Cipher.ENCRYPT_MODE, pubKey);
        return cipher.doFinal(plaintext.getBytes("UTF-8"));
    }

    /**
     * Decrypt with our own private key.
     */
   public static String rsaDecrypt(byte[] ciphertext, PrivateKey privKey) throws Exception {
        Cipher cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
        cipher.init(Cipher.DECRYPT_MODE, privKey);
        return new String(cipher.doFinal(ciphertext), "UTF-8");
    }

    // ── Section 3: RSA-2048 Digital Signatures ───────────────────────────────

    /**
     * Sign a message with our own private key using SHA-256 with RSA.
     */
   public static byte[] signMessage(String message, PrivateKey privKey) throws Exception {
        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initSign(privKey);
        sig.update(message.getBytes("UTF-8"));
        return sig.sign();
    }

    /**
     * Verify a signature using the sender's public key.
     */
   public static boolean verifySignature(String message, byte[] signature, PublicKey pubKey)
            throws Exception {
        Signature sig = Signature.getInstance("SHA256withRSA");
        sig.initVerify(pubKey);
        sig.update(message.getBytes("UTF-8"));
        return sig.verify(signature);
    }

    // ── Formatting helpers ────────────────────────────────────────────────────

   public static void banner(String title) {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("  " + title);
        System.out.println("=".repeat(60));
    }

   public static String b64(byte[] bytes) {
        return Base64.getEncoder().encodeToString(bytes);

    }
}