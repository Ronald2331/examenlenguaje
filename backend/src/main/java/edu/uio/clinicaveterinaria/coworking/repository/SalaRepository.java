package edu.uio.clinicaveterinaria.coworking.repository;

import edu.uio.clinicaveterinaria.coworking.model.Sala;

import java.util.List;
import java.util.Optional;

/** Contrato de persistencia para las salas de coworking. */
public interface SalaRepository {
    List<Sala> findAll();

    Optional<Sala> findById(Long id);
}
