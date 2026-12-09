package pe.simco.aqua.service;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.simco.aqua.domain.EstadoInscripcion;
import pe.simco.aqua.repository.CorreoEnviadoRepository;
import pe.simco.aqua.repository.InscripcionRepository;

/** Como en el mock: cada aprobada de la semilla ya tiene su correo (no se envía por SMTP). */
@Component
@Profile({"dev", "test"})
public class SemillaCorreos implements ApplicationRunner {
    private final InscripcionRepository inscripciones;
    private final CorreoEnviadoRepository correos;
    private final InscripcionVista vista;
    private final CorreoService servicio;

    public SemillaCorreos(InscripcionRepository inscripciones, CorreoEnviadoRepository correos,
            InscripcionVista vista, CorreoService servicio) {
        this.inscripciones = inscripciones;
        this.correos = correos;
        this.vista = vista;
        this.servicio = servicio;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        inscripciones.findAll().stream()
                .filter(i -> i.getEstado() == EstadoInscripcion.APROBADA && !correos.existsByInscripcionId(i.getId()))
                .forEach(i -> servicio.registrar(vista.detalle(i),
                        i.getFechaRevision() != null ? i.getFechaRevision() : i.getFechaInscripcion(), "ENVIADO"));
    }
}
