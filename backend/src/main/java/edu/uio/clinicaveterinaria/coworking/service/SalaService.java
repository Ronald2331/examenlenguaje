package edu.uio.clinicaveterinaria.coworking.service;

import edu.uio.clinicaveterinaria.coworking.model.Sala;

import java.util.List;

/** Servicio de consulta para el catálogo de salas del coworking. */
public interface SalaService {
    List<Sala> listarSalas();

    Sala obtenerSala(Long id);
}
