package edu.uio.clinicaveterinaria.dto;

/** Detalle puntual de un error ocurrido durante la importación de una fila CSV. */
public record ErrorImportacionCsv(
        int fila,
        String tipo,
        String motivo,
        String contenido
) { }
