package co.edu.uac.bancodiario.web;

import co.edu.uac.bancodiario.servicio.BancoServicio;
import com.sun.net.httpserver.HttpServer;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Servidor HTTP embebido (incluido en el JDK, sin dependencias externas).
 * Publica la interfaz web en localhost y la API JSON que consume el navegador.
 */
public final class ServidorWeb {

    private ServidorWeb() {
    }

    /**
     * Busca un puerto libre a partir del preferido y levanta el servidor.
     * Devuelve la URL donde quedo disponible la aplicacion.
     */
    public static String iniciar(BancoServicio banco, int preferido) throws Exception {
        HttpServer servidor = null;
        int puerto = -1;
        for (int p = preferido; p < preferido + 20; p++) {
            try {
                servidor = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), p), 0);
                puerto = p;
                break;
            } catch (Exception puertoOcupado) {
                // Se intenta con el siguiente puerto.
            }
        }
        if (servidor == null) {
            throw new IllegalStateException("No hay puertos disponibles desde " + preferido + ".");
        }
        ExecutorService hilos = Executors.newFixedThreadPool(6, r -> {
            Thread t = new Thread(r, "banco-web");
            t.setDaemon(false);
            return t;
        });
        servidor.setExecutor(hilos);
        servidor.createContext("/api/", new ApiBanco(banco));
        servidor.createContext("/", new Estaticos());
        servidor.start();
        return "http://localhost:" + puerto;
    }
}
