package edu.uio.clinicaveterinaria.service;

/** Error de negocio cuando ya existe un usuario o cédula registrada. */
public class UsuarioDuplicadoException extends RuntimeException {
    public UsuarioDuplicadoException(String mensaje) {
        super(mensaje);
    }

    public UsuarioDuplicadoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
