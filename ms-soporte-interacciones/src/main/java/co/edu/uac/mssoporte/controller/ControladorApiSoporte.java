package co.edu.uac.mssoporte.controller;

import co.edu.uac.mssoporte.modelo.*;
import co.edu.uac.mssoporte.service.SoporteService;
import co.edu.uac.mssoporte.utilidades.UtilidadesHttp;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class ControladorApiSoporte implements HttpHandler {
    private final SoporteService service = new SoporteService();

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if (UtilidadesHttp.manejarPreflight(ex)) return;
        String path = ex.getRequestURI().getPath();
        String ruta = path.startsWith("/api/") ? path.substring("/api/".length()) : path;
        String cuerpo = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> p = UtilidadesHttp.parsearForm(cuerpo);

        try {
            String json = switch (ruta) {
                case "pqr" -> {
                    int u = Integer.parseInt(p.getOrDefault("usuario", "1"));
                    service.radicar(u, p.getOrDefault("usuarioNombre", "Usuario #" + u),
                        p.getOrDefault("tipo", "Peticion"), p.getOrDefault("texto", ""));
                    yield "{\"mensaje\":\"Ticket PQR registrado en MongoDB.\",\"tickets\":" + ticketsJson() + "}";
                }
                case "responder", "pqr/responder" -> {
                    int id = Integer.parseInt(p.getOrDefault("ticket", p.getOrDefault("pqr", "0")));
                    service.responder(id, p.getOrDefault("respuesta", ""), p.getOrDefault("estadoPqr", p.getOrDefault("estado", "Cerrado")));
                    yield "{\"mensaje\":\"Ticket respondido.\",\"tickets\":" + ticketsJson() + "}";
                }
                case "calificar", "comentario" -> {
                    service.calificar(Integer.parseInt(p.getOrDefault("prestamo", "0")),
                        Integer.parseInt(p.getOrDefault("autor", "1")),
                        Integer.parseInt(p.getOrDefault("destino", p.getOrDefault("destinatario", "0"))),
                        Integer.parseInt(p.getOrDefault("estrellas", "5")),
                        p.getOrDefault("texto", ""));
                    yield "{\"mensaje\":\"Calificacion registrada en MongoDB.\"}";
                }
                case "avisos-leer", "notificacion/leer" -> {
                    int u = Integer.parseInt(p.getOrDefault("usuario", "1"));
                    int id = Integer.parseInt(p.getOrDefault("id", "-1"));
                    service.leerAviso(u, id);
                    yield "{\"avisos\":" + avisosJson(u) + "}";
                }
                case "estado", "pqr/listar", "notificacion/listar" -> {
                    int u = Integer.parseInt(p.getOrDefault("usuario", "0"));
                    yield "{\"tickets\":" + ticketsJson() + ",\"avisos\":" + avisosJson(u) + "}";
                }
                default -> throw new IllegalArgumentException("Ruta desconocida en MS3: " + ruta);
            };
            UtilidadesHttp.enviarJson(ex, 200, json);
        } catch (IllegalArgumentException e) {
            UtilidadesHttp.enviarJson(ex, 400, "{\"error\":\"" + UtilidadesHttp.escJson(e.getMessage()) + "\"}");
        } catch (Exception e) {
            UtilidadesHttp.enviarJson(ex, 500, "{\"error\":\"" + UtilidadesHttp.escJson(e.toString()) + "\"}");
        }
    }

    private String ticketsJson() {
        StringJoiner sj = new StringJoiner(",");
        for (PQR t : service.tickets()) {
            sj.add("{\"id\":" + t.id + ",\"usuario\":" + t.usuario + ",\"usuarioNombre\":\"" + UtilidadesHttp.escJson(t.usuarioNombre) + "\""
                + ",\"tipo\":\"" + UtilidadesHttp.escJson(t.tipo) + "\",\"texto\":\"" + UtilidadesHttp.escJson(t.texto) + "\""
                + ",\"estado\":\"" + UtilidadesHttp.escJson(t.estado) + "\",\"respuesta\":\"" + UtilidadesHttp.escJson(t.respuesta) + "\""
                + ",\"fecha\":\"" + UtilidadesHttp.escJson(t.fecha) + "\"}");
        }
        return "[" + sj + "]";
    }

    private String avisosJson(int usuario) {
        StringJoiner sj = new StringJoiner(",");
        for (Notificacion n : service.avisos(usuario)) {
            sj.add("{\"id\":" + n.id + ",\"mensaje\":\"" + UtilidadesHttp.escJson(n.mensaje) + "\",\"leida\":" + n.leida + ",\"fecha\":\"" + UtilidadesHttp.escJson(n.fecha) + "\"}");
        }
        return "[" + sj + "]";
    }
}
