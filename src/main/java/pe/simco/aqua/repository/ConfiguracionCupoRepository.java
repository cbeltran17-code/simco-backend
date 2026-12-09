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
import pe.simco.aqua.entity.ConfiguracionCupo;

public interface ConfiguracionCupoRepository extends JpaRepository<ConfiguracionCupo, String> {
    List<ConfiguracionCupo> findByEventoId(String eventoId);

    /** SELECT ... FOR UPDATE: serializa a quienes compiten por la misma combinación. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select c from ConfiguracionCupo c where c.eventoId = :eventoId and c.distanciaId = :distanciaId
              and c.modalidadId = :modalidadId and c.categoriaId = :categoriaId""")
    Optional<ConfiguracionCupo> bloquear(@Param("eventoId") String eventoId, @Param("distanciaId") String distanciaId,
            @Param("modalidadId") String modalidadId, @Param("categoriaId") String categoriaId);
}
