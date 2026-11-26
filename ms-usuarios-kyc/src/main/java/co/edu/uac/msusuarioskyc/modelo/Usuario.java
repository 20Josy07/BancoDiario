package co.edu.uac.msusuarioskyc.modelo;

import java.math.BigDecimal;
import java.io.Serializable;

public class Usuario implements Serializable {
    public static final long serialVersionUID = 1L;

    public enum Rol { ADMINISTRADOR, SOLICITANTE, PRESTAMISTA }

    public int id;
    public String nombre, correo, hashClave, telefono, documento, kyc = "Pendiente";
    public Rol rol;
    public BigDecimal saldoDisponible = BigDecimal.ZERO;
    public boolean activo = true;

    public Usuario() {}

    public Usuario(int id, String nombre, String correo, String hashClave, Rol rol) {
        this.id = id;
        this.nombre = nombre;
        this.correo = correo.toLowerCase();
        this.hashClave = hashClave;
        this.rol = rol;
        this.kyc = "Pendiente";
    }

    public double scoring() { return 0; }

    @Override public String toString() {
        return nombre + " (" + correo + ") [" + rol + "]";
    }
}
