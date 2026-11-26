package co.edu.uac.msprestamospagos.controller;

import co.edu.uac.msprestamospagos.config.ConfiguracionSistemaSingleton;
import co.edu.uac.msprestamospagos.modelo.*;
import co.edu.uac.msprestamospagos.service.PrestamoService;
import co.edu.uac.msprestamospagos.utilidades.UtilidadesHttp;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class ControladorApiPrestamos implements HttpHandler {
    private final PrestamoService service = new PrestamoService();

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if (UtilidadesHttp.manejarPreflight(ex)) return;
        String path = ex.getRequestURI().getPath();
        String ruta = path.startsWith("/api/") ? path.substring("/api/".length()) : path;
        String cuerpo = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> p = UtilidadesHttp.parsearForm(cuerpo);
        String ip = ex.getRemoteAddress().getAddress().getHostAddress();

        try {
            String json = switch (ruta) {
                case "solicitar" -> {
                    int sol = Integer.parseInt(p.getOrDefault("solicitante", "1"));
                    Prestamo pr = service.solicitar(sol, new BigDecimal(p.getOrDefault("monto", "0")),
                        Integer.parseInt(p.getOrDefault("meses", "1")), p.getOrDefault("descripcion", ""),
                        new BigDecimal(p.getOrDefault("valorGarantia", "0")), p.getOrDefault("soporte", ""));
                    yield "{\"mensaje\":\"Solicitud #" + pr.id + " recibida.\",\"prestamos\":" + listaJson() + "}";
                }
                case "revisar" -> {
                    service.revisar(Integer.parseInt(p.getOrDefault("prestamo", "0")),
                        p.getOrDefault("riesgo", "Bajo"), "true".equals(p.get("aprobar")), p.getOrDefault("motivo", ""));
                    yield "{\"mensaje\":\"Prestamo revisado.\",\"prestamos\":" + listaJson() + "}";
                }
                case "invertir", "fondear" -> {
                    int pm = Integer.parseInt(p.getOrDefault("prestamista", p.getOrDefault("usuario", "2")));
                    service.invertir(Integer.parseInt(p.getOrDefault("prestamo", "0")), pm, new BigDecimal(p.getOrDefault("monto", "0")));
                    yield "{\"mensaje\":\"Inversion registrada.\",\"prestamos\":" + listaJson() + "}";
                }
                case "generar" -> {
                    service.generarAcuerdo(Integer.parseInt(p.getOrDefault("prestamo", "0")), ip);
                    yield "{\"mensaje\":\"Acuerdo y calendario generados.\",\"prestamos\":" + listaJson() + "}";
                }
                case "aceptar" -> {
                    service.aceptarAcuerdo(Integer.parseInt(p.getOrDefault("prestamo", "0")), "true".equals(p.get("firmar")), ip);
                    yield "{\"mensaje\":\"Acuerdo aceptado. Prestamo activo.\",\"prestamos\":" + listaJson() + "}";
                }
                case "pagar" -> {
                    int sol = Integer.parseInt(p.getOrDefault("solicitante", p.getOrDefault("usuario", "1")));
                    service.pagarCuota(Integer.parseInt(p.getOrDefault("prestamo", "0")),
                        Integer.parseInt(p.getOrDefault("cuota", "1")), sol, new BigDecimal(p.getOrDefault("monto", "0")));
                    yield "{\"mensaje\":\"Abono registrado.\",\"prestamos\":" + listaJson() + "}";
                }
                case "configurar" -> {
                    ConfiguracionSistemaSingleton cfg = ConfiguracionSistemaSingleton.get();
                    if (p.containsKey("tasa")) cfg.tasaMensual = new BigDecimal(p.get("tasa"));
                    if (p.containsKey("maximo")) cfg.montoMaximo = new BigDecimal(p.get("maximo"));
                    yield "{\"mensaje\":\"Parametros actualizados.\",\"parametros\":{\"tasa\":" + cfg.tasaMensual + ",\"maximo\":" + cfg.montoMaximo + "}}";
                }
                case "detalle" -> {
                    Prestamo x = service.buscar(Integer.parseInt(p.getOrDefault("prestamo", "0")));
                    String html = "<h2>Prestamo #" + x.id + "</h2><p><b>Estado:</b> " + x.estado + " | <b>Capital:</b> $" + x.monto + "</p>";
                    yield "{\"html\":\"" + UtilidadesHttp.escJson(html) + "\"}";
                }
                case "reporte" -> "{\"csv\":\"Prestamo;Estado;Capital\\n\",\"mora\":\"Prestamo;Estado;Capital\\n\"}";
                case "prestamos", "todos", "estado" -> "{\"prestamos\":" + listaJson() + ",\"parametros\":{\"tasa\":" + ConfiguracionSistemaSingleton.get().tasaMensual + ",\"maximo\":" + ConfiguracionSistemaSingleton.get().montoMaximo + "}}";
                default -> throw new IllegalArgumentException("Ruta desconocida en MS2: " + ruta);
            };
            UtilidadesHttp.enviarJson(ex, 200, json);
        } catch (IllegalArgumentException e) {
            UtilidadesHttp.enviarJson(ex, 400, "{\"error\":\"" + UtilidadesHttp.escJson(e.getMessage()) + "\"}");
        } catch (Exception e) {
            UtilidadesHttp.enviarJson(ex, 500, "{\"error\":\"" + UtilidadesHttp.escJson(e.toString()) + "\"}");
        }
    }

    private String listaJson() {
        StringJoiner sj = new StringJoiner(",");
        for (Prestamo p : service.listarTodos()) {
            StringJoiner cuotas = new StringJoiner(",");
            for (Cuota c : p.cuotas) {
                cuotas.add("{\"numero\":" + c.numero + ",\"fecha\":\"" + c.fecha + "\",\"monto\":" + c.monto + ",\"abonado\":" + c.abonado + ",\"estado\":\"" + c.estado() + "\"}");
            }
            StringJoiner invs = new StringJoiner(",");
            for (Financiamiento f : p.inversiones) {
                invs.add("{\"prestamista\":" + f.prestamista + ",\"nombre\":\"Prestamista #" + f.prestamista + "\",\"monto\":" + f.monto + "}");
            }
            sj.add("{\"id\":" + p.id
                + ",\"solicitante\":" + p.solicitante
                + ",\"solicitanteNombre\":\"Solicitante #" + p.solicitante + "\""
                + ",\"monto\":" + p.monto
                + ",\"fondeado\":" + p.fondeado
                + ",\"meses\":" + p.meses
                + ",\"estado\":\"" + p.estado + "\""
                + ",\"riesgo\":\"" + p.riesgo + "\""
                + ",\"motivo\":\"" + UtilidadesHttp.escJson(p.motivo) + "\""
                + ",\"garantiaDescripcion\":\"" + UtilidadesHttp.escJson(p.garantia.descripcion) + "\""
                + ",\"garantiaValor\":" + p.garantia.valor
                + ",\"tieneAcuerdo\":" + (p.acuerdo != null)
                + ",\"acuerdoAceptado\":" + (p.acuerdo != null && p.acuerdo.aceptado != null ? "\"" + p.acuerdo.aceptado + "\"" : "null")
                + ",\"cuotas\":[" + cuotas + "]"
                + ",\"inversiones\":[" + invs + "]"
                + ",\"pagos\":[],\"calificaciones\":[],\"ganancia\":0}");
        }
        return "[" + sj + "]";
    }
}
