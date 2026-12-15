package edu.uio.clinicaveterinaria.controller;

import edu.uio.clinicaveterinaria.dto.EspecieResponse;
import edu.uio.clinicaveterinaria.model.Usuario;
import edu.uio.clinicaveterinaria.service.EspecieService;
import edu.uio.clinicaveterinaria.service.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Controlador REST para listar la tabla relacionada especies (/api/especies). */
@RestController
@RequestMapping("/api/especies")
public class EspecieController {

    private final EspecieService especieService;

    public EspecieController(EspecieService especieService) {
        this.especieService = especieService;
    }

    @GetMapping
    public ResponseEntity<List<EspecieResponse>> listar(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object attr = session == null ? null : session.getAttribute(AuthApiServlet.USUARIO_SESION);
        if (!(attr instanceof Usuario)) {
            throw new UnauthorizedException("No autorizado (401): inicia sesión para consultar especies.");
        }
        return ResponseEntity.ok(especieService.listarActivas());
    }
}
