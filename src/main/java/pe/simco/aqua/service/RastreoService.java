package pe.simco.aqua.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.simco.aqua.config.SimcoProperties;
import pe.simco.aqua.domain.LecturaRastreo;
import pe.simco.aqua.dto.PosicionDto;
import pe.simco.aqua.exception.ApiException;
import pe.simco.aqua.exception.CodigoError;
import pe.simco.aqua.repository.DispositivoGpsRepository;
import pe.simco.aqua.repository.PosicionRepository;

@Service
public class RastreoService {
    private final SimcoProperties props;
    private final EventoService eventos;
    private final DispositivoGpsRepository dispositivos;
    private final PosicionRepository posiciones;

    public RastreoService(SimcoProperties props, EventoService eventos, DispositivoGpsRepository dispositivos,
                          PosicionRepository posiciones) {
        this.props = props;
        this.eventos = eventos;
        this.dispositivos = dispositivos;
        this.posiciones = posiciones;
    }

    @Transactional
    public void registrar(String clave, LecturaRastreo lectura) {
        if (!MessageDigest.isEqual(clave.getBytes(StandardCharsets.UTF_8),
                props.rastreo().clave().getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(CodigoError.NO_AUTENTICADO, "Clave de rastreo incorrecta.");
        }
        String evento = eventos.vigente().getId();
        var dispositivo = dispositivos.findByEventoIdOrderByCodigo(evento).stream()
                .filter(d -> d.getCodigo().equalsIgnoreCase(lectura.codigo()))
                .findFirst()
                .orElseThrow(() -> ApiException.noEncontrado("No existe un dispositivo con ese código."));
        if (lectura.latitud() == null || lectura.longitud() == null) return;
        if (Math.abs(lectura.latitud()) > 90 || Math.abs(lectura.longitud()) > 180) {
            throw new ApiException(CodigoError.VALIDACION, "Coordenadas fuera de rango.");
        }
        if (lectura.bateria() != null) dispositivo.setBateria(lectura.bateria());
        posiciones.guardar(evento, dispositivo.getId(), lectura);
    }

    @Transactional(readOnly = true)
    public List<PosicionDto> ultimas() {
        return posiciones.ultimas(eventos.vigente().getId());
    }
}
