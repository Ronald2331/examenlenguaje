-- =========================================================================
-- INSTITUTO SUPERIOR TECNOLÓGICO QUITO (ITQ)
-- Examen Final · Lenguajes de Programación II · Tema: Biblioteca - Préstamo de Libros
-- Script PostgreSQL ejecutable desde cero (PK IDENTITY, FK, NOT NULL, UNIQUE, CHECK y semilla)
-- =========================================================================

SET client_encoding = 'UTF8';

DROP TABLE IF EXISTS prestamo CASCADE;
DROP TABLE IF EXISTS libro CASCADE;

-- 1. Tabla relacionada: libro
CREATE TABLE libro (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    titulo     VARCHAR(120) NOT NULL UNIQUE,
    autor      VARCHAR(100) NOT NULL,
    ejemplares INTEGER      NOT NULL,
    CONSTRAINT chk_libro_titulo     CHECK (CHAR_LENGTH(BTRIM(titulo)) >= 2),
    CONSTRAINT chk_libro_autor      CHECK (CHAR_LENGTH(BTRIM(autor)) >= 2),
    CONSTRAINT chk_libro_ejemplares CHECK (ejemplares BETWEEN 1 AND 30)
);

-- 2. Tabla principal: prestamo
CREATE TABLE prestamo (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo         VARCHAR(20)    NOT NULL UNIQUE,
    lector         VARCHAR(100)   NOT NULL,
    cedula         VARCHAR(10)    NOT NULL,
    fecha_prestamo DATE           NOT NULL,
    dias           INTEGER        NOT NULL,
    valor          NUMERIC(10, 2) NOT NULL,
    estado         VARCHAR(20)    NOT NULL,
    libro_id       BIGINT         NOT NULL,
    CONSTRAINT fk_prestamo_libro   FOREIGN KEY (libro_id)
        REFERENCES libro (id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_prestamo_codigo CHECK (codigo ~ '^PRE-[0-9]{4}$'),
    CONSTRAINT chk_prestamo_lector CHECK (CHAR_LENGTH(BTRIM(lector)) >= 2),
    CONSTRAINT chk_prestamo_cedula CHECK (cedula ~ '^[0-9]{10}$'),
    CONSTRAINT chk_prestamo_dias   CHECK (dias BETWEEN 1 AND 30),
    CONSTRAINT chk_prestamo_valor  CHECK (valor >= 0),
    CONSTRAINT chk_prestamo_estado CHECK (estado IN ('ACTIVO', 'DEVUELTO'))
);

-- =========================================================================
-- SEMILLA: 5 registros por tabla
-- =========================================================================

INSERT INTO libro (titulo, autor, ejemplares) VALUES
    ('Cien años de soledad',    'Gabriel García Márquez',   1),
    ('Don Quijote de la Mancha','Miguel de Cervantes',      5),
    ('El Principito',           'Antoine de Saint-Exupéry', 4),
    ('Rayuela',                 'Julio Cortázar',           2),
    ('Huasipungo',              'Jorge Icaza',              3);

INSERT INTO prestamo (codigo, lector, cedula, fecha_prestamo, dias, valor, estado, libro_id) VALUES
    ('PRE-0001', 'Ronald Collaguazo', '1710034065', '2026-12-20',  7, 0.00, 'ACTIVO',   (SELECT id FROM libro WHERE titulo = 'Cien años de soledad')),
    ('PRE-0002', 'María Torres',      '0926687856', '2026-12-21', 10, 2.50, 'ACTIVO',   (SELECT id FROM libro WHERE titulo = 'Don Quijote de la Mancha')),
    ('PRE-0003', 'Carlos Pérez',      '1724627086', '2026-12-15',  5, 0.00, 'DEVUELTO', (SELECT id FROM libro WHERE titulo = 'El Principito')),
    ('PRE-0004', 'Sofía Mendoza',     '1715432109', '2026-12-22', 14, 1.00, 'ACTIVO',   (SELECT id FROM libro WHERE titulo = 'Rayuela')),
    ('PRE-0005', 'Andrés Tipán',      '1709876543', '2026-12-18',  3, 0.00, 'DEVUELTO', (SELECT id FROM libro WHERE titulo = 'Huasipungo'));
