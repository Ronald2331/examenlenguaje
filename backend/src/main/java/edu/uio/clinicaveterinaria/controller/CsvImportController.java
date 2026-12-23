package edu.uio.clinicaveterinaria.controller;

import edu.uio.clinicaveterinaria.dto.EstadoImportacionCsv;
import edu.uio.clinicaveterinaria.dto.TablaCsvInfo;
import edu.uio.clinicaveterinaria.model.Usuario;
import edu.uio.clinicaveterinaria.service.CsvImportService;
import edu.uio.clinicaveterinaria.service.JwtService;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Controlador REST para la carga masiva de archivos CSV hacia PostgreSQL.
 * Rutas bajo /biblioteca/api/csv:
 *  - GET  /api/csv/tablas
 *  - POST /api/csv/importar
 *  - GET  /api/csv/estado/{jobId}
 *  - GET  /api/csv/historial
 */
@RestController
@RequestMapping("/api/csv")
public class CsvImportController {

    private final ServletContext servletContext;

    public CsvImportController(ServletContext servletContext) {
        this.servletContext = servletContext;
    }

    @GetMapping("/tablas")
    public ResponseEntity<?> listarTablas(HttpServletRequest request) {
        if (!tieneSesionOJwt(request)) {
            return noAutorizado();
        }
        List<TablaCsvInfo> tablas = obtenerServicio().listarTablas();
        return ResponseEntity.ok(tablas);
    }

    @PostMapping("/importar")
    public ResponseEntity<?> importar(
            @RequestParam("tabla") String tabla,
            @RequestParam("archivo") MultipartFile archivo,
            HttpServletRequest request) {
        if (!tieneSesionOJwt(request)) {
            return noAutorizado();
        }
        if (archivo == null || archivo.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", "Debe seleccionar un archivo CSV con contenido."));
        }
        try {
            EstadoImportacionCsv estado = obtenerServicio().iniciarImportacion(
                    tabla,
                    archivo.getOriginalFilename(),
                    archivo.getInputStream());
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(estado);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("mensaje", e.getMessage()));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("mensaje", "No se pudo leer el archivo CSV recibido."));
        }
    }

    @GetMapping("/estado/{jobId}")
    public ResponseEntity<?> estado(@PathVariable String jobId, HttpServletRequest request) {
        if (!tieneSesionOJwt(request)) {
            return noAutorizado();
        }
        EstadoImportacionCsv estado = obtenerServicio().obtenerEstado(jobId);
        if (estado == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", "No se encontró el proceso de importación con ID: " + jobId));
        }
        return ResponseEntity.ok(estado);
    }

    @GetMapping("/historial")
    public ResponseEntity<?> historial(HttpServletRequest request) {
        if (!tieneSesionOJwt(request)) {
            return noAutorizado();
        }
        return ResponseEntity.ok(obtenerServicio().listarHistorial());
    }

    private CsvImportService obtenerServicio() {
        return (CsvImportService) servletContext.getAttribute("csvImportService");
    }

    private boolean tieneSesionOJwt(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object attr = session == null ? null : session.getAttribute(AuthApiServlet.USUARIO_SESION);
        if (attr instanceof Usuario) {
            return true;
        }
        return JwtService.extraerBearerToken(request.getHeader("Authorization"))
                .flatMap(JwtService.instancia()::validarYExtraerUsuario)
                .isPresent();
    }

    private ResponseEntity<Map<String, String>> noAutorizado() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("mensaje", "No autorizado (401): inicia sesión o envía JWT para usar la carga masiva CSV."));
    }
}
