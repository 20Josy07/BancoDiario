package co.edu.uac.bancodiario.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;

public class Comentario implements Serializable {

    public final int prestamo, autor, destinatario, estrellas;
    public final String texto;

    public Comentario(int p, int a, int d, int e, String t) {
        prestamo = p;
        autor = a;
        destinatario = d;
        estrellas = e;
        texto = t;
    }
}
