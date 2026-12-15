package edu.uio.clinicaveterinaria.dto;

import java.time.LocalDateTime;
import java.util.Map;

/** Formato estándar de error de la API REST (incluye errores por campo de Bean Validation). */
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String mensaje,
        String path,
        Map<String, String> erroresCampos
) { }
