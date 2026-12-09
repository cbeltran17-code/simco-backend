package pe.simco.aqua.service;

import static pe.simco.aqua.exception.CodigoError.*;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import pe.simco.aqua.domain.Clasificador;
import pe.simco.aqua.domain.EstadoInscripcion;
import pe.simco.aqua.domain.Textos;
import pe.simco.aqua.dto.DatosParticipanteDto;
import pe.simco.aqua.entity.*;
import pe.simco.aqua.exception.ApiException;
import pe.simco.aqua.exception.CodigoError;
import pe.simco.aqua.repository.*;

/** Réplica en el servidor de core/mock/reglas.ts. Todo se ejecuta dentro de la transacción del llamador. */
@Component
public class ReglasInscripcion {
    private static final Pattern DNI = Pattern.compile("\\d{8}");
    private static final Pattern EMAIL = Pattern.compile("[^\\s@]+@[^\\s@]+\\.[^\\s@]+");
    private static final Pattern NOMBRE = Pattern.compile("\\p{L}[\\p{L}\\s'.-]*", Pattern.UNICODE_CHARACTER_CLASS);
    private static final List<String> TALLAS = List.of("XS", "S", "M", "L", "XL", "XXL");

    private final ParticipanteRepository participantes;
    private final InscripcionRepository inscripciones;
    private final CategoriaRepository categorias;
    private final DistanciaRepository distancias;
    private final ModalidadRepository modalidades;
    private final ConfiguracionCupoRepository cupos;
    private final ClubRepository clubes;

    public ReglasInscripcion(ParticipanteRepository participantes, InscripcionRepository inscripciones,
            CategoriaRepository categorias, DistanciaRepository distancias, ModalidadRepository modalidades,
            ConfiguracionCupoRepository cupos, ClubRepository clubes) {
        this.participantes = participantes;
        this.inscripciones = inscripciones;
        this.categorias = categorias;
        this.distancias = distancias;
        this.modalidades = modalidades;
        this.cupos = cupos;
        this.clubes = clubes;
    }

    public static boolean dniValido(String dni) {
        return dni != null && DNI.matcher(dni).matches();
    }

    public static void validarDatos(DatosParticipanteDto d) {
        if (d == null) throw new ApiException(VALIDACION, "Faltan los datos del participante.", "participante");
        if (!dniValido(d.dni())) {
            throw new ApiException(DNI_INVALIDO, "El DNI debe tener exactamente 8 dígitos numéricos.", "dni");
        }
        validarNombre(d.nombres(), "nombres", "los nombres");
        validarNombre(d.apellidos(), "apellidos", "los apellidos");
        if (!"MASCULINO".equals(d.genero()) && !"FEMENINO".equals(d.genero())) {
            throw new ApiException(VALIDACION, "Selecciona el género.", "genero");
        }
        String email = d.email() == null ? "" : d.email().strip();
        if (email.length() > 160 || !EMAIL.matcher(email).matches()) {
            throw new ApiException(VALIDACION, "Ingresa un correo electrónico válido.", "email");
        }
        String telefono = d.telefono() == null ? "" : d.telefono().strip();
        if (!telefono.isEmpty()
                && (telefono.length() > 30 || !telefono.replaceAll("[\\s+()-]", "").matches("\\d{7,15}"))) {
            throw new ApiException(VALIDACION, "El teléfono debe tener entre 7 y 15 dígitos.", "telefono");
        }
        if (d.tallaCamiseta() == null || !TALLAS.contains(d.tallaCamiseta())) {
            throw new ApiException(VALIDACION, "Selecciona la talla de camiseta.", "tallaCamiseta");
        }
    }

    private static void validarNombre(String valor, String campo, String etiqueta) {
        String v = Textos.normalizarEspacios(valor);
        if (v.length() < 2 || v.length() > 80 || !NOMBRE.matcher(v).matches()) {
            throw new ApiException(VALIDACION,
                    "Ingresa " + etiqueta + " (solo letras, entre 2 y 80 caracteres).", campo);
        }
    }

    public boolean dniEnUso(String eventoId, String dni, String excluirParticipanteId) {
        return participantes.findByEventoIdAndDni(eventoId, dni)
                .filter(p -> !p.getId().equals(excluirParticipanteId))
                .isPresent();
    }

    public void exigirDniLibre(String eventoId, String dni, String excluirParticipanteId) {
        if (dniEnUso(eventoId, dni, excluirParticipanteId)) {
            throw new ApiException(DNI_DUPLICADO, "Ya existe una inscripción con el DNI " + dni + " en este evento.",
                    "dni");
        }
    }

    /** Devuelve el id de la categoría a la fecha del evento. */
    public String clasificar(Evento evento, String fechaNacimiento) {
        var rangos = categorias.findByEventoIdOrderByEdadMin(evento.getId()).stream()
                .map(c -> new Clasificador.Rango(c.getId(), c.getEdadMin(), c.getEdadMax()))
                .toList();
        var r = Clasificador.clasificar(fechaNacimiento == null ? null : fechaNacimiento.strip(),
                evento.getFecha().toString(), rangos, evento.getEdadMinima());
        if (!r.ok()) {
            throw new ApiException(CodigoError.valueOf(r.error().name()),
                    Clasificador.mensaje(r.error(), evento.getEdadMinima()), "fechaNacimiento");
        }
        return r.categoria().id();
    }

    /** Devuelve la configuración con la fila bloqueada (SELECT ... FOR UPDATE). */
    public ConfiguracionCupo exigirConfiguracion(String eventoId, String distanciaId, String modalidadId,
            String categoriaId) {
        return cupos.bloquear(eventoId, distanciaId, modalidadId, categoriaId)
                .orElseThrow(() -> new ApiException(COMBINACION_NO_DISPONIBLE,
                        "La combinación " + nombres(distanciaId, modalidadId, categoriaId)
                                + " no está disponible en este evento.", "distanciaId"));
    }

    public void exigirCupo(ConfiguracionCupo cfg, String excluirInscripcionId) {
        var estados = Arrays.stream(EstadoInscripcion.values()).filter(EstadoInscripcion::ocupaCupo).toList();
        long ocupados = inscripciones.contarOcupados(cfg.getEventoId(), cfg.getDistanciaId(), cfg.getModalidadId(),
                cfg.getCategoriaId(), estados, excluirInscripcionId == null ? "" : excluirInscripcionId);
        if (ocupados >= cfg.getCupoMaximo()) {
            throw new ApiException(CUPO_AGOTADO,
                    "Cupo agotado para " + nombres(cfg.getDistanciaId(), cfg.getModalidadId(), cfg.getCategoriaId())
                            + " (" + ocupados + " de " + cfg.getCupoMaximo() + "). Elige otra combinación.",
                    "distanciaId");
        }
    }

    private String nombres(String distanciaId, String modalidadId, String categoriaId) {
        return distancias.findById(String.valueOf(distanciaId)).map(Distancia::getNombre).orElse(distanciaId) + " · "
                + modalidades.findById(String.valueOf(modalidadId)).map(Modalidad::getNombre).orElse(modalidadId)
                + " · " + categorias.findById(categoriaId).map(Categoria::getNombre).orElse(categoriaId);
    }

    /** Crea el club o reutiliza el existente. Va al final: es el único efecto antes de guardar. */
    public String resolverClub(String eventoId, DatosParticipanteDto d) {
        String nuevo = Textos.normalizarEspacios(d.clubNuevo());
        if (!nuevo.isEmpty()) {
            if (nuevo.length() < 2 || nuevo.length() > 60) {
                throw new ApiException(CLUB_INVALIDO, "El nombre del club debe tener entre 2 y 60 caracteres.",
                        "clubNuevo");
            }
            String normalizado = Textos.normalizar(nuevo);
            clubes.insertarSiNoExiste(Ids.nuevo("cl"), eventoId, nuevo, normalizado);
            return clubes.findByEventoIdAndNombreNormalizado(eventoId, normalizado).orElseThrow().getId();
        }
        if (d.clubId() != null && !d.clubId().isEmpty()) {
            return clubes.findById(d.clubId())
                    .filter(c -> c.getEventoId().equals(eventoId))
                    .orElseThrow(() -> new ApiException(CLUB_INVALIDO, "El club seleccionado no existe.", "clubId"))
                    .getId();
        }
        return null;
    }

    public static void copiarDatos(Participante p, DatosParticipanteDto d, String clubId) {
        p.setDni(d.dni());
        p.setNombres(Textos.normalizarEspacios(d.nombres()));
        p.setApellidos(Textos.normalizarEspacios(d.apellidos()));
        p.setFechaNacimiento(Clasificador.parseFecha(d.fechaNacimiento().strip()).orElseThrow());
        p.setGenero(d.genero());
        p.setEmail(d.email().strip().toLowerCase(java.util.Locale.ROOT));
        String telefono = d.telefono() == null ? "" : d.telefono().strip();
        p.setTelefono(telefono.isEmpty() ? null : telefono);
        p.setClubId(clubId);
        p.setTallaCamiseta(d.tallaCamiseta());
    }
}
