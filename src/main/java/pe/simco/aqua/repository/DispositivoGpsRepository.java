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
import pe.simco.aqua.entity.DispositivoGps;

public interface DispositivoGpsRepository extends JpaRepository<DispositivoGps, String> {
    List<DispositivoGps> findByEventoIdOrderByCodigo(String eventoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from DispositivoGps d where d.id = :id")
    Optional<DispositivoGps> bloquear(@Param("id") String id);
}
