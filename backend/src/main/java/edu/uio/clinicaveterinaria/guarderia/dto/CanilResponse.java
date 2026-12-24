package edu.uio.clinicaveterinaria.guarderia.dto;

import edu.uio.clinicaveterinaria.guarderia.model.Canil;

import java.math.BigDecimal;

/** DTO de salida para listar los caniles disponibles de la guardería en el select reactivo. */
public record CanilResponse(
        Long id,
        String nombre,
        String tamanio,
        int capacidad,
        BigDecimal tarifaDia
) {
    public static CanilResponse from(Canil canil) {
        return new CanilResponse(
                canil.getId(),
                canil.getNombre(),
                canil.getTamanio(),
                canil.getCapacidad(),
                canil.getTarifaDia());
    }
}
