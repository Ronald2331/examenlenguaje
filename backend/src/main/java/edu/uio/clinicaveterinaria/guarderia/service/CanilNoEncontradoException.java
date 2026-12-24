package edu.uio.clinicaveterinaria.guarderia.service;

/** Error HTTP 404 cuando el canil seleccionado no existe. */
public class CanilNoEncontradoException extends RuntimeException {
    public CanilNoEncontradoException(String message) {
        super(message);
    }
}
