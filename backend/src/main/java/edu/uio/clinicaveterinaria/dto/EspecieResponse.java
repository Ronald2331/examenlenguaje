package edu.uio.clinicaveterinaria.dto;

import edu.uio.clinicaveterinaria.model.Especie;

/** DTO de salida para el catálogo de especies (usado en select y listado). */
public record EspecieResponse(Long id, String nombre, String descripcion) {
    public static EspecieResponse from(Especie especie) {
        return new EspecieResponse(especie.getId(), especie.getNombre(), especie.getDescripcion());
    }
}
