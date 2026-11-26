package co.edu.uac.msprestamospagos.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Pago {
    public int id;
    public int prestamo;
    public int cuota;
    public int solicitante;
    public BigDecimal monto;
    public LocalDateTime fecha;

    public Pago(int id, int prestamo, int cuota, int solicitante, BigDecimal monto, LocalDateTime fecha) {
        this.id = id;
        this.prestamo = prestamo;
        this.cuota = cuota;
        this.solicitante = solicitante;
        this.monto = monto;
        this.fecha = fecha;
    }
}
