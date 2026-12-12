-- Sprint 2 · HU-05 y HU-06: estado de supervisión de cada nadador y alertas (docs/integracion-backend-sprint2.md §5.3-5.4).

-- Estado vivo de un nadador desde la largada de su grupo. Se actualiza con cada lectura aceptada.
CREATE TABLE seguimiento (
    inscripcion_id            VARCHAR(40)      PRIMARY KEY REFERENCES inscripciones,
    evento_id                 VARCHAR(40)      NOT NULL REFERENCES eventos,
    dispositivo_id            VARCHAR(40)      NOT NULL REFERENCES dispositivos_gps,
    largada_en                TIMESTAMPTZ      NOT NULL,
    ultima_lectura_en         TIMESTAMPTZ,
    ultima_lat                DOUBLE PRECISION,
    ultima_lng                DOUBLE PRECISION,
    velocidad_ms              DOUBLE PRECISION,
    avance_m                  DOUBLE PRECISION NOT NULL DEFAULT 0,
    distancia_ruta_m          DOUBLE PRECISION,
    siguiente                 INTEGER          NOT NULL DEFAULT 0,
    ultimo_punto_id           VARCHAR(40),
    ultimo_punto_nombre       VARCHAR(40),
    ultimo_punto_tipo         VARCHAR(10),
    ultimo_punto_en           TIMESTAMPTZ,
    meta_en                   TIMESTAMPTZ,
    en_meta                   BOOLEAN          NOT NULL DEFAULT FALSE,
    lecturas_fuera            INTEGER          NOT NULL DEFAULT 0,
    desvio_desde              TIMESTAMPTZ,
    desvio_abierto            BOOLEAN          NOT NULL DEFAULT FALSE,
    inmov_count               INTEGER          NOT NULL DEFAULT 0,
    inmov_lat_suma            DOUBLE PRECISION NOT NULL DEFAULT 0,
    inmov_lng_suma            DOUBLE PRECISION NOT NULL DEFAULT 0,
    inmov_desde               TIMESTAMPTZ,
    detencion_abierta         BOOLEAN          NOT NULL DEFAULT FALSE,
    senal_perdida             BOOLEAN          NOT NULL DEFAULT FALSE,
    estado                    VARCHAR(15)      NOT NULL DEFAULT 'EN_RECORRIDO'
                              CHECK (estado IN ('EN_RECORRIDO', 'REZAGADO', 'DETENIDO', 'DESVIADO', 'EN_META', 'SIN_SENAL'))
);
CREATE INDEX ix_seguimiento_evento ON seguimiento (evento_id);

CREATE TABLE alertas (
    id                   VARCHAR(40)      PRIMARY KEY,
    evento_id            VARCHAR(40)      NOT NULL REFERENCES eventos,
    inscripcion_id       VARCHAR(40)      NOT NULL REFERENCES inscripciones,
    tipo                 VARCHAR(10)      NOT NULL CHECK (tipo IN ('DESVIO', 'DETENCION')),
    estado               VARCHAR(15)      NOT NULL CHECK (estado IN ('ACTIVA', 'RECONOCIDA', 'RESUELTA', 'AUTO_RESUELTA')),
    creada_en            TIMESTAMPTZ      NOT NULL,
    desde_en             TIMESTAMPTZ      NOT NULL,
    lat                  DOUBLE PRECISION NOT NULL,
    lng                  DOUBLE PRECISION NOT NULL,
    distancia_ruta_m     DOUBLE PRECISION,
    reconocida_por_id    VARCHAR(40),
    reconocida_por_nombre VARCHAR(120),
    reconocida_en        TIMESTAMPTZ,
    resuelta_por_id      VARCHAR(40),
    resuelta_por_nombre  VARCHAR(120),
    resuelta_en          TIMESTAMPTZ,
    nota                 VARCHAR(300),
    auto_resuelta_en     TIMESTAMPTZ
);
CREATE INDEX ix_alertas_evento ON alertas (evento_id, estado);
CREATE INDEX ix_alertas_inscripcion ON alertas (inscripcion_id, tipo, estado);
