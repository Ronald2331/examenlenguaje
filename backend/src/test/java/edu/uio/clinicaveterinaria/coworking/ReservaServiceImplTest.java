package edu.uio.clinicaveterinaria.coworking;

import edu.uio.clinicaveterinaria.coworking.dto.ReservaRequest;
import edu.uio.clinicaveterinaria.coworking.model.Reserva;
import edu.uio.clinicaveterinaria.coworking.model.Sala;
import edu.uio.clinicaveterinaria.coworking.repository.ReservaRepository;
import edu.uio.clinicaveterinaria.coworking.repository.SalaRepository;
import edu.uio.clinicaveterinaria.coworking.service.ReservaConflictoException;
import edu.uio.clinicaveterinaria.coworking.service.ReservaNoEncontradaException;
import edu.uio.clinicaveterinaria.coworking.service.ReservaServiceImpl;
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

class ReservaServiceImplTest {

    private ReservaServiceImpl service;

    @BeforeEach
    void setUp() {
        SalaRepository salaRepo = new InMemorySalaRepository();
        ReservaRepository reservaRepo = new InMemoryReservaRepository();
        service = new ReservaServiceImpl(reservaRepo, salaRepo);
    }

    @Test
    void crearActualizarConsultarYEliminarReservaValida() {
        Reserva creada = service.crearReserva(new ReservaRequest(
                "RES-0010",
                "Ronald Collaguazo",
                LocalDate.of(2026, 12, 20),
                4,
                new BigDecimal("50.00"),
                "CONFIRMADA",
                1L));

        assertNotNull(creada.getId());
        assertEquals("RES-0010", creada.getCodigo());
        assertEquals("Sala Pichincha", creada.getSalaNombre());
        assertEquals(4, creada.getSalaCapacidad());

        Reserva porCodigo = service.obtenerPorCodigo("res-0010");
        assertEquals(creada.getId(), porCodigo.getId());

        Reserva editada = service.actualizarReserva(creada.getId(), new ReservaRequest(
                "RES-0010",
                "Ronald Collaguazo",
                LocalDate.of(2026, 12, 21),
                6,
                new BigDecimal("75.00"),
                "CANCELADA",
                2L));
        assertEquals("Sala Cotopaxi", editada.getSalaNombre());
        assertEquals("CANCELADA", editada.getEstado());

        service.eliminarReserva(creada.getId());
        assertThrows(ReservaNoEncontradaException.class, () -> service.obtenerPorId(creada.getId()));
    }

    @Test
    void rechazaConConflicto409CuandoPersonasSuperaCapacidadDeSala() {
        ReservaConflictoException ex = assertThrows(ReservaConflictoException.class, () ->
                service.crearReserva(new ReservaRequest(
                        "RES-0020",
                        "María Torres",
                        LocalDate.of(2026, 12, 22),
                        10, // Sala Pichincha tiene capacidad 4
                        new BigDecimal("40.00"),
                        "CONFIRMADA",
                        1L)));

        assertTrue(ex.getMessage().contains("supera la capacidad máxima"));
    }

    @Test
    void rechazaCodigoDuplicadoYCodigoInexistente() {
        service.crearReserva(new ReservaRequest(
                "RES-0030",
                "Carlos Pérez",
                LocalDate.of(2026, 12, 22),
                2,
                new BigDecimal("25.00"),
                "CONFIRMADA",
                1L));

        assertThrows(ReservaConflictoException.class, () ->
                service.crearReserva(new ReservaRequest(
                        "RES-0030",
                        "Otro Usuario",
                        LocalDate.of(2026, 12, 23),
                        2,
                        new BigDecimal("25.00"),
                        "CONFIRMADA",
                        1L)));

        assertThrows(ReservaNoEncontradaException.class, () -> service.obtenerPorCodigo("RES-9999"));
    }

    private static class InMemorySalaRepository implements SalaRepository {
        private final Map<Long, Sala> salas = Map.of(
                1L, new Sala(1L, "Sala Pichincha", 4),
                2L, new Sala(2L, "Sala Cotopaxi", 8));

        @Override
        public List<Sala> findAll() {
            return new ArrayList<>(salas.values());
        }

        @Override
        public Optional<Sala> findById(Long id) {
            return Optional.ofNullable(salas.get(id));
        }
    }

    private static class InMemoryReservaRepository implements ReservaRepository {
        private final Map<Long, Reserva> datos = new LinkedHashMap<>();
        private final AtomicLong seq = new AtomicLong(1);

        @Override
        public List<Reserva> findAll() {
            return new ArrayList<>(datos.values());
        }

        @Override
        public Optional<Reserva> findById(Long id) {
            return Optional.ofNullable(datos.get(id));
        }

        @Override
        public Optional<Reserva> findByCodigoIgnoreCase(String codigo) {
            return datos.values().stream()
                    .filter(r -> r.getCodigo().equalsIgnoreCase(codigo))
                    .findFirst();
        }

        @Override
        public boolean existsByCodigoIgnoreCase(String codigo, Long excludeId) {
            return datos.values().stream()
                    .anyMatch(r -> r.getCodigo().equalsIgnoreCase(codigo)
                            && (excludeId == null || !r.getId().equals(excludeId)));
        }

        @Override
        public Reserva save(Reserva reserva) {
            long id = seq.getAndIncrement();
            Reserva guardada = new Reserva(
                    id,
                    reserva.getCodigo(),
                    reserva.getResponsable(),
                    reserva.getFecha(),
                    reserva.getPersonas(),
                    reserva.getValor(),
                    reserva.getEstado(),
                    reserva.getSalaId(),
                    reserva.getSalaNombre(),
                    reserva.getSalaCapacidad());
            datos.put(id, guardada);
            return guardada;
        }

        @Override
        public boolean update(Reserva reserva) {
            if (!datos.containsKey(reserva.getId())) {
                return false;
            }
            datos.put(reserva.getId(), reserva);
            return true;
        }

        @Override
        public boolean deleteById(Long id) {
            return datos.remove(id) != null;
        }
    }
}
