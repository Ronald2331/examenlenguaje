package edu.uio.clinicaveterinaria.biblioteca.service;

import edu.uio.clinicaveterinaria.biblioteca.model.Libro;

import java.util.List;

/** Servicio de consulta para el catálogo de libros de la biblioteca. */
public interface LibroService {
    List<Libro> listarLibros();

    Libro obtenerLibro(Long id);
}
