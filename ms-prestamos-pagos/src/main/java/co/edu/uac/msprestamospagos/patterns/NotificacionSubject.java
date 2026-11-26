package co.edu.uac.msprestamospagos.patterns;

import java.util.ArrayList;
import java.util.List;

public final class NotificacionSubject {
    private static final NotificacionSubject INSTANCIA = new NotificacionSubject();
    private final List<ObservadorNotificacion> observadores = new ArrayList<>();

    private NotificacionSubject() {
        observadores.add((u, msg) -> System.out.println("[EVENTO MS2 -> Usuario " + u + "] " + msg));
    }

    public static NotificacionSubject get() { return INSTANCIA; }
    public void suscribir(ObservadorNotificacion o) { observadores.add(o); }
    public void notificar(int usuarioId, String mensaje) {
        for (ObservadorNotificacion o : observadores) o.alNotificar(usuarioId, mensaje);
    }
}
