package edu.uio.clinicaveterinaria.biblioteca.service;

import edu.uio.clinicaveterinaria.biblioteca.model.Libro;
import edu.uio.clinicaveterinaria.biblioteca.repository.LibroRepository;

import java.util.List;

/** Implementación del servicio de libros desacoplada de la capa web. */
public class LibroServiceImpl implements LibroService {

    private final LibroRepository libroRepository;

    public LibroServiceImpl(LibroRepository libroRepository) {
        this.libroRepository = libroRepository;
    }

    @Override
    public List<Libro> listarLibros() {
        return libroRepository.findAll();
    }

    @Override
    public Libro obtenerLibro(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("El identificador del libro debe ser positivo.");
        }
        return libroRepository.findById(id)
                .orElseThrow(() -> new LibroNoEncontradoException("No existe un libro con id " + id + "."));
    }
}
