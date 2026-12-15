# Declaración de Uso de Inteligencia Artificial (IA)

**Proyecto:** Sistema de Gestión de Clínica Veterinaria  
**Estudiante:** Ronald Collaguazo  
**Asignatura / Instituto:** Lenguaje de Programación / ISTQ  

---

## 1. Herramienta y modelo utilizados
- **Entorno / Asistente:** Antigravity (Google DeepMind) integrado en el IDE del proyecto.
- **Modelo:** Modelo agéntico de Google Gemini para asistencia en generación, refactorización y verificación de código Java 21, SQL, Angular y Node.js.
- **Uso principal:** Apoyo para estructurar capas Spring Boot, configurar Spring Web Services (SOAP/WSDL), convertir formularios Angular a Reactive Forms, redactar scripts SQL iniciales y generar datos de prueba CSV.

---

## 2. Prompts principales empleados
1. *Diseño de base de datos y script SQL:*  
   > "Reestructura el script `bd.sql` y `schema.sql` en PostgreSQL para tener tablas relacionadas (`especies` y `consulta_veterinaria` + `usuarios`) con PK, FK (`especie_id`), NOT NULL, UNIQUE, CHECK y al menos 5 registros semilla por tabla, ejecutables desde cero sin errores."
2. *Capas REST, DTO, Bean Validation y manejo global de errores:*  
   > "Separa `ConsultaService` en interfaz e implementación, agrega `EspecieService`, DTOs `ConsultaRequest`/`ConsultaResponse`/`EspecieResponse`/`ApiError` con Bean Validation y `@RestControllerAdvice` devolviendo códigos HTTP exactos (200, 201, 204, 400, 401, 403, 404, 409) sin dañar el login ni la importación CSV existente."
3. *Formularios Reactivos en Angular:*  
   > "Convierte los formularios de login, registro (con validador de cédula ecuatoriana Módulo 10) y consultas a `ReactiveFormsModule` en Angular, deshabilitando el botón Guardar mientras haya errores y mostrando `ApiError.erroresCampos` del backend en cada campo."
4. *Servicio SOAP y sistema externo:*  
   > "Publica un endpoint SOAP con WSDL en `/clinica-veterinaria/ws/consultas.wsdl` usando el mismo `ConsultaService` y Bean Validation, más una aplicación externa independiente (`sistema-externo-soap` en puerto 4300) que consuma `consultarConsultas` y `registrarConsulta` con PostgreSQL real y devuelva SOAP Fault ante entradas inválidas."

---

## 3. Qué generó la IA
- La estructura inicial de la tabla catálogo `especies`, el modelo ER en `MODELO_ER.md` y el script `bd.sql` con restricciones (`PK`, `FK`, `UNIQUE`, `CHECK`) y semillas.
- Los DTOs `ConsultaRequest` (con anotaciones `@NotBlank`, `@Size`, `@Pattern`), `ConsultaResponse`, `EspecieResponse`, `ApiError` y el manejador global `GlobalExceptionHandler`.
- La interfaz `ConsultaService` / `EspecieService`, sus implementaciones (`ConsultaServiceImpl`, `EspecieServiceImpl`) y los controladores REST delgados (`ConsultaRestController`, `EspecieController`).
- El esquema XML `consultas.xsd`, la configuración `WebServiceConfig`, el endpoint SOAP `ConsultaSoapEndpoint` y el cliente externo `sistema-externo-soap` (`server.js` + `public/index.html`).
- La refactorización base a `ReactiveFormsModule` en `app.ts` y `app.html`, además de los scripts iniciales de carga masiva CSV y benchmark.

---

## 4. Qué cambió y adaptó el estudiante
- **Eliminación de conflicto en `/api/consultas/*`:** Se retiró el antiguo servlet JSON `ConsultaApiServlet` para dejar una única vía coherente mediante `@RestController` (`ConsultaRestController`), manteniendo intacto `ConsultaServlet` únicamente para las vistas JSP y el benchmark comparativo Servlet vs REST.
- **Compatibilidad entre JSP y Angular:** Se mantuvo en `ConsultaServiceImpl` la resolución tanto por `especieId` (enviado desde el `<select>` conectado a PostgreSQL en Angular) como por nombre `especie` (enviado por JSP y SOAP), asegurando que la llave foránea `especie_id` nunca quede inconsistente.
- **Autenticación y roles reales:** Se conservó el sistema de sesión HTTP (`HttpSession`) en `AuthApiServlet` junto con el control de roles `ADMIN` (CRUD completo + Benchmark) y `VETERINARIO` (sin permiso de eliminar → HTTP `403`).
- **Ajustes visuales y textos:** Se conservaron los estilos, colores, alertas de estado y mensajes en español propios de la clínica veterinaria.

---

## 5. Errores de la IA detectados y corregidos
1. **Error en `schema.sql` al dividir sentencias por `;`:**  
   - *Problema:* El inicializador `AppBeansConfig` ejecuta `schema.sql` separando instrucciones por punto y coma (`;`). Un bloque `DO $$ ... END $$;` generado inicialmente habría fallado al partirse en múltiples fragmentos inválidos.  
   - *Corrección:* Se reemplazó por sentencias SQL estándar idempotentes (`CREATE TABLE IF NOT EXISTS`, `ALTER TABLE ... ADD COLUMN IF NOT EXISTS`, `INSERT ... ON CONFLICT DO NOTHING`, `UPDATE ... FROM`).
2. **Escape de variables en PowerShell al generar hash PBKDF2 para CSV:**  
   - *Problema:* En un script de generación masiva ejecutado en PowerShell, las comillas dobles interpolaban `$` dentro de cadenas Java/hash.  
   - *Corrección:* Se corrigió el manejo de cadenas y escapado para almacenar hashes PBKDF2 válidos y reproducibles para los usuarios semilla (`admin123`, `vet123`).
3. **Colisión de mapeo de rutas `/api/consultas/*`:**  
   - *Problema:* Convivían un `@WebServlet("/api/consultas/*")` y el nuevo `@RestController("/api/consultas")`, lo que causaba ambigüedad de despacho HTTP.  
   - *Corrección:* Se eliminó `ConsultaApiServlet.java` para consolidar todo el CRUD REST bajo `ConsultaRestController` con `@Valid` y `GlobalExceptionHandler`.
4. **Enlace numérico en `<select>` reactivo de Angular:**  
   - *Problema:* Usar `[value]="esp.id"` convierte el ID numérico de la especie en `string` en el DOM.  
   - *Corrección:* Se utilizó `[ngValue]="esp.id"` en `app.html` y conversión defensiva `Number(raw.especieId)` en `app.ts`.

---

## 6. Qué escribió y verificó el estudiante sin IA
- La definición del dominio del negocio (**Clínica Veterinaria**: entidades `especies`, `consulta_veterinaria`, `usuarios`, reglas de validación de **cédula ecuatoriana Módulo 10** de 24 provincias y código 30, y permisos `ADMIN` vs `VETERINARIO`).
- Las decisiones de arquitectura y diseño de pantallas (flujo de registro con cédula, tabla de consultas, carga masiva CSV de 5.000 / 10.000 / 100.000 registros y módulo Benchmark).
- La configuración local de **PostgreSQL** (`clinica_veterinaria`), credenciales de entorno (`DB_PASSWORD`), creación manual de esquemas de prueba y ejecución de pruebas en vivo (REST, validación reactiva, SOAP WSDL y cliente externo en puerto `4300`).
- La revisión línea por línea de todo el código para comprender el flujo completo de una petición interna y externa de cara a la defensa práctica.
