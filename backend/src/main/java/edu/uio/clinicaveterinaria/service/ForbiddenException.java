package edu.uio.clinicaveterinaria.service;

/** Excepción de seguridad HTTP 403 cuando el rol no tiene permisos para la operación. */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String mensaje) {
        super(mensaje);
    }
}
