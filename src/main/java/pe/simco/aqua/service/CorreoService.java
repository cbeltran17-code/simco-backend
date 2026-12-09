package pe.simco.aqua.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import pe.simco.aqua.config.SimcoProperties;
import pe.simco.aqua.domain.PlantillaCorreo;
import pe.simco.aqua.dto.CorreoEnviadoDto;
import pe.simco.aqua.dto.InscripcionDetalleDto;
import pe.simco.aqua.entity.CorreoEnviado;
import pe.simco.aqua.entity.Evento;
import pe.simco.aqua.mapper.Mapper;
import pe.simco.aqua.repository.CorreoEnviadoRepository;

/** El fallo de envío no revierte la aprobación: el correo queda PENDIENTE y se reintenta. */
@Service
public class CorreoService {
    private static final Logger log = LoggerFactory.getLogger(CorreoService.class);
    private static final int MAXIMO_INTENTOS = 10;

    private final CorreoEnviadoRepository correos;
    private final EventoService eventos;
    private final JavaMailSender mail;
    private final SimcoProperties props;

    public CorreoService(CorreoEnviadoRepository correos, EventoService eventos, JavaMailSender mail,
            SimcoProperties props) {
        this.correos = correos;
        this.eventos = eventos;
        this.mail = mail;
        this.props = props;
    }

    public String registrar(InscripcionDetalleDto d, Instant fecha, String estado) {
        Evento evento = eventos.vigente();
        var plantilla = PlantillaCorreo.confirmacion(new PlantillaCorreo.Datos(d.participante().nombres(),
                d.numeroInscripcion(), evento.getNombre(), evento.getFecha().toString(), evento.getLugar(),
                d.distancia().nombre(), d.modalidad().nombre(), d.categoria().nombre()));
        CorreoEnviado c = new CorreoEnviado();
        c.setId(Ids.nuevo("mail"));
        c.setEventoId(evento.getId());
        c.setInscripcionId(d.id());
        c.setDestinatario(d.participante().email());
        c.setAsunto(plantilla.asunto());
        c.setCuerpo(plantilla.cuerpo());
        c.setFechaEnvio(fecha);
        c.setEstado(estado);
        correos.save(c);
        return c.getId();
    }

    public CorreoEnviadoDto enviar(String correoId) {
        CorreoEnviado c = correos.findById(correoId).orElseThrow();
        c.setIntentos(c.getIntentos() + 1);
        try {
            var mensaje = new SimpleMailMessage();
            mensaje.setFrom(props.correo().remitente());
            mensaje.setTo(c.getDestinatario());
            mensaje.setSubject(c.getAsunto());
            mensaje.setText(c.getCuerpo());
            mail.send(mensaje);
            c.setEstado("ENVIADO");
            c.setFechaEnvio(Instant.now());
        } catch (MailException e) {
            log.warn("No se pudo enviar el correo {} (intento {})", c.getId(), c.getIntentos());
        }
        return Mapper.dto(correos.save(c));
    }

    @Scheduled(fixedDelay = 60_000, initialDelay = 60_000)
    public void reintentar() {
        correos.findByEstadoAndIntentosLessThanAndFechaEnvioBefore("PENDIENTE", MAXIMO_INTENTOS,
                        Instant.now().minus(Duration.ofSeconds(60)))
                .forEach(c -> enviar(c.getId()));
    }

    public List<CorreoEnviadoDto> listar(String inscripcionId) {
        var lista = inscripcionId == null || inscripcionId.isEmpty()
                ? correos.findByEventoIdOrderByFechaEnvioDesc(eventos.vigente().getId())
                : correos.findByInscripcionIdOrderByFechaEnvioDesc(inscripcionId);
        return lista.stream().map(Mapper::dto).toList();
    }
}
