# Instalar en otra PC (Windows)

## Qué instalar
- JDK 21: https://adoptium.net/temurin/releases/?version=21
- Docker Desktop: https://www.docker.com/products/docker-desktop/
- IntelliJ IDEA: https://www.jetbrains.com/idea/download/
- Node.js (solo para el front): https://nodejs.org

## Levantar el backend
1. Descomprime en `Documentos\TESIS\back\simco-backend`.
2. Abre Docker Desktop y espera "Engine running".
3. En CMD, dentro de la carpeta: `docker compose up -d`
4. IntelliJ: `File > Open` la carpeta, espera que Maven descargue y dale Run a `SimcoAquaApplication` (SDK 21).
5. Prueba: http://localhost:8080/api/public/cupos

No hay que crear la base de datos ni configurar nada: usa el PostgreSQL de Docker (puerto 5433).
Los datos de la PC anterior no van en este paquete; se cargan los datos de prueba.

Usuarios de prueba: admin@simco.pe / Admin123! · juez@simco.pe / Juez123! · org@simco.pe / Org123!

## Front
Clónalo desde tu GitHub y sigue `docs/conectar-frontend.md`.

## Pendiente
Sprint 2 y Sprint 3 no están hechos.
