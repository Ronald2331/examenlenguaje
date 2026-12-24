package edu.uio.clinicaveterinaria.guarderia.dto;

import edu.uio.clinicaveterinaria.guarderia.model.Hospedaje;

import java.math.BigDecimal;
import java.time.LocalDate;

/** DTO de salida para exponer hospedajes junto a los datos del canil relacionado. */
public record HospedajeResponse(
        Long id,
        String codigo,
        String mascota,
        String dueno,
        String cedula,
        LocalDate fechaIngreso,
        int dias,
        BigDecimal valor,
        String estado,
        Long canilId,
        String canilNombre,
        String canilTamanio,
        Integer canilCapacidad,
        BigDecimal canilTarifaDia
) {
    public static HospedajeResponse from(Hospedaje hospedaje) {
        return new HospedajeResponse(
                hospedaje.getId(),
                hospedaje.getCodigo(),
                hospedaje.getMascota(),
                hospedaje.getDueno(),
                hospedaje.getCedula(),
                hospedaje.getFechaIngreso(),
                hospedaje.getDias(),
                hospedaje.getValor(),
                hospedaje.getEstado(),
                hospedaje.getCanilId(),
                hospedaje.getCanilNombre(),
                hospedaje.getCanilTamanio(),
                hospedaje.getCanilCapacidad(),
                hospedaje.getCanilTarifaDia());
    }
}
