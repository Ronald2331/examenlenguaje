package edu.uio.clinicaveterinaria.coworking;

import edu.uio.clinicaveterinaria.controller.AuthApiServlet;
import edu.uio.clinicaveterinaria.controller.GlobalExceptionHandler;
import edu.uio.clinicaveterinaria.coworking.config.CoworkingConfig;
import edu.uio.clinicaveterinaria.coworking.controller.ReservaRestController;
import edu.uio.clinicaveterinaria.coworking.model.Reserva;
import edu.uio.clinicaveterinaria.coworking.model.Sala;
import edu.uio.clinicaveterinaria.coworking.repository.ReservaRepository;
import edu.uio.clinicaveterinaria.coworking.repository.SalaRepository;
import edu.uio.clinicaveterinaria.coworking.service.ReservaService;
import edu.uio.clinicaveterinaria.coworking.service.ReservaServiceImpl;
import edu.uio.clinicaveterinaria.coworking.ws.ReservaSoapEndpoint;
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

class ReservaRestAndSoapTest {

    private MockMvc mockMvc;
    private ReservaSoapEndpoint soapEndpoint;

    @BeforeEach
    void setUp() {
        SalaRepository salaRepo = new SalaRepository() {
            private final Sala sala = new Sala(1L, "Sala Pichincha", 4);

            @Override
            public List<Sala> findAll() {
                return List.of(sala);
            }

            @Override
            public Optional<Sala> findById(Long id) {
                return Long.valueOf(1L).equals(id) ? Optional.of(sala) : Optional.empty();
            }
        };

        ReservaRepository reservaRepo = new ReservaRepository() {
            private final Map<Long, Reserva> map = new LinkedHashMap<>();
            private final AtomicLong seq = new AtomicLong(1);

            {
                map.put(1L, new Reserva(1L, "RES-0001", "Ronald Collaguazo",
                        LocalDate.of(2026, 12, 16), 3, new BigDecimal("45.00"),
                        "CONFIRMADA", 1L, "Sala Pichincha", 4));
                seq.set(2);
            }

            @Override
            public List<Reserva> findAll() {
                return new ArrayList<>(map.values());
            }

            @Override
            public Optional<Reserva> findById(Long id) {
                return Optional.ofNullable(map.get(id));
            }

            @Override
            public Optional<Reserva> findByCodigoIgnoreCase(String codigo) {
                return map.values().stream()
                        .filter(r -> r.getCodigo().equalsIgnoreCase(codigo))
                        .findFirst();
            }

            @Override
            public boolean existsByCodigoIgnoreCase(String codigo, Long excludeId) {
                return map.values().stream()
                        .anyMatch(r -> r.getCodigo().equalsIgnoreCase(codigo)
                                && (excludeId == null || !r.getId().equals(excludeId)));
            }

            @Override
            public Reserva save(Reserva reserva) {
                long id = seq.getAndIncrement();
                Reserva nueva = new Reserva(id, reserva.getCodigo(), reserva.getResponsable(),
                        reserva.getFecha(), reserva.getPersonas(), reserva.getValor(),
                        reserva.getEstado(), reserva.getSalaId(), reserva.getSalaNombre(),
                        reserva.getSalaCapacidad());
                map.put(id, nueva);
                return nueva;
            }

            @Override
            public boolean update(Reserva reserva) {
                if (!map.containsKey(reserva.getId())) return false;
                map.put(reserva.getId(), reserva);
                return true;
            }

            @Override
            public boolean deleteById(Long id) {
                return map.remove(id) != null;
            }
        };

        ReservaService reservaService = new ReservaServiceImpl(reservaRepo, salaRepo);
        mockMvc = MockMvcBuilders.standaloneSetup(new ReservaRestController(reservaService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        soapEndpoint = new ReservaSoapEndpoint(reservaService);
    }

    @Test
    void exigeAutenticacion401YControlaRoles403Y204() throws Exception {
        // 401 sin sesión
        mockMvc.perform(get("/api/v1/reservas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        MockHttpSession sesionVet = crearSesion("veterinario", "VETERINARIO");
        MockHttpSession sesionAdmin = crearSesion("admin", "ADMIN");

        // 400 Bean Validation
        mockMvc.perform(post("/api/v1/reservas")
                        .session(sesionVet)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"MAL","responsable":"A","fecha":"2026-12-20","personas":0,"valor":-5,"estado":"OTRO","salaId":1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erroresCampos", hasKey("codigo")));

        // 409 Regla de negocio (capacidad sala = 4, personas = 9)
        mockMvc.perform(post("/api/v1/reservas")
                        .session(sesionVet)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"RES-0009","responsable":"Ana Perez","fecha":"2026-12-20","personas":9,"valor":50.00,"estado":"CONFIRMADA","salaId":1}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 201 Created + Location
        mockMvc.perform(post("/api/v1/reservas")
                        .session(sesionVet)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"RES-0009","responsable":"Ana Perez","fecha":"2026-12-20","personas":3,"valor":50.00,"estado":"CONFIRMADA","salaId":1}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/reservas/2")))
                .andExpect(jsonPath("$.salaNombre").value("Sala Pichincha"));

        // 403 DELETE con rol VETERINARIO
        mockMvc.perform(delete("/api/v1/reservas/2").session(sesionVet))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 204 DELETE con rol ADMIN
        mockMvc.perform(delete("/api/v1/reservas/2").session(sesionAdmin))
                .andExpect(status().isNoContent());

        // 404 al consultar recurso eliminado
        mockMvc.perform(get("/api/v1/reservas/2").session(sesionAdmin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void soapDevuelveDatosRealesOSoapFaultSiNoExiste() throws Exception {
        Element reqOk = crearSolicitudSoap("RES-0001");
        Element respOk = soapEndpoint.consultarReservaPorCodigo(reqOk);
        assertEquals("consultarReservaPorCodigoResponse", respOk.getLocalName());
        assertEquals("RES-0001", respOk.getElementsByTagNameNS("*", "codigo").item(0).getTextContent());
        assertEquals("Sala Pichincha", respOk.getElementsByTagNameNS("*", "salaNombre").item(0).getTextContent());

        Element reqNoExiste = crearSolicitudSoap("RES-9999");
        assertThrows(SoapValidationException.class, () -> soapEndpoint.consultarReservaPorCodigo(reqNoExiste));
    }

    @Test
    void soportaAutenticacionConJwtBearerYControlaRoles401_403_204() throws Exception {
        JwtService jwt = JwtService.instancia();
        String tokenVet = jwt.generarToken(new Usuario("veterinario", "", "Operador Coworking", "VETERINARIO", null));
        String tokenAdmin = jwt.generarToken(new Usuario("admin", "", "Administrador Coworking", "ADMIN", null));

        // Token inválido -> 401
        mockMvc.perform(get("/api/v1/reservas").header("Authorization", "Bearer token.invalido.firma"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // Token válido VETERINARIO -> 200 GET, 403 DELETE
        mockMvc.perform(get("/api/v1/reservas").header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/reservas/1").header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Token válido ADMIN -> 204 DELETE
        mockMvc.perform(delete("/api/v1/reservas/1").header("Authorization", "Bearer " + tokenAdmin))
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
        Element root = doc.createElementNS(CoworkingConfig.RESERVAS_NAMESPACE_URI, "consultarReservaPorCodigoRequest");
        Element cod = doc.createElementNS(CoworkingConfig.RESERVAS_NAMESPACE_URI, "codigo");
        cod.setTextContent(codigo);
        root.appendChild(cod);
        return root;
    }
}
