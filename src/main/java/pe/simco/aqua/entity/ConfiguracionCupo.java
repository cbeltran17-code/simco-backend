package pe.simco.aqua.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.simco.aqua.domain.EstadoInscripcion;

@Entity
@Table(name = "configuracion_cupos")
@Getter
@Setter
@NoArgsConstructor
public class ConfiguracionCupo {
    @Id
    private String id;
    private String eventoId;
    private String distanciaId;
    private String modalidadId;
    private String categoriaId;
    private int cupoMaximo;
}
