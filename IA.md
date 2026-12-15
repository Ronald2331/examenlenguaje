# Declaración de Uso de Inteligencia Artificial (IA) · Examen Final LP2

**Estudiante:** Ronald Collaguazo  
**Tema asignado:** Tema 6 · Coworking: reservas de salas  
**Proyecto base:** Clínica Veterinaria (Spring Boot 3.5.16, Java 21, JDBC PostgreSQL, Spring-WS, Angular 21)

---

## 1. Herramientas usadas y su versión
- **Antigravity IDE / Asistente agéntico (Google Gemini)** integrado en el entorno de desarrollo.
- **JDK 21.0.5**, **Maven Wrapper 3.9.11**, **Node.js v24.16.0**, **Angular CLI**, **Git 2.49.0** y **PostgreSQL**.

## 2. Para qué usaste cada una
- **Asistente IA (Antigravity):** apoyo en la generación del esquema SQL (`bd.sql`), estructura inicial del paquete `coworking`, DTOs con Bean Validation, endpoint SOAP (`ReservaSoapEndpoint`), componente reactivo Angular (`/reservas`) y archivos base de Insomnia/SoapUI.
- **Maven / JUnit 5 / MockMvc:** verificación de compilación y pruebas automatizadas de reglas de negocio, códigos HTTP (`201`, `200`, `204`, `400`, `401`, `403`, `404`, `409`) y SOAP Fault.
- **Angular CLI (`ng build`) / PostgreSQL (`psql`):** verificación de compilación del frontend y ejecución del script SQL.

## 3. Los prompts principales, copiados tal como los escribiste
1. *"crea eso porfa con tolo lo que tenemos con el tema 6 porfa"* (adjuntando el documento PDF del examen final de Lenguajes de Programación II).
2. *"puebes cambiar los nombres de clinica veterinaria para explicar que es otro proyecto"* / *"porque sigue diciendo clinica veterinaria"* / *"puedes cambiar el fronen lo de clinica veterinaria y eso si quieres puedes modificar sin dañar nada"*.

## 4. Qué partes del desarrollo fueron asistidas por IA
- Redacción de `bd.sql` y actualización de `schema.sql` para `sala` y `reserva`.
- Implementación del paquete `edu.uio.clinicaveterinaria.coworking` (`model`, `dto`, `repository`, `service`, `controller`, `ws`, `config`).
- Integración de nuevas excepciones (`404`, `409`, `SQLState` de PostgreSQL) en `GlobalExceptionHandler`.
- Creación de la ruta Angular `/reservas`, `ReservaService`, `ReservasComponent` con `ReactiveFormsModule` y colecciones de prueba en `evidencias/`.
- Refactorización de la clase de arranque a `CoworkingApplication`, `context-path` a `/coworking` y limpieza visual del frontend Angular.

## 5. Qué modificaste del código generado o sugerido, con un ejemplo concreto
- **Corrección en `JdbcReservaRepository.update(...)`:** inicialmente en la línea de asignación del `WHERE id = ?` se había generado una expresión condicional `reserva.getSalaId() != null ? reserva.getId() : 0L`, la cual se corrigió a `ps.setLong(8, reserva.getId());` para evitar fallos silenciosos si cambiara la validación previa.
- **Validación de la regla de negocio en el formulario Angular (`ReservasComponent`):** se decidió intencionalmente no bloquear `personas > sala.capacidad` en el cliente (`Validators.min(1)` solamente) para permitir que la regla del backend en `ReservaServiceImpl` responda con `HTTP 409 Conflict` y el usuario pueda observar el mensaje real del servidor en pantalla.

## 6. Cómo verificaste que la solución era correcta
- **PostgreSQL (`psql`):** ejecución limpia desde cero de `bd.sql` en `clinica_veterinaria`, verificando la creación de `sala` y `reserva` y sus 5 semillas por tabla.
- **Pruebas automatizadas del backend (`./mvnw test`):** `ReservaServiceImplTest`, `ReservaRestAndSoapTest` y `AuthServiceTest` (**7 pruebas pasadas, 0 fallos**).
- **Pruebas en vivo REST y SOAP contra Tomcat + PostgreSQL:** verificación de `401` sin sesión, `200` login/salas/reservas, `400` Bean Validation, `409` superando capacidad de sala (`Sala Pichincha`, cap. `4`), `201 + Location`, `403` `DELETE` con operador, `204` `DELETE` con admin, `404` tras eliminar, `GET /coworking/ws/reservas?wsdl` (`200`), SOAP `RES-0001` (datos reales) y SOAP `RES-9999` (`SOAP-ENV:Client` Fault).
- **Compilación del frontend (`npm run build`):** bundle Angular sin errores y prueba en vivo en `http://localhost:4200/reservas`.

## 7. Un error o limitación de la IA que detectaste y cómo lo corregiste
- **Error 1 (Codificación UTF-8 en `psql` sobre Windows):** al ejecutar `bd.sql` en Windows PowerShell, `psql` leyó tildes UTF-8 como Windows-1252 (`MarÃ­a` en lugar de `María`). Se detectó al consultar `SELECT * FROM reserva;` y se corrigió agregando `SET client_encoding = 'UTF8';` al inicio de `bd.sql` y re-ejecutándolo.
- **Error 2 (WSDL `?wsdl` vs `.wsdl`):** Spring-WS (`DefaultWsdl11Definition`) expone por defecto el contrato en `/ws/reservas.wsdl`, mientras que el requisito del examen exige visibilidad en `?wsdl`. Se agregó `wsdlQueryAliasFilter()` en `CoworkingConfig.java` para reenviar `GET /ws/reservas?wsdl` hacia `/ws/reservas.wsdl`.
- **Error 3 (Traducción de restricciones PostgreSQL y `MavenRunConfiguration`):** se tradujeron los SQLStates `23505`/`23514`/`23503` a `409 Conflict` en `GlobalExceptionHandler` para evitar respuestas `500`, y en IntelliJ se configuró `Coworking Backend` como `MavenRunConfiguration` (`spring-boot:run`) al abrir la carpeta raíz y ver `module not specified`.

## 8. Qué decidiste y escribiste sin IA
- Selección de la arquitectura del proyecto base personal (`Collaguazo_Ronald_ClinicaVeterinaria_SpringBoot_Java21` + `clinica-veterinaria-frontend`) como base del módulo y mantenimiento de las credenciales por rol (`ADMIN` y `VETERINARIO`) y conexión por variables de entorno (`DB_PASSWORD`).
- Definición de los nombres y capacidades de las 5 salas semilla (`Sala Pichincha` a `Sala Chimborazo`) y criterios de prueba para demostrar en defensa los códigos `400`, `401`, `403`, `404`, `409` y `SOAP Fault`.
