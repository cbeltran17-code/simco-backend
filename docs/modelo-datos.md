# Modelo de datos

```mermaid
erDiagram
    eventos ||--o{ distancias : tiene
    eventos ||--o{ modalidades : tiene
    eventos ||--o{ categorias : tiene
    eventos ||--o{ configuracion_cupos : tiene
    eventos ||--o{ clubes : tiene
    eventos ||--o{ participantes : tiene
    eventos ||--o{ dispositivos_gps : tiene
    distancias ||--o{ configuracion_cupos : combina
    modalidades ||--o{ configuracion_cupos : combina
    categorias ||--o{ configuracion_cupos : combina
    clubes |o--o{ participantes : agrupa
    participantes ||--|| inscripciones : realiza
    distancias ||--o{ inscripciones : en
    modalidades ||--o{ inscripciones : en
    categorias ||--o{ inscripciones : en
    usuarios |o--o{ inscripciones : revisa
    inscripciones ||--o| recibos : adjunta
    inscripciones ||--o{ correos_enviados : genera
    participantes ||--o{ asignaciones : recibe
    dispositivos_gps ||--o{ asignaciones : se_asigna
```

Unicidad: DNI por evento, número de inscripción por evento, combinación de cupo, club normalizado, y una sola asignación activa por participante y por dispositivo. Detalle en `src/main/resources/db/migration`.
