package co.edu.uac.bancodiario.modelo;

public class Administrador extends Usuario {

    public Administrador(int id, String n, String c, String h) {
        super(id, n, c, h, Rol.ADMINISTRADOR);
    }
}
