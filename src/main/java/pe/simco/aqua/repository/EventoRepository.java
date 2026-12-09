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
import pe.simco.aqua.entity.Evento;

public interface EventoRepository extends JpaRepository<Evento, String> {
    Optional<Evento> findByActivoTrue();

    /** El UPDATE bloquea la fila hasta el commit: dos altas no obtienen el mismo número. */
    @Modifying
    @Query(value = "update eventos set ultimo_numero = ultimo_numero + 1 where id = :id", nativeQuery = true)
    void avanzarNumero(@Param("id") String id);

    @Query(value = "select ultimo_numero from eventos where id = :id", nativeQuery = true)
    int ultimoNumero(@Param("id") String id);
}
