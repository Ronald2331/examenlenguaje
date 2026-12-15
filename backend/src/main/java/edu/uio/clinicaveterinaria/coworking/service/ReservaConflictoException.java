package edu.uio.clinicaveterinaria.coworking.service;

/** Excepción de negocio (HTTP 409) cuando se incumple la capacidad de la sala o hay código duplicado. */
public class ReservaConflictoException extends RuntimeException {
    public ReservaConflictoException(String message) {
        super(message);
    }
}
