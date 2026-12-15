package edu.uio.clinicaveterinaria.service;

/** Excepción de seguridad HTTP 401 cuando no existe sesión activa. */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String mensaje) {
        super(mensaje);
    }
}
