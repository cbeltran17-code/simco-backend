package pe.simco.aqua.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pe.simco.aqua.domain.EstadoInscripcion;
import pe.simco.aqua.entity.*;
import pe.simco.aqua.exception.ApiException;
import pe.simco.aqua.exception.CodigoError;
import pe.simco.aqua.repository.*;

@ExtendWith(MockitoExtension.class)
class GpsServiceTest {
    @Mock EventoService eventos;
    @Mock DispositivoGpsRepository dispositivos;
    @Mock AsignacionRepository asignaciones;
    @Mock ParticipanteRepository participantes;
    @Mock InscripcionRepository inscripciones;
    @InjectMocks GpsService servicio;

    private final Inscripcion inscripcion = new Inscripcion();
    private final DispositivoGps dispositivo = new DispositivoGps();

    @BeforeEach
    void preparar() {
        inscripcion.setEstado(EstadoInscripcion.APROBADA);
        dispositivo.setEstado("DISPONIBLE");
        when(participantes.findById("p")).thenReturn(Optional.of(new Participante()));
        when(inscripciones.bloquearPorParticipante("p")).thenReturn(Optional.of(inscripcion));
        when(dispositivos.bloquear("g")).thenReturn(Optional.of(dispositivo));
    }

    private CodigoError error() {
        return assertThrows(ApiException.class, () -> servicio.asignar("p", "g")).codigo();
    }

    @Test
    void sinPagoConfirmadoNoSeAsigna() {
        inscripcion.setEstado(EstadoInscripcion.EN_REVISION);
        assertEquals(CodigoError.PAGO_NO_CONFIRMADO, error());
        verify(asignaciones, never()).saveAndFlush(any());
    }

    @Test
    void participanteConGps() {
        when(asignaciones.existsByParticipanteIdAndActivaTrue("p")).thenReturn(true);
        assertEquals(CodigoError.GPS_PARTICIPANTE_YA_ASIGNADO, error());
    }

    @Test
    void dispositivoOcupado() {
        when(asignaciones.existsByDispositivoIdAndActivaTrue("g")).thenReturn(true);
        assertEquals(CodigoError.GPS_DISPOSITIVO_YA_ASIGNADO, error());
    }

    @Test
    void dispositivoEnMantenimiento() {
        dispositivo.setEstado("MANTENIMIENTO");
        assertEquals(CodigoError.GPS_NO_DISPONIBLE, error());
    }

    @Test
    void asignaYMarcaElDispositivo() {
        assertTrue(servicio.asignar("p", "g").activa());
        assertEquals("ASIGNADO", dispositivo.getEstado());
    }
}
