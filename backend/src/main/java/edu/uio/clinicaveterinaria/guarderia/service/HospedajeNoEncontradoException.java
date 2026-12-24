package edu.uio.clinicaveterinaria.guarderia.service;

/** Error HTTP 404 cuando el hospedaje buscado por ID o código no existe. */
public class HospedajeNoEncontradoException extends RuntimeException {
    public HospedajeNoEncontradoException(String message) {
        super(message);
    }
}
