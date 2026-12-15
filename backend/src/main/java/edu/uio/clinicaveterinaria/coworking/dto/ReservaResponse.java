package edu.uio.clinicaveterinaria.coworking.dto;

import edu.uio.clinicaveterinaria.coworking.model.Reserva;

import java.math.BigDecimal;
import java.time.LocalDate;

/** DTO de salida para exponer reservas junto al nombre y capacidad de la sala relacionada. */
public record ReservaResponse(
        Long id,
        String codigo,
        String responsable,
        LocalDate fecha,
        int personas,
        BigDecimal valor,
        String estado,
        Long salaId,
        String salaNombre,
        Integer salaCapacidad
) {
    public static ReservaResponse from(Reserva reserva) {
        return new ReservaResponse(
                reserva.getId(),
                reserva.getCodigo(),
                reserva.getResponsable(),
                reserva.getFecha(),
                reserva.getPersonas(),
                reserva.getValor(),
                reserva.getEstado(),
                reserva.getSalaId(),
                reserva.getSalaNombre(),
                reserva.getSalaCapacidad());
    }
}
