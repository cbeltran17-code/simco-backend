package pe.simco.aqua.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.simco.aqua.domain.EstadoInscripcion;

@Entity
@Table(name = "inscripciones")
@Getter
@Setter
@NoArgsConstructor
public class Inscripcion {
    @Id
    private String id;
    private String eventoId;
    private String numeroInscripcion;
    private String participanteId;
    private String distanciaId;
    private String modalidadId;
    private String categoriaId;
    @Enumerated(EnumType.STRING)
    private EstadoInscripcion estado;
    private String motivoRechazo;
    private Instant fechaInscripcion;
    private Instant fechaRevision;
    private String revisadoPorId;
}
