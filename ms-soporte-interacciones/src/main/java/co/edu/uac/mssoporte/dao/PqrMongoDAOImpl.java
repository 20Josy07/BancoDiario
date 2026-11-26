package co.edu.uac.mssoporte.dao;

import co.edu.uac.mssoporte.db.MongoConnectionSingleton;
import co.edu.uac.mssoporte.modelo.*;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import org.bson.Document;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class PqrMongoDAOImpl implements IPqrDAO {

    private MongoCollection<Document> colPqr() { return MongoConnectionSingleton.get().database().getCollection("pqr"); }
    private MongoCollection<Document> colCal() { return MongoConnectionSingleton.get().database().getCollection("calificaciones"); }
    private MongoCollection<Document> colNot() { return MongoConnectionSingleton.get().database().getCollection("notificaciones"); }

    @Override
    public PQR crearPqr(int usuario, String nombre, String tipo, String texto) {
        int id = (int) (colPqr().countDocuments() + 1);
        String fecha = LocalDateTime.now().toString();
        Document doc = new Document("id", id).append("usuario", usuario).append("usuarioNombre", nombre)
            .append("tipo", tipo).append("texto", texto).append("estado", "Abierto").append("respuesta", "").append("fecha", fecha);
        colPqr().insertOne(doc);
        return new PQR(id, usuario, nombre, tipo, texto, "Abierto", "", fecha);
    }

    @Override
    public List<PQR> listarPqr() {
        List<PQR> out = new ArrayList<>();
        int idx = 1;
        for (Document d : colPqr().find()) {
            int id = d.getInteger("id", idx++);
            out.add(new PQR(id, d.getInteger("usuario", 1), d.getString("usuarioNombre") != null ? d.getString("usuarioNombre") : "Usuario",
                d.getString("tipo") != null ? d.getString("tipo") : "Peticion",
                d.getString("texto") != null ? d.getString("texto") : "",
                d.getString("estado") != null ? d.getString("estado") : "Abierto",
                d.getString("respuesta") != null ? d.getString("respuesta") : "",
                d.getString("fecha") != null ? d.getString("fecha") : ""));
        }
        return out;
    }

    @Override
    public void responderPqr(int ticketId, String respuesta, String estado) {
        colPqr().updateOne(Filters.eq("id", ticketId), Updates.combine(Updates.set("respuesta", respuesta), Updates.set("estado", estado)));
    }

    @Override
    public void crearCalificacion(Comentario c) {
        colCal().insertOne(new Document("prestamo", c.prestamo).append("autor", c.autor)
            .append("destinatario", c.destinatario).append("estrellas", c.estrellas).append("texto", c.texto));
    }

    @Override
    public List<Notificacion> listarNotificaciones(int usuarioId) {
        List<Notificacion> out = new ArrayList<>();
        int idx = 1;
        for (Document d : colNot().find()) {
            int u = d.getInteger("usuario", usuarioId);
            if (usuarioId <= 0 || u == usuarioId) {
                out.add(new Notificacion(d.getInteger("id", idx++), u,
                    d.getString("mensaje") != null ? d.getString("mensaje") : "",
                    d.getBoolean("leida", false),
                    d.getString("fecha") != null ? d.getString("fecha") : ""));
            }
        }
        return out;
    }

    @Override
    public void marcarNotificacionLeida(int usuarioId, int id) {
        if (id < 0) colNot().updateMany(Filters.eq("usuario", usuarioId), Updates.set("leida", true));
        else colNot().updateOne(Filters.eq("id", id), Updates.set("leida", true));
    }
}
