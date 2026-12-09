package pe.simco.aqua.service;

import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.simco.aqua.domain.EstadoInscripcion;
import pe.simco.aqua.dto.CupoEstadoDto;
import pe.simco.aqua.dto.DashboardStatsDto;
import pe.simco.aqua.entity.Asignacion;
import pe.simco.aqua.entity.DispositivoGps;
import pe.simco.aqua.repository.*;

@Service
@Transactional(readOnly = true)
public class DashboardService {
    private final EventoService eventos;
    private final InscripcionRepository inscripciones;
    private final ParticipanteRepository participantes;
    private final DispositivoGpsRepository dispositivos;
    private final AsignacionRepository asignaciones;
    private final CatalogoService catalogos;

    public DashboardService(EventoService eventos, InscripcionRepository inscripciones,
            ParticipanteRepository participantes, DispositivoGpsRepository dispositivos,
            AsignacionRepository asignaciones, CatalogoService catalogos) {
        this.eventos = eventos;
        this.inscripciones = inscripciones;
        this.participantes = participantes;
        this.dispositivos = dispositivos;
        this.asignaciones = asignaciones;
        this.catalogos = catalogos;
    }

    public DashboardStatsDto resumen() {
        String eventoId = eventos.vigente().getId();
        var todas = inscripciones.findByEventoId(eventoId);
        Map<EstadoInscripcion, Integer> porEstado = new EnumMap<>(EstadoInscripcion.class);
        for (var estado : EstadoInscripcion.values()) porEstado.put(estado, 0);
        todas.forEach(i -> porEstado.merge(i.getEstado(), 1, Integer::sum));

        var conGps = asignaciones.findByEventoIdAndActivaTrue(eventoId).stream()
                .map(Asignacion::getParticipanteId).collect(Collectors.toSet());
        int aprobadosConGps = (int) todas.stream()
                .filter(i -> i.getEstado() == EstadoInscripcion.APROBADA && conGps.contains(i.getParticipanteId()))
                .count();
        var gps = dispositivos.findByEventoIdOrderByCodigo(eventoId).stream()
                .collect(Collectors.groupingBy(DispositivoGps::getEstado, Collectors.summingInt(d -> 1)));
        var cupos = catalogos.estadoCupos();

        return new DashboardStatsDto(participantes.findByEventoId(eventoId).size(), porEstado,
                gps.getOrDefault("ASIGNADO", 0), gps.getOrDefault("DISPONIBLE", 0),
                gps.getOrDefault("MANTENIMIENTO", 0), aprobadosConGps,
                porEstado.get(EstadoInscripcion.APROBADA) - aprobadosConGps,
                cupos.stream().mapToInt(CupoEstadoDto::ocupados).sum(),
                cupos.stream().mapToInt(CupoEstadoDto::cupoMaximo).sum());
    }
}
