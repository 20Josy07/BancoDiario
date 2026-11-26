package co.edu.uac.msprestamospagos.config;

import java.math.BigDecimal;

public final class ConfiguracionSistemaSingleton {
    private static volatile ConfiguracionSistemaSingleton instancia;
    public int puerto = 8082;
    public BigDecimal tasaMensual = new BigDecimal("2.50");
    public BigDecimal montoMaximo = new BigDecimal("10000000.00");

    private ConfiguracionSistemaSingleton() {}

    public static ConfiguracionSistemaSingleton get() {
        if (instancia == null) {
            synchronized (ConfiguracionSistemaSingleton.class) {
                if (instancia == null) instancia = new ConfiguracionSistemaSingleton();
            }
        }
        return instancia;
    }
}
