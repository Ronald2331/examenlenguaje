package edu.uio.clinicaveterinaria.biblioteca.service;

/** Excepción de dominio (HTTP 404 / SOAP Fault) cuando el préstamo solicitado no existe. */
public class PrestamoNoEncontradoException extends RuntimeException {
    public PrestamoNoEncontradoException(String message) {
        super(message);
    }
}
