package edu.uio.clinicaveterinaria.guarderia.controller;

import edu.uio.clinicaveterinaria.guarderia.dto.CanilResponse;
import edu.uio.clinicaveterinaria.guarderia.service.CanilService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Controlador REST delgado para consultar el catálogo de caniles (/api/v1/caniles). */
@RestController
@RequestMapping("/api/v1/caniles")
public class CanilRestController {

    private final CanilService canilService;

    public CanilRestController(CanilService canilService) {
        this.canilService = canilService;
    }

    @GetMapping
    public ResponseEntity<List<CanilResponse>> listar(HttpServletRequest request) {
        SesionAuthHelper.exigirAutenticado(request, "consultar los caniles de la guardería");
        List<CanilResponse> caniles = canilService.listarCaniles().stream()
                .map(CanilResponse::from)
                .toList();
        return ResponseEntity.ok(caniles);
    }
}
