package co.edu.uac.mssoporte.db;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;

public final class MongoConnectionSingleton {
    private static volatile MongoConnectionSingleton instancia;
    private final MongoClient client;

    
    private static String cfg(String k, String def) {
        try (java.io.InputStream in = new java.io.FileInputStream("config.properties")) {
            java.util.Properties p = new java.util.Properties();
            p.load(in);
            return p.getProperty(k, def);
        } catch (Exception e) {
            return System.getenv().getOrDefault(k.toUpperCase().replace('.', '_'), def);
        }
    }

    private MongoConnectionSingleton() {
        this.client = MongoClients.create(cfg("mongo.uri", "mongodb://localhost:27017"));
    }

    public static MongoConnectionSingleton get() {
        if (instancia == null) {
            synchronized (MongoConnectionSingleton.class) {
                if (instancia == null) instancia = new MongoConnectionSingleton();
            }
        }
        return instancia;
    }

    public MongoDatabase database() {
        return client.getDatabase(cfg("mongo.db", "bd_soporte"));
    }
}
