package pe.simco.aqua.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.simco.aqua.domain.EstadoInscripcion;
import pe.simco.aqua.domain.ListaLargada;
import pe.simco.aqua.domain.OrdenEspanol;
import pe.simco.aqua.repository.InscripcionRepository;

@Service
@Transactional(readOnly = true)
public class ListaLargadaService {
    private final EventoService eventos;
    private final InscripcionRepository inscripciones;
    private final InscripcionVista vista;

    public ListaLargadaService(EventoService eventos, InscripcionRepository inscripciones, InscripcionVista vista) {
        this.eventos = eventos;
        this.inscripciones = inscripciones;
        this.vista = vista;
    }

    public List<ListaLargada.Grupo> generar() {
        String eventoId = eventos.vigente().getId();
        var aprobadas = inscripciones.findByEventoId(eventoId).stream()
                .filter(i -> i.getEstado() == EstadoInscripcion.APROBADA)
                .toList();
        var entradas = vista.detalles(eventoId, aprobadas).stream()
                .map(d -> new ListaLargada.Entrada(d.id(), d.numeroInscripcion(), d.participante().dni(),
                        d.participante().apellidos(), d.participante().nombres(), d.participante().genero(),
                        d.club() == null ? null : d.club().nombre(),
                        new ListaLargada.Distancia(d.distancia().id(), d.distancia().nombre(), d.distancia().metros()),
                        new ListaLargada.Modalidad(d.modalidad().id(), d.modalidad().nombre(),
                                d.modalidad().descripcion(), d.modalidad().orden()),
                        new ListaLargada.Categoria(d.categoria().id(), d.categoria().nombre(),
                                d.categoria().edadMin(), d.categoria().edadMax())))
                .toList();
        return ListaLargada.generar(entradas, OrdenEspanol.INSTANCIA);
    }
}
