package pe.simco.aqua.service;

import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.simco.aqua.config.SimcoProperties;
import pe.simco.aqua.domain.Coordenada;
import pe.simco.aqua.domain.Curso;
import pe.simco.aqua.domain.Geo;
import pe.simco.aqua.domain.MotorSupervision;
import pe.simco.aqua.domain.MotorSupervision.Estado;
import pe.simco.aqua.dto.Sprint2Dto.ActualizacionPosiciones;
import pe.simco.aqua.dto.Sprint2Dto.Alerta;
import pe.simco.aqua.dto.Sprint2Dto.AsignacionRuta;
import pe.simco.aqua.dto.Sprint2Dto.EventoAlerta;
import pe.simco.aqua.dto.Sprint2Dto.LecturaEntrada;
import pe.simco.aqua.dto.Sprint2Dto.ParametrosSupervision;
import pe.simco.aqua.dto.Sprint2Dto.PuntoControl;
import pe.simco.aqua.dto.Sprint2Dto.PuntoSuperado;
import pe.simco.aqua.dto.Sprint2Dto.Ruta;
import pe.simco.aqua.dto.Sprint2Dto.RechazoLectura;
import pe.simco.aqua.dto.Sprint2Dto.ResultadoLecturas;
import pe.simco.aqua.dto.Sprint2Dto.SeguimientoNadador;
import pe.simco.aqua.exception.ApiException;
import pe.simco.aqua.exception.CodigoError;
import pe.simco.aqua.repository.CompeticionRepository;
import pe.simco.aqua.repository.RutaRepository;
import pe.simco.aqua.repository.SupervisionRepository;
import pe.simco.aqua.repository.SupervisionRepository.Duenio;
import pe.simco.aqua.repository.SupervisionRepository.Vista;

/**
 * Supervisión en vivo (HU-05, HU-06): ingesta de lecturas, motor por nadador, alertas y sin señal
 * (docs/integracion-backend-sprint2.md §5.3-5.4).
 */
@Service
public class SupervisionService {
    private static final long VENTANA_SENAL_SEG = 120;
    private static final int MAX_LECTURAS = 100;
    private static final String CABECERA_CLAVE = "X-Clave-Rastreo";

    private final SimcoProperties props;
    private final EventoService eventos;
    private final RutaRepository rutas;
    private final SupervisionRepository sup;
    private final CanalTiempoReal canal;
    private final CompeticionRepository competicion;

    public SupervisionService(SimcoProperties props, EventoService eventos, RutaRepository rutas,
                              SupervisionRepository sup, CanalTiempoReal canal, CompeticionRepository competicion) {
        this.competicion = competicion;
        this.props = props;
        this.eventos = eventos;
        this.rutas = rutas;
        this.sup = sup;
        this.canal = canal;
    }

    /** Al largar un grupo, cada nadador con GPS empieza a seguirse desde esa hora. */
    @Transactional
    public void reiniciar() {
        sup.borrarSeguimiento(eventos.vigente().getId());
    }

    @Transactional
    public void iniciarGrupo(String eventoId, String distanciaId, String modalidadId, Instant largadaEn) {
        for (var a : sup.nadadoresDelGrupo(eventoId, distanciaId, modalidadId)) {
            sup.crearSeguimientoSiFalta(a.inscripcionId(), eventoId, a.dispositivoId(), largadaEn);
        }
    }

    /** Lecturas de un dispositivo. Autenticadas con la clave de rastreo, no con el JWT de un usuario. */
    @Transactional
    public ResultadoLecturas ingerir(String clave, List<LecturaEntrada> lecturas) {
        if (clave == null || !MessageDigest.isEqual(clave.getBytes(StandardCharsets.UTF_8),
                props.rastreo().clave().getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(CodigoError.NO_AUTENTICADO, "Clave de dispositivo incorrecta.");
        }
        return aplicar(lecturas, true);
    }

    /** Una lectura que llega por Traccar; el llamador ya validó la clave y guardó la posición. */
    @Transactional
    public void ingerirDeRastreo(LecturaEntrada lectura) {
        aplicar(List.of(lectura), false); // la posición ya quedó guardada por RastreoService
    }

    private ResultadoLecturas aplicar(List<LecturaEntrada> lecturas, boolean guardar) {
        if (lecturas == null || lecturas.isEmpty() || lecturas.size() > MAX_LECTURAS) {
            throw new ApiException(CodigoError.VALIDACION, "Envía entre 1 y " + MAX_LECTURAS + " lecturas por petición.",
                    "lecturas");
        }
        String evento = eventos.vigente().getId();
        ParametrosSupervision p = rutas.parametros(evento).orElse(RutaService.DEFECTO_SIN_EVENTO);

        var rechazos = new ArrayList<RechazoLectura>();
        Map<String, List<Pendiente>> porNadador = new LinkedHashMap<>();
        int aceptadas = 0;
        for (int i = 0; i < lecturas.size(); i++) {
            LecturaEntrada l = lecturas.get(i);
            if (l == null || l.dispositivoId() == null || l.instante() == null || l.posicion() == null
                    || !l.posicion().valida()) {
                rechazos.add(new RechazoLectura(i, "LECTURA_INVALIDA"));
                continue;
            }
            Optional<Duenio> duenio = sup.duenioDelDispositivo(evento, l.dispositivoId());
            if (duenio.isEmpty()) {
                rechazos.add(new RechazoLectura(i, "DISPOSITIVO_SIN_ASIGNACION"));
                continue;
            }
            aceptadas++;
            porNadador.computeIfAbsent(duenio.get().inscripcionId(), k -> new ArrayList<>())
                    .add(new Pendiente(l, duenio.get()));
        }

        var cursos = new HashMap<String, Optional<Curso>>();
        var cambiados = new LinkedHashMap<String, Vista>();
        for (List<Pendiente> lista : porNadador.values()) {
            lista.sort(Comparator.<Pendiente, Instant>comparing(x -> x.lectura().instante()));
            for (Pendiente x : lista) {
                procesar(evento, p, x, cursos, cambiados, guardar);
            }
        }
        if (!cambiados.isEmpty()) {
            List<SeguimientoNadador> dtos = new ArrayList<>();
            for (Vista v : cambiados.values()) {
                dtos.add(aDto(v, cursoDe(evento, v.distanciaId(), cursos)));
            }
            canal.publicarPosiciones(new ActualizacionPosiciones(Instant.now(), dtos));
        }
        return new ResultadoLecturas(aceptadas, rechazos);
    }

    private record Pendiente(LecturaEntrada lectura, Duenio duenio) { }

    private void procesar(String evento, ParametrosSupervision p, Pendiente x,
                          Map<String, Optional<Curso>> cursos, Map<String, Vista> cambiados, boolean guardar) {
        LecturaEntrada l = x.lectura();
        // Se guarda siempre, esté o no su grupo largado: la evidencia del historial no depende de la carrera.
        if (guardar) {
            boolean nueva = sup.guardarLectura(evento, l.dispositivoId(), l.instante(), l.posicion(), l.precisionM(),
                    l.bateria());
            if (!nueva) return;
        }
        Optional<Vista> vista = sup.seguimiento(x.duenio().inscripcionId());
        if (vista.isEmpty()) return;
        Optional<Curso> curso = cursoDe(evento, vista.get().distanciaId(), cursos);
        if (curso.isEmpty()) return;

        MotorSupervision.Resultado r = MotorSupervision.aplicar(vista.get().estado(), l.instante(), l.posicion(),
                l.precisionM(), curso.get(), p);
        Vista actualizada = conEstado(vista.get(), r.estado());
        sup.guardarEstado(actualizada);
        for (MotorSupervision.Evento e : r.eventos()) {
            aplicarAlerta(evento, actualizada, e);
        }
        cambiados.put(actualizada.inscripcionId(), actualizada);
    }

    private void aplicarAlerta(String evento, Vista v, MotorSupervision.Evento e) {
        if (e.abre()) {
            if (sup.hayAbierta(v.inscripcionId(), e.tipo())) return;
            String id = Ids.nuevo("AL");
            sup.insertarAlerta(id, evento, v.inscripcionId(), e.tipo(), e.instante(), e.desde(), e.posicion(),
                    e.distanciaRutaM());
            sup.alerta(evento, id).ifPresent(a -> canal.publicarAlerta(new EventoAlerta("CREADA", a)));
        } else {
            sup.cerrarAbierta(v.inscripcionId(), e.tipo(), e.instante())
                    .flatMap(id -> sup.alerta(evento, id))
                    .ifPresent(a -> canal.publicarAlerta(new EventoAlerta("ACTUALIZADA", a)));
        }
    }

    /** Pasados los segundos sin lecturas, el nadador queda «Sin señal». No abre alertas (regla 6). */
    @Scheduled(fixedDelay = 5_000, initialDelay = 5_000)
    @Transactional
    public void revisarSenal() {
        String evento;
        try {
            evento = eventos.vigente().getId();
        } catch (RuntimeException e) {
            return; // sin evento vigente no hay carrera que vigilar
        }
        ParametrosSupervision p = rutas.parametros(evento).orElse(RutaService.DEFECTO_SIN_EVENTO);
        Instant ahora = Instant.now();
        List<SeguimientoNadador> cambios = new ArrayList<>();
        var cursos = new HashMap<String, Optional<Curso>>();
        for (Vista v : sup.seguimientosDelEvento(evento)) {
            Estado e = v.estado();
            if (e.senalPerdida() || e.enMeta()) continue;
            Instant referencia = e.ultimaLecturaEn() != null ? e.ultimaLecturaEn() : e.largadaEn();
            if (Duration.between(referencia, ahora).getSeconds() <= p.senalPerdidaSegundos()) continue;
            Vista marcada = conEstado(v, MotorSupervision.marcarSinSenal(e, p, ahora));
            sup.guardarEstado(marcada);
            cambios.add(aDto(marcada, cursoDe(evento, v.distanciaId(), cursos)));
        }
        if (!cambios.isEmpty()) {
            canal.publicarPosiciones(new ActualizacionPosiciones(ahora, cambios));
        }
    }

    @Transactional(readOnly = true)
    public List<SeguimientoNadador> nadadores() {
        String evento = eventos.vigente().getId();
        var cursos = new HashMap<String, Optional<Curso>>();
        List<SeguimientoNadador> salida = new ArrayList<>();
        for (Vista v : sup.seguimientosDelEvento(evento)) {
            salida.add(aDto(v, cursoDe(evento, v.distanciaId(), cursos)));
        }
        salida.addAll(previos(evento, cursos));
        return salida;
    }

    /**
     * Grupos preparados que todavía no largaron: sus nadadores en la salida. Están 'EN_SALIDA' (listos) si su última
     * posición está dentro del radio del punto de SALIDA y llegó en los últimos 2 minutos; si no, 'PREPARADO'.
     */
    private List<SeguimientoNadador> previos(String evento, Map<String, Optional<Curso>> cursos) {
        List<SeguimientoNadador> salida = new ArrayList<>();
        var ultimas = sup.ultimasPosiciones(evento);
        Instant limite = Instant.now().minusSeconds(VENTANA_SENAL_SEG);
        for (var grupo : competicion.preparados(evento)) {
            Optional<Curso> curso = cursoDe(evento, grupo.distanciaId(), cursos);
            int puntos = curso.map(c -> c.controles().size()).orElse(0);
            for (var p : sup.previas(evento, grupo.distanciaId(), grupo.modalidadId())) {
                var ultima = Optional.ofNullable(ultimas.get(p.dispositivoId()));
                boolean listo = ultima.isPresent() && !ultima.get().instante().isBefore(limite)
                        && curso.isPresent() && enSalida(ultima.get().pos(), curso.get());
                salida.add(new SeguimientoNadador(p.inscripcionId(), p.numeroInscripcion(), p.participanteId(),
                        p.nombres(), p.apellidos(), p.distanciaId(), p.modalidadId(), p.categoriaId(),
                        p.dispositivoId(), p.dispositivoCodigo(), listo ? "EN_SALIDA" : "PREPARADO",
                        ultima.map(u -> u.pos()).orElse(null), ultima.map(u -> u.instante()).orElse(null),
                        null, 0, null, null, null, null, 0, puntos));
            }
        }
        return salida;
    }

    private static boolean enSalida(Coordenada pos, Curso curso) {
        if (curso.controles().isEmpty()) return false;
        var salida = curso.controles().get(0);
        return Geo.distanciaM(pos, salida.posicion()) <= salida.radioM();
    }

    @Transactional(readOnly = true)
    public List<Alerta> alertas(String estado, String tipo, String inscripcionId, boolean soloAbiertas) {
        return sup.alertas(eventos.vigente().getId(), estado, tipo, inscripcionId, soloAbiertas);
    }

    @Transactional
    public Alerta reconocer(String id, String usuarioId) {
        String evento = eventos.vigente().getId();
        Alerta a = sup.alerta(evento, id).orElseThrow(() -> ApiException.noEncontrado("La alerta no existe."));
        if (!"ACTIVA".equals(a.estado())) {
            throw new ApiException(CodigoError.TRANSICION_INVALIDA, "Solo se puede reconocer una alerta activa.");
        }
        String nombre = sup.nombreDeUsuario(usuarioId).orElse(null);
        sup.reconocer(id, usuarioId, nombre, Instant.now());
        return publicarCambio(evento, id, "ACTUALIZADA");
    }

    @Transactional
    public Alerta resolver(String id, String nota, String usuarioId) {
        String evento = eventos.vigente().getId();
        Alerta a = sup.alerta(evento, id).orElseThrow(() -> ApiException.noEncontrado("La alerta no existe."));
        String texto = nota == null ? "" : nota.trim().replaceAll("\\s+", " ");
        if (texto.length() < 5 || texto.length() > 300) {
            throw new ApiException(CodigoError.NOTA_REQUERIDA,
                    "La nota debe tener entre 5 y 300 caracteres.", "nota");
        }
        if (!"RECONOCIDA".equals(a.estado())) {
            throw new ApiException(CodigoError.TRANSICION_INVALIDA,
                    "Solo se puede resolver una alerta reconocida.");
        }
        String nombre = sup.nombreDeUsuario(usuarioId).orElse(null);
        sup.resolver(id, usuarioId, nombre, texto, Instant.now());
        return publicarCambio(evento, id, "ACTUALIZADA");
    }

    private Alerta publicarCambio(String evento, String id, String tipo) {
        Alerta actual = sup.alerta(evento, id).orElseThrow();
        canal.publicarAlerta(new EventoAlerta(tipo, actual));
        return actual;
    }

    // --- Auxiliares -------------------------------------------------------------------------

    private Optional<Curso> cursoDe(String evento, String distanciaId, Map<String, Optional<Curso>> cache) {
        return cache.computeIfAbsent(distanciaId, d -> construirCurso(evento, d));
    }

    private Optional<Curso> construirCurso(String evento, String distanciaId) {
        Optional<AsignacionRuta> asignacion = rutas.asignacionDe(distanciaId);
        if (asignacion.isEmpty()) return Optional.empty();
        Optional<Ruta> ruta = rutas.buscar(evento, asignacion.get().rutaId());
        if (ruta.isEmpty() || ruta.get().trazado().size() < 2) return Optional.empty();
        var puntos = ruta.get().puntosControl().stream()
                .sorted(Comparator.comparingInt(PuntoControl::orden))
                .map(pc -> new Curso.Control(pc.id(), pc.nombre(), pc.tipo(), pc.posicion(), pc.radioM()))
                .toList();
        if (puntos.size() < 2) return Optional.empty();
        return Optional.of(Curso.construir(ruta.get().trazado(), ruta.get().cerrada(),
                asignacion.get().vueltas(), puntos));
    }

    private SeguimientoNadador aDto(Vista v, Optional<Curso> curso) {
        Estado e = v.estado();
        PuntoSuperado ultimo = e.ultimoPuntoId() == null ? null
                : new PuntoSuperado(e.ultimoPuntoId(), e.ultimoPuntoNombre(), e.ultimoPuntoTipo(), e.ultimoPuntoEn());
        return new SeguimientoNadador(v.inscripcionId(), v.numeroInscripcion(), v.participanteId(), v.nombres(),
                v.apellidos(), v.distanciaId(), v.modalidadId(), v.categoriaId(), v.dispositivoId(),
                v.dispositivoCodigo(), e.estado(), e.ultimaPos(), e.ultimaLecturaEn(), e.velocidadMs(), e.avanceM(),
                e.distanciaRutaM(), e.largadaEn(), e.metaEn(), ultimo, e.siguiente(),
                curso.map(c -> c.controles().size()).orElse(0));
    }

    private static Vista conEstado(Vista v, Estado nuevo) {
        return new Vista(v.inscripcionId(), v.eventoId(), v.dispositivoId(), v.dispositivoCodigo(),
                v.numeroInscripcion(), v.participanteId(), v.nombres(), v.apellidos(), v.distanciaId(),
                v.modalidadId(), v.categoriaId(), nuevo);
    }
}
