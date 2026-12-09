package pe.simco.aqua.domain;

/** Mismo asunto y cuerpo que core/mock/plantilla-correo.ts. */
public final class PlantillaCorreo {
    public record Datos(String nombres, String numero, String evento, String fecha, String lugar,
                        String distancia, String modalidad, String categoria) { }

    public record Correo(String asunto, String cuerpo) { }

    private PlantillaCorreo() { }

    public static Correo confirmacion(Datos d) {
        String asunto = "Inscripción confirmada · " + d.evento() + " · N.° " + d.numero();
        String cuerpo = String.join("\n",
                "Hola " + d.nombres() + ",",
                "",
                "Validamos tu pago y tu inscripción quedó confirmada.",
                "",
                "N.° de inscripción: " + d.numero(),
                "Evento: " + d.evento(),
                "Fecha: " + Fechas.formatearLarga(d.fecha()),
                "Lugar: " + d.lugar(),
                "Distancia: " + d.distancia(),
                "Modalidad: " + d.modalidad(),
                "Categoría: " + d.categoria(),
                "",
                "Guarda este número: identifica tu inscripción en el evento.",
                "",
                "Equipo organizador",
                "SIMCO Aqua");
        return new Correo(asunto, cuerpo);
    }
}
