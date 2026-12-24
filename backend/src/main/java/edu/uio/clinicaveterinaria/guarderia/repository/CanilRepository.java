package edu.uio.clinicaveterinaria.guarderia.repository;

import edu.uio.clinicaveterinaria.guarderia.model.Canil;

import java.util.List;
import java.util.Optional;

/** Contrato de acceso al catálogo de caniles de la guardería en PostgreSQL. */
public interface CanilRepository {
    List<Canil> findAll();

    Optional<Canil> findById(Long id);
}
