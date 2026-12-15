package edu.uio.clinicaveterinaria.dto;

import java.util.List;

/** Metadata de una tabla disponible para carga masiva CSV. */
public record TablaCsvInfo(
        String nombre,
        String descripcion,
        List<String> columnas,
        long registrosActuales
) { }
