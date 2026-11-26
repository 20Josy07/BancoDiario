package co.edu.uac.bancodiario.modelo;

import java.io.Serializable;
import java.util.*;
import java.math.BigDecimal;

public class Datos implements Serializable {

    public List<Usuario> usuarios = new ArrayList<>();
    public List<Prestamo> prestamos = new ArrayList<>();
    public List<Pago> pagos = new ArrayList<>();
    public List<PQR> tickets = new ArrayList<>();
    public List<Notificacion> avisos = new ArrayList<>();
    public List<Comentario> comentarios = new ArrayList<>();
    public List<ValidacionKYC> validaciones = new ArrayList<>();
    public BigDecimal tasa = new BigDecimal("2"), maximo = new BigDecimal("10000000");
    public int secuencia = 1;

    public int id() {
        return secuencia++;
    }
}
