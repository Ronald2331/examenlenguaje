package edu.uio.clinicaveterinaria.dto;

import edu.uio.clinicaveterinaria.model.ConsultaVeterinaria;

/** DTO de salida para representar una consulta veterinaria con su especie relacionada. */
public record ConsultaResponse(
        Long id,
        String mascota,
        String dueno,
        Long especieId,
        String especie,
        String motivo
) {
    public static ConsultaResponse from(ConsultaVeterinaria consulta) {
        return new ConsultaResponse(
                consulta.getId(),
                consulta.getMascota(),
                consulta.getDueno(),
                consulta.getEspecieId(),
                consulta.getEspecie(),
                consulta.getMotivo());
    }
}
