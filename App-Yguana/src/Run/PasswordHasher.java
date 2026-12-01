package Run;

import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.MessageDigest;

/**
 * Utilidad criptográfica robusta para el almacenamiento y verificación segura
 * de contraseñas.
 * Utiliza PBKDF2 con HmacSHA256 y Salt aleatorio según recomendaciones de NIST.
 * 
 * Formato de hash: PBKDF2$iteraciones$saltBase64$hashBase64
 */
public class PasswordHasher {

    private static final String ALGORITMO = "PBKDF2WithHmacSHA256";
    private static final int ITERACIONES = 65536;
    private static final int LONGITUD_CLAVE = 256; // bits
    private static final int LONGITUD_SALT = 16;  // bytes

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Genera un hash criptográfico seguro a partir de una contraseña en texto plano.
     */
    public static String hash(String contrasena) {
        if (contrasena == null) {
            throw new IllegalArgumentException("La contraseña no puede ser nula");
        }
        byte[] salt = new byte[LONGITUD_SALT];
        RANDOM.nextBytes(salt);

        byte[] hash = derivarClave(contrasena.toCharArray(), salt, ITERACIONES, LONGITUD_CLAVE);

        String saltB64 = Base64.getEncoder().encodeToString(salt);
        String hashB64 = Base64.getEncoder().encodeToString(hash);

        return "PBKDF2$" + ITERACIONES + "$" + saltB64 + "$" + hashB64;
    }

    /**
     * Verifica si una contraseña coincide con el hash almacenado.
     * Soporta contraseñas históricas en texto plano para facilitar la migración.
     */
    public static boolean verificar(String contrasena, String hashAlmacenado) {
        if (contrasena == null || hashAlmacenado == null) {
            return false;
        }

        // Si el valor almacenado NO tiene el formato PBKDF2, es un texto plano legado
        if (!hashAlmacenado.startsWith("PBKDF2$")) {
            return contrasena.equals(hashAlmacenado);
        }

        String[] partes = hashAlmacenado.split("\\$");
        if (partes.length != 4) {
            return false;
        }

        try {
            int iteraciones = Integer.parseInt(partes[1]);
            byte[] salt = Base64.getDecoder().decode(partes[2]);
            byte[] hashEsperado = Base64.getDecoder().decode(partes[3]);

            byte[] hashCalculado = derivarClave(contrasena.toCharArray(), salt, iteraciones, hashEsperado.length * 8);

            // Comparación en tiempo constante para mitigar ataques de temporización
            return MessageDigest.isEqual(hashEsperado, hashCalculado);
        } catch (Exception e) {
            System.err.println("Error al verificar hash de contraseña: " + e.getMessage());
            return false;
        }
    }

    /**
     * Determina si una contraseña almacenada está en formato texto plano legado
     * y necesita ser actualizada/hasheada.
     */
    public static boolean necesitaMigracion(String hashAlmacenado) {
        return hashAlmacenado != null && !hashAlmacenado.startsWith("PBKDF2$");
    }

    private static byte[] derivarClave(char[] contrasena, byte[] salt, int iteraciones, int longitudBits) {
        PBEKeySpec spec = new PBEKeySpec(contrasena, salt, iteraciones, longitudBits);
        try {
            SecretKeyFactory skf = SecretKeyFactory.getInstance(ALGORITMO);
            return skf.generateSecret(spec).getEncoded();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException e) {
            throw new RuntimeException("Error en derivación de clave PBKDF2: " + e.getMessage(), e);
        } finally {
            spec.clearPassword();
        }
    }
}
