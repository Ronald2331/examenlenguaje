package edu.uio.clinicaveterinaria.biblioteca.dto;

import edu.uio.clinicaveterinaria.biblioteca.model.Prestamo;

import java.math.BigDecimal;
import java.time.LocalDate;

/** DTO de salida para exponer préstamos junto a los datos del libro relacionado. */
public record PrestamoResponse(
        Long id,
        String codigo,
        String lector,
        String cedula,
        LocalDate fechaPrestamo,
        int dias,
        BigDecimal valor,
        String estado,
        Long libroId,
        String libroTitulo,
        String libroAutor,
        Integer libroEjemplares
) {
    public static PrestamoResponse from(Prestamo prestamo) {
        return new PrestamoResponse(
                prestamo.getId(),
                prestamo.getCodigo(),
                prestamo.getLector(),
                prestamo.getCedula(),
                prestamo.getFechaPrestamo(),
                prestamo.getDias(),
                prestamo.getValor(),
                prestamo.getEstado(),
                prestamo.getLibroId(),
                prestamo.getLibroTitulo(),
                prestamo.getLibroAutor(),
                prestamo.getLibroEjemplares());
    }
}
