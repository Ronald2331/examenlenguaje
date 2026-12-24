package edu.uio.clinicaveterinaria.guarderia.service;

/** Error HTTP 409 cuando se infringe una regla de negocio o unicidad en hospedajes. */
public class HospedajeConflictoException extends RuntimeException {
    public HospedajeConflictoException(String message) {
        super(message);
    }
}
