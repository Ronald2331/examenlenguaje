package edu.uio.clinicaveterinaria.biblioteca.controller;

import edu.uio.clinicaveterinaria.biblioteca.dto.LibroResponse;
import edu.uio.clinicaveterinaria.biblioteca.service.LibroService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Controlador REST delgado para consultar el catálogo de libros (/api/v1/libros). */
@RestController
@RequestMapping("/api/v1/libros")
public class LibroRestController {

    private final LibroService libroService;

    public LibroRestController(LibroService libroService) {
        this.libroService = libroService;
    }

    @GetMapping
    public ResponseEntity<List<LibroResponse>> listar(HttpServletRequest request) {
        SesionAuthHelper.exigirAutenticado(request, "consultar el catálogo de libros");
        List<LibroResponse> libros = libroService.listarLibros().stream()
                .map(LibroResponse::from)
                .toList();
        return ResponseEntity.ok(libros);
    }
}
