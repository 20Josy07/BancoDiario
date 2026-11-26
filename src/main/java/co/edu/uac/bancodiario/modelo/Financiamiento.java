package co.edu.uac.bancodiario.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;

public class Financiamiento implements Serializable {

    public final int prestamista;
    public final BigDecimal monto;
    public final LocalDateTime fecha = LocalDateTime.now();

    public Financiamiento(int u, BigDecimal m) {
        prestamista = u;
        monto = m;
    }
}
