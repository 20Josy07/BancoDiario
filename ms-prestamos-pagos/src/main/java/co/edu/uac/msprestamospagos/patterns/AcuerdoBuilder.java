package co.edu.uac.msprestamospagos.patterns;

import co.edu.uac.msprestamospagos.modelo.AcuerdoFinanciero;
import java.time.LocalDateTime;

public class AcuerdoBuilder {
    private String texto = "";
    private LocalDateTime generado = LocalDateTime.now();
    private LocalDateTime aceptado;
    private String ip = "127.0.0.1";

    public AcuerdoBuilder texto(String texto) { this.texto = texto; return this; }
    public AcuerdoBuilder generado(LocalDateTime generado) { this.generado = generado; return this; }
    public AcuerdoBuilder aceptado(LocalDateTime aceptado) { this.aceptado = aceptado; return this; }
    public AcuerdoBuilder ip(String ip) { this.ip = ip; return this; }

    public AcuerdoFinanciero build() {
        return new AcuerdoFinanciero(texto, generado, aceptado, ip);
    }
}
