package edu.uio.clinicaveterinaria.coworking.service;

/** Excepción de dominio (HTTP 404 / SOAP Fault) cuando la reserva solicitada no existe. */
public class ReservaNoEncontradaException extends RuntimeException {
    public ReservaNoEncontradaException(String message) {
        super(message);
    }
}
