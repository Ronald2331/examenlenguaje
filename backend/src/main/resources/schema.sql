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
UPDATE usuarios SET nombre_completo = 'Administrador Biblioteca' WHERE username = 'admin';
UPDATE usuarios SET nombre_completo = 'Operador Biblioteca' WHERE username = 'veterinario';

-- Módulo Biblioteca: libro y prestamo
CREATE TABLE IF NOT EXISTS libro (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    titulo VARCHAR(120) NOT NULL UNIQUE,
    autor VARCHAR(100) NOT NULL,
    ejemplares INTEGER NOT NULL,
    CONSTRAINT chk_libro_titulo CHECK (CHAR_LENGTH(BTRIM(titulo)) >= 2),
    CONSTRAINT chk_libro_autor CHECK (CHAR_LENGTH(BTRIM(autor)) >= 2),
    CONSTRAINT chk_libro_ejemplares CHECK (ejemplares BETWEEN 1 AND 30)
);

CREATE TABLE IF NOT EXISTS prestamo (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo VARCHAR(20) NOT NULL UNIQUE,
    lector VARCHAR(100) NOT NULL,
    cedula VARCHAR(10) NOT NULL,
    fecha_prestamo DATE NOT NULL,
    dias INTEGER NOT NULL,
    valor NUMERIC(10, 2) NOT NULL,
    estado VARCHAR(20) NOT NULL,
    libro_id BIGINT NOT NULL REFERENCES libro(id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_prestamo_codigo CHECK (codigo ~ '^PRE-[0-9]{4}$'),
    CONSTRAINT chk_prestamo_lector CHECK (CHAR_LENGTH(BTRIM(lector)) >= 2),
    CONSTRAINT chk_prestamo_cedula CHECK (cedula ~ '^[0-9]{10}$'),
    CONSTRAINT chk_prestamo_dias CHECK (dias BETWEEN 1 AND 30),
    CONSTRAINT chk_prestamo_valor CHECK (valor >= 0),
    CONSTRAINT chk_prestamo_estado CHECK (estado IN ('ACTIVO', 'DEVUELTO'))
);

INSERT INTO libro (titulo, autor, ejemplares) VALUES
    ('Cien años de soledad', 'Gabriel García Márquez', 1),
    ('Don Quijote de la Mancha', 'Miguel de Cervantes', 5),
    ('El Principito', 'Antoine de Saint-Exupéry', 4),
    ('Rayuela', 'Julio Cortázar', 2),
    ('Huasipungo', 'Jorge Icaza', 3)
ON CONFLICT (titulo) DO NOTHING;

INSERT INTO prestamo (codigo, lector, cedula, fecha_prestamo, dias, valor, estado, libro_id) VALUES
    ('PRE-0001', 'Ronald Collaguazo', '1710034065', '2026-12-20', 7, 0.00, 'ACTIVO', (SELECT id FROM libro WHERE titulo = 'Cien años de soledad')),
    ('PRE-0002', 'María Torres', '0926687856', '2026-12-21', 10, 2.50, 'ACTIVO', (SELECT id FROM libro WHERE titulo = 'Don Quijote de la Mancha')),
    ('PRE-0003', 'Carlos Pérez', '1724627086', '2026-12-15', 5, 0.00, 'DEVUELTO', (SELECT id FROM libro WHERE titulo = 'El Principito')),
    ('PRE-0004', 'Sofía Mendoza', '1715432109', '2026-12-22', 14, 1.00, 'ACTIVO', (SELECT id FROM libro WHERE titulo = 'Rayuela')),
    ('PRE-0005', 'Andrés Tipán', '1709876543', '2026-12-18', 3, 0.00, 'DEVUELTO', (SELECT id FROM libro WHERE titulo = 'Huasipungo'))
ON CONFLICT (codigo) DO NOTHING;
