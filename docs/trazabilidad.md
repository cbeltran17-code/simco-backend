# Trazabilidad

| HU | Endpoints | Prueba | Pantalla (ruta del front) |
|---|---|---|---|
| HU-03 | POST /auth/login | AuthTest | /login |
| HU-01 | /catalogos/*, /public/*, POST /inscripciones | InscripcionPublicaTest, ClasificadorTest, ReglasReciboTest | /inscripcion, /inscripciones/nueva |
| HU-02 | /inscripciones/**, /participantes/** | GestionTest, ReglasCupoTest | /inscripciones, /inscripciones/:id, /inscripciones/:id/editar, /participantes, /inscripciones/cupos |
| HU-02 | GET /correos | GestionTest | /correos |
| HU-02 | GET /lista-largada | ListaLargadaTest, GestionTest | /inscripciones/lista-largada |
| HU-04 | /dispositivos, /gps/candidatos, /asignaciones | GpsServiceTest, GestionTest | /gps |
| Dashboard | GET /dashboard/resumen | GestionTest, AuthTest | /dashboard |
