package co.edu.uac.bancodiario.modelo;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.*;

public class AcuerdoFinanciero implements Serializable {

    public String texto;
    public LocalDateTime generado = LocalDateTime.now(), aceptado;
    public String ip = "127.0.0.1 (prototipo local)";

    public AcuerdoFinanciero(String t) {
        texto = t;
    }
}
