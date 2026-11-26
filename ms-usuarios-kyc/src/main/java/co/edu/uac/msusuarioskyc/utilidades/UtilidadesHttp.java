package co.edu.uac.msusuarioskyc.utilidades;

import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class UtilidadesHttp {
    public static boolean manejarPreflight(HttpExchange ex) throws IOException {
        String origin = ex.getRequestHeaders().getFirst("Origin");
        if ("OPTIONS".equalsIgnoreCase(ex.getRequestMethod())) {
            ex.getResponseHeaders().set("Access-Control-Allow-Origin", origin != null ? origin : "*");
            ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
            ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
            ex.getResponseHeaders().set("Access-Control-Allow-Credentials", "true");
            ex.sendResponseHeaders(204, -1);
            return true;
        }
        return false;
    }

    public static void aplicarCors(HttpExchange ex) {
        String origin = ex.getRequestHeaders().getFirst("Origin");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", origin != null ? origin : "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Credentials", "true");
    }

    public static String leerToken(HttpExchange ex) {
        String auth = ex.getRequestHeaders().getFirst("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) return auth.substring(7).trim();
        List<String> cookies = ex.getRequestHeaders().get("Cookie");
        if (cookies != null) {
            for (String c : cookies) {
                for (String part : c.split(";")) {
                    String[] kv = part.trim().split("=", 2);
                    if (kv.length == 2 && "BANCO".equals(kv[0])) return kv[1];
                }
            }
        }
        return null;
    }

    public static Map<String, String> parsearForm(String cuerpo) {
        Map<String, String> m = new HashMap<>();
        if (cuerpo == null || cuerpo.isBlank()) return m;
        for (String par : cuerpo.split("&")) {
            int i = par.indexOf('=');
            if (i > 0) {
                m.put(URLDecoder.decode(par.substring(0, i), StandardCharsets.UTF_8),
                      URLDecoder.decode(par.substring(i + 1), StandardCharsets.UTF_8));
            }
        }
        return m;
    }

    public static String escJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }
}
