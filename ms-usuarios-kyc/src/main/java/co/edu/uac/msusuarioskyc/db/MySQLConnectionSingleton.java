package co.edu.uac.msusuarioskyc.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class MySQLConnectionSingleton {
    private static final MySQLConnectionSingleton INSTANCE = new MySQLConnectionSingleton();
    private Connection connection;
    private boolean demoMode;

    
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
        this.demoMode = Boolean.getBoolean("banco.demo") || !esDriverDisponible();
        if (!demoMode) conectar();
    }

    private boolean esDriverDisponible() {
        try { Class.forName("com.mysql.cj.jdbc.Driver"); return true; }
        catch (ClassNotFoundException e) { return false; }
    }

    private void conectar() {
        try {
            String url = System.getProperty("banco.datasource.url",
                "jdbc:mysql://localhost:3306/bd_usuario?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Bogota");
            String user = System.getProperty("banco.datasource.user", "root");
            String pass = System.getProperty("banco.datasource.password", "");
            connection = DriverManager.getConnection(url, user, pass);
        } catch (SQLException e) { demoMode = true; }
    }

    public static MySQLConnectionSingleton get() { return INSTANCE; }

    public Connection getConnection() throws SQLException {
        if (demoMode || connection == null || connection.isClosed())
            throw new SQLException("Usando modo simulación. Configure JDBC o use --Dbanco.demo");
        return connection;
    }

    public boolean esDemo() { return demoMode; }
}
