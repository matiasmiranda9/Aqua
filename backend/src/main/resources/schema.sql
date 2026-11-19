CREATE TABLE IF NOT EXISTS registros (
    id VARCHAR(128) PRIMARY KEY,
    version BIGINT NOT NULL,
    responsable VARCHAR(128) NOT NULL,
    fase VARCHAR(24) NOT NULL,
    actualizado TIMESTAMP WITH TIME ZONE NOT NULL,
    documento CLOB NOT NULL
);

CREATE TABLE IF NOT EXISTS operaciones_sync (
    id VARCHAR(128) PRIMARY KEY,
    registro_id VARCHAR(128) NOT NULL REFERENCES registros(id),
    responsable VARCHAR(128) NOT NULL,
    huella VARCHAR(64) NOT NULL,
    respuesta CLOB NOT NULL
);

CREATE TABLE IF NOT EXISTS evidencias (
    registro_id VARCHAR(128) NOT NULL REFERENCES registros(id),
    equipo VARCHAR(24) NOT NULL,
    capturada VARCHAR(64) NOT NULL,
    responsable VARCHAR(128) NOT NULL,
    tipo VARCHAR(32) NOT NULL,
    imagen BLOB NOT NULL,
    PRIMARY KEY (registro_id, equipo, capturada)
);

CREATE TABLE IF NOT EXISTS catalogo (
    tipo VARCHAR(24) NOT NULL,
    id VARCHAR(128) NOT NULL,
    nombre VARCHAR(160) NOT NULL,
    centro_id VARCHAR(128),
    edad INT,
    detalle VARCHAR(240),
    archivado BOOLEAN DEFAULT FALSE NOT NULL,
    PRIMARY KEY (tipo, id)
);
