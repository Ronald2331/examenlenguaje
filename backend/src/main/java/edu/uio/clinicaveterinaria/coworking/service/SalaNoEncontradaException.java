package edu.uio.clinicaveterinaria.coworking.service;

/** Excepción de dominio (HTTP 404) cuando la sala relacionada no existe. */
public class SalaNoEncontradaException extends RuntimeException {
    public SalaNoEncontradaException(String message) {
        super(message);
    }
}
