package co.edu.uac.bancodiario.app;

import co.edu.uac.bancodiario.persistencia.Repositorio;
import co.edu.uac.bancodiario.servicio.BancoServicio;
import co.edu.uac.bancodiario.web.ServidorWeb;

import java.awt.Desktop;
import java.net.URI;
import java.nio.file.Path;

/**
 * Punto de arranque del prototipo por capas. Construye la cadena persistencia
 * -> servicio -> presentacion web y deja la interfaz disponible en el navegador
 * via localhost.
 */
public final class Main {

    private static final int PUERTO_PREFERIDO = 8080;

    public static void main(String[] args) throws Exception {
        // Capa de persistencia + capa de servicio, compartidas por todas las peticiones.
        Path datos = Path.of(System.getProperty("user.home"), ".banco-diario", "datos.bin");
        BancoServicio banco = new BancoServicio(new Repositorio(datos));

        // Capa de presentacion web (puerto 8080 o el primero libre siguiente).
        int puerto = PUERTO_PREFERIDO;
        if (args.length > 0) {
            try {
                puerto = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                /* usa el 8080 */ }
        }
        String url = ServidorWeb.iniciar(banco, puerto);

        System.out.println("==========================================");
        System.out.println("  Banco Diario - Plataforma P2P");
        System.out.println("  Interfaz : " + url);
        System.out.println("  Datos     : " + datos);
        System.out.println("  Detener   : Ctrl + C en esta consola");
        System.out.println("==========================================");

        abrirNavegador(url);
        Thread.currentThread().join(); // Mantiene vivo el proceso del servidor.
    }

    /**
     * Abre la URL en el navegador predeterminado; si falla, indica la URL para
     * copiar.
     */
    private static void abrirNavegador(String url) {
        try {
            if (!Boolean.getBoolean("java.awt.headless")
                    && Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(url));
                return;
            }
        } catch (Exception ignorada) {
            // Se intenta el plan B con comandos del sistema operativo.
        }
        try {
            String so = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT);
            if (so.contains("win")) {
                Runtime.getRuntime().exec(new String[]{"cmd", "/c", "start", "", url});
            } else if (so.contains("mac")) {
                Runtime.getRuntime().exec(new String[]{"open", url});
            } else {
                Runtime.getRuntime().exec(new String[]{"xdg-open", url});
            }
        } catch (Exception e) {
            System.out.println("Abra manualmente en su navegador: " + url);
        }
    }
}
