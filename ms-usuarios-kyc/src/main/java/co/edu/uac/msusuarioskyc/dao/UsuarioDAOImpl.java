package co.edu.uac.msusuarioskyc.dao;

import co.edu.uac.msusuarioskyc.modelo.Usuario;
import co.edu.uac.msusuarioskyc.modelo.TokenReset;
import co.edu.uac.msusuarioskyc.db.MySQLConnectionSingleton;
import co.edu.uac.msusuarioskyc.db.SimBD;

import java.sql.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

public class UsuarioDAOImpl implements IUsuarioDAO {
    private final MySQLConnectionSingleton db = MySQLConnectionSingleton.get();

    @Override public Usuario crear(Usuario u) throws Exception {
        if (db.esDemo()) return simCrear(u);
        try (Connection c = db.getConnection()) {
            String sql = "INSERT INTO bd_usuario (nombre, correo, hash_clave, rol, saldo_disponible) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, u.nombre); ps.setString(2, u.correo);
                ps.setString(3, u.hashClave); ps.setString(4, u.rol.name());
                ps.setBigDecimal(5, u.saldoDisponible);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) u.id = rs.getInt(1);
                }
            }
        }
        return u;
    }

    @Override public Optional<Usuario> buscarPorCorreo(String correo) throws Exception {
        if (db.esDemo()) return simBuscarPorCorreo(correo);
        try (Connection c = db.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM bd_usuario WHERE correo = ?")) {
                ps.setString(1, correo.toLowerCase());
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return Optional.of(mapper(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override public Optional<Usuario> buscarPorId(int id) throws Exception {
        if (db.esDemo()) return simBuscarPorId(id);
        try (Connection c = db.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement("SELECT * FROM bd_usuario WHERE id = ?")) {
                ps.setInt(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return Optional.of(mapper(rs));
                }
            }
        }
        return Optional.empty();
    }

    @Override public List<Usuario> listarTodos() throws Exception {
        if (db.esDemo()) return new ArrayList<>(simBD().usuarios.values());
        List<Usuario> lista = new ArrayList<>();
        try (Connection c = db.getConnection()) {
            try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM bd_usuario")) {
                while (rs.next()) lista.add(mapper(rs));
            }
        }
        return lista;
    }

    @Override public void actualizar(Usuario u) throws Exception {
        if (db.esDemo()) { simBD().usuarios.put(u.id, u); return; }
        try (Connection c = db.getConnection()) {
            String sql = "UPDATE bd_usuario SET nombre=?, telefono=?, documento=?, kyc=?, hash_clave=? WHERE id=?";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setString(1, u.nombre); ps.setString(2, u.telefono);
                ps.setString(3, u.documento); ps.setString(4, u.kyc);
                ps.setString(5, u.hashClave); ps.setInt(6, u.id);
                ps.executeUpdate();
            }
        }
    }

    @Override public void guardarToken(TokenReset tr) { simBD().tokens.put(tr.token, tr); }

    @Override public Optional<TokenReset> buscarToken(String token) {
        TokenReset tr = simBD().tokens.get(token);
        if (tr != null && tr.expira.isAfter(LocalDateTime.now())) return Optional.of(tr);
        return Optional.empty();
    }

    @Override public void eliminarToken(String token) { simBD().tokens.remove(token); }

    private static SimBD simBD() { return SimBD.getInstance(); }

    private Usuario simCrear(Usuario u) {
        u.id = simBD().nextId();
        simBD().usuarios.put(u.id, u);
        return u;
    }

    private Optional<Usuario> simBuscarPorCorreo(String correo) {
        return simBD().usuarios.values().stream()
                .filter(x -> x.correo.equalsIgnoreCase(correo)).findFirst();
    }

    private Optional<Usuario> simBuscarPorId(int id) {
        return Optional.ofNullable(simBD().usuarios.get(id));
    }

    private Usuario mapper(ResultSet rs) throws SQLException {
        Usuario u = new Usuario();
        u.id = rs.getInt("id");
        u.nombre = rs.getString("nombre");
        u.correo = rs.getString("correo");
        u.hashClave = rs.getString("hash_clave");
        u.rol = Usuario.Rol.valueOf(rs.getString("rol"));
        u.saldoDisponible = rs.getBigDecimal("saldo_disponible");
        u.kyc = rs.getString("kyc");
        u.documento = rs.getString("documento");
        u.telefono = rs.getString("telefono");
        return u;
    }
}
