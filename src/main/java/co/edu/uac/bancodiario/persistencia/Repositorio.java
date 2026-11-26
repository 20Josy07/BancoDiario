package co.edu.uac.bancodiario.persistencia;

import co.edu.uac.bancodiario.modelo.Datos;
import java.nio.file.*;
import java.io.*;

public class Repositorio {

    private final Path archivo;

    public Repositorio(Path p) {
        archivo = p;
    }

    public Datos cargar() {
        if (!Files.exists(archivo)) {
            return new Datos();
        }
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(archivo))) {
            return (Datos) in.readObject();
        } catch (Exception e) {
            throw new IllegalStateException("No se pudieron leer los datos. Conserve el archivo y revise la guía.", e);
        }
    }

    public void guardar(Datos d) {
        try {
            Files.createDirectories(archivo.toAbsolutePath().getParent());
            Path tmp = Files.createTempFile(archivo.toAbsolutePath().getParent(), "banco", ".tmp");
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(tmp))) {
                out.writeObject(d);
            }
            try {
                Files.move(tmp, archivo, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, archivo, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar. Revise permisos y espacio.", e);
        }
    }
}
