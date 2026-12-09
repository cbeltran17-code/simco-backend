package pe.simco.aqua.storage;

/** Los recibos viven fuera de la BD; esta interfaz permite cambiar de destino (disco, nube). */
public interface AlmacenamientoArchivos {
    String guardar(byte[] contenido, String extension);

    byte[] leer(String clave);

    void eliminar(String clave);
}
