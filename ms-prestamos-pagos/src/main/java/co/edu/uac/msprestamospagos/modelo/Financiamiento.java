package co.edu.uac.msprestamospagos.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Financiamiento {
    public int id;
    public int prestamo;
    public int prestamista;
    public BigDecimal monto;
    public LocalDateTime fecha;

    public Financiamiento(int id, int prestamo, int prestamista, BigDecimal monto, LocalDateTime fecha) {
        this.id = id;
        this.prestamo = prestamo;
        this.prestamista = prestamista;
        this.monto = monto;
        this.fecha = fecha;
    }
}
