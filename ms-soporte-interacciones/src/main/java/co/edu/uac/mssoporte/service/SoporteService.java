package co.edu.uac.mssoporte.service;

import co.edu.uac.mssoporte.dao.DAOFactory;
import co.edu.uac.mssoporte.dao.IPqrDAO;
import co.edu.uac.mssoporte.modelo.*;
import java.util.List;

public class SoporteService {
    private final IPqrDAO dao = DAOFactory.get().crearPqrDAO();

    public PQR radicar(int usuario, String nombre, String tipo, String texto) {
        if (texto == null || texto.isBlank()) throw new IllegalArgumentException("El texto de la PQR es obligatorio.");
        return dao.crearPqr(usuario, nombre, tipo, texto);
    }

    public void responder(int ticketId, String respuesta, String estado) {
        dao.responderPqr(ticketId, respuesta, estado);
    }

    public void calificar(int prestamo, int autor, int destino, int estrellas, String texto) {
        dao.crearCalificacion(new Comentario(prestamo, autor, destino, estrellas, texto));
    }

    public List<PQR> tickets() { return dao.listarPqr(); }
    public List<Notificacion> avisos(int usuario) { return dao.listarNotificaciones(usuario); }
    public void leerAviso(int usuario, int id) { dao.marcarNotificacionLeida(usuario, id); }
}
