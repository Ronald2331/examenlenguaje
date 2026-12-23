package edu.uio.clinicaveterinaria.biblioteca;

import edu.uio.clinicaveterinaria.biblioteca.dto.PrestamoRequest;
import edu.uio.clinicaveterinaria.biblioteca.model.Libro;
import edu.uio.clinicaveterinaria.biblioteca.model.Prestamo;
import edu.uio.clinicaveterinaria.biblioteca.repository.LibroRepository;
import edu.uio.clinicaveterinaria.biblioteca.repository.PrestamoRepository;
import edu.uio.clinicaveterinaria.biblioteca.service.PrestamoConflictoException;
import edu.uio.clinicaveterinaria.biblioteca.service.PrestamoNoEncontradoException;
import edu.uio.clinicaveterinaria.biblioteca.service.PrestamoServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class PrestamoServiceImplTest {

    private PrestamoServiceImpl service;

    @BeforeEach
    void setUp() {
        LibroRepository libroRepo = new InMemoryLibroRepository();
        PrestamoRepository prestamoRepo = new InMemoryPrestamoRepository();
        service = new PrestamoServiceImpl(prestamoRepo, libroRepo);
    }

    @Test
    void crearActualizarConsultarYEliminarPrestamoValido() {
        Prestamo creado = service.crearPrestamo(new PrestamoRequest(
                "PRE-0010",
                "Ronald Collaguazo",
                "1710034065",
                LocalDate.of(2026, 12, 20),
                7,
                new BigDecimal("0.00"),
                "ACTIVO",
                1L));

        assertNotNull(creado.getId());
        assertEquals("PRE-0010", creado.getCodigo());
        assertEquals("Cien años de soledad", creado.getLibroTitulo());
        assertEquals(1, creado.getLibroEjemplares());

        Prestamo porCodigo = service.obtenerPorCodigo("pre-0010");
        assertEquals(creado.getId(), porCodigo.getId());

        Prestamo editado = service.actualizarPrestamo(creado.getId(), new PrestamoRequest(
                "PRE-0010",
                "Ronald Collaguazo",
                "1710034065",
                LocalDate.of(2026, 12, 21),
                10,
                new BigDecimal("2.50"),
                "DEVUELTO",
                2L));
        assertEquals("Don Quijote de la Mancha", editado.getLibroTitulo());
        assertEquals("DEVUELTO", editado.getEstado());

        service.eliminarPrestamo(creado.getId());
        assertThrows(PrestamoNoEncontradoException.class, () -> service.obtenerPorId(creado.getId()));
    }

    @Test
    void rechazaConConflicto409CuandoLibroNoTieneEjemplaresDisponibles() {
        service.crearPrestamo(new PrestamoRequest(
                "PRE-0020",
                "María Torres",
                "0926687856",
                LocalDate.of(2026, 12, 22),
                5,
                new BigDecimal("0.00"),
                "ACTIVO",
                1L)); // Libro 1 tiene ejemplares = 1

        PrestamoConflictoException ex = assertThrows(PrestamoConflictoException.class, () ->
                service.crearPrestamo(new PrestamoRequest(
                        "PRE-0021",
                        "Carlos Pérez",
                        "1724627086",
                        LocalDate.of(2026, 12, 22),
                        5,
                        new BigDecimal("0.00"),
                        "ACTIVO",
                        1L)));

        assertTrue(ex.getMessage().contains("no tiene ejemplares disponibles"));
    }

    @Test
    void rechazaCodigoDuplicadoYCodigoInexistente() {
        service.crearPrestamo(new PrestamoRequest(
                "PRE-0030",
                "Carlos Pérez",
                "1724627086",
                LocalDate.of(2026, 12, 22),
                4,
                new BigDecimal("1.50"),
                "ACTIVO",
                2L));

        assertThrows(PrestamoConflictoException.class, () ->
                service.crearPrestamo(new PrestamoRequest(
                        "PRE-0030",
                        "Otro Lector",
                        "1710034065",
                        LocalDate.of(2026, 12, 23),
                        4,
                        new BigDecimal("1.50"),
                        "ACTIVO",
                        2L)));

        assertThrows(PrestamoNoEncontradoException.class, () -> service.obtenerPorCodigo("PRE-9999"));
    }

    private static class InMemoryLibroRepository implements LibroRepository {
        private final Map<Long, Libro> libros = Map.of(
                1L, new Libro(1L, "Cien años de soledad", "Gabriel García Márquez", 1),
                2L, new Libro(2L, "Don Quijote de la Mancha", "Miguel de Cervantes", 5));

        @Override
        public List<Libro> findAll() {
            return new ArrayList<>(libros.values());
        }

        @Override
        public Optional<Libro> findById(Long id) {
            return Optional.ofNullable(libros.get(id));
        }
    }

    private static class InMemoryPrestamoRepository implements PrestamoRepository {
        private final Map<Long, Prestamo> datos = new LinkedHashMap<>();
        private final AtomicLong seq = new AtomicLong(1);

        @Override
        public List<Prestamo> findAll() {
            return new ArrayList<>(datos.values());
        }

        @Override
        public Optional<Prestamo> findById(Long id) {
            return Optional.ofNullable(datos.get(id));
        }

        @Override
        public Optional<Prestamo> findByCodigoIgnoreCase(String codigo) {
            return datos.values().stream()
                    .filter(p -> p.getCodigo().equalsIgnoreCase(codigo))
                    .findFirst();
        }

        @Override
        public boolean existsByCodigoIgnoreCase(String codigo, Long excludeId) {
            return datos.values().stream()
                    .anyMatch(p -> p.getCodigo().equalsIgnoreCase(codigo)
                            && (excludeId == null || !p.getId().equals(excludeId)));
        }

        @Override
        public int countActivosByLibroId(Long libroId, Long excludeId) {
            return (int) datos.values().stream()
                    .filter(p -> libroId.equals(p.getLibroId())
                            && "ACTIVO".equalsIgnoreCase(p.getEstado())
                            && (excludeId == null || !p.getId().equals(excludeId)))
                    .count();
        }

        @Override
        public Prestamo save(Prestamo prestamo) {
            long id = seq.getAndIncrement();
            Prestamo guardado = new Prestamo(
                    id,
                    prestamo.getCodigo(),
                    prestamo.getLector(),
                    prestamo.getCedula(),
                    prestamo.getFechaPrestamo(),
                    prestamo.getDias(),
                    prestamo.getValor(),
                    prestamo.getEstado(),
                    prestamo.getLibroId(),
                    prestamo.getLibroTitulo(),
                    prestamo.getLibroAutor(),
                    prestamo.getLibroEjemplares());
            datos.put(id, guardado);
            return guardado;
        }

        @Override
        public boolean update(Prestamo prestamo) {
            if (!datos.containsKey(prestamo.getId())) {
                return false;
            }
            datos.put(prestamo.getId(), prestamo);
            return true;
        }

        @Override
        public boolean deleteById(Long id) {
            return datos.remove(id) != null;
        }
    }
}
