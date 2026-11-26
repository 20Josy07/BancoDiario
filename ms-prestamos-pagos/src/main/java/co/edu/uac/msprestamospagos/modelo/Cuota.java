package co.edu.uac.msprestamospagos.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Cuota {
    public int numero;
    public LocalDate fecha;
    public BigDecimal monto;
    public BigDecimal abonado = BigDecimal.ZERO;

    public Cuota(int numero, LocalDate fecha, BigDecimal monto) {
        this.numero = numero;
        this.fecha = fecha;
        this.monto = monto;
    }

    public String estado() {
        if (abonado.compareTo(monto) >= 0) return "Pagada";
        return fecha.isBefore(LocalDate.now()) ? "Atrasada" : "Pendiente";
    }
}
