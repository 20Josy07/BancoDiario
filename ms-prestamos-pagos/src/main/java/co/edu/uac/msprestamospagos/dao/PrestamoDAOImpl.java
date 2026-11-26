package co.edu.uac.msprestamospagos.dao;

import co.edu.uac.msprestamospagos.db.MySQLConnectionSingleton;
import co.edu.uac.msprestamospagos.modelo.*;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

public class PrestamoDAOImpl implements IPrestamoDAO {

    private static String aEnumSql(String estadoUi) {
        if (estadoUi == null) return "PENDIENTE";
        return switch (estadoUi) {
            case "Aprobada", "Aprobado" -> "APROBADO";
            case "Rechazada", "Rechazado" -> "RECHAZADO";
            case "Pendiente de Fondeo" -> "PENDIENTE_FONDEO";
            case "Financiada" -> "FINANCIADA";
            case "Activo", "Activa" -> "ACTIVO";
            case "En Mora" -> "EN_MORA";
            case "Pagado", "Pagada" -> "PAGADO";
            default -> "PENDIENTE";
        };
    }

    private static String aEstadoUi(String enumSql) {
        if (enumSql == null) return "Pendiente";
        return switch (enumSql) {
            case "APROBADO" -> "Aprobada";
            case "RECHAZADO" -> "Rechazada";
            case "PENDIENTE_FONDEO" -> "Pendiente de Fondeo";
            case "FINANCIADA" -> "Financiada";
            case "ACTIVO" -> "Activo";
            case "EN_MORA" -> "En Mora";
            case "PAGADO" -> "Pagado";
            default -> "Pendiente";
        };
    }

    @Override
    public Prestamo crear(Prestamo p) {
        try (Connection c = MySQLConnectionSingleton.get().conectar()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO bd_prestamos (solicitante, monto, meses, estado, riesgo, motivo, fondeado, tasa) VALUES (?,?,?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, p.solicitante);
                ps.setBigDecimal(2, p.monto);
                ps.setInt(3, p.meses);
                ps.setString(4, aEnumSql(p.estado));
                ps.setString(5, p.riesgo);
                ps.setString(6, p.motivo);
                ps.setBigDecimal(7, p.fondeado);
                ps.setBigDecimal(8, p.tasa);
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) p.id = rs.getInt(1);
                }
            }
            try (PreparedStatement psg = c.prepareStatement(
                "INSERT INTO bd_garantias (prestamo, descripcion, valor, soporte) VALUES (?,?,?,?)")) {
                psg.setInt(1, p.id);
                psg.setString(2, p.garantia.descripcion);
                psg.setBigDecimal(3, p.garantia.valor);
                psg.setString(4, p.garantia.soporte);
                psg.executeUpdate();
            }
            c.commit();
            return p;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Error MySQL al guardar prestamo: " + e.getMessage(), e);
        }
    }

    @Override
    public List<Prestamo> listarTodos() {
        List<Prestamo> lista = new ArrayList<>();
        String sql = "SELECT p.*, g.descripcion AS g_desc, g.valor AS g_val, g.soporte AS g_sop "
                   + "FROM bd_prestamos p LEFT JOIN bd_garantias g ON g.prestamo = p.id ORDER BY p.id DESC";
        try (Connection c = MySQLConnectionSingleton.get().conectar();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Prestamo p = mapear(rs);
                cargarRelaciones(c, p);
                lista.add(p);
            }
            return lista;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RuntimeException("Error MySQL al listar prestamos: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Prestamo> buscarPorId(int id) {
        return listarTodos().stream().filter(p -> p.id == id).findFirst();
    }

    @Override
    public void actualizarEstado(int id, String estado, String riesgo, String motivo) {
        try (Connection c = MySQLConnectionSingleton.get().conectar();
             PreparedStatement ps = c.prepareStatement("UPDATE bd_prestamos SET estado=?, riesgo=?, motivo=? WHERE id=?")) {
            ps.setString(1, aEnumSql(estado));
            ps.setString(2, riesgo);
            ps.setString(3, motivo == null ? "" : motivo);
            ps.setInt(4, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Error MySQL al actualizar estado: " + e.getMessage(), e);
        }
    }

    @Override
    public void registrarFondeo(int prestamoId, int prestamistaId, BigDecimal monto) {
        try (Connection c = MySQLConnectionSingleton.get().conectar()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO bd_financiamientos (prestamo, prestamista, monto) VALUES (?,?,?)")) {
                ps.setInt(1, prestamoId);
                ps.setInt(2, prestamistaId);
                ps.setBigDecimal(3, monto);
                ps.executeUpdate();
            }
            try (PreparedStatement ps2 = c.prepareStatement(
                "UPDATE bd_prestamos SET fondeado = fondeado + ?, "
              + "estado = CASE WHEN fondeado + ? >= monto THEN 'FINANCIADA' ELSE 'PENDIENTE_FONDEO' END WHERE id=?")) {
                ps2.setBigDecimal(1, monto);
                ps2.setBigDecimal(2, monto);
                ps2.setInt(3, prestamoId);
                ps2.executeUpdate();
            }
            c.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Error MySQL al registrar fondeo: " + e.getMessage(), e);
        }
    }

    @Override
    public void guardarAcuerdoYCuotas(Prestamo p) {
        try (Connection c = MySQLConnectionSingleton.get().conectar()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement("REPLACE INTO bd_acuerdos (prestamo, texto, generado, ip_origen) VALUES (?,?,NOW(),?)")) {
                ps.setInt(1, p.id);
                ps.setString(2, p.acuerdo.texto);
                ps.setString(3, p.acuerdo.ip);
                ps.executeUpdate();
            }
            try (PreparedStatement del = c.prepareStatement("DELETE FROM bd_cuotas WHERE prestamo=?")) {
                del.setInt(1, p.id);
                del.executeUpdate();
            }
            try (PreparedStatement ins = c.prepareStatement("INSERT INTO bd_cuotas (prestamo, numero, fecha, monto, abonado) VALUES (?,?,?,?,0)")) {
                for (Cuota cu : p.cuotas) {
                    ins.setInt(1, p.id);
                    ins.setInt(2, cu.numero);
                    ins.setDate(3, java.sql.Date.valueOf(cu.fecha));
                    ins.setBigDecimal(4, cu.monto);
                    ins.addBatch();
                }
                ins.executeBatch();
            }
            c.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Error MySQL al guardar acuerdo/cuotas: " + e.getMessage(), e);
        }
    }

    @Override
    public void marcarAcuerdoAceptado(int prestamoId, String ip) {
        try (Connection c = MySQLConnectionSingleton.get().conectar()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement("UPDATE bd_acuerdos SET aceptado=NOW(), ip_origen=? WHERE prestamo=?")) {
                ps.setString(1, ip);
                ps.setInt(2, prestamoId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps2 = c.prepareStatement("UPDATE bd_prestamos SET estado='ACTIVO' WHERE id=?")) {
                ps2.setInt(1, prestamoId);
                ps2.executeUpdate();
            }
            c.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Error MySQL al aceptar acuerdo: " + e.getMessage(), e);
        }
    }

    @Override
    public void registrarPago(Pago pago, BigDecimal nuevoAbonado) {
        try (Connection c = MySQLConnectionSingleton.get().conectar()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO bd_pagos (prestamo, cuota, solicitante, monto) VALUES (?,?,?,?)")) {
                ps.setInt(1, pago.prestamo);
                ps.setInt(2, pago.cuota);
                ps.setInt(3, pago.solicitante);
                ps.setBigDecimal(4, pago.monto);
                ps.executeUpdate();
            }
            try (PreparedStatement ps2 = c.prepareStatement("UPDATE bd_cuotas SET abonado=? WHERE prestamo=? AND numero=?")) {
                ps2.setBigDecimal(1, nuevoAbonado);
                ps2.setInt(2, pago.prestamo);
                ps2.setInt(3, pago.cuota);
                ps2.executeUpdate();
            }
            c.commit();
        } catch (SQLException e) {
            throw new RuntimeException("Error MySQL al registrar pago: " + e.getMessage(), e);
        }
    }

    private Prestamo mapear(ResultSet rs) throws SQLException {
        BigDecimal gVal = rs.getBigDecimal("g_val");
        Garantia g = new Garantia(
            rs.getString("g_desc") != null ? rs.getString("g_desc") : "",
            gVal != null ? gVal : BigDecimal.ZERO,
            rs.getString("g_sop") != null ? rs.getString("g_sop") : ""
        );
        Prestamo p = new Prestamo(rs.getInt("id"), rs.getInt("solicitante"), rs.getBigDecimal("monto"), rs.getInt("meses"), g);
        p.fondeado = rs.getBigDecimal("fondeado");
        p.tasa = rs.getBigDecimal("tasa");
        p.estado = aEstadoUi(rs.getString("estado"));
        p.riesgo = rs.getString("riesgo");
        p.motivo = rs.getString("motivo") == null ? "" : rs.getString("motivo");
        return p;
    }

    private void cargarRelaciones(Connection c, Prestamo p) {
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM bd_cuotas WHERE prestamo=? ORDER BY numero")) {
            ps.setInt(1, p.id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Cuota cu = new Cuota(rs.getInt("numero"), rs.getDate("fecha").toLocalDate(), rs.getBigDecimal("monto"));
                    cu.abonado = rs.getBigDecimal("abonado");
                    p.cuotas.add(cu);
                }
            }
        } catch (SQLException ignored) {}
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM bd_financiamientos WHERE prestamo=?")) {
            ps.setInt(1, p.id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    p.inversiones.add(new Financiamiento(rs.getInt("id"), p.id, rs.getInt("prestamista"), rs.getBigDecimal("monto"), LocalDateTime.now()));
                }
            }
        } catch (SQLException ignored) {}
        try (PreparedStatement ps = c.prepareStatement("SELECT * FROM bd_acuerdos WHERE prestamo=?")) {
            ps.setInt(1, p.id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Timestamp gen = rs.getTimestamp("generado");
                    Timestamp acep = rs.getTimestamp("aceptado");
                    p.acuerdo = new AcuerdoFinanciero(rs.getString("texto"),
                        gen != null ? gen.toLocalDateTime() : LocalDateTime.now(),
                        acep != null ? acep.toLocalDateTime() : null,
                        rs.getString("ip_origen"));
                }
            }
        } catch (SQLException ignored) {}
    }
}
