# SIMCO Aqua · Backend (Sprint 1)

Java 21, Spring Boot 3.5, PostgreSQL 16, Mailpit.

## Requisitos
JDK 21 y Docker Desktop encendido. `JAVA_HOME` debe apuntar al JDK 21.

## Levantar (CMD de Windows, en esta carpeta)

    set "JAVA_HOME=C:\Program Files\Java\jdk-21"
    docker compose up -d
    mvnw.cmd spring-boot:run

En PowerShell: `$env:JAVA_HOME="C:\Program Files\Java\jdk-21"` y `.\mvnw.cmd spring-boot:run`.
La primera vez se descargan Maven y las dependencias.

| Qué | URL |
|---|---|
| API | http://localhost:8080/api |
| Swagger UI | http://localhost:8080/api/swagger-ui.html |
| Mailpit (correos) | http://localhost:8025 |
| PostgreSQL | localhost:5433, base `simco`, usuario `simco` |

## Usuarios de demo
| Correo | Contraseña | Rol |
|---|---|---|
| admin@simco.pe | Admin123! | ADMIN |
| juez@simco.pe | Juez123! | JUEZ |
| org@simco.pe | Org123! | ORGANIZADOR |

## Pruebas

    mvnw.cmd verify

Las de integración usan Testcontainers: Docker debe estar encendido.

## Variables de entorno
Ver `.env.example`. El perfil `dev` (por defecto) trae valores; en cualquier otro son obligatorias.

## Reiniciar los datos

    docker compose down -v
    docker compose up -d

Borra además la carpeta `data`.
