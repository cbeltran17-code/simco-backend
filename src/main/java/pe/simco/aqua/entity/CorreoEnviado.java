package pe.simco.aqua.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.simco.aqua.domain.EstadoInscripcion;

@Entity
@Table(name = "correos_enviados")
@Getter
@Setter
@NoArgsConstructor
public class CorreoEnviado {
    @Id
    private String id;
    private String eventoId;
    private String inscripcionId;
    private String destinatario;
    private String asunto;
    private String cuerpo;
    private Instant fechaEnvio;
    private String estado;
    private int intentos;
}
