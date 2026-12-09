package pe.simco.aqua.service;

import org.springframework.stereotype.Service;
import pe.simco.aqua.entity.Evento;
import pe.simco.aqua.exception.ApiException;
import pe.simco.aqua.repository.EventoRepository;

@Service
public class EventoService {
    private final EventoRepository eventos;

    public EventoService(EventoRepository eventos) {
        this.eventos = eventos;
    }

    public Evento vigente() {
        return eventos.findByActivoTrue().orElseThrow(() -> ApiException.noEncontrado("No hay un evento vigente."));
    }
}
