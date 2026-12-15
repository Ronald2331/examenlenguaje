package edu.uio.clinicaveterinaria.service;

import edu.uio.clinicaveterinaria.dto.EspecieResponse;
import edu.uio.clinicaveterinaria.repository.EspecieRepository;
import java.util.List;

/** Implementación del servicio de especies conectado a PostgreSQL. */
public class EspecieServiceImpl implements EspecieService {

    private final EspecieRepository especieRepository;

    public EspecieServiceImpl(EspecieRepository especieRepository) {
        this.especieRepository = especieRepository;
    }

    @Override
    public List<EspecieResponse> listarActivas() {
        return especieRepository.findAllActivas().stream()
                .map(EspecieResponse::from)
                .toList();
    }
}
