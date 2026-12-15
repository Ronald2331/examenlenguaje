package edu.uio.clinicaveterinaria;

import edu.uio.clinicaveterinaria.dto.ConsultaRequest;
import edu.uio.clinicaveterinaria.model.ConsultaVeterinaria;
import edu.uio.clinicaveterinaria.repository.ConsultaRepository;
import edu.uio.clinicaveterinaria.service.ConsultaDuplicadaException;
import edu.uio.clinicaveterinaria.service.ConsultaNoEncontradaException;
import edu.uio.clinicaveterinaria.service.ConsultaService;
import edu.uio.clinicaveterinaria.service.ConsultaServiceImpl;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Verificación offline de reglas CRUD (no sustituye las pruebas con PostgreSQL y Tomcat). */
public class PruebaConsola {
    private static int aprobadas;

    public static void main(String[] args) {
        ConsultaService service = new ConsultaServiceImpl(new RepositorioFalso());
        ok(service.listarConsultas(null).isEmpty(), "GET inicial: lista vacía");

        ConsultaVeterinaria luna = service.registrarConsulta("Luna", "María Torres", "gato", "Vacunación anual");
        ok(luna.getId().equals(1L), "POST: id asignado por repositorio");
        ok(luna.getEspecie().equals("Gato"), "Especie normalizada");
        ConsultaVeterinaria max = service.registrarConsulta("Max", "Carlos Pérez", "Perro", "Control general");
        ok(service.listarConsultas(null).size() == 2, "GET: lista dos consultas");
        ok(service.listarConsultas("gato").size() == 1, "GET con filtro de especie");
        ok(service.listarConsultas("Conejo").isEmpty(), "GET filtro sin resultados");
        ok(service.obtenerConsulta(1L).getMascota().equals("Luna"), "GET por id");

        ConsultaVeterinaria cambio = service.actualizarConsulta(1L,
                new ConsultaRequest("Luna", "María Torres", "Gato", "Control veterinario"));
        ok(cambio.getMotivo().equals("Control veterinario"), "PUT modifica datos");
        ok(service.obtenerConsulta(1L).getMotivo().equals("Control veterinario"), "PUT persiste en repositorio");
        ok(service.actualizarConsulta(1L, new ConsultaRequest("Luna", "María Torres", "Gato", "Control veterinario"))
                .getId().equals(1L), "PUT permite conservar los datos propios");

        error(ConsultaDuplicadaException.class, () -> service.registrarConsulta(
                "luna", "maría torres", "GATO", "control veterinario"), "POST duplicado: 409");
        error(ConsultaDuplicadaException.class, () -> service.actualizarConsulta(2L,
                new ConsultaRequest("luna", "María Torres", "gato", "Control veterinario")), "PUT duplicado de otro id: 409");
        error(IllegalArgumentException.class, () -> service.registrarConsulta(
                "", "Ana Ruiz", "Perro", "Chequeo general"), "POST mascota requerida: 400");
        error(IllegalArgumentException.class, () -> service.registrarConsulta(
                "Rocky", "", "Perro", "Chequeo general"), "POST dueño requerido: 400");
        error(IllegalArgumentException.class, () -> service.registrarConsulta(
                "Rocky", "Ana Ruiz", "Iguana", "Chequeo general"), "POST especie inválida: 400");
        error(IllegalArgumentException.class, () -> service.registrarConsulta(
                "Rocky", "Ana Ruiz", "Perro", "mal"), "POST motivo corto: 400");
        error(IllegalArgumentException.class, () -> service.registrarConsulta(
                "Rocky", "Ana1", "Perro", "Chequeo general"), "POST nombre dueño inválido: 400");
        error(IllegalArgumentException.class, () -> service.registrarConsulta(
                "Rocky", "Ana Ruiz", "Perro", ""), "POST motivo requerido: 400");
        error(IllegalArgumentException.class, () -> service.registrarConsulta(
                "Rocky", "Ana Ruiz", "Perro", " "), "POST no admite blanco: 400");
        error(ConsultaNoEncontradaException.class, () -> service.obtenerConsulta(999L), "GET inexistente: 404");
        error(ConsultaNoEncontradaException.class, () -> service.actualizarConsulta(999L,
                new ConsultaRequest("Rocky", "Ana Ruiz", "Perro", "Chequeo general")), "PUT inexistente: 404");
        error(ConsultaNoEncontradaException.class, () -> service.eliminarConsulta(999L), "DELETE inexistente: 404");
        error(IllegalArgumentException.class, () -> service.obtenerConsulta(-1L), "GET id negativo: 400");
        error(IllegalArgumentException.class, () -> service.eliminarConsulta(0L), "DELETE id cero: 400");

        service.eliminarConsulta(max.getId());
        ok(service.listarConsultas(null).size() == 1, "DELETE quita registro");
        error(ConsultaNoEncontradaException.class, () -> service.obtenerConsulta(max.getId()),
                "GET tras eliminar: 404");
        ok(service.obtenerConsulta(luna.getId()).getMotivo().equals("Control veterinario"),
                "Otra consulta sigue disponible");

        System.out.println("TOTAL: " + aprobadas + " comprobaciones aprobadas (sin base de datos).");
    }

    private static void ok(boolean condicion, String descripcion) {
        if (!condicion) throw new AssertionError("FALLÓ: " + descripcion);
        aprobadas++;
        System.out.println("OK " + descripcion);
    }
    private static void error(Class<? extends RuntimeException> tipo, Runnable accion, String descripcion) {
        try { accion.run(); }
        catch (RuntimeException e) {
            if (tipo.isInstance(e)) { ok(true, descripcion); return; }
            throw new AssertionError("Tipo inesperado en " + descripcion + ": " + e, e);
        }
        throw new AssertionError("Se esperaba " + tipo.getSimpleName() + " en " + descripcion);
    }

    private static final class RepositorioFalso implements ConsultaRepository {
        private final Map<Long, ConsultaVeterinaria> mapa = new LinkedHashMap<>();
        private long siguiente = 1;
        public List<ConsultaVeterinaria> findAll() { return new ArrayList<>(mapa.values()); }
        public Optional<ConsultaVeterinaria> findById(Long id) { return Optional.ofNullable(mapa.get(id)); }
        public boolean existsDuplicate(String mascota, String dueno, String especie, String motivo) {
            return existe(mascota, dueno, especie, motivo, null);
        }
        public boolean existsDuplicateExceptId(String mascota, String dueno, String especie, String motivo, Long id) {
            return existe(mascota, dueno, especie, motivo, id);
        }
        private boolean existe(String mascota, String dueno, String especie, String motivo, Long id) {
            return mapa.values().stream().anyMatch(c -> (id == null || !c.getId().equals(id))
                    && igual(c.getMascota(), mascota) && igual(c.getDueno(), dueno)
                    && igual(c.getEspecie(), especie) && igual(c.getMotivo(), motivo));
        }
        private boolean igual(String a, String b) { return a.toLowerCase(Locale.ROOT).equals(b.toLowerCase(Locale.ROOT)); }
        public ConsultaVeterinaria save(ConsultaVeterinaria consulta) {
            ConsultaVeterinaria nuevo = new ConsultaVeterinaria(siguiente++, consulta.getMascota(), consulta.getDueno(),
                    consulta.getEspecie(), consulta.getMotivo());
            mapa.put(nuevo.getId(), nuevo);
            return nuevo;
        }
        public boolean update(ConsultaVeterinaria consulta) { return mapa.replace(consulta.getId(), consulta) != null; }
        public boolean deleteById(Long id) { return mapa.remove(id) != null; }
    }
}
