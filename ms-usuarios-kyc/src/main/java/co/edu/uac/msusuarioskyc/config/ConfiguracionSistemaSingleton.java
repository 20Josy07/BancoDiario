package co.edu.uac.msusuarioskyc.config;

public final class ConfiguracionSistemaSingleton {
    public final boolean demoMode;
    public final int puertoDefault;
    public final String hostDefault;
    public final String adminCorreoDefault;
    public final String adminClaveDefault;

    private ConfiguracionSistemaSingleton() {
        this.demoMode = Boolean.getBoolean("banco.demo");
        this.puertoDefault = Integer.getInteger("banco.puerto", 8081);
        this.hostDefault = System.getProperty("banco.host", "localhost");
        this.adminCorreoDefault = "admin@banco.test";
        this.adminClaveDefault = "Demo1234";
    }

    private static volatile ConfiguracionSistemaSingleton instance;

    public static ConfiguracionSistemaSingleton get() {
        if (instance == null) synchronized (ConfiguracionSistemaSingleton.class) {
            if (instance == null) instance = new ConfiguracionSistemaSingleton();
        }
        return instance;
    }
}
