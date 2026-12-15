package edu.uio.clinicaveterinaria.repository;

import edu.uio.clinicaveterinaria.model.Especie;
import java.util.List;
import java.util.Optional;

/** Contrato de acceso al catálogo maestro de especies en PostgreSQL. */
public interface EspecieRepository {
    List<Especie> findAllActivas();
    Optional<Especie> findById(Long id);
    Optional<Especie> findByNombreIgnoreCase(String nombre);
}
