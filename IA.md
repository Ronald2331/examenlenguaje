# Declaración de Uso de Inteligencia Artificial (IA) · Examen Supletorio LP2

**Estudiante:** Ronald Collaguazo  
**Tema:** Guardería Canina · Hospedaje  
**Proyecto base:** Proyecto personal Spring Boot 3.5.16, Java 21, JDBC PostgreSQL, Spring-WS, Angular 22

---

## 1. Herramientas usadas y su versión
- **Antigravity IDE / Asistente agéntico (Google Gemini)** integrado en el entorno de desarrollo.
- **JDK 21.0.5**, **Maven Wrapper 3.9.11**, **Node.js v24.16.0**, **Angular CLI**, **Git 2.49.0** y **PostgreSQL 17**.

## 2. Para qué usaste cada una
- **Asistente IA (Antigravity):** apoyo en el diseño de `bd.sql`, paquete `edu.uio.clinicaveterinaria.guarderia`, DTOs con Bean Validation, endpoint SOAP (`HospedajeSoapEndpoint`), soporte JWT HS256 compatible con `HttpSession`, carga masiva CSV con `JDBC Batch + Savepoint`, componente reactivo Angular (`/hospedajes`) y colecciones de prueba Insomnia/SoapUI.
- **Maven / JUnit 5 / MockMvc:** verificación de compilación y pruebas automatizadas de reglas de negocio, códigos HTTP (`201`, `200`, `204`, `400`, `401`, `403`, `404`, `409`), autenticación `HttpSession`/`JWT` y `SOAP Fault`.
- **Angular CLI (`ng build`) / PostgreSQL (`psql`):** verificación del bundle frontend y ejecución desde cero de `bd.sql`.

## 3. Los prompts principales, copiados tal como los escribiste
1. *"crea eso porfa con tolo lo que tenemos con el tema 6 porfa"* (adjuntando el documento PDF del examen de Lenguajes de Programación II).
2. *"crea en el inicio de secion porfa sin dañar el codigo"* (solicitando tokens JWT junto a la sesión existente).
3. *"ayudame para agregar lo de la carga masiva porfa"*.
4. *"ahora quiero que hagas todo sobre una guarderia canina: hospedaje porfa"*.
5. *"puedes revisar si esta todo y explicarme porfa"* (verificando la rúbrica oficial del Examen Supletorio).

## 4. Qué partes del desarrollo fueron asistidas por IA
- Redacción de `bd.sql` y limpieza de `schema.sql` para mantener únicamente `usuarios`, `canil` y `hospedaje`.
- Implementación del paquete `edu.uio.clinicaveterinaria.guarderia` (`model`, `dto`, `repository`, `service`, `controller`, `ws`, `config`).
- Integración de `CedulaEcuatorianaValidator` en registro de usuarios, `HospedajeServiceImpl` y `CsvImportService`.
- Servicio `JwtService` (HS256 sin dependencias externas) e integración en `AuthApiServlet` y `SesionAuthHelper`.
- Creación de la ruta Angular `/hospedajes` (`HospedajesComponent`, cálculo automático de tarifa por días, validaciones reactivas) y adaptación de `/carga-csv`.

## 5. Qué modificaste del código generado o sugerido, con un ejemplo concreto
- **Regla de capacidad del canil en `HospedajeServiceImpl.validarYConstruir(...)`:** al editar un hospedaje existente (`actualizarHospedaje`), se excluyó el propio `id` en `countActivosByCanilId(canil.getId(), id)` para permitir actualizar un hospedaje `ACTIVO` o cambiar su estado a `FINALIZADO` sin bloquearse a sí mismo con `409`.
- **Validación de cédula ecuatoriana (Módulo 10):** se integró `CedulaEcuatorianaValidator.validarONormalizar(...)` en `HospedajeServiceImpl` y `CsvImportService`, además de la validación reactiva en vivo en Angular.

## 6. Cómo verificaste que la solución era correcta
- **PostgreSQL (`psql`):** ejecución limpia en `clinica_veterinaria`, comprobando con `\dt` únicamente las 3 tablas `canil`, `hospedaje` y `usuarios` con PK `IDENTITY`, FK, `UNIQUE`, `CHECK` y 5 semillas por tabla.
- **Pruebas automatizadas del backend (`.\mvnw.cmd test`):** `HospedajeServiceImplTest`, `HospedajeRestAndSoapTest` y `AuthServiceTest` verificando `401`, `400`, `409`, `201 + Location`, `403`, `204`, `404`, `JWT Bearer` y `SOAP Fault`.
- **Pruebas en vivo (Insomnia / PowerShell / Browser):** verificación de `/guarderia/api/auth/login`, `/guarderia/api/v1/hospedajes`, `/guarderia/api/csv/tablas` y SOAP `consultarHospedajePorCodigo` con `Content-Type: text/xml; charset=utf-8`.

## 7. Un error o limitación de la IA que detectaste y cómo lo corregiste
- **Error 1 (Codificación UTF-8 en `psql` sobre Windows):** al ejecutar scripts SQL desde PowerShell, `psql` interpretaba tildes UTF-8 como Windows-1252. Se agregó `SET client_encoding = 'UTF8';` al inicio de `bd.sql`.
- **Error 2 (WSDL `?wsdl` vs `.wsdl` y `Content-Type` en Insomnia):** Spring-WS publica el WSDL en `/ws/hospedajes.wsdl` y rechaza `application/xml` con HTTP `500` (`Invalid Content-Type:application/xml`). Se agregó `wsdlQueryAliasFilter()` en `GuarderiaConfig.java` y se configuró `Content-Type: text/xml; charset=utf-8` para SOAP 1.1.
- **Error 3 (Traducción de restricciones PostgreSQL):** las excepciones `SQLException` (`23505`, `23514`, `23503`) lanzadas como `AccesoDatosException` se tradujeron a `409 Conflict` en `GlobalExceptionHandler` y `JdbcHospedajeRepository` para evitar respuestas `500`.

## 8. Qué decidiste y escribiste sin IA
- Selección del proyecto base personal (`base-examen`), diseño de los 5 caniles semilla (incluyendo `Suite Individual VIP` con `capacidad = 1` ocupada por `HSP-0001` para demostrar `409` al instante) y separación entre `usuarios` (seguridad) y `hospedaje` (negocio).
