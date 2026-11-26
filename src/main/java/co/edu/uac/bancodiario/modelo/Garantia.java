package co.edu.uac.bancodiario.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;

public class Garantia implements Serializable {

    public String descripcion, soporte;
    public BigDecimal valor;

    public Garantia(String d, BigDecimal v, String s) {
        descripcion = d;
        valor = v;
        soporte = s;
    }
}
