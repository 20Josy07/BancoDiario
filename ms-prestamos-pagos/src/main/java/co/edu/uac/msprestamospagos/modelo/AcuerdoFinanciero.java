package co.edu.uac.msprestamospagos.modelo;

import java.time.LocalDateTime;

public class AcuerdoFinanciero {
    public String texto;
    public LocalDateTime generado;
    public LocalDateTime aceptado;
    public String ip;

    public AcuerdoFinanciero(String texto, LocalDateTime generado, LocalDateTime aceptado, String ip) {
        this.texto = texto;
        this.generado = generado;
        this.aceptado = aceptado;
        this.ip = ip;
    }
}
