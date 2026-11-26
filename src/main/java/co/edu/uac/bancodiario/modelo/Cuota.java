package co.edu.uac.bancodiario.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;

public class Cuota implements Serializable {

    public final int numero;
    public final LocalDate fecha;
    public final BigDecimal monto;
    public BigDecimal abonado = BigDecimal.ZERO;

    public Cuota(int n, LocalDate f, BigDecimal m) {
        numero = n;
        fecha = f;
        monto = m;
    }

    public String estado() {
        return abonado.compareTo(monto) >= 0 ? "Pagada" : fecha.isBefore(LocalDate.now()) ? "Atrasada" : "Pendiente";
    }

    public String toString() {
        return numero + " | " + fecha + " | $" + monto + " | abono $" + abonado + " | " + estado();
    }
}
