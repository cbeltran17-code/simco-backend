package pe.simco.aqua.repository;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pe.simco.aqua.domain.EstadoInscripcion;
import pe.simco.aqua.entity.CorreoEnviado;

public interface CorreoEnviadoRepository extends JpaRepository<CorreoEnviado, String> {
    List<CorreoEnviado> findByEventoIdOrderByFechaEnvioDesc(String eventoId);

    List<CorreoEnviado> findByInscripcionIdOrderByFechaEnvioDesc(String inscripcionId);

    List<CorreoEnviado> findByEstadoAndIntentosLessThanAndFechaEnvioBefore(String estado, int intentos, Instant limite);

    boolean existsByInscripcionId(String inscripcionId);
}
