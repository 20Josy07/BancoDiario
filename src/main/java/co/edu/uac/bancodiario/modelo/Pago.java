package co.edu.uac.bancodiario.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;

public class Pago implements Serializable {

    public final int prestamo, cuota, usuario;
    public final BigDecimal monto;
    public final LocalDateTime fecha = LocalDateTime.now();

    public Pago(int p, int c, int u, BigDecimal m) {
        prestamo = p;
        cuota = c;
        usuario = u;
        monto = m;
    }
}
