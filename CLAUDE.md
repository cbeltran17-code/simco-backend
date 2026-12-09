# Backend SIMCO Aqua

- Run: `docker compose up -d` y `./mvnw spring-boot:run` (Windows: `mvnw.cmd`)
- Build y pruebas: `./mvnw verify` (necesita Docker)
- Una prueba: `./mvnw test -Dtest=ClasificadorTest`

## Reglas
- El contrato es `../../front/simco-frontend/docs/integracion-backend.md`. No cambiarlo sin anotarlo en `docs/cambios-contrato.md` y preguntar.
- El frontend es de solo lectura.
- Paquetes: controller, service, repository, entity, dto, mapper, exception, config, security, storage, domain (lógica pura).
- Entidades nunca en la API. Dominio en español. Logs sin DNI, correo ni token.
- Migraciones nuevas: `V2__…`; no editar las aplicadas.
