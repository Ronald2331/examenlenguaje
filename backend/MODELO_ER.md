# Modelo Entidad-Relación (ER) · Clínica Veterinaria

## 1. Diagrama Entidad-Relación

```mermaid
erDiagram
    ESPECIES ||--o{ CONSULTA_VETERINARIA : "clasifica (1:N)"

    ESPECIES {
        BIGSERIAL id PK
        VARCHAR(30) nombre UK "NOT NULL, CHECK >= 2 chars"
        VARCHAR(150) descripcion "NOT NULL, CHECK >= 5 chars"
        BOOLEAN activo "NOT NULL DEFAULT TRUE"
    }

    CONSULTA_VETERINARIA {
        BIGSERIAL id PK
        VARCHAR(60) mascota "NOT NULL, CHECK >= 1 char"
        VARCHAR(80) dueno "NOT NULL, CHECK >= 2 chars"
        VARCHAR(30) especie "NOT NULL"
        BIGINT especie_id FK "NOT NULL -> especies(id)"
        VARCHAR(250) motivo "NOT NULL, CHECK >= 5 chars"
    }

    USUARIOS {
        BIGSERIAL id PK
        VARCHAR(50) username UK "NOT NULL, CHECK >= 3 chars"
        VARCHAR(255) password_hash "NOT NULL (PBKDF2)"
        VARCHAR(120) nombre_completo "NOT NULL"
        VARCHAR(10) cedula UK "CHECK 10 dígitos ecuatoriana"
        VARCHAR(30) rol "NOT NULL CHECK IN ('ADMIN','VETERINARIO')"
        TIMESTAMP creado_en "NOT NULL DEFAULT CURRENT_TIMESTAMP"
    }
```

## 2. Resumen de Restricciones

- **`especies` (Catálogo maestro):**
  - `PK`: `id` (`BIGSERIAL`)
  - `UNIQUE`: `nombre` (evita especies duplicadas)
  - `NOT NULL` y `CHECK` en `nombre`, `descripcion` y `activo`.
- **`consulta_veterinaria` (Entidad principal):**
  - `PK`: `id` (`BIGSERIAL`)
  - `FK`: `especie_id` → `especies(id)` (`ON UPDATE CASCADE ON DELETE RESTRICT`)
  - `UNIQUE`: índice `ux_consulta_veterinaria_datos` sobre `(LOWER(BTRIM(mascota)), LOWER(BTRIM(dueno)), LOWER(BTRIM(especie)), LOWER(BTRIM(motivo)))`
  - `NOT NULL` y `CHECK` en longitudes mínimas.
- **`usuarios` (Seguridad y carga masiva):**
  - `PK`: `id` (`BIGSERIAL`)
  - `UNIQUE`: `username` y `uk_usuarios_cedula` sobre `cedula`
  - `CHECK`: formato numérico de 10 dígitos en `cedula` y rol permitido (`ADMIN` o `VETERINARIO`).
