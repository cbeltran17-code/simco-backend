package pe.simco.aqua.dto;

import java.util.Map;
import pe.simco.aqua.domain.EstadoInscripcion;

public record DashboardStatsDto(int totalParticipantes, Map<EstadoInscripcion, Integer> inscripcionesPorEstado,
        int dispositivosAsignados, int dispositivosDisponibles, int dispositivosMantenimiento,
        int aprobadosConGps, int aprobadosSinGps, int cuposOcupados, int cuposTotales) { }
