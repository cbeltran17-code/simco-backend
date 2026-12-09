CREATE TABLE usuarios (
    id            VARCHAR(40) PRIMARY KEY,
    nombre        VARCHAR(120) NOT NULL,
    email         VARCHAR(160) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    rol           VARCHAR(20)  NOT NULL CHECK (rol IN ('ADMIN','JUEZ','ORGANIZADOR')),
    activo        BOOLEAN      NOT NULL DEFAULT TRUE
);

CREATE TABLE eventos (
    id             VARCHAR(40) PRIMARY KEY,
    nombre         VARCHAR(160) NOT NULL,
    fecha          DATE         NOT NULL,
    lugar          VARCHAR(160) NOT NULL,
    descripcion    VARCHAR(500) NOT NULL,
    edad_minima    INTEGER      NOT NULL CHECK (edad_minima > 0),
    activo         BOOLEAN      NOT NULL DEFAULT FALSE,
    prefijo_numero VARCHAR(10)  NOT NULL,
    ultimo_numero  INTEGER      NOT NULL DEFAULT 0
);
CREATE UNIQUE INDEX uq_evento_vigente ON eventos (activo) WHERE activo;

CREATE TABLE distancias (
    id        VARCHAR(40) PRIMARY KEY,
    evento_id VARCHAR(40) NOT NULL REFERENCES eventos,
    nombre    VARCHAR(60) NOT NULL,
    metros    INTEGER     NOT NULL CHECK (metros > 0)
);

CREATE TABLE modalidades (
    id          VARCHAR(40) PRIMARY KEY,
    evento_id   VARCHAR(40)  NOT NULL REFERENCES eventos,
    nombre      VARCHAR(60)  NOT NULL,
    descripcion VARCHAR(200) NOT NULL,
    orden       INTEGER      NOT NULL
);

CREATE TABLE categorias (
    id        VARCHAR(40) PRIMARY KEY,
    evento_id VARCHAR(40) NOT NULL REFERENCES eventos,
    nombre    VARCHAR(60) NOT NULL,
    edad_min  INTEGER     NOT NULL,
    edad_max  INTEGER,
    CHECK (edad_max IS NULL OR edad_max >= edad_min)
);

CREATE TABLE configuracion_cupos (
    id           VARCHAR(60) PRIMARY KEY,
    evento_id    VARCHAR(40) NOT NULL REFERENCES eventos,
    distancia_id VARCHAR(40) NOT NULL REFERENCES distancias,
    modalidad_id VARCHAR(40) NOT NULL REFERENCES modalidades,
    categoria_id VARCHAR(40) NOT NULL REFERENCES categorias,
    cupo_maximo  INTEGER     NOT NULL CHECK (cupo_maximo >= 0),
    CONSTRAINT uq_cupo_combinacion UNIQUE (evento_id, distancia_id, modalidad_id, categoria_id)
);

CREATE TABLE clubes (
    id                 VARCHAR(40) PRIMARY KEY,
    evento_id          VARCHAR(40) NOT NULL REFERENCES eventos,
    nombre             VARCHAR(60) NOT NULL,
    nombre_normalizado VARCHAR(60) NOT NULL,
    CONSTRAINT uq_club_nombre UNIQUE (evento_id, nombre_normalizado)
);

CREATE TABLE participantes (
    id               VARCHAR(40) PRIMARY KEY,
    evento_id        VARCHAR(40)  NOT NULL REFERENCES eventos,
    dni              CHAR(8)      NOT NULL,
    nombres          VARCHAR(80)  NOT NULL,
    apellidos        VARCHAR(80)  NOT NULL,
    fecha_nacimiento DATE         NOT NULL,
    genero           VARCHAR(10)  NOT NULL CHECK (genero IN ('MASCULINO','FEMENINO')),
    email            VARCHAR(160) NOT NULL,
    telefono         VARCHAR(30),
    club_id          VARCHAR(40) REFERENCES clubes,
    talla_camiseta   VARCHAR(3)   NOT NULL CHECK (talla_camiseta IN ('XS','S','M','L','XL','XXL')),
    nacionalidad     VARCHAR(60),
    CONSTRAINT uq_participante_dni UNIQUE (evento_id, dni)
);

CREATE TABLE inscripciones (
    id                 VARCHAR(40) PRIMARY KEY,
    evento_id          VARCHAR(40) NOT NULL REFERENCES eventos,
    numero_inscripcion VARCHAR(20) NOT NULL,
    participante_id    VARCHAR(40) NOT NULL REFERENCES participantes,
    distancia_id       VARCHAR(40) NOT NULL REFERENCES distancias,
    modalidad_id       VARCHAR(40) NOT NULL REFERENCES modalidades,
    categoria_id       VARCHAR(40) NOT NULL REFERENCES categorias,
    estado             VARCHAR(20) NOT NULL CHECK (estado IN ('PENDIENTE_PAGO','EN_REVISION','APROBADA','RECHAZADA')),
    motivo_rechazo     VARCHAR(300),
    fecha_inscripcion  TIMESTAMPTZ NOT NULL,
    fecha_revision     TIMESTAMPTZ,
    revisado_por_id    VARCHAR(40) REFERENCES usuarios,
    CONSTRAINT uq_inscripcion_numero UNIQUE (evento_id, numero_inscripcion),
    CONSTRAINT uq_inscripcion_participante UNIQUE (participante_id)
);
CREATE INDEX ix_inscripcion_cupo ON inscripciones (evento_id, distancia_id, modalidad_id, categoria_id, estado);

CREATE TABLE recibos (
    id             VARCHAR(40) PRIMARY KEY,
    evento_id      VARCHAR(40)  NOT NULL REFERENCES eventos,
    inscripcion_id VARCHAR(40)  NOT NULL REFERENCES inscripciones,
    nombre_archivo VARCHAR(255) NOT NULL,
    tipo_mime      VARCHAR(60)  NOT NULL,
    tamano_bytes   BIGINT       NOT NULL,
    clave          VARCHAR(255) NOT NULL,
    fecha_carga    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT uq_recibo_inscripcion UNIQUE (inscripcion_id)
);

CREATE TABLE correos_enviados (
    id             VARCHAR(40) PRIMARY KEY,
    evento_id      VARCHAR(40)   NOT NULL REFERENCES eventos,
    inscripcion_id VARCHAR(40)   NOT NULL REFERENCES inscripciones,
    destinatario   VARCHAR(160)  NOT NULL,
    asunto         VARCHAR(255)  NOT NULL,
    cuerpo         VARCHAR(4000) NOT NULL,
    fecha_envio    TIMESTAMPTZ   NOT NULL,
    estado         VARCHAR(10)   NOT NULL CHECK (estado IN ('PENDIENTE','ENVIADO')),
    intentos       INTEGER       NOT NULL DEFAULT 0
);
CREATE INDEX ix_correo_inscripcion ON correos_enviados (inscripcion_id);

CREATE TABLE dispositivos_gps (
    id        VARCHAR(40) PRIMARY KEY,
    evento_id VARCHAR(40) NOT NULL REFERENCES eventos,
    codigo    VARCHAR(30) NOT NULL,
    modelo    VARCHAR(60) NOT NULL,
    bateria   INTEGER     NOT NULL CHECK (bateria BETWEEN 0 AND 100),
    estado    VARCHAR(15) NOT NULL CHECK (estado IN ('DISPONIBLE','ASIGNADO','MANTENIMIENTO')),
    CONSTRAINT uq_dispositivo_codigo UNIQUE (evento_id, codigo)
);

CREATE TABLE asignaciones (
    id               VARCHAR(40) PRIMARY KEY,
    evento_id        VARCHAR(40) NOT NULL REFERENCES eventos,
    participante_id  VARCHAR(40) NOT NULL REFERENCES participantes,
    dispositivo_id   VARCHAR(40) NOT NULL REFERENCES dispositivos_gps,
    fecha_asignacion DATE        NOT NULL,
    activa           BOOLEAN     NOT NULL
);
CREATE UNIQUE INDEX uq_asignacion_participante_activa ON asignaciones (participante_id) WHERE activa;
CREATE UNIQUE INDEX uq_asignacion_dispositivo_activa ON asignaciones (dispositivo_id) WHERE activa;
