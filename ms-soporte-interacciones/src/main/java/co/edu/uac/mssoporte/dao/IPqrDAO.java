package co.edu.uac.mssoporte.dao;

import co.edu.uac.mssoporte.modelo.*;
import java.util.List;

public interface IPqrDAO {
    PQR crearPqr(int usuario, String nombre, String tipo, String texto);
    List<PQR> listarPqr();
    void responderPqr(int ticketId, String respuesta, String estado);
    void crearCalificacion(Comentario c);
    List<Notificacion> listarNotificaciones(int usuarioId);
    void marcarNotificacionLeida(int usuarioId, int id);
}
