package pe.simco.aqua.service;

import static pe.simco.aqua.exception.CodigoError.*;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import pe.simco.aqua.domain.EstadoInscripcion;
import pe.simco.aqua.domain.Textos;
import pe.simco.aqua.dto.*;
import pe.simco.aqua.entity.*;
import pe.simco.aqua.exception.ApiException;
import pe.simco.aqua.repository.*;

@Service
@Transactional
public class InscripcionService {
    private final EventoService eventos;
    private final EventoRepository eventoRepo;
    private final InscripcionRepository inscripciones;
    private final ParticipanteRepository participantes;
    private final ReciboRepository recibos;
    private final ReglasInscripcion reglas;
    private final ReciboService reciboService;
    private final InscripcionVista vista;
    private final CorreoService correos;

    public InscripcionService(EventoService eventos, EventoRepository eventoRepo,
            InscripcionRepository inscripciones, ParticipanteRepository participantes, ReciboRepository recibos,
            ReglasInscripcion reglas, ReciboService reciboService, InscripcionVista vista, CorreoService correos) {
        this.eventos = eventos;
        this.eventoRepo = eventoRepo;
        this.inscripciones = inscripciones;
        this.participantes = participantes;
        this.recibos = recibos;
        this.reglas = reglas;
        this.reciboService = reciboService;
        this.vista = vista;
        this.correos = correos;
    }

    @Transactional(readOnly = true)
    public boolean dniDisponible(String dni, String excluirParticipanteId) {
        if (!ReglasInscripcion.dniValido(dni)) {
            throw new ApiException(DNI_INVALIDO, "El DNI debe tener exactamente 8 dígitos numéricos.", "dni");
        }
        return !reglas.dniEnUso(eventos.vigente().getId(), dni, excluirParticipanteId);
    }

    /** Orden del §5: términos, datos, DNI, edad, combinación, cupo, recibo, club y guardado. */
    public InscripcionDetalleDto registrar(RegistrarInscripcionDto dto, MultipartFile archivo, boolean publico) {
        if (dto == null || !Boolean.TRUE.equals(dto.aceptaTerminos())) {
            throw new ApiException(TERMINOS_NO_ACEPTADOS, "Debes aceptar los términos y condiciones para inscribirte.",
                    "aceptaTerminos");
        }
        DatosParticipanteDto datos = dto.participante();
        ReglasInscripcion.validarDatos(datos);
        Evento evento = eventos.vigente();
        reglas.exigirDniLibre(evento.getId(), datos.dni(), null);
        String categoriaId = reglas.clasificar(evento, datos.fechaNacimiento());
        ConfiguracionCupo cfg = reglas.exigirConfiguracion(evento.getId(), dto.distanciaId(), dto.modalidadId(),
                categoriaId);
        reglas.exigirCupo(cfg, null);
        if (publico && archivo == null) {
            throw new ApiException(RECIBO_REQUERIDO, "Adjunta el recibo de pago para completar tu inscripción.",
                    "recibo");
        }
        ReciboService.Archivo recibo = archivo == null ? null : reciboService.validar(archivo);

        Participante p = new Participante();
        p.setId(Ids.nuevo("p"));
        p.setEventoId(evento.getId());
        ReglasInscripcion.copiarDatos(p, datos, reglas.resolverClub(evento.getId(), datos));
        participantes.saveAndFlush(p);

        Inscripcion i = new Inscripcion();
        i.setId(Ids.nuevo("i"));
        i.setEventoId(evento.getId());
        i.setNumeroInscripcion(siguienteNumero(evento));
        i.setParticipanteId(p.getId());
        i.setDistanciaId(dto.distanciaId());
        i.setModalidadId(dto.modalidadId());
        i.setCategoriaId(categoriaId);
        i.setEstado(recibo == null ? EstadoInscripcion.PENDIENTE_PAGO : EstadoInscripcion.EN_REVISION);
        i.setFechaInscripcion(Instant.now());
        inscripciones.saveAndFlush(i);
        if (recibo != null) reciboService.guardar(i, recibo);
        return vista.detalle(i);
    }

    private String siguienteNumero(Evento evento) {
        eventoRepo.avanzarNumero(evento.getId());
        return "%s-%04d".formatted(evento.getPrefijoNumero(), eventoRepo.ultimoNumero(evento.getId()));
    }

    @Transactional(readOnly = true)
    public List<InscripcionDetalleDto> listar(EstadoInscripcion estado, String distanciaId, String modalidadId,
            String categoriaId, String q) {
        String eventoId = eventos.vigente().getId();
        String texto = Textos.normalizar(q);
        var filtradas = inscripciones.findByEventoId(eventoId).stream()
                .filter(i -> estado == null || i.getEstado() == estado)
                .filter(i -> vacio(distanciaId) || i.getDistanciaId().equals(distanciaId))
                .filter(i -> vacio(modalidadId) || i.getModalidadId().equals(modalidadId))
                .filter(i -> vacio(categoriaId) || i.getCategoriaId().equals(categoriaId))
                .sorted(Comparator.comparing(Inscripcion::getNumeroInscripcion).reversed())
                .toList();
        return vista.detalles(eventoId, filtradas).stream()
                .filter(d -> texto.isEmpty() || Textos.normalizar(d.participante().nombres() + " "
                        + d.participante().apellidos() + " " + d.participante().dni() + " "
                        + d.numeroInscripcion()).contains(texto))
                .toList();
    }

    private static boolean vacio(String s) {
        return s == null || s.isEmpty();
    }

    @Transactional(readOnly = true)
    public InscripcionDetalleDto obtener(String id) {
        return vista.detalle(inscripciones.findById(id).orElseThrow(InscripcionService::noExiste));
    }

    /** Si algo falla no cambia nada: el recibo se valida antes de modificar. */
    public InscripcionDetalleDto actualizar(String id, ActualizarInscripcionDto dto, MultipartFile archivo) {
        Inscripcion i = bloquear(id);
        ReciboService.Archivo recibo = archivo == null ? null : reciboService.validar(archivo);
        if (dto != null) aplicarCambios(i, dto.participante(), dto.distanciaId(), dto.modalidadId());
        if (recibo != null) aplicarRecibo(i, recibo);
        return vista.detalle(i);
    }

    /** Edición desde /participantes/{id}. */
    public void actualizarParticipante(Participante p, DatosParticipanteDto datos) {
        var ins = inscripciones.bloquearPorParticipante(p.getId());
        if (ins.isPresent()) {
            aplicarCambios(ins.get(), datos, null, null);
        } else {
            ReglasInscripcion.validarDatos(datos);
            reglas.exigirDniLibre(p.getEventoId(), datos.dni(), p.getId());
            reglas.clasificar(eventos.vigente(), datos.fechaNacimiento());
            ReglasInscripcion.copiarDatos(p, datos, reglas.resolverClub(p.getEventoId(), datos));
            participantes.saveAndFlush(p);
        }
    }

    private void aplicarCambios(Inscripcion i, DatosParticipanteDto datos, String distancia, String modalidad) {
        Participante p = participantes.findById(i.getParticipanteId()).orElseThrow();
        if (datos != null) {
            ReglasInscripcion.validarDatos(datos);
            reglas.exigirDniLibre(i.getEventoId(), datos.dni(), p.getId());
        }
        String nacimiento = datos != null ? datos.fechaNacimiento() : p.getFechaNacimiento().toString();
        String categoriaId = reglas.clasificar(eventos.vigente(), nacimiento);
        String distanciaId = distancia != null ? distancia : i.getDistanciaId();
        String modalidadId = modalidad != null ? modalidad : i.getModalidadId();
        ConfiguracionCupo cfg = reglas.exigirConfiguracion(i.getEventoId(), distanciaId, modalidadId, categoriaId);
        boolean cambia = !distanciaId.equals(i.getDistanciaId()) || !modalidadId.equals(i.getModalidadId())
                || !categoriaId.equals(i.getCategoriaId());
        if (cambia && i.getEstado().ocupaCupo()) reglas.exigirCupo(cfg, i.getId());

        if (datos != null) {
            ReglasInscripcion.copiarDatos(p, datos, reglas.resolverClub(i.getEventoId(), datos));
            participantes.saveAndFlush(p);
        }
        i.setDistanciaId(distanciaId);
        i.setModalidadId(modalidadId);
        i.setCategoriaId(categoriaId);
    }

    public InscripcionDetalleDto adjuntarRecibo(String id, MultipartFile archivo) {
        Inscripcion i = bloquear(id);
        exigirNoAprobada(i);
        aplicarRecibo(i, reciboService.validar(archivo));
        return vista.detalle(i);
    }

    private void exigirNoAprobada(Inscripcion i) {
        if (i.getEstado() == EstadoInscripcion.APROBADA) {
            throw new ApiException(TRANSICION_INVALIDA,
                    "La inscripción ya fue aprobada; no se puede reemplazar el recibo.");
        }
    }

    private void aplicarRecibo(Inscripcion i, ReciboService.Archivo recibo) {
        exigirNoAprobada(i);
        if (i.getEstado() == EstadoInscripcion.RECHAZADA) {
            reglas.exigirCupo(reglas.exigirConfiguracion(i.getEventoId(), i.getDistanciaId(), i.getModalidadId(),
                    i.getCategoriaId()), i.getId());
        }
        reciboService.guardar(i, recibo);
        i.setEstado(EstadoInscripcion.EN_REVISION);
        i.setMotivoRechazo(null);
        i.setFechaRevision(null);
        i.setRevisadoPorId(null);
    }

    /** Devuelve el id del correo registrado; el envío ocurre después de confirmar la transacción. */
    public String aprobar(String id, String usuarioId) {
        Inscripcion i = bloquear(id);
        if (i.getEstado() != EstadoInscripcion.EN_REVISION) {
            throw new ApiException(TRANSICION_INVALIDA, "Solo se pueden aprobar inscripciones en revisión.");
        }
        if (recibos.findByInscripcionId(id).isEmpty()) {
            throw new ApiException(RECIBO_REQUERIDO, "No se puede aprobar sin un recibo de pago adjunto.");
        }
        i.setEstado(EstadoInscripcion.APROBADA);
        i.setMotivoRechazo(null);
        i.setFechaRevision(Instant.now());
        i.setRevisadoPorId(usuarioId);
        return correos.registrar(vista.detalle(i), Instant.now(), "PENDIENTE");
    }

    public InscripcionDetalleDto rechazar(String id, String motivo, String usuarioId) {
        Inscripcion i = bloquear(id);
        if (i.getEstado() != EstadoInscripcion.EN_REVISION) {
            throw new ApiException(TRANSICION_INVALIDA, "Solo se pueden rechazar inscripciones en revisión.");
        }
        String texto = motivo == null ? "" : motivo.strip();
        if (texto.length() < 5) {
            throw new ApiException(MOTIVO_REQUERIDO, "Indica el motivo del rechazo (mínimo 5 caracteres).", "motivo");
        }
        if (texto.length() > 300) {
            throw new ApiException(VALIDACION, "El motivo no puede superar los 300 caracteres.", "motivo");
        }
        i.setEstado(EstadoInscripcion.RECHAZADA);
        i.setMotivoRechazo(texto);
        i.setFechaRevision(Instant.now());
        i.setRevisadoPorId(usuarioId);
        return vista.detalle(i);
    }

    private Inscripcion bloquear(String id) {
        return inscripciones.bloquear(id).orElseThrow(InscripcionService::noExiste);
    }

    private static ApiException noExiste() {
        return ApiException.noEncontrado("Inscripción no encontrada.");
    }
}
