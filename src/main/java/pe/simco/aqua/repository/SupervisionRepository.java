package pe.simco.aqua.repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import pe.simco.aqua.domain.Coordenada;
import pe.simco.aqua.domain.MotorSupervision.Estado;
import pe.simco.aqua.dto.Sprint2Dto.Alerta;

/** Estado de supervisión de cada nadador, lecturas guardadas y alertas (HU-05, HU-06). */
@Repository
public class SupervisionRepository {

    /** Un nadador con su estado vivo y sus datos para mostrarlo. */
    public record Vista(String inscripcionId, String eventoId, String dispositivoId, String dispositivoCodigo,
                        String numeroInscripcion, String participanteId, String nombres, String apellidos,
                        String distanciaId, String modalidadId, String categoriaId, Estado estado) { }

    /** Nadador de un grupo con GPS activo, para crear su seguimiento al largar. */
    public record Asignado(String inscripcionId, String dispositivoId, String distanciaId, String modalidadId) { }

    /** Inscripción aprobada a la que pertenece un dispositivo con asignación activa. */
    public record Duenio(String inscripcionId, String distanciaId, String modalidadId) { }

    private static final String VISTA = """
            SELECT s.inscripcion_id, s.evento_id, s.dispositivo_id, d.codigo AS dispositivo_codigo,
                   i.numero_inscripcion, i.participante_id, p.nombres, p.apellidos,
                   i.distancia_id, i.modalidad_id, i.categoria_id,
                   s.largada_en, s.ultima_lectura_en, s.ultima_lat, s.ultima_lng, s.velocidad_ms, s.avance_m,
                   s.distancia_ruta_m, s.siguiente, s.ultimo_punto_id, s.ultimo_punto_nombre, s.ultimo_punto_tipo,
                   s.ultimo_punto_en, s.meta_en, s.en_meta, s.lecturas_fuera, s.desvio_desde, s.desvio_abierto,
                   s.inmov_count, s.inmov_lat_suma, s.inmov_lng_suma, s.inmov_desde, s.detencion_abierta,
                   s.senal_perdida, s.estado
            FROM seguimiento s
            JOIN inscripciones i ON i.id = s.inscripcion_id
            JOIN participantes p ON p.id = i.participante_id
            JOIN dispositivos_gps d ON d.id = s.dispositivo_id
            """;

    private static final String ALERTA = """
            SELECT a.id, a.inscripcion_id, i.numero_inscripcion, i.participante_id, p.nombres, p.apellidos,
                   i.distancia_id, i.modalidad_id, i.categoria_id, a.tipo, a.estado, a.creada_en, a.desde_en,
                   a.lat, a.lng, a.distancia_ruta_m, a.reconocida_por_id, a.reconocida_por_nombre, a.reconocida_en,
                   a.resuelta_por_id, a.resuelta_por_nombre, a.resuelta_en, a.nota, a.auto_resuelta_en
            FROM alertas a
            JOIN inscripciones i ON i.id = a.inscripcion_id
            JOIN participantes p ON p.id = i.participante_id
            """;

    private final JdbcClient jdbc;

    public SupervisionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    // --- Seguimiento ------------------------------------------------------------------------

    public List<Asignado> nadadoresDelGrupo(String eventoId, String distanciaId, String modalidadId) {
        return jdbc.sql("""
                SELECT i.id, a.dispositivo_id, i.distancia_id, i.modalidad_id
                FROM inscripciones i
                JOIN asignaciones a ON a.participante_id = i.participante_id AND a.activa
                WHERE i.evento_id = ? AND i.estado = 'APROBADA' AND i.distancia_id = ? AND i.modalidad_id = ?
                """)
                .params(eventoId, distanciaId, modalidadId)
                .query((rs, n) -> new Asignado(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4)))
                .list();
    }

    public void crearSeguimientoSiFalta(String inscripcionId, String eventoId, String dispositivoId, Instant largadaEn) {
        jdbc.sql("""
                INSERT INTO seguimiento (inscripcion_id, evento_id, dispositivo_id, largada_en)
                VALUES (?, ?, ?, ?) ON CONFLICT (inscripcion_id) DO NOTHING
                """)
                .params(inscripcionId, eventoId, dispositivoId, Timestamp.from(largadaEn)).update();
    }

    public Optional<Vista> seguimiento(String inscripcionId) {
        return jdbc.sql(VISTA + " WHERE s.inscripcion_id = ?").param(inscripcionId).query(this::mapearVista).optional();
    }

    public List<Vista> seguimientosDelEvento(String eventoId) {
        return jdbc.sql(VISTA + " WHERE s.evento_id = ? ORDER BY i.numero_inscripcion")
                .param(eventoId).query(this::mapearVista).list();
    }

    public void guardarEstado(Vista v) {
        Estado e = v.estado();
        jdbc.sql("""
                UPDATE seguimiento SET ultima_lectura_en = ?, ultima_lat = ?, ultima_lng = ?, velocidad_ms = ?,
                    avance_m = ?, distancia_ruta_m = ?, siguiente = ?, ultimo_punto_id = ?, ultimo_punto_nombre = ?,
                    ultimo_punto_tipo = ?, ultimo_punto_en = ?, meta_en = ?, en_meta = ?, lecturas_fuera = ?,
                    desvio_desde = ?, desvio_abierto = ?, inmov_count = ?, inmov_lat_suma = ?, inmov_lng_suma = ?,
                    inmov_desde = ?, detencion_abierta = ?, senal_perdida = ?, estado = ?
                WHERE inscripcion_id = ?
                """)
                .params(instantOf(e.ultimaLecturaEn()), latitud(e.ultimaPos()), longitud(e.ultimaPos()),
                        e.velocidadMs(), e.avanceM(), e.distanciaRutaM(), e.siguiente(), e.ultimoPuntoId(),
                        e.ultimoPuntoNombre(), e.ultimoPuntoTipo(), instantOf(e.ultimoPuntoEn()), instantOf(e.metaEn()),
                        e.enMeta(), e.lecturasFuera(), instantOf(e.desvioDesde()), e.desvioAbierto(), e.inmovCount(),
                        e.inmovLatSuma(), e.inmovLngSuma(), instantOf(e.inmovDesde()), e.detencionAbierta(),
                        e.senalPerdida(), e.estado(), v.inscripcionId())
                .update();
    }

    /** Un dispositivo solo pertenece a un nadador con inscripción aprobada y asignación activa. */
    public Optional<Duenio> duenioDelDispositivo(String eventoId, String dispositivoId) {
        return jdbc.sql("""
                SELECT i.id, i.distancia_id, i.modalidad_id
                FROM asignaciones a JOIN inscripciones i ON i.participante_id = a.participante_id
                WHERE a.evento_id = ? AND a.dispositivo_id = ? AND a.activa AND i.estado = 'APROBADA'
                """)
                .params(eventoId, dispositivoId)
                .query((rs, n) -> new Duenio(rs.getString(1), rs.getString(2), rs.getString(3)))
                .optional();
    }

    /** Guarda la lectura. Devuelve false si esa misma hora ya estaba (reintento del dispositivo). */
    public boolean guardarLectura(String eventoId, String dispositivoId, Instant instante, Coordenada pos,
                                  Double precisionM, Integer bateria) {
        int filas = jdbc.sql("""
                INSERT INTO posiciones (evento_id, dispositivo_id, latitud, longitud, precision_m, bateria, registrada_en)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (dispositivo_id, registrada_en) DO NOTHING
                """)
                .params(eventoId, dispositivoId, pos.lat(), pos.lng(), precisionM, bateria, Timestamp.from(instante))
                .update();
        return filas == 1;
    }

    /** Quita el seguimiento y las alertas del evento; las posiciones GPS crudas se conservan. */
    public void borrarSeguimiento(String eventoId) {
        jdbc.sql("DELETE FROM alertas WHERE evento_id = ?").params(eventoId).update();
        jdbc.sql("DELETE FROM seguimiento WHERE evento_id = ?").params(eventoId).update();
    }

    public record Ultima(String dispositivoId, Coordenada pos, Instant instante) { }

    public record Previa(String inscripcionId, String numeroInscripcion, String participanteId, String nombres,
                         String apellidos, String distanciaId, String modalidadId, String categoriaId,
                         String dispositivoId, String dispositivoCodigo) { }

    /** Última posición conocida de cada dispositivo del evento. */
    public Map<String, Ultima> ultimasPosiciones(String eventoId) {
        Map<String, Ultima> salida = new HashMap<>();
        jdbc.sql("""
                SELECT DISTINCT ON (dispositivo_id) dispositivo_id, latitud, longitud, registrada_en
                FROM posiciones WHERE evento_id = ? ORDER BY dispositivo_id, registrada_en DESC
                """)
                .param(eventoId)
                .query((rs, n) -> new Ultima(rs.getString(1), new Coordenada(rs.getDouble(2), rs.getDouble(3)),
                        rs.getTimestamp(4).toInstant()))
                .list()
                .forEach(u -> salida.put(u.dispositivoId(), u));
        return salida;
    }

    /** Nadadores aprobados de un grupo con GPS asignado, antes de que el grupo largue. */
    public List<Previa> previas(String eventoId, String distanciaId, String modalidadId) {
        return jdbc.sql("""
                SELECT i.id, i.numero_inscripcion, i.participante_id, p.nombres, p.apellidos,
                       i.distancia_id, i.modalidad_id, i.categoria_id, a.dispositivo_id, d.codigo
                FROM inscripciones i
                JOIN participantes p ON p.id = i.participante_id
                JOIN asignaciones a ON a.participante_id = i.participante_id AND a.activa
                JOIN dispositivos_gps d ON d.id = a.dispositivo_id
                WHERE i.evento_id = ? AND i.estado = 'APROBADA' AND i.distancia_id = ? AND i.modalidad_id = ?
                ORDER BY i.numero_inscripcion
                """)
                .params(eventoId, distanciaId, modalidadId)
                .query((rs, n) -> new Previa(rs.getString(1), rs.getString(2), rs.getString(3), rs.getString(4),
                        rs.getString(5), rs.getString(6), rs.getString(7), rs.getString(8), rs.getString(9),
                        rs.getString(10)))
                .list();
    }

    // --- Alertas ----------------------------------------------------------------------------

    public boolean hayAbierta(String inscripcionId, String tipo) {
        Long n = jdbc.sql("""
                SELECT COUNT(*) FROM alertas
                WHERE inscripcion_id = ? AND tipo = ? AND estado IN ('ACTIVA', 'RECONOCIDA')
                """).params(inscripcionId, tipo).query(Long.class).single();
        return n > 0;
    }

    public void insertarAlerta(String id, String eventoId, String inscripcionId, String tipo, Instant creadaEn,
                               Instant desdeEn, Coordenada pos, Double distanciaM) {
        jdbc.sql("""
                INSERT INTO alertas (id, evento_id, inscripcion_id, tipo, estado, creada_en, desde_en, lat, lng,
                                     distancia_ruta_m)
                VALUES (?, ?, ?, ?, 'ACTIVA', ?, ?, ?, ?, ?)
                """)
                .params(id, eventoId, inscripcionId, tipo, Timestamp.from(creadaEn), Timestamp.from(desdeEn),
                        pos.lat(), pos.lng(), distanciaM)
                .update();
    }

    /** Cierra la alerta abierta del tipo indicado, si la hay (la condición ya no se cumple). */
    public Optional<String> cerrarAbierta(String inscripcionId, String tipo, Instant instante) {
        return jdbc.sql("""
                UPDATE alertas SET estado = 'AUTO_RESUELTA', auto_resuelta_en = ?
                WHERE inscripcion_id = ? AND tipo = ? AND estado IN ('ACTIVA', 'RECONOCIDA')
                RETURNING id
                """)
                .params(Timestamp.from(instante), inscripcionId, tipo)
                .query((rs, n) -> rs.getString(1)).optional();
    }

    public List<Alerta> alertas(String eventoId, String estado, String tipo, String inscripcionId,
                                boolean soloAbiertas) {
        var sql = new StringBuilder(ALERTA).append(" WHERE a.evento_id = ?");
        var params = new ArrayList<Object>();
        params.add(eventoId);
        if (estado != null) {
            sql.append(" AND a.estado = ?");
            params.add(estado);
        }
        if (tipo != null) {
            sql.append(" AND a.tipo = ?");
            params.add(tipo);
        }
        if (inscripcionId != null) {
            sql.append(" AND a.inscripcion_id = ?");
            params.add(inscripcionId);
        }
        if (soloAbiertas) {
            sql.append(" AND a.estado IN ('ACTIVA', 'RECONOCIDA')");
        }
        sql.append(" ORDER BY a.creada_en DESC, a.id DESC");
        return jdbc.sql(sql.toString()).params(params.toArray()).query(this::mapearAlerta).list();
    }

    public Optional<Alerta> alerta(String eventoId, String id) {
        return jdbc.sql(ALERTA + " WHERE a.evento_id = ? AND a.id = ?")
                .params(eventoId, id).query(this::mapearAlerta).optional();
    }

    public void reconocer(String id, String usuarioId, String nombre, Instant instante) {
        jdbc.sql("""
                UPDATE alertas SET estado = 'RECONOCIDA', reconocida_por_id = ?, reconocida_por_nombre = ?,
                    reconocida_en = ? WHERE id = ?
                """).params(usuarioId, nombre, Timestamp.from(instante), id).update();
    }

    public void resolver(String id, String usuarioId, String nombre, String nota, Instant instante) {
        jdbc.sql("""
                UPDATE alertas SET estado = 'RESUELTA', resuelta_por_id = ?, resuelta_por_nombre = ?,
                    resuelta_en = ?, nota = ? WHERE id = ?
                """).params(usuarioId, nombre, Timestamp.from(instante), nota, id).update();
    }

    public Optional<String> nombreDeUsuario(String usuarioId) {
        return jdbc.sql("SELECT nombre FROM usuarios WHERE id = ?").param(usuarioId)
                .query((rs, n) -> rs.getString(1)).optional();
    }

    // --- Mapeo ------------------------------------------------------------------------------

    private Vista mapearVista(ResultSet rs, int n) throws SQLException {
        Estado e = new Estado(
                instantOf(rs, "largada_en"),
                instantOf(rs, "ultima_lectura_en"),
                coordenadaOf(rs, "ultima_lat", "ultima_lng"),
                doubleOf(rs, "velocidad_ms"),
                rs.getDouble("avance_m"),
                doubleOf(rs, "distancia_ruta_m"),
                rs.getInt("siguiente"),
                rs.getString("ultimo_punto_id"),
                rs.getString("ultimo_punto_nombre"),
                rs.getString("ultimo_punto_tipo"),
                instantOf(rs, "ultimo_punto_en"),
                instantOf(rs, "meta_en"),
                rs.getBoolean("en_meta"),
                rs.getInt("lecturas_fuera"),
                instantOf(rs, "desvio_desde"),
                rs.getBoolean("desvio_abierto"),
                rs.getInt("inmov_count"),
                rs.getDouble("inmov_lat_suma"),
                rs.getDouble("inmov_lng_suma"),
                instantOf(rs, "inmov_desde"),
                rs.getBoolean("detencion_abierta"),
                rs.getBoolean("senal_perdida"),
                rs.getString("estado"));
        return new Vista(rs.getString("inscripcion_id"), rs.getString("evento_id"), rs.getString("dispositivo_id"),
                rs.getString("dispositivo_codigo"), rs.getString("numero_inscripcion"),
                rs.getString("participante_id"), rs.getString("nombres"), rs.getString("apellidos"),
                rs.getString("distancia_id"), rs.getString("modalidad_id"), rs.getString("categoria_id"), e);
    }

    private Alerta mapearAlerta(ResultSet rs, int n) throws SQLException {
        return new Alerta(rs.getString("id"), rs.getString("inscripcion_id"), rs.getString("numero_inscripcion"),
                rs.getString("participante_id"), rs.getString("nombres"), rs.getString("apellidos"),
                rs.getString("distancia_id"), rs.getString("modalidad_id"), rs.getString("categoria_id"),
                rs.getString("tipo"), rs.getString("estado"), instantOf(rs, "creada_en"), instantOf(rs, "desde_en"),
                new Coordenada(rs.getDouble("lat"), rs.getDouble("lng")), doubleOf(rs, "distancia_ruta_m"),
                rs.getString("reconocida_por_id"), rs.getString("reconocida_por_nombre"),
                instantOf(rs, "reconocida_en"), rs.getString("resuelta_por_id"),
                rs.getString("resuelta_por_nombre"), instantOf(rs, "resuelta_en"), rs.getString("nota"),
                instantOf(rs, "auto_resuelta_en"));
    }

    private static Timestamp instantOf(Instant i) {
        return i == null ? null : Timestamp.from(i);
    }

    private static Double latitud(Coordenada c) {
        return c == null ? null : c.lat();
    }

    private static Double longitud(Coordenada c) {
        return c == null ? null : c.lng();
    }

    private static Instant instantOf(ResultSet rs, String columna) throws SQLException {
        Timestamp t = rs.getTimestamp(columna);
        return t == null ? null : t.toInstant();
    }

    private static Double doubleOf(ResultSet rs, String columna) throws SQLException {
        double v = rs.getDouble(columna);
        return rs.wasNull() ? null : v;
    }

    private static Coordenada coordenadaOf(ResultSet rs, String lat, String lng) throws SQLException {
        Double la = doubleOf(rs, lat);
        Double ln = doubleOf(rs, lng);
        return la == null || ln == null ? null : new Coordenada(la, ln);
    }
}
