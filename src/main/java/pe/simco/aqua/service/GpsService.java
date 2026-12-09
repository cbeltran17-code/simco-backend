package pe.simco.aqua.service;

import static pe.simco.aqua.exception.CodigoError.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.simco.aqua.domain.OrdenEspanol;
import pe.simco.aqua.dto.*;
import pe.simco.aqua.entity.*;
import pe.simco.aqua.exception.ApiException;
import pe.simco.aqua.mapper.Mapper;
import pe.simco.aqua.repository.*;

@Service
@Transactional
public class GpsService {
    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private final EventoService eventos;
    private final DispositivoGpsRepository dispositivos;
    private final AsignacionRepository asignaciones;
    private final ParticipanteRepository participantes;
    private final InscripcionRepository inscripciones;

    public GpsService(EventoService eventos, DispositivoGpsRepository dispositivos,
            AsignacionRepository asignaciones, ParticipanteRepository participantes,
            InscripcionRepository inscripciones) {
        this.eventos = eventos;
        this.dispositivos = dispositivos;
        this.asignaciones = asignaciones;
        this.participantes = participantes;
        this.inscripciones = inscripciones;
    }

    @Transactional(readOnly = true)
    public List<DispositivoGpsDto> dispositivos() {
        return dispositivos.findByEventoIdOrderByCodigo(eventos.vigente().getId()).stream().map(Mapper::dto).toList();
    }

    @Transactional(readOnly = true)
    public List<CandidatoGpsDto> candidatos() {
        String eventoId = eventos.vigente().getId();
        var porId = participantes.findByEventoId(eventoId).stream()
                .collect(Collectors.toMap(Participante::getId, Function.identity()));
        var activas = asignaciones.findByEventoIdAndActivaTrue(eventoId).stream()
                .collect(Collectors.toMap(Asignacion::getParticipanteId, Function.identity()));
        var gps = dispositivos.findByEventoIdOrderByCodigo(eventoId).stream()
                .collect(Collectors.toMap(DispositivoGps::getId, Function.identity()));
        return inscripciones.findByEventoId(eventoId).stream()
                .sorted(Comparator.<Inscripcion, String>comparing(
                                i -> porId.get(i.getParticipanteId()).getApellidos(), OrdenEspanol.INSTANCIA)
                        .thenComparing(i -> porId.get(i.getParticipanteId()).getNombres(), OrdenEspanol.INSTANCIA))
                .map(i -> {
                    Asignacion a = activas.get(i.getParticipanteId());
                    String motivo = i.getEstado().motivoPagoNoConfirmado(i.getMotivoRechazo());
                    return new CandidatoGpsDto(Mapper.dto(porId.get(i.getParticipanteId())), i.getNumeroInscripcion(),
                            i.getEstado(), motivo == null, motivo, Mapper.dto(a),
                            a == null ? null : Mapper.dto(gps.get(a.getDispositivoId())));
                })
                .toList();
    }

    /** Orden del §3.8: pago, participante ocupado, dispositivo ocupado, dispositivo no disponible. */
    public AsignacionDto asignar(String participanteId, String dispositivoId) {
        participantes.findById(participanteId)
                .orElseThrow(() -> ApiException.noEncontrado("Participante no encontrado."));
        var inscripcion = inscripciones.bloquearPorParticipante(participanteId);
        DispositivoGps dispositivo = dispositivos.bloquear(dispositivoId)
                .orElseThrow(() -> ApiException.noEncontrado("Dispositivo no encontrado."));

        String motivo = inscripcion
                .map(i -> i.getEstado().motivoPagoNoConfirmado(i.getMotivoRechazo()))
                .orElse("Sin inscripción en el evento.");
        if (motivo != null) {
            throw new ApiException(PAGO_NO_CONFIRMADO, "No se puede asignar GPS: " + motivo, "participanteId");
        }
        if (asignaciones.existsByParticipanteIdAndActivaTrue(participanteId)) {
            throw new ApiException(GPS_PARTICIPANTE_YA_ASIGNADO,
                    "Este participante ya tiene un dispositivo GPS asignado.", "participanteId");
        }
        if (asignaciones.existsByDispositivoIdAndActivaTrue(dispositivoId)) {
            throw new ApiException(GPS_DISPOSITIVO_YA_ASIGNADO,
                    "Este dispositivo GPS ya está asignado a otro participante.", "dispositivoId");
        }
        if (!"DISPONIBLE".equals(dispositivo.getEstado())) {
            throw new ApiException(GPS_NO_DISPONIBLE, "El dispositivo no está disponible.", "dispositivoId");
        }
        Asignacion a = new Asignacion();
        a.setId(Ids.nuevo("a"));
        a.setEventoId(dispositivo.getEventoId());
        a.setParticipanteId(participanteId);
        a.setDispositivoId(dispositivoId);
        a.setFechaAsignacion(LocalDate.now(LIMA));
        a.setActiva(true);
        asignaciones.saveAndFlush(a);
        dispositivo.setEstado("ASIGNADO");
        return Mapper.dto(a);
    }

    public void liberar(String asignacionId) {
        Asignacion a = asignaciones.bloquear(asignacionId)
                .filter(Asignacion::isActiva)
                .orElseThrow(() -> ApiException.noEncontrado("Asignación no encontrada."));
        DispositivoGps dispositivo = dispositivos.bloquear(a.getDispositivoId()).orElseThrow();
        a.setActiva(false);
        dispositivo.setEstado("DISPONIBLE");
    }
}
