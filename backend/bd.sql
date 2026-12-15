-- =========================================================================
-- INSTITUTO SUPERIOR TECNOLÓGICO QUITO (ISTQ)
-- Clínica Veterinaria · Lenguaje de Programación 2 · PAO II 2026
-- Script completo desde cero (ejecución limpia) con PK, FK, NOT NULL, UNIQUE y CHECK
-- =========================================================================

DROP TABLE IF EXISTS consulta_veterinaria CASCADE;
DROP TABLE IF EXISTS especies CASCADE;
DROP TABLE IF EXISTS usuarios CASCADE;

-- 1. Tabla relacionada (catálogo de especies)
CREATE TABLE especies (
    id          BIGSERIAL    PRIMARY KEY,
    nombre      VARCHAR(30)  NOT NULL UNIQUE,
    descripcion VARCHAR(150) NOT NULL,
    activo      BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_especies_nombre CHECK (CHAR_LENGTH(BTRIM(nombre)) >= 2),
    CONSTRAINT chk_especies_desc   CHECK (CHAR_LENGTH(BTRIM(descripcion)) >= 5)
);

-- 2. Entidad principal (relacionada con especies mediante FK)
CREATE TABLE consulta_veterinaria (
    id         BIGSERIAL    PRIMARY KEY,
    mascota    VARCHAR(60)  NOT NULL,
    dueno      VARCHAR(80)  NOT NULL,
    especie    VARCHAR(30)  NOT NULL,
    especie_id BIGINT       NOT NULL,
    motivo     VARCHAR(250) NOT NULL,
    CONSTRAINT fk_consulta_especie FOREIGN KEY (especie_id)
        REFERENCES especies (id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_consulta_mascota CHECK (CHAR_LENGTH(BTRIM(mascota)) >= 1),
    CONSTRAINT chk_consulta_dueno   CHECK (CHAR_LENGTH(BTRIM(dueno)) >= 2),
    CONSTRAINT chk_consulta_motivo  CHECK (CHAR_LENGTH(BTRIM(motivo)) >= 5)
);

CREATE UNIQUE INDEX ux_consulta_veterinaria_datos
ON consulta_veterinaria (
    LOWER(BTRIM(mascota)), LOWER(BTRIM(dueno)), LOWER(BTRIM(especie)), LOWER(BTRIM(motivo))
);

-- 3. Tabla de usuarios (autenticación, roles, cédula ecuatoriana y carga masiva)
CREATE TABLE usuarios (
    id              BIGSERIAL    PRIMARY KEY,
    username        VARCHAR(50)  NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    nombre_completo VARCHAR(120) NOT NULL,
    cedula          VARCHAR(10),
    rol             VARCHAR(30)  NOT NULL DEFAULT 'VETERINARIO',
    creado_en       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_usuarios_username CHECK (CHAR_LENGTH(BTRIM(username)) >= 3),
    CONSTRAINT chk_usuarios_nombre   CHECK (CHAR_LENGTH(BTRIM(nombre_completo)) >= 2),
    CONSTRAINT chk_usuarios_cedula   CHECK (cedula IS NULL OR cedula ~ '^[0-9]{10}$'),
    CONSTRAINT chk_usuarios_rol      CHECK (rol IN ('ADMIN', 'VETERINARIO'))
);

CREATE UNIQUE INDEX uk_usuarios_cedula ON usuarios (cedula) WHERE cedula IS NOT NULL;

-- =========================================================================
-- DATOS SEMILLA (5 o más registros por tabla)
-- =========================================================================

INSERT INTO especies (nombre, descripcion, activo) VALUES
('Perro',  'Caninos domésticos y de asistencia médica', TRUE),
('Gato',   'Felinos domésticos de interior y exterior', TRUE),
('Ave',    'Aves ornamentales y exóticas de compañía', TRUE),
('Conejo', 'Lagomorfos y pequeños roedores domésticos', TRUE),
('Otro',   'Otras especies exóticas o de granja', TRUE);

INSERT INTO consulta_veterinaria (mascota, dueno, especie, especie_id, motivo) VALUES
('Luna',  'María Torres',       'Gato',   (SELECT id FROM especies WHERE nombre = 'Gato'),   'Vacunación anual antirrábica'),
('Max',   'Carlos Pérez',       'Perro',  (SELECT id FROM especies WHERE nombre = 'Perro'),  'Control general y desparasitación'),
('Kira',  'Sofía Mendoza',      'Perro',  (SELECT id FROM especies WHERE nombre = 'Perro'),  'Revisión dermatológica por alergia'),
('Piolín','Andrés Tipán',       'Ave',    (SELECT id FROM especies WHERE nombre = 'Ave'),    'Evaluación respiratoria preventiva'),
('Copito','Valeria Quishpe',    'Conejo', (SELECT id FROM especies WHERE nombre = 'Conejo'), 'Control dental y ajuste nutricional'),
('Toby',  'Ronald Collaguazo',  'Perro',  (SELECT id FROM especies WHERE nombre = 'Perro'),  'Chequeo postoperatorio de rutina');

-- Contraseña de cuentas semilla: admin -> admin123, veterinario -> vet123, demás -> Clinica2026!
INSERT INTO usuarios (username, password_hash, nombre_completo, cedula, rol) VALUES
('admin',       'pbkdf2_sha256$310000$8eDXabkhelxAYgQkaMlZjg==$VxqcEtDZrryQaBWQOrtqRB1jm2N1VwvtaHhIi/7Xzt4=', 'Administrador Clínica',  NULL,         'ADMIN'),
('veterinario', 'pbkdf2_sha256$310000$8eDXabkhelxAYgQkaMlZjg==$VxqcEtDZrryQaBWQOrtqRB1jm2N1VwvtaHhIi/7Xzt4=', 'Dr. Veterinario Turno',  NULL,         'VETERINARIO'),
('dra.salazar', 'pbkdf2_sha256$310000$8eDXabkhelxAYgQkaMlZjg==$VxqcEtDZrryQaBWQOrtqRB1jm2N1VwvtaHhIi/7Xzt4=', 'Dra. Camila Salazar',    '1710034065', 'VETERINARIO'),
('dr.paredes',  'pbkdf2_sha256$310000$8eDXabkhelxAYgQkaMlZjg==$VxqcEtDZrryQaBWQOrtqRB1jm2N1VwvtaHhIi/7Xzt4=', 'Dr. Carlos Paredes',     '0926687856', 'VETERINARIO'),
('coord.vega',  'pbkdf2_sha256$310000$8eDXabkhelxAYgQkaMlZjg==$VxqcEtDZrryQaBWQOrtqRB1jm2N1VwvtaHhIi/7Xzt4=', 'Sofía Vega Coordinadora','1724627086', 'ADMIN');
