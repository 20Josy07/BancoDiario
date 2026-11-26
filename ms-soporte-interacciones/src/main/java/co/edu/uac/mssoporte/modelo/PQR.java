package co.edu.uac.mssoporte.modelo;

public class PQR {
    public int id;
    public int usuario;
    public String usuarioNombre;
    public String tipo;
    public String texto;
    public String estado;
    public String respuesta;
    public String fecha;

    public PQR(int id, int usuario, String usuarioNombre, String tipo, String texto, String estado, String respuesta, String fecha) {
        this.id = id;
        this.usuario = usuario;
        this.usuarioNombre = usuarioNombre;
        this.tipo = tipo;
        this.texto = texto;
        this.estado = estado;
        this.respuesta = respuesta;
        this.fecha = fecha;
    }
}
