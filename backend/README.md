# Clínica Veterinaria · CRUD con Spring Boot + PostgreSQL · Java 21

**Proyecto académico de práctica:** Collaguazo Ronald · Tema 10: Clínica Veterinaria (mascota, dueño, especie, motivo).

## Objetivo de esta versión

Abrir en IntelliJ IDEA y ejecutarlo **con el botón verde Run**, igual que el proyecto CRM Artesanal de Spring Boot. No necesitas descargar ni instalar Tomcat: viene **integrado** a través de `spring-boot-starter-web`.

**Atención:** esta versión conserva **Jakarta Servlet**, `JSP`, `JDBC` y PostgreSQL. Spring Boot se utiliza para iniciar el servidor embebido. `@ServletComponentScan` registra `ConsultaServlet`, `ConsultaApiServlet` y `DatabaseInitializer`. El archivo es un WAR ejecutable, porque para JSP Spring Boot no admite JAR ejecutable.

## Requisitos

- IntelliJ IDEA y **JDK 21** (en Project Structure, elige el SDK 21 que ya tienes).
- PostgreSQL instalado y encendido, en `localhost:5432` por defecto.
- Base de datos `clinica_veterinaria` existente (ya aparece en tu pgAdmin).
- Acceso a Maven Central para que IntelliJ descargue las dependencias en el primer inicio.

## Paso a paso: ejecutar con el botón verde

1. **Descomprime** el ZIP. En IntelliJ, ve a **File > Open** y selecciona la carpeta descomprimida que contiene `pom.xml`. Evita abrir el nivel de carpeta superior: el IDE debe reconocer este `pom.xml` como el proyecto principal.
2. Ve a **File > Project Structure > Project** y selecciona **SDK: 21** y **Language level: SDK default**. En **Settings > Build Tools > Maven > Runner**, comprueba que la JRE esté en Java 21.
3. Abre `pom.xml`; a continuación, **Maven > Sync Project** para descargar Spring Boot y las demás dependencias.
4. En el panel izquierdo abre `src/main/java/edu/uio/clinicaveterinaria/ClinicaVeterinariaApplication.java`.
5. Junto a `public static void main` aparecerá un triángulo verde. Antes de arrancar, abre **Run > Edit Configurations**, selecciona (o crea ejecutándola una vez) la configuración **ClinicaVeterinariaApplication** y en **Environment variables** escribe **DB_PASSWORD=tu_clave_postgres**. Sustituye `tu_clave_postgres` por tu clave **solo dentro de IntelliJ**, nunca por chat.
   - Si la base o el usuario difieren, agrega `DB_URL=jdbc:postgresql://localhost:5432/clinica_veterinaria` y `DB_USER=postgres` en ese mismo cuadro. En Windows pueden escribirse como entradas separadas en la ventana del editor de variables.
6. Pulsa **Run ▶** en `ClinicaVeterinariaApplication.main()`. La consola mostrará el arranque de Spring Boot y el servidor integrado en el puerto 8080. Espera a que aparezca `Started ClinicaVeterinariaApplication`.
7. Abre `http://localhost:8080/clinica-veterinaria/consultas`.

Si IntelliJ te muestra `DB_PASSWORD` ausente, vuelve a **Run > Edit Configurations > Environment variables**. No necesitas cambiar la contraseña dentro del código.

Si aparece `Connection refused`, verifica que PostgreSQL esté iniciado, puerto 5432, servidor `localhost`. Si aparece `password authentication failed`, el usuario/contraseña no coinciden con PostgreSQL. Si el puerto 8080 está ocupado, cambia `server.port=8081` en `application.properties` y abre la misma URL usando `8081`.

## Operaciones

- Interfaz web: `GET http://localhost:8080/clinica-veterinaria/consultas`.
- API JSON: `GET /clinica-veterinaria/api/consultas` (200), `GET /api/consultas/{id}` (200/404), `POST /api/consultas` (201), `PUT /api/consultas/{id}` (200), `DELETE /api/consultas/{id}` (204).
- Filtrar: `GET /clinica-veterinaria/api/consultas?especie=Perro`.
- Ejemplo JSON para POST/PUT:

```json
{"mascota":"Luna","dueno":"Ronald Collaguazo","especie":"Perro","motivo":"Vacunación anual"}
```

**La base de datos es persistente**. `src/main/resources/schema.sql` crea la tabla e índice con `IF NOT EXISTS`; reiniciar la app no elimina registros. No se incluyen contraseñas reales ni credenciales por defecto.

## Qué cambió frente al ZIP anterior

- `pom.xml`: versión compatible con JDK 21, Spring Boot 3.5.16, servidor web integrado y motor JSP.
- `ClinicaVeterinariaApplication.java`: clase con `main()` para arrancar desde el botón Run.
- `application.properties`: puerto 8080 y context path `/clinica-veterinaria`.
- Se mantiene la lógica y estructura previa: model, dto, repository, service, controller, schema.sql, JSP y validaciones.

## Si quieres compilar por Maven

En IntelliJ abre **Maven > Lifecycle > clean / package**. Obtendrás `target/clinica-veterinaria.war`, que incluye el arranque Spring Boot. También se puede iniciar desde la terminal con `mvn spring-boot:run` desde la carpeta del `pom.xml`, pero el botón verde es más fácil.

## Verificaciones y limitaciones

- Se revisaron estructura, clases y sintaxis de `pom.xml`, y se conservó el comportamiento de CRUD del proyecto anterior.
- **No se pudo ejecutar aquí una prueba real de arranque Spring Boot ni de conexión PostgreSQL** porque el entorno de generación no dispone de Maven ni de las dependencias descargadas.
- Si el proyecto es para una rúbrica que exige **Spring Boot 4.1.2 y JDK 25**, esta variante difiere en versiones a petición del estudiante. Mantiene el comportamiento JDBC/CRUD, pero no equivale literalmente a esa configuración de la guía.
