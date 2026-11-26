package co.edu.uac.msprestamospagos.dao;

import co.edu.uac.msprestamospagos.modelo.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface IPrestamoDAO {
    Prestamo crear(Prestamo p);
    List<Prestamo> listarTodos();
    Optional<Prestamo> buscarPorId(int id);
    void actualizarEstado(int id, String estado, String riesgo, String motivo);
    void registrarFondeo(int prestamoId, int prestamistaId, BigDecimal monto);
    void guardarAcuerdoYCuotas(Prestamo p);
    void marcarAcuerdoAceptado(int prestamoId, String ip);
    void registrarPago(Pago pago, BigDecimal nuevoAbonado);
}
