package edu.uio.clinicaveterinaria.service;

import edu.uio.clinicaveterinaria.dto.ConsultaRequest;
import edu.uio.clinicaveterinaria.model.ConsultaVeterinaria;
import java.util.List;

/** Interfaz de servicio de consultas veterinarias (Principio DIP de SOLID). */
public interface ConsultaService {
    List<ConsultaVeterinaria> listarConsultas(String filtroEspecie);

    ConsultaVeterinaria obtenerConsulta(Long id);

    ConsultaVeterinaria registrarConsulta(ConsultaRequest request);

    ConsultaVeterinaria registrarConsulta(String mascota, String dueno, String especie, String motivo);

    ConsultaVeterinaria actualizarConsulta(Long id, ConsultaRequest request);

    void eliminarConsulta(Long id);
}
