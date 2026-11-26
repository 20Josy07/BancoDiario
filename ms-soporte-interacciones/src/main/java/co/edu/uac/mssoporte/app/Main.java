package co.edu.uac.mssoporte.app;

import co.edu.uac.mssoporte.controller.ControladorApiSoporte;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) throws Exception {
        int puerto = args.length > 0 ? Integer.parseInt(args[0]) : 8083;
        HttpServer server = HttpServer.create(new InetSocketAddress(puerto), 0);
        server.createContext("/api/", new ControladorApiSoporte());
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
        System.out.println("ms-soporte-interacciones escuchando en http://localhost:" + puerto);
    }
}
