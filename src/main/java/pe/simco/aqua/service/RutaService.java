package pe.simco.aqua.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.simco.aqua.domain.Coordenada;
import pe.simco.aqua.domain.Geo;
import pe.simco.aqua.dto.Sprint2Dto.AsignacionRuta;
import pe.simco.aqua.dto.Sprint2Dto.AsignarRutaRequest;
import pe.simco.aqua.dto.Sprint2Dto.ParametrosSupervision;
import pe.simco.aqua.dto.Sprint2Dto.PuntoControl;
import pe.simco.aqua.dto.Sprint2Dto.Ruta;
import pe.simco.aqua.dto.Sprint2Dto.RutaBorrador;
import pe.simco.aqua.exception.ApiException;
import pe.simco.aqua.exception.CodigoError;
import pe.simco.aqua.repository.CompeticionRepository;
import pe.simco.aqua.repository.RutaRepository;

/** HU-09: rutas, asignación a distancias y parámetros de supervisión (docs/integracion-backend-sprint2.md §5.1-5.2). */
@Service
public class RutaService {
    static final ParametrosSupervision DEFECTO_SIN_EVENTO = new ParametrosSupervision(null, 50, 3, 40, 60, 6, 30,
            0.5, 180, 5);

    private static final Set<String> TIPOS = Set.of("SALIDA", "BOYA", "GIRO", "META");

    private final EventoService eventos;
    private final RutaRepository rutas;
    private final CompeticionRepository competicion;

    public RutaService(EventoService eventos, RutaRepository rutas, CompeticionRepository competicion) {
        this.eventos = eventos;
        this.rutas = rutas;
        this.competicion = competicion;
    }

    @Transactional(readOnly = true)
    public List<Ruta> listar() {
        return rutas.listar(evento());
    }

    @Transactional
    public Ruta crear(RutaBorrador b, String usuarioId) {
        String evento = evento();
        sinLargadas(evento);
        Normalizada n = validar(evento, null, b);
        var ruta = new Ruta(Ids.nuevo("RU"), evento, n.nombre(), b.cerrada(), n.trazado(), n.puntos(),
                Geo.longitudRutaM(n.trazado(), b.cerrada()), Instant.now(), usuarioId);
        rutas.insertar(evento, ruta);
        return ruta;
    }

    @Transactional
    public Ruta actualizar(String id, RutaBorrador b, String usuarioId) {
        String evento = evento();
        rutas.buscar(evento, id).orElseThrow(() -> ApiException.noEncontrado("La ruta no existe."));
        sinLargadas(evento);
        Normalizada n = validar(evento, id, b);
        var ruta = new Ruta(id, evento, n.nombre(), b.cerrada(), n.trazado(), n.puntos(),
                Geo.longitudRutaM(n.trazado(), b.cerrada()), Instant.now(), usuarioId);
        rutas.actualizar(ruta);
        return ruta;
    }

    @Transactional
    public void eliminar(String id) {
        String evento = evento();
        rutas.buscar(evento, id).orElseThrow(() -> ApiException.noEncontrado("La ruta no existe."));
        sinLargadas(evento);
        if (rutas.enUso(id)) {
            throw new ApiException(CodigoError.RUTA_EN_USO, "Hay distancias que usan esta ruta. Quita antes la asignación.");
        }
        rutas.borrar(id);
    }

    @Transactional(readOnly = true)
    public List<AsignacionRuta> asignaciones() {
        return rutas.asignaciones(evento());
    }

    @Transactional
    public AsignacionRuta asignar(String distanciaId, AsignarRutaRequest req) {
        String evento = evento();
        if (!rutas.distanciaExiste(evento, distanciaId)) {
            throw ApiException.noEncontrado("La distancia no existe.");
        }
        sinLargadas(evento);
        if (req.rutaId() == null || rutas.buscar(evento, req.rutaId()).isEmpty()) {
            throw ApiException.noEncontrado("La ruta no existe.");
        }
        if (req.vueltas() == null || req.vueltas() < 1) {
            throw new ApiException(CodigoError.ASIGNACION_VUELTAS_INVALIDAS,
                    "Las vueltas deben ser un número entero de 1 o más.", "vueltas");
        }
        var a = new AsignacionRuta(distanciaId, req.rutaId(), req.vueltas());
        rutas.asignar(a);
        return a;
    }

    @Transactional
    public void quitarAsignacion(String distanciaId) {
        String evento = evento();
        if (!rutas.distanciaExiste(evento, distanciaId) || rutas.asignacionDe(distanciaId).isEmpty()) {
            throw ApiException.noEncontrado("La distancia no tiene ruta asignada.");
        }
        sinLargadas(evento);
        rutas.quitarAsignacion(distanciaId);
    }

    @Transactional(readOnly = true)
    public ParametrosSupervision parametros() {
        String evento = evento();
        return rutas.parametros(evento).orElseGet(() -> conEvento(evento, DEFECTO_SIN_EVENTO));
    }

    @Transactional
    public ParametrosSupervision actualizarParametros(ParametrosSupervision p) {
        String evento = evento();
        sinLargadas(evento);
        var nuevos = conEvento(evento, p);
        validarParametros(nuevos);
        rutas.guardarParametros(nuevos);
        return nuevos;
    }

    // --- Validaciones -------------------------------------------------------------------------

    private String evento() {
        return eventos.vigente().getId();
    }

    private void sinLargadas(String evento) {
        if (competicion.hayLargadas(evento)) {
            throw new ApiException(CodigoError.RUTA_BLOQUEADA,
                    "La carrera ya empezó: las rutas y los parámetros ya no se pueden cambiar.");
        }
    }

    private record Normalizada(String nombre, List<Coordenada> trazado, List<PuntoControl> puntos) { }

    private Normalizada validar(String evento, String rutaId, RutaBorrador b) {
        String nombre = b.nombre() == null ? "" : b.nombre().trim();
        if (nombre.isEmpty() || nombre.length() > 60) {
            throw new ApiException(CodigoError.RUTA_NOMBRE_INVALIDO,
                    "El nombre de la ruta debe tener entre 1 y 60 caracteres.", "nombre");
        }
        if (rutas.existeNombre(evento, nombre, rutaId)) {
            throw new ApiException(CodigoError.RUTA_NOMBRE_DUPLICADO, "Ya existe una ruta con ese nombre.", "nombre");
        }
        List<Coordenada> trazado = b.trazado() == null ? List.of() : b.trazado();
        if (trazado.size() < 2) {
            throw new ApiException(CodigoError.RUTA_TRAZADO_INSUFICIENTE,
                    "El trazado necesita al menos dos puntos.", "trazado");
        }
        trazado.forEach(c -> coordenadaValida(c, "trazado"));

        List<PuntoControl> entrada = b.puntosControl() == null ? List.of() : b.puntosControl();
        long salidas = entrada.stream().filter(p -> "SALIDA".equals(p.tipo())).count();
        long metas = entrada.stream().filter(p -> "META".equals(p.tipo())).count();
        if (salidas == 0) throw new ApiException(CodigoError.RUTA_SIN_SALIDA, "Falta el punto de salida.", "puntosControl");
        if (salidas > 1) throw new ApiException(CodigoError.RUTA_SALIDA_MULTIPLE, "Solo puede haber una salida.", "puntosControl");
        if (metas == 0) throw new ApiException(CodigoError.RUTA_SIN_META, "Falta el punto de meta.", "puntosControl");
        if (metas > 1) throw new ApiException(CodigoError.RUTA_META_MULTIPLE, "Solo puede haber una meta.", "puntosControl");

        List<PuntoControl> ordenados = entrada.stream().sorted(Comparator.comparingInt(PuntoControl::orden)).toList();
        for (int i = 0; i < ordenados.size(); i++) {
            if (ordenados.get(i).orden() != i + 1) {
                throw new ApiException(CodigoError.RUTA_ORDEN_INVALIDO,
                        "Los puntos deben numerarse del 1 al total, sin huecos ni repetidos.", "puntosControl");
            }
        }
        if (!"SALIDA".equals(ordenados.get(0).tipo())) {
            throw new ApiException(CodigoError.RUTA_ORDEN_INVALIDO, "La salida debe ser el punto 1.", "puntosControl");
        }
        if (!"META".equals(ordenados.get(ordenados.size() - 1).tipo())) {
            throw new ApiException(CodigoError.RUTA_ORDEN_INVALIDO, "La meta debe ser el último punto.", "puntosControl");
        }

        Set<String> nombres = new HashSet<>();
        var puntos = new ArrayList<PuntoControl>();
        for (PuntoControl p : ordenados) {
            if (!TIPOS.contains(p.tipo())) {
                throw new ApiException(CodigoError.VALIDACION, "Tipo de punto desconocido.", "puntosControl");
            }
            String nombrePunto = p.nombre() == null ? "" : p.nombre().trim();
            if (nombrePunto.isEmpty() || nombrePunto.length() > 40) {
                throw new ApiException(CodigoError.RUTA_PUNTO_NOMBRE_INVALIDO,
                        "El nombre del punto debe tener entre 1 y 40 caracteres.", "puntosControl");
            }
            if (!nombres.add(nombrePunto)) {
                throw new ApiException(CodigoError.RUTA_PUNTO_NOMBRE_DUPLICADO, "Dos puntos tienen el mismo nombre.", "puntosControl");
            }
            if (p.radioM() < 5 || p.radioM() > 200) {
                throw new ApiException(CodigoError.RUTA_PUNTO_RADIO_INVALIDO,
                        "El radio del punto debe estar entre 5 y 200 metros.", "puntosControl");
            }
            coordenadaValida(p.posicion(), "puntosControl");
            String id = p.id() == null || p.id().isBlank() ? Ids.nuevo("PC") : p.id();
            puntos.add(new PuntoControl(id, nombrePunto, p.tipo(), p.orden(), p.posicion(), p.radioM()));
        }
        for (int i = 0; i < puntos.size(); i++) {
            for (int j = i + 1; j < puntos.size(); j++) {
                boolean salidaYMeta = i == 0 && j == puntos.size() - 1;
                if (!salidaYMeta && Geo.distanciaM(puntos.get(i).posicion(), puntos.get(j).posicion()) < 1) {
                    throw new ApiException(CodigoError.RUTA_PUNTO_DUPLICADO,
                            "Dos puntos están a menos de 1 metro uno del otro.", "puntosControl");
                }
            }
        }
        return new Normalizada(nombre, trazado, puntos);
    }

    private static void coordenadaValida(Coordenada c, String campo) {
        if (c == null || !c.valida()) {
            throw new ApiException(CodigoError.RUTA_COORDENADA_INVALIDA, "Coordenada fuera de rango.", campo);
        }
    }

    private static void validarParametros(ParametrosSupervision p) {
        if (!rango(p.umbralDesvioM(), 10, 500)) error("umbralDesvioM", "entre 10 y 500 metros");
        if (p.confirmacionesDesvio() < 1 || p.confirmacionesDesvio() > 10) error("confirmacionesDesvio", "entre 1 y 10");
        if (!rango(p.umbralResolucionDesvioM(), 5, 500) || p.umbralResolucionDesvioM() > p.umbralDesvioM()) {
            error("umbralResolucionDesvioM", "entre 5 y 500 metros, y no más que el umbral de desvío");
        }
        if (p.detencionSegundos() < 10 || p.detencionSegundos() > 600) error("detencionSegundos", "entre 10 y 600 segundos");
        if (!rango(p.movimientoMinimoM(), 1, 50)) error("movimientoMinimoM", "entre 1 y 50 metros");
        if (p.senalPerdidaSegundos() < 10 || p.senalPerdidaSegundos() > 300) error("senalPerdidaSegundos", "entre 10 y 300 segundos");
        if (!rango(p.rezagoVelocidadMinimaMs(), 0.1, 2)) error("rezagoVelocidadMinimaMs", "entre 0,1 y 2 m/s");
        if (p.rezagoTiempoMinimoSeg() < 60 || p.rezagoTiempoMinimoSeg() > 3600) error("rezagoTiempoMinimoSeg", "entre 60 y 3600 segundos");
        if (!rango(p.margenLongitudRutaPct(), 0, 50)) error("margenLongitudRutaPct", "entre 0 y 50 %");
    }

    private static boolean rango(double v, double min, double max) {
        return v >= min && v <= max;
    }

    private static void error(String campo, String regla) {
        throw new ApiException(CodigoError.PARAMETROS_INVALIDOS, "El parámetro debe estar " + regla + ".", campo);
    }

    private static ParametrosSupervision conEvento(String evento, ParametrosSupervision p) {
        return new ParametrosSupervision(evento, p.umbralDesvioM(), p.confirmacionesDesvio(),
                p.umbralResolucionDesvioM(), p.detencionSegundos(), p.movimientoMinimoM(), p.senalPerdidaSegundos(),
                p.rezagoVelocidadMinimaMs(), p.rezagoTiempoMinimoSeg(), p.margenLongitudRutaPct());
    }
}
