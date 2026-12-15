package edu.uio.clinicaveterinaria.repository;

import edu.uio.clinicaveterinaria.model.ConsultaVeterinaria;
import java.util.List;
import java.util.Optional;

/** Contrato JDBC: permite sustituir el almacenamiento sin cambiar el servicio. */
public interface ConsultaRepository {
    List<ConsultaVeterinaria> findAll();
    Optional<ConsultaVeterinaria> findById(Long id);
    boolean existsDuplicate(String mascota, String dueno, String especie, String motivo);
    boolean existsDuplicateExceptId(String mascota, String dueno, String especie, String motivo, Long id);
    ConsultaVeterinaria save(ConsultaVeterinaria consulta);
    boolean update(ConsultaVeterinaria consulta);
    boolean deleteById(Long id);
}
