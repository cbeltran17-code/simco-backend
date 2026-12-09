package pe.simco.aqua.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.simco.aqua.domain.EstadoInscripcion;

@Entity
@Table(name = "clubes")
@Getter
@Setter
@NoArgsConstructor
public class Club {
    @Id
    private String id;
    private String eventoId;
    private String nombre;
    private String nombreNormalizado;
}
