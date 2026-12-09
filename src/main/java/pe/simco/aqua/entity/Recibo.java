package pe.simco.aqua.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.simco.aqua.domain.EstadoInscripcion;

@Entity
@Table(name = "recibos")
@Getter
@Setter
@NoArgsConstructor
public class Recibo {
    @Id
    private String id;
    private String eventoId;
    private String inscripcionId;
    private String nombreArchivo;
    private String tipoMime;
    private long tamanoBytes;
    private String clave;
    private Instant fechaCarga;
}
