package pe.simco.aqua.dto;

import java.time.Instant;
import java.util.List;
import pe.simco.aqua.domain.Coordenada;

/** Contratos del Sprint 2 (docs/integracion-backend-sprint2.md §3). Los nombres JSON son los del frontend. */
public final class Sprint2Dto {
    private Sprint2Dto() { }

    public record PuntoControl(String id, String nombre, String tipo, int orden, Coordenada posicion, double radioM) { }

    public record RutaBorrador(String nombre, boolean cerrada, List<Coordenada> trazado,
                               List<PuntoControl> puntosControl) { }

    public record Ruta(String id, String eventoId, String nombre, boolean cerrada, List<Coordenada> trazado,
                       List<PuntoControl> puntosControl, double longitudM, Instant actualizadaEn,
                       String actualizadaPorId) { }

    public record AsignacionRuta(String distanciaId, String rutaId, int vueltas) { }

    public record AsignarRutaRequest(String rutaId, Integer vueltas) { }

    public record ParametrosSupervision(String eventoId, double umbralDesvioM, int confirmacionesDesvio,
                                        double umbralResolucionDesvioM, int detencionSegundos,
                                        double movimientoMinimoM, int senalPerdidaSegundos,
                                        double rezagoVelocidadMinimaMs, int rezagoTiempoMinimoSeg,
                                        double margenLongitudRutaPct) { }

    public record Largada(String distanciaId, String modalidadId, Instant horaLargada, String registradaPorId) { }

    public record LargadaRequest(String distanciaId, String modalidadId) { }

    public record Competicion(String eventoId, String estado, Instant inicioEn, Instant finEn,
                              List<Largada> largadas, Instant horaServidor) { }

    public record GrupoCarrera(String distanciaId, String modalidadId, int nadadores, Largada largada,
                               boolean rutaConfigurada, boolean preparado) { }

    // --- Lecturas de los dispositivos -----------------------------------------------------------

    public record LecturaEntrada(String dispositivoId, Coordenada posicion, Instant instante, Double precisionM,
                                 Integer bateria) { }

    public record LecturasRequest(List<LecturaEntrada> lecturas) { }

    public record RechazoLectura(int indice, String codigo) { }

    public record ResultadoLecturas(int aceptadas, List<RechazoLectura> rechazadas) { }

    // --- Posiciones y alertas ------------------------------------------------------------------

    public record PuntoSuperado(String puntoId, String nombre, String tipo, Instant superadoEn) { }

    public record SeguimientoNadador(String inscripcionId, String numeroInscripcion, String participanteId,
                                     String nombres, String apellidos, String distanciaId, String modalidadId,
                                     String categoriaId, String dispositivoId, String dispositivoCodigo,
                                     String estado, Coordenada posicion, Instant ultimaLecturaEn,
                                     Double velocidadMs, double progresoM, Double distanciaARutaM,
                                     Instant largadaEn, Instant metaAlcanzadaEn, PuntoSuperado ultimoPuntoControl,
                                     int puntosSuperados, int puntosTotales) { }

    public record ActualizacionPosiciones(Instant instante, List<SeguimientoNadador> nadadores) { }

    public record Alerta(String id, String inscripcionId, String numeroInscripcion, String participanteId,
                         String nombres, String apellidos, String distanciaId, String modalidadId,
                         String categoriaId, String tipo, String estado, Instant creadaEn, Instant desdeEn,
                         Coordenada posicion, Double distanciaARutaM, String reconocidaPorId,
                         String reconocidaPorNombre, Instant reconocidaEn, String resueltaPorId,
                         String resueltaPorNombre, Instant resueltaEn, String nota, Instant autoResueltaEn) { }

    public record EventoAlerta(String tipo, Alerta alerta) { }

    public record ResolverAlertaRequest(String nota) { }
}
