package edu.uio.clinicaveterinaria.guarderia;

import edu.uio.clinicaveterinaria.guarderia.dto.HospedajeRequest;
import edu.uio.clinicaveterinaria.guarderia.model.Canil;
import edu.uio.clinicaveterinaria.guarderia.model.Hospedaje;
import edu.uio.clinicaveterinaria.guarderia.repository.CanilRepository;
import edu.uio.clinicaveterinaria.guarderia.repository.HospedajeRepository;
import edu.uio.clinicaveterinaria.guarderia.service.HospedajeConflictoException;
import edu.uio.clinicaveterinaria.guarderia.service.HospedajeNoEncontradoException;
import edu.uio.clinicaveterinaria.guarderia.service.HospedajeServiceImpl;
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

class HospedajeServiceImplTest {

    private HospedajeServiceImpl service;

    @BeforeEach
    void setUp() {
        CanilRepository canilRepo = new InMemoryCanilRepository();
        HospedajeRepository hospedajeRepo = new InMemoryHospedajeRepository();
        service = new HospedajeServiceImpl(hospedajeRepo, canilRepo);
    }

    @Test
    void crearActualizarConsultarYEliminarHospedajeValido() {
        Hospedaje creado = service.crearHospedaje(new HospedajeRequest(
                "HSP-0010",
                "Max",
                "Ronald Collaguazo",
                "1710034065",
                LocalDate.of(2026, 12, 20),
                4,
                new BigDecimal("100.00"),
                "ACTIVO",
                1L));

        assertNotNull(creado.getId());
        assertEquals("HSP-0010", creado.getCodigo());
        assertEquals("Suite Individual VIP", creado.getCanilNombre());
        assertEquals(1, creado.getCanilCapacidad());

        Hospedaje porCodigo = service.obtenerPorCodigo("hsp-0010");
        assertEquals(creado.getId(), porCodigo.getId());

        Hospedaje editado = service.actualizarHospedaje(creado.getId(), new HospedajeRequest(
                "HSP-0010",
                "Max",
                "Ronald Collaguazo",
                "1710034065",
                LocalDate.of(2026, 12, 21),
                5,
                new BigDecimal("60.00"),
                "FINALIZADO",
                2L));
        assertEquals("Canil Pequeño A", editado.getCanilNombre());
        assertEquals("FINALIZADO", editado.getEstado());

        service.eliminarHospedaje(creado.getId());
        assertThrows(HospedajeNoEncontradoException.class, () -> service.obtenerPorId(creado.getId()));
    }

    @Test
    void rechazaConConflicto409CuandoCanilAlcanzaCapacidadMaxima() {
        service.crearHospedaje(new HospedajeRequest(
                "HSP-0020",
                "Luna",
                "María Torres",
                "0926687856",
                LocalDate.of(2026, 12, 22),
                3,
                new BigDecimal("75.00"),
                "ACTIVO",
                1L)); // Canil 1 tiene capacidad = 1

        HospedajeConflictoException ex = assertThrows(HospedajeConflictoException.class, () ->
                service.crearHospedaje(new HospedajeRequest(
                        "HSP-0021",
                        "Rocky",
                        "Carlos Pérez",
                        "1724627086",
                        LocalDate.of(2026, 12, 22),
                        2,
                        new BigDecimal("50.00"),
                        "ACTIVO",
                        1L)));

        assertTrue(ex.getMessage().contains("capacidad máxima"));
    }

    @Test
    void rechazaCedulaInvalidaCodigoDuplicadoYCodigoInexistente() {
        assertThrows(IllegalArgumentException.class, () ->
                service.crearHospedaje(new HospedajeRequest(
                        "HSP-0029",
                        "Coco",
                        "Ana Gómez",
                        "1710034069", // dígito verificador incorrecto
                        LocalDate.of(2026, 12, 22),
                        2,
                        new BigDecimal("24.00"),
                        "ACTIVO",
                        2L)));

        service.crearHospedaje(new HospedajeRequest(
                "HSP-0030",
                "Toby",
                "Ana Gómez",
                "1710034065",
                LocalDate.of(2026, 12, 22),
                2,
                new BigDecimal("24.00"),
                "FINALIZADO",
                2L));

        assertThrows(HospedajeConflictoException.class, () ->
                service.crearHospedaje(new HospedajeRequest(
                        "hsp-0030",
                        "Otro Perro",
                        "Luis Ruiz",
                        "0926687856",
                        LocalDate.of(2026, 12, 23),
                        1,
                        new BigDecimal("12.00"),
                        "FINALIZADO",
                        2L)));

        assertThrows(HospedajeNoEncontradoException.class, () -> service.obtenerPorCodigo("HSP-9999"));
    }

    private static final class InMemoryCanilRepository implements CanilRepository {
        private final Map<Long, Canil> data = Map.of(
                1L, new Canil(1L, "Suite Individual VIP", "VIP", 1, new BigDecimal("25.00")),
                2L, new Canil(2L, "Canil Pequeño A", "PEQUEÑO", 4, new BigDecimal("12.00")));

        @Override
        public List<Canil> findAll() {
            return new ArrayList<>(data.values());
        }

        @Override
        public Optional<Canil> findById(Long id) {
            return Optional.ofNullable(data.get(id));
        }
    }

    private static final class InMemoryHospedajeRepository implements HospedajeRepository {
        private final Map<Long, Hospedaje> map = new LinkedHashMap<>();
        private final AtomicLong seq = new AtomicLong(1);

        @Override
        public List<Hospedaje> findAll() {
            return new ArrayList<>(map.values());
        }

        @Override
        public Optional<Hospedaje> findById(Long id) {
            return Optional.ofNullable(map.get(id));
        }

        @Override
        public Optional<Hospedaje> findByCodigoIgnoreCase(String codigo) {
            return map.values().stream()
                    .filter(h -> h.getCodigo().equalsIgnoreCase(codigo))
                    .findFirst();
        }

        @Override
        public boolean existsByCodigoIgnoreCase(String codigo, Long excludeId) {
            return map.values().stream()
                    .anyMatch(h -> h.getCodigo().equalsIgnoreCase(codigo)
                            && (excludeId == null || !h.getId().equals(excludeId)));
        }

        @Override
        public int countActivosByCanilId(Long canilId, Long excludeId) {
            return (int) map.values().stream()
                    .filter(h -> canilId.equals(h.getCanilId())
                            && "ACTIVO".equalsIgnoreCase(h.getEstado())
                            && (excludeId == null || !h.getId().equals(excludeId)))
                    .count();
        }

        @Override
        public Hospedaje save(Hospedaje h) {
            long id = seq.getAndIncrement();
            Hospedaje nuevo = new Hospedaje(id, h.getCodigo(), h.getMascota(), h.getDueno(),
                    h.getCedula(), h.getFechaIngreso(), h.getDias(), h.getValor(), h.getEstado(),
                    h.getCanilId(), h.getCanilNombre(), h.getCanilTamanio(),
                    h.getCanilCapacidad(), h.getCanilTarifaDia());
            map.put(id, nuevo);
            return nuevo;
        }

        @Override
        public boolean update(Hospedaje h) {
            if (!map.containsKey(h.getId())) return false;
            map.put(h.getId(), h);
            return true;
        }

        @Override
        public boolean deleteById(Long id) {
            return map.remove(id) != null;
        }
    }
}
