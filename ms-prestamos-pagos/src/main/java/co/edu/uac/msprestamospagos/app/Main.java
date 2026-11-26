package co.edu.uac.msprestamospagos.app;

import co.edu.uac.msprestamospagos.controller.ControladorApiPrestamos;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) throws Exception {
        int puerto = args.length > 0 ? Integer.parseInt(args[0]) : 8082;
        HttpServer server = HttpServer.create(new InetSocketAddress(puerto), 0);
        server.createContext("/api/", new ControladorApiPrestamos());
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
        System.out.println("ms-prestamos-pagos escuchando en http://localhost:" + puerto);
    }
}
