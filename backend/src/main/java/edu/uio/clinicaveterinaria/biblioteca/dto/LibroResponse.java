package edu.uio.clinicaveterinaria.biblioteca.dto;

import edu.uio.clinicaveterinaria.biblioteca.model.Libro;

/** DTO de salida para el catálogo de libros de la biblioteca. */
public record LibroResponse(
        Long id,
        String titulo,
        String autor,
        int ejemplares
) {
    public static LibroResponse from(Libro libro) {
        return new LibroResponse(libro.getId(), libro.getTitulo(), libro.getAutor(), libro.getEjemplares());
    }
}
