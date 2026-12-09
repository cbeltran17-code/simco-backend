CREATE TABLE posiciones (
    id             BIGSERIAL        PRIMARY KEY,
    evento_id      VARCHAR(40)      NOT NULL REFERENCES eventos,
    dispositivo_id VARCHAR(40)      NOT NULL REFERENCES dispositivos_gps,
    latitud        DOUBLE PRECISION NOT NULL CHECK (latitud BETWEEN -90 AND 90),
    longitud       DOUBLE PRECISION NOT NULL CHECK (longitud BETWEEN -180 AND 180),
    precision_m    DOUBLE PRECISION,
    bateria        INTEGER          CHECK (bateria BETWEEN 0 AND 100),
    registrada_en  TIMESTAMPTZ      NOT NULL,
    recibida_en    TIMESTAMPTZ      NOT NULL DEFAULT now(),
    CONSTRAINT uq_posicion UNIQUE (dispositivo_id, registrada_en)
);
