package edu.uio.clinicaveterinaria.model;

/** Entidad de dominio para los usuarios de la clínica veterinaria. */
public class Usuario {
    private final String username;
    private final String passwordHash;
    private final String nombreCompleto;
    private final String rol;
    private final String cedula;

    public Usuario(String username, String passwordHash, String nombreCompleto, String rol, String cedula) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.nombreCompleto = nombreCompleto;
        this.rol = rol;
        this.cedula = cedula;
    }

    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getNombreCompleto() { return nombreCompleto; }
    public String getRol() { return rol; }
    public String getCedula() { return cedula; }
}
