package edu.uio.clinicaveterinaria.coworking.controller;

import edu.uio.clinicaveterinaria.coworking.dto.SalaResponse;
import edu.uio.clinicaveterinaria.coworking.service.SalaService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Controlador REST delgado para consultar el catálogo de salas (/api/v1/salas). */
@RestController
@RequestMapping("/api/v1/salas")
public class SalaRestController {

    private final SalaService salaService;

    public SalaRestController(SalaService salaService) {
        this.salaService = salaService;
    }

    @GetMapping
    public ResponseEntity<List<SalaResponse>> listar(HttpServletRequest request) {
        SesionAuthHelper.exigirAutenticado(request, "consultar las salas de coworking");
        List<SalaResponse> salas = salaService.listarSalas().stream()
                .map(SalaResponse::from)
                .toList();
        return ResponseEntity.ok(salas);
    }
}
