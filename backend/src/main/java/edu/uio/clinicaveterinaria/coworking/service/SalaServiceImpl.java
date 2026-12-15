package edu.uio.clinicaveterinaria.coworking.service;

import edu.uio.clinicaveterinaria.coworking.model.Sala;
import edu.uio.clinicaveterinaria.coworking.repository.SalaRepository;

import java.util.List;

/** Implementación del servicio de salas desacoplada de la capa web. */
public class SalaServiceImpl implements SalaService {

    private final SalaRepository salaRepository;

    public SalaServiceImpl(SalaRepository salaRepository) {
        this.salaRepository = salaRepository;
    }

    @Override
    public List<Sala> listarSalas() {
        return salaRepository.findAll();
    }

    @Override
    public Sala obtenerSala(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("El identificador de la sala debe ser positivo.");
        }
        return salaRepository.findById(id)
                .orElseThrow(() -> new SalaNoEncontradaException("No existe una sala con id " + id + "."));
    }
}
