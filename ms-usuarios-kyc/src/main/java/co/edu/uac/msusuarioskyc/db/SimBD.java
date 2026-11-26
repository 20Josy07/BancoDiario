package co.edu.uac.msusuarioskyc.db;

import co.edu.uac.msusuarioskyc.modelo.Usuario;
import co.edu.uac.msusuarioskyc.modelo.TokenReset;
import org.mindrot.jbcrypt.BCrypt;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

public class SimBD {
    private static final SimBD INSTANCE = new SimBD();
    public final Map<Integer, Usuario> usuarios = new LinkedHashMap<>();
    public final Map<String, TokenReset> tokens = new HashMap<>();

    private SimBD() { cargarDemo(); }

    public static SimBD getInstance() { return INSTANCE; }

    public int nextId() {
        return usuarios.isEmpty() ? 1 : usuarios.keySet().stream().max(Integer::compareTo).get() + 1;
    }

    private void cargarDemo() {
        String h = BCrypt.hashpw("Demo1234", BCrypt.gensalt(12));
        Usuario a = new Usuario(1, "Administrador Demo", "admin@banco.test", h, Usuario.Rol.ADMINISTRADOR);
        a.kyc = "Aprobado"; usuarios.put(a.id, a);
        Usuario s = new Usuario(2, "Solicitante Demo", "solicitante@banco.test", h, Usuario.Rol.SOLICITANTE);
        s.kyc = "Aprobado"; s.documento = "DEMO-001"; usuarios.put(s.id, s);
        Usuario p = new Usuario(3, "Inversor Demo", "prestamista@banco.test", h, Usuario.Rol.PRESTAMISTA);
        p.kyc = "Aprobado"; p.saldoDisponible = new BigDecimal("5000000"); usuarios.put(p.id, p);
    }
}
