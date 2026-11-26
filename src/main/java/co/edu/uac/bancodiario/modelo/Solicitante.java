package co.edu.uac.bancodiario.modelo;

public class Solicitante extends Usuario {

    public Solicitante(int id, String n, String c, String h) {
        super(id, n, c, h, Rol.SOLICITANTE);
    }
}
