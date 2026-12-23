package edu.uio.clinicaveterinaria.biblioteca;

import edu.uio.clinicaveterinaria.biblioteca.config.BibliotecaConfig;
import edu.uio.clinicaveterinaria.biblioteca.controller.PrestamoRestController;
import edu.uio.clinicaveterinaria.biblioteca.model.Libro;
import edu.uio.clinicaveterinaria.biblioteca.model.Prestamo;
import edu.uio.clinicaveterinaria.biblioteca.repository.LibroRepository;
import edu.uio.clinicaveterinaria.biblioteca.repository.PrestamoRepository;
import edu.uio.clinicaveterinaria.biblioteca.service.PrestamoService;
import edu.uio.clinicaveterinaria.biblioteca.service.PrestamoServiceImpl;
import edu.uio.clinicaveterinaria.biblioteca.ws.PrestamoSoapEndpoint;
import edu.uio.clinicaveterinaria.controller.AuthApiServlet;
import edu.uio.clinicaveterinaria.controller.GlobalExceptionHandler;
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

class PrestamoRestAndSoapTest {

    private MockMvc mockMvc;
    private PrestamoSoapEndpoint soapEndpoint;

    @BeforeEach
    void setUp() {
        LibroRepository libroRepo = new LibroRepository() {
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
        };

        PrestamoRepository prestamoRepo = new PrestamoRepository() {
            private final Map<Long, Prestamo> map = new LinkedHashMap<>();
            private final AtomicLong seq = new AtomicLong(1);

            {
                map.put(1L, new Prestamo(1L, "PRE-0001", "Ronald Collaguazo", "1710034065",
                        LocalDate.of(2026, 12, 20), 7, new BigDecimal("0.00"),
                        "ACTIVO", 1L, "Cien años de soledad", "Gabriel García Márquez", 1));
                seq.set(2);
            }

            @Override
            public List<Prestamo> findAll() {
                return new ArrayList<>(map.values());
            }

            @Override
            public Optional<Prestamo> findById(Long id) {
                return Optional.ofNullable(map.get(id));
            }

            @Override
            public Optional<Prestamo> findByCodigoIgnoreCase(String codigo) {
                return map.values().stream()
                        .filter(p -> p.getCodigo().equalsIgnoreCase(codigo))
                        .findFirst();
            }

            @Override
            public boolean existsByCodigoIgnoreCase(String codigo, Long excludeId) {
                return map.values().stream()
                        .anyMatch(p -> p.getCodigo().equalsIgnoreCase(codigo)
                                && (excludeId == null || !p.getId().equals(excludeId)));
            }

            @Override
            public int countActivosByLibroId(Long libroId, Long excludeId) {
                return (int) map.values().stream()
                        .filter(p -> libroId.equals(p.getLibroId())
                                && "ACTIVO".equalsIgnoreCase(p.getEstado())
                                && (excludeId == null || !p.getId().equals(excludeId)))
                        .count();
            }

            @Override
            public Prestamo save(Prestamo prestamo) {
                long id = seq.getAndIncrement();
                Prestamo nuevo = new Prestamo(id, prestamo.getCodigo(), prestamo.getLector(),
                        prestamo.getCedula(), prestamo.getFechaPrestamo(), prestamo.getDias(),
                        prestamo.getValor(), prestamo.getEstado(), prestamo.getLibroId(),
                        prestamo.getLibroTitulo(), prestamo.getLibroAutor(), prestamo.getLibroEjemplares());
                map.put(id, nuevo);
                return nuevo;
            }

            @Override
            public boolean update(Prestamo prestamo) {
                if (!map.containsKey(prestamo.getId())) return false;
                map.put(prestamo.getId(), prestamo);
                return true;
            }

            @Override
            public boolean deleteById(Long id) {
                return map.remove(id) != null;
            }
        };

        PrestamoService prestamoService = new PrestamoServiceImpl(prestamoRepo, libroRepo);
        mockMvc = MockMvcBuilders.standaloneSetup(new PrestamoRestController(prestamoService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        soapEndpoint = new PrestamoSoapEndpoint(prestamoService);
    }

    @Test
    void exigeAutenticacion401YControlaRoles403Y204() throws Exception {
        // 401 sin sesión
        mockMvc.perform(get("/api/v1/prestamos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        MockHttpSession sesionVet = crearSesion("veterinario", "VETERINARIO");
        MockHttpSession sesionAdmin = crearSesion("admin", "ADMIN");

        // 400 Bean Validation
        mockMvc.perform(post("/api/v1/prestamos")
                        .session(sesionVet)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"MAL","lector":"A","cedula":"123","fechaPrestamo":"2026-12-20","dias":0,"valor":-5,"estado":"OTRO","libroId":1}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erroresCampos", hasKey("codigo")));

        // 409 Regla de negocio (libro 1 tiene 1 ejemplar y ya está ACTIVO)
        mockMvc.perform(post("/api/v1/prestamos")
                        .session(sesionVet)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"PRE-0008","lector":"Ana Perez","cedula":"1710034065","fechaPrestamo":"2026-12-20","dias":5,"valor":0.00,"estado":"ACTIVO","libroId":1}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // 201 Created + Location en libro 2 (5 ejemplares)
        mockMvc.perform(post("/api/v1/prestamos")
                        .session(sesionVet)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"PRE-0009","lector":"Ana Perez","cedula":"1710034065","fechaPrestamo":"2026-12-20","dias":5,"valor":1.50,"estado":"ACTIVO","libroId":2}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/prestamos/2")))
                .andExpect(jsonPath("$.libroTitulo").value("Don Quijote de la Mancha"));

        // 403 DELETE con rol operador
        mockMvc.perform(delete("/api/v1/prestamos/2").session(sesionVet))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 204 DELETE con rol ADMIN
        mockMvc.perform(delete("/api/v1/prestamos/2").session(sesionAdmin))
                .andExpect(status().isNoContent());

        // 404 al consultar recurso eliminado
        mockMvc.perform(get("/api/v1/prestamos/2").session(sesionAdmin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void soapDevuelveDatosRealesOSoapFaultSiNoExiste() throws Exception {
        Element reqOk = crearSolicitudSoap("PRE-0001");
        Element respOk = soapEndpoint.consultarPrestamoPorCodigo(reqOk);
        assertEquals("consultarPrestamoPorCodigoResponse", respOk.getLocalName());
        assertEquals("PRE-0001", respOk.getElementsByTagNameNS("*", "codigo").item(0).getTextContent());
        assertEquals("Cien años de soledad", respOk.getElementsByTagNameNS("*", "libroTitulo").item(0).getTextContent());

        Element reqNoExiste = crearSolicitudSoap("PRE-9999");
        assertThrows(SoapValidationException.class, () -> soapEndpoint.consultarPrestamoPorCodigo(reqNoExiste));
    }

    @Test
    void soportaAutenticacionConJwtBearerYControlaRoles401_403_204() throws Exception {
        JwtService jwt = JwtService.instancia();
        String tokenVet = jwt.generarToken(new Usuario("veterinario", "", "Operador Biblioteca", "VETERINARIO", null));
        String tokenAdmin = jwt.generarToken(new Usuario("admin", "", "Administrador Biblioteca", "ADMIN", null));

        // Token inválido -> 401
        mockMvc.perform(get("/api/v1/prestamos").header("Authorization", "Bearer token.invalido.firma"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // Token válido operador -> 200 GET, 403 DELETE
        mockMvc.perform(get("/api/v1/prestamos").header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/v1/prestamos/1").header("Authorization", "Bearer " + tokenVet))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // Token válido ADMIN -> 204 DELETE
        mockMvc.perform(delete("/api/v1/prestamos/1").header("Authorization", "Bearer " + tokenAdmin))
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
        Element root = doc.createElementNS(BibliotecaConfig.PRESTAMOS_NAMESPACE_URI, "consultarPrestamoPorCodigoRequest");
        Element cod = doc.createElementNS(BibliotecaConfig.PRESTAMOS_NAMESPACE_URI, "codigo");
        cod.setTextContent(codigo);
        root.appendChild(cod);
        return root;
    }
}
