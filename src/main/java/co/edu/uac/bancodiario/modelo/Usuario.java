package co.edu.uac.bancodiario.modelo;

import java.io.Serializable;
import java.math.BigDecimal;

public class Usuario implements Serializable {

    public enum Rol {
        ADMINISTRADOR, SOLICITANTE, PRESTAMISTA
    }
    public final int id;
    public String nombre, correo, hash, telefono = "", documento = "", kyc = "Pendiente";
    public final Rol rol;
    public BigDecimal saldo = BigDecimal.ZERO;

    public Usuario(int id, String n, String c, String h, Rol r) {
        this.id = id;
        nombre = n;
        correo = c;
        hash = h;
        rol = r;
    }

    public String toString() {
        return nombre + " (" + correo + ")";
    }
}
