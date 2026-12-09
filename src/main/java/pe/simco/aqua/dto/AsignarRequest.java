package pe.simco.aqua.dto;

import jakarta.validation.constraints.NotBlank;

public record AsignarRequest(
        @NotBlank(message = "Selecciona un participante.") String participanteId,
        @NotBlank(message = "Selecciona un dispositivo.") String dispositivoId) { }
