package edu.uio.clinicaveterinaria.controller;

import edu.uio.clinicaveterinaria.dto.ConsultaRequest;
import edu.uio.clinicaveterinaria.dto.ConsultaResponse;
import edu.uio.clinicaveterinaria.model.Usuario;
import edu.uio.clinicaveterinaria.service.AuthService;
import edu.uio.clinicaveterinaria.service.ConsultaService;
import edu.uio.clinicaveterinaria.service.ForbiddenException;
import edu.uio.clinicaveterinaria.service.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST delgado para consultas veterinarias (/clinica-veterinaria/api/consultas).
 * Depende de la interfaz ConsultaService (DIP), usa DTOs, Bean Validation (@Valid) y ApiError.
 */
@RestController
@RequestMapping("/api/consultas")
public class ConsultaRestController {

    private final ConsultaService consultaService;

    public ConsultaRestController(ConsultaService consultaService) {
        this.consultaService = consultaService;
    }

    @GetMapping
    public ResponseEntity<List<ConsultaResponse>> listar(
            @RequestParam(required = false) String especie,
            HttpServletRequest request) {
        exigirUsuarioAutenticado(request);
        List<ConsultaResponse> lista = consultaService.listarConsultas(especie).stream()
                .map(ConsultaResponse::from)
                .toList();
        return ResponseEntity.ok()
                .header("X-Total-Consultas", String.valueOf(lista.size()))
                .body(lista);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ConsultaResponse> obtener(@PathVariable Long id, HttpServletRequest request) {
        exigirUsuarioAutenticado(request);
        return ResponseEntity.ok(ConsultaResponse.from(consultaService.obtenerConsulta(id)));
    }

    @PostMapping
    public ResponseEntity<ConsultaResponse> crear(
            @Valid @RequestBody ConsultaRequest datos,
            HttpServletRequest request) {
        exigirUsuarioAutenticado(request);
        ConsultaResponse creada = ConsultaResponse.from(consultaService.registrarConsulta(datos));
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ConsultaResponse> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ConsultaRequest datos,
            HttpServletRequest request) {
        exigirUsuarioAutenticado(request);
        return ResponseEntity.ok(ConsultaResponse.from(consultaService.actualizarConsulta(id, datos)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, HttpServletRequest request) {
        Usuario usuario = exigirUsuarioAutenticado(request);
        if (!AuthService.ROL_ADMIN.equalsIgnoreCase(usuario.getRol())) {
            throw new ForbiddenException(
                    "Acceso denegado (403): el rol " + usuario.getRol() + " no tiene permisos para eliminar consultas.");
        }
        consultaService.eliminarConsulta(id);
        return ResponseEntity.noContent().build();
    }

    private Usuario exigirUsuarioAutenticado(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object attr = session == null ? null : session.getAttribute(AuthApiServlet.USUARIO_SESION);
        if (attr instanceof Usuario usuario) {
            return usuario;
        }
        throw new UnauthorizedException("No autorizado (401): inicia sesión para acceder a las consultas.");
    }
}
