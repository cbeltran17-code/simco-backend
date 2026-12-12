-- Pre-inicio: un grupo preparado muestra a sus nadadores en la salida antes de largar (sin cronómetro).
CREATE TABLE preparaciones (
    evento_id          VARCHAR(40) NOT NULL REFERENCES eventos,
    distancia_id       VARCHAR(40) NOT NULL REFERENCES distancias,
    modalidad_id       VARCHAR(40) NOT NULL REFERENCES modalidades,
    preparada_en       TIMESTAMPTZ NOT NULL,
    preparada_por_id   VARCHAR(40) NOT NULL,
    PRIMARY KEY (evento_id, distancia_id, modalidad_id)
);
