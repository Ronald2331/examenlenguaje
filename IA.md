# Declaración de Uso de Inteligencia Artificial (IA) · Examen Final LP2

**Estudiante:** Ronald Collaguazo  
**Tema:** Biblioteca · Préstamo de Libros  
**Proyecto base:** Clínica Veterinaria (Spring Boot 3.5.16, Java 21, JDBC PostgreSQL, Spring-WS, Angular 21)

---

## 1. Herramientas usadas y su versión
- **Antigravity IDE / Asistente agéntico (Google Gemini)** integrado en el entorno de desarrollo.
- **JDK 21.0.5**, **Maven Wrapper 3.9.11**, **Node.js v24.16.0**, **Angular CLI**, **Git 2.49.0** y **PostgreSQL 17**.

## 2. Para qué usaste cada una
- **Asistente IA (Antigravity):** apoyo en el diseño de `bd.sql`, paquete `edu.uio.clinicaveterinaria.biblioteca`, DTOs con Bean Validation, endpoint SOAP (`PrestamoSoapEndpoint`), soporte JWT HS256 compatible con `HttpSession`, componente reactivo Angular (`/prestamos`) y colecciones de prueba Insomnia/SoapUI.
- **Maven / JUnit 5 / MockMvc:** verificación de compilación y pruebas automatizadas de reglas de negocio, códigos HTTP (`201`, `200`, `204`, `400`, `401`, `403`, `404`, `409`), autenticación `HttpSession`/`JWT` y `SOAP Fault`.
- **Angular CLI (`ng build`) / PostgreSQL (`psql`):** verificación del bundle frontend y ejecución desde cero del script `bd.sql`.

## 3. Los prompts principales, copiados tal como los escribiste
1. *"crea eso porfa con tolo lo que tenemos con el tema 6 porfa"* (adjuntando el documento PDF del examen final de Lenguajes de Programación II).
2. *"crea en el inicio de secion porfa sin dañar el codigo"* (solicitando tokens JWT junto a la sesión existente).
3. *"puedes cambiar todo sobre una biblioteca porfa asi todo lo mismo solo cambia el tema porfa guiate con el pdf porfa"*.

## 4. Qué partes del desarrollo fueron asistidas por IA
- Redacción de `bd.sql` y actualización de `schema.sql` para `libro` y `prestamo`.
- Implementación del paquete `edu.uio.clinicaveterinaria.biblioteca` (`model`, `dto`, `repository`, `service`, `controller`, `ws`, `config`).
- Servicio `JwtService` (HS256 sin dependencias externas) e integración en `AuthApiServlet` y `SesionAuthHelper`.
- Creación de la ruta Angular `/prestamos`, `PrestamoService`, `PrestamosComponent` con `ReactiveFormsModule` y colecciones de prueba en `evidencias/`.

## 5. Qué modificaste del código generado o sugerido, con un ejemplo concreto
- **Regla de disponibilidad de ejemplares en `PrestamoServiceImpl.validarYConstruir(...)`:** al editar un préstamo existente (`actualizarPrestamo`), se excluyó el propio `id` en `countActivosByLibroId(libro.getId(), id)` para permitir actualizar un préstamo `ACTIVO` o cambiarlo a `DEVUELTO` sin bloquearse a sí mismo con `409`.
- **Validación en el formulario Angular (`PrestamosComponent`):** se validaron en el cliente formato de código (`PRE-0001`), cédula de 10 dígitos, rango de días (`1..30`) y valor (`>= 0`), dejando la verificación de ejemplares disponibles en el `PrestamoServiceImpl` del backend para demostrar el `409 Conflict` directamente desde la interfaz.

## 6. Cómo verificaste que la solución era correcta
- **PostgreSQL (`psql`):** ejecución limpia desde cero de `bd.sql` en `clinica_veterinaria`, verificando tablas `libro` y `prestamo` con PK `IDENTITY`, FK, `UNIQUE`, `CHECK` y 5 semillas por tabla.
- **Pruebas automatizadas del backend (`./mvnw test`):** `PrestamoServiceImplTest`, `PrestamoRestAndSoapTest` y `AuthServiceTest` verificando `401`, `400`, `409`, `201 + Location`, `403`, `204`, `404`, `JWT Bearer` y `SOAP Fault`.
- **Compilación del frontend (`npm run build`):** generación del bundle Angular con la ruta `/prestamos`.

## 7. Un error o limitación de la IA que detectaste y cómo lo corregiste
- **Error 1 (Codificación UTF-8 en `psql` sobre Windows):** al ejecutar scripts SQL desde PowerShell, `psql` interpretaba tildes UTF-8 como Windows-1252. Se agregó `SET client_encoding = 'UTF8';` al inicio de `bd.sql`.
- **Error 2 (WSDL `?wsdl` vs `.wsdl`):** Spring-WS (`DefaultWsdl11Definition`) publica el WSDL en `/ws/prestamos.wsdl` mientras el examen pide visibilidad en `?wsdl`. Se agregó `wsdlQueryAliasFilter()` en `BibliotecaConfig.java` para reenviar `GET /ws/prestamos?wsdl` hacia `/ws/prestamos.wsdl`.
- **Error 3 (Traducción de restricciones PostgreSQL):** las excepciones `SQLException` (`23505`, `23514`, `23503`) lanzadas como `AccesoDatosException` se tradujeron a `409 Conflict` en `GlobalExceptionHandler` y `JdbcPrestamoRepository` para evitar respuestas `500`.

## 8. Qué decidiste y escribiste sin IA
- Selección del proyecto base personal (`base-examen`), estructura de las 5 obras semilla de `libro` (incluyendo un libro con `ejemplares = 1` ocupado por `PRE-0001` para disparar `409` de inmediato) y credenciales por rol (`ADMIN` y `OPERADOR`).
