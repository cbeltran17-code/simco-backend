package pe.simco.aqua.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import pe.simco.aqua.domain.Coordenada;
import pe.simco.aqua.dto.Sprint2Dto.AsignacionRuta;
import pe.simco.aqua.dto.Sprint2Dto.ParametrosSupervision;
import pe.simco.aqua.dto.Sprint2Dto.PuntoControl;
import pe.simco.aqua.dto.Sprint2Dto.Ruta;

@Repository
public class RutaRepository {
    private static final String COLUMNAS = """
            id, evento_id, nombre, cerrada, trazado::text AS trazado, puntos_control::text AS puntos,
            longitud_m, actualizada_en, actualizada_por_id
            """;
    private static final TypeReference<List<Coordenada>> TIPO_TRAZADO = new TypeReference<>() { };
    private static final TypeReference<List<PuntoControl>> TIPO_PUNTOS = new TypeReference<>() { };

    private final JdbcClient jdbc;
    private final ObjectMapper json;

    public RutaRepository(JdbcClient jdbc, ObjectMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    public List<Ruta> listar(String eventoId) {
        return jdbc.sql("SELECT " + COLUMNAS + " FROM rutas WHERE evento_id = ? ORDER BY nombre")
                .param(eventoId).query(this::mapearRuta).list();
    }

    public Optional<Ruta> buscar(String eventoId, String id) {
        return jdbc.sql("SELECT " + COLUMNAS + " FROM rutas WHERE evento_id = ? AND id = ?")
                .params(eventoId, id).query(this::mapearRuta).optional();
    }

    public boolean existeNombre(String eventoId, String nombre, String excluirId) {
        Long n = jdbc.sql("SELECT COUNT(*) FROM rutas WHERE evento_id = ? AND nombre = ? AND id <> ?")
                .params(eventoId, nombre, excluirId == null ? "" : excluirId).query(Long.class).single();
        return n > 0;
    }

    public void insertar(String eventoId, Ruta r) {
        jdbc.sql("""
                INSERT INTO rutas (id, evento_id, nombre, cerrada, trazado, puntos_control, longitud_m,
                                   actualizada_en, actualizada_por_id)
                VALUES (?, ?, ?, ?, CAST(? AS jsonb), CAST(? AS jsonb), ?, ?, ?)
                """)
                .params(r.id(), eventoId, r.nombre(), r.cerrada(), aJson(r.trazado()), aJson(r.puntosControl()),
                        r.longitudM(), Timestamp.from(r.actualizadaEn()), r.actualizadaPorId())
                .update();
    }

    public void actualizar(Ruta r) {
        jdbc.sql("""
                UPDATE rutas SET nombre = ?, cerrada = ?, trazado = CAST(? AS jsonb),
                       puntos_control = CAST(? AS jsonb), longitud_m = ?, actualizada_en = ?, actualizada_por_id = ?
                WHERE id = ?
                """)
                .params(r.nombre(), r.cerrada(), aJson(r.trazado()), aJson(r.puntosControl()), r.longitudM(),
                        Timestamp.from(r.actualizadaEn()), r.actualizadaPorId(), r.id())
                .update();
    }

    public void borrar(String id) {
        jdbc.sql("DELETE FROM rutas WHERE id = ?").param(id).update();
    }

    public boolean enUso(String rutaId) {
        Long n = jdbc.sql("SELECT COUNT(*) FROM ruta_distancias WHERE ruta_id = ?").param(rutaId)
                .query(Long.class).single();
        return n > 0;
    }

    public boolean distanciaExiste(String eventoId, String distanciaId) {
        Long n = jdbc.sql("SELECT COUNT(*) FROM distancias WHERE evento_id = ? AND id = ?")
                .params(eventoId, distanciaId).query(Long.class).single();
        return n > 0;
    }

    public List<AsignacionRuta> asignaciones(String eventoId) {
        return jdbc.sql("""
                SELECT rd.distancia_id, rd.ruta_id, rd.vueltas
                FROM ruta_distancias rd JOIN distancias d ON d.id = rd.distancia_id
                WHERE d.evento_id = ? ORDER BY rd.distancia_id
                """)
                .param(eventoId).query((rs, n) -> new AsignacionRuta(rs.getString(1), rs.getString(2), rs.getInt(3)))
                .list();
    }

    public Optional<AsignacionRuta> asignacionDe(String distanciaId) {
        return jdbc.sql("SELECT distancia_id, ruta_id, vueltas FROM ruta_distancias WHERE distancia_id = ?")
                .param(distanciaId)
                .query((rs, n) -> new AsignacionRuta(rs.getString(1), rs.getString(2), rs.getInt(3)))
                .optional();
    }

    public void asignar(AsignacionRuta a) {
        jdbc.sql("""
                INSERT INTO ruta_distancias (distancia_id, ruta_id, vueltas) VALUES (?, ?, ?)
                ON CONFLICT (distancia_id) DO UPDATE SET ruta_id = EXCLUDED.ruta_id, vueltas = EXCLUDED.vueltas
                """)
                .params(a.distanciaId(), a.rutaId(), a.vueltas()).update();
    }

    public void quitarAsignacion(String distanciaId) {
        jdbc.sql("DELETE FROM ruta_distancias WHERE distancia_id = ?").param(distanciaId).update();
    }

    public Optional<ParametrosSupervision> parametros(String eventoId) {
        return jdbc.sql("""
                SELECT evento_id, umbral_desvio_m, confirmaciones_desvio, umbral_resolucion_desvio_m,
                       detencion_segundos, movimiento_minimo_m, senal_perdida_segundos,
                       rezago_velocidad_minima_ms, rezago_tiempo_minimo_seg, margen_longitud_ruta_pct
                FROM parametros_supervision WHERE evento_id = ?
                """)
                .param(eventoId).query((rs, n) -> mapearParametros(rs)).optional();
    }

    public void guardarParametros(ParametrosSupervision p) {
        jdbc.sql("""
                INSERT INTO parametros_supervision (evento_id, umbral_desvio_m, confirmaciones_desvio,
                    umbral_resolucion_desvio_m, detencion_segundos, movimiento_minimo_m, senal_perdida_segundos,
                    rezago_velocidad_minima_ms, rezago_tiempo_minimo_seg, margen_longitud_ruta_pct)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (evento_id) DO UPDATE SET umbral_desvio_m = EXCLUDED.umbral_desvio_m,
                    confirmaciones_desvio = EXCLUDED.confirmaciones_desvio,
                    umbral_resolucion_desvio_m = EXCLUDED.umbral_resolucion_desvio_m,
                    detencion_segundos = EXCLUDED.detencion_segundos,
                    movimiento_minimo_m = EXCLUDED.movimiento_minimo_m,
                    senal_perdida_segundos = EXCLUDED.senal_perdida_segundos,
                    rezago_velocidad_minima_ms = EXCLUDED.rezago_velocidad_minima_ms,
                    rezago_tiempo_minimo_seg = EXCLUDED.rezago_tiempo_minimo_seg,
                    margen_longitud_ruta_pct = EXCLUDED.margen_longitud_ruta_pct
                """)
                .params(p.eventoId(), p.umbralDesvioM(), p.confirmacionesDesvio(), p.umbralResolucionDesvioM(),
                        p.detencionSegundos(), p.movimientoMinimoM(), p.senalPerdidaSegundos(),
                        p.rezagoVelocidadMinimaMs(), p.rezagoTiempoMinimoSeg(), p.margenLongitudRutaPct())
                .update();
    }

    private static ParametrosSupervision mapearParametros(ResultSet rs) throws SQLException {
        return new ParametrosSupervision(rs.getString(1), rs.getDouble(2), rs.getInt(3), rs.getDouble(4),
                rs.getInt(5), rs.getDouble(6), rs.getInt(7), rs.getDouble(8), rs.getInt(9), rs.getDouble(10));
    }

    private Ruta mapearRuta(ResultSet rs, int n) throws SQLException {
        return new Ruta(rs.getString("id"), rs.getString("evento_id"), rs.getString("nombre"),
                rs.getBoolean("cerrada"), leer(rs.getString("trazado"), TIPO_TRAZADO),
                leer(rs.getString("puntos"), TIPO_PUNTOS), rs.getDouble("longitud_m"),
                rs.getTimestamp("actualizada_en").toInstant(), rs.getString("actualizada_por_id"));
    }

    private String aJson(Object valor) {
        try {
            return json.writeValueAsString(valor);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo guardar la ruta.", e);
        }
    }

    private <T> T leer(String texto, TypeReference<T> tipo) {
        try {
            return json.readValue(texto, tipo);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("La ruta guardada no se puede leer.", e);
        }
    }
}
