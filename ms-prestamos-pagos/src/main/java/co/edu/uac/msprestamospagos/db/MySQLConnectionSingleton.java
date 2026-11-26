package co.edu.uac.msprestamospagos.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class MySQLConnectionSingleton {
    private static volatile MySQLConnectionSingleton instancia;
    private static final String URL = "jdbc:mysql://" + cfg("mysql.host", "localhost") + ":" + cfg("mysql.port", "3306") + "/bd_prestamo?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Bogota";
    private static final String USER = cfg("mysql.user", "root");
    private static final String PASS = cfg("mysql.password", "12345678");

    
    private static String cfg(String k, String def) {
        try (java.io.InputStream in = new java.io.FileInputStream("config.properties")) {
            java.util.Properties p = new java.util.Properties();
            p.load(in);
            return p.getProperty(k, def);
        } catch (Exception e) {
            return System.getenv().getOrDefault(k.toUpperCase().replace('.', '_'), def);
        }
    }

    private MySQLConnectionSingleton() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("Driver MySQL no encontrado", e);
        }
    }

    public static MySQLConnectionSingleton get() {
        if (instancia == null) {
            synchronized (MySQLConnectionSingleton.class) {
                if (instancia == null) instancia = new MySQLConnectionSingleton();
            }
        }
        return instancia;
    }

    public Connection conectar() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }
}
