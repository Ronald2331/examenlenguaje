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
UPDATE usuarios SET nombre_completo = 'Administrador Coworking' WHERE username = 'admin';
UPDATE usuarios SET nombre_completo = 'Operador Coworking' WHERE username = 'veterinario';

-- Módulo Coworking (Tema 6): sala y reserva
CREATE TABLE IF NOT EXISTS sala (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    capacidad INTEGER NOT NULL,
    CONSTRAINT chk_sala_nombre CHECK (CHAR_LENGTH(BTRIM(nombre)) >= 2),
    CONSTRAINT chk_sala_capacidad CHECK (capacidad BETWEEN 2 AND 30)
);

CREATE TABLE IF NOT EXISTS reserva (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo VARCHAR(20) NOT NULL UNIQUE,
    responsable VARCHAR(100) NOT NULL,
    fecha DATE NOT NULL,
    personas INTEGER NOT NULL,
    valor NUMERIC(10, 2) NOT NULL,
    estado VARCHAR(20) NOT NULL,
    sala_id BIGINT NOT NULL REFERENCES sala(id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_reserva_codigo CHECK (codigo ~ '^RES-[0-9]{4}$'),
    CONSTRAINT chk_reserva_responsable CHECK (CHAR_LENGTH(BTRIM(responsable)) >= 2),
    CONSTRAINT chk_reserva_personas CHECK (personas > 0),
    CONSTRAINT chk_reserva_valor CHECK (valor >= 0),
    CONSTRAINT chk_reserva_estado CHECK (estado IN ('CONFIRMADA', 'CANCELADA'))
);

INSERT INTO sala (nombre, capacidad) VALUES
    ('Sala Pichincha', 4),
    ('Sala Cotopaxi', 8),
    ('Sala Antisana', 12),
    ('Sala Cayambe', 20),
    ('Sala Chimborazo', 30)
ON CONFLICT (nombre) DO NOTHING;

INSERT INTO reserva (codigo, responsable, fecha, personas, valor, estado, sala_id) VALUES
    ('RES-0001', 'Ronald Collaguazo', '2026-12-16', 3, 45.00, 'CONFIRMADA', (SELECT id FROM sala WHERE nombre = 'Sala Pichincha')),
    ('RES-0002', 'María Torres', '2026-12-17', 6, 80.50, 'CONFIRMADA', (SELECT id FROM sala WHERE nombre = 'Sala Cotopaxi')),
    ('RES-0003', 'Carlos Pérez', '2026-12-18', 10, 120.00, 'CONFIRMADA', (SELECT id FROM sala WHERE nombre = 'Sala Antisana')),
    ('RES-0004', 'Sofía Mendoza', '2026-12-19', 15, 0.00, 'CANCELADA', (SELECT id FROM sala WHERE nombre = 'Sala Cayambe')),
    ('RES-0005', 'Andrés Tipán', '2026-12-20', 22, 240.00, 'CONFIRMADA', (SELECT id FROM sala WHERE nombre = 'Sala Chimborazo'))
ON CONFLICT (codigo) DO NOTHING;
