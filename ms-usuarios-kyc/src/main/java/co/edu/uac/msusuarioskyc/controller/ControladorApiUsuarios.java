package co.edu.uac.msusuarioskyc.controller;

import co.edu.uac.msusuarioskyc.controlador.GestorSeson;
import co.edu.uac.msusuarioskyc.modelo.Usuario;
import co.edu.uac.msusuarioskyc.utilidades.UtilidadesHttp;
import co.edu.uac.msusuarioskyc.vista.VistaRespuestaJson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class ControladorApiUsuarios implements HttpHandler {
    private final GestorSeson gestor = new GestorSeson();

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if (UtilidadesHttp.manejarPreflight(ex)) return;
        UtilidadesHttp.aplicarCors(ex);

        String path = ex.getRequestURI().getPath();
        String ruta = path.startsWith("/api/") ? path.substring("/api/".length()) : path;
        String cuerpo = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        Map<String, String> p = UtilidadesHttp.parsearForm(cuerpo);
        String token = UtilidadesHttp.leerToken(ex);

        try {
            switch (ruta) {
                case "login" -> {
                    Map<String, Object> out = new HashMap<>();
                    String tk = gestor.login(p.getOrDefault("correo", ""), p.getOrDefault("clave", ""), out);
                    Usuario u = (Usuario) out.get("usuario");
                    ex.getResponseHeaders().add("Set-Cookie", "BANCO=" + tk + "; Path=/; HttpOnly; SameSite=LAX");
                    String json = "{\"token\":\"" + tk + "\",\"usuario\":" + usuarioJson(u) + ",\"usuarios\":" + usuariosJson() + "}";
                    VistaRespuestaJson.enviar(ex, 200, json);
                }
                case "registro" -> {
                    gestor.registrar(p.getOrDefault("nombre", ""), p.getOrDefault("correo", ""),
                        p.getOrDefault("clave", ""), p.getOrDefault("rol", "SOLICITANTE"), p.getOrDefault("documento", ""));
                    VistaRespuestaJson.enviar(ex, 200, "{\"mensaje\":\"Cuenta creada. Su identidad esta pendiente de validacion.\"}");
                }
                case "recuperar" -> {
                    String tk = gestor.generarTokenRecuperacion(p.getOrDefault("correo", ""));
                    VistaRespuestaJson.enviar(ex, 200, "{\"token\":\"" + tk + "\",\"mensaje\":\"Codigo de recuperacion valido por 10 minutos.\"}");
                }
                case "restablecer" -> {
                    gestor.restablecerClave(p.getOrDefault("token", ""), p.getOrDefault("clave", ""));
                    VistaRespuestaJson.enviar(ex, 200, "{\"mensaje\":\"Contrasena actualizada. Ya puede iniciar sesion.\"}");
                }
                case "logout" -> {
                    gestor.cerrarSesion(token);
                    VistaRespuestaJson.enviar(ex, 200, "{\"mensaje\":\"Sesion cerrada.\"}");
                }
                case "estado", "usuarios" -> {
                    Optional<Usuario> opt = gestor.validarSesion(token);
                    if (opt.isEmpty()) {
                        VistaRespuestaJson.enviar(ex, 401, "{\"error\":\"Sesion no valida o expirada.\"}");
                        return;
                    }
                    VistaRespuestaJson.enviar(ex, 200, "{\"usuario\":" + usuarioJson(opt.get()) + ",\"usuarios\":" + usuariosJson() + "}");
                }
                case "perfil" -> {
                    Usuario u = gestor.validarSesion(token).orElseThrow(() -> new IllegalArgumentException("Inicie sesion."));
                    gestor.actualizarPerfil(u, p.getOrDefault("nombre", ""), p.get("telefono"), p.get("documento"), p.get("clave"));
                    VistaRespuestaJson.enviar(ex, 200, "{\"mensaje\":\"Perfil guardado.\",\"usuario\":" + usuarioJson(u) + ",\"usuarios\":" + usuariosJson() + "}");
                }
                case "kyc" -> {
                    Usuario admin = gestor.validarSesion(token).orElseThrow(() -> new IllegalArgumentException("Inicie sesion."));
                    int idTarget = Integer.parseInt(p.getOrDefault("usuario", "0"));
                    gestor.actualizarKyc(idTarget, p.getOrDefault("estado", "Aprobado"));
                    VistaRespuestaJson.enviar(ex, 200, "{\"mensaje\":\"Estado KYC actualizado.\",\"usuario\":" + usuarioJson(admin) + ",\"usuarios\":" + usuariosJson() + "}");
                }
                default -> throw new IllegalArgumentException("Ruta desconocida en MS1: " + ruta);
            }
        } catch (IllegalArgumentException e) {
            VistaRespuestaJson.enviar(ex, 400, "{\"error\":\"" + UtilidadesHttp.escJson(e.getMessage()) + "\"}");
        } catch (Exception e) {
            VistaRespuestaJson.enviar(ex, 500, "{\"error\":\"" + UtilidadesHttp.escJson(e.toString()) + "\"}");
        }
    }

    private String usuariosJson() throws Exception {
        StringJoiner sj = new StringJoiner(",");
        for (Usuario u : gestor.listarUsuarios()) {
            sj.add(usuarioJson(u));
        }
        return "[" + sj + "]";
    }

    private String usuarioJson(Usuario u) {
        return "{\"id\":" + u.id
            + ",\"nombre\":\"" + UtilidadesHttp.escJson(u.nombre) + "\""
            + ",\"correo\":\"" + UtilidadesHttp.escJson(u.correo) + "\""
            + ",\"rol\":\"" + u.rol + "\""
            + ",\"telefono\":\"" + UtilidadesHttp.escJson(u.telefono) + "\""
            + ",\"documento\":\"" + UtilidadesHttp.escJson(u.documento) + "\""
            + ",\"kyc\":\"" + UtilidadesHttp.escJson(u.kyc) + "\""
            + ",\"saldo\":" + (u.saldoDisponible != null ? u.saldoDisponible : 0)
            + ",\"scoring\":" + String.format(Locale.ROOT, "%.1f", u.scoring()) + "}";
    }
}
