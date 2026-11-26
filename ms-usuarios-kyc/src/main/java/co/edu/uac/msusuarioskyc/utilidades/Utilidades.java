package co.edu.uac.msusuarioskyc.utilidades;

import org.mindrot.jbcrypt.BCrypt;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

public final class Utilidades {
    private Utilidades() {}

    public static String hashContraseña(String clave) {
        return BCrypt.hashpw(clave, BCrypt.gensalt(12));
    }

    public static boolean validarClave(String clave, String hash) {
        if (hash == null || !hash.contains("$2a$")) return false;
        try { return BCrypt.checkpw(clave, hash); }
        catch (Exception e) { return false; }
    }

    public static String hashSimple(String valor) {
        try {
            byte[] b = MessageDigest.getInstance("SHA-256").digest(valor.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(b);
        } catch (Exception e) { return valor; }
    }
}
