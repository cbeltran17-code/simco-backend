# Cambios al contrato

Aplicados en el backend con la propuesta; requieren un ajuste en el frontend (ver `conectar-frontend.md`). Dime si prefieres otra cosa.

| # | Cambio | Motivo |
|---|---|---|
| C1 | `NO_AUTENTICADO` (401) y `ACCESO_DENEGADO` (403) | El contrato no define código para sesión inválida ni falta de permiso |
| C2 | `DEMASIADAS_SOLICITUDES` (429) y `ERROR_INTERNO` (500) | Límite de peticiones (§6) y fallos no previstos |
| C3 | Ruta `GET /archivos/recibos/{id}` | Sirve la URL firmada de `reciboPago.url`; el front no cambia |
| C4 | `GET/POST /public/rastreo/{clave}` y `GET /gps/posiciones` (tabla `posiciones`) | Usar el iPhone como GPS mientras no hay dispositivo IoT |
