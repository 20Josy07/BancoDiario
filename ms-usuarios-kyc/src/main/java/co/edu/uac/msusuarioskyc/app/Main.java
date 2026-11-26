package co.edu.uac.msusuarioskyc.app;

import co.edu.uac.msusuarioskyc.controller.ControladorApiUsuarios;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

public class Main {
    public static void main(String[] args) throws Exception {
        int puerto = args.length > 0 ? Integer.parseInt(args[0]) : 8081;
        HttpServer server = HttpServer.create(new InetSocketAddress(puerto), 0);
        server.createContext("/api/", new ControladorApiUsuarios());
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
        System.out.println("ms-usuarios-kyc escuchando en http://localhost:" + puerto);
    }
}
