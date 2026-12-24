package edu.uio.clinicaveterinaria.guarderia.repository;

import edu.uio.clinicaveterinaria.guarderia.model.Hospedaje;

import java.util.List;
import java.util.Optional;

/** Contrato de persistencia JDBC para hospedajes caninos. */
public interface HospedajeRepository {
    List<Hospedaje> findAll();

    Optional<Hospedaje> findById(Long id);

    Optional<Hospedaje> findByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCase(String codigo, Long excludeId);

    int countActivosByCanilId(Long canilId, Long excludeId);

    Hospedaje save(Hospedaje hospedaje);

    boolean update(Hospedaje hospedaje);

    boolean deleteById(Long id);
}
