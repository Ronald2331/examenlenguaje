package edu.uio.clinicaveterinaria.coworking.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** DTO de entrada con Bean Validation para crear o actualizar reservas de salas. */
public record ReservaRequest(
        @NotBlank(message = "El código es obligatorio.")
        @Size(max = 20, message = "El código no debe superar 20 caracteres.")
        @Pattern(regexp = "^RES-[0-9]{4}$", message = "El código debe cumplir el formato RES-0001.")
        String codigo,

        @NotBlank(message = "El responsable es obligatorio.")
        @Size(min = 2, max = 100, message = "El responsable debe tener entre 2 y 100 caracteres.")
        @Pattern(regexp = "^[\\p{L}][\\p{L} .'-]+$", message = "El responsable solo debe contener letras y espacios.")
        String responsable,

        @NotNull(message = "La fecha es obligatoria.")
        LocalDate fecha,

        @NotNull(message = "El número de personas es obligatorio.")
        @Positive(message = "El número de personas debe ser mayor a 0.")
        Integer personas,

        @NotNull(message = "El valor es obligatorio.")
        @DecimalMin(value = "0.00", inclusive = true, message = "El valor no puede ser negativo.")
        @Digits(integer = 8, fraction = 2, message = "El valor debe tener máximo 8 enteros y 2 decimales.")
        BigDecimal valor,

        @NotBlank(message = "El estado es obligatorio.")
        @Pattern(regexp = "^(CONFIRMADA|CANCELADA)$", message = "El estado debe ser CONFIRMADA o CANCELADA.")
        String estado,

        @NotNull(message = "Debe seleccionar una sala.")
        @Positive(message = "La sala seleccionada no es válida.")
        Long salaId
) { }
