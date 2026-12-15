package edu.uio.clinicaveterinaria.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * DTO de entrada con Bean Validation compartido por REST y SOAP.
 */
public record ConsultaRequest(
        @NotBlank(message = "El nombre de la mascota es obligatorio")
        @Size(max = 60, message = "El nombre de la mascota no debe superar 60 caracteres")
        @Pattern(regexp = "^[\\p{L}0-9][\\p{L}0-9 .'-]*$",
                message = "El nombre de la mascota contiene caracteres no válidos")
        String mascota,

        @NotBlank(message = "El nombre del dueño es obligatorio")
        @Size(min = 2, max = 80, message = "El nombre del dueño debe tener entre 2 y 80 caracteres")
        @Pattern(regexp = "^[\\p{L}][\\p{L} .'-]+$",
                message = "El nombre del dueño debe contener solo letras y espacios")
        String dueno,

        Long especieId,

        @Size(max = 30, message = "La especie no debe superar 30 caracteres")
        String especie,

        @NotBlank(message = "El motivo de la consulta es obligatorio")
        @Size(min = 5, max = 250, message = "El motivo debe tener entre 5 y 250 caracteres")
        String motivo
) {
    public ConsultaRequest(String mascota, String dueno, String especie, String motivo) {
        this(mascota, dueno, null, especie, motivo);
    }
}
