package co.edu.uac.msprestamospagos.service;

import co.edu.uac.msprestamospagos.config.ConfiguracionSistemaSingleton;
import co.edu.uac.msprestamospagos.dao.DAOFactory;
import co.edu.uac.msprestamospagos.dao.IPrestamoDAO;
import co.edu.uac.msprestamospagos.modelo.*;
import co.edu.uac.msprestamospagos.patterns.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class PrestamoService {
    private final IPrestamoDAO dao = DAOFactory.get().crearPrestamoDAO();
    private final EstrategiaRiesgo estrategia = EstrategiaRiesgo.porDefecto();

    public Prestamo solicitar(int solicitanteId, BigDecimal monto, int meses, String desc, BigDecimal valGarantia, String soporte) {
        if (monto.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Monto invalido.");
        Prestamo p = new Prestamo(0, solicitanteId, monto, Math.max(1, meses), new Garantia(desc, valGarantia, soporte));
        p.tasa = ConfiguracionSistemaSingleton.get().tasaMensual;
        p.riesgo = estrategia.evaluar(monto, valGarantia, meses);
        Prestamo creado = dao.crear(p);
        NotificacionSubject.get().notificar(solicitanteId, "Solicitud #" + creado.id + " registrada.");
        return creado;
    }

    public void revisar(int id, String riesgo, boolean aprobar, String motivo) {
        String est = aprobar ? "Aprobada" : "Rechazada";
        dao.actualizarEstado(id, est, riesgo, motivo);
    }

    public void invertir(int prestamoId, int prestamistaId, BigDecimal monto) {
        if (monto.compareTo(BigDecimal.ZERO) <= 0) throw new IllegalArgumentException("Monto de inversion invalido.");
        dao.registrarFondeo(prestamoId, prestamistaId, monto);
    }

    public void generarAcuerdo(int prestamoId, String ip) {
        Prestamo p = dao.buscarPorId(prestamoId).orElseThrow(() -> new IllegalArgumentException("Prestamo no encontrado."));
        BigDecimal factor = BigDecimal.ONE.add(p.tasa.multiply(BigDecimal.valueOf(p.meses)).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP));
        BigDecimal total = p.monto.multiply(factor).setScale(2, RoundingMode.HALF_UP);
        BigDecimal valorCuota = total.divide(BigDecimal.valueOf(p.meses), 2, RoundingMode.DOWN);
        StringBuilder sb = new StringBuilder("ACUERDO FINANCIERO BANCO DIARIO\nPrestamo #").append(p.id)
            .append("\nCapital: $").append(p.monto).append("\nTotal a pagar: $").append(total).append("\n");
        p.cuotas.clear();
        for (int i = 1; i <= p.meses; i++) {
            BigDecimal m = (i == p.meses) ? total.subtract(valorCuota.multiply(BigDecimal.valueOf(i - 1))) : valorCuota;
            LocalDate f = LocalDate.now().plusMonths(i);
            p.cuotas.add(new Cuota(i, f, m));
            sb.append("Cuota ").append(i).append(": $").append(m).append(" - Vence: ").append(f).append("\n");
        }
        p.acuerdo = new AcuerdoBuilder().texto(sb.toString()).generado(LocalDateTime.now()).ip(ip).build();
        dao.guardarAcuerdoYCuotas(p);
    }

    public void aceptarAcuerdo(int prestamoId, boolean firmar, String ip) {
        if (!firmar) throw new IllegalArgumentException("Debe aceptar los terminos del acuerdo.");
        dao.marcarAcuerdoAceptado(prestamoId, ip);
    }

    public void pagarCuota(int prestamoId, int cuotaNum, int solicitanteId, BigDecimal monto) {
        Prestamo p = dao.buscarPorId(prestamoId).orElseThrow(() -> new IllegalArgumentException("Prestamo no encontrado."));
        Cuota c = p.cuotas.stream().filter(x -> x.numero == cuotaNum).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Cuota no encontrada."));
        BigDecimal nuevoAbono = c.abonado.add(monto);
        c.abonado = nuevoAbono;
        dao.registrarPago(new Pago(0, prestamoId, cuotaNum, solicitanteId, monto, LocalDateTime.now()), nuevoAbono);
        boolean todasPagadas = p.cuotas.stream().allMatch(x -> x.estado().equals("Pagada"));
        if (todasPagadas) dao.actualizarEstado(prestamoId, "Pagado", p.riesgo, p.motivo);
    }

    public List<Prestamo> listarTodos() { return dao.listarTodos(); }
    public Prestamo buscar(int id) { return dao.buscarPorId(id).orElseThrow(() -> new IllegalArgumentException("Prestamo no encontrado.")); }
}
