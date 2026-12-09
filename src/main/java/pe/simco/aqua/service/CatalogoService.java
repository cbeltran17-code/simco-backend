package pe.simco.aqua.service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.simco.aqua.domain.OrdenEspanol;
import pe.simco.aqua.domain.ReglasCupo;
import pe.simco.aqua.dto.*;
import pe.simco.aqua.entity.*;
import pe.simco.aqua.mapper.Mapper;
import pe.simco.aqua.repository.*;

@Service
@Transactional(readOnly = true)
public class CatalogoService {
    private final EventoService eventos;
    private final DistanciaRepository distancias;
    private final ModalidadRepository modalidades;
    private final CategoriaRepository categorias;
    private final ConfiguracionCupoRepository cupos;
    private final ClubRepository clubes;
    private final InscripcionRepository inscripciones;

    public CatalogoService(EventoService eventos, DistanciaRepository distancias, ModalidadRepository modalidades,
            CategoriaRepository categorias, ConfiguracionCupoRepository cupos, ClubRepository clubes,
            InscripcionRepository inscripciones) {
        this.eventos = eventos;
        this.distancias = distancias;
        this.modalidades = modalidades;
        this.categorias = categorias;
        this.cupos = cupos;
        this.clubes = clubes;
        this.inscripciones = inscripciones;
    }

    public EventoDto evento() {
        return Mapper.dto(eventos.vigente());
    }

    public List<DistanciaDto> distancias() {
        return distancias.findByEventoIdOrderByMetros(eventos.vigente().getId()).stream().map(Mapper::dto).toList();
    }

    public List<ModalidadDto> modalidades() {
        return modalidades.findByEventoIdOrderByOrden(eventos.vigente().getId()).stream().map(Mapper::dto).toList();
    }

    public List<CategoriaDto> categorias() {
        return categorias.findByEventoIdOrderByEdadMin(eventos.vigente().getId()).stream().map(Mapper::dto).toList();
    }

    public List<ClubDto> clubes() {
        return clubes.findByEventoId(eventos.vigente().getId()).stream()
                .sorted(Comparator.comparing(Club::getNombre, OrdenEspanol.INSTANCIA))
                .map(Mapper::dto).toList();
    }

    public List<ConfiguracionCupoDto> configuracionCupos() {
        String eventoId = eventos.vigente().getId();
        Map<String, ConfiguracionCupo> porId = cupos.findByEventoId(eventoId).stream()
                .collect(Collectors.toMap(ConfiguracionCupo::getId, Function.identity()));
        return estadoCupos().stream().map(c -> Mapper.dto(porId.get(c.configuracionId()))).toList();
    }

    public List<CupoEstadoDto> estadoCupos() {
        String eventoId = eventos.vigente().getId();
        Map<String, Long> ocupados = inscripciones.findByEventoId(eventoId).stream()
                .filter(i -> i.getEstado().ocupaCupo())
                .collect(Collectors.groupingBy(
                        i -> i.getDistanciaId() + "|" + i.getModalidadId() + "|" + i.getCategoriaId(),
                        Collectors.counting()));
        List<ReglasCupo.Cupo> lista = cupos.findByEventoId(eventoId).stream().map(c -> {
            int n = ocupados.getOrDefault(
                    c.getDistanciaId() + "|" + c.getModalidadId() + "|" + c.getCategoriaId(), 0L).intValue();
            return new ReglasCupo.Cupo(c.getId(), c.getDistanciaId(), c.getModalidadId(), c.getCategoriaId(),
                    c.getCupoMaximo(), n, Math.max(c.getCupoMaximo() - n, 0));
        }).toList();
        return ReglasCupo.ordenar(lista,
                        distancias.findByEventoIdOrderByMetros(eventoId).stream()
                                .collect(Collectors.toMap(Distancia::getId, Distancia::getMetros)),
                        modalidades.findByEventoIdOrderByOrden(eventoId).stream()
                                .collect(Collectors.toMap(Modalidad::getId, Modalidad::getOrden)),
                        categorias.findByEventoIdOrderByEdadMin(eventoId).stream()
                                .collect(Collectors.toMap(Categoria::getId, Categoria::getEdadMin)))
                .stream()
                .map(c -> new CupoEstadoDto(c.configuracionId(), c.distanciaId(), c.modalidadId(), c.categoriaId(),
                        c.cupoMaximo(), c.ocupados(), c.disponibles()))
                .toList();
    }
}
