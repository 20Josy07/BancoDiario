package co.edu.uac.bancodiario.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public class Prestamo implements Serializable {

    public final int id, solicitante, meses;
    public final BigDecimal monto;
    public BigDecimal fondeado = BigDecimal.ZERO, tasa;
    public String estado = "Pendiente", riesgo = "Sin evaluar", motivo = "";
    public final Garantia garantia;
    public AcuerdoFinanciero acuerdo;
    public final List<Financiamiento> inversiones = new ArrayList<>();
    public final List<Cuota> cuotas = new ArrayList<>();

    public Prestamo(int i, int u, BigDecimal m, int p, Garantia g) {
        id = i;
        solicitante = u;
        monto = m;
        meses = p;
        garantia = g;
    }

    public String toString() {
        return "#" + id + " | $" + monto + " | " + estado;
    }
}
