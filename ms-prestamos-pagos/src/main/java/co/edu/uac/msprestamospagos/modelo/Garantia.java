package co.edu.uac.msprestamospagos.modelo;

import java.math.BigDecimal;

public class Garantia {
    public String descripcion;
    public BigDecimal valor;
    public String soporte;

    public Garantia(String descripcion, BigDecimal valor, String soporte) {
        this.descripcion = descripcion;
        this.valor = valor;
        this.soporte = soporte == null ? "" : soporte;
    }
}
