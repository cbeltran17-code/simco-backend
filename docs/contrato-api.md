# Matriz rol-endpoint

Prefijo `/api`. P = público.

| Método y ruta | P | ADMIN | JUEZ | ORGANIZADOR |
|---|---|---|---|---|
| POST /auth/login | x | | | |
| GET /catalogos/{evento, distancias, modalidades, categorias, configuracion-cupos, clubes} | x | | | |
| GET /public/inscripciones/dni-disponible | x | | | |
| GET /public/cupos | x | | | |
| POST /public/inscripciones | x | | | |
| GET, POST /inscripciones | | x | | |
| GET, PATCH /inscripciones/{id} | | x | | |
| PUT /inscripciones/{id}/recibo | | x | | |
| POST /inscripciones/{id}/{aprobar, rechazar} | | x | | |
| GET /lista-largada, /correos | | x | | |
| GET /participantes, GET y PUT /participantes/{id} | | x | | |
| GET /dispositivos, /gps/candidatos | | x | | x |
| POST /asignaciones, PATCH /asignaciones/{id}/liberar | | x | | x |
| GET /dashboard/resumen | | x | x | x |
| GET /archivos/recibos/{id}?expira=&firma= | con firma | | | |

La última ruta no está en el contrato: es la que sirve `reciboPago.url`.
