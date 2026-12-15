package edu.uio.clinicaveterinaria.repository;

/** Encapsula una falla técnica de PostgreSQL para no propagar SQLException a la vista. */
public class AccesoDatosException extends RuntimeException {
    public AccesoDatosException(String mensaje, Throwable causa) { super(mensaje, causa); }
}
