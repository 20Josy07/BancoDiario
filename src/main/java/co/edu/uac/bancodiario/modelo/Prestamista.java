package co.edu.uac.bancodiario.modelo;

public class Prestamista extends Usuario {

    public Prestamista(int id, String n, String c, String h) {
        super(id, n, c, h, Rol.PRESTAMISTA);
    }
}
