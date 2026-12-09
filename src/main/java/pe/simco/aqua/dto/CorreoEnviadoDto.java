package pe.simco.aqua.dto;

import java.time.Instant;

public record CorreoEnviadoDto(String id, String inscripcionId, String destinatario, String asunto, String cuerpo,
                               Instant fechaEnvio) { }
