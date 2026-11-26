package co.edu.uac.msprestamospagos.modelo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class Prestamo {
    public int id;
    public int solicitante;
    public BigDecimal monto;
    public int meses;
    public Garantia garantia;
    public BigDecimal fondeado = BigDecimal.ZERO;
    public BigDecimal tasa = new BigDecimal("2.50");
    public String estado = "Pendiente";
    public String riesgo = "Sin evaluar";
    public String motivo = "";
    public final List<Financiamiento> inversiones = new ArrayList<>();
    public final List<Cuota> cuotas = new ArrayList<>();
    public AcuerdoFinanciero acuerdo;

    public Prestamo(int id, int solicitante, BigDecimal monto, int meses, Garantia garantia) {
        this.id = id;
        this.solicitante = solicitante;
        this.monto = monto;
        this.meses = meses;
        this.garantia = garantia;
    }
}
