package co.edu.uac.msprestamospagos.patterns;

import java.math.BigDecimal;

public interface EstrategiaRiesgo {
    String evaluar(BigDecimal monto, BigDecimal valorGarantia, int meses);

    static EstrategiaRiesgo porDefecto() {
        return (monto, garantia, meses) -> {
            if (garantia != null && garantia.compareTo(monto) >= 0 && meses <= 12) return "Bajo";
            if (meses <= 24) return "Medio";
            return "Alto";
        };
    }
}
