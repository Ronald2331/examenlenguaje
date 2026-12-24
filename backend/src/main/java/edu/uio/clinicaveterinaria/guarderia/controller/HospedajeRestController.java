package edu.uio.clinicaveterinaria.guarderia.controller;

import edu.uio.clinicaveterinaria.guarderia.dto.HospedajeRequest;
import edu.uio.clinicaveterinaria.guarderia.dto.HospedajeResponse;
import edu.uio.clinicaveterinaria.guarderia.service.HospedajeService;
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
 * Controlador REST delgado para hospedajes de guardería canina (/api/v1/hospedajes).
 * Depende de la interfaz HospedajeService por constructor, usa DTOs con @Valid y seguridad por HttpSession/JWT y rol.
 */
@RestController
@RequestMapping("/api/v1/hospedajes")
public class HospedajeRestController {

    private final HospedajeService hospedajeService;

    public HospedajeRestController(HospedajeService hospedajeService) {
        this.hospedajeService = hospedajeService;
    }

    @GetMapping
    public ResponseEntity<List<HospedajeResponse>> listar(
            @RequestParam(required = false) Long canilId,
            @RequestParam(required = false) String estado,
            HttpServletRequest request) {
        SesionAuthHelper.exigirAutenticado(request, "listar los hospedajes caninos");
        List<HospedajeResponse> lista = hospedajeService.listarHospedajes(canilId, estado).stream()
                .map(HospedajeResponse::from)
                .toList();
        return ResponseEntity.ok()
                .header("X-Total-Hospedajes", String.valueOf(lista.size()))
                .body(lista);
    }

    @GetMapping("/{id}")
    public ResponseEntity<HospedajeResponse> obtenerPorId(@PathVariable Long id, HttpServletRequest request) {
        SesionAuthHelper.exigirAutenticado(request, "consultar el hospedaje");
        return ResponseEntity.ok(HospedajeResponse.from(hospedajeService.obtenerPorId(id)));
    }

    @PostMapping
    public ResponseEntity<HospedajeResponse> crear(
            @Valid @RequestBody HospedajeRequest datos,
            HttpServletRequest request) {
        SesionAuthHelper.exigirAutenticado(request, "registrar hospedajes");
        HospedajeResponse creado = HospedajeResponse.from(hospedajeService.crearHospedaje(datos));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creado.id())
                .toUri();
        return ResponseEntity.created(location).body(creado);
    }

    @PutMapping("/{id}")
    public ResponseEntity<HospedajeResponse> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody HospedajeRequest datos,
            HttpServletRequest request) {
        SesionAuthHelper.exigirAutenticado(request, "editar hospedajes");
        return ResponseEntity.ok(HospedajeResponse.from(hospedajeService.actualizarHospedaje(id, datos)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id, HttpServletRequest request) {
        SesionAuthHelper.exigirAdmin(request, "eliminar hospedajes");
        hospedajeService.eliminarHospedaje(id);
        return ResponseEntity.noContent().build();
    }
}
