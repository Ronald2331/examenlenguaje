> Nota: en la versión Spring Boot Java 21, inicia desde ClinicaVeterinariaApplication (Run) y no mediante instalación manual de Tomcat. El servidor está integrado.

# Guía de estudio y evidencias — Taller CRUD

**Estudiante:** Collaguazo Ronald  
**Tema de nuestra práctica:** Clínica Veterinaria, no módulo Cliente.  
**Documento original:** Taller CRUD completo del módulo CLIENTE con Servlet y PostgreSQL, 23 páginas.

## Capturas que faltará generar en el equipo del estudiante

- [ ] IntelliJ: árbol del código con `JdbcConsultaRepository` y sin `InMemoryConsultaRepository`.
- [ ] Consola de Tomcat iniciando sin errores de conexión.
- [ ] pgAdmin: `SELECT * FROM consulta_veterinaria ORDER BY id;` después de dos POST.
- [ ] Insomnia: GET lista vacía (200) y `X-Total-Consultas: 0`.
- [ ] Insomnia: dos POST (201), GET lista (200), GET por id (200), PUT (200), DELETE (204).
- [ ] pgAdmin después de actualizar, con el contenido cambiado.
- [ ] Reinicio de Tomcat y GET demostrando que los datos no se perdieron.
- [ ] Cuatro errores como mínimo: 400, 404, 409 y 415.
- [ ] Respuestas propias a las once preguntas del PDF y una conclusión personal.

**Importante:** No pegar capturas de otras personas ni inventar resultados. Las capturas solo son válidas tras verificar el comportamiento en el propio PC.

## Los 11 conceptos que debes poder explicar (guía de estudio)

1. **CRUD:** Create=POST/INSERT; Read=GET/SELECT; Update=PUT/UPDATE; Delete=DELETE/DELETE.
2. **Por qué cambiamos de repositorio:** `ConsultaService` depende de la interfaz `ConsultaRepository`; la implementación cambia de memoria a JDBC sin reescribir la lógica de negocio (inversión de dependencias).
3. **PreparedStatement:** utiliza parámetros `?` con `setString` o `setLong`; los datos no se concatenan al SQL y se reduce el riesgo de inyección SQL.
4. **RETURNING id:** permite que PostgreSQL devuelva el identificador asignado por `BIGSERIAL`. Si no se usa, hay que obtener la clave generada por otro mecanismo.
5. **try-with-resources:** cierra automáticamente `Connection`, `PreparedStatement` y `ResultSet`, incluso cuando hay excepciones.
6. **executeUpdate:** devuelve el número de filas cambiadas; cero en UPDATE o DELETE significa que el ID solicitado no existía y debe enviarse 404.
7. **Mapeo de ruta:** `/api/consultas/*` permite recibir `/api/consultas/5`. `getPathInfo()` devuelve `/5`, el Servlet extrae el 5 como ID.
8. **Errores:** 400 cuando un campo es inválido; 404 para ID inexistente; 405 para POST con ID; 409 para una consulta duplicada.
9. **204 No Content:** la eliminación fue exitosa y no hay entidad que devolver; por ello la respuesta no tiene cuerpo.
10. **500 genérico:** un error técnico puede revelar información de infraestructura; se registra en la consola y al cliente se le envía un mensaje neutro.
11. **Persistencia:** antes los registros estaban en RAM y se perdían al reiniciar; ahora `JdbcConsultaRepository` escribe en PostgreSQL y permanecen después de reiniciar Tomcat.

## Pautas para tu conclusión personal

Explica qué aprendiste sobre separar responsabilidades entre Servlet, Service y Repository, cómo se implementaron operaciones SQL con JDBC, por qué la validación se hace antes de guardar y cómo verificaste la persistencia después de reiniciar.

## ¿Qué cambió respecto del PDF original?

En el documento se pide un módulo **Cliente** del proyecto Spring Boot. En nuestro proyecto de **Clínica Veterinaria** hay un modelo distinto y se utiliza Java 21 + Tomcat 10.1. Los cuatro verbos HTTP, los códigos de respuesta, JDBC, la tabla de PostgreSQL, la arquitectura por capas, `PreparedStatement`, excepciones y las pruebas de persistencia sí están adaptados. El PDF se enfoca en `Cliente` y Spring Boot 4.1.2; esta adaptación conserva Clínica Veterinaria y un Servlet clásico. Java 25 sí coincide con el requisito de versión del documento, pero no implica usar Spring Boot.
