package pe.simco.aqua.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.simco.aqua.domain.EstadoInscripcion;

@Entity
@Table(name = "modalidades")
@Getter
@Setter
@NoArgsConstructor
public class Modalidad {
    @Id
    private String id;
    private String eventoId;
    private String nombre;
    private String descripcion;
    private int orden;
}
