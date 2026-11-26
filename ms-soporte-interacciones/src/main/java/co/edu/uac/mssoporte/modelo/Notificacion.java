package co.edu.uac.mssoporte.modelo;

public class Notificacion {
    public int id;
    public int usuario;
    public String mensaje;
    public boolean leida;
    public String fecha;

    public Notificacion(int id, int usuario, String mensaje, boolean leida, String fecha) {
        this.id = id;
        this.usuario = usuario;
        this.mensaje = mensaje;
        this.leida = leida;
        this.fecha = fecha;
    }
}
