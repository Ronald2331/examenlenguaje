package edu.uio.clinicaveterinaria.coworking.dto;

import edu.uio.clinicaveterinaria.coworking.model.Sala;

/** DTO de salida para el catálogo de salas del coworking. */
public record SalaResponse(
        Long id,
        String nombre,
        int capacidad
) {
    public static SalaResponse from(Sala sala) {
        return new SalaResponse(sala.getId(), sala.getNombre(), sala.getCapacidad());
    }
}
