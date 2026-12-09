package pe.simco.aqua.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.simco.aqua.domain.EstadoInscripcion;

@Entity
@Table(name = "asignaciones")
@Getter
@Setter
@NoArgsConstructor
public class Asignacion {
    @Id
    private String id;
    private String eventoId;
    private String participanteId;
    private String dispositivoId;
    private LocalDate fechaAsignacion;
    private boolean activa;
}
