# Decisiones del backend

- **Testcontainers y no H2:** hay índices únicos parciales, `ON CONFLICT` y `SELECT … FOR UPDATE`, que H2 no reproduce igual.
- **Cupo concurrente:** se bloquea la fila de `configuracion_cupos` y se cuenta dentro de la misma transacción.
- **Número de inscripción:** contador en `eventos`; el `UPDATE` serializa las altas.
- **Transiciones:** la inscripción se lee con bloqueo; el segundo administrador recibe `TRANSICION_INVALIDA`.
- **GPS 1:1:** validación en el servicio e índices únicos parciales en la BD.
- **Correo:** se registra `PENDIENTE` en la transacción de aprobación y se envía después. Si falla, se reintenta cada minuto, hasta 10 veces. La API no expone el estado; `fechaEnvio` es la de registro hasta que se envía.
- **Recibos:** en disco (`AlmacenamientoArchivos` es intercambiable), URL con HMAC y 10 minutos de vida, tipo por magic bytes. Los SVG solo existen en la semilla y se sirven con CSP `sandbox`.
- **Orden A-Z:** ICU4J (`es`, fuerza primaria), equivalente a `localeCompare` del front.
- **Entidades sin asociaciones JPA:** guardan ids; las vistas cargan por lotes.
- **Límite de peticiones:** en memoria, por IP, en login y `/public/inscripciones/**`. Sin captcha.
- **Evento:** la semilla conserva el 2026-11-15 del front; no hay cierre de inscripciones por fecha.
- **APROBADA:** se pueden editar sus datos, como en el mock; no se puede cambiar el recibo.
- **Semilla:** en `db/seed`, generada desde `seed-data.ts`; solo perfiles dev y test.
- **Maven wrapper:** `mvnw` y `mvnw.cmd` son lanzadores mínimos propios, no los oficiales de Apache.
- **Alcance de pruebas de interfaz:** las funciones de `core/utils` que solo usa la UI (nivel de cupo, tamaño, días) se portaron a `domain` para tener los mismos casos.
