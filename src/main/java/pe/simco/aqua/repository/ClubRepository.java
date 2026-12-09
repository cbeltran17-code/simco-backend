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
import pe.simco.aqua.entity.Club;

public interface ClubRepository extends JpaRepository<Club, String> {
    List<Club> findByEventoId(String eventoId);

    Optional<Club> findByEventoIdAndNombreNormalizado(String eventoId, String nombreNormalizado);

    @Modifying
    @Query(value = """
            insert into clubes (id, evento_id, nombre, nombre_normalizado)
            values (:id, :eventoId, :nombre, :normalizado)
            on conflict (evento_id, nombre_normalizado) do nothing""", nativeQuery = true)
    void insertarSiNoExiste(@Param("id") String id, @Param("eventoId") String eventoId,
            @Param("nombre") String nombre, @Param("normalizado") String normalizado);
}
