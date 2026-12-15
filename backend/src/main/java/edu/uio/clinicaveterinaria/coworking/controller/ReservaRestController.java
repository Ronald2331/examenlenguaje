package edu.uio.clinicaveterinaria.coworking.controller;

import edu.uio.clinicaveterinaria.coworking.dto.ReservaRequest;
import edu.uio.clinicaveterinaria.coworking.dto.ReservaResponse;
import edu.uio.clinicaveterinaria.coworking.service.ReservaService;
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
 * Controlador REST delgado para reservas de salas (/api/v1/reservas).
 * Depende de la interfaz ReservaService por constructor, usa DTOs con @Valid y seguridad por HttpSession/rol.
 */
@RestController
@RequestMapping("/api/v1/reservas")
public class ReservaRestController {

    private final ReservaService reservaService;

    public ReservaRestController(ReservaService reservaService) {
        this.reservaService = reservaService;
    }

    @GetMapping
    public ResponseEntity<List<ReservaResponse>> listar(
            @RequestParam(required = false) Long salaId,
            @RequestParam(required = false) String estado,
            HttpServletRequest request) {
        SesionAuthHelper.exigirAutenticado(request, "listar las reservas");
        List<ReservaResponse> lista = reservaService.listarReservas(salaId, estado).stream()
                .map(ReservaResponse::from)
                .toList();
        return ResponseEntity.ok()
                .header("X-Total-Reservas", String.valueOf(lista.size()))
                .body(lista);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReservaResponse> obtenerPorId(@PathVariable Long id, HttpServletRequest request) {
        SesionAuthHelper.exigirAutenticado(request, "consultar la reserva");
        return ResponseEntity.ok(ReservaResponse.from(reservaService.obtenerPorId(id)));
    }

    @PostMapping
    public ResponseEntity<ReservaResponse> crear(
            @Valid @RequestBody ReservaRequest datos,
            HttpServletRequest request) {
        SesionAuthHelper.exigirAutenticado(request, "registrar reservas");
        ReservaResponse creada = ReservaResponse.from(reservaService.crearReserva(datos));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creada.id())
                .toUri();
        return ResponseEntity.created(location).body(creada);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ReservaResponse> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody ReservaRequest datos,
            HttpServletRequest request) {
        SesionAuthHelper.exigirAutenticado(request, "editar reservas");
        return ResponseEntity.ok(ReservaResponse.from(reservaService.actualizarReserva(id, datos)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, HttpServletRequest request) {
        SesionAuthHelper.exigirAdmin(request, "eliminar reservas");
        reservaService.eliminarReserva(id);
        return ResponseEntity.noContent().build();
    }
}
