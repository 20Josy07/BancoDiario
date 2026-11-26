package co.edu.uac.bancodiario.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Publica los archivos estaticos de la interfaz (HTML, CSS, JS) empaquetados en
 * /webapp.
 */
final class Estaticos implements HttpHandler {

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String ruta = ex.getRequestURI().getPath();
        if (ruta.contains("..")) {
            responder(ex, 400, "Ruta no valida.".getBytes(StandardCharsets.UTF_8), "text/plain; charset=utf-8");
            return;
        }
        if (ruta.equals("/")) {
            ruta = "/index.html";
        }
        if (ruta.equals("/favicon.ico")) {
            ruta = "/favicon.svg";
        }
        try (InputStream in = getClass().getResourceAsStream("/webapp" + ruta)) {
            if (in == null) {
                responder(ex, 404, "Recurso no encontrado.".getBytes(StandardCharsets.UTF_8), "text/plain; charset=utf-8");
                return;
            }
            responder(ex, 200, in.readAllBytes(), tipoMime(ruta));
        }
    }

    private static void responder(HttpExchange ex, int codigo, byte[] datos, String tipo) throws IOException {
        ex.getResponseHeaders().set("Content-Type", tipo);
        ex.getResponseHeaders().set("Cache-Control", "no-cache");
        ex.sendResponseHeaders(codigo, datos.length);
        try (OutputStream o = ex.getResponseBody()) {
            o.write(datos);
        }
    }

    /**
     * Tipo MIME segun la extension del archivo solicitado.
     */
    static String tipoMime(String ruta) {
        String r = ruta.toLowerCase(Locale.ROOT);
        if (r.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (r.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (r.endsWith(".js")) {
            return "application/javascript; charset=utf-8";
        }
        if (r.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (r.endsWith(".png")) {
            return "image/png";
        }
        if (r.endsWith(".jpg") || r.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (r.endsWith(".ico")) {
            return "image/x-icon";
        }
        if (r.endsWith(".pdf")) {
            return "application/pdf";
        }
        return "application/octet-stream";
    }
}
