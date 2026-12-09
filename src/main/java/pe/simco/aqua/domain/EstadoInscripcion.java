package pe.simco.aqua.domain;

public enum EstadoInscripcion {
    PENDIENTE_PAGO, EN_REVISION, APROBADA, RECHAZADA;

    /** Todas menos RECHAZADA ocupan cupo. */
    public boolean ocupaCupo() { return this != RECHAZADA; }

    /** Texto para HU-04; null cuando el pago está confirmado. */
    public String motivoPagoNoConfirmado(String motivoRechazo) {
        return switch (this) {
            case APROBADA -> null;
            case PENDIENTE_PAGO -> "Pago pendiente: aún no se ha adjuntado el recibo de pago.";
            case EN_REVISION -> "Pago en revisión: falta que el administrador valide el recibo.";
            case RECHAZADA -> "Pago rechazado: " + (motivoRechazo != null ? motivoRechazo : "sin motivo registrado");
        };
    }
}
