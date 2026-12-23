package edu.uio.clinicaveterinaria.biblioteca.service;

/** Excepción de negocio (HTTP 409) cuando se agotan ejemplares activos o hay código duplicado. */
public class PrestamoConflictoException extends RuntimeException {
    public PrestamoConflictoException(String message) {
        super(message);
    }
}
