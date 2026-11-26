package co.edu.uac.bancodiario.seguridad;

import java.security.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.util.Base64;

public final class Clave {

    public static String hash(String clave) {
        try {
            byte[] sal = new byte[16];
            new SecureRandom().nextBytes(sal);
            return Base64.getEncoder().encodeToString(sal) + ":" + derivar(clave, sal);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String derivar(String c, byte[] s) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(c.toCharArray(), s, 210000, 256);
        try {
            return Base64.getEncoder().encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded());
        } finally {
            spec.clearPassword();
        }
    }

    public static boolean validar(String c, String h) {
        try {
            String[] p = h.split(":");
            return MessageDigest.isEqual(derivar(c, Base64.getDecoder().decode(p[0])).getBytes(java.nio.charset.StandardCharsets.UTF_8), p[1].getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception e) {
            return false;
        }
    }
}
