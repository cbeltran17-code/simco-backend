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
import pe.simco.aqua.entity.Asignacion;

public interface AsignacionRepository extends JpaRepository<Asignacion, String> {
    List<Asignacion> findByEventoIdAndActivaTrue(String eventoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Asignacion a where a.id = :id")
    Optional<Asignacion> bloquear(@Param("id") String id);

    boolean existsByParticipanteIdAndActivaTrue(String participanteId);

    boolean existsByDispositivoIdAndActivaTrue(String dispositivoId);
}
