package edu.uio.clinicaveterinaria.guarderia.service;

import edu.uio.clinicaveterinaria.guarderia.model.Canil;

import java.util.List;

/** Contrato de negocio para consultar el catálogo de caniles de la guardería. */
public interface CanilService {
    List<Canil> listarCaniles();

    Canil obtenerPorId(Long id);
}
