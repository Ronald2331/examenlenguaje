package edu.uio.clinicaveterinaria.coworking.repository;

import edu.uio.clinicaveterinaria.coworking.model.Reserva;

import java.util.List;
import java.util.Optional;

/** Contrato de persistencia para las reservas de salas. */
public interface ReservaRepository {
    List<Reserva> findAll();

    Optional<Reserva> findById(Long id);

    Optional<Reserva> findByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCase(String codigo, Long excludeId);

    Reserva save(Reserva reserva);

    boolean update(Reserva reserva);

    boolean deleteById(Long id);
}
