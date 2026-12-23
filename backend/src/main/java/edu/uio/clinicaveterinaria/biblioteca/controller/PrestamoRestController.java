package edu.uio.clinicaveterinaria.biblioteca.controller;

import edu.uio.clinicaveterinaria.biblioteca.dto.PrestamoRequest;
import edu.uio.clinicaveterinaria.biblioteca.dto.PrestamoResponse;
import edu.uio.clinicaveterinaria.biblioteca.service.PrestamoService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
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
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Controlador REST delgado para préstamos de libros (/api/v1/prestamos).
 * Depende de la interfaz PrestamoService por constructor, usa DTOs con @Valid y seguridad por HttpSession/JWT y rol.
 */
@RestController
@RequestMapping("/api/v1/prestamos")
public class PrestamoRestController {

    private final PrestamoService prestamoService;

    public PrestamoRestController(PrestamoService prestamoService) {
        this.prestamoService = prestamoService;
    }

    @GetMapping
    public ResponseEntity<List<PrestamoResponse>> listar(
            @RequestParam(required = false) Long libroId,
            @RequestParam(required = false) String estado,
            HttpServletRequest request) {
        SesionAuthHelper.exigirAutenticado(request, "listar los préstamos");
        List<PrestamoResponse> lista = prestamoService.listarPrestamos(libroId, estado).stream()
                .map(PrestamoResponse::from)
                .toList();
        return ResponseEntity.ok()
                .header("X-Total-Prestamos", String.valueOf(lista.size()))
                .body(lista);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PrestamoResponse> obtenerPorId(@PathVariable Long id, HttpServletRequest request) {
        SesionAuthHelper.exigirAutenticado(request, "consultar el préstamo");
        return ResponseEntity.ok(PrestamoResponse.from(prestamoService.obtenerPorId(id)));
    }

    @PostMapping
    public ResponseEntity<PrestamoResponse> crear(
            @Valid @RequestBody PrestamoRequest datos,
            HttpServletRequest request) {
        SesionAuthHelper.exigirAutenticado(request, "registrar préstamos");
        PrestamoResponse creado = PrestamoResponse.from(prestamoService.crearPrestamo(datos));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creado.id())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<PrestamoResponse> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody PrestamoRequest datos,
            HttpServletRequest request) {
        SesionAuthHelper.exigirAutenticado(request, "editar préstamos");
        return ResponseEntity.ok(PrestamoResponse.from(prestamoService.actualizarPrestamo(id, datos)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, HttpServletRequest request) {
        SesionAuthHelper.exigirAdmin(request, "eliminar préstamos");
        prestamoService.eliminarPrestamo(id);
        return ResponseEntity.noContent().build();
    }
}
