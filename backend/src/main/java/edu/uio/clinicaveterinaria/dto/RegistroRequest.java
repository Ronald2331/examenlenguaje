package edu.uio.clinicaveterinaria.dto;

/** DTO de entrada para POST /api/auth/registro con cédula ecuatoriana y rol. */
public record RegistroRequest(String username, String password, String nombre, String cedula, String rol) { }
