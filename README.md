# Examen Final · Lenguajes de Programación II · Biblioteca: Préstamo de Libros

Módulo implementado sobre el proyecto base **Clínica Veterinaria** (Spring Boot 3.5.16 + Java 21 + JDBC PostgreSQL + Spring-WS + Angular 21), cumpliendo los requisitos R1–R7 de la guía del examen.

---

## 1. Estructura del módulo agregado

- **Script SQL desde cero:** [`bd.sql`](bd.sql) y actualización incremental en [`backend/src/main/resources/schema.sql`](backend/src/main/resources/schema.sql).
- **Paquete nuevo en backend:** `edu.uio.clinicaveterinaria.biblioteca`
  - `model/`: `Libro`, `Prestamo`
  - `dto/`: `LibroResponse`, `PrestamoRequest` (Bean Validation `@Valid`), `PrestamoResponse`
  - `repository/`: `LibroRepository`, `JdbcLibroRepository`, `PrestamoRepository`, `JdbcPrestamoRepository`
  - `service/`: `LibroService`, `LibroServiceImpl`, `PrestamoService`, `PrestamoServiceImpl`, `PrestamoConflictoException`, `PrestamoNoEncontradoException`, `LibroNoEncontradoException`
  - `controller/`: `LibroRestController` (`/api/v1/libros`), `PrestamoRestController` (`/api/v1/prestamos`), `SesionAuthHelper` (valida `HttpSession` o `JWT Bearer`)
  - `ws/`: `PrestamoSoapEndpoint` (`consultarPrestamoPorCodigo`) + `wsdl/prestamos.xsd`
  - `config/`: `BibliotecaConfig` (inyección por constructor y alias `?wsdl`)
- **Ruta nueva en frontend Angular:** `/prestamos` (`frontend/src/app/prestamos/` + `app.routes.ts`).
- **Colecciones de prueba y CSV:**
  - REST + SOAP en Insomnia: [`evidencias/Insomnia_Biblioteca.json`](evidencias/Insomnia_Biblioteca.json)
  - SOAP en SoapUI: [`evidencias/SoapUI_Biblioteca.xml`](evidencias/SoapUI_Biblioteca.xml)
  - Carga masiva CSV de ejemplo: [`evidencias/libros_ejemplo.csv`](evidencias/libros_ejemplo.csv), [`evidencias/prestamos_ejemplo.csv`](evidencias/prestamos_ejemplo.csv) y [`evidencias/prestamos_errores_ejemplo.csv`](evidencias/prestamos_errores_ejemplo.csv)

---

## 2. Usuarios de prueba por rol

| Usuario | Contraseña | Rol | Permisos sobre `/biblioteca/api/v1/prestamos` |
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
   (Al arrancar Spring Boot, `schema.sql` también crea las tablas si no existen y carga las 5 semillas por tabla.)

### Backend (puerto `8080`)
En IntelliJ usa la configuración **`Biblioteca Backend`** (`DB_PASSWORD=1234`), o en terminal:
```bash
cd backend
./mvnw spring-boot:run
```

### Frontend Angular (puerto `4200`)
```bash
cd frontend
npm start
```
Abre **http://localhost:4200/prestamos**, inicia sesión con los botones demo (`admin` o `veterinario`) y gestiona los préstamos.

---

## 4. Cómo probar REST y SOAP

### REST (`/biblioteca/api/v1/prestamos`)
- `GET /biblioteca/api/v1/libros` → Catálogo de libros para el `<select>`.
- `GET /biblioteca/api/v1/prestamos` → Listado con `libroTitulo`, `libroAutor` y `libroEjemplares`.
- `GET /biblioteca/api/v1/prestamos/{id}` → `200` o `404` (`ApiError`).
- `POST /biblioteca/api/v1/prestamos` → `201 Created` + cabecera `Location`.
- `PUT /biblioteca/api/v1/prestamos/{id}` → `200 OK` o `400`/`404`/`409`.
- `DELETE /biblioteca/api/v1/prestamos/{id}` → `204` (`ADMIN`) o `403` (`OPERADOR`).

**Casos clave para defensa:**
- **400 Bad Request:** enviar `codigo: "MALO"` o `cedula: "123"` o `dias: 0` (Bean Validation devuelve `erroresCampos`).
- **409 Conflict (regla de negocio):** elegir *Cien años de soledad* (`ejemplares = 1`, que ya tiene `PRE-0001` en estado `ACTIVO`) e intentar registrar otro préstamo `ACTIVO`.
- **409 Conflict (código único):** repetir `codigo: "PRE-0001"`.
- **401 / 403:** consultar sin cookie ni `Bearer <JWT>` (`401`) o ejecutar `DELETE` con usuario `veterinario` (`403`).

### SOAP (`consultarPrestamoPorCodigo`)
- **WSDL:** `http://localhost:8080/biblioteca/ws/prestamos?wsdl` (y `/ws/prestamos.wsdl`)
- **Endpoint:** `http://localhost:8080/biblioteca/ws`
- Código existente (`PRE-0001`) → devuelve los datos reales de PostgreSQL.
- Código inexistente (`PRE-9999`) → devuelve `SOAP-ENV:Client` Fault con mensaje descriptivo.
