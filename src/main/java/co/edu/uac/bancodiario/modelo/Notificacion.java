package co.edu.uac.bancodiario.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;

public class Notificacion implements Serializable {

    public final int usuario;
    public final String mensaje;
    public boolean leida;
    public final LocalDateTime fecha = LocalDateTime.now();

    public Notificacion(int u, String m) {
        usuario = u;
        mensaje = m;
    }

    public String toString() {
        return (leida ? "[Leída] " : "[Nueva] ") + mensaje;
    }
}
