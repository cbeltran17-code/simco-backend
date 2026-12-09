package pe.simco.aqua.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pe.simco.aqua.domain.EstadoInscripcion;

@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
public class Usuario {
    @Id
    private String id;
    private String nombre;
    private String email;
    private String passwordHash;
    private String rol;
    private boolean activo;
}
