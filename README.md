# Examen Final · Lenguajes de Programación II · Tema 6: Coworking (Reservas de Salas)

Módulo implementado sobre el proyecto base **Clínica Veterinaria** (Spring Boot 3.5.16 + Java 21 + JDBC PostgreSQL + Spring-WS + Angular 21).

---

## 1. Estructura del módulo agregado

- **Script SQL desde cero:** [`bd.sql`](bd.sql) y actualización incremental en [`backend/src/main/resources/schema.sql`](backend/src/main/resources/schema.sql).
- **Paquete nuevo en backend:** `edu.uio.clinicaveterinaria.coworking`
  - `model/`: `Sala`, `Reserva`
  - `dto/`: `SalaResponse`, `ReservaRequest` (Bean Validation `@Valid`), `ReservaResponse`
  - `repository/`: `SalaRepository`, `JdbcSalaRepository`, `ReservaRepository`, `JdbcReservaRepository`
  - `service/`: `SalaService`, `SalaServiceImpl`, `ReservaService`, `ReservaServiceImpl`, `ReservaConflictoException`, `ReservaNoEncontradaException`, `SalaNoEncontradaException`
  - `controller/`: `SalaRestController` (`/api/v1/salas`), `ReservaRestController` (`/api/v1/reservas`), `SesionAuthHelper`
  - `ws/`: `ReservaSoapEndpoint` + `wsdl/reservas.xsd`
  - `config/`: `CoworkingConfig` (inyección por constructor y alias `?wsdl`)
- **Ruta nueva en frontend Angular:** `/reservas` (`frontend/src/app/reservas/` + `app.routes.ts`).
- **Colecciones de prueba:**
  - REST + SOAP en Insomnia: [`evidencias/Insomnia_Tema6_Coworking.json`](evidencias/Insomnia_Tema6_Coworking.json)
  - SOAP en SoapUI: [`evidencias/SoapUI_Tema6_Coworking.xml`](evidencias/SoapUI_Tema6_Coworking.xml)

---

## 2. Usuarios de prueba por rol

| Usuario | Contraseña | Rol | Permisos sobre `/api/v1/reservas` |
|---|---|---|---|
| `admin` | `admin123` | `ADMIN` | Listar, consultar, crear, editar y **eliminar (`204`)** |
| `veterinario` | `vet123` | `VETERINARIO` | Listar, consultar, crear y editar; **eliminar bloqueado (`403`)** |
| *(sin sesión)* | — | — | Todas las rutas devuelven **`401 Unauthorized`** |

---

## 3. Cómo ejecutar desde cero

### Base de datos PostgreSQL
1. Asegúrate de tener PostgreSQL encendido en `localhost:5432` con la base `clinica_veterinaria`.
2. Ejecuta el script limpio del módulo:
   ```bash
   psql -U postgres -d clinica_veterinaria -f bd.sql
   ```
   (Al arrancar Spring Boot, `schema.sql` también crea las tablas si no existen y carga las 5 semillas por tabla).

### Backend (puerto `8080`)
En IntelliJ o terminal (configurando `DB_PASSWORD` en tus variables de entorno):
```bash
cd backend
./mvnw spring-boot:run
```

### Frontend Angular (puerto `4200`)
```bash
cd frontend
npm start
```
Abre **http://localhost:4200/reservas**, inicia sesión con los botones demo (`admin` o `veterinario`) y gestiona las reservas.

---

## 4. Cómo probar REST y SOAP

### REST (`/clinica-veterinaria/api/v1/reservas`)
- `GET /clinica-veterinaria/api/v1/salas` → Catálogo de salas para el `<select>`.
- `GET /clinica-veterinaria/api/v1/reservas` → Listado con `salaNombre` y `salaCapacidad`.
- `GET /clinica-veterinaria/api/v1/reservas/{id}` → `200` o `404` (`ApiError`).
- `POST /clinica-veterinaria/api/v1/reservas` → `201 Created` + cabecera `Location`.
- `PUT /clinica-veterinaria/api/v1/reservas/{id}` → `200 OK` o `400`/`404`/`409`.
- `DELETE /clinica-veterinaria/api/v1/reservas/{id}` → `204` (`ADMIN`) o `403` (`VETERINARIO`).

**Casos clave para defensa:**
- **400 Bad Request:** enviar `codigo: "MALO"` o `personas: 0` (Bean Validation devuelve `erroresCampos`).
- **409 Conflict (regla de negocio):** elegir `Sala Pichincha` (capacidad `4`) e ingresar `personas: 10`.
- **409 Conflict (código único):** repetir `codigo: "RES-0001"`.
- **401 / 403:** consultar sin cookie de sesión (`401`) o ejecutar `DELETE` con usuario `veterinario` (`403`).

### SOAP (`consultarReservaPorCodigo`)
- **WSDL:** `http://localhost:8080/clinica-veterinaria/ws/reservas?wsdl` (y `/ws/reservas.wsdl`)
- **Endpoint:** `http://localhost:8080/clinica-veterinaria/ws`
- Código existente (`RES-0001`) → devuelve los datos reales de PostgreSQL.
- Código inexistente (`RES-9999`) → devuelve `SOAP-ENV:Client` Fault con mensaje descriptivo.
