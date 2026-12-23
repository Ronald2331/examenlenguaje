package edu.uio.clinicaveterinaria.biblioteca.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** DTO de entrada con Bean Validation para crear o actualizar préstamos de libros. */
public record PrestamoRequest(
        @NotBlank(message = "El código es obligatorio.")
        @Size(max = 20, message = "El código no debe superar 20 caracteres.")
        @Pattern(regexp = "^PRE-[0-9]{4}$", message = "El código debe cumplir el formato PRE-0001.")
        String codigo,

        @NotBlank(message = "El lector es obligatorio.")
        @Size(min = 2, max = 100, message = "El nombre del lector debe tener entre 2 y 100 caracteres.")
        @Pattern(regexp = "^[\\p{L}][\\p{L} .'-]+$", message = "El nombre del lector solo debe contener letras y espacios.")
        String lector,

        @NotBlank(message = "La cédula es obligatoria.")
        @Pattern(regexp = "^[0-9]{10}$", message = "La cédula debe tener exactamente 10 dígitos.")
        String cedula,

        @NotNull(message = "La fecha de préstamo es obligatoria.")
        LocalDate fechaPrestamo,

        @NotNull(message = "Los días de préstamo son obligatorios.")
        @Min(value = 1, message = "El préstamo debe ser de al menos 1 día.")
        @Max(value = 30, message = "El préstamo no puede superar 30 días.")
        Integer dias,

        @NotNull(message = "El valor es obligatorio.")
        @DecimalMin(value = "0.00", inclusive = true, message = "El valor no puede ser negativo.")
        @Digits(integer = 8, fraction = 2, message = "El valor debe tener máximo 8 enteros y 2 decimales.")
        BigDecimal valor,

        @NotBlank(message = "El estado es obligatorio.")
        @Pattern(regexp = "^(ACTIVO|DEVUELTO)$", message = "El estado debe ser ACTIVO o DEVUELTO.")
        String estado,

        @NotNull(message = "Debe seleccionar un libro.")
        @Positive(message = "El libro seleccionado no es válido.")
        Long libroId
) { }
