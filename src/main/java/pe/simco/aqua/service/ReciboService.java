package pe.simco.aqua.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import pe.simco.aqua.domain.ReglasRecibo;
import pe.simco.aqua.entity.Inscripcion;
import pe.simco.aqua.entity.Recibo;
import pe.simco.aqua.exception.ApiException;
import pe.simco.aqua.exception.CodigoError;
import pe.simco.aqua.repository.ReciboRepository;
import pe.simco.aqua.storage.AlmacenamientoArchivos;
import pe.simco.aqua.storage.FirmaUrl;

@Service
public class ReciboService {
    public record Archivo(String nombre, String tipo, byte[] contenido) { }

    private final ReciboRepository recibos;
    private final AlmacenamientoArchivos almacenamiento;
    private final FirmaUrl firma;

    public ReciboService(ReciboRepository recibos, AlmacenamientoArchivos almacenamiento, FirmaUrl firma) {
        this.recibos = recibos;
        this.almacenamiento = almacenamiento;
        this.firma = firma;
    }

    /** Valida por contenido (magic bytes), no por extensión ni Content-Type declarado. */
    public Archivo validar(MultipartFile file) {
        try {
            byte[] contenido = file.getBytes();
            String tipo = contenido.length == 0 ? file.getContentType() : ReglasRecibo.detectarTipo(contenido);
            var error = ReglasRecibo.validar(tipo, contenido.length);
            if (error != null) {
                throw new ApiException(CodigoError.valueOf(error.name()), ReglasRecibo.mensaje(error), "recibo");
            }
            return new Archivo(nombreSeguro(file.getOriginalFilename()), tipo, contenido);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Si la transacción falla se borra el archivo nuevo; si confirma, se borra el reemplazado. */
    public void guardar(Inscripcion ins, Archivo archivo) {
        String extension = switch (archivo.tipo()) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> "pdf";
        };
        Recibo recibo = recibos.findByInscripcionId(ins.getId()).orElseGet(() -> {
            Recibo r = new Recibo();
            r.setId(Ids.nuevo("r"));
            r.setEventoId(ins.getEventoId());
            r.setInscripcionId(ins.getId());
            return r;
        });
        String anterior = recibo.getClave();
        String clave = almacenamiento.guardar(archivo.contenido(), extension);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int estado) {
                if (estado != STATUS_COMMITTED) almacenamiento.eliminar(clave);
                else if (anterior != null) almacenamiento.eliminar(anterior);
            }
        });
        recibo.setNombreArchivo(archivo.nombre());
        recibo.setTipoMime(archivo.tipo());
        recibo.setTamanoBytes(archivo.contenido().length);
        recibo.setClave(clave);
        recibo.setFechaCarga(Instant.now());
        recibos.save(recibo);
    }

    public record Descarga(String nombre, String tipo, byte[] contenido) { }

    public Descarga descargar(String inscripcionId, long expira, String firmaRecibida) {
        Recibo r = recibos.findByInscripcionId(inscripcionId)
                .filter(x -> firma.valida(inscripcionId, x.getClave(), expira, firmaRecibida))
                .orElseThrow(() -> ApiException.noEncontrado("El enlace del recibo no es válido o expiró."));
        return new Descarga(r.getNombreArchivo(), r.getTipoMime(), almacenamiento.leer(r.getClave()));
    }

    private static String nombreSeguro(String original) {
        String nombre = original == null ? "" : original.replaceAll(".*[/\\\\]", "").replaceAll("\\p{Cntrl}", "");
        if (nombre.isBlank()) return "recibo";
        return nombre.length() > 200 ? nombre.substring(nombre.length() - 200) : nombre;
    }
}
