package pe.simco.aqua.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import pe.simco.aqua.dto.Sprint2Dto.Largada;

@Repository
public class CompeticionRepository {
    /** Nadadores de un grupo: aprobados con GPS activo. */
    public record Conteo(String distanciaId, String modalidadId, int nadadores) { }

    public record Grupo(String distanciaId, String modalidadId) { }

    private final JdbcClient jdbc;

    public CompeticionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public boolean hayLargadas(String eventoId) {
        return contar("SELECT COUNT(*) FROM largadas WHERE evento_id = ?", eventoId) > 0;
    }

    public List<Largada> largadas(String eventoId) {
        return jdbc.sql("""
                SELECT distancia_id, modalidad_id, hora_largada, registrada_por_id
                FROM largadas WHERE evento_id = ? ORDER BY hora_largada
                """)
                .param(eventoId)
                .query((rs, n) -> new Largada(rs.getString(1), rs.getString(2),
                        rs.getTimestamp(3).toInstant(), rs.getString(4)))
                .list();
    }

    public boolean largadaExiste(String eventoId, String distanciaId, String modalidadId) {
        return contar("SELECT COUNT(*) FROM largadas WHERE evento_id = ? AND distancia_id = ? AND modalidad_id = ?",
                eventoId, distanciaId, modalidadId) > 0;
    }

    /** Devuelve false si el grupo ya estaba largado (carrera simultánea). */
    public boolean insertarLargada(String id, String eventoId, Largada l) {
        int filas = jdbc.sql("""
                INSERT INTO largadas (id, evento_id, distancia_id, modalidad_id, hora_largada, registrada_por_id)
                VALUES (?, ?, ?, ?, ?, ?)
                ON CONFLICT (evento_id, distancia_id, modalidad_id) DO NOTHING
                """)
                .params(id, eventoId, l.distanciaId(), l.modalidadId(), Timestamp.from(l.horaLargada()),
                        l.registradaPorId())
                .update();
        return filas == 1;
    }

    public Optional<Instant> finEn(String eventoId) {
        return jdbc.sql("SELECT fin_en FROM competiciones WHERE evento_id = ?")
                .param(eventoId)
                .query((rs, n) -> rs.getTimestamp(1).toInstant())
                .optional();
    }

    /** Devuelve false si el grupo ya estaba preparado. */
    public boolean preparar(String eventoId, String distanciaId, String modalidadId, Instant instante, String usuarioId) {
        return jdbc.sql("""
                INSERT INTO preparaciones (evento_id, distancia_id, modalidad_id, preparada_en, preparada_por_id)
                VALUES (?, ?, ?, ?, ?) ON CONFLICT DO NOTHING
                """)
                .params(eventoId, distanciaId, modalidadId, Timestamp.from(instante), usuarioId)
                .update() == 1;
    }

    public void quitarPreparacion(String eventoId, String distanciaId, String modalidadId) {
        jdbc.sql("DELETE FROM preparaciones WHERE evento_id = ? AND distancia_id = ? AND modalidad_id = ?")
                .params(eventoId, distanciaId, modalidadId).update();
    }

    public List<Grupo> preparados(String eventoId) {
        return jdbc.sql("SELECT distancia_id, modalidad_id FROM preparaciones WHERE evento_id = ?")
                .param(eventoId)
                .query((rs, n) -> new Grupo(rs.getString(1), rs.getString(2)))
                .list();
    }

    /** Vuelve la competencia a PROGRAMADO: quita las largadas y la finalización. */
    public void reiniciar(String eventoId) {
        jdbc.sql("DELETE FROM preparaciones WHERE evento_id = ?").params(eventoId).update();
        jdbc.sql("DELETE FROM largadas WHERE evento_id = ?").params(eventoId).update();
        jdbc.sql("DELETE FROM competiciones WHERE evento_id = ?").params(eventoId).update();
    }

    public void finalizar(String eventoId, Instant instante) {
        jdbc.sql("""
                INSERT INTO competiciones (evento_id, fin_en) VALUES (?, ?)
                ON CONFLICT (evento_id) DO UPDATE SET fin_en = EXCLUDED.fin_en
                """)
                .params(eventoId, Timestamp.from(instante)).update();
    }

    public List<Conteo> gruposConNadadores(String eventoId) {
        return jdbc.sql("""
                SELECT i.distancia_id, i.modalidad_id, COUNT(*)
                FROM inscripciones i
                JOIN asignaciones a ON a.participante_id = i.participante_id AND a.activa
                WHERE i.evento_id = ? AND i.estado = 'APROBADA'
                GROUP BY i.distancia_id, i.modalidad_id
                ORDER BY i.distancia_id, i.modalidad_id
                """)
                .param(eventoId)
                .query((rs, n) -> new Conteo(rs.getString(1), rs.getString(2), rs.getInt(3)))
                .list();
    }

    public boolean distanciaExiste(String eventoId, String distanciaId) {
        return contar("SELECT COUNT(*) FROM distancias WHERE evento_id = ? AND id = ?", eventoId, distanciaId) > 0;
    }

    public boolean modalidadExiste(String eventoId, String modalidadId) {
        return contar("SELECT COUNT(*) FROM modalidades WHERE evento_id = ? AND id = ?", eventoId, modalidadId) > 0;
    }

    private long contar(String sql, Object... params) {
        Long n = jdbc.sql(sql).params(params).query(Long.class).single();
        return n;
    }
}
