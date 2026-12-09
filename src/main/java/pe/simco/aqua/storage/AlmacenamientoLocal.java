package pe.simco.aqua.storage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import pe.simco.aqua.config.SimcoProperties;

@Component
public class AlmacenamientoLocal implements AlmacenamientoArchivos {
    /** Clave del recibo de ejemplo de la semilla. */
    private static final String DEMO = "demo/recibo-demo.svg";

    private final Path carpeta;

    public AlmacenamientoLocal(SimcoProperties props) {
        this.carpeta = Path.of(props.recibos().carpeta()).toAbsolutePath().normalize();
    }

    @Override
    public String guardar(byte[] contenido, String extension) {
        String clave = UUID.randomUUID() + "." + extension;
        try {
            Files.createDirectories(carpeta);
            Files.write(ruta(clave), contenido);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return clave;
    }

    @Override
    public byte[] leer(String clave) {
        try {
            if (DEMO.equals(clave)) {
                return new ClassPathResource("seed/recibo-demo.svg").getContentAsByteArray();
            }
            return Files.readAllBytes(ruta(clave));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void eliminar(String clave) {
        if (DEMO.equals(clave)) return;
        try {
            Files.deleteIfExists(ruta(clave));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Path ruta(String clave) {
        Path destino = carpeta.resolve(clave).normalize();
        if (!destino.startsWith(carpeta)) throw new IllegalArgumentException("Clave de archivo inválida");
        return destino;
    }
}
