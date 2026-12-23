package edu.uio.clinicaveterinaria.biblioteca.repository;

import edu.uio.clinicaveterinaria.biblioteca.model.Prestamo;

import java.util.List;
import java.util.Optional;

/** Contrato de persistencia para los préstamos de libros. */
public interface PrestamoRepository {
    List<Prestamo> findAll();

    Optional<Prestamo> findById(Long id);

    Optional<Prestamo> findByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCase(String codigo, Long excludeId);

    int countActivosByLibroId(Long libroId, Long excludeId);

    Prestamo save(Prestamo prestamo);

    boolean update(Prestamo prestamo);

    boolean deleteById(Long id);
}
