-- Sprint 2 · HU-09 (rutas y parámetros) y HU-05 (competición y largadas).

CREATE TABLE rutas (
    id                 VARCHAR(40)      PRIMARY KEY,
    evento_id          VARCHAR(40)      NOT NULL REFERENCES eventos,
    nombre             VARCHAR(60)      NOT NULL,
    cerrada            BOOLEAN          NOT NULL,
    trazado            JSONB            NOT NULL,
    puntos_control     JSONB            NOT NULL,
    longitud_m         DOUBLE PRECISION NOT NULL CHECK (longitud_m >= 0),
    actualizada_en     TIMESTAMPTZ      NOT NULL,
    actualizada_por_id VARCHAR(40),
    CONSTRAINT uq_ruta_nombre UNIQUE (evento_id, nombre)
);

-- Una distancia tiene como mucho una ruta asignada; varias distancias pueden compartir la misma.
CREATE TABLE ruta_distancias (
    distancia_id VARCHAR(40) PRIMARY KEY REFERENCES distancias,
    ruta_id      VARCHAR(40) NOT NULL REFERENCES rutas,
    vueltas      INTEGER     NOT NULL CHECK (vueltas >= 1)
);

CREATE TABLE parametros_supervision (
    evento_id                    VARCHAR(40)      PRIMARY KEY REFERENCES eventos,
    umbral_desvio_m              DOUBLE PRECISION NOT NULL,
    confirmaciones_desvio        INTEGER          NOT NULL,
    umbral_resolucion_desvio_m   DOUBLE PRECISION NOT NULL,
    detencion_segundos           INTEGER          NOT NULL,
    movimiento_minimo_m          DOUBLE PRECISION NOT NULL,
    senal_perdida_segundos       INTEGER          NOT NULL,
    rezago_velocidad_minima_ms   DOUBLE PRECISION NOT NULL,
    rezago_tiempo_minimo_seg     INTEGER          NOT NULL,
    margen_longitud_ruta_pct     DOUBLE PRECISION NOT NULL
);

-- Fin de la competencia de un evento (ausente mientras no se finalice).
CREATE TABLE competiciones (
    evento_id VARCHAR(40)  PRIMARY KEY REFERENCES eventos,
    fin_en    TIMESTAMPTZ  NOT NULL
);

-- Un grupo (distancia + modalidad) se larga una sola vez.
CREATE TABLE largadas (
    id                 VARCHAR(40) PRIMARY KEY,
    evento_id          VARCHAR(40) NOT NULL REFERENCES eventos,
    distancia_id       VARCHAR(40) NOT NULL REFERENCES distancias,
    modalidad_id       VARCHAR(40) NOT NULL REFERENCES modalidades,
    hora_largada       TIMESTAMPTZ NOT NULL,
    registrada_por_id  VARCHAR(40) NOT NULL,
    CONSTRAINT uq_largada_grupo UNIQUE (evento_id, distancia_id, modalidad_id)
);
