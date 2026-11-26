package co.edu.uac.bancodiario.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;

public class ValidacionKYC implements Serializable {

    public final int usuario, administrador;
    public final String estado;
    public final LocalDateTime fecha = LocalDateTime.now();

    public ValidacionKYC(int u, int a, String e) {
        usuario = u;
        administrador = a;
        estado = e;
    }
}
