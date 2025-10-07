import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.security.MessageDigest;
import java.util.Arrays;

public class CryptoUtils {
    // This utility class handles the AES key preparation for both the client and server.

    /**
     * Prepares the AES Cipher object using a shared secret key.
     * The key is hashed using SHA-1 and truncated to 16 bytes for AES-128.
     * @param secretKey The secret string used to derive the encryption key.
     * @param mode Cipher.ENCRYPT_MODE or Cipher.DECRYPT_MODE.
     * @return The initialized Cipher object.
     * @throws Exception if key or cipher preparation fails.
     */
    public static Cipher prepareCipher(String secretKey, int mode) throws Exception {
        byte[] key = secretKey.getBytes("UTF-8");
        MessageDigest sha = MessageDigest.getInstance("SHA-1");
        key = sha.digest(key);
        key = Arrays.copyOf(key, 16); // Use only the first 16 bytes (128 bit)

        SecretKeySpec secretKeySpec = new SecretKeySpec(key, "AES");

        // Cipher initialization: AES, Electronic Codebook mode (ECB), PKCS5Padding
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
        cipher.init(mode, secretKeySpec);
        return cipher;
    }
}