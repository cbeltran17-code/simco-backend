package pe.simco.aqua.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.simco.aqua.domain.EstadoInscripcion;

@Entity
@Table(name = "dispositivos_gps")
@Getter
@Setter
@NoArgsConstructor
public class DispositivoGps {
    @Id
    private String id;
    private String eventoId;
    private String codigo;
    private String modelo;
    private int bateria;
    private String estado;
}
