package edu.uio.clinicaveterinaria.biblioteca.service;

/** Excepción de dominio (HTTP 404) cuando el libro relacionado no existe. */
public class LibroNoEncontradoException extends RuntimeException {
    public LibroNoEncontradoException(String message) {
        super(message);
    }
}
