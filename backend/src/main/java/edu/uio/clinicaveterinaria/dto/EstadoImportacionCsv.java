package edu.uio.clinicaveterinaria.dto;

import java.util.List;

/** Estado y estadísticas reales en tiempo de ejecución de un proceso de importación CSV. */
public record EstadoImportacionCsv(
        String jobId,
        String tabla,
        String nombreArchivo,
        String estado,
        long totalRegistros,
        long procesados,
        long insertados,
        long errores,
        long tiempoMs,
        double velocidadPorSegundo,
        String mensaje,
        long erroresOmitidos,
        List<ErrorImportacionCsv> detalleErrores
) { }
