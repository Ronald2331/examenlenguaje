package edu.uio.clinicaveterinaria.dto;

/** DTO de entrada para POST /api/auth/login. */
public record LoginRequest(String username, String password) { }
