-- Se ejecuta al arrancar Tomcat. IF NOT EXISTS permite reiniciar sin borrar datos.
CREATE TABLE IF NOT EXISTS especies (
 id BIGSERIAL PRIMARY KEY,
 nombre VARCHAR(30) NOT NULL UNIQUE,
 descripcion VARCHAR(150) NOT NULL,
 activo BOOLEAN NOT NULL DEFAULT TRUE,
 CONSTRAINT chk_especies_nombre CHECK (CHAR_LENGTH(BTRIM(nombre)) >= 2)
);

INSERT INTO especies (nombre, descripcion, activo) VALUES
 ('Perro', 'Caninos domésticos y de asistencia médica', TRUE),
 ('Gato', 'Felinos domésticos de interior y exterior', TRUE),
 ('Ave', 'Aves ornamentales y exóticas de compañía', TRUE),
 ('Conejo', 'Lagomorfos y pequeños roedores domésticos', TRUE),
 ('Otro', 'Otras especies exóticas o de granja', TRUE)
ON CONFLICT (nombre) DO NOTHING;

CREATE TABLE IF NOT EXISTS consulta_veterinaria (
 id BIGSERIAL PRIMARY KEY,
 mascota VARCHAR(60) NOT NULL,
 dueno VARCHAR(80) NOT NULL,
 especie VARCHAR(30) NOT NULL,
 especie_id BIGINT REFERENCES especies(id) ON UPDATE CASCADE ON DELETE RESTRICT,
 motivo VARCHAR(250) NOT NULL
);

ALTER TABLE consulta_veterinaria ADD COLUMN IF NOT EXISTS especie_id BIGINT REFERENCES especies(id) ON UPDATE CASCADE ON DELETE RESTRICT;

UPDATE consulta_veterinaria c
SET especie_id = e.id
FROM especies e
WHERE LOWER(BTRIM(c.especie)) = LOWER(BTRIM(e.nombre))
  AND c.especie_id IS NULL;

-- Evita duplicados incluso cuando llegan dos peticiones a la vez.
CREATE UNIQUE INDEX IF NOT EXISTS ux_consulta_veterinaria_datos
ON consulta_veterinaria (
 LOWER(BTRIM(mascota)), LOWER(BTRIM(dueno)), LOWER(BTRIM(especie)), LOWER(BTRIM(motivo))
);

-- Tabla de usuarios para inicio de sesión y registro con cédula ecuatoriana.
CREATE TABLE IF NOT EXISTS usuarios (
 id BIGSERIAL PRIMARY KEY,
 username VARCHAR(50) NOT NULL UNIQUE,
 password_hash VARCHAR(255) NOT NULL,
 nombre_completo VARCHAR(120) NOT NULL,
 cedula VARCHAR(10),
 rol VARCHAR(30) NOT NULL DEFAULT 'VETERINARIO',
 creado_en TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE usuarios ADD COLUMN IF NOT EXISTS cedula VARCHAR(10);
CREATE UNIQUE INDEX IF NOT EXISTS uk_usuarios_cedula ON usuarios (cedula) WHERE cedula IS NOT NULL;
