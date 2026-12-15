package edu.uio.clinicaveterinaria.service;

import edu.uio.clinicaveterinaria.dto.EspecieResponse;
import java.util.List;

/** Contrato de servicio para el catálogo maestro de especies. */
public interface EspecieService {
    List<EspecieResponse> listarActivas();
}
