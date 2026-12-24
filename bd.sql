-- =========================================================================
-- INSTITUTO SUPERIOR TECNOLÓGICO QUITO (ITQ)
-- Examen Final · Lenguajes de Programación II · Tema: Guardería Canina - Hospedaje
-- Script PostgreSQL ejecutable desde cero (PK IDENTITY, FK, NOT NULL, UNIQUE, CHECK y semilla)
-- =========================================================================

SET client_encoding = 'UTF8';

DROP TABLE IF EXISTS hospedaje CASCADE;
DROP TABLE IF EXISTS canil CASCADE;

-- 1. Tabla relacionada: canil
CREATE TABLE canil (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre     VARCHAR(100)   NOT NULL UNIQUE,
    tamanio    VARCHAR(40)    NOT NULL,
    capacidad  INTEGER        NOT NULL,
    tarifa_dia NUMERIC(10, 2) NOT NULL,
    CONSTRAINT chk_canil_nombre     CHECK (CHAR_LENGTH(BTRIM(nombre)) >= 2),
    CONSTRAINT chk_canil_tamanio    CHECK (tamanio IN ('PEQUEÑO', 'MEDIANO', 'GRANDE', 'VIP')),
    CONSTRAINT chk_canil_capacidad  CHECK (capacidad BETWEEN 1 AND 10),
    CONSTRAINT chk_canil_tarifa_dia CHECK (tarifa_dia > 0)
);

-- 2. Tabla principal: hospedaje
CREATE TABLE hospedaje (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo        VARCHAR(20)    NOT NULL UNIQUE,
    mascota       VARCHAR(100)   NOT NULL,
    dueno         VARCHAR(100)   NOT NULL,
    cedula        VARCHAR(10)    NOT NULL,
    fecha_ingreso DATE           NOT NULL,
    dias          INTEGER        NOT NULL,
    valor         NUMERIC(10, 2) NOT NULL,
    estado        VARCHAR(20)    NOT NULL,
    canil_id      BIGINT         NOT NULL,
    CONSTRAINT fk_hospedaje_canil   FOREIGN KEY (canil_id)
        REFERENCES canil (id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_hospedaje_codigo CHECK (codigo ~ '^HSP-[0-9]{4}$'),
    CONSTRAINT chk_hospedaje_mascota CHECK (CHAR_LENGTH(BTRIM(mascota)) >= 2),
    CONSTRAINT chk_hospedaje_dueno  CHECK (CHAR_LENGTH(BTRIM(dueno)) >= 2),
    CONSTRAINT chk_hospedaje_cedula CHECK (cedula ~ '^[0-9]{10}$'),
    CONSTRAINT chk_hospedaje_dias   CHECK (dias BETWEEN 1 AND 30),
    CONSTRAINT chk_hospedaje_valor  CHECK (valor >= 0),
    CONSTRAINT chk_hospedaje_estado CHECK (estado IN ('ACTIVO', 'FINALIZADO'))
);

-- =========================================================================
-- SEMILLA: 5 registros por tabla
-- =========================================================================

INSERT INTO canil (nombre, tamanio, capacidad, tarifa_dia) VALUES
    ('Suite Individual VIP',  'VIP',     1, 25.00),
    ('Canil Pequeño A',       'PEQUEÑO', 4, 12.00),
    ('Canil Mediano B',       'MEDIANO', 3, 15.00),
    ('Zona Jardín Grande',    'GRANDE',  5, 18.00),
    ('Suite Tranquila Senior','VIP',     2, 22.00);

INSERT INTO hospedaje (codigo, mascota, dueno, cedula, fecha_ingreso, dias, valor, estado, canil_id) VALUES
    ('HSP-0001', 'Max',    'Ronald Collaguazo', '1710034065', '2026-12-20',  4, 100.00, 'ACTIVO',     (SELECT id FROM canil WHERE nombre = 'Suite Individual VIP')),
    ('HSP-0002', 'Luna',   'María Torres',      '0926687856', '2026-12-21',  3,  36.00, 'ACTIVO',     (SELECT id FROM canil WHERE nombre = 'Canil Pequeño A')),
    ('HSP-0003', 'Rocky',  'Carlos Pérez',      '1724627086', '2026-12-15',  5,  75.00, 'FINALIZADO', (SELECT id FROM canil WHERE nombre = 'Canil Mediano B')),
    ('HSP-0004', 'Kira',   'Sofía Mendoza',     '1715432108', '2026-12-22',  6, 108.00, 'ACTIVO',     (SELECT id FROM canil WHERE nombre = 'Zona Jardín Grande')),
    ('HSP-0005', 'Toby',   'Andrés Tipán',      '1709876542', '2026-12-18',  2,  44.00, 'FINALIZADO', (SELECT id FROM canil WHERE nombre = 'Suite Tranquila Senior'));
