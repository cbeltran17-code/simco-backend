package pe.simco.aqua.repository;

import java.sql.Timestamp;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import pe.simco.aqua.domain.LecturaRastreo;
import pe.simco.aqua.dto.PosicionDto;

@Repository
public class PosicionRepository {
    private final JdbcClient jdbc;

    public PosicionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Los reintentos de la app repiten la hora de la lectura: no se duplica. */
    public void guardar(String eventoId, String dispositivoId, LecturaRastreo l) {
        jdbc.sql("""
                INSERT INTO posiciones (evento_id, dispositivo_id, latitud, longitud, precision_m, bateria, registrada_en)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (dispositivo_id, registrada_en) DO NOTHING
                """)
                .params(eventoId, dispositivoId, l.latitud(), l.longitud(), l.precision(), l.bateria(),
                        Timestamp.from(l.registradaEn()))
                .update();
    }

    public List<PosicionDto> ultimas(String eventoId) {
        return jdbc.sql("""
                SELECT DISTINCT ON (d.codigo)
                       d.codigo, pa.nombres || ' ' || pa.apellidos AS participante,
                       p.latitud, p.longitud, p.precision_m, p.bateria, p.registrada_en
                FROM posiciones p
                JOIN dispositivos_gps d ON d.id = p.dispositivo_id
                LEFT JOIN asignaciones a ON a.dispositivo_id = d.id AND a.activa
                LEFT JOIN participantes pa ON pa.id = a.participante_id
                WHERE p.evento_id = ?
                ORDER BY d.codigo, p.registrada_en DESC
                """)
                .param(eventoId)
                .query((rs, n) -> new PosicionDto(
                        rs.getString("codigo"), rs.getString("participante"),
                        rs.getDouble("latitud"), rs.getDouble("longitud"),
                        rs.getObject("precision_m", Double.class), rs.getObject("bateria", Integer.class),
                        rs.getTimestamp("registrada_en").toInstant(),
                        "https://www.google.com/maps?q=" + rs.getDouble("latitud") + "," + rs.getDouble("longitud")))
                .list();
    }
}
