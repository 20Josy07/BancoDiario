package co.edu.uac.bancodiario.web;

import co.edu.uac.bancodiario.modelo.*;
import co.edu.uac.bancodiario.servicio.BancoServicio;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * API JSON de la plataforma. Consume la capa de servicio (BancoServicio) y
 * mantiene la sesion de cada navegador mediante cookies.
 */
final class ApiBanco implements HttpHandler {

    private final BancoServicio banco;
    private final Map<String, Integer> sesiones = new ConcurrentHashMap<>();

    ApiBanco(BancoServicio banco) {
        this.banco = banco;
        // Actualizacion periodica de mora (equivalente al Timer de la version Swing).
        new Timer("banco-mora", true).scheduleAtFixedRate(new TimerTask() {
            public void run() {
                try {
                    synchronized (banco) {
                        banco.actualizarMora();
                    }
                } catch (Exception ignorada) {
                }
            }
        }, 60_000L, 60_000L);
    }

    // ==================== Infraestructura HTTP / JSON ====================
    @Override
    public void handle(HttpExchange ex) throws IOException {
        String cuerpo = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> p = parsear(cuerpo);
        String token = leerCookie(ex, "BANCO");
        String ruta = ex.getRequestURI().getPath().substring("/api/".length());
        Map<String, Object> resp = new LinkedHashMap<>();
        int codigo = 200;
        try {
            // Se sincroniza el servicio: una operacion a la vez sobre los datos compartidos.
            synchronized (banco) {
                if (!iniciarPorCookie(token)) {
                    banco.fijar(null);
                }
                despachar(ruta, p, resp, ex);
            }
        } catch (IllegalArgumentException e) {
            codigo = 400;
            resp.put("error", e.getMessage() == null ? "Solicitud invalida." : e.getMessage());
        } catch (IllegalStateException e) {
            resp.put("error", e.getMessage() == null ? "Error interno." : e.getMessage());
        } catch (Exception e) {
            codigo = 500;
            resp.put("error", "Error inesperado: " + e);
        }
        byte[] datos = obj(resp).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(codigo, datos.length);
        try (OutputStream o = ex.getResponseBody()) {
            o.write(datos);
        }
    }

    /**
     * Vincula a esta peticion el usuario guardado en la cookie BANCO.
     */
    private boolean iniciarPorCookie(String token) {
        if (token == null) {
            return false;
        }
        Integer idUsuario = sesiones.get(token);
        if (idUsuario == null) {
            return false;
        }
        for (Usuario x : banco.datos.usuarios) {
            if (x.id == idUsuario) {
                banco.fijar(x);
                return true;
            }
        }
        return false;
    }

    /**
     * Extrae el valor de una cookie de la peticion.
     */
    private static String leerCookie(HttpExchange ex, String nombre) {
        List<String> cookies = ex.getRequestHeaders().get("Cookie");
        if (cookies == null) {
            return null;
        }
        for (String cabecera : cookies) {
            for (String cookie : cabecera.split(";")) {
                String[] par = cookie.trim().split("=", 2);
                if (par.length == 2 && par[0].equals(nombre)) {
                    return par[1];
                }
            }
        }
        return null;
    }

    /**
     * Convierte los parametros de un formulario en un mapa simple.
     */
    private static Map<String, String> parsear(String cuerpo) {
        Map<String, String> m = new HashMap<>();
        if (cuerpo == null || cuerpo.isBlank()) {
            return m;
        }
        for (String par : cuerpo.split("&")) {
            int i = par.indexOf('=');
            if (i < 0) {
                continue;
            }
            m.put(urlDecodificar(par.substring(0, i)), urlDecodificar(par.substring(i + 1)));
        }
        return m;
    }

    private static String urlDecodificar(String s) {
        return java.net.URLDecoder.decode(s, StandardCharsets.UTF_8);
    }

    /**
     * Serializa la respuesta final: valores como texto y RawJson como objeto
     * anidado.
     */
    private static String obj(Map<String, Object> m) {
        StringBuilder b = new StringBuilder("{");
        boolean primero = true;
        for (Map.Entry<String, Object> e : m.entrySet()) {
            if (!primero) {
                b.append(',');
            }
            primero = false;
            b.append(Json.txt(e.getKey())).append(':');
            Object v = e.getValue();
            if (v instanceof RawJson r) {
                b.append(r.json);
            } else {
                b.append(Json.txt(String.valueOf(v)));
            }
        }
        return b.append('}').toString();
    }

    /**
     * Marcador para insertar JSON ya construido sin escaparlo.
     */
    private record RawJson(String json) {

    }

    // ==================== Enrutamiento ====================
    private void despachar(String ruta, Map<String, String> p, Map<String, Object> resp, HttpExchange ex)
            throws IOException {
        switch (ruta) {
            case "estado" -> {
                exigirSesion();
                resp.put("estado", new RawJson(estado()));
            }
            case "login" -> {
                banco.entrar(p.getOrDefault("correo", ""), p.getOrDefault("clave", ""));
                String token = UUID.randomUUID().toString();
                sesiones.put(token, banco.actual().id);
                ex.getResponseHeaders().add("Set-Cookie",
                        "BANCO=" + token + "; Path=/; HttpOnly; SameSite=LAX");
                resp.put("estado", new RawJson(estado()));
            }
            case "registro" -> {
                banco.registrar(p.getOrDefault("nombre", ""), p.getOrDefault("correo", ""),
                        p.getOrDefault("clave", ""), rol(p.getOrDefault("rol", "SOLICITANTE")),
                        p.getOrDefault("documento", ""));
                resp.put("mensaje", "Cuenta creada. Su identidad esta pendiente de validacion.");
            }
            case "recuperar" -> {
                resp.put("token", banco.recuperar(p.getOrDefault("correo", "")));
                resp.put("mensaje", "Codigo de recuperacion valido por 10 minutos. Entrega local para pruebas.");
            }
            case "restablecer" -> {
                banco.restablecer(p.getOrDefault("token", ""), p.getOrDefault("clave", ""));
                resp.put("mensaje", "Contraseña actualizada. Ya puede iniciar sesion.");
            }
            case "logout" -> {
                if (tokenActual(ex) != null) {
                    sesiones.remove(tokenActual(ex));
                }
                banco.fijar(null);
                resp.put("mensaje", "Sesion cerrada.");
            }
            case "perfil" -> {
                exigirSesion();
                banco.perfil(p.getOrDefault("nombre", ""), p.getOrDefault("telefono", ""),
                        p.getOrDefault("documento", ""), p.getOrDefault("clave", ""));
                resp.put("mensaje", "Perfil guardado.");
                resp.put("estado", new RawJson(estado()));
            }
            case "solicitar" -> {
                exigirSesion();
                Prestamo pr = banco.solicitar(dinero(p.get("monto")), entero(p.get("meses"), 1),
                        p.getOrDefault("descripcion", ""), dinero(p.get("valorGarantia")),
                        p.getOrDefault("soporte", ""));
                resp.put("mensaje", "Solicitud #" + pr.id + " recibida.");
                resp.put("estado", new RawJson(estado()));
            }
            case "revisar" -> {
                exigirSesion();
                banco.revisar(prestamo(p), p.getOrDefault("riesgo", "Sin evaluar"),
                        "true".equals(p.get("aprobar")), p.getOrDefault("motivo", ""));
                resp.put("estado", new RawJson(estado()));
            }
            case "invertir" -> {
                exigirSesion();
                banco.invertir(prestamo(p), dinero(p.get("monto")));
                resp.put("mensaje", "Inversion registrada.");
                resp.put("estado", new RawJson(estado()));
            }
            case "generar" -> {
                exigirSesion();
                banco.generar(prestamo(p));
                resp.put("mensaje", "Acuerdo y calendario de cuotas generados.");
                resp.put("estado", new RawJson(estado()));
            }
            case "aceptar" -> {
                exigirSesion();
                banco.aceptar(prestamo(p), "true".equals(p.get("firmar")));
                resp.put("mensaje", "Acuerdo aceptado. Prestamo activo.");
                resp.put("estado", new RawJson(estado()));
            }
            case "pagar" -> {
                exigirSesion();
                Prestamo pr = prestamo(p);
                int n = entero(p.get("cuota"), 0);
                exigir(n >= 1 && n <= pr.cuotas.size(), "Cuota invalida.");
                banco.pagar(pr, pr.cuotas.get(n - 1), dinero(p.get("monto")));
                resp.put("mensaje", "Abono registrado.");
                resp.put("estado", new RawJson(estado()));
            }
            case "kyc" -> {
                exigirSesion();
                banco.validarKYC(usuario(p), p.getOrDefault("estado", "Aprobado"));
                resp.put("estado", new RawJson(estado()));
            }

            case "configurar" -> {
                exigirSesion();
                banco.configurar(dinero(p.get("tasa")), dinero(p.get("maximo")));
                resp.put("mensaje", "Parametros guardados. Los acuerdos existentes conservan su tasa.");
                resp.put("estado", new RawJson(estado()));
            }
            case "pqr" -> {
                exigirSesion();
                banco.pqr(p.getOrDefault("tipo", "Peticion"), p.getOrDefault("texto", ""));
                resp.put("mensaje", "Ticket registrado.");
                resp.put("estado", new RawJson(estado()));
            }
            case "responder" -> {
                exigirSesion();
                PQR t = ticket(p);
                banco.responder(t, p.getOrDefault("respuesta", ""), p.getOrDefault("estadoPqr", "En Proceso"));
                resp.put("estado", new RawJson(estado()));
            }
            case "calificar" -> {
                exigirSesion();
                banco.calificar(prestamo(p), entero(p.get("destino"), 0), entero(p.get("estrellas"), 5),
                        p.getOrDefault("texto", ""));
                resp.put("mensaje", "Calificacion registrada.");
                resp.put("estado", new RawJson(estado()));
            }
            case "avisos-leer" -> {
                exigirSesion();
                int id = entero(p.get("id"), -1);
                boolean alguna = false;
                for (Notificacion a : banco.datos.avisos) {
                    if (a.usuario == banco.actual().id && (id < 0 || (int) System.identityHashCode(a) == id)) {
                        a.leida = true;
                        alguna = true;
                    }
                }
                if (!alguna && id >= 0) {
                    throw new IllegalArgumentException("Notificacion no encontrada.");
                }
                banco.guardar();
                resp.put("estado", new RawJson(estado()));
            }
            case "reporte" -> {
                exigirSesion();
                resp.put("csv", reporteCsv());
                resp.put("mora", reporteMoraCsv());
            }
            case "detalle" -> {
                exigirSesion();
                resp.put("html", detallePrestamo(prestamo(p)));
            }
            case "soporte" -> {
                exigirSesion();
                Prestamo pr = prestamo(p);
                java.nio.file.Path archivo = java.nio.file.Path.of(pr.garantia.soporte);
                exigir(!pr.garantia.soporte.isBlank() && java.nio.file.Files.exists(archivo),
                        "Este prestamo no tiene soporte adjunto.");
                resp.put("datos", Base64.getEncoder().encodeToString(java.nio.file.Files.readAllBytes(archivo)));

                resp.put("tipo", Estaticos.tipoMime(pr.garantia.soporte));
                resp.put("nombre", archivo.getFileName().toString());
            }
            default ->
                throw new IllegalArgumentException("Operacion desconocida: " + ruta);
        }
    }

    private static String tokenActual(HttpExchange ex) {
        return leerCookie(ex, "BANCO");
    }

    // ==================== Reportes ====================
    private String detallePrestamo(Prestamo x) {
        DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        StringBuilder d = new StringBuilder();
        d.append("<h2>Prestamo #").append(x.id).append("</h2>");
        d.append("<p><b>Estado:</b> ").append(x.estado).append(" · <b>Riesgo:</b> ").append(x.riesgo)
                .append(" · <b>Capital:</b> $").append(x.monto.toPlainString())
                .append(" · <b>Fondeado:</b> $").append(x.fondeado.toPlainString())
                .append(" · <b>Plazo:</b> ").append(x.meses).append(" meses</p>");
        d.append("<p><b>Solicitante:</b> ").append(esc(usuario2(x.solicitante).nombre))
                .append(" · <b>Garantia:</b> ").append(esc(x.garantia.descripcion))
                .append(" ($").append(x.garantia.valor.toPlainString()).append(")</p>");
        if (!x.motivo.isBlank()) {
            d.append("<p><b>Motivo:</b> ").append(esc(x.motivo)).append("</p>");
        }
        if (x.acuerdo != null) {
            d.append("<h3>Acuerdo financiero</h3><pre>").append(esc(x.acuerdo.texto)).append("</pre>");
            d.append("<p><b>Aceptado:</b> ").append(x.acuerdo.aceptado == null ? "Pendiente"
                    : x.acuerdo.aceptado.format(FECHA))
                    .append(" · <b>Origen:</b> ").append(esc(x.acuerdo.ip)).append("</p>");
        }
        if (!x.cuotas.isEmpty()) {
            d.append("<h3>Calendario de cuotas</h3><table><thead><tr><th>#</th><th>Fecha</th><th>Monto</th>")
                    .append("<th>Abonado</th><th>Saldo</th><th>Estado</th></tr></thead><tbody>");
            for (Cuota c : x.cuotas) {
                d.append("<tr><td>").append(c.numero).append("</td><td>").append(c.fecha)
                        .append("</td><td>$").append(c.monto.toPlainString())
                        .append("</td><td>$").append(c.abonado.toPlainString())
                        .append("</td><td>$").append(c.monto.subtract(c.abonado).toPlainString())
                        .append("</td><td>").append(c.estado()).append("</td></tr>");
            }
            d.append("</tbody></table>");
        }
        Usuario a = banco.actual();
        if (a.rol == Usuario.Rol.PRESTAMISTA) {
            d.append("<p><b>Ganancias propias cobradas:</b> $").append(banco.ganancias(x, a.id).toPlainString()).append("</p>");
        }
        if (a.rol == Usuario.Rol.ADMINISTRADOR && !x.inversiones.isEmpty()) {
            d.append("<h3>Inversiones</h3><ul>");
            for (Financiamiento f : x.inversiones) {
                d.append("<li>").append(esc(usuario2(f.prestamista).nombre))
                        .append(": $").append(f.monto.toPlainString())
                        .append(" — ganancias $").append(banco.ganancias(x, f.prestamista).toPlainString()).append("</li>");
            }
            d.append("</ul>");
        }
        return d.toString();
    }

    /**
     * Reporte CSV igual al de la vista Swing.
     */
    private String reporteCsv() {
        StringBuilder b = new StringBuilder("Prestamo;Solicitante;Estado;Capital;Fondeado;Saldo vencido;Dias atraso;Ganancias propias\n");
        for (Prestamo p : visibles()) {
            BigDecimal vencido = BigDecimal.ZERO;
            long dias = 0;
            for (Cuota c : p.cuotas) {
                if (c.estado().equals("Atrasada")) {
                    vencido = vencido.add(c.monto.subtract(c.abonado));
                    dias = Math.max(dias, ChronoUnit.DAYS.between(c.fecha, java.time.LocalDate.now()));
                }
            }
            b.append(p.id).append(';')
                    .append(usuario2(p.solicitante).nombre.replace(';', ' ')).append(';')
                    .append(p.estado).append(';')
                    .append(p.monto.toPlainString()).append(';')
                    .append(p.fondeado.toPlainString()).append(';')
                    .append(vencido.toPlainString()).append(';')
                    .append(dias).append(';')
                    .append(banco.ganancias(p, banco.actual().id).toPlainString()).append('\n');
        }
        return b.toString();
    }

    /**
     * Variante del reporte que solo incluye prestamos en mora.
     */
    private String reporteMoraCsv() {
        String all = reporteCsv();
        StringBuilder b = new StringBuilder(all.lines().findFirst().orElse("")).append('\n');
        all.lines().skip(1).filter(x -> x.contains(";En Mora;")).forEach(x -> b.append(x).append('\n'));
        return b.toString();
    }

    // ==================== Estado completo ====================
    private String estado() {
        Usuario u = banco.actual();
        StringJoiner prestamos = new StringJoiner(",");
        for (Prestamo pr : visibles()) {
            prestamos.add(prestamo(pr));
        }
        StringJoiner usuarios = new StringJoiner(",");
        for (Usuario x : banco.datos.usuarios) {
            if (usuarioVisible(x)) {
                usuarios.add(usuario(x));
            }
        }
        StringJoiner avisos = new StringJoiner(",");
        for (Notificacion n : banco.datos.avisos) {
            if (n.usuario == u.id) {
                avisos.add(aviso(n));
            }
        }
        StringJoiner tickets = new StringJoiner(",");
        for (PQR t : banco.datos.tickets) {
            if (u.rol == Usuario.Rol.ADMINISTRADOR || t.usuario == u.id) {
                tickets.add(ticket(t));
            }
        }
        return "{\"usuario\":" + usuario(u)
                + ",\"parametros\":{\"tasa\":" + Json.num(banco.datos.tasa)
                + ",\"maximo\":" + Json.num(banco.datos.maximo) + "}"
                + ",\"prestamos\":[" + prestamos + "]"
                + ",\"usuarios\":[" + usuarios + "]"
                + ",\"avisos\":[" + avisos + "]"
                + ",\"tickets\":[" + tickets + "]}";
    }

    // ==================== Ayudas ====================
    private void exigirSesion() {
        try {
            banco.actual();
        } catch (Exception e) {
            throw new IllegalArgumentException("Inicie sesion.");
        }
    }

    private static void exigir(boolean cond, String msg) {
        if (!cond) {
            throw new IllegalArgumentException(msg);
        }
    }

    private static Usuario.Rol rol(String r) {
        return switch (r == null ? "" : r) {
            case "ADMINISTRADOR" ->
                Usuario.Rol.ADMINISTRADOR;
            case "PRESTAMISTA" ->
                Usuario.Rol.PRESTAMISTA;
            default ->
                Usuario.Rol.SOLICITANTE;
        };
    }

    private static BigDecimal dinero(String s) {
        try {
            return new BigDecimal(s == null || s.isBlank() ? "0" : s.trim()).setScale(2, RoundingMode.UNNECESSARY);
        } catch (Exception e) {
            throw new IllegalArgumentException("Escriba un valor numerico sin separadores de miles, con hasta 2 decimales.");
        }
    }

    private static int entero(String s, int porDefecto) {
        try {
            return Integer.parseInt(s == null ? "" : s.trim());
        } catch (Exception e) {
            return porDefecto;
        }
    }

    private Prestamo prestamo(Map<String, String> p) {
        int id = entero(p.get("prestamo"), 0);
        return banco.datos.prestamos.stream().filter(x -> x.id == id).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Prestamo no encontrado."));
    }

    private Usuario usuario(Map<String, String> p) {
        int id = entero(p.get("usuario"), 0);
        return banco.datos.usuarios.stream().filter(x -> x.id == id).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado."));
    }

    private Usuario usuario2(int id) {
        return banco.usuario(id);
    }

    private PQR ticket(Map<String, String> p) {
        int id = entero(p.get("ticket"), 0);
        return banco.datos.tickets.stream().filter(x -> x.id == id).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Ticket no encontrado."));
    }

    private List<Prestamo> visibles() {
        Usuario u = banco.actual();
        List<Prestamo> r = new ArrayList<>();
        for (Prestamo p : banco.datos.prestamos) {
            if (visible(p)) {
                r.add(p);
            }
        }
        return r;
    }

    private boolean visible(Prestamo p) {
        Usuario u = banco.actual();
        return u.rol == Usuario.Rol.ADMINISTRADOR || p.solicitante == u.id
                || (u.rol == Usuario.Rol.PRESTAMISTA && (p.estado.equals("Aprobada") || p.estado.equals("Pendiente de Fondeo")
                || p.inversiones.stream().anyMatch(f -> f.prestamista == u.id)));
    }

    private boolean usuarioVisible(Usuario x) {
        Usuario a = banco.actual();
        if (a.rol == Usuario.Rol.ADMINISTRADOR || x.id == a.id) {
            return true;
        }
        for (Prestamo p : banco.datos.prestamos) {
            if (p.solicitante == x.id) {
                for (Financiamiento f : p.inversiones) {
                    if (f.prestamista == a.id) {
                        return true;
                    }
                }
            }
            if (p.solicitante == a.id) {
                for (Financiamiento f : p.inversiones) {
                    if (f.prestamista == x.id) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // ==================== Serializacion ====================
    private String usuario(Usuario u) {
        return "{\"id\":" + u.id
                + ",\"nombre\":" + Json.txt(u.nombre)
                + ",\"correo\":" + Json.txt(u.correo)
                + ",\"rol\":\"" + u.rol + "\""
                + ",\"telefono\":" + Json.txt(u.telefono)
                + ",\"documento\":" + Json.txt(u.documento)
                + ",\"kyc\":\"" + u.kyc + "\""
                + ",\"saldo\":" + Json.num(u.saldo)
                + ",\"scoring\":" + String.format(Locale.ROOT, "%.1f", banco.scoring(u.id)) + "}";
    }

    private String prestamo(Prestamo p) {
        StringJoiner cuotas = new StringJoiner(",");
        for (Cuota c : p.cuotas) {
            cuotas.add(cuota(c));
        }
        StringJoiner inversiones = new StringJoiner(",");
        for (Financiamiento f : p.inversiones) {
            inversiones.add("{\"prestamista\":" + f.prestamista
                    + ",\"nombre\":" + Json.txt(usuario2(f.prestamista).nombre)
                    + ",\"monto\":" + Json.num(f.monto) + "}");
        }
        StringJoiner pagos = new StringJoiner(",");
        for (Pago g : banco.datos.pagos) {
            if (g.prestamo == p.id) {
                pagos.add("{\"cuota\":" + g.cuota + ",\"monto\":" + Json.num(g.monto)
                        + ",\"fecha\":" + Json.fecha(g.fecha) + "}");
            }
        }
        StringJoiner calificaciones = new StringJoiner(",");
        for (Comentario c : banco.datos.comentarios) {
            if (c.prestamo == p.id) {
                calificaciones.add("{\"autor\":" + c.autor + ",\"destinatario\":" + c.destinatario
                        + ",\"estrellas\":" + c.estrellas + ",\"texto\":" + Json.txt(c.texto) + "}");
            }
        }
        return "{\"id\":" + p.id
                + ",\"solicitante\":" + p.solicitante
                + ",\"solicitanteNombre\":" + Json.txt(usuario2(p.solicitante).nombre)
                + ",\"monto\":" + Json.num(p.monto)
                + ",\"fondeado\":" + Json.num(p.fondeado)
                + ",\"meses\":" + p.meses
                + ",\"estado\":\"" + p.estado + "\""
                + ",\"riesgo\":\"" + p.riesgo + "\""
                + ",\"motivo\":" + Json.txt(p.motivo)
                + ",\"garantiaDescripcion\":" + Json.txt(p.garantia.descripcion)
                + ",\"garantiaValor\":" + Json.num(p.garantia.valor)
                + ",\"tieneAcuerdo\":" + (p.acuerdo != null)
                + ",\"acuerdoAceptado\":" + Json.fecha(p.acuerdo == null ? null : p.acuerdo.aceptado)
                + ",\"cuotas\":[" + cuotas + "]"
                + ",\"inversiones\":[" + inversiones + "]"
                + ",\"pagos\":[" + pagos + "]"
                + ",\"calificaciones\":[" + calificaciones + "]"
                + ",\"ganancia\":" + Json.num(banco.ganancias(p, banco.actual().id)) + "}";
    }

    private String cuota(Cuota c) {
        return "{\"numero\":" + c.numero
                + ",\"fecha\":\"" + c.fecha + "\""
                + ",\"monto\":" + Json.num(c.monto)
                + ",\"abonado\":" + Json.num(c.abonado)
                + ",\"estado\":\"" + c.estado() + "\"}";
    }

    private String aviso(Notificacion n) {
        return "{\"mensaje\":" + Json.txt(n.mensaje)
                + ",\"leida\":" + n.leida
                + ",\"id\":" + System.identityHashCode(n)
                + ",\"fecha\":" + Json.fecha(n.fecha) + "}";
    }

    private String ticket(PQR t) {
        return "{\"id\":" + t.id
                + ",\"usuario\":" + t.usuario
                + ",\"usuarioNombre\":" + Json.txt(usuario2(t.usuario).nombre)
                + ",\"tipo\":" + Json.txt(t.tipo)
                + ",\"texto\":" + Json.txt(t.texto)
                + ",\"estado\":\"" + t.estado + "\""
                + ",\"respuesta\":" + Json.txt(t.respuesta)
                + ",\"fecha\":" + Json.fecha(t.fecha) + "}";
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
