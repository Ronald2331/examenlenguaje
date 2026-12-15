-- =========================================================================
-- INSTITUTO SUPERIOR TECNOLÓGICO QUITO (ITQ)
-- Examen Final · Lenguajes de Programación II · Tema 6: Coworking - Reservas de Salas
-- Script PostgreSQL ejecutable desde cero (PK IDENTITY, FK, NOT NULL, UNIQUE, CHECK y semilla)
-- =========================================================================

SET client_encoding = 'UTF8';

DROP TABLE IF EXISTS reserva CASCADE;
DROP TABLE IF EXISTS sala CASCADE;

-- 1. Tabla relacionada: sala
CREATE TABLE sala (
    id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre    VARCHAR(80) NOT NULL UNIQUE,
    capacidad INTEGER     NOT NULL,
    CONSTRAINT chk_sala_nombre    CHECK (CHAR_LENGTH(BTRIM(nombre)) >= 2),
    CONSTRAINT chk_sala_capacidad CHECK (capacidad BETWEEN 2 AND 30)
);

-- 2. Tabla principal: reserva
CREATE TABLE reserva (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo      VARCHAR(20)    NOT NULL UNIQUE,
    responsable VARCHAR(100)   NOT NULL,
    fecha       DATE           NOT NULL,
    personas    INTEGER        NOT NULL,
    valor       NUMERIC(10, 2) NOT NULL,
    estado      VARCHAR(20)    NOT NULL,
    sala_id     BIGINT         NOT NULL,
    CONSTRAINT fk_reserva_sala        FOREIGN KEY (sala_id)
        REFERENCES sala (id) ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT chk_reserva_codigo      CHECK (codigo ~ '^RES-[0-9]{4}$'),
    CONSTRAINT chk_reserva_responsable CHECK (CHAR_LENGTH(BTRIM(responsable)) >= 2),
    CONSTRAINT chk_reserva_personas    CHECK (personas > 0),
    CONSTRAINT chk_reserva_valor       CHECK (valor >= 0),
    CONSTRAINT chk_reserva_estado      CHECK (estado IN ('CONFIRMADA', 'CANCELADA'))
);

-- =========================================================================
-- SEMILLA: 5 registros por tabla
-- =========================================================================

INSERT INTO sala (nombre, capacidad) VALUES
    ('Sala Pichincha', 4),
    ('Sala Cotopaxi', 8),
    ('Sala Antisana', 12),
    ('Sala Cayambe', 20),
    ('Sala Chimborazo', 30);

INSERT INTO reserva (codigo, responsable, fecha, personas, valor, estado, sala_id) VALUES
    ('RES-0001', 'Ronald Collaguazo', '2026-12-16', 3,  45.00, 'CONFIRMADA', (SELECT id FROM sala WHERE nombre = 'Sala Pichincha')),
    ('RES-0002', 'María Torres',      '2026-12-17', 6,  80.50, 'CONFIRMADA', (SELECT id FROM sala WHERE nombre = 'Sala Cotopaxi')),
    ('RES-0003', 'Carlos Pérez',      '2026-12-18', 10, 120.00,'CONFIRMADA', (SELECT id FROM sala WHERE nombre = 'Sala Antisana')),
    ('RES-0004', 'Sofía Mendoza',     '2026-12-19', 15, 0.00,  'CANCELADA',  (SELECT id FROM sala WHERE nombre = 'Sala Cayambe')),
    ('RES-0005', 'Andrés Tipán',      '2026-12-20', 22, 240.00,'CONFIRMADA', (SELECT id FROM sala WHERE nombre = 'Sala Chimborazo'));
