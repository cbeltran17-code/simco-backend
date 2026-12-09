package pe.simco.aqua.mapper;

import pe.simco.aqua.dto.*;
import pe.simco.aqua.entity.*;

/** Las entidades nunca salen de la capa de servicio. */
public final class Mapper {
    private Mapper() { }

    public static UsuarioDto dto(Usuario u) {
        return new UsuarioDto(u.getId(), u.getNombre(), u.getEmail(), u.getRol(), u.isActivo());
    }

    public static EventoDto dto(Evento e) {
        return new EventoDto(e.getId(), e.getNombre(), e.getFecha(), e.getLugar(), e.getDescripcion(),
                e.getEdadMinima(), e.isActivo());
    }

    public static DistanciaDto dto(Distancia d) {
        return new DistanciaDto(d.getId(), d.getNombre(), d.getMetros());
    }

    public static ModalidadDto dto(Modalidad m) {
        return new ModalidadDto(m.getId(), m.getNombre(), m.getDescripcion(), m.getOrden());
    }

    public static CategoriaDto dto(Categoria c) {
        return new CategoriaDto(c.getId(), c.getNombre(), c.getEdadMin(), c.getEdadMax());
    }

    public static ConfiguracionCupoDto dto(ConfiguracionCupo c) {
        return new ConfiguracionCupoDto(c.getId(), c.getEventoId(), c.getDistanciaId(), c.getModalidadId(),
                c.getCategoriaId(), c.getCupoMaximo());
    }

    public static ClubDto dto(Club c) {
        return c == null ? null : new ClubDto(c.getId(), c.getNombre());
    }

    public static ParticipanteDto dto(Participante p) {
        return new ParticipanteDto(p.getId(), p.getDni(), p.getNombres(), p.getApellidos(), p.getFechaNacimiento(),
                p.getGenero(), p.getEmail(), p.getTelefono(), p.getClubId(), p.getTallaCamiseta(), p.getNacionalidad());
    }

    public static CorreoEnviadoDto dto(CorreoEnviado c) {
        return new CorreoEnviadoDto(c.getId(), c.getInscripcionId(), c.getDestinatario(), c.getAsunto(),
                c.getCuerpo(), c.getFechaEnvio());
    }

    public static DispositivoGpsDto dto(DispositivoGps d) {
        return d == null ? null
                : new DispositivoGpsDto(d.getId(), d.getCodigo(), d.getModelo(), d.getBateria(), d.getEstado());
    }

    public static AsignacionDto dto(Asignacion a) {
        return a == null ? null : new AsignacionDto(a.getId(), a.getParticipanteId(), a.getDispositivoId(),
                a.getEventoId(), a.getFechaAsignacion(), a.isActiva());
    }
}
