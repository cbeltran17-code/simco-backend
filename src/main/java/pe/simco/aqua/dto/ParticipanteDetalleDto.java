package pe.simco.aqua.dto;

import java.time.LocalDate;
import pe.simco.aqua.domain.EstadoInscripcion;

public record ParticipanteDetalleDto(String id, String dni, String nombres, String apellidos,
        LocalDate fechaNacimiento, String genero, String email, String telefono, String clubId, String tallaCamiseta,
        String nacionalidad, ClubDto club, Resumen inscripcion) {

    public record Resumen(String id, String numeroInscripcion, EstadoInscripcion estado, DistanciaDto distancia,
                          ModalidadDto modalidad, CategoriaDto categoria) { }
}
