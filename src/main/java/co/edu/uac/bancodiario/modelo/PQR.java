package co.edu.uac.bancodiario.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;

public class PQR implements Serializable {

    private static final long serialVersionUID = 5653200646154845426L;
    public final LocalDateTime fecha = LocalDateTime.now();
    public final int id, usuario;
    public final String tipo, texto;
    public String estado = "Abierto", respuesta = "";

    public PQR(int i, int u, String t, String x) {
        id = i;
        usuario = u;
        tipo = t;
        texto = x;
    }

    public String toString() {
        return "#" + id + " " + tipo + " | " + estado;
    }
}
