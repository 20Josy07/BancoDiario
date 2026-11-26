package co.edu.uac.mssoporte.modelo;

public class Comentario {
    public int prestamo;
    public int autor;
    public int destinatario;
    public int estrellas;
    public String texto;

    public Comentario(int prestamo, int autor, int destinatario, int estrellas, String texto) {
        this.prestamo = prestamo;
        this.autor = autor;
        this.destinatario = destinatario;
        this.estrellas = estrellas;
        this.texto = texto;
    }
}
