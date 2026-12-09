package pe.simco.aqua.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.simco.aqua.domain.EstadoInscripcion;

@Entity
@Table(name = "eventos")
@Getter
@Setter
@NoArgsConstructor
public class Evento {
    @Id
    private String id;
    private String nombre;
    private LocalDate fecha;
    private String lugar;
    private String descripcion;
    private int edadMinima;
    private boolean activo;
    private String prefijoNumero;
    private int ultimoNumero;
}
