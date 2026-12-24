package edu.uio.clinicaveterinaria.guarderia;

import edu.uio.clinicaveterinaria.controller.AuthApiServlet;
import edu.uio.clinicaveterinaria.controller.GlobalExceptionHandler;
import edu.uio.clinicaveterinaria.guarderia.config.GuarderiaConfig;
import edu.uio.clinicaveterinaria.guarderia.controller.HospedajeRestController;
import edu.uio.clinicaveterinaria.guarderia.model.Canil;
import edu.uio.clinicaveterinaria.guarderia.model.Hospedaje;
import edu.uio.clinicaveterinaria.guarderia.repository.CanilRepository;
import edu.uio.clinicaveterinaria.guarderia.repository.HospedajeRepository;
import edu.uio.clinicaveterinaria.guarderia.service.HospedajeService;
import edu.uio.clinicaveterinaria.guarderia.service.HospedajeServiceImpl;
import edu.uio.clinicaveterinaria.guarderia.ws.HospedajeSoapEndpoint;
import edu.uio.clinicaveterinaria.model.Usuario;
import edu.uio.clinicaveterinaria.service.JwtService;
import edu.uio.clinicaveterinaria.ws.SoapValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasKey;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class HospedajeRestAndSoapTest {

    private MockMvc mockMvc;
    private HospedajeSoapEndpoint soapEndpoint;

    @BeforeEach
    void setUp() {
        CanilRepository canilRepo = new CanilRepository() {
            private final Map<Long, Canil> caniles = Map.of(
                    1L, new Canil(1L, "Suite Individual VIP", "VIP", 1, new BigDecimal("25.00")),
                    2L, new Canil(2L, "Canil Pequeño A", "PEQUEÑO", 4, new BigDecimal("12.00")));

            @Override
            public List<Canil> findAll() {
                return new ArrayList<>(caniles.values());
            }

            @Override
            public Optional<Canil> findById(Long id) {
                return Optional.ofNullable(caniles.get(id));
            }
        };

        HospedajeRepository hospedajeRepo = new HospedajeRepository() {
            private final Map<Long, Hospedaje> map = new LinkedHashMap<>();
            private final AtomicLong seq = new AtomicLong(1);

            {
                map.put(1L, new Hospedaje(1L, "HSP-0001", "Max", "Ronald Collaguazo", "1710034065",
                        LocalDate.of(2026, 12, 20), 4, new BigDecimal("100.00"),
                        "ACTIVO", 1L, "Suite Individual VIP", "VIP", 1, new BigDecimal("25.00")));
                seq.set(2);
            }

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
        };

        HospedajeService hospedajeService = new HospedajeServiceImpl(hospedajeRepo, canilRepo);
        mockMvc = MockMvcBuilders.standaloneSetup(new HospedajeRestController(hospedajeService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        soapEndpoint = new HospedajeSoapEndpoint(hospedajeService);
    }

    @Test
    void exigeAutenticacion401YControlaRoles403Y204() throws Exception {
        // 401 sin sesión
        mockMvc.perform(get("/api/v1/hospedajes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        MockHttpSession sesionVet = crearSesion("veterinario", "VETERINARIO");
        MockHttpSession sesionAdmin = crearSesion("admin", "ADMIN");

        // 400 Bean Validation
        mockMvc.perform(post("/api/v1/hospedajes")
                        .session(sesionVet)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"MAL","mascota":"A","dueno":"B","cedula":"123","fechaIngreso":"2026-12-20","dias":0,"valor":-5,"estado":"OTRO","canilId":1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erroresCampos", hasKey("codigo")));

        // 409 Regla de negocio (Canil 1 tiene capacidad 1 y ya está ACTIVO)
        mockMvc.perform(post("/api/v1/hospedajes")
                        .session(sesionVet)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"HSP-0008","mascota":"Bruno","dueno":"Ana Perez","cedula":"1710034065","fechaIngreso":"2026-12-20","dias":5,"valor":125.00,"estado":"ACTIVO","canilId":1}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 201 Created + Location en Canil 2 (capacidad 4)
        mockMvc.perform(post("/api/v1/hospedajes")
                        .session(sesionVet)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"HSP-0009","mascota":"Bruno","dueno":"Ana Perez","cedula":"1710034065","fechaIngreso":"2026-12-20","dias":5,"valor":60.00,"estado":"ACTIVO","canilId":2}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/hospedajes/2")))
                .andExpect(jsonPath("$.canilNombre").value("Canil Pequeño A"));

        // 403 DELETE con rol operador
        mockMvc.perform(delete("/api/v1/hospedajes/2").session(sesionVet))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 204 DELETE con rol ADMIN
        mockMvc.perform(delete("/api/v1/hospedajes/2").session(sesionAdmin))
                .andExpect(status().isNoContent());

        // 404 al consultar recurso eliminado
        mockMvc.perform(get("/api/v1/hospedajes/2").session(sesionAdmin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void soapDevuelveDatosRealesOSoapFaultSiNoExiste() throws Exception {
        Element reqOk = crearSolicitudSoap("HSP-0001");
        Element respOk = soapEndpoint.consultarHospedajePorCodigo(reqOk);
        assertEquals("consultarHospedajePorCodigoResponse", respOk.getLocalName());
        assertEquals("HSP-0001", respOk.getElementsByTagNameNS("*", "codigo").item(0).getTextContent());
        assertEquals("Max", respOk.getElementsByTagNameNS("*", "mascota").item(0).getTextContent());
        assertEquals("Suite Individual VIP", respOk.getElementsByTagNameNS("*", "canilNombre").item(0).getTextContent());

        Element reqNoExiste = crearSolicitudSoap("HSP-9999");
        assertThrows(SoapValidationException.class, () -> soapEndpoint.consultarHospedajePorCodigo(reqNoExiste));
    }

    @Test
    void soportaAutenticacionConJwtBearerYControlaRoles401_403_204() throws Exception {
        JwtService jwt = JwtService.instancia();
        String tokenVet = jwt.generarToken(new Usuario("veterinario", "", "Operador Guardería", "VETERINARIO", null));
        String tokenAdmin = jwt.generarToken(new Usuario("admin", "", "Administrador Guardería", "ADMIN", null));

        // Token inválido -> 401
        mockMvc.perform(get("/api/v1/hospedajes").header("Authorization", "Bearer token.invalido.firma"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // Token válido operador -> 200 GET, 403 DELETE
        mockMvc.perform(get("/api/v1/hospedajes").header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/hospedajes/1").header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Token válido ADMIN -> 204 DELETE
        mockMvc.perform(delete("/api/v1/hospedajes/1").header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());
    }

    private MockHttpSession crearSesion(String username, String rol) {
        MockHttpSession session = new MockHttpSession();
        Usuario u = new Usuario(username, "hash", "Usuario Prueba", rol, "1710034065");
        session.setAttribute(AuthApiServlet.USUARIO_SESION, u);
        return session;
    }

    private Element crearSolicitudSoap(String codigo) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        Document doc = factory.newDocumentBuilder().newDocument();
        Element root = doc.createElementNS(GuarderiaConfig.HOSPEDAJES_NAMESPACE_URI, "consultarHospedajePorCodigoRequest");
        Element cod = doc.createElementNS(GuarderiaConfig.HOSPEDAJES_NAMESPACE_URI, "codigo");
        cod.setTextContent(codigo);
        root.appendChild(cod);
        return root;
    }
}
