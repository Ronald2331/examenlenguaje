package edu.uio.clinicaveterinaria.guarderia.service;

import edu.uio.clinicaveterinaria.guarderia.model.Canil;
import edu.uio.clinicaveterinaria.guarderia.repository.CanilRepository;

import java.util.List;

/** Implementación del servicio de caniles conectado a PostgreSQL. */
public class CanilServiceImpl implements CanilService {

    private final CanilRepository canilRepository;

    public CanilServiceImpl(CanilRepository canilRepository) {
        this.canilRepository = canilRepository;
    }

    @Override
    public List<Canil> listarCaniles() {
        return canilRepository.findAll();
    }

    @Override
    public Canil obtenerPorId(Long id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("El identificador de canil no es válido.");
        }
        return canilRepository.findById(id)
                .orElseThrow(() -> new CanilNoEncontradoException("No existe un canil con id " + id + "."));
    }
}
