# Examen Supletorio · Lenguajes de Programación II · Guardería Canina: Hospedaje

Módulo implementado sobre el proyecto base personal (Spring Boot 3.5.16 + Java 21 + JDBC PostgreSQL + Spring-WS + Angular), cumpliendo los requisitos R1–R7 de la guía del examen, más JWT HS256 y Carga Masiva CSV con JDBC Batch + `Savepoint`.

---

## 1. Estructura del módulo agregado

- **Script SQL desde cero:** [`bd.sql`](bd.sql) y actualización automática en [`backend/src/main/resources/schema.sql`](backend/src/main/resources/schema.sql).
- **Paquete nuevo en backend:** `edu.uio.clinicaveterinaria.guarderia`
  - `model/`: `Canil`, `Hospedaje`
  - `dto/`: `CanilResponse`, `HospedajeRequest` (Bean Validation `@Valid`), `HospedajeResponse`
  - `repository/`: `CanilRepository`, `JdbcCanilRepository`, `HospedajeRepository`, `JdbcHospedajeRepository`
  - `service/`: `CanilService`, `CanilServiceImpl`, `HospedajeService`, `HospedajeServiceImpl` (valida cédula ecuatoriana y capacidad de canil en estado `ACTIVO` -> HTTP `409`), `HospedajeConflictoException`, `HospedajeNoEncontradoException`, `CanilNoEncontradoException`
  - `controller/`: `CanilRestController` (`/api/v1/caniles`), `HospedajeRestController` (`/api/v1/hospedajes`), `SesionAuthHelper` (valida `HttpSession` o `JWT Bearer`)
  - `ws/`: `HospedajeSoapEndpoint` (`consultarHospedajePorCodigo`) + `wsdl/hospedajes.xsd`
  - `config/`: `GuarderiaConfig` (inyección por constructor y alias `?wsdl`)
- **Rutas nuevas en frontend Angular:**
  - `/hospedajes` (`frontend/src/app/hospedajes/` + `app.routes.ts`)
  - `/carga-csv` (`frontend/src/app/csv-import/`)
- **Colecciones de prueba y CSV:**
  - REST + SOAP en Insomnia: [`evidencias/Insomnia_GuarderiaCanina.json`](evidencias/Insomnia_GuarderiaCanina.json)
  - SOAP en SoapUI: [`evidencias/SoapUI_GuarderiaCanina.xml`](evidencias/SoapUI_GuarderiaCanina.xml)
  - Carga masiva CSV de ejemplo (`evidencias/`): [`caniles_ejemplo.csv`](evidencias/caniles_ejemplo.csv), [`hospedajes_ejemplo.csv`](evidencias/hospedajes_ejemplo.csv), [`hospedajes_errores_ejemplo.csv`](evidencias/hospedajes_errores_ejemplo.csv), [`caniles_5000.csv`](evidencias/caniles_5000.csv) y [`hospedajes_5000.csv`](evidencias/hospedajes_5000.csv)

---

## 2. Usuarios de prueba por rol

| Usuario | Contraseña | Rol | Permisos sobre `/guarderia/api/v1/hospedajes` |
|---|---|---|---|
| `admin` | `admin123` | `ADMIN` | Listar, consultar, crear, editar y **eliminar (`204`)** |
| `veterinario` | `vet123` | `OPERADOR` *(rol interno `VETERINARIO`)* | Listar, consultar, crear y editar; **eliminar bloqueado (`403`)** |
| *(sin sesión / sin JWT)* | — | — | Todas las rutas devuelven **`401 Unauthorized`** |

---

## 3. Cómo ejecutar desde cero

### Base de datos PostgreSQL
1. Asegúrate de tener PostgreSQL encendido en `localhost:5432` con la base `clinica_veterinaria`.
2. Ejecuta el script limpio del módulo:
   ```powershell
   $env:PGPASSWORD="1234"; & "C:\Program Files\PostgreSQL\17\bin\psql.exe" -U postgres -d clinica_veterinaria -f bd.sql
   ```
   *(Al arrancar Spring Boot, `schema.sql` también crea `usuarios`, `canil` y `hospedaje` si no existen y carga las 5 semillas por tabla).*

### Backend (puerto `8080`)
En IntelliJ usa la configuración **`Guarderia Backend`** (`DB_PASSWORD=1234`), o en terminal:
```powershell
$env:DB_PASSWORD="1234"; cd backend; .\mvnw.cmd spring-boot:run
```

### Frontend Angular (puerto `4200`)
```bash
cd frontend
npm start
```
Abre **http://localhost:4200/hospedajes**, inicia sesión con los botones demo (`admin` o `veterinario`) y gestiona los hospedajes o la carga masiva CSV en **http://localhost:4200/carga-csv**.

---

## 4. Cómo probar REST y SOAP

### REST (`/guarderia/api/v1/hospedajes`)
- `GET /guarderia/api/v1/caniles` → Catálogo de caniles para el `<select>`.
- `GET /guarderia/api/v1/hospedajes` → Listado con `canilNombre`, `canilTamanio`, `canilCapacidad` y `canilTarifaDia`.
- `GET /guarderia/api/v1/hospedajes/{id}` → `200` o `404` (`ApiError`).
- `POST /guarderia/api/v1/hospedajes` → `201 Created` + cabecera `Location`.
- `PUT /guarderia/api/v1/hospedajes/{id}` → `200 OK` o `400`/`404`/`409`.
- `DELETE /guarderia/api/v1/hospedajes/{id}` → `204` (`ADMIN`) o `403` (`OPERADOR`).

**Casos clave para defensa:**
- **400 Bad Request:** enviar `codigo: "MALO"`, `cedula: "123"` o `1710034069` (Módulo 10 inválido), o `dias: 0` (Bean Validation + `CedulaEcuatorianaValidator`).
- **409 Conflict (regla de negocio):** elegir *Suite Individual VIP* (`capacidad = 1`, ya ocupada por `HSP-0001` en estado `ACTIVO`) e intentar registrar otro hospedaje `ACTIVO`.
- **409 Conflict (código único):** repetir `codigo: "HSP-0001"`.
- **401 / 403:** consultar sin cookie ni `Bearer <JWT>` (`401`) o ejecutar `DELETE` con usuario `veterinario` (`403`).

### SOAP (`consultarHospedajePorCodigo`)
- **WSDL:** `http://localhost:8080/guarderia/ws/hospedajes?wsdl` (y `/ws/hospedajes.wsdl`)
- **Endpoint (`POST` con header `Content-Type: text/xml; charset=utf-8`):** `http://localhost:8080/guarderia/ws`
- Código existente (`HSP-0001`) → devuelve los datos reales del hospedaje y su canil desde PostgreSQL.
- Código inexistente (`HSP-9999`) → devuelve `SOAP-ENV:Client` Fault con mensaje descriptivo.
