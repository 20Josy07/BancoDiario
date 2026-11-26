package co.edu.uac.msusuarioskyc.controlador;

import co.edu.uac.msusuarioskyc.dao.DAOFactory;
import co.edu.uac.msusuarioskyc.dao.IUsuarioDAO;
import co.edu.uac.msusuarioskyc.db.SimBD;
import co.edu.uac.msusuarioskyc.modelo.TokenReset;
import co.edu.uac.msusuarioskyc.modelo.Usuario;
import co.edu.uac.msusuarioskyc.utilidades.Utilidades;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class GestorSeson {
    private final IUsuarioDAO usuarioDAO = DAOFactory.get().crearUsuarioDAO();
    private final Map<String, Integer> sesiones = new ConcurrentHashMap<>();

    public String login(String correo, String clave, Map<String, Object> outUsuario) throws Exception {
        Usuario u = usuarioDAO.buscarPorCorreo(correo.trim())
            .orElseThrow(() -> new IllegalArgumentException("Credenciales invalidas."));
        if (!Utilidades.validarClave(clave, u.hashClave)) {
            throw new IllegalArgumentException("Credenciales invalidas.");
        }
        String token = UUID.randomUUID().toString();
        sesiones.put(token, u.id);
        outUsuario.put("usuario", u);
        return token;
    }

    public Optional<Usuario> validarSesion(String token) throws Exception {
        if (token == null || token.isBlank()) return Optional.empty();
        Integer id = sesiones.get(token);
        if (id == null) return Optional.empty();
        return usuarioDAO.buscarPorId(id);
    }

    public void cerrarSesion(String token) {
        if (token != null) sesiones.remove(token);
    }

    public Usuario registrar(String nombre, String correo, String clave, String rolStr, String documento) throws Exception {
        if (nombre.isBlank() || correo.isBlank() || clave.length() < 4) {
            throw new IllegalArgumentException("Complete nombre, correo y clave (minimo 4 caracteres).");
        }
        if (usuarioDAO.buscarPorCorreo(correo.trim()).isPresent()) {
            throw new IllegalArgumentException("Ya existe una cuenta con ese correo.");
        }
        Usuario.Rol rol = switch (rolStr.toUpperCase(Locale.ROOT)) {
            case "ADMINISTRADOR" -> Usuario.Rol.ADMINISTRADOR;
            case "PRESTAMISTA" -> Usuario.Rol.PRESTAMISTA;
            default -> Usuario.Rol.SOLICITANTE;
        };
        Usuario u = new Usuario(SimBD.getInstance().nextId(), nombre.trim(), correo.trim(), Utilidades.hashContraseña(clave), rol);
        u.documento = documento == null ? "" : documento.trim();
        u.telefono = "";
        u.kyc = "Pendiente";
        u.saldoDisponible = rol == Usuario.Rol.PRESTAMISTA ? new BigDecimal("5000000.00") : BigDecimal.ZERO;
        SimBD.getInstance().usuarios.put(u.id, u);
        return u;
    }

    public String generarTokenRecuperacion(String correo) throws Exception {
        Usuario u = usuarioDAO.buscarPorCorreo(correo.trim())
            .orElseThrow(() -> new IllegalArgumentException("No existe un usuario con ese correo."));
        String tk = UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        SimBD.getInstance().tokens.put(tk, new TokenReset(tk, u.correo, LocalDateTime.now().plusMinutes(10)));
        return tk;
    }

    public void restablecerClave(String tk, String nuevaClave) throws Exception {
        TokenReset tr = SimBD.getInstance().tokens.get(tk.trim());
        if (tr == null || tr.expira.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Token invalido o expirado.");
        }
        Usuario u = usuarioDAO.buscarPorCorreo(tr.correo)
            .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        u.hashClave = Utilidades.hashContraseña(nuevaClave);
        SimBD.getInstance().tokens.remove(tk.trim());
    }

    public Usuario actualizarPerfil(Usuario u, String nombre, String telefono, String documento, String clave) {
        if (!nombre.isBlank()) u.nombre = nombre.trim();
        if (telefono != null) u.telefono = telefono.trim();
        if (documento != null) u.documento = documento.trim();
        if (clave != null && !clave.isBlank()) u.hashClave = Utilidades.hashContraseña(clave);
        return u;
    }

    public void actualizarKyc(int usuarioId, String estado) throws Exception {
        Usuario u = usuarioDAO.buscarPorId(usuarioId)
            .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
        u.kyc = estado;
    }

    public List<Usuario> listarUsuarios() throws Exception {
        return usuarioDAO.listarTodos();
    }
}
