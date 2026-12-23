package edu.uio.clinicaveterinaria.biblioteca.repository;

import edu.uio.clinicaveterinaria.biblioteca.model.Libro;

import java.util.List;
import java.util.Optional;

/** Contrato de persistencia para el catálogo de libros. */
public interface LibroRepository {
    List<Libro> findAll();

    Optional<Libro> findById(Long id);
}
