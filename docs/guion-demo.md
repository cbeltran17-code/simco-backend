# Guion de demo de la API

Con la API levantada y datos recién creados. Las llamadas están en `api.http`.

1. Swagger y Mailpit abiertos.
2. Login como juez: ve el dashboard; `/inscripciones` responde `ACCESO_DENEGADO`.
3. Registro público con un recibo: queda `EN_REVISION`.
4. Repetir el registro: `DNI_DUPLICADO`.
5. Registro en 5 km, 30-39: `CUPO_AGOTADO`.
6. Login como admin y aprobar `i06`: el correo aparece en Mailpit.
7. Aprobar otra vez: `TRANSICION_INVALIDA`.
8. Lista de largada: ahora incluye a `i06`.
9. Asignar GPS a `p11` (pago pendiente): `PAGO_NO_CONFIRMADO`. Asignar a `p02`: correcto. Repetir: `GPS_PARTICIPANTE_YA_ASIGNADO`.
