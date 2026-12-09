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
import pe.simco.aqua.entity.Inscripcion;

public interface InscripcionRepository extends JpaRepository<Inscripcion, String> {
    List<Inscripcion> findByEventoId(String eventoId);

    Optional<Inscripcion> findByParticipanteId(String participanteId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inscripcion i where i.id = :id")
    Optional<Inscripcion> bloquear(@Param("id") String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Inscripcion i where i.participanteId = :participanteId")
    Optional<Inscripcion> bloquearPorParticipante(@Param("participanteId") String participanteId);

    @Query("""
            select count(i) from Inscripcion i where i.eventoId = :eventoId and i.distanciaId = :distanciaId
              and i.modalidadId = :modalidadId and i.categoriaId = :categoriaId
              and i.estado in :estados and i.id <> :excluirId""")
    long contarOcupados(@Param("eventoId") String eventoId, @Param("distanciaId") String distanciaId,
            @Param("modalidadId") String modalidadId, @Param("categoriaId") String categoriaId,
            @Param("estados") Collection<EstadoInscripcion> estados, @Param("excluirId") String excluirId);
}
